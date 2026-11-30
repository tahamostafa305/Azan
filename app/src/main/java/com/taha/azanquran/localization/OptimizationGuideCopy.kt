package com.taha.azanquran.localization

import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.notifications.OemManufacturerGroup

data class OptimizationStepCopy(
  val title: String,
  val description: String,
)

data class OemGuideCopy(
  val group: OemManufacturerGroup,
  val manufacturerLabel: String,
  val osEnvironmentName: String,
  val summary: String,
  val steps: List<OptimizationStepCopy>,
)

data class OptimizationScreenCopy(
  val title: String,
  val subtitle: String,
  val chipLabel: String,
  val detectedBadgeLabel: String,
  val statusRestrictedTitle: String,
  val statusRestrictedSubtitle: String,
  val statusOptimalTitle: String,
  val statusOptimalSubtitle: String,
  val readinessScoreLabel: String,
  val powerSaverActiveTitle: String,
  val powerSaverActiveBody: String,
  val backgroundRestrictedTitle: String,
  val backgroundRestrictedBody: String,
  val checksHeader: String,
  val checkBatteryExemptionTitle: String,
  val checkPowerSaverTitle: String,
  val checkBackgroundActivityTitle: String,
  val checkNotificationsTitle: String,
  val checkExactAlarmsTitle: String,
  val passedLabel: String,
  val actionNeededLabel: String,
  val openBatterySettingsBtn: String,
  val openOemPowerSettingsBtn: String,
  val openNotificationsSettingsBtn: String,
  val openExactAlarmsBtn: String,
  val refreshStatusBtn: String,
  val guideSectionTitle: String,
  val whyAzanNeedsThisTitle: String,
  val whyAzanNeedsThisBody: String,
  val openGuideFromSettingsLabel: String,
)

object OptimizationGuideCopy {

