package com.taha.azanquran.localization

import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.IslamicEventCategory
import com.taha.azanquran.domain.prayer.SunnahFastType

data class FastingEventsStrings(
  val fastingTrackerTitle: String,
  val fastingTrackerSubtitle: String,
  val markTodayFasted: String,
  val fastedTodayLabel: String,
  val totalFastedLabel: String,
  val upcomingSunnahTitle: String,
  val mondaySunnahLabel: String,
  val thursdaySunnahLabel: String,
  val whiteDaysLabel: String,
  val ashuraLabel: String,
  val arafahLabel: String,
  val voluntaryFastLabel: String,
  val islamicEventsTitle: String,
  val todayBadge: String,
  val tomorrowBadge: String,
  val daysUntilSuffix: String,
  val dndSectionTitle: String,
  val dndAccessGranted: String,
  val dndAccessMissing: String,
  val grantDndAccessButton: String,
  val silentDurationLabel: String,
  val preAzanLeadLabel: String,
  val iqamaDelayLabel: String,
  val nearbyMosquesChip: String,
  val nearbyMosquesAction: String,
  val nearbyMosquesUnavailable: String,
  val minutesUnit: String,
) {
  fun fastTypeLabel(type: SunnahFastType): String = when (type) {
    SunnahFastType.MONDAY -> mondaySunnahLabel
    SunnahFastType.THURSDAY -> thursdaySunnahLabel
    SunnahFastType.WHITE_DAYS -> whiteDaysLabel
    SunnahFastType.ASHURA -> ashuraLabel
    SunnahFastType.ARAFAH -> arafahLabel
    SunnahFastType.VOLUNTARY -> voluntaryFastLabel
  }

  fun eventTitle(category: IslamicEventCategory, isArabic: Boolean = false): String =
    when (category) {
      IslamicEventCategory.ISLAMIC_NEW_YEAR ->
        if (isArabic) "رأس السنة الهجرية (1 محرم)" else "Islamic New Year (1 Muharram)"
      IslamicEventCategory.ASHURA ->
        if (isArabic) "يوم عاشوراء (10 محرم)" else "Day of Ashura (10 Muharram)"
      IslamicEventCategory.MAWLID ->
        if (isArabic) "المولد النبوي الشريف (12 ربيع الأول)" else "Mawlid al-Nabi (12 Rabi' al-Awwal)"
      IslamicEventCategory.ISRA_MIRAJ ->
        if (isArabic) "ليلة الإسراء والمعراج (27 رجب)" else "Isra & Mi'raj (27 Rajab)"
      IslamicEventCategory.MID_SHABAN ->
        if (isArabic) "ليلة النصف من شعبان (15 شعبان)" else "Mid-Sha'ban (15 Sha'ban)"
      IslamicEventCategory.RAMADAN_START ->
        if (isArabic) "بداية شهر رمضان المبارك (1 رمضان)" else "First Day of Ramadan (1 Ramadan)"
      IslamicEventCategory.LAYLAT_AL_QADR ->
        if (isArabic) "ليلة القدر (27 رمضان)" else "Laylat al-Qadr (27 Ramadan)"
      IslamicEventCategory.EID_AL_FITR ->
        if (isArabic) "عيد الفطر المبارك (1 شوال)" else "Eid al-Fitr (1 Shawwal)"
      IslamicEventCategory.DAY_OF_ARAFAH ->
        if (isArabic) "يوم عرفة (9 ذو الحجة)" else "Day of Arafah (9 Dhu al-Hijjah)"
      IslamicEventCategory.EID_AL_ADHA ->
        if (isArabic) "عيد الأضحى المبارك (10 ذو الحجة)" else "Eid al-Adha (10 Dhu al-Hijjah)"
    }
}

object FastingEventsCopy {

