# Changelog

## [4.8.3] — 2027-01-02
- **تنبيه صلاحية الشاشة الكاملة بعد التحديث (`FullScreenIntentNoticeHelper` + `FullScreenIntentNoticeDialog`):** أندرويد ١٤/١٥ بيرجّع `USE_FULL_SCREEN_INTENT` مقفولة بعد تحديث التطبيق، فبقى يظهر تنبيه مرة واحدة بعد التحديث فيه «فعّلها» (بيفتح `openFullScreenIntentSettings`) و«بعدين»
- **إصلاح «أول تحديث ساكت»:** لما `last_seen_version_code` يكون صفر (أول بناء فيه الميزة عند مستخدم قديم) بقى التطبيق يقارن `PackageInfo.lastUpdateTime` بـ`firstInstallTime` عبر `InstallTimes.isUpgrade` (فرق ساعة على الأقل) ويعرض التنبيه برضه بدل ما يتخطّاه
- **إصلاح الفحص اللي بيفشل مفتوح:** `DeviceCompatibilityHelper.canUseFullScreenIntent` بقى `getOrDefault(false)` على API ≥ 34 و`NotificationManager` غير متاح = غير مسموح؛ على ما دون 34 زي ما هو
- **زرار «تفعيل» في «فحص الأذان»:** صف «إذن شاشة الأذان الكاملة» في `AzanSelfCheckCard` بيفتح نفس شاشة الإعدادات (`self_check_fullscreen_row`)
- **اختبارات:** `FullScreenIntentNoticeHelperTest` بقت بتحقن `InstallTimes` صريحة وتغطي الترقية بدون نسخة متخزّنة، والصلاحية المسموحة، والطوابع المجهولة، وحد الساعة
- **الإصدار:** `versionCode 55` / `versionName 4.8.3`

## [4.8.2] — 2027-01-02
- **ويدجت واحد بيتأقلم مع أي مقاس:** رجع الويدجت الرئيسي ويدجت واحد بس في قايمة الاختيار (`NoorAzanWidgetProvider` + `noor_azan_widget_info.xml` بـ`resizeMode="horizontal|vertical"` و`minResizeHeight="70dp"`)، واتشال الـ٣ receivers الثابتة (`BigNextPrayerWidget4x2Provider` / `4x3` / `4x4`) من `AndroidManifest.xml` مع كلاساتهم وملفات `appwidget-provider` بتاعتهم
- **قراءة المقاس الحقيقي وقت التشغيل:** `WidgetSizePlan` بيقرأ `OPTION_APPWIDGET_MIN/MAX_WIDTH/HEIGHT` جوّه `onAppWidgetOptionsChanged` كل مرة ويختار أكبر مقاس محتوى بيدخل في المساحة المتاحة، مش تلات مقاسات متظبطة يدوي
- **الراديو ظاهر دايمًا في كل المقاسات:** شريط أو أزرار راديو القرآن مش بتتشال في أي مقاس، والأيقونات وحجم الحلقة والخط بيتأقلموا تلقائيًا حسب المساحة (`mini 68dp`: أزرار `22/18dp` + حلقة `54dp`، `4×2 104dp`: شريط `26dp` وأزرار `20/18dp` + حلقة `58dp`، `4×3 156dp`: شريط `30dp` وأزرار `24/20dp` + حلقة `96dp`، `4×4 mid/full`: شريط `34dp` وأزرار `28/24dp` + حلقة `130/190dp`)
- **`widget_countdown_mini.xml` جديد:** أصغر مقاس (`68dp`) عشان ويدجت بارتفاع صف واحد؛ الحلقة `56dp` جوّه `padding 6dp` فمستحيل تطلع بره الحدود
- **ميزانية ارتفاعات ثابتة ومربوطة بالـXML:** `WidgetHeightBudget` فيه مجموع كل ارتفاع ثابت في كل layout (`246/272/370` للـ`4x4` و`186/212/284/310` للـ`mid` و`156` و`104` و`68`)، و`AdaptiveCountdownWidgetTest` بيتأكد إن الراديو مش بيتشال أبدًا وإن مفيش مقاس بيطلب ارتفاع أكبر من اللي اللانشر بيديه
- **ملاحظة للمستخدم:** الويدجتات القديمة بالمقاسات التلاتة (٤×٢ / ٤×٣ / ٤×٤) اتحذفت من الشاشة الرئيسية بعد التحديث — ضيف ويدجت «طه أذان» من جديد واسحبه على المقاس اللي تحبه
- **الإصدار:** `versionCode 54` / `versionName 4.8.2`

## [4.8.1] — 2027-01-02
- **رجوع مقاسات الويدجت التلاتة (`4×2` / `4×3` / `4×4`):** إضافة `BigNextPrayerWidget4x2Provider` و`BigNextPrayerWidget4x3Provider` مع ملفات `appwidget-provider` و`previewLayout` و`layout` منفصلة لكل مقاس (`minWidth=250dp`, `minHeight=110/180/250dp`, `resizeMode="horizontal|vertical"`, `updatePeriodMillis="0"`) مع الحفاظ على `widget_big_next_prayer_4x4.xml` كما هي تماماً وعدم كسر الويدجتات الموجودة
- **تصميم منفصل ونظيف لكل مقاس:** `4×2` في صف أفقي واحد (الصلاة القادمة + الوقت + حلقة العدّ التنازلي `84dp` بدون سطر ثالث أو قص للعربي RTL)، و`4×3` بمساحة أوسع وحلقة `124dp` ومسافات متساوية فوق وتحت، بدون أي `ConstraintLayout`
- **تبديل ديناميكي عند تغيير المقاس:** قراءة `OPTION_APPWIDGET_MIN_WIDTH/MAX_WIDTH/MIN_HEIGHT/MAX_HEIGHT` داخل `onAppWidgetOptionsChanged` وتبديل التصميم المناسب وتصغير الخط تلقائياً عند العرض الضيق
- **توافق كل الثيمات:** دعم الـ6 ثيمات + «حسب لون الإعدادات» على التلات مقاسات بتباين WCAG `>= 4.5:1`
- **الإصدار:** `versionCode 53` / `versionName 4.8.1`

## [4.8.0] — 2027-01-01
- **الويدجت بقى مقاس واحد ٤×٤:** توحيد الويدجت الرئيسي على مقاس `4×4` فقط (`resizeMode="none"`, `250×300dp`) مع توسيط المحتوى رأسيًا وتكبير الحلقة (`190dp`) وأيقونات الراديو عشان يستغل المساحة كلها بدل ما كان بيسيب فراغ
- **إزالة مقاسي ٤×٣ و٤×٢ خلاص:** حذف `BigNextPrayerWidget4x2Provider` وملفاته والـ receiver من `AndroidManifest.xml` عشان يظهر مقاس واحد فقط في قايمة اختيار الويدجت
- **إصلاح تنبيه الإقامة المتأخر:** تشديد حارس التأخير لـ ٥ دقايق في `PrayerNotificationService` و`AzanNotificationHelper.showIqamahNotification` مع إعادة الجدولة تلقائيًا على وقت الإقامة الجاي بدل ما يوصل متأخر
- **الإصدار:** `versionCode 52` / `versionName 4.8.0`

