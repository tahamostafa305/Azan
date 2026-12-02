# حزمة التجهيز الكاملة لرفع التطبيق على متجر Google Play
# Taha Azan & Quran (طه أذان وقرآن)

يحتوي هذا الدليل على جميع البيانات والنصوص والإقرارات المحدّثة والمطابقة لسياسات **Google Play** الجاهزة للنسخ واللصق داخل **Google Play Console**.

---

## 1. مفتاح التوقيع (Upload Keystore) وبصمات Firebase

* **الاسم المستعار (Alias):** `upload`
* **توقيع الحزمة:** يستخدم المشروع ملف `keystore.properties` المحلي (مضاف إلى `.gitignore` ويحوي `storeFile` و `storePassword` و `keyAlias` و `keyPassword`) أو متغيرات البيئة الآمنة (`KEYSTORE_PATH` و `STORE_PASSWORD` و `KEY_ALIAS` و `KEY_PASSWORD`) مع ملف `my-upload-key.jks` المحلي خارج Git (مضاف مسبقاً إلى `.gitignore`).

> [!IMPORTANT]
> **أمان مفتاح التوقيع:**
> 1. لا ترفع ملف `keystore.properties` أو كلمات مرور مفتاح التوقيع إلى Git أبداً.
> 2. احتفظ بنسخة احتياطية مشفّرة من ملف الـ Keystore خارج مجلد المشروع، لأنه في حال فقدانه ستحتاج لطلب إعادة تعيين المفتاح من دعم Google Play.

### خطوة إلزامية لعمل تسجيل الدخول بحساب Google على نسخة المتجر:
بعد رفع أول حزمة `.aab` وتفعيل **Play App Signing** في Google Play Console:
1. افتح **Google Play Console** ➔ **Setup** ➔ **App signing**.
2. انسخ بصمتَي **SHA-1** و **SHA-256** من قسم **App signing key certificate** (وكذلك من **Upload key certificate**).
3. أضف البصمات في **Firebase Console** ➔ **Project Settings** ➔ **Your Apps (`com.taha.azanquran`)** ➔ **Add fingerprint**.
4. تأكد من تفعيل **Crashlytics** ونشر قواعد **Firestore** (`firestore.rules`) في المشروع.

---

## 2. الروابط القانونية (صفحات الويب الجاهزة)
تم تجهيز الصفحات داخل مجلد `public/` بتصميم متجاوب يدعم العربية والإنجليزية:
* **سياسة الخصوصية:** `public/privacy.html` (متطابقة مع `public/index.html` وتتضمن الإفصاح عن Firebase Crashlytics وجميع الصلاحيات بدقة).
* **طلب حذف الحساب والبيانات:** `public/delete-account.html` (مطابقة لسياسة حذف الحساب في Google Play).

### النشر عبر GitHub Pages:
يتم نشر صفحات `public/` مباشرةً عبر **GitHub Pages** على المستودع الرسمي:
* **رابط سياسة الخصوصية:** `https://tahamostafa305.github.io/Azan/privacy.html`
* **رابط طلب حذف الحساب:** `https://tahamostafa305.github.io/Azan/delete-account.html`

> تأكد من فتح الرابطين في المتصفح والتأكد أنهما يعملان قبل إرسال التطبيق للمراجعة في Play Console.

---

## 3. تصاميم وأصول المتجر (Store Assets)
المتوفّر جاهزاً داخل مجلد `store_assets/`:
1. **أيقونة التطبيق (App Icon):** `store_assets/store_icon_512.png` (512 × 512 بكسل PNG).
2. **صورة الغلاف الترويجية (Feature Graphic):** `store_assets/feature_graphic_1024x500.png` (1024 × 500 بكسل PNG).

