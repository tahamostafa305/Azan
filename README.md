# Taha Azan & Quran (طه أذان وقرآن) — v3.4.0

An offline-first, ad-free Islamic companion for **Android (API 24–36)**, **Wear OS (API 30–36)**, and **Android Auto**, built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore**, **Media3**, and **Firebase**.

## Core Features
- **Offline Prayer Times & High-Latitude Support**: Powered by `com.batoulapps.adhan` across 8 calculation methods (MWL, ISNA, Egypt, Umm al-Qura/Makkah, Karachi, Tehran, Singapore, Gulf), Shafi'i & Hanafi Asr juristic methods, DST wall-clock handling, and transparent polar-day/polar-night fallback estimation.
- **Reliable Azan & Reminder Notifications**: Full-screen lock-screen Azan, foreground media playback service (`mediaPlayback`), interactive **Azan Health Check** with OEM background guidance, quiet-hours-aware missed-Azan recovery summary, per-prayer pre-Azan & Iqamah human voice alerts, Morning/Evening Athkar, Tahajjud, Friday Surah Al-Kahf, Daily Ayah/Hadith, and periodic Salawat/Ayah reminders using stable name-based raw resource URIs.
- **Offline Madina Mushaf & Quran Audio**: Full 604-page Madina Mushaf offline viewer with in-app offline pack download UI, synchronized verse highlighting during recitation, Tafsir, bookmarks, Hifz review, and offline reciter downloads.
- **Qibla Compass (2D & AR)**, **Hisn Al-Muslim Athkar**, **5-Prayer Commitment Streak**, **Smart Tasbeeh**, **Zakat Calculator**, **Hijri Calendar**, **Mosque Quiet Mode (DND)**, **Home Widgets (including Big 4×2 & 4×4 Live Countdown Widgets)**, and **Wear OS Companion** (Tiles, Complications, Qibla, Tasbeeh, and two-way Azan silence).
- **Privacy-First Telemetry**: Zero ads. **Firebase Analytics** and **Firebase Crashlytics** are both **disabled by default** in `AndroidManifest.xml` and DataStore, with separate opt-in toggles in Settings and PII/user-text sanitization.
- **Optional Cloud Backup & Group Khatmah**: Google Sign-In via Jetpack Credential Manager + Cloud Firestore protected by owner-only and member-scoped security rules and Firebase App Check (Play Integrity on Google Play installs, reCAPTCHA fallback for sideloaded GitHub Releases APKs).

## Build & Verification

> Note: Never commit signing keystores, `keystore.properties`, passwords, or API keys to Git. Configure release signing locally via a gitignored `keystore.properties` file in the repository root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) or via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). When no release keystore is configured, release builds still run cleanly without signing so R8/ProGuard verification succeeds in CI and local forks.

### Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest
```

### Run Android Lint
```bash
./gradlew :app:lintDebug
```

### Run Firestore Security Rules Tests (Local Emulator)
Requires Node.js 22+ and JDK 21+ (for `firebase-tools` Firestore Emulator):
```bash
npm ci
npm run test:rules
```

### Build Release Bundles (`.aab`) & GitHub Releases OTA APKs
With `keystore.properties` or signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) configured:
```bash
./gradlew :app:bundleRelease :wear:bundleRelease
```
For direct **GitHub Releases OTA** distribution (sideloaded APKs outside Google Play), build the signed release APK (`./gradlew :app:assembleRelease`) and attach it to a tagged GitHub Release. The in-app OTA updater verifies release metadata and HTTPS downloads from GitHub Releases before invoking the Android package installer.

### Automatic GitHub Releases Workflow (Optional Secrets)
Pushing a semantic version tag (`v*.*.*`) or manually running `.github/workflows/release.yml` automatically builds `:app:assembleRelease` and `:wear:assembleRelease` and publishes the APKs to GitHub Releases. Configure the following optional repository secrets in **Settings → Secrets and variables → Actions** for signed, Firebase-enabled release builds:
- `KEYSTORE_BASE64`: Base64-encoded contents of your release keystore (`my-upload-key.jks`).
- `STORE_PASSWORD`: Keystore password.
- `KEY_PASSWORD`: Signing key password.
- `GOOGLE_SERVICES_JSON_BASE64`: Base64-encoded contents of `app/google-services.json`.

## Legal & Google Play Readiness
- Privacy Policy: `public/privacy.html` (synced with `public/index.html`, hosted on GitHub Pages at `https://tahamostafa305.github.io/Azan/privacy.html`)
- Account Deletion Page: `public/delete-account.html` (hosted on GitHub Pages at `https://tahamostafa305.github.io/Azan/delete-account.html`)
- Submission Checklist & Data Safety Answers: `GOOGLE_PLAY_SUBMISSION_KIT.md`
- Release Notes & Repair Log: `CHANGELOG.md`