## [4.6.1] — 2026-12-30
- **توحيد مستوى كل أصوات الأذان:** إعادة ترميز الـ٢٤ ملف `azan_*.mp3` كلهم إلى mono / 22.05 kHz / 32 kbps CBR مع `loudnorm` على −16 LUFS وسقف true-peak. القياس بعد الترميز: من −15.4 إلى −17.4 LUFS (فرق ٢ LU بدل ٧) وأعلى ذروة −1.5 dBFS بدل +0.5 dB في صوت القاهرة
- **`sounds/manifest.json`:** تحديث `sizeBytes` و`sha256` للـ٢٤ حزمة كلها لتطابق الملفات الجديدة (المعرّفات والأسماء والتسميات زي ما هي)
- **`SOURCES.md` (جديد):** مصدر كل تسجيل بشكل أمين — التسعة الجديدة من prayertime.live بأسماء ملفاتها الأصلية، والخمسة عشر القديمة بدون مصدر مسجّل ومحتاجة تأكيد، ومفيش ترخيص موثّق لأي تسجيل
- **ملاحظات الإصدار:** تصحيح الرقم القديم (١٩ ميجا) وحذف جملة «مستوى صوت موحّد» القديمة اللي كانت مش صحيحة
- **الإصدار:** `versionCode 49` / `versionName 4.6.1` (wear: `100049` / `4.6.1-wear`)

## [4.6.0] — 2026-12-29
- **٩ أصوات أذان جديدة (`AdhanSound`):** عبدالله الذهبي، أبو العينين شعيشع، عادل مالك، أحمد علي، أحمد نعينع، محمود حجازي، محمود الطواخ، عمران منصور، نصر الدين طوبار — إضافة `app/src/main/res/raw/azan_*.mp3` وتسجيلها في `PrayerModels.kt` و`AzanNotificationHelper.rawResIdFor` و`AppStrings.soundLabel` و`soundMetaLabel` (عربي/أردو/إنجليزي) مع حقول `sound*` جديدة بقيمة افتراضية إنجليزية وتعريب في نسخة اللغة العربية
- **تسمية صوت القاهرة باسم صاحبه:** تحديث تسميات حزمة `cairo` في `sounds/manifest.json` إلى «أذان القاهرة التراثي — الشيخ محمد رفعت» / `Cairo Heritage Azan - Sheikh Muhammad Rifaat` بدون أي تغيير في الملف أو الحجم أو الـsha256
- **`sounds/manifest.json`:** إضافة الحزم التسع بـ`sizeBytes` و`sha256` الحقيقية (٢٤ حزمة إجمالاً) وإضافة الملفات التسعة إلى قائمة `files` في `.github/workflows/publish-sounds.yml` حتى يمر فحص CI
- **الإصدار:** `versionCode 48` / `versionName 4.6.0` (wear: `100048` / `4.6.0-wear`)

## [4.5.3] — 2026-12-28
- **إصلاح ترتيب اسم المدينة والدرجة في هيدر الودجتين:** إزالة `android:textDirection="ltr"` من `big4x2_city` / `big4x4_city_hijri` و`android:textDirection="rtl"` من `big4x2_hijri` / `big4x4_hijri` ليعمل الاتجاه التلقائي (`TEXT_DIRECTION_FIRST_STRONG`) مع الحفاظ على `layout_marginEnd` و`setGravity`
- **تحديث الودجت فوراً بعد تعريب المدينة:** استدعاء `NoorAzanWidgetProvider.requestUpdate(appCtx)` مباشرة بعد نجاح `selectCity` في `MainActivity.kt`
- **تكبير زرارين الراديو في ودجت `4×2`:** تكبير صف الراديو إلى `20dp` والأيقونة إلى `12dp` والنص إلى `8.5sp` وزري `play` و`next` إلى `16dp` مع تعديل صف الأوقات إلى `22dp` وحاوية الحلقة إلى `72dp` للحفاظ على توازن ارتفاع `141dp`
- **تحصين قواعد Firestore (`completedCount`):** إضافة `completedJuzCount(m)` وربط `data.completedCount == completedJuzCount(data.juzStatuses)` داخل `isValidKhatmahRoom` مع اختبار سلبي جديد (`Attack 5b`) في `firestore.test.js`

## [4.5.2] — 2026-12-28
- **نصوص الودجت بلغة التطبيق (`widgetString`):** إضافة الهيلبر المشترك `widgetString(context, resId, language)` في `WidgetRadioRowBinder.kt` وتطبيقه على `big4x2_next_prayer_label` و`big4x4_next_prayer_label` و`big4x4_starts_in` وبريفكسات الراديو (`widget_radio_live_prefix`, `widget_radio_connecting_prefix`) حتى لا تعتمد على لغة النظام في اللانشر
- **إصلاح هيدر الودجتين (`4×2` و`4×4`):** إضافة `layout_marginEnd` (`8dp` / `10dp`) وتحديد `textDirection` (`ltr` للمدينة، `rtl` للهجري) مع استدعاء `setGravity` الصريح حسب لغة التطبيق لمنع التصاق التاريخ الهجري باسم المدينة
- **إعادة سطر الراديو الكامل (`WidgetRadioRowBinder.kt`):** إضافة أيقونة الراديو (`ic_widget_radio`) + اسم المحطة (`big4x*_radio_station`) + زر التشغيل/الإيقاف (`big4x*_radio_play`) + زر المحطة التالية (`big4x*_radio_next`) مع ربط مشترك عبر `togglePlayPendingIntent(7411)` و`nextStationPendingIntent(7412)`
- **تعريب اسم المدينة المخزّن عند بداية التطبيق:** إضافة الدالة النقية `needsCityRelocalization` في `LocationService.kt` واستدعاء `reverseGeocode` عند الحاجة (بمهلة `5s`) في `MainActivity.kt` مع حفظ الاسم عبر `SettingsRepository.selectCity`
- **استكمال شغل `v4.4.1` الناقص:** إضافة ماركر الترحيل لمرة واحدة `ui_default_440_applied` في `UiModePreferences.kt`، وحذف `RedesignSettingsRoute` الميّتة وصف السويتش المكرر من `RedesignSettingsScreen.kt` وتحديث `RedesignScreensRenderTest.kt`
- **اختبارات جديدة ومحدّثة:** `V441UiDefaultMigrationTest`، `CityRelocalizationTest`، `WidgetHeaderLayoutTest`، وتحديث `WidgetStringsResourceTest` و`NoorAzanWidgetProviderTest`

