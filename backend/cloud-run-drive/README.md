---
title: Our Little Home Drive API
emoji: 🏡
colorFrom: pink
colorTo: green
sdk: docker
app_port: 7860
pinned: false
---

# Our Little Home — Backend API (Hugging Face Spaces)

Backend Express/TypeScript untuk sinkronisasi Google Drive API V3 & aktivasi keluarga **Our Little Home** (`com.sofyan.ourlittlehome`).

## Cara Deploy Gratis di Hugging Face Spaces (Tanpa Kartu Kredit)

1. Buat akun di [huggingface.co](https://huggingface.co/) lalu klik **+ New Space**.
2. Isi **Space name** (misal: `our-little-home-drive`), pilih **Docker** (template **Blank**), lalu pilih **Private** atau **Public** dan klik **Create Space**.
3. Unggah seluruh isi folder `backend/cloud-run-drive/` ke Space tersebut:
   - `README.md` (file ini)
   - `Dockerfile`
   - `package.json`
   - `tsconfig.json`
   - folder `src/` (berisi `index.ts`)
4. Di tab **Settings** Space Anda → bagian **Variables and secrets**, tambahkan:
   - **Variables (Public)**:
     - `GOOGLE_CLOUD_PROJECT` = `gen-lang-client-0466201348`
     - `FIRESTORE_DATABASE_ID` = `ai-studio-android-ourlittl-344cf49c-6714-49f5-b9b3-e040bab1d1e6`
     - `USE_SECRET_MANAGER` = `false`
     - `INITIAL_ADMIN_EMAIL` = `sofyanandreas1234@gmail.com`
   - **Secrets (Rahasia)**:
     - `FIREBASE_SERVICE_ACCOUNT_JSON` = *(isi file JSON Service Account Firebase)*
     - `GOOGLE_OAUTH_CLIENT_ID` = *(Client ID Web App dari Google Cloud Console)*
     - `GOOGLE_OAUTH_CLIENT_SECRET` = *(Client Secret Web App dari Google Cloud Console)*
     - `TOKEN_ENCRYPTION_KEY` = *(teks acak minimal 32 karakter)*
     - `OAUTH_STATE_SECRET` = *(teks acak minimal 32 karakter)*
     - `GOOGLE_OAUTH_REDIRECT_URI` = `https://USERNAME-SPACE_NAME.hf.space/drive/oauth/callback`
5. Setelah status Space berubah menjadi **Running**, buka URL Space (`https://USERNAME-SPACE_NAME.hf.space/healthz`) di browser dan pastikan muncul JSON `"status": "ok"`.
6. Masukkan URL Space (`https://USERNAME-SPACE_NAME.hf.space`) ke secret `CLOUD_RUN_DRIVE_BASE_URL` di **Google AI Studio**, dan tambahkan `https://USERNAME-SPACE_NAME.hf.space/drive/oauth/callback` ke **Authorized redirect URIs** di Google Cloud Console.
