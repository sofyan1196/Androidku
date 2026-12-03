---
title: Our Little Home Drive API
emoji: 🏡
colorFrom: pink
colorTo: green
sdk: gradio
sdk_version: 5.9.1
app_file: app.py
pinned: false
---

# Our Little Home — Backend API (Gradio Free Space)

Backend FastAPI + Gradio (Gratis di Hugging Face Spaces) untuk sinkronisasi Google Drive API V3 & aktivasi keluarga **Our Little Home** (`com.sofyan.ourlittlehome`).

## Cara Deploy Gratis (Pilih SDK Gradio → Blank + CPU basic Free)

1. Di halaman **Settings → Space Hardware**, pastikan memilih **CPU basic (Free)** (jangan ZeroGPU).
2. Di tab **Files**, unggah 3 file dari folder `backend/hf-gradio-drive/`:
   - `README.md`
   - `requirements.txt`
   - `app.py`
3. Di tab **Settings → Variables and secrets**, tambahkan:
   - **Variables**:
     - `GOOGLE_CLOUD_PROJECT` = `gen-lang-client-0466201348`
     - `FIRESTORE_DATABASE_ID` = `ai-studio-android-ourlittl-344cf49c-6714-49f5-b9b3-e040bab1d1e6`
     - `INITIAL_ADMIN_EMAIL` = `sofyanandreas1234@gmail.com`
   - **Secrets**:
     - `FIREBASE_SERVICE_ACCOUNT_JSON` = *(paste isi file JSON Service Account dari Firebase Console)*
     - `GOOGLE_OAUTH_CLIENT_ID` = *(Client ID Web App dari Google Cloud Console)*
     - `GOOGLE_OAUTH_CLIENT_SECRET` = *(Client Secret Web App dari Google Cloud Console)*
     - `TOKEN_ENCRYPTION_KEY` = *(teks acak minimal 32 karakter)*
     - `OAUTH_STATE_SECRET` = *(teks acak minimal 32 karakter)*
     - `GOOGLE_OAUTH_REDIRECT_URI` = `https://sofyana-our-little-home-drive.hf.space/drive/oauth/callback`
4. Setelah status menjadi **Running**, buka `https://sofyana-our-little-home-drive.hf.space/healthz` untuk memastikan `"status": "ok"`.
5. Tambahkan `https://sofyana-our-little-home-drive.hf.space/drive/oauth/callback` di **Google Cloud Console → Authorized redirect URIs**, lalu masukkan `https://sofyana-our-little-home-drive.hf.space` ke secret `CLOUD_RUN_DRIVE_BASE_URL` di **AI Studio**.