## [4.5.1] — 2026-12-28
- **الودجت الرئيسي متكيّف بالتصميم الجديد (`NoorAzanWidgetProvider`):** بناء `RemoteViews` لكل `widgetId` حسب `OPTION_APPWIDGET_MIN_HEIGHT` (أقل من `300dp` → ليوت `4×2`، ومن `300dp` فأكثر → ليوت `4×4`) وإزالة مسار `widget_noor_azan` القديم من الكود مع الإبقاء على ملف XML مؤقتاً لتسهيل الرجوع
- **زرار التحديث في هيدر التصميمين:** إضافة `big4x2_refresh` (`13dp`) و`big4x4_refresh` (`18dp`) في `widget_big_next_prayer_4x2.xml` و`widget_big_next_prayer_4x4.xml` وربطهما بـ`ACTION_MANUAL_REFRESH` وتحديث كل الودجتات في `WidgetActionReceiver` عبر `NoorAzanWidgetProvider.requestUpdate(appContext)`
- **ألوان حلقة التقدّم من الـ palette:** تلوين `big4x2_ring_progress` و`big4x4_ring_progress` في API 31+ باستخدام `setColorStateList` (`setProgressTintList` / `setProgressBackgroundTintList`) وتعديل لون المسار الافتراضي في `widget_ring_progress.xml` إلى `#338B94A6` لوضوحه على الثيمات الفاتحة والداكنة
- **ترتيب لغات الـ Geocoder حسب لغة التطبيق:** إضافة الدالة النقية `geocodeLocales(appLanguage, systemLocale)` في `LocationService.kt` واستخدامها في `reverseGeocode` لإظهار اسم المدينة بالعربية عند لغة التطبيق العربية
- **نصوص الودجت من `strings.xml`:** إزالة النصوص الثابتة (`الصلاة القادمة` / `باقي` / `إذاعة القرآن الكريم`) من الـ providers والاعتماد على `@string/widget_next_prayer_title` و`@string/widget_remaining` و`@string/widget_quran_radio_row`
- **حدود المقاسات:** ضبط `minHeight` / `minResizeHeight` إلى `141dp` في ودجت `4×2` والودجت الرئيسي وإلى `300dp` في ودجت `4×4` لمنع قص الحلقة مع الحفاظ على `updatePeriodMillis="1800000"`
- **اختبارات جديدة:** `NoorAzanWidgetProviderSizeTest` و`WidgetRefreshButtonTest` و`GeocodeLocaleOrderTest` و`WidgetStringsResourceTest`

## [4.5.0] — 2026-12-28
- **إصلاح خطوط الواجهة الجديدة:** إضافة `tajawal_extrabold.ttf` الرسمي (v1.700، SHA-256 محقق)، حذف ملفات `cairo_medium/semibold/bold.ttf` اللاتينية الخاطئة، وتحويل جميع ستايلات `RedesignTokens.kt` و`SettingsScreen.kt` إلى `RedesignFonts.Tajawal` (صفر مراجع متبقية لـ`RedesignFonts.Cairo` أو `R.font.cairo_`)
- **إعادة تصميم ودجت الصلاة الكبير (`4×2` و`4×4`):** إضافة ثيم `REDESIGN_NIGHT` كافتراضي أول في `CountdownWidgetTheme` مع خلفيات `widget_bg_redesign_night.xml` (`19dp`) و`widget_bg_redesign_night_4x4.xml` (`22dp`)، قوس التقدّم الذهبي `widget_ring_progress.xml` (`ProgressBar`، `0..1000`)، شيب `widget_chip_bg.xml`، ومؤشر `widget_gold_indicator.xml`
- إعادة بناء `widget_big_next_prayer_4x2.xml` و`widget_big_next_prayer_4x4.xml` بخطوط Tajawal من XML مباشرةً، الحفاظ على `Chronometer` الحي و`updatePeriodMillis = 1800000`، ترتيب الأوقات RTL (الفجر يمين)، إضافة صف راديو القرآن المربوط بـ`QuranRadioWidgetProvider.togglePlayPendingIntent`، وتعريب اسم المدينة عند اللغة العربية
- إضافة النصوص المطلوبة (`widget_next_prayer_title`, `widget_remaining`, `widget_quran_radio_row`) في `values` و`values-ar` وتحديث اختبارات الودجت

## [4.4.0] — 2026-12-27
- استكمال شاشة «الأدوات» في الواجهة الجديدة (`RedesignToolsCatalog.kt` + `RedesignToolsScreen.kt`): 23 أداة فريدة (عبادة 5، علم 5، خدمات 7، جهاز 6) بدون تكرار القبلة الموجودة في الدوك
- إضافة شريط البحث الفوري (`redesign_tools_search`)، فلتر الأقسام (`RedesignPillChip` محدد باللون الذهبي)، عدّاد حي في الهيدر (`23 أداة` / `N من 23`)، وشارات ديناميكية (القضاء، عدد المساجد، طريقة الحساب، اللغة، المظهر، `99`، `40`)
- استضافة الـ 7 شيتات الناقصة في `MainActivity.kt` (`RamadanImsakiyahBottomSheet`, `AsmaUlHusnaBottomSheet`, `HajjUmrahGuideBottomSheet`, `MosqueDirectoryBottomSheet`, `PrayerVoicesStudioSheet` مع خيار فتح `Routes.MUEZZIN_PACKS`, `ZakatCalculatorBottomSheet`, `GreetingCardStudioBottomSheet`) مع توجيه `when (item.destination)` شامل بدون `else`
- إضافة اختبار `V440ToolsParityTest` وتحديث `RedesignScreensRenderTest` لاستخدام الكتالوج الكامل
- توحيد مسار الرجوع للواجهة القديمة في الملاحظات إلى «الإعدادات ← الواجهة الجديدة / القديمة»

## [4.3.4] — 2026-12-27
- الأذان يطلب تركيز صوتي كامل (`AUDIOFOCUS_GAIN`) ويوقف راديو القرآن والتلاوة ونطق الكلمات فوراً بدون تداخل (الراديو أو الموسيقى لا تعود تلقائياً بعد الأذان)
- أي فقدان لتركيز الصوت أو مكالمة هاتفية يوقف الأذان نهائياً بدل إيقاف مؤقت ثم استكمال، وفحص حالة المكالمة عبر `AudioManager.mode` قبل بدء الأذان (بدون صلاحيات جديدة)
- إصلاح: تحدي الفجر الذكي بقى يحمي الأزرار فقط، وأي مكالمة واردة أو فقدان تركيز صوت أثناء التحدي توقف الأذان فوراً في الخدمة والشاشة الكاملة
- مراقبة قنوات الصوت التي يغيّرها زرار الصوت (مع استثناء `STREAM_VOICE_CALL`) وإيقاف الأذان فوراً عند ضغطة الباور أثناء ظهور `FullScreenAzanActivity` مع بقاء حماية تحدي الفجر الذكي
- تفعيل الواجهة الجديدة افتراضياً لكل المستخدمين مع إبقاء زر الرجوع للقديمة في الإعدادات (`الإعدادات ← المظهر ← الواجهة الجديدة (أوقفها للقديمة)`)
- حلقة عدّاد الصلاة في الواجهة الجديدة (`HomeHeroRing`) أصبحت تتحدث كل 30 ثانية وتتحرك بسلاسة (`animateFloatAsState`) بين الصلوات بدون إعادة رسم الشاشة كل ثانية
- تحويل جسم المصحف في الواجهة الجديدة إلى `LazyColumn` ببلوكات من 6 آيات، نقل توليد بطاقة اليوم إلى `Dispatchers.IO` مع حالة تحميل وإزالة `recycle()` اليدوي، تقصير انتقالات `NavHost` إلى `180ms`، وحصر إعادة رسم عدّاد الرئيسية في `Text` العدّاد فقط

## [4.3.3] — 2026-12-26
- شاشة الإعدادات في الثيم الجديد بقت كاملة بكل بنود وأقسام الإعدادات القديمة بنفس الوظيفة والسلوك وبشكل الثيم الجديد (ألوان، خطوط، بطاقات `9dp` وحواف شعرية)
- إضافة زر «الإعدادات الكاملة (الواجهة القديمة)» في آخر الشاشة كطريق احتياطي للرجوع للواجهة القديمة
- ضبط شريحة «الحنفي» في المذهب الفقهي لصلاة العصر لتظهر كاملة على سطر واحد