المطلوب تجهيزه من هاتفك أو المحاكي قبل النشر:
3. **لقطات شاشة الهاتف (Phone Screenshots):** من 2 إلى 8 صور (نسبة 9:16 مثل 1080×1920 أو 1080×2400) تعرض: الشاشة الرئيسية ومواقيت الصلاة، المصحف والتجويد، القبلة، الأذكار والسبحة، وإعدادات الأذان.
4. **فيديو قصير للمراجعة (30–60 ثانية، غير مدرج على YouTube):** يوضح ظهور شاشة الأذان الكاملة وتشغيل القرآن/الإذاعة في الخلفية مع إشعار التحكم (قد يطلبه مراجعو Google Play لإقرار `USE_FULL_SCREEN_INTENT` و `FOREGROUND_SERVICE_MEDIA_PLAYBACK`).

---

## 4. نصوص صفحة المتجر (Store Listing Text)

### أ) باللغة العربية:
* **اسم التطبيق (App Title - 27 حرفاً من 30):**
  ```text
  طه أذان وقرآن: مواقيت وقبلة
  ```
* **الوصف القصير (Short Description - 76 حرفاً من 80):**
  ```text
  مواقيت الصلاة الدقيقة، تنبيهات الأذان، المصحف، القبلة بالواقع المعزز، والأذكار.
  ```
* **الوصف الكامل (Full Description):**
  ```text
  تطبيق "طه أذان وقرآن" رفيقك اليومي للعبادة بمظهر عصري هادئ وتجربة متكاملة مصممة بعناية فائقة لحماية البطارية ودون أي إعلانات مزعجة.

  🌙 أبرز مميزات التطبيق:
  • مواقيت الصلاة الدقيقة: حساب دقيق وموثوق لجميع دول ومدن العالم وفق المذاهب المعتمدة (الشافعي والحنفي) وطرق الحساب العالمية المعتمدة.
  • تنبيهات الأذان المخصصة: أصوات أذان نقية لكبار المؤذنين (مكة المكرمة، المدينة المنورة، الأقصى الشريف، عبد الباسط، المنشاوي، العفاسي، وغيرها).
  • شاشة الأذان الكاملة: عرض تنبيه الأذان ومواقيت الصلاة على شاشة القفل مع ميزة القلب للصامت (Flip to Silence) والإسكات التلقائي أثناء الصلاة.
  • المصحف الشريف وأحكام التجويد: قراءة القرآن الكريم بالرسم العثماني مع تلوين أحكام التجويد، تفاسير ميسرة، وحفظ تلقائي لعلامات القراءة وعلامات الآيات.
  • الاستماع للقرآن بدون إنترنت: استمع إلى تلاوات خاشعة لمشاهير القراء مع إمكانية تحميل السور للاستماع أوفلاين والتحكم الكامل بالصوت في الخلفية.
  • إذاعة القرآن الكريم: بث مباشر متواصل لأشهر إذاعات القرآن الكريم حول العالم بجودة عالية وثبات فائق.
  • بوصلة القبلة بالواقع المعزز (AR): تحديد اتجاه الكعبة المشرفة بدقة فائقة عبر الكاميرا والمستشعرات مع معايرة المجال المغناطيسي.
  • حصن المسلم والأذكار اليومية: أذكار الصباح والمساء، أذكار النوم والاستيقاظ، وأدعية مأثورة مع تنبيهات مخصصة.
  • سبحة إلكترونية ذكية: عداد تسبيح متطور يدعم التفاعل اللمسي (Haptic Feedback)، حفظ الأهداف اليومية، وسجل الأذكار.
  • أدوات إسلامية متكاملة: حاسبة الزكاة الدقيقة، محول التاريخ الهجري والميلادي، دليل ومواقيت الصيام، وخريطة المساجد القريبة.
  • ودجات الشاشة الرئيسية: ودجات متنوعة وأنيقة لعرض مواقيت الصلوات القادمة، الآية اليومية، ومشغل الراديو مباشرة من شاشتك.
  • مزامنة سحابية آمنة: إمكانية حفظ علاماتك وسجلاتك ومزامنتها بأمان عبر حساب Google دون مشاركة أي بيانات مع أطراف خارجية.

  تطبيق "طه" صُمم ليكون وسيلتك الميسرة للتقرب إلى الله تعالى والالتزام بصلاتك في وقتها.
  ```

### ب) باللغة الإنجليزية (English Listing):
* **App Title (29 chars):**
  ```text
  Taha Azan & Quran: Prayer Time
  ```
