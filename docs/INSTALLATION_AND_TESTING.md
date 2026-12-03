# Panduan Instalasi & Deploy 100% Gratis Tanpa Kartu Kredit — Our Little Home

Dokumen ini menjelaskan cara menjalankan aplikasi Android **Our Little Home** (`com.sofyan.ourlittlehome`) **100% gratis tanpa kartu kredit / tanpa mengaktifkan billing (Firebase Spark Plan + Render.com Free Tier)**, serta opsi Cloud Run bagi yang memakai Google Cloud Billing.

---

## 1. Mengapa Bisa 100% Gratis Tanpa Billing?

- **Firebase Auth & Firestore (Spark Plan — Gratis, Tanpa Kartu Kredit)**:
  - Menampung Google Sign-In serta seluruh modul rumah tangga (*Dashboard, Planner, Keuangan, Baby Journal Alshamira, Family Memories metadata, My Home, Love Corner, My Journal*).
- **Backend Drive & Bootstrap (`backend/cloud-run-drive`) di Render.com Free Tier (Gratis, Tanpa Kartu Kredit)**:
  - Menggunakan **Firebase Service Account JSON** (gratis di Spark Plan) untuk memverifikasi Firebase ID Token.
  - Refresh token Google Drive dienkripsi dengan **AES-256-GCM** di server dan disimpan pada koleksi server-only Firestore `drive_secrets` (terblokir total untuk akses klien Android lewat `firestore.rules`), sehingga **tidak membutuhkan Google Secret Manager / Cloud Run Billing**.

---

## 2. Langkah Deploy Backend Gratis di Render.com (Tanpa Kartu Kredit)