## [4.3.2] — 2026-12-26
- الأدوات بقت تبويب في الشريط السفلي مع إبقاء المسبحة ككارت جوه الأدوات
- شاشة الأدوات بقت جوه الثيم الجديد بنفس الألوان والخطوط والشريط السفلي
- الويدچت بالثيم الجديد (حواف 9dp وحد شعري وتدرجات هادئة) في كل الثيمات مع الحفاظ الكامل على تباين WCAG
- شاشة الإعدادات بقت مالية الشاشة بتوزيع متوازن والتذييل ظاهر فوق شريط الإيماءات

## [4.3.1] — 2026-12-26
- إصلاح مساحة شريط الحالة وشريط الإيماءات (`statusBarsPadding` / `navigationBarsPadding`) في كل شاشات الواجهة الجديدة السبع
- توحيد تنسيق الوقت والتاريخ واسم المدينة بالعربية المستقل عن لغة الجهاز (`11:52 ص`، `السبت 26 ديسمبر 2026`)
- قراءة أرقام صفحات بداية السور من `BundledQuranStore` مباشرةً وإزالة تكرار كلمة «سورة» (`ensureSingleSurahPrefix`)
- استعادة `N`/`S` و`E`/`W` في إحداثيات القبلة وزيادة `contentPadding` السفلي في قوائم السور والأذكار
- إضافة throttle (`66ms` / `1.0°`) لمستشعر البوصلة وتقليل إعادة الرسم في شاشة القبلة والتسبيح

## [4.3.0] — 2026-12-26
- واجهة جديدة اختيارية (7 شاشات) من الإعدادات > المظهر مع بقاء الواجهة القديمة هي الافتراضية
- إصلاح إيقاف الأذان بزرار الصوت (فوق أو تحت) عبر `MediaSession` و`VolumeProvider` وبزرار الإشعار الثابت حتى مع الوضع الصامت أو الاهتزاز
- تحسين شاشة «فحص الأذان» لعرض حالة خدمة التشغيل (`mediaPlayback`) والتذكير بالسماح بالتشغيل التلقائي ووضع البطارية «بدون قيود» — Taha Azan

## [4.2.0] — 2026-12-25

- **IBM Plex Sans Arabic Typography & Tabular Numerals**: Adopted multi-weight IBM Plex Sans Arabic for UI copy alongside `tnum` tabular numerals on prayer countdowns and times to prevent horizontal jitter.
- **Three New Themes & Refined Palettes**: Added **Dynamic Sky** (prayer-time-aware sky), **Sanctuary Light**, and **Editorial Mono**, while softening and refining existing themes.
- **Live Mini Prayer-Card Theme Picker**: Upgraded the Settings theme picker into a 2-column grid of live mini prayer-card previews with real theme colors, `tnum` time preview, smooth color transitions, and subtle haptic feedback.
- **Calmer Prayer Hero & Unified Schedule Surface**: Refined the main prayer hero card and consolidated the prayer schedule list into a unified card with subtle dividers.
- **Polished Floating Capsule Navigation Bar**: Upgraded `TahaFloatingGlassNavBar` with softer tonal translucency, a `0.75.dp` hairline border, gentle elevation shadow, and animated active indicator pill, and bumped versions to `versionCode 36` / `versionName "4.2.0"` (`100036` / `"4.2.0-wear"` on Wear OS).

## [4.1.0] — Women's Excused Mode Upgrades, Mushaf Hifz Overlay, Worship & Wear OS Sync, Shareable Report, Zakat Hawl & Detekt CI

- **Women's Excused Mode**: Added automatic detection of Ramadan Qada days during excused periods and an optional setting to mute Azan playback while excused.
- **Mushaf Hifz Overlay**: Added a touch-to-hide/reveal verse memorization layer directly over Madina Mushaf pages.
- **Prayer Status & Wear OS Sync**: Surfaced prayer performance status (on time, congregation, Qada) in the Worship screen with Tasbih and prayer-logging sync from Wear OS.
- **Shareable Worship Report & Zakat Hawl**: Added a shareable image report card for worship tracking and annual Zakat Hawl countdown calculation.
- **Detekt Static Analysis & Version 4.1.0**: Configured Detekt (`1.23.8`) with an Android/Compose-friendly ruleset (`config/detekt/detekt.yml`) and CI step (`./gradlew :app:detekt --no-daemon` in `.github/workflows/ci.yml`), and bumped versions to `versionCode 35` / `versionName "4.1.0"` on `:app` and `100035` / `"4.1.0-wear"` on `:wear` (`build.gradle.kts`, `app/build.gradle.kts`, `wear/build.gradle.kts`, `ExampleRobolectricTest.kt`, `RELEASE_NOTES.md`).

## [4.0.6] — Transient Audio Focus Pause & Resume for Incoming Calls

- **Pause & Resume on Calls**: Paused Azan playback and saved its position on `AUDIOFOCUS_LOSS_TRANSIENT` (incoming calls or navigation prompts), resumed from the same position on subsequent `AUDIOFOCUS_GAIN`, and continued stopping + abandoning focus on permanent `AUDIOFOCUS_LOSS` (`AzanPlaybackForegroundService.kt`).
- **Tests & Release Notes**: Updated `V405AudioFocusAndHardwareStopTest.kt` to cover transient pause, resume on gain, and permanent stop; corrected `RELEASE_NOTES.md`; bumped to `versionCode 34` / `versionName "4.0.6"` (Wear `100034` / `"4.0.6-wear"`).

## [4.0.5] — Azan Audio Focus Priority, Internal Audio Silence & Locked-Screen Hardware Stop

- **Audio Focus Priority & Loss Handling**: Switched Azan `AudioAttributes` to `USAGE_ALARM` + `CONTENT_TYPE_SPEECH` with `AUDIOFOCUS_GAIN_TRANSIENT`, kept playback running if audio focus is denied, stopped Azan immediately on `AUDIOFOCUS_LOSS`, and released focus via `abandonAudioFocus` on stop/destroy (`AzanPlaybackForegroundService.kt`).
- **Stop All Internal App Audio**: Explicitly stopped `WordPronunciationPlayer` alongside `QuranAudioPlayer` and `QuranRadioPlayer` before starting Azan playback (`AzanPlaybackForegroundService.kt`).
- **Locked-Screen Hardware Stop**: Added a `Settings.System` `ContentObserver` backed by `AudioManager.getStreamVolume(STREAM_ALARM)` alongside `VOLUME_CHANGED_ACTION`/polling, and treated `ACTION_SCREEN_ON` (when the screen was off at Azan start) as a power-button silence gesture while respecting `smartFajrChallengeLocked` (`AzanPlaybackForegroundService.kt`).
- **Version 4.0.5 & Unit Tests**: Bumped to `versionCode 33` / `versionName "4.0.5"` (Wear `100033` / `"4.0.5-wear"`) and added `V405AudioFocusAndHardwareStopTest.kt` (`app/build.gradle.kts`, `wear/build.gradle.kts`, `ExampleRobolectricTest.kt`).

## [4.0.4] — Smart-Fajr Power-Button Guard, Alarm-Only Volume Silence, Word Pronunciation Coordination, Instant Material You & Late-Isha Iqama Continuity

