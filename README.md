# Taha Azan (طه أذان)

An offline-first, ad-free Islamic companion for **Android (API 24–36)**, **Wear OS (API 30–36)**, and **Android Auto**, built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore**, **Media3**, and **Firebase**.

## التنزيل والتثبيت (Download & Install)

التطبيق مش منزّل على Google Play، وبيتوزّع من صفحة الإصدارات على GitHub، عشان كده أول تثبيت بيطلب منك تسمح بالتثبيت من مصدر غير معروف.

**تطبيق الموبايل:** نزّل [`app-release.apk`](https://github.com/tahamostafa305/Azan/releases/latest/download/app-release.apk) — الحجم ظاهر بجوار الملف على صفحة الإصدار. ده ملف تطبيق الأندرويد العادي، وبيتثبّت على الموبايل والتابلت.

> **مش ده ملف الساعة:** الملف التاني في نفس صفحة الإصدار، `wear-release.apk`، هو تطبيق **Wear OS** للساعة بس، ومش بيتثبّت على الموبايل.

خطوات التثبيت لأول مرة:
1. نزّل `app-release.apk` من اللينك اللي فوق، أو من صفحة [أحدث إصدار](https://github.com/tahamostafa305/Azan/releases/latest).
2. لو ظهرت رسالة «تثبيت تطبيقات غير معروفة» أو «من مصدر غير معروف»: اضغط **الإعدادات** اللي في الرسالة، وفعّل السماح للمتصفح أو مدير الملفات اللي بتنزّل منه، وبعدين ارجع واضغط **تثبيت**.
3. لو ظهر Play Protect وقال إن التطبيق «مش معروف» أو «غير آمن»: اضغط **More details** ← **Install anyway** (التفاصيل ← تثبيت على أي حال). الرسالة دي بتظهر مع أي تطبيق مش من Google Play.
4. لو ظهر «التطبيق لم يتم تثبيته» أو خطأ في التوقيع: معناها عندك نسخة قديمة موقّعة بمفتاح مختلف. شيلها الأول (الإعدادات ← التطبيقات ← طه أذان ← إلغاء التثبيت)، وبعدها ثبّت الملف الجديد. وتقدر ترجّع بياناتك بعد التثبيت من ملف النسخة الاحتياطية `taha_azan_backup.json` (الإعدادات ← النسخ الاحتياطي).

بعد التثبيت مش محتاج تنزّل الملفات يدويًا كل مرة: التطبيق بيدوّر على التحديث على GitHub، وبيعرض «الجديد في التحديث»، وبعد ما يحمّل التحديث بيطلب منك موافقة على التثبيت.

## Core Features
- **Offline Prayer Times & High-Latitude Support**: Powered by `com.batoulapps.adhan` across 8 calculation methods (MWL, ISNA, Egypt, Umm al-Qura/Makkah, Karachi, Tehran, Singapore, Gulf), Shafi'i & Hanafi Asr juristic methods, DST wall-clock handling, and transparent polar-day/polar-night fallback estimation.
- **Reliable Azan & Reminder Notifications**: Full-screen lock-screen Azan, foreground media playback service (`mediaPlayback`), interactive **Azan Health Check** with OEM background guidance, quiet-hours-aware missed-Azan recovery summary, per-prayer pre-Azan & Iqamah human voice alerts, Morning/Evening Athkar, Tahajjud, Friday Surah Al-Kahf, Daily Ayah/Hadith, and periodic Salawat/Ayah reminders using stable name-based raw resource URIs.
- **Offline Madina Mushaf & Quran Audio**: Full 604-page Madina Mushaf offline viewer with in-app offline pack download UI, synchronized verse highlighting during recitation, multilingual offline Tafsir (Arabic, English, Urdu, French, Turkish, Indonesian, Bengali), visible toolbar word-by-word translation mode, Riyad as-Salihin (with live download progress & in-screen retry) & Forty Nawawi Hadith library, bookmarks, Hifz review, and offline reciter downloads.
- **Qibla Compass (2D & AR)**, **Hisn Al-Muslim Athkar**, **5-Prayer Commitment Streak**, **Smart Tasbeeh**, **Zakat Calculator**, **Hijri Calendar**, **Mosque Quiet Mode (DND)**, **Home Widgets (including Big 4×2 & 4×4 Live Countdown Widgets with Per-Widget Themes & Match App Settings)**, and **Wear OS Companion** (Tiles, Complications, Qibla, Tasbeeh, and two-way Azan silence).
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

## Adding New Downloadable Muezzin Sound Packs
Taha Azan supports manifest-driven downloadable muezzin sound packs verified by SHA-256 before installation into app-private storage (`files/muezzin_packs/`). By default the app fetches:
`https://github.com/tahamostafa305/Azan/releases/download/sounds/manifest.json`

### `sounds/manifest.json` Format
```json
{
  "version": 1,
  "packs": [
    {
      "id": "unique_pack_id",
      "nameAr": "أذان الشيخ ...",
      "nameEn": "Sheikh ... Azan",
      "muezzinNameAr": "الشيخ ...",
      "muezzinNameEn": "Sheikh ...",
      "fileUrl": "https://github.com/tahamostafa305/Azan/releases/download/sounds/azan_example.mp3",
      "sizeBytes": 512000,
      "sha256": "<64-char-lowercase-hex-sha256>",
      "isShortClip": false,
      "bundledRawResName": null
    }
  ]
}
```
- `id`, `fileUrl`, and `sha256` are mandatory; entries missing any of them are ignored.
- `bundledRawResName` is optional (set to the `res/raw` name if bundled in the APK, or `null` for download-only packs).
- `isShortClip` marks short Takbeer/chime clips (`true`) vs full Azan recordings (`false`).

### Computing SHA-256 & File Size
- **Linux / macOS:**
  ```bash
  sha256sum azan_example.mp3
  stat -c%s azan_example.mp3   # Linux (use `stat -f%z` on macOS)
  ```
- **Windows (PowerShell):**
  ```powershell
  (Get-FileHash -Path .\azan_example.mp3 -Algorithm SHA256).Hash.ToLower()
  (Get-Item .\azan_example.mp3).Length
  ```

### Publishing a New Sound Pack to the `sounds` GitHub Release
1. Encode or verify the authentic MP3 recording (never synthesize or alter attribution).
2. Compute its exact byte size (`sizeBytes`) and SHA-256 digest (`sha256`).
3. Append the new entry to [`sounds/manifest.json`](sounds/manifest.json) and commit it.
4. Create or edit the GitHub Release tagged **`sounds`** (`https://github.com/tahamostafa305/Azan/releases/tag/sounds`) and upload both the new `.mp3` asset and the updated `manifest.json` asset.
5. In the app, open **Settings → Muezzin Sound Packs (`أصوات المؤذنين`)** and tap Refresh to download, SHA-256 verify, preview, and assign the sound per prayer.

## Legal & Google Play Readiness
- Privacy Policy: `public/privacy.html` (synced with `public/index.html`, hosted on GitHub Pages at `https://tahamostafa305.github.io/Azan/privacy.html`)
- Account Deletion Page: `public/delete-account.html` (hosted on GitHub Pages at `https://tahamostafa305.github.io/Azan/delete-account.html`)
- Submission Checklist & Data Safety Answers: `GOOGLE_PLAY_SUBMISSION_KIT.md`
- Release Notes & Repair Log: `CHANGELOG.md`