* **Short Description (73 chars):**
  ```text
  Accurate prayer times, custom Azan alerts, Holy Quran reader, and AR Qibla.
  ```
* **Full Description:**
  ```text
  Taha Azan & Quran is your comprehensive Islamic companion, designed with modern Material 3 aesthetics, rich OLED dark mode, and zero intrusive ads.

  🌟 Key Features:
  • Accurate Prayer Times: Offline calculation using verified worldwide methods (MWL, ISNA, Egypt, Makkah, Karachi) with Shafi'i & Hanafi Asr juridical options.
  • Authentic Azan Alerts: Beautiful human voices from Makkah, Madinah, Al-Aqsa, Alafasy, Abdul Basit, Al-Minshawi, and more with full-screen lock screen display.
  • Holy Quran with Tajweed: Uthmani script Mushaf reader with color-coded Tajweed rules, bookmarks, offline audio downloads, and verse-by-verse Tafsir.
  • Live Quran Radio: Continuous high-definition streaming of global Quran radio stations with background media notification controls.
  • Augmented Reality (AR) Qibla: Precise 3D Qibla compass using real-time camera overlay and geomagnetic declination correction.
  • Hisn Al-Muslim Athkar: Daily morning, evening, and bedtime remembrances with customizable reminders.
  • Smart Digital Tasbih: Tactile haptic feedback, custom dhikr goals, and daily streak tracking.
  • Islamic Utilities: Accurate Zakat calculator, Hijri-Gregorian calendar converter, Sunnah fasting tracker, and nearby mosques locator.
  • Home Screen Widgets: Sleek widgets for next prayer countdown, daily inspiration ayah, and Quran radio quick control.
  • Private Cloud Sync: Securely backup your bookmarks and worship logs with your Google Account via Firebase.
  ```

---

## 5. نصوص إقرارات الصلاحيات الحساسة (Google Play Justifications)

### 1. إقرار `SCHEDULE_EXACT_ALARM`:
* **Use Case:** `Alarms and Timers`
* **Justification:**
  > "The app is an Islamic prayer time and Azan reminder application. Exact alarms are required to trigger prayer call notifications and FullScreenAzan alerts at precise astronomical times (Fajr, Dhuhr, Asr, Maghrib, Isha) without delay, ensuring users fulfill their religious obligations punctually."

### 2. إقرار `USE_FULL_SCREEN_INTENT` (Android 14+):
* **Core Purpose:** `Alarm / Incoming Call Display`
* **Justification:**
  > "FullScreenAzanActivity is launched only when a scheduled prayer time alarm triggers while the device screen is locked, functioning exactly as an alarm clock to wake or alert the user with the visual Azan call and one-tap silence/snooze controls."

### 3. إقرار `FOREGROUND_SERVICE_MEDIA_PLAYBACK`:
* **Core Purpose:** `Audio & Media Playback`
* **Justification:**
  > "The app provides continuous background playback of Holy Quran recitations, live 24/7 Quran radio stations, and Azan audio alerts. The foreground service displays persistent media notification controls (Play, Pause, Next Ayah, Previous Ayah, Stop) compliant with Play media requirements."

### 4. إقرار `SYSTEM_ALERT_WINDOW` (الأذكار العائمة — اختياري):
* **Core Purpose:** `Optional User-Enabled Floating Dhikr Overlay`
* **Justification:**
  > "The permission is strictly optional and disabled by default. Only when the user explicitly toggles 'Floating Athkar' in Settings and grants overlay access via Android System Settings does the app display a lightweight, dismissible dhikr reminder pill over other apps."

### 5. إقرار `ACCESS_NOTIFICATION_POLICY` (الوضع الصامت التلقائي أثناء الصلاة — اختياري):
* **Core Purpose:** `Optional Auto-Silent / Mosque Quiet Mode (Do Not Disturb)`
* **Justification:**
  > "The permission is strictly optional and disabled by default. When enabled by the user, the app temporarily toggles Do Not Disturb / Silent mode during scheduled prayer windows or via the Quick Settings Mosque Quiet Tile, and automatically restores the user's prior ringer/DND filter afterward."