- **Smart-Fajr Power-Button Guard**: Prevented the hardware power button from silencing the Adhan while the Smart-Fajr challenge is locked on the lock screen, while keeping power-button silence available once the challenge is solved (`AzanPlaybackForegroundService.kt`).
- **Alarm-Only Hardware Volume Monitoring**: Restricted `watchedVolumeStreams()` to `AudioManager.STREAM_ALARM` so adjusting media (`STREAM_MUSIC`) or ringtone (`STREAM_RING`) volume no longer stops the Adhan unexpectedly (`AzanPlaybackForegroundService.kt`).
- **Word Pronunciation & Recitation Coordination**: Automatically paused ongoing Quran recitation when tapping a word to hear its pronunciation and surfaced a clear error message if word audio playback fails (`MushafWordByWordAudioUi.kt`, `WordPronunciationPlayer.kt`).
- **Instant Material You Updates, Widgets & Backups**: Added reactive `dynamicColorFlow(context)` so toggling Material You dynamic colors applies immediately without restarting the app, and kept home widgets and backup/restore in sync (`Theme.kt`, `BackupRepository.kt`).
- **Noor Al-Fajr Light Contrast & Post-Midnight / DST Iqama Fixes**: Improved light-mode contrast on the «نور الفجر» (Noor Al-Fajr) theme, preserved yesterday's late Isha Iqama countdown across midnight, and respected Summer Time (DST) when computing Iqama times (`Color.kt`, `OngoingCountdownNotificationHelper.kt`, `IqamaScheduleCalculator.kt`).
- **Version 4.0.4 & Regression Tests**: Bumped to `versionCode 32` / `versionName "4.0.4"` on the phone app and `versionCode 100032` / `versionName "4.0.4-wear"` on Wear OS, and added regression coverage in `V404FixesRegressionTest.kt` (`app/build.gradle.kts`, `wear/build.gradle.kts`, `ExampleRobolectricTest.kt`, `V404FixesRegressionTest.kt`).

## [4.0.3] — Hardware-Button Adhan Silence on the Lock Screen, Screen-Timeout Guard & Smart-Fajr Respect

- **Volume-Key Silence With the Screen Off**: Replaced the legacy `Settings.System` `volume_music` / `volume_alarm` reads with a dynamic `android.media.VOLUME_CHANGED_ACTION` receiver plus a 500 ms `AudioManager` poll over the ALARM / MUSIC / RING streams, so pressing a volume key now stops the Adhan while the phone is locked (`AzanPlaybackForegroundService.kt`).
- **Screen-Timeout Guard**: Kept the power-button stop but no longer silence the Adhan when the display times out on its own, using the system screen-off timeout as the reference where Android exposes no DIM display state (`AzanPlaybackForegroundService.kt`).
- **Smart-Fajr Challenge Respected by the Service**: Passed the challenge flag into `startAzanPlayback` so a hardware volume key cannot bypass the locked Fajr challenge (`AzanPlaybackForegroundService.kt`, `FullScreenAzanActivity.kt`).
- **One Idempotent Listener Pair**: Registered and unregistered the silence listeners through a single pair used by both stop paths, leaving nothing registered once the Adhan stops (`AzanPlaybackForegroundService.kt`).
- **Full-Screen Adhan Key Handling Hardened**: Consumed both volume keys on key-down and key-up so the system volume panel never opens over the full-screen Adhan screen (`FullScreenAzanActivity.kt`).
- **Version 4.0.3**: Bumped to `versionCode 31` / `versionName "4.0.3"` on the phone app and `versionCode 100031` / `versionName "4.0.3-wear"` on Wear OS (`app/build.gradle.kts`, `wear/build.gradle.kts`, `ExampleRobolectricTest.kt`).

## [4.0.2] — Noor Al-Fajr Theme, Prayer-Aware Sky Gradient, Calmer Schedule & Hardware-Button Adhan Silence

- **New «نور الفجر» (Noor Al-Fajr) Theme (Dark & Light)**: Added the new Noor Al-Fajr theme with dark and light palettes and settings integration (`PrayerModels.kt`, `Color.kt`, `Theme.kt`, `SettingsScreen.kt`, `MultiThemePalettesTest.kt`).
- **Prayer-Aware Hero Sky Gradient**: Added an automatic sky gradient on the countdown hero card that adapts to the upcoming prayer (`TahaMihrabDesign.kt`, `PrayersDashboardHeroSection.kt`).
- **Calmer Prayer Schedule Rows & Theme-Matched Bottom Bar**: Simplified prayer schedule rows without separate fragmented cards and matched the bottom bar to the active theme (`PrayersDashboardScheduleSection.kt`, `Theme.kt`).
- **Preserved Existing Themes & User Selection**: Kept all five previous themes and saved user theme preferences unchanged (`PrayerModels.kt`, `Color.kt`, `Theme.kt`).
- **Immediate Hardware-Button Adhan Silence**: Stopped Adhan playback immediately when pressing a volume button or turning the screen off via the power button (`AzanPlaybackForegroundService.kt`).

## [4.0.1] — Unified Branding, Primary Mosque Iqama Import, Honest Offline/Mushaf Copy & Cleanup

- **Unified App Name («طه أذان» / Taha Azan)**: Unified the app name across all screens, share cards, notifications, and privacy pages.
- **Primary Mosque Iqama Import**: Wired the «استيراد من المسجد المفضّل» button in `IqamaSettingsBottomSheet` to import Iqama times from the saved primary mosque (`SavedMosqueEntity` via `fromPrimaryMosque`).
- **Mushaf Edition Picker Hidden Temporarily**: Temporarily hid the Mushaf edition selector until edition packs become available; the app displays Madina Mushaf (Hafs) only.
- **Accurate Offline Description**: Clarified that Quran text is available offline while Mushaf page images are downloaded once and cached locally afterward.
- **Removed Unwired Prayer-Relative Athkar Reminder**: Removed the unused `SmartAthkarReminderCalculator` and its unshipped note from the app and release notes.

## [3.9.0] — Process-Scoped Quran Audio, 4×4 Widget Prayer Logging, Focus Deck Athkar, Unified Iqama & Material You

- **Reliability & Unified Iqama**: Kept `AzanPlaybackForegroundService` active for `FULL_ADHAN` even when `offsetMinutes != 0`, passed active city `TimeZone` into `buildPrayerDedupKey`, added Primary Mosque -> `IqamaPreferences` parser/import button, and added `AutoSilentDndManager` `startAtIqama` helper.
- **Process-Scoped Background Quran Audio & Material You**: Added `QuranAudioPlayerHolder` singleton so background recitation survives `MainActivity` exit / `QuranViewModel.onCleared()`, and added Android 12+ Material You dynamic color support in `Theme.kt`.
- **1-Tap 4×4 Widget Prayer Logging & Status Store**: Added `PrayerLogStatusStore` (`ON_TIME`, `JAMA_AH`, `LATE_QADA`), wired 1-tap check-off broadcast onto the 5 fard rows of `BigNextPrayerWidget4x4Provider`, and added Wear OS quick-prayed helper.
- **Athkar Focus Deck & Android 16 Chip**: Added `HorizontalPager` Focus Deck mode with auto-advance on completion in `DailyDhikrScreen` and safe API 36 `setShortCriticalText` on `OngoingCountdownNotificationHelper`.

## [3.8.0] — Critical Reliability Fixes, Real Women's Streak Freeze, 1-Tap Home Prayer Logging, Continuous Quran Audio & Upgraded Athkar

