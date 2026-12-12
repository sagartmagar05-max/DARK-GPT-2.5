# Dark GPT — AI Studio for Android

Dark GPT is a Kotlin & Jetpack Compose Android AI Studio powered by Firebase AI Logic, Google Sign-In, Cloud Firestore, and bundled LMC/GCam optical camera tuning XML profiles.

## Features

- **AI Chat & Voice Studio (English & Nepali)**: Streaming Gemini responses, voice input/TTS, and conversation sync.
- **AI Photo Studio + LMC/GCam XML Optics**: Generate, edit, remove backgrounds, and enhance photo quality using bundled XML tuning profiles (plus custom `.xml` import).
- **AI Video Studio + Live VFX**: Multi-scene AI video reels, image-to-video, scripts, subtitles, and live optical/particle effects.
- **AI Games & Code Helper**: Playable HTML5 game prototypes, game blueprints, and multi-language code assistance.

## Building & Publishing on Public GitHub

This repository is safe for **public GitHub** (`app/google-services.json`, `.env`, and release keystores are excluded via `.gitignore`).

### Enable Google Sign-In & Firebase in GitHub Actions APKs

1. In your GitHub repository, go to **Settings → Secrets and variables → Actions → New repository secret**.
2. Create a secret named `GOOGLE_SERVICES_JSON` containing the contents of your `app/google-services.json` (raw JSON or base64-encoded).
3. Run the **Build Dark GPT APK** workflow (or push to `main`).
4. Download `Dark-GPT.apk` from **Actions → Dark-GPT-APK** artifact or **Releases**.