  fun screenCopy(language: AppLanguage): OptimizationScreenCopy = when (language) {
    AppLanguage.AR -> OptimizationScreenCopy(
      title = "دليل تحسين الإشعارات",
      subtitle = "فحص قيود البطارية وإدارة الطاقة في جهازك لضمان وصول أذان وتنبيهات تطبيق طه (Taha) في وقتها.",
      chipLabel = "تحسين البطارية",
      detectedBadgeLabel = "جهازك الحالي",
      statusRestrictedTitle = "تم اكتشاف قيود قد تؤخر الأذان",
      statusRestrictedSubtitle = "اتبع الخطوات التالية لإضافة تطبيق طه (Taha) إلى القائمة البيضاء والسماح بالتنبيهات في الخلفية.",
      statusOptimalTitle = "الجهاز مهيأ بالكامل لتنبيهات طه",
      statusOptimalSubtitle = "تطبيق طه (Taha) مستثنى من قيود البطارية وجاهز لتنبيهات ما قبل الصلاة والأذان والإقامة بدقة.",
      readinessScoreLabel = "جاهزية الإشعارات",
      powerSaverActiveTitle = "وضع توفير البطارية مُفعّل حالياً",
      powerSaverActiveBody = "موفر البطارية في النظام قد يحد من عمل المهام المجدولة في الخلفية. تأكد من استثناء «طه» أو إيقافه عند الحاجة.",
      backgroundRestrictedTitle = "النشاط في الخلفية مقيد",
      backgroundRestrictedBody = "النظام يمنع تشغيل «طه» في الخلفية. افتح إعدادات البطارية للتطبيق واختر «غير مقيد».",
      checksHeader = "فحص قيود النظام والبطارية",
      checkBatteryExemptionTitle = "استثناء تحسين البطارية",
      checkPowerSaverTitle = "موفر البطارية في النظام",
      checkBackgroundActivityTitle = "التشغيل في الخلفية",
      checkNotificationsTitle = "أذونات الإشعارات",
      checkExactAlarmsTitle = "التنبيهات الدقيقة",
      passedLabel = "مهيأ",
      actionNeededLabel = "يحتاج ضبط",
      openBatterySettingsBtn = "فتح إعدادات تحسين البطارية",
      openOemPowerSettingsBtn = "إعدادات طاقة الشركة المصنّعة",
      openNotificationsSettingsBtn = "إعدادات إشعارات التطبيق",
      openExactAlarmsBtn = "السماح بالتنبيهات الدقيقة",
      refreshStatusBtn = "إعادة الفحص الآن",
      guideSectionTitle = "خطوات استثناء «طه (Taha)» حسب نوع الهاتف",
      whyAzanNeedsThisTitle = "لماذا يحتاج تطبيق طه لهذه الخطوات؟",
      whyAzanNeedsThisBody = "تطبق بعض الهواتف قيوداً صارمة على الخلفية بعد قفل الشاشة. استثناء «طه» يضمن وصول تذكير الـ 15 دقيقة قبل الصلاة، وصوت الأذان الكامل، وتنبيه الإقامة (حي على الصلاة) دون تأخير.",
      openGuideFromSettingsLabel = "فتح دليل التحسين والخطوات",
    )

    AppLanguage.UR -> OptimizationScreenCopy(
      title = "بیٹری اور الرٹ گائیڈ",
      subtitle = "بروقت اذان اور پسِ منظر نوٹیفکیشنز کے لیے ڈیوائس کی پاور پابندیاں چیک کریں۔",
      chipLabel = "بیٹری گائیڈ",
      detectedBadgeLabel = "آپ کی ڈیوائس",
      statusRestrictedTitle = "بیٹری کی پابندیاں الرٹس میں تاخیر کر سکتی ہیں",
      statusRestrictedSubtitle = "نیچے دیے گئے مراحل پر عمل کر کے Taha کو وائٹ لسٹ کریں۔",
      statusOptimalTitle = "Taha بروقت اذان الرٹس کے لیے تیار ہے",
      statusOptimalSubtitle = "پسِ منظر کی سرگرمی اور نوٹیفکیشنز درست طور پر فعال ہیں۔",
      readinessScoreLabel = "تیاری کا اسکور",
      powerSaverActiveTitle = "سسٹم بیٹری سیور فعال ہے",
      powerSaverActiveBody = "بیٹری سیور پسِ منظر کے کاموں کو روک سکتا ہے۔ براہ کرم Taha کو غیر محدود کریں۔",
      backgroundRestrictedTitle = "پسِ منظر سرگرمی محدود ہے",
      backgroundRestrictedBody = "Taha کے لیے ایپ بیٹری کی ترتیبات میں «غیر محدود» منتخب کریں۔",
      checksHeader = "ڈیوائس اور بیٹری کی جانچ",
      checkBatteryExemptionTitle = "بیٹری آپٹمائزیشن استثنیٰ",
      checkPowerSaverTitle = "سسٹم بیٹری سیور",
      checkBackgroundActivityTitle = "پسِ منظر کی اجازت",
      checkNotificationsTitle = "نوٹیفکیشن کی اجازت",
      checkExactAlarmsTitle = "درست وقت کے الارم",
      passedLabel = "درست",
      actionNeededLabel = "توجہ درکار",
      openBatterySettingsBtn = "بیٹری آپٹمائزیشن سیٹنگز کھولیں",
      openOemPowerSettingsBtn = "فون کمپنی کی پاور سیٹنگز",
      openNotificationsSettingsBtn = "نوٹیفکیشن سیٹنگز",
      openExactAlarmsBtn = "درست الارم کی اجازت دیں",
      refreshStatusBtn = "حالت دوبارہ چیک کریں",
      guideSectionTitle = "Taha کو وائٹ لسٹ کرنے کے آسان مراحل",
      whyAzanNeedsThisTitle = "یہ ترتیبات کیوں ضروری ہیں؟",
      whyAzanNeedsThisBody = "اسکرین بند ہونے پر فون پاور سیور پسِ منظر الرٹس روک سکتا ہے۔ Taha کو استثنیٰ دینے سے نماز سے 15 منٹ پہلے، اذان اور اقامت کے الرٹس وقت پر آتے ہیں۔",
      openGuideFromSettingsLabel = "مکمل بیٹری گائیڈ کھولیں",
    )

    AppLanguage.TR -> OptimizationScreenCopy(
      title = "Pil ve Bildirim Optimizasyon Rehberi",
      subtitle = "Taha ezan ve namaz bildirimlerinin zamanında gelmesi için cihaz kısıtlamalarını denetleyin.",
      chipLabel = "Optimizasyon Rehberi",
      detectedBadgeLabel = "Algılanan Cihaz",
      statusRestrictedTitle = "Bildirimleri Geciktirebilecek Kısıtlama Var",
      statusRestrictedSubtitle = "Taha uygulamasını beyaz listeye eklemek için aşağıdaki adımları izleyin.",
      statusOptimalTitle = "Taha Güvenilir Bildirimler İçin Hazır",
      statusOptimalSubtitle = "Arka plan çalışması ve bildirim izinleri tam olarak yapılandırılmış.",
      readinessScoreLabel = "Hazırlık Durumu",
      powerSaverActiveTitle = "Sistem Pil Tasarrufu Açık",
      powerSaverActiveBody = "Pil Tasarrufu arka plan görevlerini erteleyebilir. Taha için kısıtlamasız modu açın.",
      backgroundRestrictedTitle = "Arka Plan Etkinliği Kısıtlı",
      backgroundRestrictedBody = "Uygulama pil ayarlarından Taha için «Kısıtlanmamış» seçeneğini seçin.",
      checksHeader = "Sistem ve Pil Kontrolleri",
      checkBatteryExemptionTitle = "Pil Optimizasyonu İstisnası",
      checkPowerSaverTitle = "Sistem Pil Tasarrufu",
      checkBackgroundActivityTitle = "Arka Plan Çalışması",
      checkNotificationsTitle = "Bildirim İzni",
      checkExactAlarmsTitle = "Tam Zamanlı Alarmlar",
      passedLabel = "Hazır",
      actionNeededLabel = "Ayar Gerekli",
      openBatterySettingsBtn = "Pil Optimizasyonu Ayarlarını Aç",
      openOemPowerSettingsBtn = "Üretici Güç / Otomatik Başlatma",
      openNotificationsSettingsBtn = "Uygulama Bildirim Ayarları",
      openExactAlarmsBtn = "Alarmlara İzin Ver",
      refreshStatusBtn = "Durumu Yenile",
      guideSectionTitle = "Taha İçin Adım Adım Beyaz Liste Rehberi",
      whyAzanNeedsThisTitle = "Taha Neden Buna İhtiyaç Duyar?",
      whyAzanNeedsThisBody = "Üretici pil yöneticileri ekran kapandığında arka plan işlerini durdurabilir. Taha'e izin vermek 15 dk öncesi, Ezan ve İkamet uyarılarının gecikmesini önler.",
      openGuideFromSettingsLabel = "Optimizasyon Rehberini Aç",
    )

    AppLanguage.ID -> OptimizationScreenCopy(
      title = "Panduan Optimasi Baterai",
      subtitle = "Deteksi pembatasan daya perangkat agar notifikasi adzan Taha selalu tepat waktu.",
      chipLabel = "Panduan Baterai",
      detectedBadgeLabel = "Perangkat Anda",
      statusRestrictedTitle = "Pembatasan Baterai Terdeteksi",
      statusRestrictedSubtitle = "Ikuti langkah di bawah ini untuk memasukkan Taha ke daftar putih (whitelist).",
      statusOptimalTitle = "Taha Siap Mengirim Notifikasi Andal",
      statusOptimalSubtitle = "Aktivitas latar belakang dan izin notifikasi sudah optimal.",
      readinessScoreLabel = "Skor Kesiapan",
      powerSaverActiveTitle = "Penghemat Baterai Sistem Aktif",
      powerSaverActiveBody = "Mode Penghemat Baterai dapat menunda jadwal latar belakang. Kecualikan Taha agar tetap tepat waktu.",
      backgroundRestrictedTitle = "Aktivitas Latar Belakang Dibatasi",
      backgroundRestrictedBody = "Buka pengaturan baterai aplikasi Taha lalu pilih «Tidak dibatasi».",
      checksHeader = "Pemeriksaan Sistem & Daya",
      checkBatteryExemptionTitle = "Pengecualian Optimasi Baterai",
      checkPowerSaverTitle = "Penghemat Baterai Sistem",
      checkBackgroundActivityTitle = "Izin Latar Belakang",
      checkNotificationsTitle = "Izin Notifikasi",
      checkExactAlarmsTitle = "Alarm & Pengingat Tepat",
      passedLabel = "Optimal",
      actionNeededLabel = "Perlu Tindakan",
      openBatterySettingsBtn = "Buka Pengaturan Optimasi Baterai",
      openOemPowerSettingsBtn = "Pengaturan Daya Pabrikan / Autostart",
      openNotificationsSettingsBtn = "Pengaturan Notifikasi Aplikasi",
      openExactAlarmsBtn = "Izinkan Alarm Tepat",
      refreshStatusBtn = "Periksa Ulang Status",
      guideSectionTitle = "Langkah Whitelist untuk Taha",
      whyAzanNeedsThisTitle = "Mengapa Taha Memerlukan Ini?",
      whyAzanNeedsThisBody = "Penghemat daya agresif dapat menghentikan proses latar belakang saat layar mati. Mengizinkan Taha memastikan pengingat 15 menit, Adzan, dan Iqamah berjalan tepat waktu.",
      openGuideFromSettingsLabel = "Buka Panduan Optimasi",
    )

    AppLanguage.FR -> OptimizationScreenCopy(
      title = "Guide d'Optimisation Batterie",
      subtitle = "Détectez les restrictions d'énergie pour garantir la fiabilité des alertes Taha en arrière-plan.",
      chipLabel = "Guide Batterie",
      detectedBadgeLabel = "Votre Appareil",
      statusRestrictedTitle = "Restrictions d'énergie détectées",
      statusRestrictedSubtitle = "Suivez ces étapes pour ajouter Taha à la liste blanche et éviter tout retard d'Azan.",
      statusOptimalTitle = "Taha est prêt pour des alertes fiables",
      statusOptimalSubtitle = "L'exécution en arrière-plan et les autorisations de notification sont optimales.",
      readinessScoreLabel = "Score de fiabilité",
      powerSaverActiveTitle = "Économiseur de batterie activé",
      powerSaverActiveBody = "L'économiseur d'énergie peut différer les tâches en arrière-plan. Excluez Taha des restrictions.",
      backgroundRestrictedTitle = "Activité en arrière-plan restreinte",
      backgroundRestrictedBody = "Choisissez « Non restreinte » dans les paramètres de batterie de l'application Taha.",
      checksHeader = "Vérifications Système & Batterie",
      checkBatteryExemptionTitle = "Exemption d'optimisation batterie",
      checkPowerSaverTitle = "Économiseur de batterie système",
      checkBackgroundActivityTitle = "Exécution en arrière-plan",
      checkNotificationsTitle = "Notifications autorisées",
      checkExactAlarmsTitle = "Alarmes & rappels exacts",
      passedLabel = "OK",
      actionNeededLabel = "À configurer",
      openBatterySettingsBtn = "Paramètres d'optimisation batterie",
      openOemPowerSettingsBtn = "Gestion énergie constructeur",
      openNotificationsSettingsBtn = "Paramètres de notification",
      openExactAlarmsBtn = "Autoriser les alarmes exactes",
      refreshStatusBtn = "Actualiser l'état",
      guideSectionTitle = "Étapes pour autoriser « Taha » selon votre téléphone",
      whyAzanNeedsThisTitle = "Pourquoi Taha a besoin de cette autorisation ?",
      whyAzanNeedsThisBody = "Les gestionnaires de batterie arrêtent souvent les tâches lorsque l'écran est verrouillé. Placer Taha en mode « Non restreinte » assure la ponctualité du rappel -15m, de l'Azan et de l'Iqamah.",
      openGuideFromSettingsLabel = "Ouvrir le guide d'optimisation",
    )

    AppLanguage.MS -> OptimizationScreenCopy(
      title = "Panduan Pengoptimuman Bateri",
      subtitle = "Kesan had kuasa peranti supaya Taha menghantar setiap amaran solat tepat pada masanya.",
      chipLabel = "Panduan Bateri",
      detectedBadgeLabel = "Peranti Dikesan",
      statusRestrictedTitle = "Sekatan Bateri Dikesan",
      statusRestrictedSubtitle = "Ikuti langkah di bawah untuk menyenaraiputihkan Taha bagi notifikasi Azan yang tepat.",
      statusOptimalTitle = "Taha Disenaraiputihkan & Dipercayai",
      statusOptimalSubtitle = "Peranti anda membenarkan Taha menjalankan peringatan sebelum solat, Azan, dan Iqamah.",
      readinessScoreLabel = "Kebolehpercayaan Amaran",
      powerSaverActiveTitle = "Penjimat Bateri Sistem Aktif",
      powerSaverActiveBody = "Penjimat Bateri Android boleh menangguhkan tugas latar belakang. Tetapkan Taha kepada Tanpa Sekatan.",
      backgroundRestrictedTitle = "Aktiviti Latar Belakang Disekat",
      backgroundRestrictedBody = "Buka Tetapan Bateri Aplikasi untuk Taha dan pilih «Tanpa Sekatan».",
      checksHeader = "Semakan Sistem & Kuasa",
      checkBatteryExemptionTitle = "Pengecualian Pengoptimuman Bateri",
      checkPowerSaverTitle = "Penjimat Bateri Sistem",
      checkBackgroundActivityTitle = "Aktiviti Latar Belakang Dibenarkan",
      checkNotificationsTitle = "Notifikasi Dibenarkan",
      checkExactAlarmsTitle = "Kebenaran Penggera Tepat",
      passedLabel = "Sedia",
      actionNeededLabel = "Tindakan Diperlukan",
      openBatterySettingsBtn = "Buka Tetapan Pengoptimuman Bateri",
      openOemPowerSettingsBtn = "Buka Kuasa OEM / Autostart",
      openNotificationsSettingsBtn = "Tetapan Notifikasi",
      openExactAlarmsBtn = "Benarkan Penggera Tepat",
      refreshStatusBtn = "Semak Semula Status",
      guideSectionTitle = "Langkah Penyenaraian Putih untuk Taha",
      whyAzanNeedsThisTitle = "Mengapa Taha Memerlukan Ini",
      whyAzanNeedsThisBody = "Pengurus kuasa pengeluar sering membekukan proses latar belakang apabila skrin tidur. Menetapkan Tanpa Sekatan memastikan Azan dan Iqamah berbunyi tepat.",
      openGuideFromSettingsLabel = "Buka Panduan Pengoptimuman",
    )

    AppLanguage.BN -> OptimizationScreenCopy(
      title = "ব্যাটারি অপ্টিমাইজেশন গাইড",
      subtitle = "সময়ে মতো আজান ও নামাজের অ্যালার্ট পেতে ডিভাইসের ব্যাটারি সীমাবদ্ধতা পরীক্ষা করুন।",
      chipLabel = "ব্যাটারি গাইড",
      detectedBadgeLabel = "আপনার ডিভাইস",
      statusRestrictedTitle = "ব্যাটারি সীমাবদ্ধতা শনাক্ত হয়েছে",
      statusRestrictedSubtitle = "নির্ভরযোগ্য ব্যাকগ্রাউন্ড আজান অ্যালার্টের জন্য নিচের ধাপগুলো অনুসরণ করুন।",
      statusOptimalTitle = "Taha নির্ভরযোগ্য অ্যালার্টের জন্য প্রস্তুত",
      statusOptimalSubtitle = "ব্যাকগ্রাউন্ড কার্যক্রম ও নোটিফিকেশন অনুমতি সঠিকভাবে চালু আছে।",
      readinessScoreLabel = "অ্যালার্ট প্রস্তুত স্কোর",
      powerSaverActiveTitle = "সিস্টেম ব্যাটারি সেভার চালু আছে",
      powerSaverActiveBody = "ব্যাটারি সেভার ব্যাকগ্রাউন্ড অ্যালার্ট বিলম্বিত করতে পারে। Taha-কে সীমাহীন (Unrestricted) রাখুন।",
      backgroundRestrictedTitle = "ব্যাকগ্রাউন্ড কার্যক্রম সীমিত",
      backgroundRestrictedBody = "অ্যাপ ব্যাটারি সেটিংসে গিয়ে Taha-এর জন্য «Unrestricted» নির্বাচন করুন।",
      checksHeader = "সিস্টেম ও পাওয়ার পরীক্ষা",
      checkBatteryExemptionTitle = "ব্যাটারি অপ্টিমাইজেশন ছাড়",
      checkPowerSaverTitle = "সিস্টেম ব্যাটারি সেভার",
      checkBackgroundActivityTitle = "ব্যাকগ্রাউন্ড কার্যক্রম অনুমোদিত",
      checkNotificationsTitle = "নোটিফিকেশন চালু",
      checkExactAlarmsTitle = "সঠিক সময়ের অ্যালার্ম অনুমতি",
      passedLabel = "প্রস্তুত",
      actionNeededLabel = "সেটিং প্রয়োজন",
      openBatterySettingsBtn = "ব্যাটারি অপ্টিমাইজেশন সেটিংস খুলুন",
      openOemPowerSettingsBtn = "ফোন নির্মাতার পাওয়ার সেটিংস",
      openNotificationsSettingsBtn = "নোটিফিকেশন সেটিংস",
      openExactAlarmsBtn = "সঠিক অ্যালার্ম অনুমতি দিন",
      refreshStatusBtn = "পুনরায় পরীক্ষা করুন",
      guideSectionTitle = "Taha হোয়াইটলিস্ট করার ধাপসমূহ",
      whyAzanNeedsThisTitle = "Taha-এর জন্য এটি কেন প্রয়োজন",
      whyAzanNeedsThisBody = "স্ক্রিন বন্ধ থাকলে অনেক ফোন ব্যাকগ্রাউন্ড কাজ থামিয়ে দেয়। Taha-কে ছাড় দিলে ফজরের আজান ও ইকামত সময়মতো বাজে।",
      openGuideFromSettingsLabel = "অপ্টিমাইজেশন গাইড খুলুন",
    )

    AppLanguage.DE -> OptimizationScreenCopy(
      title = "Akku- & Alarm-Optimierung",
      subtitle = "Prüfen Sie Energiesparlimits, damit Taha jeden Gebetsruf pünktlich auslöst.",
      chipLabel = "Akku-Leitfaden",
      detectedBadgeLabel = "Erkanntes Gerät",
      statusRestrictedTitle = "Akku-Einschränkungen erkannt",
      statusRestrictedSubtitle = "Folgen Sie diesen Schritten, um Taha für zuverlässige Azan-Alarme freizugeben.",
      statusOptimalTitle = "Taha ist vollständig freigegeben",
      statusOptimalSubtitle = "Hintergrundaktivität und Benachrichtigungen sind optimal konfiguriert.",
      readinessScoreLabel = "Alarm-Zuverlässigkeit",
      powerSaverActiveTitle = "System-Energiesparmodus aktiv",
      powerSaverActiveBody = "Der Energiesparmodus kann Hintergrundalarme verzögern. Setzen Sie Taha auf «Uneingeschränkt».",
      backgroundRestrictedTitle = "Hintergrundaktivität eingeschränkt",
      backgroundRestrictedBody = "Öffnen Sie die App-Akkueinstellungen und wählen Sie für Taha «Uneingeschränkt».",
      checksHeader = "System- & Energieprüfungen",
      checkBatteryExemptionTitle = "Akku-Optimierungsausnahme",
      checkPowerSaverTitle = "System-Energiesparmodus",
      checkBackgroundActivityTitle = "Hintergrundaktivität erlaubt",
      checkNotificationsTitle = "Benachrichtigungen aktiv",
      checkExactAlarmsTitle = "Exakte Wecker & Erinnerungen",
      passedLabel = "Bereit",
      actionNeededLabel = "Aktion nötig",
      openBatterySettingsBtn = "Akku-Optimierung öffnen",
      openOemPowerSettingsBtn = "Hersteller-Energieverwaltung",
      openNotificationsSettingsBtn = "Benachrichtigungseinstellungen",
      openExactAlarmsBtn = "Exakte Alarme erlauben",
      refreshStatusBtn = "Status neu prüfen",
      guideSectionTitle = "Schritt-für-Schritt-Freigabe für Taha",
      whyAzanNeedsThisTitle = "Warum Taha dies benötigt",
      whyAzanNeedsThisBody = "Viele Smartphones beenden Hintergrundaufgaben bei ausgeschaltetem Bildschirm. Die Freigabe garantiert pünktliche Vorab-, Azan- und Iqamah-Alarme.",
      openGuideFromSettingsLabel = "Optimierungsleitfaden öffnen",
    )

    AppLanguage.ES -> OptimizationScreenCopy(
      title = "Guía de Optimización y Batería",
      subtitle = "Detecta límites de energía para que Taha entregue cada llamada a la oración a tiempo.",
      chipLabel = "Guía de Batería",
      detectedBadgeLabel = "Dispositivo Detectado",
      statusRestrictedTitle = "Restricciones de Batería Detectadas",
      statusRestrictedSubtitle = "Sigue estos pasos para excluir a Taha y recibir alertas puntuales del Azan.",
      statusOptimalTitle = "Taha está en lista blanca y listo",
      statusOptimalSubtitle = "La actividad en segundo plano y las notificaciones funcionan correctamente.",
      readinessScoreLabel = "Fiabilidad de Alertas",
      powerSaverActiveTitle = "Ahorro de Batería Activo",
      powerSaverActiveBody = "El ahorro de batería puede retrasar tareas en segundo plano. Configura Taha como «Sin restricciones».",
      backgroundRestrictedTitle = "Actividad en Segundo Plano Restringida",
      backgroundRestrictedBody = "Abre los ajustes de batería de Taha y selecciona «Sin restricciones».",
      checksHeader = "Comprobaciones del Sistema",
      checkBatteryExemptionTitle = "Exención de optimización de batería",
      checkPowerSaverTitle = "Ahorro de batería del sistema",
      checkBackgroundActivityTitle = "Actividad en segundo plano",
      checkNotificationsTitle = "Notificaciones habilitadas",
      checkExactAlarmsTitle = "Alarmas y recordatorios exactos",
      passedLabel = "Listo",
      actionNeededLabel = "Requiere ajuste",
      openBatterySettingsBtn = "Abrir Optimización de Batería",
      openOemPowerSettingsBtn = "Ajustes de Energía / Inicio Automático",
      openNotificationsSettingsBtn = "Ajustes de Notificación",
      openExactAlarmsBtn = "Permitir Alarmas Exactas",
      refreshStatusBtn = "Volver a comprobar",
      guideSectionTitle = "Pasos para autorizar a Taha",
      whyAzanNeedsThisTitle = "¿Por qué Taha necesita esto?",
      whyAzanNeedsThisBody = "Los fabricantes suelen pausar procesos con la pantalla apagada. Excluir a Taha asegura puntualidad en avisos previos, Azan e Iqamah.",
      openGuideFromSettingsLabel = "Abrir Guía de Optimización",
    )

    AppLanguage.EN -> OptimizationScreenCopy(
      title = "Optimization Guide",
      subtitle = "Detect device battery saver & OEM power limits so Taha delivers every prayer alert on time.",
      chipLabel = "Optimization Guide",
      detectedBadgeLabel = "Detected Device",
      statusRestrictedTitle = "Battery Restrictions Detected",
      statusRestrictedSubtitle = "Follow the tailored steps below to whitelist Taha for reliable background prayer & Iqamah notifications.",
      statusOptimalTitle = "Taha Is Whitelisted & Reliable",
      statusOptimalSubtitle = "Your device allows Taha to run background alerts for pre-prayer reminders, Azan, and Iqamah on time.",
      readinessScoreLabel = "Alert Reliability",
      powerSaverActiveTitle = "System Battery Saver Is Active",
      powerSaverActiveBody = "Android Battery Saver can defer background workers. Keep Taha set to Unrestricted or pause Battery Saver overnight.",
      backgroundRestrictedTitle = "Background Activity Restricted",
      backgroundRestrictedBody = "Android is restricting Taha in the background. Open App Battery Settings and select \"Unrestricted\".",
      checksHeader = "Live System & Power Checks",
      checkBatteryExemptionTitle = "Battery Optimization Exemption",
      checkPowerSaverTitle = "System Battery Saver",
      checkBackgroundActivityTitle = "Background Activity Allowed",
      checkNotificationsTitle = "Notifications Enabled",
      checkExactAlarmsTitle = "Alarms & Reminders Permission",
      passedLabel = "Ready",
      actionNeededLabel = "Action Needed",
      openBatterySettingsBtn = "Open Battery Optimization Settings",
      openOemPowerSettingsBtn = "Open OEM Power / Autostart",
      openNotificationsSettingsBtn = "Notification Settings",
      openExactAlarmsBtn = "Allow Exact Alarms",
      refreshStatusBtn = "Re-check Status",
      guideSectionTitle = "Step-by-Step Whitelisting for Taha",
      whyAzanNeedsThisTitle = "Why Taha Needs Whitelisting",
      whyAzanNeedsThisBody = "Phone makers often freeze background workers when the screen sleeps. Whitelisting Taha ensures your 15-minute pre-prayer reminder, Azan call, and 15-minute Iqamah reminder fire accurately.",
      openGuideFromSettingsLabel = "Open Optimization Guide",
    )
  }

