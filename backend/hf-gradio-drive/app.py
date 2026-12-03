import base64
import hashlib
import hmac
import io
import json
import os
import secrets
import time
import urllib.parse
from typing import Any, Dict, Optional, Tuple

import firebase_admin
import gradio as gr
import requests
import uvicorn
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from fastapi import Depends, FastAPI, File, Form, Header, HTTPException, Query, Request, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import HTMLResponse, JSONResponse, StreamingResponse
from firebase_admin import auth as fb_auth
from firebase_admin import credentials as fb_credentials
from firebase_admin import firestore as fb_firestore
from google.oauth2.credentials import Credentials
from googleapiclient.discovery import build
from googleapiclient.http import MediaIoBaseDownload, MediaIoBaseUpload
from pydantic import BaseModel

# ---------------------------------------------------------------------------
# Configuration from Hugging Face Space Variables & Secrets
# ---------------------------------------------------------------------------
PROJECT_ID = (
    os.getenv("GOOGLE_CLOUD_PROJECT")
    or os.getenv("GCLOUD_PROJECT")
    or "gen-lang-client-0466201348"
).strip()
DATABASE_ID = (
    os.getenv("FIRESTORE_DATABASE_ID")
    or "ai-studio-android-ourlittl-344cf49c-6714-49f5-b9b3-e040bab1d1e6"
).strip()
OAUTH_CLIENT_ID = (os.getenv("GOOGLE_OAUTH_CLIENT_ID") or "").strip()
OAUTH_CLIENT_SECRET = (os.getenv("GOOGLE_OAUTH_CLIENT_SECRET") or "").strip()
OAUTH_REDIRECT_URI = (os.getenv("GOOGLE_OAUTH_REDIRECT_URI") or "").strip()
OAUTH_STATE_SECRET = (os.getenv("OAUTH_STATE_SECRET") or "dev-state-secret-change-in-prod").strip()
TOKEN_ENCRYPTION_KEY = (os.getenv("TOKEN_ENCRYPTION_KEY") or OAUTH_STATE_SECRET).strip()
INITIAL_ADMIN_EMAIL = (os.getenv("INITIAL_ADMIN_EMAIL") or "").strip().lower()

DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.file"
ROOT_FOLDER_NAME = "Our Little Home"
SUBFOLDERS = [
    ("01_WEDDING", "01 Wedding"),
    ("02_BABY_ALSHAMIRA", "02 Baby Alshamira"),
    ("03_FAMILY_MEMORIES", "03 Family Memories"),
    ("04_DOCUMENTS", "04 Documents"),
    ("05_BACKUP", "05 Backup"),
]


_firebase_init_error: Optional[str] = None


def _init_firebase_app() -> Optional[firebase_admin.App]:
    global _firebase_init_error
    if firebase_admin._apps:
        _firebase_init_error = None
        return firebase_admin.get_app()

    sa_raw = (os.getenv("FIREBASE_SERVICE_ACCOUNT_JSON") or "").strip()
    if not sa_raw:
        _firebase_init_error = "FIREBASE_SERVICE_ACCOUNT_JSON belum diisi."
        return None

    try:
        # Handle accidental wrapping quotes if pasted from .env
        if (sa_raw.startswith('"') and sa_raw.endswith('"')) or (
            sa_raw.startswith("'") and sa_raw.endswith("'")
        ):
            sa_raw = sa_raw[1:-1].strip()

        decoded_json = (
            sa_raw
            if sa_raw.startswith("{")
            else base64.b64decode(sa_raw).decode("utf-8")
        )
        cred_dict = json.loads(decoded_json)
        if isinstance(cred_dict.get("private_key"), str):
            cred_dict["private_key"] = cred_dict["private_key"].replace("\\n", "\n")
        cred = fb_credentials.Certificate(cred_dict)
        _firebase_init_error = None
        return firebase_admin.initialize_app(
            cred, {"projectId": cred_dict.get("project_id") or PROJECT_ID}
        )
    except Exception as exc:
        _firebase_init_error = str(exc)
        return None