- **Real Women's Mode Streak Freeze & 1-Tap Home Prayer Logging**: Recorded excused dates in DataStore so `PrayerStreakCalculator` genuinely freezes streaks without resetting to 0, suppressed 21:00 unlogged-prayer reminders during excused mode, unified streak counters on Worship Profile, added `+1 Qada Fast Day` quick action, and added 1-tap `Prayed` check-off buttons directly on Home screen Fard prayer cards.
- **Continuous Quran Audio Engine & Map Tile Debounce**: Fixed `togglePlayPause` during buffering, added background next-ayah prefetching to eliminate streaming gaps, wired continuous surah-to-surah autoplay (1..114), fixed 10x repeat badge, and debounced map tile network fetches during panning.
- **Upgraded Hisn al-Muslim Athkar**: Strictly separated Morning vs Evening adhkar, added core authentic Quran/Sunnah adhkar, added full-card tap with haptic feedback and daily persisted progress, and aligned the radio stream button honestly per period.
- **Iqama Midnight/Reboot Continuity, Missed-Adhan Guard, Summer Time & Complete Backups**: Rolled over Iqama countdown & WorkManager reminders across midnight and device reboot, prevented false-positive "Missed Adhan" alerts before onboarding/install or during exemption pause, fixed manual Summer Time in Ramadan Imsakiyah & Fixed-Time Iqama, extended Arabic `ص`/`م` formatting to all widgets, calendar, Ramadan card, and Wear OS (while isolating Urdu from Arabic), preserved downloaded Muezzin pack URIs on ZIP restore, and expanded local JSON and Cloud Firestore backups.

## [3.7.2] — Arabic UI Polish on Home, Quran & Worship Screens

- **Arabic Prayer Time & Alert Pill Formatting**: Displayed localized `ص`/`م` time suffixes and `مفعّل`/`صامت` alert pill labels on the Arabic Home screen even when the device system locale is English.
- **Arabic Continue-Reading Surah Name**: Displayed the Arabic Surah name in the «متابعة القراءة» button inside the Quran screen when RTL/Arabic is active.
- **Arabic Plural Grammar in Worship Stats**: Fixed `7 يوماً` to `7 أيام` while preserving `30 يوماً` in the prayer consistency card.

## [3.7.1] — Silent Independent Pre-Iqama Channel, Same-Day Chaining, CDN Bitrate Cleanup & Backup Support

- **CDN Reciter Fallback Cleanup**: Set `fallbackBitrates = emptyList()` for `SHURAIM`, `AYYUB`, `AYMAN_SUWAYD`, `MINSHAWI_MUJAWWAD`, and `ABDUL_BASIT_MUJAWWAD` (preserving their verified `primaryBitrate`) to avoid 403 requests on unavailable bitrates.
- **Independent Silent Pre-Iqama Channel**: Moved pre-Iqama reminders to a dedicated `IMPORTANCE_LOW`, soundless, vibration-off channel (`taha_pre_iqama_silent_v1`) completely independent from Azan notification channels.
- **Same-Day Iqama Reminder Chaining**: Updated `IqamaReminderWorker` to automatically chain the next remaining Iqama reminder of the same day after firing without duplicates, while cancelling/replacing cleanly when disabled or changed.
- **Backup & Restore Support**: Added `homeLayoutConfig` and `iqamaPreferences` to JSON backup export and restore in `BackupRepository` with safe handling of legacy backup files missing these keys.

## [3.7.0] — Home Screen Customization, 8 Verified Reciters, Iqama Countdown & Boot Cleanup

- **Home Screen Customization**: Added «تخصيص الشاشة الرئيسية» in Settings supporting Simple mode (prayer times + countdown only) and Full mode with immediate show/hide toggles and drag-and-drop card reordering (keeping prayer times and countdown always visible).
- **8 Additional Verified Reciters & Retry UI**: Live-verified availability and bitrates on `cdn.islamic.network` and added Abdurrahman As-Sudais, Saud Al-Shuraim, Muhammad Ayyub, Ayman Suwayd, Abdullah Basfar, Hani Ar-Rifai, Al-Minshawi (Mujawwad), and Abdul Basit (Mujawwad) with Arabic names, plus clear error banners and Retry buttons for failed surah/pack audio downloads.
- **Iqama Times & Optional 5-Minute Light Reminder**: Added per-prayer Iqama settings (Off / After Azan N min / Fixed Time HH:mm), a live upcoming Iqama countdown pill in the home hero card when enabled, and an optional off-by-default 5-minute WorkManager pre-Iqama light notification independent of Azan scheduling and `AlarmManager`.
- **Widget `BOOT_COMPLETED` Deduplication**: Removed redundant `BOOT_COMPLETED` intent filters from `BigNextPrayerWidget4x2Provider` and `BigNextPrayerWidget4x4Provider` since `BootCompletedReceiver` already updates all widgets centrally on reboot.

## [3.6.3] — Complete Privacy Disclosure, All-Widget Contrast & Rounded Shape, Accurate Config Preview & 48dp Mushaf Toolbar

- **Complete Runtime Privacy Disclosure**: Audited all 21 runtime network hosts across the Android and Wear apps and added the two remaining hosts (`*.basemaps.cartocdn.com` Carto Voyager tile failover and `github.com` for update APKs and muezzin sound pack manifest) to both the in-app Privacy sheet and hosted `public/privacy.html`.
- **All-Widget Accessible Contrast & Rounded Shape**: Extended `FOLLOW_SETTINGS` WCAG `>= 4.5:1` dynamic text contrast to `NoorAzanWidgetProvider`, `CompactPrayerWidgetProvider`, `DailyAyahWidgetProvider`, and `QuranRadioWidgetProvider`, preserved the 24dp rounded corners and border in `FOLLOW_SETTINGS` mode across all 6 widgets, and verified contrast against the real rendered pill drawables.
- **Accurate Widget Config Preview**: Rendered the `FOLLOW_SETTINGS` preview card in `BigNextPrayerWidgetConfigActivity` from the exact same resolved palette and saved background color as the home-screen widget.
- **Accessible Mushaf Toolbar (48dp Touch Targets)**: Restored 48dp minimum touch targets for all visible Mushaf toolbar buttons and full-width readable Surah title on 360dp phones, keeping Word-by-Word directly visible and moving less-frequent actions into a clean overflow menu.

## [3.6.2] — Widget Contrast Fix & Complete Privacy Source Disclosure

- **Accessible Contrast on All `FOLLOW_SETTINGS` Widget Colors**: Replaced the binary light/dark switch with actual WCAG >= 4.5:1 foreground color resolution against the saved background color and pill overlay, fixing the 3.85:1 secondary label contrast on Deep Emerald (`#064E3B`) while keeping the three fixed themes unchanged.
- **Complete Privacy Disclosure (In-App & Hosted Page)**: Updated both the in-app Privacy sheet and `public/privacy.html` to accurately list all runtime network sources (Quran audio, Mushaf pages, Quran radio, map tiles, nearby mosques, geocoding, GitHub updates/sound packs, Hadith, Tafsir, and Word-by-Word APIs) with plain explanations.

## [3.6.1] — Widget Contrast & Dynamic Theme, Visible Word-by-Word Toolbar, Hadith Download Progress & Privacy Transparency

- **Big Countdown Widget Contrast & Dynamic Theme**: Improved text contrast and legibility on the Warm Parchment widget theme, added a **Match App Settings** (`حسب لون الإعدادات`) theme option, and aligned the widget configuration screen with the in-app language setting.
- **Visible Word-by-Word Mushaf Toolbar Button**: Promoted the Word-by-Word (`كلمة بكلمة`) toggle directly onto the visible Mushaf toolbar with an inline loading indicator and automatic app-language support when available from the source.
- **Riyad as-Salihin Download Progress & In-Screen Retry**: Added real streaming download progress (`%` and MB) with a determinate progress bar when downloading Riyad as-Salihin, plus an in-screen Retry button on failure without leaving the active tab.
- **Privacy Policy Source Disclosures**: Updated the in-app privacy summary and hosted privacy policy to clearly disclose all Tafsir, Hadith, and downloadable Muezzin audio sources used by the app.