### A. Ambil Service Account JSON dari Firebase Console (Gratis)
1. Buka [Firebase Console](https://console.firebase.google.com/) > pilih project **`gen-lang-client-0466201348`**.
2. Klik ikon gir **Project Settings > Service accounts**.
3. Klik **Generate new private key** > unduh file `.json`.
4. Salin seluruh isi file JSON tersebut (atau encode ke Base64 1 baris).

### B. Buat OAuth Client ID (Web Application) di Google Cloud Console (Gratis)
*(Aktifkan Google Drive API di Google Cloud Console **tidak memerlukan billing/kartu kredit**.)*
1. Buka Google Cloud Console (`gen-lang-client-0466201348`) > **APIs & Services > Library** > cari **Google Drive API** > **Enable**.
2. Buka **APIs & Services > Credentials > Create Credentials > OAuth client ID**.
3. Pilih Application type: **Web application**.
4. Simpan **Client ID** dan **Client Secret**.

### C. Deploy ke Render.com (Gratis Tanpa Kartu Kredit)
1. Push/ekspor repositori ini ke **GitHub**.
2. Daftar/login gratis di [Render.com](https://render.com/) (tanpa perlu memasukkan kartu kredit).
3. Pilih **New > Blueprint** (menggunakan file `backend/cloud-run-drive/render.yaml`) atau **New > Web Service**:
   - **Root Directory**: `backend/cloud-run-drive`
   - **Runtime**: `Node`
   - **Plan**: `Free`
   - **Build Command**: `npm install && npm run build`
   - **Start Command**: `npm start`
4. Isi **Environment Variables** berikut di Render:
   - `GOOGLE_CLOUD_PROJECT` = `gen-lang-client-0466201348`
   - `FIRESTORE_DATABASE_ID` = `ai-studio-android-ourlittl-344cf49c-6714-49f5-b9b3-e040bab1d1e6`
   - `USE_SECRET_MANAGER` = `false`
   - `FIREBASE_SERVICE_ACCOUNT_JSON` = *(paste isi JSON Service Account atau Base64-nya)*
   - `GOOGLE_OAUTH_CLIENT_ID` = *(Client ID Web App)*
   - `GOOGLE_OAUTH_CLIENT_SECRET` = *(Client Secret Web App)*
   - `TOKEN_ENCRYPTION_KEY` = *(teks acak minimal 32 karakter)*
   - `OAUTH_STATE_SECRET` = *(teks acak minimal 32 karakter)*
   - `INITIAL_ADMIN_EMAIL` = `sofyanandreas1234@gmail.com`
5. Setelah Render selesai deploy, salin URL service Render Anda (misal `https://our-little-home-drive.onrender.com`).
6. Tambahkan env var di Render:
   - `GOOGLE_OAUTH_REDIRECT_URI` = `https://our-little-home-drive.onrender.com/drive/oauth/callback`
7. Kembali ke **Google Cloud Console > Credentials > OAuth Client ID (Web)**, tambahkan ke **Authorized redirect URIs**:
   - `https://our-little-home-drive.onrender.com/drive/oauth/callback`

---

## 3. Isi `CLOUD_RUN_DRIVE_BASE_URL` di AI Studio

1. Buka panel **Secrets** di sidebar **Google AI Studio**.
2. Tambahkan secret:
   - **Key**: `CLOUD_RUN_DRIVE_BASE_URL`
   - **Value**: `https://our-little-home-drive.onrender.com`
3. Verifikasi di browser dengan membuka `https://our-little-home-drive.onrender.com/healthz` -> pastikan muncul:
   `{"status":"ok","service":"our-little-home-drive","tokenStorage":"firestore_encrypted"}`

*(Catatan Free Tier Render: server gratis Render "tertidur" jika tidak dipakai ~15 menit, sehingga request pertama setelah tidur membutuhkan ~20–40 detik untuk bangun, lalu berjalan normal.)*

---

## 3B. Opsi Gratis 100% Tanpa Kartu Kredit: Vercel (Hobby Plan)

Jika Render meminta verifikasi kartu kredit pada akun Anda, gunakan **Vercel Hobby Plan (`vercel.com`)** yang **100% gratis tanpa kartu kredit sama sekali** dan mendukung folder `backend/cloud-run-drive` secara langsung:

1. Push proyek ini ke **GitHub** (lewat menu **Push to GitHub** di AI Studio).
2. Daftar/login gratis di [vercel.com](https://vercel.com/) menggunakan akun **GitHub** Anda (tidak diminta kartu kredit).
3. Klik **Add New → Project** → pilih repositori GitHub Anda.
4. Pada pengaturan **Configure Project**:
   - **Root Directory**: klik **Edit**, pilih `backend/cloud-run-drive`
   - **Framework Preset**: `Other`
5. Buka bagian **Environment Variables** dan tambahkan:
   - `GOOGLE_CLOUD_PROJECT` = `gen-lang-client-0466201348`
   - `FIRESTORE_DATABASE_ID` = `ai-studio-android-ourlittl-344cf49c-6714-49f5-b9b3-e040bab1d1e6`
   - `USE_SECRET_MANAGER` = `false`
   - `INITIAL_ADMIN_EMAIL` = `sofyanandreas1234@gmail.com`
   - `FIREBASE_SERVICE_ACCOUNT_JSON` = *(paste isi JSON Service Account Firebase)*
   - `GOOGLE_OAUTH_CLIENT_ID` = *(Client ID OAuth Web App)*
   - `GOOGLE_OAUTH_CLIENT_SECRET` = *(Client Secret OAuth Web App)*
   - `TOKEN_ENCRYPTION_KEY` = *(teks acak ≥ 32 karakter)*
   - `OAUTH_STATE_SECRET` = *(teks acak ≥ 32 karakter)*
6. Klik **Deploy**. Setelah muncul URL (misal `https://our-little-home-drive.vercel.app`), masuk ke **Settings → Environment Variables** di proyek Vercel tersebut dan tambahkan:
   - `GOOGLE_OAUTH_REDIRECT_URI` = `https://<url-vercel-anda>.vercel.app/drive/oauth/callback`
   lalu klik **Redeploy** pada tab **Deployments** agar variabel baru aktif.
7. Buka `https://<url-vercel-anda>.vercel.app/healthz` untuk memastikan `"status": "ok"`, daftarkan `https://<url-vercel-anda>.vercel.app/drive/oauth/callback` di **Google Cloud Console → Authorized redirect URIs**, lalu masukkan `https://<url-vercel-anda>.vercel.app` ke secret `CLOUD_RUN_DRIVE_BASE_URL` di **AI Studio**.

---

## 4. Opsi Alternatif: Cloud Run + Secret Manager (Jika Memakai GCP Billing)

Jika Anda nanti ingin memakai Cloud Run + Google Secret Manager (`USE_SECRET_MANAGER=true`):
```bash
cd backend/cloud-run-drive
gcloud run deploy our-little-home-drive \
  --source . \
  --region asia-southeast2 \
  --project gen-lang-client-0466201348 \
  --allow-unauthenticated \
  --set-env-vars="USE_SECRET_MANAGER=true,GOOGLE_CLOUD_PROJECT=gen-lang-client-0466201348,FIRESTORE_DATABASE_ID=ai-studio-android-ourlittl-344cf49c-6714-49f5-b9b3-e040bab1d1e6,GOOGLE_OAUTH_CLIENT_ID=...,GOOGLE_OAUTH_CLIENT_SECRET=...,GOOGLE_OAUTH_REDIRECT_URI=...,OAUTH_STATE_SECRET=...,INITIAL_ADMIN_EMAIL=sofyanandreas1234@gmail.com"
```

---

## 5. Pengujian Security Rules & Alur Pengguna

Jalankan uji aturan keamanan Firestore (memerlukan Firebase CLI Emulator):
```bash
firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
```

Urutan pengujian di aplikasi:
1. **Sofyan (`ADMIN`)**: Login Google -> ketuk **Aktivasi via Backend Terpercaya** (`POST /family/bootstrap`) -> masuk ke Dashboard & cek profil **Alshamira**.
2. **Koneksi Google Drive**: Buka **Settings > Penyimpanan Cloud (Google Drive)** -> **Connect Google Drive** -> **Check Connection** -> **Sync Storage**.
3. **Himmatul (`FAMILY_MEMBER`)**: Sofyan membuat kode undangan di **Pengaturan** -> Himmatul login Google -> masukkan kode `OLH-XXXXXX`.
4. **Privasi**: Catatan *My Journal* (`PRIVATE`) dan *My Finance* (`PRIVATE`) tidak dapat dilihat oleh pasangan maupun Admin.
