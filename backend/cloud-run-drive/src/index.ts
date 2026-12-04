import crypto from 'crypto';
import fs from 'fs';
import os from 'os';
import path from 'path';
import cors from 'cors';
import express, { NextFunction, Request, Response } from 'express';
import admin from 'firebase-admin';
import { getFirestore, FieldValue } from 'firebase-admin/firestore';
import { SecretManagerServiceClient } from '@google-cloud/secret-manager';
import { google, drive_v3 } from 'googleapis';
import multer from 'multer';

// Initialize Firebase Admin SDK (supports Service Account JSON for free Vercel/Render/VPS hosting OR GCP ADC)
if (!admin.apps.length) {
  let saRaw = (process.env.FIREBASE_SERVICE_ACCOUNT_JSON || '').trim();
  if (
    (saRaw.startsWith('"') && saRaw.endsWith('"')) ||
    (saRaw.startsWith("'") && saRaw.endsWith("'"))
  ) {
    saRaw = saRaw.slice(1, -1).trim();
  }
  if (saRaw) {
    const decodedJson = saRaw.startsWith('{')
      ? saRaw
      : Buffer.from(saRaw, 'base64').toString('utf8');
    const credentialObj = JSON.parse(decodedJson);
    if (typeof credentialObj.private_key === 'string') {
      credentialObj.private_key = credentialObj.private_key.replace(/\\n/g, '\n');
    }
    admin.initializeApp({
      credential: admin.credential.cert(credentialObj),
      projectId: credentialObj.project_id || process.env.GOOGLE_CLOUD_PROJECT,
    });
  } else {
    admin.initializeApp();
  }
}

const PROJECT_ID = process.env.GOOGLE_CLOUD_PROJECT || process.env.GCLOUD_PROJECT || 'gen-lang-client-0466201348';
const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || 'ai-studio-android-ourlittl-344cf49c-6714-49f5-b9b3-e040bab1d1e6';
const OAUTH_CLIENT_ID = process.env.GOOGLE_OAUTH_CLIENT_ID || '';
const OAUTH_CLIENT_SECRET = process.env.GOOGLE_OAUTH_CLIENT_SECRET || '';
const OAUTH_REDIRECT_URI = process.env.GOOGLE_OAUTH_REDIRECT_URI || '';
const OAUTH_STATE_SECRET = process.env.OAUTH_STATE_SECRET || 'dev-state-secret-change-in-prod';
const TOKEN_ENCRYPTION_KEY = process.env.TOKEN_ENCRYPTION_KEY || OAUTH_STATE_SECRET;
const USE_SECRET_MANAGER = (process.env.USE_SECRET_MANAGER || 'false').toLowerCase() === 'true';
const INITIAL_ADMIN_EMAIL = (process.env.INITIAL_ADMIN_EMAIL || '').trim().toLowerCase();

const db = getFirestore(admin.app(), DATABASE_ID);
const secretClient = USE_SECRET_MANAGER ? new SecretManagerServiceClient() : null;

const DRIVE_SCOPE = 'https://www.googleapis.com/auth/drive.file';
const ROOT_FOLDER_NAME = 'Our Little Home';
const SUBFOLDERS: Array<{ key: string; name: string; label: string }> = [
  { key: '01_WEDDING', name: '01 Wedding', label: '01 Wedding' },
  { key: '02_BABY_ALSHAMIRA', name: '02 Baby Alshamira', label: '02 Baby Alshamira' },
  { key: '03_FAMILY_MEMORIES', name: '03 Family Memories', label: '03 Family Memories' },
  { key: '04_DOCUMENTS', name: '04 Documents', label: '04 Documents' },
  { key: '05_BACKUP', name: '05 Backup', label: '05 Backup' },
];

const uploadMiddleware = multer({
  dest: os.tmpdir(),
  limits: {
    fileSize: 250 * 1024 * 1024, // 250 MB max per media item
  },
});

interface AuthedRequest extends Request {
  uid?: string;
  userEmail?: string;
  userName?: string;
  familyId?: string;
  memberRole?: 'ADMIN' | 'FAMILY_MEMBER';
}

const app = express();
app.use(cors());
app.use(express.json());

// Root & Healthcheck (Hugging Face Spaces / Cloud Run / Render)
app.get('/', (_req, res) => {
  res.json({
    status: 'ok',
    service: 'our-little-home-drive',
    message: 'Backend Our Little Home aktif dan siap digunakan.',
    healthcheck: '/healthz',
  });
});

app.get('/healthz', (_req, res) => {
  res.json({
    status: 'ok',
    service: 'our-little-home-drive',
    databaseId: DATABASE_ID,
    tokenStorage: USE_SECRET_MANAGER ? 'secret_manager' : 'firestore_encrypted',
  });
});