## [3.6.0] — Automatic Missed-Azan Recovery, Multilingual Tafsir & Word-by-Word, Riyad as-Salihin & Per-Widget Themes

- **Automatic Missed-Azan Catch-Up**: Runs missed-Azan recovery automatically in the background and on app launch with a single daily summary notification that respects configured quiet hours and sleep DND windows.
- **Expanded Multilingual Tafsir & Word-by-Word Mushaf Mode**: Added French, Turkish, Indonesian, and Bengali Tafsir editions with offline caching alongside a word-by-word translation mode inside the Mushaf viewer.
- **Riyad as-Salihin Hadith Collection**: Expanded the Hadith library with Riyad as-Salihin featuring full-text search and offline caching.
- **Per-Widget Countdown Themes (4×2 & 4×4)**: Added 3 built-in color themes (**Emerald & Gold**, **Midnight Sapphire**, and **Warm Parchment**) configurable independently per widget instance via `BigNextPrayerWidgetConfigActivity` (`reconfigurable`) with automatic preference cleanup on widget deletion.

## [3.5.0] — Muezzin Sound Packs, Multilingual Offline Tafsir & Ramadan Pack

- **Muezzin Sound Packs Manager**: Added a Muezzin Voices section in Settings to download, manage, delete, and assign downloadable Muezzin voices per prayer while keeping all bundled voices working 100% offline.
- **Multilingual Tafsir (English & Urdu) + Offline Caching**: Added English and Urdu Tafsir editions alongside Tafsir al-Muyassar and Tafsir al-Jalalayn with offline caching and clear attribution of edition name and source.
- **Ramadan Pack**:
  - **Shareable Daily Imsakiyah Image**: Added a 1080×1080 branded daily Imsakiyah PNG share card accessible directly from the seasonal Ramadan dashboard card and the Imsakiyah sheet.
  - **Musaharati & Laylat al-Qadr Reminders**: Added a configurable pre-Fajr Musaharati Suhoor reminder (respecting Auto-Silent and Sleep DND) and optional opt-in Laylat al-Qadr odd-night reminders (nights 21, 23, 25, 27, 29, strictly once per night).
  - **Zakat al-Fitr Calculator**: Added an interactive Zakat al-Fitr calculator in the Ramadan sheet with household count, customizable amount per person, live total, and the reminder that Zakat al-Fitr is due before the Eid prayer.

## [3.4.0] — Azan Health Check, Missed-Azan Recovery Summary, 5-Prayer Streak Card & Big Countdown Widgets

- **Azan Health Check ("فحص الأذان") in Settings**: Added an interactive Azan reliability diagnostic in Settings verifying notification permissions, exact alarm capability, battery optimization exemption, and OEM-specific background setup steps for Xiaomi, OPPO, Vivo, Samsung, and Huawei devices.
- **Daily Missed-Azan Recovery Summary**: Added a quiet-hours-aware daily summary notification that alerts users if an Azan alarm was missed due to power-off or battery-saver restrictions while respecting configured sleep/DND windows.
- **5-Prayer Commitment Streak Card & Shareable Achievement**: Added a current & best 5-prayer streak card to the Prayer Tracker with an optional evening reminder and one-tap image sharing.
- **Big Next-Prayer Countdown Home Widgets (4×2 & 4×4)**: Added two new home screen widgets (`BigNextPrayerWidget4x2Provider` and `BigNextPrayerWidget4x4Provider`) displaying the upcoming prayer, formatted time, live `Chronometer` countdown, and (on 4×4) the full 5-prayer daily schedule with active-next highlight and battery-friendly >= 60-second refresh throttling.

## [3.3.2] — Complete Two Takbeers Clip (Sheikh Nasser Al-Qatami)

- **Fixed "تكبيرتان فقط" (Two Takbeers Only) Clip**: Replaced the early-cut Makkah clip with the complete opening phrase ("الله أكبر، الله أكبر" — `14.08s`) trimmed from the bundled Sheikh Nasser Al-Qatami Adhan recording (`azan_nasser_qatami.mp3`) at the natural silence gap (`14.08s`, `-35.8 dB`), with a smooth `300ms` end fade-out.

## [3.3.1] — In-App Updater "What's New" (الجديد في التحديث) Dialog

- **In-App Updater "What's New" Dialog**: Displays a scrollable Arabic/English "الجديد في التحديث" dialog before downloading/installing any newer GitHub Release, stripping Markdown syntax into clean bullet points (and gracefully showing only the version when release notes are empty).

## [3.3.0] — Salawat Active Window & Sleep DND, Full Adhan vs. Two Takbeers & Mushaf Gesture Polish

- **Salawat Active Time Window, Sleep DND & Dedicated Volume**: Added configurable active daytime hours, sleep Do Not Disturb quiet hours, and a dedicated Salawat reminder volume slider so periodic Salawat reminders never disturb rest.
- **Full Adhan vs. Two Takbeers Mode**: Added a per-prayer / global Adhan playback mode letting users choose between the full Adhan or a concise Two Takbeers alert using a cleanly trimmed Makkah Takbeer audio clip.
- **Mushaf Swipe/Edge-Tap Fix & Deliberate Long-Press Tafsir**: Replaced the timeout-based gesture handler in `MadinaMushafPageView` with `detectTapGestures` so swiping pages never falsely opens Tafsir, added RTL left/right edge-tap page turning (when unzoomed), kept double-tap zoom and center-tap bar toggle clean, and added a dismissible first-time Tafsir long-press hint banner.

## [3.2.0] — Ongoing Prayer Bar, Nafl Prohibited Times, Quran Radio QS Tile, Wear OS Ranged Complication & Hifz Mastery Map

- **Upgraded Ongoing Prayer Countdown Notification**: Enhanced the persistent prayer notification with a compact 5-prayer daily overview and a direct **Qibla** quick action alongside live countdown updates.
- **Prohibited Nafl Prayer Times & Last Third of Night**: Added calculation and display of the three prohibited voluntary (Nafl) prayer windows (post-Fajr/sunrise, solar zenith/istiwa, and pre-Maghrib/sunset) together with the blessed Last Third of the Night (Tahajjud) window.
- **Quran Radio Android Quick Settings Tile**: Added a native Android Quick Settings Tile for one-tap Quran Radio playback control alongside the existing Mosque Silent Mode (DND) Quick Settings Tile.
- **Wear OS `RANGED_VALUE` + Live Countdown Watch Face Complication**: Upgraded `NextPrayerComplicationService` to support `RANGED_VALUE` progress arcs (`0f..1f`) and battery-friendly live `TimeDifferenceComplicationText` countdowns across both `RANGED_VALUE` and `LONG_TEXT` complication slots.
- **Visual 114-Surah / 30-Juz Hifz Mastery Map**: Added an interactive visual mastery grid covering all 114 Surahs and 30 Juz to track Quran memorization and review progress at a glance.

## [3.1.0] — Hifz Audio Loop, Smart Khatmah, Islamic Seasons, Offline Tafsir & Auto-Release