### 6. إقرار `CAMERA` (القبلة بالواقع المعزز AR — اختياري):
* **Core Purpose:** `On-Device Real-Time Augmented Reality Qibla Overlay`
* **Justification:**
  > "Camera access is requested at runtime only if the user chooses the AR Qibla compass mode. Camera frames are rendered locally in real time behind the directional Qibla indicator and are never captured, saved, or uploaded."

---

## 6. استبيان أمان البيانات (Data Safety Form Answers)

| البيانات (Data Type) | هل تُجمع؟ | هل تُشارك؟ | مشفرة أثناء النقل؟ | الغرض الأساسي |
| :--- | :---: | :---: | :---: | :--- |
| **Location (الموقع التقريبي/الدقيق)** | نعم (اختياري أثناء الاستخدام — يُعالج محلياً، ويُرسل لـ Overpass/OSM عند البحث عن المساجد القريبة، وتُحفظ إحداثيات المدينة فقط عند تفعيل النسخ السحابي) | لا (لا يُشارك لأغراض إعلانية) | نعم (HTTPS) | حساب مواقيت الصلاة والقبلة والمساجد القريبة ومزامنة إعدادات المدينة (App Functionality) |
| **Personal Info (الاسم/الإيميل/معرف المستخدم UID)** | نعم (فقط عند تسجيل الدخول الاختياري بـ Google أو الانضمام لغرفة ختمة جماعية) | لا (الاسم/المعرف مرئي فقط لأعضاء نفس غرفة الختمة الجماعية) | نعم (HTTPS) | تسجيل الدخول، المزامنة السحابية، وتنسيق غرف الختمة الجماعية (Account Management / App Functionality) |
| **App Activity (سجلات العبادات، علامات المصحف، ومقاييس الاستخدام المجهولة)** | نعم (اختياري فقط: النسخ السحابي عند تسجيل الدخول + تحليلات Firebase Analytics المعطّلة افتراضياً ولا تعمل إلا بعد تفعيل المستخدم من الإعدادات) | لا | نعم (HTTPS) | النسخ الاحتياطي السحابي الشخصي وتحسين جودة التطبيق عند التفعيل الاختياري (App Functionality / Analytics) |
| **App Info & Performance (Crash logs & Integrity Diagnostics)** | نعم (Firebase Crashlytics المعطّل افتراضياً ولا يعمل إلا بعد تفعيل المستخدم من الإعدادات، دون أي بيانات شخصية أو نصوص مستخدم + Firebase App Check / Play Integrity) | لا | نعم (HTTPS) | تشخيص الأعطال عند التفعيل الاختياري وحماية سلامة الخدمة ومنع إساءة الاستخدام (Analytics / Fraud Prevention & Security) |
| **Camera (الكاميرا)** | لا يتم جمع أو رفع أي صور | لا | - | معالجة محلية لحظية فقط لبوصلة الواقع المعزز (AR Qibla) |

* **هل يحتوي التطبيق على إعلانات (Ads)؟** لا (`No`).
* **إمكانية طلب الحذف:** نعم — داخل التطبيق (حسابي ← النسخ الاحتياطي السحابي ← حذف الحساب، ويشمل حذف النسخ السحابية والغرف المملوكة ومغادرة الغرف المنضم إليها) وعبر رابط الويب (`delete-account.html`).
* **تعليمات الوصول للتطبيق (App Access):** جميع المزايا الأساسية تعمل دون تسجيل دخول؛ تسجيل الدخول بحساب Google اختياري للنسخ الاحتياطي السحابي وغرف الختمة الجماعية فقط.

---

## 7. قوائم فحص Wear OS و Android Auto