// Verify Firebase ID Token middleware
async function requireFirebaseAuth(req: AuthedRequest, res: Response, next: NextFunction) {
  try {
    const authHeader = req.headers.authorization || '';
    if (!authHeader.startsWith('Bearer ')) {
      res.status(401).json({ error: 'Token autentikasi Firebase tidak ditemukan.' });
      return;
    }
    const idToken = authHeader.slice('Bearer '.length).trim();
    const decoded = await admin.auth().verifyIdToken(idToken, true);
    req.uid = decoded.uid;
    req.userEmail = decoded.email || '';
    req.userName = decoded.name || 'Anggota Keluarga';
    next();
  } catch (err) {
    console.error('Auth verification error:', err);
    res.status(401).json({ error: 'Token Firebase tidak valid atau kedaluwarsa.' });
  }
}

async function requireFamilyMember(
  req: AuthedRequest,
  res: Response,
  next: NextFunction,
  requireAdmin = false
) {
  try {
    const uid = req.uid;
    const familyId =
      (req.body?.familyId as string) ||
      (req.query?.familyId as string) ||
      '';

    if (!uid) {
      res.status(401).json({ error: 'Pengguna belum terautentikasi.' });
      return;
    }

    let memberSnap: admin.firestore.DocumentSnapshot;
    if (familyId) {
      memberSnap = await db.collection('family_members').doc(uid).get();
      if (!memberSnap.exists || memberSnap.get('familyId') !== familyId) {
        res.status(403).json({ error: 'Anda bukan anggota keluarga yang sah untuk ruang keluarga ini.' });
        return;
      }
    } else {
      memberSnap = await db.collection('family_members').doc(uid).get();
      if (!memberSnap.exists) {
        res.status(403).json({ error: 'Profil keanggotaan keluarga tidak ditemukan.' });
        return;
      }
    }

    const role = memberSnap.get('role') as 'ADMIN' | 'FAMILY_MEMBER';
    const status = memberSnap.get('status') as string;
    if (status !== 'ACTIVE') {
      res.status(403).json({ error: 'Status keanggotaan keluarga tidak aktif.' });
      return;
    }
    if (requireAdmin && role !== 'ADMIN') {
      res.status(403).json({ error: 'Operasi ini hanya diizinkan untuk Administrator keluarga.' });
      return;
    }

    req.familyId = memberSnap.get('familyId');
    req.memberRole = role;
    next();
  } catch (err) {
    console.error('Membership check error:', err);
    res.status(500).json({ error: 'Gagal memverifikasi hak akses keluarga.' });
  }
}

function deriveAesKey(): Buffer {
  return crypto.createHash('sha256').update(TOKEN_ENCRYPTION_KEY).digest();
}

function encryptToken(plain: string): string {
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv('aes-256-gcm', deriveAesKey(), iv);
  const encrypted = Buffer.concat([cipher.update(plain, 'utf8'), cipher.final()]);
  const tag = cipher.getAuthTag();
  return `${iv.toString('base64url')}.${tag.toString('base64url')}.${encrypted.toString('base64url')}`;
}

function decryptToken(payload: string): string {
  const parts = payload.split('.');
  if (parts.length !== 3) throw new Error('Format token terenkripsi tidak valid');
  const [ivB64, tagB64, dataB64] = parts;
  const decipher = crypto.createDecipheriv(
    'aes-256-gcm',
    deriveAesKey(),
    Buffer.from(ivB64, 'base64url')
  );
  decipher.setAuthTag(Buffer.from(tagB64, 'base64url'));
  const plain = Buffer.concat([
    decipher.update(Buffer.from(dataB64, 'base64url')),
    decipher.final(),
  ]);
  return plain.toString('utf8');
}

function secretIdForFamily(familyId: string): string {
  const clean = familyId.replace(/[^a-zA-Z0-9_-]/g, '_');
  return `olh-drive-refresh-${clean}`;
}

async function storeRefreshTokenSecret(familyId: string, refreshToken: string): Promise<void> {
  if (USE_SECRET_MANAGER && secretClient) {
    const parent = `projects/${PROJECT_ID}`;
    const secretId = secretIdForFamily(familyId);
    const secretName = `${parent}/secrets/${secretId}`;

    try {
      await secretClient.getSecret({ name: secretName });
    } catch {
      await secretClient.createSecret({
        parent,
        secretId,
        secret: {
          replication: { automatic: {} },
        },
      });
    }

    await secretClient.addSecretVersion({
      parent: secretName,
      payload: {
        data: Buffer.from(refreshToken, 'utf8'),
      },
    });
    return;
  }

  // Default (tanpa billing): simpan terenkripsi AES-256-GCM pada koleksi server-only `drive_secrets`
  await db.collection('drive_secrets').doc(familyId).set({
    familyId,
    encryptedRefreshToken: encryptToken(refreshToken),
    updatedAt: FieldValue.serverTimestamp(),
  });
}