  fun oemGuide(group: OemManufacturerGroup, language: AppLanguage): OemGuideCopy {
    return when (language) {
      AppLanguage.AR -> arabicOemGuide(group)
      AppLanguage.UR -> urduOemGuide(group)
      AppLanguage.TR -> turkishOemGuide(group)
      AppLanguage.ID -> indonesianOemGuide(group)
      AppLanguage.MS -> malayOemGuide(group)
      AppLanguage.BN -> bengaliOemGuide(group)
      AppLanguage.FR -> frenchOemGuide(group)
      AppLanguage.DE -> germanOemGuide(group)
      AppLanguage.ES -> spanishOemGuide(group)
      AppLanguage.EN -> englishOemGuide(group)
    }
  }

  private fun englishOemGuide(group: OemManufacturerGroup): OemGuideCopy = when (group) {
    OemManufacturerGroup.XIAOMI -> OemGuideCopy(
      group = group,
      manufacturerLabel = "Xiaomi / Redmi / POCO",
      osEnvironmentName = "MIUI / HyperOS",
      summary = "Xiaomi stops background prayer tasks unless both Battery Saver and Autostart are unlocked for Taha.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. Set Battery Saver to \"No restrictions\"",
          description = "Open Settings → Apps → Manage apps → Taha → Battery saver, and choose \"No restrictions\".",
        ),
        OptimizationStepCopy(
          title = "2. Enable Autostart for Taha",
          description = "Open Security app → Permissions → Background autostart (or Autostart), and toggle ON for Taha.",
        ),
        OptimizationStepCopy(
          title = "3. Lock Taha in Recent Apps",
          description = "Open the Recent Apps switcher, press and hold the Taha card, and tap the Lock icon so MIUI does not clear it.",
        ),
      ),
    )

    OemManufacturerGroup.SAMSUNG -> OemGuideCopy(
      group = group,
      manufacturerLabel = "Samsung Galaxy",
      osEnvironmentName = "One UI",
      summary = "Samsung One UI puts apps into Sleeping or Deep Sleeping lists automatically if not excluded.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. Set App Battery to \"Unrestricted\"",
          description = "Open Settings → Apps → Taha → Battery, and select \"Unrestricted\" instead of Optimized.",
        ),
        OptimizationStepCopy(
          title = "2. Add Taha to \"Never auto sleeping apps\"",
          description = "Go to Settings → Device care → Battery → Background usage limits → Never auto sleeping apps, tap +, and select Taha.",
        ),
        OptimizationStepCopy(
          title = "3. Keep Adaptive Battery from throttling",
          description = "Under Battery → More battery settings, verify Adaptive battery does not pause Taha before Fajr.",
        ),
      ),
    )

    OemManufacturerGroup.HUAWEI_HONOR -> OemGuideCopy(
      group = group,
      manufacturerLabel = "Huawei / Honor",
      osEnvironmentName = "EMUI / MagicOS",
      summary = "Huawei/Honor manages background launch automatically by default and blocks alarms unless switched to manual.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. Switch App Launch to \"Manage manually\"",
          description = "Open Settings → Battery → App launch → find Taha → toggle OFF \"Manage automatically\".",
        ),
        OptimizationStepCopy(
          title = "2. Enable all 3 background toggles",
          description = "In the popup for Taha, turn ON Auto-launch, Secondary launch, and Run in background.",
        ),
        OptimizationStepCopy(
          title = "3. Allow Battery Optimization exemption",
          description = "Go to Settings → Apps → Special access → Battery optimization → All apps → Taha → choose \"Don't allow\".",
        ),
      ),
    )

    OemManufacturerGroup.OPPO_REALME_ONEPLUS -> OemGuideCopy(
      group = group,
      manufacturerLabel = "Oppo / Realme / OnePlus",
      osEnvironmentName = "ColorOS / OxygenOS",
      summary = "ColorOS and OxygenOS restrict background wakeups overnight unless auto-launch and background activity are permitted.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. Allow Background Activity & Auto-launch",
          description = "Open Settings → Apps → App management → Taha → Battery usage, and enable \"Allow foreground activity\", \"Allow background activity\", and \"Allow auto-launch\".",
        ),
        OptimizationStepCopy(
          title = "2. Disable Sleep Standby Optimization",
          description = "Go to Settings → Battery → More settings → Sleep standby optimization, and switch it OFF for accurate Fajr reminders.",
        ),
        OptimizationStepCopy(
          title = "3. Lock Taha in Recents",
          description = "Swipe up to Recents, tap the 3-dot menu above Taha, and tap \"Lock\".",
        ),
      ),
    )

    OemManufacturerGroup.VIVO -> OemGuideCopy(
      group = group,
      manufacturerLabel = "Vivo / iQOO",
      osEnvironmentName = "FuntouchOS / OriginOS",
      summary = "Vivo restricts background workers unless High background power consumption and Autostart are turned on.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. Allow High Background Power Usage",
          description = "Open Settings → Battery → Background power consumption management → select Taha → choose \"Allow high background power consumption\".",
        ),
        OptimizationStepCopy(
          title = "2. Enable Autostart in iManager",
          description = "Open iManager → App manager → Permission management → Autostart, and switch ON for Taha.",
        ),
      ),
    )

    OemManufacturerGroup.GENERIC -> OemGuideCopy(
      group = group,
      manufacturerLabel = "Stock Android / Pixel / Other",
      osEnvironmentName = "Android AOSP",
      summary = "Keep Taha on Unrestricted battery usage and ensure notifications and alarms remain enabled.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. Choose \"Unrestricted\" App Battery Usage",
          description = "Open Settings → Apps → Taha → App battery usage, and select \"Unrestricted\".",
        ),
        OptimizationStepCopy(
          title = "2. Verify Notifications & Alarms Are Allowed",
          description = "Ensure Notifications are enabled for Taha and \"Alarms & reminders\" is permitted on Android 12+.",
        ),
        OptimizationStepCopy(
          title = "3. Watch System Battery Saver Overnight",
          description = "If Battery Saver is scheduled on a timer, exclude Taha or disable extreme power saving so Fajr and Iqamah alerts remain punctual.",
        ),
      ),
    )
  }

  private fun arabicOemGuide(group: OemManufacturerGroup): OemGuideCopy = when (group) {
    OemManufacturerGroup.XIAOMI -> OemGuideCopy(
      group = group,
      manufacturerLabel = "شاومي / ريدمي / بوكو",
      osEnvironmentName = "MIUI / HyperOS",
      summary = "تقوم هواتف شاومي بإيقاف تنبيهات الخلفية ما لم يتم تفعيل التشغيل التلقائي واختيار «بلا قيود» لتطبيق طه.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. ضبط موفر البطارية على «بلا قيود»",
          description = "افتح الإعدادات ← التطبيقات ← إدارة التطبيقات ← طه (Taha) ← موفر البطارية، واختر «بلا قيود».",
        ),
        OptimizationStepCopy(
          title = "2. تفعيل التشغيل التلقائي (Autostart)",
          description = "افتح تطبيق الحماية (Security) ← الأذونات ← التشغيل التلقائي في الخلفية، وفعّل الخيار لتطبيق طه.",
        ),
        OptimizationStepCopy(
          title = "3. قفل طه في التطبيقات الحديثة",
          description = "افتح قائمة التطبيقات الحديثة، اضغط مطولاً على بطاقة طه واختر أيقونة القفل حتى لا يُغلق تلقائياً.",
        ),
      ),
    )

    OemManufacturerGroup.SAMSUNG -> OemGuideCopy(
      group = group,
      manufacturerLabel = "سامسونج جالكسي",
      osEnvironmentName = "One UI",
      summary = "يقوم نظام سامسونج بوضع التطبيقات في وضع السكون تلقائياً ما لم يُستثنَ تطبيق طه.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. اختيار البطارية «غير مقيدة»",
          description = "افتح الإعدادات ← التطبيقات ← طه (Taha) ← البطارية، واختر «غير مقيدة» بدلاً من محسّنة.",
        ),
        OptimizationStepCopy(
          title = "2. الإضافة إلى التطبيقات التي لا تدخل في السكون أبداً",
          description = "انتقل إلى الإعدادات ← العناية بالجهاز ← البطارية ← حدود استخدام الخلفية ← التطبيقات التي لا تدخل في السكون مطلقاً، وأضف طه.",
        ),
        OptimizationStepCopy(
          title = "3. التأكد من تفعيل الإشعارات",
          description = "تأكد أن جميع قنوات الإشعارات (الأذان، تذكير 15 دقيقة، الإقامة) مسموحة لتطبيق طه.",
        ),
      ),
    )

    OemManufacturerGroup.HUAWEI_HONOR -> OemGuideCopy(
      group = group,
      manufacturerLabel = "هواوي / أونر",
      osEnvironmentName = "EMUI / MagicOS",
      summary = "تدير هواتف هواوي وأونر التشغيل التلقائي افتراضياً وتغلق المهام في الخلفية إذا لم تُحوّل إلى الإدارة اليدوية.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. تحويل تشغيل التطبيق إلى «إدارة يدوية»",
          description = "افتح الإعدادات ← البطارية ← تشغيل التطبيقات ← ابحث عن طه (Taha) وأوقف «الإدارة تلقائياً».",
        ),
        OptimizationStepCopy(
          title = "2. تفعيل الخيارات الثلاثة للخلفية",
          description = "في النافذة المنبثقة لتطبيق طه، فعّل: التشغيل التلقائي، التشغيل الثانوي، والتشغيل في الخلفية.",
        ),
        OptimizationStepCopy(
          title = "3. استثناء تحسين البطارية",
          description = "من الإعدادات ← التطبيقات ← وصول خاص ← تحسين البطارية ← جميع التطبيقات ← طه ← اختر «عدم السماح».",
        ),
      ),
    )

    OemManufacturerGroup.OPPO_REALME_ONEPLUS -> OemGuideCopy(
      group = group,
      manufacturerLabel = "أوبو / ريلمي / ون بلس",
      osEnvironmentName = "ColorOS / OxygenOS",
      summary = "تقيد هذه الأنظمة العمل في الخلفية ليلاً ما لم يُسمح بالتشغيل في الخلفية والتشغيل التلقائي لتطبيق طه.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. السماح بالنشاط في الخلفية والتشغيل التلقائي",
          description = "افتح الإعدادات ← التطبيقات ← إدارة التطبيقات ← طه (Taha) ← استخدام البطارية، وفعّل النشاط في الخلفية والتشغيل التلقائي.",
        ),
        OptimizationStepCopy(
          title = "2. إيقاف تحسين وضع الاستعداد أثناء النوم",
          description = "من الإعدادات ← البطارية ← إعدادات إضافية ← أوقف «تحسين وضع الاستعداد أثناء النوم» لضمان أذان الفجر.",
        ),
        OptimizationStepCopy(
          title = "3. قفل التطبيق في شاشة التطبيقات الحديثة",
          description = "افتح التطبيقات الحديثة ← القائمة (⋮) فوق بطاقة طه ← اختر «قفل».",
        ),
      ),
    )

    OemManufacturerGroup.VIVO -> OemGuideCopy(
      group = group,
      manufacturerLabel = "فيفو / iQOO",
      osEnvironmentName = "FuntouchOS / OriginOS",
      summary = "تمنع هواتف فيفو التنبيهات في الخلفية ما لم يُفعّل استهلاك الطاقة المرتفع والتشغيل التلقائي.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. السماح باستهلاك الطاقة المرتفع في الخلفية",
          description = "افتح الإعدادات ← البطارية ← إدارة استهلاك الطاقة في الخلفية ← اختر طه ← «السماح باستهلاك الطاقة المرتفع في الخلفية».",
        ),
        OptimizationStepCopy(
          title = "2. تفعيل التشغيل التلقائي من iManager",
          description = "افتح iManager ← مدير التطبيقات ← إدارة الأذونات ← التشغيل التلقائي، وفعّله لتطبيق طه.",
        ),
      ),
    )

    OemManufacturerGroup.GENERIC -> OemGuideCopy(
      group = group,
      manufacturerLabel = "أندرويد القياسي / بيكسل / أخرى",
      osEnvironmentName = "Android AOSP",
      summary = "اجعل استخدام البطارية لتطبيق طه «غير مقيد» وتأكد من السماح بالإشعارات والتنبيهات الدقيقة.",
      steps = listOf(
        OptimizationStepCopy(
          title = "1. ضبط استخدام البطارية على «غير مقيد»",
          description = "افتح الإعدادات ← التطبيقات ← طه (Taha) ← استخدام البطارية للتطبيق، واختر «غير مقيد».",
        ),
        OptimizationStepCopy(
          title = "2. التحقق من الإشعارات والتنبيهات الدقيقة",
          description = "تأكد من تفعيل الإشعارات والسماح بـ «التنبيهات والتذكيرات» لتطبيق طه في أندرويد 12 فأحدث.",
        ),
        OptimizationStepCopy(
          title = "3. الانتباه لموفر البطارية أثناء الليل",
          description = "يفضّل استثناء طه أو إيقاف موفر البطارية الشديد ليلاً لضمان دقة أذان الفجر وتذكير الإقامة.",
        ),
      ),
    )
  }

  private fun urduOemGuide(group: OemManufacturerGroup): OemGuideCopy {
    val base = englishOemGuide(group)
    return base.copy(
      summary = when (group) {
        OemManufacturerGroup.XIAOMI -> "شیاومی میں Taha کو آٹو اسٹارٹ اور «کوئی پابندی نہیں» پر رکھنا ضروری ہے۔"
        OemManufacturerGroup.SAMSUNG -> "سام سنگ میں Taha کو «غیر محدود» اور Never sleeping apps میں شامل کریں۔"
        OemManufacturerGroup.HUAWEI_HONOR -> "ہواوے/آنر میں Taha کے لیے App launch کو مینوئل کر کے تینوں بیک گراؤنڈ آپشنز آن کریں۔"
        OemManufacturerGroup.OPPO_REALME_ONEPLUS -> "اوپو/ریئل می/ون پلس میں Taha کو بیک گراؤنڈ سرگرمی اور آٹو لانچ کی اجازت دیں۔"
        OemManufacturerGroup.VIVO -> "ویوو میں Taha کے لیے ہائی بیک گراؤنڈ پاور استعمال اور آٹو اسٹارٹ آن کریں۔"
        OemManufacturerGroup.GENERIC -> "Taha کو «غیر محدود» بیٹری پر رکھیں اور نوٹیفکیشنز آن رکھیں۔"
      }
    )
  }

  private fun turkishOemGuide(group: OemManufacturerGroup): OemGuideCopy {
    val base = englishOemGuide(group)
    return base.copy(
      summary = when (group) {
        OemManufacturerGroup.XIAOMI -> "Xiaomi/MIUI cihazlarda Taha için Otomatik Başlatma ve «Kısıtlama yok» ayarını açın."
        OemManufacturerGroup.SAMSUNG -> "Samsung One UI'da Taha'i «Kısıtlanmamış» yapın ve uyutulmayan uygulamalara ekleyin."
        OemManufacturerGroup.HUAWEI_HONOR -> "Huawei/Honor cihazlarda Taha için Uygulama Başlatmayı manuel yönetin ve arka plan izinlerini açın."
        OemManufacturerGroup.OPPO_REALME_ONEPLUS -> "Oppo/Realme/OnePlus cihazlarda Taha için arka plan etkinliğine ve otomatik başlatmaya izin verin."
        OemManufacturerGroup.VIVO -> "Vivo cihazlarda Taha için yüksek arka plan güç kullanımını ve otomatik başlatmayı etkinleştirin."
        OemManufacturerGroup.GENERIC -> "Taha için pil kullanımını «Kısıtlanmamış» olarak ayarlayın ve bildirim izinlerini açık tutun."
      }
    )
  }

  private fun indonesianOemGuide(group: OemManufacturerGroup): OemGuideCopy {
    val base = englishOemGuide(group)
    return base.copy(
      summary = when (group) {
        OemManufacturerGroup.XIAOMI -> "Di Xiaomi/MIUI, aktifkan Mulai Otomatis dan pilih «Tanpa pembatasan» untuk Taha."
        OemManufacturerGroup.SAMSUNG -> "Di Samsung One UI, atur baterai Taha ke «Tidak dibatasi» dan masukkan ke aplikasi tidak pernah tidur."
        OemManufacturerGroup.HUAWEI_HONOR -> "Di Huawei/Honor, ubah Peluncuran Aplikasi Taha ke manual dan izinkan semua aktivitas latar belakang."
        OemManufacturerGroup.OPPO_REALME_ONEPLUS -> "Di Oppo/Realme/OnePlus, izinkan aktivitas latar belakang dan mulai otomatis untuk Taha."
        OemManufacturerGroup.VIVO -> "Di Vivo, aktifkan penggunaan daya latar belakang tinggi dan mulai otomatis untuk Taha."
        OemManufacturerGroup.GENERIC -> "Pilih baterai «Tidak dibatasi» untuk Taha dan pastikan notifikasi serta alarm diizinkan."
      }
    )
  }

  private fun frenchOemGuide(group: OemManufacturerGroup): OemGuideCopy {
    val base = englishOemGuide(group)
    return base.copy(
      summary = when (group) {
        OemManufacturerGroup.XIAOMI -> "Sur Xiaomi/MIUI, activez le démarrage automatique et sélectionnez « Aucune restriction » pour Taha."
        OemManufacturerGroup.SAMSUNG -> "Sur Samsung One UI, réglez Taha sur « Non restreinte » et ajoutez-le aux applications jamais en veille."
        OemManufacturerGroup.HUAWEI_HONOR -> "Sur Huawei/Honor, passez le lancement de Taha en gestion manuelle et activez les trois options d'arrière-plan."
        OemManufacturerGroup.OPPO_REALME_ONEPLUS -> "Sur Oppo/Realme/OnePlus, autorisez l'activité en arrière-plan et le démarrage automatique pour Taha."
        OemManufacturerGroup.VIVO -> "Sur Vivo, autorisez la consommation élevée en arrière-plan et le démarrage automatique pour Taha."
        OemManufacturerGroup.GENERIC -> "Réglez l'utilisation de la batterie de Taha sur « Non restreinte » et gardez les notifications actives."
      }
    )
  }

  private fun malayOemGuide(group: OemManufacturerGroup): OemGuideCopy {
    val base = englishOemGuide(group)
    return base.copy(
      summary = when (group) {
        OemManufacturerGroup.XIAOMI -> "Pada Xiaomi/MIUI, aktifkan Autostart dan pilih «Tiada sekatan» untuk Taha."
        OemManufacturerGroup.SAMSUNG -> "Pada Samsung One UI, tetapkan bateri Taha kepada «Tanpa sekatan» dan masukkan ke senarai tidak pernah tidur."
        OemManufacturerGroup.HUAWEI_HONOR -> "Pada Huawei/Honor, tukar Pelancaran Aplikasi Taha ke manual dan benarkan aktiviti latar belakang."
        OemManufacturerGroup.OPPO_REALME_ONEPLUS -> "Pada Oppo/Realme/OnePlus, benarkan aktiviti latar belakang dan mula automatik untuk Taha."
        OemManufacturerGroup.VIVO -> "Pada Vivo, benarkan penggunaan kuasa latar belakang tinggi dan autostart untuk Taha."
        OemManufacturerGroup.GENERIC -> "Tetapkan penggunaan bateri Taha kepada «Tanpa sekatan» dan pastikan notifikasi aktif."
      }
    )
  }

  private fun bengaliOemGuide(group: OemManufacturerGroup): OemGuideCopy {
    val base = englishOemGuide(group)
    return base.copy(
      summary = when (group) {
        OemManufacturerGroup.XIAOMI -> "Xiaomi/MIUI ডিভাইসে Taha-এর জন্য Autostart এবং «No restrictions» চালু করুন।"
        OemManufacturerGroup.SAMSUNG -> "Samsung One UI-তে Taha-এর ব্যাটারি «Unrestricted» করুন এবং Never sleeping apps-এ যোগ করুন।"
        OemManufacturerGroup.HUAWEI_HONOR -> "Huawei/Honor-এ Taha-এর App Launch ম্যানুয়াল করে ব্যাকগ্রাউন্ড অনুমতি চালু করুন।"
        OemManufacturerGroup.OPPO_REALME_ONEPLUS -> "Oppo/Realme/OnePlus-এ Taha-এর জন্য ব্যাকগ্রাউন্ড কার্যক্রম ও অটো-লঞ্চ চালু রাখুন।"
        OemManufacturerGroup.VIVO -> "Vivo-তে Taha-এর জন্য হাই ব্যাকগ্রাউন্ড পাওয়ার এবং অটোস্টার্ট অনুমতি দিন।"
        OemManufacturerGroup.GENERIC -> "Taha-এর ব্যাটারি ব্যবহার «Unrestricted» রাখুন এবং অ্যালার্ম অনুমতি চালু রাখুন।"
      }
    )
  }

  private fun germanOemGuide(group: OemManufacturerGroup): OemGuideCopy {
    val base = englishOemGuide(group)
    return base.copy(
      summary = when (group) {
        OemManufacturerGroup.XIAOMI -> "Auf Xiaomi/MIUI Autostart aktivieren und Energiesparmodus für Taha auf «Keine Beschränkung» stellen."
        OemManufacturerGroup.SAMSUNG -> "Auf Samsung One UI Akku für Taha auf «Uneingeschränkt» stellen und vor Ruhemodus schützen."
        OemManufacturerGroup.HUAWEI_HONOR -> "Auf Huawei/Honor den App-Start für Taha auf manuell stellen und Hintergrundaktivität erlauben."
        OemManufacturerGroup.OPPO_REALME_ONEPLUS -> "Auf Oppo/Realme/OnePlus Hintergrundaktivität und Autostart für Taha freigeben."
        OemManufacturerGroup.VIVO -> "Auf Vivo hohen Hintergrund-Stromverbrauch und Autostart für Taha erlauben."
        OemManufacturerGroup.GENERIC -> "Akkuverbrauch für Taha auf «Uneingeschränkt» stellen und Alarme erlauben."
      }
    )
  }

  private fun spanishOemGuide(group: OemManufacturerGroup): OemGuideCopy {
    val base = englishOemGuide(group)
    return base.copy(
      summary = when (group) {
        OemManufacturerGroup.XIAOMI -> "En Xiaomi/MIUI, activa Inicio automático y selecciona «Sin restricciones» para Taha."
        OemManufacturerGroup.SAMSUNG -> "En Samsung One UI, pon Taha en «Sin restricciones» y añádelo a aplicaciones nunca inactivas."
        OemManufacturerGroup.HUAWEI_HONOR -> "En Huawei/Honor, cambia el inicio de Taha a gestión manual y permite la ejecución en segundo plano."
        OemManufacturerGroup.OPPO_REALME_ONEPLUS -> "En Oppo/Realme/OnePlus, permite actividad en segundo plano e inicio automático para Taha."
        OemManufacturerGroup.VIVO -> "En Vivo, permite alto consumo en segundo plano e inicio automático para Taha."
        OemManufacturerGroup.GENERIC -> "Configura la batería de Taha en «Sin restricciones» y mantén activas las notificaciones."
      }
    )
  }
}