_firebase_app = _init_firebase_app()


def get_db():
    global _firebase_app
    if _firebase_app is None:
        _firebase_app = _init_firebase_app()
    if _firebase_app is None:
        raise HTTPException(
            status_code=500,
            detail=f"Firebase Admin belum siap: {_firebase_init_error or 'FIREBASE_SERVICE_ACCOUNT_JSON belum valid.'}",
        )
    return fb_firestore.client(app=_firebase_app, database_id=DATABASE_ID)


# ---------------------------------------------------------------------------
# AES-256-GCM Refresh Token Encryption (compatible with Node backend)
# ---------------------------------------------------------------------------
def _b64url_encode(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def _b64url_decode(text: str) -> bytes:
    padding = "=" * (-len(text) % 4)
    return base64.urlsafe_b64decode(text + padding)


def _derive_aes_key() -> bytes:
    return hashlib.sha256(TOKEN_ENCRYPTION_KEY.encode("utf-8")).digest()


def encrypt_token(plain: str) -> str:
    iv = secrets.token_bytes(12)
    aesgcm = AESGCM(_derive_aes_key())
    ct_and_tag = aesgcm.encrypt(iv, plain.encode("utf-8"), None)
    ciphertext, tag = ct_and_tag[:-16], ct_and_tag[-16:]
    return f"{_b64url_encode(iv)}.{_b64url_encode(tag)}.{_b64url_encode(ciphertext)}"


def decrypt_token(payload: str) -> str:
    parts = payload.split(".")
    if len(parts) != 3:
        raise ValueError("Format token terenkripsi tidak valid")
    iv = _b64url_decode(parts[0])
    tag = _b64url_decode(parts[1])
    ciphertext = _b64url_decode(parts[2])
    aesgcm = AESGCM(_derive_aes_key())
    plain = aesgcm.decrypt(iv, ciphertext + tag, None)
    return plain.decode("utf-8")


def sign_oauth_state(payload: Dict[str, Any]) -> str:
    encoded = _b64url_encode(json.dumps(payload, separators=(",", ":")).encode("utf-8"))
    sig = hmac.new(
        OAUTH_STATE_SECRET.encode("utf-8"), encoded.encode("ascii"), hashlib.sha256
    ).digest()
    return f"{encoded}.{_b64url_encode(sig)}"


def verify_oauth_state(state: str) -> Optional[Dict[str, Any]]:
    parts = state.split(".")
    if len(parts) != 2:
        return None
    encoded, sig = parts
    expected = _b64url_encode(
        hmac.new(
            OAUTH_STATE_SECRET.encode("utf-8"), encoded.encode("ascii"), hashlib.sha256
        ).digest()
    )
    if not hmac.compare_digest(sig, expected):
        return None
    parsed = json.loads(_b64url_decode(encoded).decode("utf-8"))
    if not parsed or not isinstance(parsed.get("exp"), (int, float)):
        return None
    if time.time() * 1000 > float(parsed["exp"]):
        return None
    return parsed


# ---------------------------------------------------------------------------
# Auth & Family Membership Helpers
# ---------------------------------------------------------------------------
class AuthedUser:
    def __init__(self, uid: str, email: str, name: str):
        self.uid = uid
        self.email = email
        self.name = name


def require_firebase_auth(authorization: Optional[str] = Header(default=None)) -> AuthedUser:
    get_db()  # Ensures Firebase Admin app is initialized
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Token autentikasi Firebase tidak ditemukan.")
    id_token = authorization[len("Bearer ") :].strip()
    try:
        decoded = fb_auth.verify_id_token(id_token, check_revoked=True)
        return AuthedUser(
            uid=decoded["uid"],
            email=(decoded.get("email") or ""),
            name=(decoded.get("name") or "Anggota Keluarga"),
        )
    except Exception as exc:
        raise HTTPException(
            status_code=401, detail=f"Token Firebase tidak valid atau kedaluwarsa: {exc}"
        )


def require_family_member(
    user: AuthedUser, requested_family_id: str = "", require_admin: bool = False
) -> Tuple[str, str]:
    db = get_db()
    snap = db.collection("family_members").document(user.uid).get()
    if not snap.exists:
        raise HTTPException(status_code=403, detail="Profil keanggotaan keluarga tidak ditemukan.")
    data = snap.to_dict() or {}
    family_id = str(data.get("familyId") or "")
    if requested_family_id and family_id != requested_family_id:
        raise HTTPException(
            status_code=403, detail="Anda bukan anggota keluarga yang sah untuk ruang keluarga ini."
        )
    if data.get("status") != "ACTIVE":
        raise HTTPException(status_code=403, detail="Status keanggotaan keluarga tidak aktif.")
    role = str(data.get("role") or "")
    if require_admin and role != "ADMIN":
        raise HTTPException(
            status_code=403, detail="Operasi ini hanya diizinkan untuk Administrator keluarga."
        )
    return family_id, role


# ---------------------------------------------------------------------------
# Google Drive Helpers
# ---------------------------------------------------------------------------
def _require_oauth_config() -> None:
    if not OAUTH_CLIENT_ID or not OAUTH_CLIENT_SECRET or not OAUTH_REDIRECT_URI:
        raise HTTPException(
            status_code=500,
            detail="Konfigurasi OAuth Google Drive (Client ID/Secret/Redirect URI) belum diatur di Secrets Space.",
        )


def _get_refresh_token(family_id: str) -> Optional[str]:
    db = get_db()
    snap = db.collection("drive_secrets").document(family_id).get()
    if not snap.exists:
        return None
    encrypted = (snap.to_dict() or {}).get("encryptedRefreshToken")
    if not encrypted:
        return None
    try:
        return decrypt_token(encrypted)
    except Exception:
        return None


def _store_refresh_token(family_id: str, refresh_token: str) -> None:
    db = get_db()
    db.collection("drive_secrets").document(family_id).set(
        {
            "familyId": family_id,
            "encryptedRefreshToken": encrypt_token(refresh_token),
            "updatedAt": fb_firestore.SERVER_TIMESTAMP,
        }
    )


def _delete_refresh_token(family_id: str) -> None:
    db = get_db()
    db.collection("drive_secrets").document(family_id).delete()


def _get_authorized_drive(family_id: str):
    _require_oauth_config()
    refresh_token = _get_refresh_token(family_id)
    if not refresh_token:
        raise HTTPException(
            status_code=400,
            detail="Google Drive keluarga belum terhubung atau refresh token tidak ditemukan.",
        )
    creds = Credentials(
        token=None,
        refresh_token=refresh_token,
        token_uri="https://oauth2.googleapis.com/token",
        client_id=OAUTH_CLIENT_ID,
        client_secret=OAUTH_CLIENT_SECRET,
        scopes=[DRIVE_SCOPE, "https://www.googleapis.com/auth/userinfo.email"],
    )
    from google.auth.transport.requests import Request as GoogleAuthRequest

    creds.refresh(GoogleAuthRequest())
    return build("drive", "v3", credentials=creds, cache_discovery=False)


def _find_or_create_folder(drive, name: str, parent_id: Optional[str] = None) -> str:
    escaped = name.replace("'", "\\'")
    parent_clause = f" and '{parent_id}' in parents" if parent_id else ""
    query = (
        f"name = '{escaped}' and mimeType = 'application/vnd.google-apps.folder' "
        f"and trashed = false{parent_clause}"
    )
    res = (
        drive.files()
        .list(q=query, fields="files(id, name)", spaces="drive", pageSize=5)
        .execute()
    )
    files = res.get("files") or []
    if files and files[0].get("id"):
        return files[0]["id"]

    body: Dict[str, Any] = {
        "name": name,
        "mimeType": "application/vnd.google-apps.folder",
    }
    if parent_id:
        body["parents"] = [parent_id]
    created = drive.files().create(body=body, fields="id").execute()
    return created["id"]


def _ensure_family_folders(drive, family_id: str) -> Dict[str, Any]:
    db = get_db()
    root_folder_id = _find_or_create_folder(drive, ROOT_FOLDER_NAME)
    folder_ids: Dict[str, str] = {}
    for key, label in SUBFOLDERS:
        folder_ids[key] = _find_or_create_folder(drive, label, root_folder_id)

    db.collection("families").document(family_id).set(
        {
            "driveConnected": True,
            "driveRootFolderId": root_folder_id,
            "driveFolderIds": folder_ids,
            "updatedAt": fb_firestore.SERVER_TIMESTAMP,
        },
        merge=True,
    )

    fam_snap = db.collection("families").document(family_id).get()
    fam_data = fam_snap.to_dict() or {}
    member_uids = fam_data.get("memberUids") or []
    created_by = fam_data.get("createdBy") or ""

    batch = db.batch()
    for key, label in SUBFOLDERS:
        album_ref = db.collection("family_albums").document(f"{family_id}_{key}")
        existing_album = album_ref.get()
        ex = existing_album.to_dict() or {}
        batch.set(
            album_ref,
            {
                "familyId": family_id,
                "createdBy": ex.get("createdBy") or created_by,
                "memberUids": member_uids,
                "name": label,
                "folderKey": key,
                "mediaCount": ex.get("mediaCount") or 0,
                "driveFolderId": folder_ids[key],
                "createdAt": ex.get("createdAt") or fb_firestore.SERVER_TIMESTAMP,
                "updatedAt": fb_firestore.SERVER_TIMESTAMP,
            },
            merge=True,
        )
    batch.commit()
    return {"rootFolderId": root_folder_id, "folderIds": folder_ids}


# ---------------------------------------------------------------------------
# FastAPI Application
# ---------------------------------------------------------------------------
fastapi_app = FastAPI(title="Our Little Home Drive API")
fastapi_app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


class FamilyBootstrapBody(BaseModel):
    familyName: str = "Our Little Home"
    displayName: str = ""


class FamilyMemberRoleBody(BaseModel):
    targetUid: str
    role: str


class DriveFamilyBody(BaseModel):
    familyId: str = ""


@fastapi_app.get("/healthz")
def healthz():
    return {
        "status": "ok",
        "service": "our-little-home-drive",
        "runtime": "huggingface-gradio-free",
        "databaseId": DATABASE_ID,
        "firebaseConfigured": _firebase_app is not None,
        "firebaseError": _firebase_init_error,
        "oauthConfigured": bool(OAUTH_CLIENT_ID and OAUTH_CLIENT_SECRET and OAUTH_REDIRECT_URI),
    }


@fastapi_app.post("/family/bootstrap")
def family_bootstrap(
    body: FamilyBootstrapBody,
    user: AuthedUser = Depends(require_firebase_auth),
):
    db = get_db()
    family_name = body.familyName.strip() or "Our Little Home"
    display_name = body.displayName.strip() or user.name or "Sofyan Hadi"

    existing_member = db.collection("family_members").document(user.uid).get()
    if existing_member.exists:
        md = existing_member.to_dict() or {}
        return {
            "familyId": md.get("familyId", ""),
            "role": md.get("role", "FAMILY_MEMBER"),
            "message": "Akun sudah terdaftar dalam ruang keluarga.",
        }

    if INITIAL_ADMIN_EMAIL and user.email.lower() != INITIAL_ADMIN_EMAIL:
        raise HTTPException(
            status_code=403,
            detail="Hanya administrator yang ditunjuk yang dapat melakukan aktivasi keluarga pertama. Gunakan kode undangan untuk bergabung.",
        )

    existing_families = list(db.collection("families").limit(1).stream())
    if existing_families:
        raise HTTPException(
            status_code=409,
            detail="Ruang keluarga sudah dibuat oleh Administrator. Silakan minta kode undangan untuk bergabung.",
        )

    family_ref = db.collection("families").document("our_little_home")
    batch = db.batch()
    batch.set(
        family_ref,
        {
            "name": family_name,
            "createdBy": user.uid,
            "memberUids": [user.uid],
            "driveConnected": False,
            "driveEmail": "",
            "driveRootFolderId": "",
            "driveFolderIds": {},
            "createdAt": fb_firestore.SERVER_TIMESTAMP,
            "updatedAt": fb_firestore.SERVER_TIMESTAMP,
        },
    )
    batch.set(
        db.collection("family_members").document(user.uid),
        {
            "uid": user.uid,
            "familyId": family_ref.id,
            "displayName": display_name,
            "role": "ADMIN",
            "relationLabel": "Ayah / Administrator",
            "status": "ACTIVE",
            "memberUids": [user.uid],
            "createdAt": fb_firestore.SERVER_TIMESTAMP,
            "updatedAt": fb_firestore.SERVER_TIMESTAMP,
        },
    )
    batch.set(
        db.collection("baby_profiles").document("alshamira_profile"),
        {
            "familyId": family_ref.id,
            "createdBy": user.uid,
            "memberUids": [user.uid],
            "fullName": "Alshamira",
            "nickname": "Shamira",
            "gender": "PEREMPUAN",
            "birthDateMillis": int(time.time() * 1000) - 180 * 86400000,
            "bloodType": "O",
            "notes": "Putri kecil kesayangan Sofyan & Himmatul",
            "createdAt": fb_firestore.SERVER_TIMESTAMP,
            "updatedAt": fb_firestore.SERVER_TIMESTAMP,
        },
    )
    batch.commit()

    return JSONResponse(
        status_code=201,
        content={
            "familyId": family_ref.id,
            "role": "ADMIN",
            "message": "Ruang keluarga Our Little Home dan profil Alshamira berhasil diinisialisasi.",
        },
    )


@fastapi_app.post("/family/member-role")
def update_member_role(
    body: FamilyMemberRoleBody,
    user: AuthedUser = Depends(require_firebase_auth),
):
    family_id, _ = require_family_member(user, require_admin=True)
    target_uid = body.targetUid.strip()
    role = body.role.strip()
    if not target_uid or role not in ("ADMIN", "FAMILY_MEMBER"):
        raise HTTPException(status_code=400, detail="targetUid dan role wajib valid.")
    db = get_db()
    target_ref = db.collection("family_members").document(target_uid)
    target_snap = target_ref.get()
    if not target_snap.exists or (target_snap.to_dict() or {}).get("familyId") != family_id:
        raise HTTPException(status_code=404, detail="Anggota keluarga tidak ditemukan.")
    target_ref.update({"role": role, "updatedAt": fb_firestore.SERVER_TIMESTAMP})
    return {"ok": True, "targetUid": target_uid, "role": role}


@fastapi_app.post("/drive/connect")
def drive_connect(
    body: DriveFamilyBody,
    user: AuthedUser = Depends(require_firebase_auth),
):
    _require_oauth_config()
    family_id, _ = require_family_member(user, body.familyId, require_admin=True)
    db = get_db()

    nonce = secrets.token_hex(16)
    state = sign_oauth_state(
        {
            "nonce": nonce,
            "familyId": family_id,
            "uid": user.uid,
            "exp": int(time.time() * 1000) + 15 * 60 * 1000,
        }
    )
    db.collection("oauth_states").document(nonce).set(
        {
            "familyId": family_id,
            "uid": user.uid,
            "createdAt": fb_firestore.SERVER_TIMESTAMP,
            "used": False,
        }
    )
    params = urllib.parse.urlencode(
        {
            "client_id": OAUTH_CLIENT_ID,
            "redirect_uri": OAUTH_REDIRECT_URI,
            "response_type": "code",
            "scope": f"{DRIVE_SCOPE} https://www.googleapis.com/auth/userinfo.email",
            "access_type": "offline",
            "prompt": "consent",
            "include_granted_scopes": "true",
            "state": state,
        }
    )
    auth_url = f"https://accounts.google.com/o/oauth2/v2/auth?{params}"
    return {"authUrl": auth_url, "state": state}


@fastapi_app.get("/drive/oauth/callback", response_class=HTMLResponse)
def drive_oauth_callback(
    code: str = "",
    state: str = "",
    error: Optional[str] = None,
):
    if error:
        return HTMLResponse(f"<h2>Otorisasi dibatalkan: {error}</h2>", status_code=400)
    if not code or not state:
        return HTMLResponse("<h2>Parameter OAuth tidak lengkap.</h2>", status_code=400)

    parsed = verify_oauth_state(state)
    if not parsed:
        return HTMLResponse(
            "<h2>OAuth state tidak valid atau kedaluwarsa.</h2>", status_code=400
        )

    db = get_db()
    state_ref = db.collection("oauth_states").document(parsed["nonce"])
    state_snap = state_ref.get()
    if not state_snap.exists or (state_snap.to_dict() or {}).get("used") is True:
        return HTMLResponse("<h2>OAuth state sudah pernah digunakan.</h2>", status_code=400)
    state_ref.update({"used": True, "usedAt": fb_firestore.SERVER_TIMESTAMP})

    _require_oauth_config()
    token_resp = requests.post(
        "https://oauth2.googleapis.com/token",
        data={
            "code": code,
            "client_id": OAUTH_CLIENT_ID,
            "client_secret": OAUTH_CLIENT_SECRET,
            "redirect_uri": OAUTH_REDIRECT_URI,
            "grant_type": "authorization_code",
        },
        timeout=30,
    )
    if not token_resp.ok:
        return HTMLResponse(
            f"<h2>Gagal menukar token OAuth Google Drive: {token_resp.text}</h2>",
            status_code=400,
        )
    tokens = token_resp.json()
    refresh_token = tokens.get("refresh_token")
    if not refresh_token:
        return HTMLResponse(
            "<h2>Refresh token tidak diterima. Pastikan menyetujui akses offline.</h2>",
            status_code=400,
        )

    family_id = parsed["familyId"]
    _store_refresh_token(family_id, refresh_token)

    drive = _get_authorized_drive(family_id)
    about = drive.about().get(fields="user(emailAddress)").execute()
    drive_email = ((about.get("user") or {}).get("emailAddress")) or ""

    folders = _ensure_family_folders(drive, family_id)
    db.collection("families").document(family_id).set(
        {
            "driveConnected": True,
            "driveEmail": drive_email,
            "driveRootFolderId": folders["rootFolderId"],
            "driveFolderIds": folders["folderIds"],
            "updatedAt": fb_firestore.SERVER_TIMESTAMP,
        },
        merge=True,
    )

    return HTMLResponse(
        f"""<!doctype html>
        <html lang="id">
        <head><meta charset="utf-8"><title>Our Little Home - Drive Terhubung</title></head>
        <body style="font-family:sans-serif;background:#FFF9F6;color:#442B35;padding:32px;text-align:center;">
          <h2 style="color:#9D657B;">Google Drive Keluarga Terhubung</h2>
          <p>Akun: <strong>{drive_email}</strong></p>
          <p>5 folder album standar <em>Our Little Home/</em> telah disiapkan. Anda dapat menutup halaman ini dan kembali ke aplikasi.</p>
        </body>
        </html>"""
    )


@fastapi_app.post("/drive/disconnect")
def drive_disconnect(
    body: DriveFamilyBody,
    user: AuthedUser = Depends(require_firebase_auth),
):
    family_id, _ = require_family_member(user, body.familyId, require_admin=True)
    refresh_token = _get_refresh_token(family_id)
    if refresh_token:
        try:
            requests.post(
                "https://oauth2.googleapis.com/revoke",
                params={"token": refresh_token},
                timeout=10,
            )
        except Exception:
            pass
    _delete_refresh_token(family_id)
    get_db().collection("families").document(family_id).set(
        {
            "driveConnected": False,
            "driveEmail": "",
            "updatedAt": fb_firestore.SERVER_TIMESTAMP,
        },
        merge=True,
    )
    return JSONResponse(status_code=204, content=None)


@fastapi_app.get("/drive/status")
def drive_status(
    familyId: str = Query(default=""),
    user: AuthedUser = Depends(require_firebase_auth),
):
    family_id, _ = require_family_member(user, familyId, require_admin=False)
    fam_data = get_db().collection("families").document(family_id).get().to_dict() or {}
    refresh_token = _get_refresh_token(family_id)
    if not refresh_token:
        return {
            "connected": False,
            "driveEmail": None,
            "rootFolderId": fam_data.get("driveRootFolderId"),
            "folderIds": fam_data.get("driveFolderIds") or {},
            "message": "Google Drive belum dihubungkan.",
        }
    try:
        drive = _get_authorized_drive(family_id)
        about = drive.about().get(fields="user(emailAddress)").execute()
        drive_email = ((about.get("user") or {}).get("emailAddress")) or fam_data.get("driveEmail") or ""
        return {
            "connected": True,
            "driveEmail": drive_email,
            "rootFolderId": fam_data.get("driveRootFolderId"),
            "folderIds": fam_data.get("driveFolderIds") or {},
            "message": "Koneksi Google Drive aktif.",
        }
    except Exception as exc:
        return {
            "connected": False,
            "driveEmail": None,
            "rootFolderId": None,
            "folderIds": {},
            "message": str(exc),
        }


@fastapi_app.post("/drive/create-folders")
def drive_create_folders(
    body: DriveFamilyBody,
    user: AuthedUser = Depends(require_firebase_auth),
):
    family_id, _ = require_family_member(user, body.familyId, require_admin=True)
    drive = _get_authorized_drive(family_id)
    return _ensure_family_folders(drive, family_id)


@fastapi_app.post("/drive/upload")
async def drive_upload(
    familyId: str = Form(default=""),
    folderKey: str = Form(default="03_FAMILY_MEMORIES"),
    driveFolderId: Optional[str] = Form(default=None),
    caption: Optional[str] = Form(default=None),
    file: UploadFile = File(...),
    user: AuthedUser = Depends(require_firebase_auth),
):
    family_id, _ = require_family_member(user, familyId, require_admin=False)
    drive = _get_authorized_drive(family_id)

    target_folder_id = (driveFolderId or "").strip()
    if not target_folder_id:
        fam_data = get_db().collection("families").document(family_id).get().to_dict() or {}
        folder_map = fam_data.get("driveFolderIds") or {}
        target_folder_id = folder_map.get(folderKey) or ""
        if not target_folder_id:
            synced = _ensure_family_folders(drive, family_id)
            target_folder_id = synced["folderIds"].get(folderKey) or synced["rootFolderId"]

    raw_bytes = await file.read()
    file_name = file.filename or f"media_{int(time.time())}"
    mime_type = file.content_type or "application/octet-stream"

    created = None
    last_err: Optional[Exception] = None
    for attempt in range(1, 4):
        try:
            media_body = MediaIoBaseUpload(
                io.BytesIO(raw_bytes), mimetype=mime_type, resumable=True
            )
            req_meta = {
                "name": file_name,
                "parents": [target_folder_id],
                "appProperties": {
                    "familyId": family_id,
                    "folderKey": folderKey,
                    "uploadedBy": user.uid,
                },
            }
            if caption:
                req_meta["description"] = caption
            created = (
                drive.files()
                .create(
                    body=req_meta,
                    media_body=media_body,
                    fields="id, name, mimeType, size, parents",
                )
                .execute()
            )
            break
        except Exception as exc:
            last_err = exc
            time.sleep(attempt * 0.8)

    if not created or not created.get("id"):
        raise HTTPException(
            status_code=500, detail=f"Gagal mengunggah media ke Google Drive: {last_err}"
        )

    return JSONResponse(
        status_code=201,
        content={
            "driveFileId": created["id"],
            "fileName": created.get("name") or file_name,
            "mimeType": created.get("mimeType") or mime_type,
            "sizeBytes": int(created.get("size") or len(raw_bytes)),
            "driveFolderId": target_folder_id,
        },
    )


def _stream_private_file(file_id: str, user: AuthedUser, as_attachment: bool):
    family_id, _ = require_family_member(user, require_admin=False)
    drive = _get_authorized_drive(family_id)
    meta = (
        drive.files()
        .get(fileId=file_id, fields="id, name, mimeType, size, appProperties")
        .execute()
    )
    app_family = (meta.get("appProperties") or {}).get("familyId")
    if app_family and app_family != family_id:
        raise HTTPException(status_code=403, detail="File Drive bukan milik keluarga Anda.")

    buf = io.BytesIO()
    downloader = MediaIoBaseDownload(buf, drive.files().get_media(fileId=file_id))
    done = False
    while not done:
        _, done = downloader.next_chunk()
    buf.seek(0)

    file_name = meta.get("name") or f"{file_id}.bin"
    mime_type = meta.get("mimeType") or "application/octet-stream"
    headers = {}
    if as_attachment:
        headers["Content-Disposition"] = (
            f'attachment; filename="{urllib.parse.quote(file_name)}"'
        )
    return StreamingResponse(buf, media_type=mime_type, headers=headers)


@fastapi_app.get("/drive/media/{file_id}")
def get_drive_media(file_id: str, user: AuthedUser = Depends(require_firebase_auth)):
    return _stream_private_file(file_id, user, False)


@fastapi_app.get("/drive/download/{file_id}")
def download_drive_media(file_id: str, user: AuthedUser = Depends(require_firebase_auth)):
    return _stream_private_file(file_id, user, True)


@fastapi_app.delete("/drive/media/{file_id}")
def delete_drive_media(
    file_id: str,
    familyId: str = Query(default=""),
    user: AuthedUser = Depends(require_firebase_auth),
):
    family_id, _ = require_family_member(user, familyId, require_admin=False)
    drive = _get_authorized_drive(family_id)
    meta = drive.files().get(fileId=file_id, fields="id, appProperties").execute()
    app_family = (meta.get("appProperties") or {}).get("familyId")
    if app_family and app_family != family_id:
        raise HTTPException(status_code=403, detail="Tidak diizinkan menghapus file keluarga lain.")
    drive.files().delete(fileId=file_id).execute()
    return JSONResponse(status_code=204, content=None)


# ---------------------------------------------------------------------------
# Gradio Status Panel mounted at root /
# ---------------------------------------------------------------------------
with gr.Blocks(title="Our Little Home — Server Status") as demo:
    _fb_status = "Terhubung" if _firebase_app is not None else f"Belum siap ({_firebase_init_error or 'menunggu Secret'})"
    gr.Markdown(
        f"""
        # 🏡 Our Little Home — Backend Server Aktif
        Server keluarga **Sofyan Hadi, Himmatul Amanah & Alshamira** berjalan di Hugging Face Gradio Space (Gratis).

        - **Status Firebase Admin:** `{_fb_status}`
        - **Database Firestore:** `{DATABASE_ID}`
        - **Cek Kesehatan API:** buka `/healthz`
        """
    )

app = gr.mount_gradio_app(fastapi_app, demo, path="/")

if __name__ == "__main__":
    port = int(os.getenv("PORT", "7860"))
    uvicorn.run(app, host="0.0.0.0", port=port)