### أ) قائمة فحص Wear OS (`:wear` — `gradle :wear:bundleRelease`):
1. في **Google Play Console** ➔ **Release** ➔ **Setup** ➔ **Advanced settings** ➔ **Release types**، فعّل **Wear OS**.
2. ارفع حزمة الساعة الموقعة `wear/build/outputs/bundle/release/wear-release.aab` بنفس معرف الحزمة (`com.taha.azanquran`) ورقم إصدار (`versionCode`) مختلف ومخصص لـ Wear OS.
3. جهّز **لقطات شاشة دائرية لساعة Wear OS** (1:1 بنسبة 384×384 أو 450×450 بكسل على الأقل) تعرض:
   * شاشة الصلاة القادمة والعد التنازلي.
   * جدول مواقيت اليوم (مع دعم التمرير بالتاج الدوار Rotary Crown).
   * بوصلة القبلة والسبحة الرقمية.
   * بطاقة الساعة (Wear Tile) وملحق واجهة الساعة (Complication).
4. تأكد من اجتياز اختبار Wear OS Quality Guidelines: أهداف لمس لا تقل عن `48dp`، خلفية OLED سوداء نقية، وتحديث فوري للبطاقة عند تغيير التسبيح أو تلقي تنبيه الأذان.

### ب) قائمة فحص Android Auto (`QuranMediaPlaybackService` / MediaBrowserService):
1. في **Google Play Console** ➔ **Release** ➔ **Setup** ➔ **Advanced settings** ➔ **Release types**، فعّل **Android Auto** (فئة Media App).
2. تحقق عبر **Desktop Head Unit (DHU)** من:
   * تصفح شجرة الصوتيات (إذاعات القرآن وتلاوات السور) دون تداخل بصري أو أكثر من 4 مستويات تصفح.
   * عمل أوامر التشغيل، الإيقاف المؤقت، التالي، السابق، والبحث الصوتي مع بقاء الخدمة (`MediaSession`) قابلة للاستئناف بعد الإيقاف المؤقت.
   * عدم عرض أي تنبيهات مشتتة للانتباه أو نوافذ منبثقة على شاشة السيارة.

---

## 8. بناء حزم AAB النهائية وقائمة الفحص الإلزامية قبل الإرسال

1. **استخراج الحزم الموقّعة (`.aab`):**
   * تطبيق الهاتف: `gradle :app:bundleRelease` ➔ `app/build/outputs/bundle/release/app-release.aab` (يتضمن `base` ~17 MB + حزمة الأصول `mushaf_pages_pack` بنمط `fast-follow` بحجم ~52.5 MB لصفحات المصحف الـ 604).
   * تطبيق الساعة: `gradle :wear:bundleRelease` ➔ `wear/build/outputs/bundle/release/wear-release.aab` (حجم `base` ~1.3 MB).
2. **إضافة بصمات Play App Signing إلى Firebase Console (إلزامي):**
   * بعد رفع أول حزمة وتفعيل **Play App Signing**، أضف بصمات **SHA-1** و **SHA-256** (لشهادتَي App Signing و Upload) في **Firebase Console** لكي يعمل **Google Sign-In** و **Play Integrity (App Check)** بنجاح على أجهزة المستخدمين.
3. **تنظيف الحزم القديمة من `app/google-services.json`:**
   * قبل النشر العام، احذف التطبيقات الأربعة القديمة/الموروثة غير المستخدمة من مشروع Firebase وأعد تنزيل `app/google-services.json` بحيث يحتوي فقط على `com.taha.azanquran` (ومعرّفات التطبيقات النشطة).
4. **التحقق من روابط صفحات الخصوصية وحذف الحساب على GitHub Pages:**
   * تأكد من مطابقة الروابط المنشورة (`https://tahamostafa305.github.io/Azan/privacy.html` و `https://tahamostafa305.github.io/Azan/delete-account.html`) مع ما هو مُدخل في `Store Listing` و `App Content` داخل Google Play Console.
5. **تجربة نسخة Release (المُقلَّصة بـ R8 Full Mode) على هاتف فعلي وساعة Wear OS:**
   * اختبر الأذان وشاشة القفل، المصحف (صفحات WebP)، تسجيل الدخول بـ Google، النسخ الاحتياطي، غرف الختمة الجماعية، الراديو، القبلة، ومزامنة Wear OS.
6. **الاختبار المغلق (Closed Testing):** إذا كان حساب Google Play Developer شخصياً جديداً، أكمل 14 يوماً متواصلة مع 12 مختبراً على الأقل قبل تقديم طلب الإنتاج (Production).

