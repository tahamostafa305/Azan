# Taha Azan & Quran (طه أذان وقرآن) — v3.0.0

An offline-first, ad-free Islamic companion for **Android (API 24–36)**, **Wear OS (API 30–36)**, and **Android Auto**, built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore**, **Media3**, and **Firebase**.

## Core Features
- **Offline Prayer Times & High-Latitude Support**: Powered by `com.batoulapps.adhan` across 8 calculation methods (MWL, ISNA, Egypt, Umm al-Qura/Makkah, Karachi, Tehran, Singapore, Gulf), Shafi'i & Hanafi Asr juristic methods, DST wall-clock handling, and transparent polar-day/polar-night fallback estimation.
- **Reliable Azan & Reminder Notifications**: Full-screen lock-screen Azan, foreground media playback service (`mediaPlayback`), per-prayer pre-Azan & Iqamah human voice alerts, Morning/Evening Athkar, Tahajjud, Friday Surah Al-Kahf, Daily Ayah/Hadith, and periodic Salawat/Ayah reminders using stable name-based raw resource URIs.
- **Offline Madina Mushaf & Quran Audio**: Full 604-page Madina Mushaf offline viewer with synchronized verse highlighting during recitation, Tafsir, bookmarks, Hifz review, and offline reciter downloads.
- **Qibla Compass (2D & AR)**, **Hisn Al-Muslim Athkar**, **Smart Tasbeeh**, **Zakat Calculator**, **Hijri Calendar**, **Mosque Quiet Mode (DND)**, **Home Widgets**, and **Wear OS Companion** (Tiles, Complications, Qibla, Tasbeeh, and two-way Azan silence).
- **Privacy-First Telemetry**: Zero ads. **Firebase Analytics** and **Firebase Crashlytics** are both **disabled by default** in `AndroidManifest.xml` and DataStore, with separate opt-in toggles in Settings and PII/user-text sanitization.
- **Optional Cloud Backup & Group Khatmah**: Google Sign-In via Jetpack Credential Manager + Cloud Firestore protected by owner-only and member-scoped security rules and Firebase App Check (Play Integrity in release).

## Build & Verification

> Note: Never commit signing keystores, passwords, or API keys to Git. Use environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) for release signing.

### Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest
```

### Run Android Lint
```bash
./gradlew :app:lintDebug
```

### Run Firestore Security Rules Tests (Local Emulator)
```bash
npm ci
npm run test:rules
```

### Build Release Bundles (`.aab`)
With signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) configured:
```bash
./gradlew :app:bundleRelease :wear:bundleRelease
```

## Legal & Google Play Readiness
- Privacy Policy: `public/privacy.html` (synced with `public/index.html`)
- Account Deletion Page: `public/delete-account.html`
- Submission Checklist & Data Safety Answers: `GOOGLE_PLAY_SUBMISSION_KIT.md`
- Release Notes & Repair Log: `CHANGELOG.md`