async function getRefreshTokenSecret(familyId: string): Promise<string | null> {
  if (USE_SECRET_MANAGER && secretClient) {
    const secretName = `projects/${PROJECT_ID}/secrets/${secretIdForFamily(familyId)}/versions/latest`;
    try {
      const [version] = await secretClient.accessSecretVersion({ name: secretName });
      const token = version.payload?.data?.toString('utf8')?.trim();
      return token || null;
    } catch {
      return null;
    }
  }

  try {
    const snap = await db.collection('drive_secrets').doc(familyId).get();
    const encrypted = snap.get('encryptedRefreshToken') as string | undefined;
    if (!encrypted) return null;
    return decryptToken(encrypted);
  } catch {
    return null;
  }
}

async function deleteRefreshTokenSecret(familyId: string): Promise<void> {
  if (USE_SECRET_MANAGER && secretClient) {
    const secretName = `projects/${PROJECT_ID}/secrets/${secretIdForFamily(familyId)}`;
    try {
      await secretClient.deleteSecret({ name: secretName });
    } catch {
      // Ignore if already absent
    }
    return;
  }

  try {
    await db.collection('drive_secrets').doc(familyId).delete();
  } catch {
    // Ignore if already absent
  }
}

function createOAuthClient() {
  if (!OAUTH_CLIENT_ID || !OAUTH_CLIENT_SECRET || !OAUTH_REDIRECT_URI) {
    throw new Error('Konfigurasi OAuth Google Drive (Client ID/Secret/Redirect URI) belum diatur di server.');
  }
  return new google.auth.OAuth2(OAUTH_CLIENT_ID, OAUTH_CLIENT_SECRET, OAUTH_REDIRECT_URI);
}

async function getAuthorizedDriveClient(familyId: string): Promise<{ drive: drive_v3.Drive; oauth2: InstanceType<typeof google.auth.OAuth2> }> {
  const refreshToken = await getRefreshTokenSecret(familyId);
  if (!refreshToken) {
    throw new Error('Google Drive keluarga belum terhubung atau refresh token tidak ditemukan di Secret Manager.');
  }
  const oauth2 = createOAuthClient();
  oauth2.setCredentials({ refresh_token: refreshToken });
  // Trigger refresh check proactively
  await oauth2.getAccessToken();
  const drive = google.drive({ version: 'v3', auth: oauth2 });
  return { drive, oauth2 };
}

function signOAuthState(payload: { nonce: string; familyId: string; uid: string; exp: number }): string {
  const encoded = Buffer.from(JSON.stringify(payload)).toString('base64url');
  const sig = crypto.createHmac('sha256', OAUTH_STATE_SECRET).update(encoded).digest('base64url');
  return `${encoded}.${sig}`;
}

function verifyOAuthState(state: string): { nonce: string; familyId: string; uid: string; exp: number } | null {
  const parts = state.split('.');
  if (parts.length !== 2) return null;
  const [encoded, sig] = parts;
  const expected = crypto.createHmac('sha256', OAUTH_STATE_SECRET).update(encoded).digest('base64url');
  const sigBuf = Buffer.from(sig);
  const expectedBuf = Buffer.from(expected);
  if (sigBuf.length !== expectedBuf.length || !crypto.timingSafeEqual(sigBuf, expectedBuf)) {
    return null;
  }
  const parsed = JSON.parse(Buffer.from(encoded, 'base64url').toString('utf8'));
  if (!parsed || typeof parsed.exp !== 'number' || Date.now() > parsed.exp) {
    return null;
  }
  return parsed;
}