  fun forLanguage(language: AppLanguage): FastingEventsStrings = when (language) {
    AppLanguage.AR -> FastingEventsStrings(
      fastingTrackerTitle = "متابعة الصيام السنن",
      fastingTrackerSubtitle = "الإثنين والخميس والأيام البيض (13-14-15 هـ)",
      markTodayFasted = "تسجيل صيام اليوم",
      fastedTodayLabel = "صائم اليوم",
      totalFastedLabel = "أيام الصيام",
      upcomingSunnahTitle = "الأيام القادمة للصيام",
      mondaySunnahLabel = "صيام الإثنين",
      thursdaySunnahLabel = "صيام الخميس",
      whiteDaysLabel = "الأيام البيض (13-14-15)",
      ashuraLabel = "صيام عاشوراء",
      arafahLabel = "صيام يوم عرفة",
      voluntaryFastLabel = "صيام تطوع",
      islamicEventsTitle = "المناسبات الإسلامية القادمة",
      todayBadge = "اليوم",
      tomorrowBadge = "غداً",
      daysUntilSuffix = "يوم",
      dndSectionTitle = "الوضع الصامت التلقائي (عدم الإزعاج)",
      dndAccessGranted = "تم منح صلاحية عدم الإزعاج لاستعادة الوضع السابق تلقائياً",
      dndAccessMissing = "يتطلب إذن عدم الإزعاج لكتم الصوت واستعادته بعد الصلاة",
      grantDndAccessButton = "منح إذن عدم الإزعاج",
      silentDurationLabel = "مدة الصامت التلقائي",
      preAzanLeadLabel = "توقيت التنبيه قبل الأذان",
      iqamaDelayLabel = "توقيت تذكير الإقامة بعد الأذان",
      nearbyMosquesChip = "المساجد القريبة",
      nearbyMosquesAction = "البحث عن مساجد قريبة",
      nearbyMosquesUnavailable = "لا يوجد تطبيق خرائط متاح على هذا الجهاز",
      minutesUnit = "د",
    )

    AppLanguage.TR -> FastingEventsStrings(
      fastingTrackerTitle = "Sünnet Oruç Takibi",
      fastingTrackerSubtitle = "Pazartesi, Perşembe ve Eyyâm-ı Bîz (13-14-15 Hicri)",
      markTodayFasted = "Bugünü Oruçlu İşaretle",
      fastedTodayLabel = "Bugün Oruçlu",
      totalFastedLabel = "Tutulan Gün",
      upcomingSunnahTitle = "Yaklaşan Sünnet Oruçlar",
      mondaySunnahLabel = "Pazartesi Sünneti",
      thursdaySunnahLabel = "Perşembe Sünneti",
      whiteDaysLabel = "Eyyâm-ı Bîz (13-14-15)",
      ashuraLabel = "Aşure Orucu",
      arafahLabel = "Arefe Orucu",
      voluntaryFastLabel = "Nafile Oruç",
      islamicEventsTitle = "Yaklaşan İslami Günler",
      todayBadge = "Bugün",
      tomorrowBadge = "Yarın",
      daysUntilSuffix = "gün",
      dndSectionTitle = "Otomatik Sessiz / Rahatsız Etme",
      dndAccessGranted = "Rahatsız Etme erişimi verildi",
      dndAccessMissing = "Namazda otomatik sessiz için Rahatsız Etme izni gerekli",
      grantDndAccessButton = "Rahatsız Etme İzni Ver",
      silentDurationLabel = "Otomatik Sessiz Süresi",
      preAzanLeadLabel = "Ezan Öncesi Hatırlatma",
      iqamaDelayLabel = "Ezandan Sonra İkamet Süresi",
      nearbyMosquesChip = "Yakındaki Camiler",
      nearbyMosquesAction = "Yakındaki Camileri Bul",
      nearbyMosquesUnavailable = "Bu cihazda harita veya tarayıcı bulunamadı",
      minutesUnit = "dk",
    )

    AppLanguage.ID -> FastingEventsStrings(
      fastingTrackerTitle = "Pelacak Puasa Sunnah",
      fastingTrackerSubtitle = "Senin, Kamis & Ayyamul Bidh (13-14-15 Hijriah)",
      markTodayFasted = "Tandai Puasa Hari Ini",
      fastedTodayLabel = "Berpuasa Hari Ini",
      totalFastedLabel = "Hari Puasa",
      upcomingSunnahTitle = "Jadwal Puasa Sunnah Berikutnya",
      mondaySunnahLabel = "Puasa Senin",
      thursdaySunnahLabel = "Puasa Kamis",
      whiteDaysLabel = "Ayyamul Bidh (13-14-15)",
      ashuraLabel = "Puasa Asyura",
      arafahLabel = "Puasa Arafah",
      voluntaryFastLabel = "Puasa Sunnah",
      islamicEventsTitle = "Hari Besar Islam Mendatang",
      todayBadge = "Hari Ini",
      tomorrowBadge = "Besok",
      daysUntilSuffix = "hari",
      dndSectionTitle = "Mode Senyap Otomatis (DND)",
      dndAccessGranted = "Izin Jangan Ganggu aktif untuk pemulihan otomatis",
      dndAccessMissing = "Perlu izin Jangan Ganggu untuk mode senyap saat shalat",
      grantDndAccessButton = "Berikan Izin DND",
      silentDurationLabel = "Durasi Mode Senyap",
      preAzanLeadLabel = "Pengingat Sebelum Adzan",
      iqamaDelayLabel = "Jeda Pengingat Iqamah",
      nearbyMosquesChip = "Masjid Terdekat",
      nearbyMosquesAction = "Cari Masjid Terdekat",
      nearbyMosquesUnavailable = "Tidak ada aplikasi peta atau peramban",
      minutesUnit = "mnt",
    )

    AppLanguage.FR -> FastingEventsStrings(
      fastingTrackerTitle = "Suivi du Jeûne Sunnah",
      fastingTrackerSubtitle = "Lundi, Jeudi & Jours Blancs (13-14-15 Hégire)",
      markTodayFasted = "Marquer aujourd'hui jeûné",
      fastedTodayLabel = "Jeûne enregistré",
      totalFastedLabel = "Jours jeûnés",
      upcomingSunnahTitle = "Prochains jeûnes Sunnah",
      mondaySunnahLabel = "Jeûne du Lundi",
      thursdaySunnahLabel = "Jeûne du Jeudi",
      whiteDaysLabel = "Jours Blancs (13-14-15)",
      ashuraLabel = "Jeûne d'Achoura",
      arafahLabel = "Jour d'Arafah",
      voluntaryFastLabel = "Jeûne volontaire",
      islamicEventsTitle = "Événements Islamiques à Venir",
      todayBadge = "Aujourd'hui",
      tomorrowBadge = "Demain",
      daysUntilSuffix = "j",
      dndSectionTitle = "Mode Silencieux Auto (NPD)",
      dndAccessGranted = "Accès Ne Pas Déranger accordé",
      dndAccessMissing = "Autorisation Ne Pas Déranger requise pendant la prière",
      grantDndAccessButton = "Autoriser NPD",
      silentDurationLabel = "Durée du mode silencieux",
      preAzanLeadLabel = "Rappel avant l'Azan",
      iqamaDelayLabel = "Délai d'Iqamah après l'Azan",
      nearbyMosquesChip = "Mosquées proches",
      nearbyMosquesAction = "Trouver des mosquées proches",
      nearbyMosquesUnavailable = "Aucune application de carte disponible",
      minutesUnit = "min",
    )

    AppLanguage.UR -> FastingEventsStrings(
      fastingTrackerTitle = "سنت روزوں کا ٹریکر",
      fastingTrackerSubtitle = "پیر، جمعرات اور ایامِ بیض (13-14-15 ہجری)",
      markTodayFasted = "آج کا روزہ درج کریں",
      fastedTodayLabel = "آج روزہ ہے",
      totalFastedLabel = "کل روزے",
      upcomingSunnahTitle = "آئندہ سنت روزے",
      mondaySunnahLabel = "پیر کا روزہ",
      thursdaySunnahLabel = "جمعرات کا روزہ",
      whiteDaysLabel = "ایامِ بیض (13-14-15)",
      ashuraLabel = "روزہ عاشوراء",
      arafahLabel = "روزہ عرفہ",
      voluntaryFastLabel = "نفلی روزہ",
      islamicEventsTitle = "آئندہ اسلامی ایام",
      todayBadge = "آج",
      tomorrowBadge = "کل",
      daysUntilSuffix = "دن",
      dndSectionTitle = "خودکار سائلنٹ / DND موڈ",
      dndAccessGranted = "DND اجازت فعال ہے",
      dndAccessMissing = "نماز کے دوران فون خاموش کرنے کے لیے DND اجازت درکار ہے",
      grantDndAccessButton = "DND اجازت دیں",
      silentDurationLabel = "سائلنٹ دورانیہ",
      preAzanLeadLabel = "اذان سے قبل یاددہانی",
      iqamaDelayLabel = "اذان کے بعد اقامت کا وقت",
      nearbyMosquesChip = "قریبی مساجد",
      nearbyMosquesAction = "قریبی مساجد تلاش کریں",
      nearbyMosquesUnavailable = "نقشہ یا براؤزر دستیاب نہیں",
      minutesUnit = "منٹ",
    )

    AppLanguage.MS -> FastingEventsStrings(
      fastingTrackerTitle = "Penjejak Puasa Sunat",
      fastingTrackerSubtitle = "Isnin, Khamis & Hari Putih (13-14-15 Hijrah)",
      markTodayFasted = "Tandakan Puasa Hari Ini",
      fastedTodayLabel = "Berpuasa Hari Ini",
      totalFastedLabel = "Hari Berpuasa",
      upcomingSunnahTitle = "Puasa Sunat Akan Datang",
      mondaySunnahLabel = "Sunat Isnin",
      thursdaySunnahLabel = "Sunat Khamis",
      whiteDaysLabel = "Hari Putih (13-14-15)",
      ashuraLabel = "Puasa Asyura",
      arafahLabel = "Puasa Arafah",
      voluntaryFastLabel = "Puasa Sunat",
      islamicEventsTitle = "Hari Kebesaran Islam",
      todayBadge = "Hari Ini",
      tomorrowBadge = "Esok",
      daysUntilSuffix = "h",
      dndSectionTitle = "Mod Senyap Auto (DND)",
      dndAccessGranted = "Akses Jangan Ganggu dibenarkan untuk pulih automatik",
      dndAccessMissing = "Benarkan Jangan Ganggu untuk senyapkan telefon semasa solat",
      grantDndAccessButton = "Benarkan Akses DND",
      silentDurationLabel = "Tempoh Mod Senyap",
      preAzanLeadLabel = "Peringatan Sebelum Azan",
      iqamaDelayLabel = "Tempoh Iqamah Selepas Azan",
      nearbyMosquesChip = "Masjid Berdekatan",
      nearbyMosquesAction = "Cari Masjid Berdekatan",
      nearbyMosquesUnavailable = "Tiada aplikasi peta tersedia",
      minutesUnit = "min",
    )

    AppLanguage.BN -> FastingEventsStrings(
      fastingTrackerTitle = "সুন্নত রোজা ট্র্যাকার",
      fastingTrackerSubtitle = "সোম, বৃহস্পতি ও আইয়ামে বীজ (১৩-১৪-১৫ হিজরি)",
      markTodayFasted = "আজকের রোজা চিহ্নিত করুন",
      fastedTodayLabel = "আজ রোজা রাখা হয়েছে",
      totalFastedLabel = "মোট রোজার দিন",
      upcomingSunnahTitle = "আসন্ন সুন্নত রোজাসমূহ",
      mondaySunnahLabel = "সোমবারের সুন্নত",
      thursdaySunnahLabel = "বৃহস্পতিবারের সুন্নত",
      whiteDaysLabel = "আইয়ামে বীজ (১৩-১৪-১৫)",
      ashuraLabel = "আশুরার রোজা",
      arafahLabel = "আরাফার রোজা",
      voluntaryFastLabel = "নফল রোজা",
      islamicEventsTitle = "আসন্ন ইসলামিক দিবস",
      todayBadge = "আজ",
      tomorrowBadge = "আগামীকাল",
      daysUntilSuffix = "দিন",
      dndSectionTitle = "স্বয়ংক্রিয় সাইলেন্ট / DND মোড",
      dndAccessGranted = "স্বয়ংক্রিয় সাইলেন্টের জন্য DND অনুমতি সক্রিয়",
      dndAccessMissing = "নামাজের সময় ফোন নীরব করতে DND অনুমতি প্রয়োজন",
      grantDndAccessButton = "DND অনুমতি দিন",
      silentDurationLabel = "স্বয়ংক্রিয় সাইলেন্ট সময়কাল",
      preAzanLeadLabel = "আজানের পূর্বে রিমাইন্ডার",
      iqamaDelayLabel = "আজানের পর ইকামতের সময়",
      nearbyMosquesChip = "নিকটস্থ মসজিদ",
      nearbyMosquesAction = "নিকটস্থ মসজিদ খুঁজুন",
      nearbyMosquesUnavailable = "এই ডিভাইসে কোনো ম্যাপ অ্যাপ নেই",
      minutesUnit = "মি.",
    )

    AppLanguage.DE -> FastingEventsStrings(
      fastingTrackerTitle = "Sunnah-Fastentracker",
      fastingTrackerSubtitle = "Montag, Donnerstag & Weiße Tage (13.-15. Hijri)",
      markTodayFasted = "Heute gefastet markieren",
      fastedTodayLabel = "Heute gefastet",
      totalFastedLabel = "Fastentage",
      upcomingSunnahTitle = "Kommende Sunnah-Fastentage",
      mondaySunnahLabel = "Montags-Sunnah",
      thursdaySunnahLabel = "Donnerstags-Sunnah",
      whiteDaysLabel = "Weiße Tage (13-14-15)",
      ashuraLabel = "Aschura-Tag",
      arafahLabel = "Arafah-Tag",
      voluntaryFastLabel = "Freiwilliges Fasten",
      islamicEventsTitle = "Kommende islamische Ereignisse",
      todayBadge = "Heute",
      tomorrowBadge = "Morgen",
      daysUntilSuffix = "T",
      dndSectionTitle = "Auto-Lautlos / Nicht stören",
      dndAccessGranted = "Bitte-nicht-stören-Zugriff für automatisches Stummschalten aktiv",
      dndAccessMissing = "Bitte-nicht-stören-Zugriff für Stummschaltung während des Gebets nötig",
      grantDndAccessButton = "DND-Zugriff erlauben",
      silentDurationLabel = "Dauer der Stummschaltung",
      preAzanLeadLabel = "Vor-Azan-Erinnerung",
      iqamaDelayLabel = "Iqamah-Verzögerung nach Azan",
      nearbyMosquesChip = "Moscheen in der Nähe",
      nearbyMosquesAction = "Moscheen in der Nähe finden",
      nearbyMosquesUnavailable = "Keine Karten- oder Browser-App verfügbar",
      minutesUnit = "Min.",
    )

    AppLanguage.ES -> FastingEventsStrings(
      fastingTrackerTitle = "Seguimiento de Ayuno Sunnah",
      fastingTrackerSubtitle = "Lunes, Jueves y Días Blancos (13-14-15 Hégira)",
      markTodayFasted = "Marcar ayuno de hoy",
      fastedTodayLabel = "Ayunado hoy",
      totalFastedLabel = "Días de ayuno",
      upcomingSunnahTitle = "Próximos ayunos Sunnah",
      mondaySunnahLabel = "Sunnah del Lunes",
      thursdaySunnahLabel = "Sunnah del Jueves",
      whiteDaysLabel = "Días Blancos (13-14-15)",
      ashuraLabel = "Día de Ashura",
      arafahLabel = "Día de Arafah",
      voluntaryFastLabel = "Ayuno voluntario",
      islamicEventsTitle = "Próximos eventos islámicos",
      todayBadge = "Hoy",
      tomorrowBadge = "Mañana",
      daysUntilSuffix = "d",
      dndSectionTitle = "Silencio Automático (No Molestar)",
      dndAccessGranted = "Acceso a No Molestar concedido para restaurar sonido",
      dndAccessMissing = "Concede acceso a No Molestar para silenciar durante la oración",
      grantDndAccessButton = "Permitir No Molestar",
      silentDurationLabel = "Duración del silencio",
      preAzanLeadLabel = "Aviso previo al Azan",
      iqamaDelayLabel = "Espera de Iqamah tras Azan",
      nearbyMosquesChip = "Mezquitas cercanas",
      nearbyMosquesAction = "Buscar mezquitas cercanas",
      nearbyMosquesUnavailable = "No hay aplicación de mapas disponible",
      minutesUnit = "min",
    )

    AppLanguage.EN -> FastingEventsStrings(
      fastingTrackerTitle = "Sunnah Fasting Tracker",
      fastingTrackerSubtitle = "Mondays, Thursdays & White Days (13-14-15 Hijri)",
      markTodayFasted = "Mark Today Fasted",
      fastedTodayLabel = "Fasted Today",
      totalFastedLabel = "Days Fasted",
      upcomingSunnahTitle = "Upcoming Sunnah Fasts",
      mondaySunnahLabel = "Monday Sunnah",
      thursdaySunnahLabel = "Thursday Sunnah",
      whiteDaysLabel = "White Days (13-14-15)",
      ashuraLabel = "Day of Ashura",
      arafahLabel = "Day of Arafah",
      voluntaryFastLabel = "Voluntary Fast",
      islamicEventsTitle = "Upcoming Islamic Events",
      todayBadge = "Today",
      tomorrowBadge = "Tomorrow",
      daysUntilSuffix = "d",
      dndSectionTitle = "Auto-Silent / DND Access",
      dndAccessGranted = "DND policy access granted for automatic mute & restore",
      dndAccessMissing = "Grant Do Not Disturb access to mute & restore ringer during prayer",
      grantDndAccessButton = "Grant DND Access",
      silentDurationLabel = "Auto-Silent Duration",
      preAzanLeadLabel = "Pre-Azan Lead Time",
      iqamaDelayLabel = "Iqamah Delay After Azan",
      nearbyMosquesChip = "Nearby Mosques",
      nearbyMosquesAction = "Find Nearby Mosques",
      nearbyMosquesUnavailable = "No maps or browser app available on this device",
      minutesUnit = "min",
    )
  }
}