- **Hifz Audio Loop & Pause**: Added verse/range repeat looping with configurable pause intervals for hands-free Quran memorization and review.
- **Smart Personal Khatmah**: Added adaptive personal Khatmah planning and progress tracking tailored to daily reading goals.
- **Islamic Seasons Reminders**: Added seasonal Islamic occasion reminders (Ramadan, Dhul-Hijjah, Ashura, White Days, and key Hijri milestones).
- **Offline Word Gharib & Asbab al-Nuzul**: Added offline word-level Gharib al-Quran meanings and Asbab al-Nuzul (reasons of revelation) reference directly in the Quran reader.
- **DND Restore Notification**: Added a notification cue and safe restoration flow when Mosque Quiet Mode (Do Not Disturb) finishes.
- **Wear OS ProtoLayout DynamicDuration Tile**: Upgraded the Wear OS prayer tile to use ProtoLayout `DynamicDuration` for live, battery-friendly countdowns directly on the watch.
- **Deep Links**: Added deep-link navigation support for jumping directly into key screens from notifications, widgets, and tiles.
- **i18n Unification**: Unified Arabic and English string localization across screens for consistent bilingual presentation.
- **Auto-Release GitHub Actions Workflow & JDK 21 CI**: Upgraded Android/Wear CI to JDK 21 and added `.github/workflows/release.yml` to automatically build signed `:app` and `:wear` release APKs and publish GitHub Releases on `v*.*.*` tags.
- **Room `MigrationTestHelper` Suite**: Added `androidx.room:room-testing`, wired exported Room schemas into `androidTest` assets, and added `NoorAzanRoomMigrationInstrumentedTest` to validate schema `16.json` and migration safety.

## [3.0.2] — Wear OS, OTA Hardening, Mushaf UX & CI Reliability

- **Wear OS & Smartwatch Companions**: Fixed Wear OS notification delivery/handling and expanded `<queries>` package visibility for additional smartwatch companion apps (OHealth/OnePlus/HeyTap, Mobvoi, Fossil, Mi Fitness, Oraimo, Haylou, CMF Watch, COROS, Suunto, Polar, Withings).
- **Hardened GitHub Releases OTA & Sideload App Check**: Hardened in-app GitHub Releases OTA update flow and added Play-installer detection in `FirebaseAppCheckConfig` so sideloaded GitHub APKs fall back to `RecaptchaAppCheckProviderFactory` (avoiding Play Integrity `UNRECOGNIZED_VERSION`) while Play Store installs continue enforcing Play Integrity.
- **Offline 604-Page Mushaf Download UI**: Added dedicated offline 604-page Mushaf pack download progress and management UX.
- **Voice Coach Permission UX**: Improved microphone permission flow and user guidance for the Quran Voice Coach.
- **CI & Build Reliability**: Upgraded Firestore Rules CI job to JDK 21 (required by `firebase-tools` v15), aligned `firestore.test.js` default project ID (`demo-taha-test`), added empty `default_web_client_id` resource fallback for builds without gitignored `google-services.json`, and guarded release `signingConfig` in `:app` and `:wear` when `keystore.properties` / env credentials are absent.
- **Legal & Documentation**: Standardized GitHub Pages legal URLs (`privacy.html` and `delete-account.html`), documented `keystore.properties` and GitHub Releases OTA in `README.md`, and aligned `GOOGLE_PLAY_SUBMISSION_KIT.md`.

## [3.0.0] — Production Hardening & Reliability Repair

### Privacy & Firebase Telemetry
- **Manifest-level opt-out by default**: Disabled `firebase_analytics_collection_enabled`, `firebase_crashlytics_collection_enabled`, `google_analytics_adid_collection_enabled`, and `google_analytics_ssaid_collection_enabled` in `app/src/main/AndroidManifest.xml` so zero telemetry starts before user consent.
- **Separated Analytics & Crashlytics controls**: Split `UserAppSettings.analyticsEnabled` and `UserAppSettings.crashlyticsEnabled` (both defaulting to `false` in DataStore), mirrored via `TelemetryConsentPrefs` and enforced synchronously in `NoorAzanApplication.onCreate()`.
- **Immediate application & PII sanitization**: Updated `AppCrashReporter` to gate all Crashlytics calls on explicit opt-in consent and strip emails, URLs, coordinates, and raw exception messages before logging.
- **Settings UI & Policy alignment**: Added independent opt-in switches (`settings_analytics_switch`, `settings_crashlytics_switch`) in `SettingsScreen`, updated the in-app privacy summary (`PlayComplianceSheets.kt`), updated `public/privacy.html` & `public/index.html` (AR & EN), and updated `GOOGLE_PLAY_SUBMISSION_KIT.md` Data Safety documentation.

### Notifications & Audio Reliability
- **Fixed wrong notification sound bug (Daily Hadith playing Fajr pre-prayer audio)**: Replaced all volatile numeric `R.raw.*` integer resource IDs in `android.resource://` NotificationChannel sound URIs with stable name-based `android.resource://<package>/raw/<name>` URIs across `AzanNotificationHelper.kt`.
- **Channel migration & cleanup**: Version-bumped all sound-bearing notification channels (`taha_azan_v3_*`, `taha_pre_*_v2`, `taha_pre_human_v4`, `taha_iqamah_v4`, `taha_athkar_v3`, `taha_spiritual_v2`, `taha_periodic_salawat_v5`) and deleted legacy cached numeric-ID channels during `ensureChannels()`.
- **Dedicated Daily Ayah/Hadith channel**: Routed `showDailyInspirationNotification` to `CHANNEL_DAILY_INSPIRATION` (`taha_daily_inspiration_v2`) with the gentle default system notification tone instead of spoken prayer audio.

### Prayer Times Accuracy & Polar Transparency
- **Removed silent 66° latitude clamping**: `PrayerTimesCalculator` now calculates directly with the user's exact coordinates (`-90..90`, `-180..180`) first for all locations (including equinox/non-polar dates above 66°).
- **Explicit polar-day / polar-night handling**: Only when no natural sunrise/sunset exists on a date (e.g., summer/winter solstice in Tromsø or Longyearbyen) does `resolveAdhanTimes()` step inward along the user's true longitude meridian to the nearest valid latitude, preserving the user's original coordinates and setting `DailyPrayerSchedule.isPolarApproximation = true` and `polarApproximationLatitude`.
- **Transparent UI disclosure**: Added `PolarApproximationNoticeCard` in `PrayersDashboardScreen.kt` (shown exclusively on polar-estimated dates, with zero visual change for standard latitudes).
- **Preserved all 8 calculation methods & DST wall-clock accuracy**: Preserved `TEHRAN` and `SINGAPORE` in Room 1:1 with domain enums and kept manual DST shifts wall-clock only without shifting UTC alarm epochs.

### Security, Wear OS & Build Readiness
- **App Check Play Integrity**: Release builds (`!BuildConfig.DEBUG`) unconditionally install `PlayIntegrityAppCheckProviderFactory` on Android.
- **Locked down custom BroadcastReceivers**: Isolated internal widget and media actions into `android:exported="false"` receivers (`WidgetActionReceiver`, `QuranMediaActionReceiver`).
- **Android 16 (API 36) target**: Updated `compileSdk = 36` and `targetSdk = 36` in both `:app` and `:wear`.
- **Firestore Security Rules**: Hardened and expression-optimized `firestore.rules` (passing 7/7 local Firestore Emulator security tests with zero 1,000-expression-limit errors).
- **CI Reliability**: Updated `.github/workflows/ci.yml` so release verification always validates R8/minification cleanly without silently falling back to `compileReleaseKotlin`.