async function findOrCreateFolder(
  drive: drive_v3.Drive,
  name: string,
  parentId?: string
): Promise<string> {
  const escapedName = name.replace(/'/g, "\\'");
  const parentClause = parentId ? ` and '${parentId}' in parents` : '';
  const query = `name = '${escapedName}' and mimeType = 'application/vnd.google-apps.folder' and trashed = false${parentClause}`;

  const existing = await drive.files.list({
    q: query,
    fields: 'files(id, name)',
    spaces: 'drive',
    pageSize: 5,
  });

  if (existing.data.files && existing.data.files.length > 0 && existing.data.files[0].id) {
    return existing.data.files[0].id;
  }

  const created = await drive.files.create({
    requestBody: {
      name,
      mimeType: 'application/vnd.google-apps.folder',
      parents: parentId ? [parentId] : undefined,
    },
    fields: 'id',
  });

  if (!created.data.id) {
    throw new Error(`Gagal membuat folder Drive: ${name}`);
  }
  return created.data.id;
}

async function ensureFamilyDriveFolders(drive: drive_v3.Drive, familyId: string) {
  const rootFolderId = await findOrCreateFolder(drive, ROOT_FOLDER_NAME);
  const folderIds: Record<string, string> = {};

  for (const sub of SUBFOLDERS) {
    folderIds[sub.key] = await findOrCreateFolder(drive, sub.name, rootFolderId);
  }

  await db.collection('families').doc(familyId).set(
    {
      driveConnected: true,
      driveRootFolderId: rootFolderId,
      driveFolderIds: folderIds,
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  // Sync family_albums slots if present or create defaults
  const familySnap = await db.collection('families').doc(familyId).get();
  const memberUids = (familySnap.get('memberUids') as string[]) || [];

  const batch = db.batch();
  for (const sub of SUBFOLDERS) {
    const albumRef = db.collection('family_albums').doc(`${familyId}_${sub.key}`);
    const existingAlbum = await albumRef.get();
    batch.set(
      albumRef,
      {
        familyId,
        createdBy: existingAlbum.exists ? existingAlbum.get('createdBy') : (familySnap.get('createdBy') || ''),
        memberUids,
        name: sub.label,
        folderKey: sub.key,
        mediaCount: existingAlbum.exists ? (existingAlbum.get('mediaCount') || 0) : 0,
        driveFolderId: folderIds[sub.key],
        createdAt: existingAlbum.exists ? existingAlbum.get('createdAt') : FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  }
  await batch.commit();

  return { rootFolderId, folderIds };
}

/**
 * Trusted Backend Family Bootstrap:
 * Creates initial family and assigns ADMIN role exclusively via server-side verification.
 * Never grants ADMIN if a family already exists on the workspace unless caller is the existing admin.
 */
app.post('/family/bootstrap', requireFirebaseAuth, async (req: AuthedRequest, res: Response) => {
  try {
    const uid = req.uid!;
    const email = (req.userEmail || '').toLowerCase();
    const displayName = (req.body?.displayName as string) || req.userName || 'Sofyan Hadi';
    const familyName = (req.body?.familyName as string) || 'Our Little Home';

    const existingMember = await db.collection('family_members').doc(uid).get();
    if (existingMember.exists) {
      res.json({
        familyId: existingMember.get('familyId'),
        role: existingMember.get('role'),
        message: 'Akun sudah terdaftar dalam ruang keluarga.',
      });
      return;
    }

    // Security check: if INITIAL_ADMIN_EMAIL is configured, enforce exact match for initial admin bootstrap
    if (INITIAL_ADMIN_EMAIL && email !== INITIAL_ADMIN_EMAIL) {
      res.status(403).json({
        error: 'Hanya administrator yang ditunjuk yang dapat melakukan aktivasi keluarga pertama. Gunakan kode undangan untuk bergabung sebagai Anggota Keluarga.',
      });
      return;
    }

    // Check if an active family already exists (single-family home protection)
    const existingFamilies = await db.collection('families').limit(1).get();
    if (!existingFamilies.empty) {
      res.status(409).json({
        error: 'Ruang keluarga sudah dibuat oleh Administrator. Silakan minta kode undangan untuk bergabung sebagai Anggota Keluarga.',
      });
      return;
    }

    const familyRef = db.collection('families').doc('our_little_home');
    const batch = db.batch();

    batch.set(familyRef, {
      name: familyName,
      createdBy: uid,
      memberUids: [uid],
      driveConnected: false,
      driveEmail: '',
      driveRootFolderId: '',
      driveFolderIds: {},
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    batch.set(db.collection('family_members').doc(uid), {
      uid,
      familyId: familyRef.id,
      displayName,
      role: 'ADMIN',
      relationLabel: 'Ayah / Administrator',
      status: 'ACTIVE',
      memberUids: [uid],
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    // Seed Alshamira child profile automatically on family bootstrap (matches firestore.rules)
    batch.set(db.collection('baby_profiles').doc('alshamira_profile'), {
      familyId: familyRef.id,
      createdBy: uid,
      memberUids: [uid],
      fullName: 'Alshamira',
      nickname: 'Shamira',
      gender: 'PEREMPUAN',
      birthDateMillis: Date.now() - 180 * 86400000,
      bloodType: 'O',
      notes: 'Putri kecil kesayangan Sofyan & Himmatul',
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    await batch.commit();

    res.status(201).json({
      familyId: familyRef.id,
      role: 'ADMIN',
      message: 'Ruang keluarga Our Little Home dan profil Alshamira berhasil diinisialisasi.',
    });
  } catch (err) {
    console.error('Bootstrap error:', err);
    res.status(500).json({ error: 'Gagal menginisialisasi ruang keluarga di backend.' });
  }
});

// Trusted Role Management (ADMIN-only, works on Spark plan without Cloud Functions)
app.post(
  '/family/member-role',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, true),
  async (req: AuthedRequest, res: Response) => {
    try {
      const targetUid = String(req.body?.targetUid || '').trim();
      const role = String(req.body?.role || '').trim();
      if (!targetUid || (role !== 'ADMIN' && role !== 'FAMILY_MEMBER')) {
        res.status(400).json({ error: 'targetUid dan role (ADMIN | FAMILY_MEMBER) wajib valid.' });
        return;
      }
      const targetRef = db.collection('family_members').doc(targetUid);
      const targetSnap = await targetRef.get();
      if (!targetSnap.exists || targetSnap.get('familyId') !== req.familyId) {
        res.status(404).json({ error: 'Anggota keluarga tidak ditemukan di ruang keluarga ini.' });
        return;
      }
      await targetRef.update({ role, updatedAt: FieldValue.serverTimestamp() });
      res.json({ ok: true, targetUid, role });
    } catch (err) {
      console.error('Update role error:', err);
      res.status(500).json({ error: 'Gagal mengubah peran anggota keluarga.' });
    }
  }
);

// 1. POST /drive/connect
app.post(
  '/drive/connect',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, true),
  async (req: AuthedRequest, res: Response) => {
    try {
      const oauth2 = createOAuthClient();
      const nonce = crypto.randomBytes(16).toString('hex');
      const state = signOAuthState({
        nonce,
        familyId: req.familyId!,
        uid: req.uid!,
        exp: Date.now() + 15 * 60 * 1000, // 15 minutes
      });

      // Persist nonce for one-time OAuth state validation
      await db.collection('oauth_states').doc(nonce).set({
        familyId: req.familyId!,
        uid: req.uid!,
        createdAt: FieldValue.serverTimestamp(),
        used: false,
      });

      const authUrl = oauth2.generateAuthUrl({
        access_type: 'offline',
        prompt: 'consent',
        include_granted_scopes: true,
        scope: [DRIVE_SCOPE, 'https://www.googleapis.com/auth/userinfo.email'],
        state,
      });

      res.json({ authUrl, state });
    } catch (err: any) {
      console.error('Drive connect error:', err);
      res.status(500).json({ error: err.message || 'Gagal membuat tautan OAuth Google Drive.' });
    }
  }
);

// 2. GET /drive/oauth/callback
app.get('/drive/oauth/callback', async (req: Request, res: Response) => {
  try {
    const code = (req.query.code as string) || '';
    const state = (req.query.state as string) || '';
    const oauthErr = req.query.error as string | undefined;

    if (oauthErr) {
      res.status(400).send(`<html><body><h2>Otorisasi dibatalkan: ${oauthErr}</h2></body></html>`);
      return;
    }

    if (!code || !state) {
      res.status(400).send('<html><body><h2>Parameter OAuth tidak lengkap.</h2></body></html>');
      return;
    }

    const parsedState = verifyOAuthState(state);
    if (!parsedState) {
      res.status(400).send('<html><body><h2>OAuth state tidak valid atau telah kedaluwarsa.</h2></body></html>');
      return;
    }

    const stateDocRef = db.collection('oauth_states').doc(parsedState.nonce);
    const stateDoc = await stateDocRef.get();
    if (!stateDoc.exists || stateDoc.get('used') === true) {
      res.status(400).send('<html><body><h2>OAuth state sudah pernah digunakan atau tidak ditemukan.</h2></body></html>');
      return;
    }
    await stateDocRef.update({ used: true, usedAt: FieldValue.serverTimestamp() });

    const oauth2 = createOAuthClient();
    const { tokens } = await oauth2.getToken(code);
    if (!tokens.refresh_token) {
      res.status(400).send(
        '<html><body><h2>Refresh token tidak diterima. Pastikan menyetujui akses offline (prompt=consent).</h2></body></html>'
      );
      return;
    }

    // Store refresh token exclusively in Google Secret Manager
    await storeRefreshTokenSecret(parsedState.familyId, tokens.refresh_token);

    oauth2.setCredentials(tokens);
    const drive = google.drive({ version: 'v3', auth: oauth2 });
    const about = await drive.about.get({ fields: 'user(emailAddress)' });
    const driveEmail = about.data.user?.emailAddress || '';

    const { rootFolderId, folderIds } = await ensureFamilyDriveFolders(drive, parsedState.familyId);
    await db.collection('families').doc(parsedState.familyId).set(
      {
        driveConnected: true,
        driveEmail,
        driveRootFolderId: rootFolderId,
        driveFolderIds: folderIds,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    res.status(200).send(`
      <!doctype html>
      <html lang="id">
      <head><meta charset="utf-8"><title>Our Little Home - Drive Terhubung</title></head>
      <body style="font-family:sans-serif;background:#FFF9F6;color:#442B35;padding:32px;text-align:center;">
        <h2 style="color:#9D657B;">Google Drive Keluarga Terhubung</h2>
        <p>Akun: <strong>${driveEmail}</strong></p>
        <p>5 folder album standar <em>Our Little Home/</em> telah disiapkan. Anda dapat menutup halaman ini dan kembali ke aplikasi.</p>
      </body>
      </html>
    `);
  } catch (err) {
    console.error('OAuth callback error:', err);
    res.status(500).send('<html><body><h2>Gagal memproses otorisasi Google Drive.</h2></body></html>');
  }
});

// 3. POST /drive/disconnect
app.post(
  '/drive/disconnect',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, true),
  async (req: AuthedRequest, res: Response) => {
    try {
      const familyId = req.familyId!;
      const refreshToken = await getRefreshTokenSecret(familyId);
      if (refreshToken) {
        try {
          const oauth2 = createOAuthClient();
          await oauth2.revokeToken(refreshToken);
        } catch {
          // Best-effort revoke
        }
      }
      await deleteRefreshTokenSecret(familyId);
      await db.collection('families').doc(familyId).set(
        {
          driveConnected: false,
          driveEmail: '',
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      res.status(204).send();
    } catch (err) {
      console.error('Disconnect error:', err);
      res.status(500).json({ error: 'Gagal memutuskan Google Drive.' });
    }
  }
);

// 4. GET /drive/status
app.get(
  '/drive/status',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, false),
  async (req: AuthedRequest, res: Response) => {
    try {
      const familyId = req.familyId!;
      const familySnap = await db.collection('families').doc(familyId).get();
      const refreshToken = await getRefreshTokenSecret(familyId);

      if (!refreshToken) {
        res.json({
          connected: false,
          driveEmail: null,
          rootFolderId: familySnap.get('driveRootFolderId') || null,
          folderIds: familySnap.get('driveFolderIds') || {},
          message: 'Google Drive belum dihubungkan.',
        });
        return;
      }

      const { drive } = await getAuthorizedDriveClient(familyId);
      const about = await drive.about.get({ fields: 'user(emailAddress)' });
      const driveEmail = about.data.user?.emailAddress || familySnap.get('driveEmail') || '';

      res.json({
        connected: true,
        driveEmail,
        rootFolderId: familySnap.get('driveRootFolderId') || null,
        folderIds: familySnap.get('driveFolderIds') || {},
        message: 'Koneksi Google Drive aktif.',
      });
    } catch (err: any) {
      console.error('Status error:', err);
      res.json({
        connected: false,
        driveEmail: null,
        rootFolderId: null,
        folderIds: {},
        message: err.message || 'Gagal memeriksa status Google Drive.',
      });
    }
  }
);

// 5. POST /drive/create-folders
app.post(
  '/drive/create-folders',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, true),
  async (req: AuthedRequest, res: Response) => {
    try {
      const { drive } = await getAuthorizedDriveClient(req.familyId!);
      const result = await ensureFamilyDriveFolders(drive, req.familyId!);
      res.json(result);
    } catch (err: any) {
      console.error('Create folders error:', err);
      res.status(500).json({ error: err.message || 'Gagal membuat struktur folder Google Drive.' });
    }
  }
);

// 6. POST /drive/upload (Resumable / streamed multipart via googleapis with retry)
app.post(
  '/drive/upload',
  requireFirebaseAuth,
  uploadMiddleware.single('file'),
  (req, res, next) => requireFamilyMember(req, res, next, false),
  async (req: AuthedRequest, res: Response) => {
    const uploadedFile = req.file;
    try {
      if (!uploadedFile) {
        res.status(400).json({ error: 'File tidak ditemukan dalam payload upload.' });
        return;
      }
      const familyId = req.familyId!;
      const folderKey = (req.body.folderKey as string) || '03_FAMILY_MEMORIES';
      let driveFolderId = (req.body.driveFolderId as string) || '';
      const caption = (req.body.caption as string) || '';

      const { drive } = await getAuthorizedDriveClient(familyId);

      if (!driveFolderId) {
        const familySnap = await db.collection('families').doc(familyId).get();
        const existingMap = (familySnap.get('driveFolderIds') as Record<string, string>) || {};
        driveFolderId = existingMap[folderKey] || '';
        if (!driveFolderId) {
          const synced = await ensureFamilyDriveFolders(drive, familyId);
          driveFolderId = synced.folderIds[folderKey] || synced.rootFolderId;
        }
      }

      const fileName = uploadedFile.originalname || path.basename(uploadedFile.path);
      const mimeType = uploadedFile.mimetype || 'application/octet-stream';

      // Retry wrapper around Google Drive V3 resumable upload
      let createdFile: drive_v3.Schema$File | null = null;
      let lastError: any = null;
      for (let attempt = 1; attempt <= 3; attempt++) {
        try {
          const response = await drive.files.create(
            {
              requestBody: {
                name: fileName,
                description: caption || undefined,
                parents: [driveFolderId],
                appProperties: {
                  familyId,
                  folderKey,
                  uploadedBy: req.uid!,
                },
              },
              media: {
                mimeType,
                body: fs.createReadStream(uploadedFile.path),
              },
              fields: 'id, name, mimeType, size, parents',
            },
            {
              // Resumable upload chunking for large photos/videos
              onUploadProgress: () => {},
            }
          );
          createdFile = response.data;
          break;
        } catch (err) {
          lastError = err;
          if (attempt < 3) {
            await new Promise((r) => setTimeout(r, attempt * 800));
          }
        }
      }

      if (!createdFile || !createdFile.id) {
        throw lastError || new Error('Upload ke Google Drive gagal.');
      }

      // IMPORTANT: Never grant public permissions (`anyone`). Private family Drive access only.
      res.status(201).json({
        driveFileId: createdFile.id,
        fileName: createdFile.name || fileName,
        mimeType: createdFile.mimeType || mimeType,
        sizeBytes: Number(createdFile.size || uploadedFile.size || 0),
        driveFolderId,
      });
    } catch (err: any) {
      console.error('Upload error:', err);
      res.status(500).json({ error: err.message || 'Gagal mengunggah media ke Google Drive.' });
    } finally {
      if (uploadedFile?.path && fs.existsSync(uploadedFile.path)) {
        fs.unlinkSync(uploadedFile.path);
      }
    }
  }
);

async function streamPrivateDriveFile(
  req: AuthedRequest,
  res: Response,
  asAttachment: boolean
) {
  try {
    const fileId = String(req.params.id || '');
    const familyId = req.familyId!;

    // Validate media belongs to this family in Firestore or Drive appProperties
    const mediaQuery = await db
      .collection('family_media')
      .where('familyId', '==', familyId)
      .where('driveFileId', '==', fileId)
      .limit(1)
      .get();

    const { drive } = await getAuthorizedDriveClient(familyId);
    const meta = await drive.files.get({
      fileId,
      fields: 'id, name, mimeType, size, appProperties',
    });

    const appFamilyId = meta.data.appProperties?.familyId;
    if (mediaQuery.empty && appFamilyId && appFamilyId !== familyId) {
      res.status(403).json({ error: 'File Drive bukan milik keluarga Anda.' });
      return;
    }

    const fileName = meta.data.name || `${fileId}.bin`;
    const mimeType = meta.data.mimeType || 'application/octet-stream';

    res.setHeader('Content-Type', mimeType);
    if (asAttachment) {
      res.setHeader('Content-Disposition', `attachment; filename="${encodeURIComponent(fileName)}"`);
    } else {
      res.setHeader('Content-Disposition', `inline; filename="${encodeURIComponent(fileName)}"`);
    }

    const driveStream = await drive.files.get(
      { fileId, alt: 'media' },
      { responseType: 'stream' }
    );

    (driveStream.data as NodeJS.ReadableStream).pipe(res);
  } catch (err: any) {
    console.error('Stream media error:', err);
    res.status(err?.code === 404 ? 404 : 500).json({
      error: err?.message || 'Gagal mengakses media privat dari Google Drive.',
    });
  }
}

// 7. GET /drive/media/:id
app.get(
  '/drive/media/:id',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, false),
  (req, res) => streamPrivateDriveFile(req, res, false)
);

// 8. GET /drive/download/:id
app.get(
  '/drive/download/:id',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, false),
  (req, res) => streamPrivateDriveFile(req, res, true)
);

// 9. DELETE /drive/media/:id
app.delete(
  '/drive/media/:id',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, false),
  async (req: AuthedRequest, res: Response) => {
    try {
      const fileId = String(req.params.id || '');
      const familyId = req.familyId!;

      const { drive } = await getAuthorizedDriveClient(familyId);
      const meta = await drive.files.get({
        fileId,
        fields: 'id, appProperties',
      });

      const appFamilyId = meta.data.appProperties?.familyId;
      if (appFamilyId && appFamilyId !== familyId) {
        res.status(403).json({ error: 'Tidak diizinkan menghapus file keluarga lain.' });
        return;
      }

      await drive.files.delete({ fileId });
      res.status(204).send();
    } catch (err: any) {
      console.error('Delete media error:', err);
      res.status(500).json({ error: err?.message || 'Gagal menghapus file di Google Drive.' });
    }
  }
);

function resolveNotificationChannelId(moduleKey: string): string {
  switch (moduleKey.toLowerCase()) {
    case 'love_corner':
    case 'time_capsule':
      return 'family_love_capsule_v1';
    case 'baby_journal':
      return 'family_alshamira_updates_v1';
    default:
      return 'family_couple_chat_v1';
  }
}

// 10. POST /notifications/push (Relay FCM instant push notification within verified family)
app.post(
  '/notifications/push',
  requireFirebaseAuth,
  (req, res, next) => requireFamilyMember(req, res, next, false),
  async (req: AuthedRequest, res: Response) => {
    try {
      const familyId = req.familyId!;
      const callerUid = req.uid!;
      const requestedTargets = Array.isArray(req.body?.recipientUids)
        ? (req.body.recipientUids as unknown[])
            .map((v) => String(v || '').trim())
            .filter(Boolean)
        : [];
      const title = String(req.body?.title || 'Our Little Home').slice(0, 120);
      const body = String(req.body?.body || 'Ada kabar baru di rumah kita.').slice(0, 400);
      const moduleKey = String(req.body?.moduleKey || 'couple_chat').slice(0, 40);
      const senderName = String(req.body?.senderName || req.userName || 'Pasangan').slice(0, 80);
      const messageType = String(req.body?.messageType || '').slice(0, 40);
      const notificationId = String(req.body?.notificationId || `relay_${Date.now()}`).slice(0, 120);

      const familySnap = await db.collection('families').doc(familyId).get();
      const familyMembers = ((familySnap.get('memberUids') as string[]) || []).filter(Boolean);
      const allowedSet = new Set(familyMembers);

      const targets = (requestedTargets.length > 0 ? requestedTargets : familyMembers)
        .filter((uid) => uid !== callerUid && allowedSet.has(uid));

      if (targets.length === 0) {
        res.json({ ok: true, sentCount: 0 });
        return;
      }

      const tokenOwnerPairs: Array<{ uid: string; token: string }> = [];
      for (const targetUid of targets) {
        const userSnap = await db.collection('users').doc(targetUid).get();
        const userTokens = ((userSnap.get('fcmTokens') as string[]) || []).filter(Boolean);
        for (const t of userTokens) {
          tokenOwnerPairs.push({ uid: targetUid, token: t });
        }
      }

      const uniqueTokens = Array.from(new Set(tokenOwnerPairs.map((p) => p.token)));
      if (uniqueTokens.length === 0) {
        res.json({ ok: true, sentCount: 0 });
        return;
      }

      const channelId = resolveNotificationChannelId(moduleKey);
      const multicastRes = await admin.messaging().sendEachForMulticast({
        tokens: uniqueTokens,
        notification: { title, body },
        android: {
          priority: 'high',
          notification: {
            channelId,
            sound: 'default',
          },
        },
        data: {
          moduleKey,
          title,
          body,
          senderName,
          messageType,
          notificationId,
        },
      });

      // Clean up invalid/unregistered FCM tokens
      const invalidTokens = new Set<string>();
      multicastRes.responses.forEach((resp, idx) => {
        const code = resp.error?.code;
        if (
          code === 'messaging/registration-token-not-registered' ||
          code === 'messaging/invalid-registration-token'
        ) {
          invalidTokens.add(uniqueTokens[idx]);
        }
      });

      if (invalidTokens.size > 0) {
        const affectedUids = Array.from(
          new Set(tokenOwnerPairs.filter((p) => invalidTokens.has(p.token)).map((p) => p.uid))
        );
        for (const uid of affectedUids) {
          const tokensToRemove = tokenOwnerPairs
            .filter((p) => p.uid === uid && invalidTokens.has(p.token))
            .map((p) => p.token);
          if (tokensToRemove.length > 0) {
            await db.collection('users').doc(uid).update({
              fcmTokens: FieldValue.arrayRemove(...tokensToRemove),
              updatedAt: FieldValue.serverTimestamp(),
            });
          }
        }
      }

      res.json({ ok: true, sentCount: multicastRes.successCount });
    } catch (err: any) {
      console.error('Push relay error:', err);
      res.status(500).json({ error: err?.message || 'Gagal mengirim push notification.' });
    }
  }
);

const PORT = Number(process.env.PORT || 7860);
if (!process.env.VERCEL) {
  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Our Little Home Drive API listening on 0.0.0.0:${PORT} (DB: ${DATABASE_ID})`);
  });
}

export default app;
