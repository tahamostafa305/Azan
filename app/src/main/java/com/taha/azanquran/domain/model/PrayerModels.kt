package com.taha.azanquran.domain.model

enum class PrayerName(val key: String) {
  FAJR("Fajr"),
  SUNRISE("Sunrise"),
  DHUHR("Dhuhr"),
  ASR("Asr"),
  MAGHRIB("Maghrib"),
  ISHA("Isha");

  val isFard: Boolean
    get() = this != SUNRISE
}

enum class CalculationMethod(
  val key: String,
  val displayName: String,
  val fajrAngle: Double,
  val ishaAngle: Double,
  val ishaMinutesAfterMaghrib: Int? = null,
) {
  MWL("MWL", "Muslim World League", 18.0, 17.0),
  ISNA("ISNA", "ISNA (North America)", 15.0, 15.0),
  EGYPT("EGYPT", "Egyptian General Authority", 19.5, 17.5),
  MAKKAH("MAKKAH", "Umm al-Qura (Makkah)", 18.5, 0.0, ishaMinutesAfterMaghrib = 90),
  KARACHI("KARACHI", "Univ. of Islamic Sciences, Karachi", 18.0, 18.0),
  TEHRAN("TEHRAN", "Inst. of Geophysics, Tehran", 17.7, 14.0),
  SINGAPORE("SINGAPORE", "MUIS Singapore", 20.0, 18.0),
  GULF("GULF", "Gulf Region", 19.5, 0.0, ishaMinutesAfterMaghrib = 90);

  fun localizedName(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> when (this) {
      MWL -> "رابطة العالم الإسلامي"
      ISNA -> "الجمعية الإسلامية لأمريكا الشمالية (ISNA)"
      EGYPT -> "الهيئة المصرية العامة للمساحة"
      MAKKAH -> "أم القرى (مكة المكرمة)"
      KARACHI -> "جامعة العلوم الإسلامية بكراتشي"
      TEHRAN -> "معهد الجيوفيزياء بطهران"
      SINGAPORE -> "مجلس الشؤون الإسلامية (سنغافورة)"
      GULF -> "منطقة الخليج العربي"
    }
    AppLanguage.UR -> when (this) {
      MWL -> "رابطہ عالم اسلامی"
      ISNA -> "اسنا (شمالی امریکہ)"
      EGYPT -> "مصری جنرل اتھارٹی"
      MAKKAH -> "ام القریٰ (مکہ مکرمہ)"
      KARACHI -> "جامعہ علوم اسلامیہ، کراچی"
      TEHRAN -> "انسٹی ٹیوٹ آف جیو فزکس، تہران"
      SINGAPORE -> "مجلس اوگامہ اسلام (سنگاپور)"
      GULF -> "خلیجی خطہ"
    }
    AppLanguage.TR -> when (this) {
      MWL -> "Dünya İslam Birliği (MWL)"
      ISNA -> "ISNA (Kuzey Amerika)"
      EGYPT -> "Mısır Genel Kurumu"
      MAKKAH -> "Ümmü'l-Kura (Mekke)"
      KARACHI -> "Karaçi İslam İlimleri Üniv."
      TEHRAN -> "Tahran Jeofizik Enstitüsü"
      SINGAPORE -> "MUIS Singapur"
      GULF -> "Körfez Bölgesi"
    }
    AppLanguage.FR -> when (this) {
      MWL -> "Ligue Islamique Mondiale"
      ISNA -> "ISNA (Amérique du Nord)"
      EGYPT -> "Autorité Générale Égyptienne"
      MAKKAH -> "Oumm al-Qoura (La Mecque)"
      KARACHI -> "Univ. des Sciences Islamiques, Karachi"
      TEHRAN -> "Inst. de Géophysique, Téhéran"
      SINGAPORE -> "MUIS Singapour"
      GULF -> "Région du Golfe"
    }
    AppLanguage.DE -> when (this) {
      MWL -> "Islamische Weltliga (MWL)"
      ISNA -> "ISNA (Nordamerika)"
      EGYPT -> "Ägyptische Generalbehörde"
      MAKKAH -> "Umm al-Qura (Mekka)"
      KARACHI -> "Univ. für Islamwissenschaften, Karatschi"
      TEHRAN -> "Institut für Geophysik, Teheran"
      SINGAPORE -> "MUIS Singapur"
      GULF -> "Golfregion"
    }
    AppLanguage.ES -> when (this) {
      MWL -> "Liga Mundial Islámica (MWL)"
      ISNA -> "ISNA (Norteamérica)"
      EGYPT -> "Autoridad General de Egipto"
      MAKKAH -> "Umm al-Qura (La Meca)"
      KARACHI -> "Univ. de Ciencias Islámicas, Karachi"
      TEHRAN -> "Inst. de Geofísica, Teherán"
      SINGAPORE -> "MUIS Singapur"
      GULF -> "Región del Golfo"
    }
    AppLanguage.ID, AppLanguage.MS -> when (this) {
      MWL -> "Liga Muslim Dunia (MWL)"
      ISNA -> "ISNA (Amerika Utara)"
      EGYPT -> "Otoritas Umum Mesir"
      MAKKAH -> "Umm al-Qura (Makkah)"
      KARACHI -> "Univ. Ilmu Islam Karachi"
      TEHRAN -> "Inst. Geofisika Teheran"
      SINGAPORE -> "MUIS Singapura"
      GULF -> "Wilayah Teluk"
    }
    AppLanguage.BN -> when (this) {
      MWL -> "মুসলিম ওয়ার্ল্ড লিগ (MWL)"
      ISNA -> "ইসনা (উত্তর আমেরিকা)"
      EGYPT -> "মিশরীয় সাধারণ কর্তৃপক্ষ"
      MAKKAH -> "উম্মুল কুরা (মক্কা)"
      KARACHI -> "ইসলামী বিজ্ঞান বিশ্ববিদ্যালয়, করাচি"
      TEHRAN -> "জিওফিজিক্স ইনস্টিটিউট, তেহরান"
      SINGAPORE -> "মুইস সিঙ্গাপুর"
      GULF -> "উপসাগরীয় অঞ্চল"
    }
    AppLanguage.EN -> displayName
  }

  fun shortLocalizedName(language: AppLanguage): String = when (language) {
    AppLanguage.AR -> when (this) {
      MWL -> "الرابطة"
      ISNA -> "إسنا"
      EGYPT -> "المصرية"
      MAKKAH -> "أم القرى"
      KARACHI -> "كراتشي"
      TEHRAN -> "طهران"
      SINGAPORE -> "سنغافورة"
      GULF -> "الخليج"
    }
    AppLanguage.UR -> when (this) {
      MWL -> "رابطہ"
      ISNA -> "اسنا"
      EGYPT -> "مصری"
      MAKKAH -> "ام القریٰ"
      KARACHI -> "کراچی"
      TEHRAN -> "تہران"
      SINGAPORE -> "سنگاپور"
      GULF -> "خلیج"
    }
    else -> key
  }

  companion object {
    fun fromKey(key: String?): CalculationMethod =
      entries.firstOrNull { it.key == key } ?: MWL

    fun recommendedForCountry(country: String): CalculationMethod {
      val norm = country.trim().lowercase()
      return when {
        norm.contains("egypt") || norm.contains("مصر") || norm.contains("sudan") ||
          norm.contains("السودان") || norm.contains("libya") || norm.contains("ليبيا") -> EGYPT
        norm.contains("saudi") || norm.contains("السعود") || norm.contains("makkah") ||
          norm.contains("مكة") || norm.contains("yemen") || norm.contains("اليمن") ||
          norm == "sa" || norm == "ksa" -> MAKKAH
        norm.contains("uae") || norm.contains("emirates") || norm.contains("الإمارات") ||
          norm.contains("dubai") || norm.contains("دبي") || norm.contains("qatar") ||
          norm.contains("قطر") || norm.contains("kuwait") || norm.contains("الكويت") ||
          norm.contains("bahrain") || norm.contains("البحرين") || norm.contains("oman") ||
          norm.contains("عمان") || norm.contains("عُمان") -> GULF
        norm.contains("united states") || norm.contains("usa") || norm.contains("أمريكا") ||
          norm.contains("الولايات المتحدة") || norm.contains("canada") || norm.contains("كندا") -> ISNA
        norm.contains("pakistan") || norm.contains("باكستان") || norm.contains("india") ||
          norm.contains("الهند") || norm.contains("bangladesh") || norm.contains("بنغلاديش") ||
          norm.contains("afghan") || norm.contains("أفغان") -> KARACHI
        norm.contains("iran") || norm.contains("إيران") -> TEHRAN
        norm.contains("singapore") || norm.contains("سنغافورة") || norm.contains("malaysia") ||
          norm.contains("ماليزيا") || norm.contains("indonesia") || norm.contains("إندونيسيا") ||
          norm.contains("brunei") -> SINGAPORE
        else -> MWL
      }
    }
  }
}

enum class AsrJuristic(val key: String, val shadowFactor: Int) {
  STANDARD("STANDARD", 1),
  HANAFI("HANAFI", 2);

  companion object {
    fun fromKey(key: String?): AsrJuristic =
      entries.firstOrNull { it.key == key } ?: STANDARD
  }
}

enum class AdhanSound(val key: String, val rawResName: String) {
  MAKKAH("MAKKAH", "azan_makkah"),
  MADINAH("MADINAH", "azan_madinah"),
  AL_AQSA("AL_AQSA", "azan_al_aqsa"),
  ALAFASY("ALAFASY", "azan_alafasy"),
  ABDUL_BASIT("ABDUL_BASIT", "azan_abdul_basit"),
  MINSHAWI("MINSHAWI", "azan_minshawi"),
  HUSARY("HUSARY", "azan_husary"),
  YASSER_DOSARI("YASSER_DOSARI", "azan_yasser_dosari"),
  NASSER_QATAMI("NASSER_QATAMI", "azan_nasser_qatami"),
  MUSTAFA_ISMAIL("MUSTAFA_ISMAIL", "azan_mustafa_ismail"),
  MAHMUD_BANNA("MAHMUD_BANNA", "azan_mahmud_banna"),
  NAQSHABANDI("NAQSHABANDI", "azan_naqshabandi"),
  CAIRO("CAIRO", "azan_cairo"),
  ABDULLAH_DHAHABI("ABDULLAH_DHAHABI", "azan_abdullah_dhahabi"),
  ABU_AINAIN_SHUAISHA("ABU_AINAIN_SHUAISHA", "azan_abu_ainain_shuaisha"),
  ADEL_MALEK("ADEL_MALEK", "azan_adel_malek"),
  AHMAD_ALI("AHMAD_ALI", "azan_ahmad_ali"),
  AHMED_NAINAA("AHMED_NAINAA", "azan_ahmed_nainaa"),
  MAHMOUD_HIJAZI("MAHMOUD_HIJAZI", "azan_mahmoud_hijazi"),
  MAHMOUD_TAWWAKH("MAHMOUD_TAWWAKH", "azan_mahmoud_tawwakh"),
  OMRAN_MANSOUR("OMRAN_MANSOUR", "azan_omran_mansour"),
  TUBAR("TUBAR", "azan_tubar"),
  FAJR_SPECIAL("FAJR_SPECIAL", "azan_fajr"),
  SOFT_TAKBIR("SOFT_TAKBIR", "soft_takbir"),
  TWO_TAKBEERS("TWO_TAKBEERS", "azan_two_takbeers");

  companion object {
    fun fromKey(key: String?): AdhanSound =
      entries.firstOrNull { it.key == key } ?: NASSER_QATAMI
  }
}

enum class AlertMode(val key: String) {
  FULL_ADHAN("FULL_ADHAN"),
  SOFT_CHIME("SOFT_CHIME"),
  VIBRATE_ONLY("VIBRATE_ONLY"),
  SILENT("SILENT");

  companion object {
    fun fromKey(key: String?): AlertMode =
      entries.firstOrNull { it.key == key } ?: FULL_ADHAN
  }
}

enum class ThemeMode(val key: String) {
  SYSTEM("SYSTEM"),
  LIGHT("LIGHT"),
  DARK("DARK");

  companion object {
    fun fromKey(key: String?): ThemeMode =
      entries.firstOrNull { it.key == key } ?: DARK
  }
}

enum class ThemePalette(
  val key: String,
  val titleAr: String,
  val titleEn: String,
  val subtitleAr: String,
  val subtitleEn: String,
) {
  TAHA_NAVY(
    key = "TAHA_NAVY",
    titleAr = "الأسود الملكي ووهج الغروب",
    titleEn = "Obsidian & Amber Sunset",
    subtitleAr = "أسود OLED مع توهج عنبري دافئ",
    subtitleEn = "OLED Black & Warm Amber",
  ),
  TURQUOISE_PEARL(
    key = "TURQUOISE_PEARL",
    titleAr = "الفيروز واللؤلؤ",
    titleEn = "Turquoise & Pearl",
    subtitleAr = "مشرق ومريح للعين",
    subtitleEn = "Bright & Serene",
  ),
  MAKKAH_AMOLED(
    key = "MAKKAH_AMOLED",
    titleAr = "الرخام المكي والذهب",
    titleEn = "Makkah Marble & Gold",
    subtitleAr = "داكن AMOLED فاخر",
    subtitleEn = "Luxury AMOLED Dark",
  ),
  ANDALUSIAN_EMERALD(
    key = "ANDALUSIAN_EMERALD",
    titleAr = "الزمردي الأندلسي",
    titleEn = "Andalusian Emerald",
    subtitleAr = "تراثي إسلامي دافئ",
    subtitleEn = "Classic Heritage",
  ),
  FAJR_DUSK(
    key = "FAJR_DUSK",
    titleAr = "الفجر والغسق",
    titleEn = "Fajr & Dusk",
    subtitleAr = "بنفسجي وذهبي شروقي",
    subtitleEn = "Royal Twilight",
  ),
  NUR_ALFAJR(
    key = "NUR_ALFAJR",
    titleAr = "نور الفجر",
    titleEn = "Nur al-Fajr",
    subtitleAr = "سماء الفجر وذهب الشروق",
    subtitleEn = "Dawn Sky & Sunrise Gold",
  ),
  DYNAMIC_SKY(
    key = "DYNAMIC_SKY",
    titleAr = "السماء الحيّة",
    titleEn = "Dynamic Prayer Sky",
    subtitleAr = "يتغيّر تلقائياً حسب وقت الصلاة",
    subtitleEn = "Shifts with each prayer time",
  ),
  SANCTUARY_LIGHT(
    key = "SANCTUARY_LIGHT",
    titleAr = "الرخام النهاري",
    titleEn = "Sanctuary Marble",
    subtitleAr = "أبيض دافئ هادئ مع زمرد مطفأ",
    subtitleEn = "Warm ivory & muted emerald",
  ),
  EDITORIAL_MONO(
    key = "EDITORIAL_MONO",
    titleAr = "حبر وورق",
    titleEn = "Editorial Ink",
    subtitleAr = "بساطة فاخرة بتباين هادئ",
    subtitleEn = "Minimal ink & paper contrast",
  );

  companion object {
    fun fromKey(key: String?): ThemePalette =
      entries.firstOrNull { it.key == key } ?: TAHA_NAVY
  }
}

enum class AppLanguage(
  val code: String,
  val nativeName: String,
  val isRtl: Boolean,
) {
  EN("en", "English", false),
  AR("ar", "العربية", true),
  TR("tr", "Türkçe", false),
  ID("id", "Bahasa Indonesia", false),
  MS("ms", "Bahasa Melayu", false),
  BN("bn", "বাংলা", false),
  FR("fr", "Français", false),
  DE("de", "Deutsch", false),
  ES("es", "Español", false),
  UR("ur", "اردو", true);

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: EN
  }
}

data class PrayerReminderConfig(
  val prayerName: PrayerName,
  val enabled: Boolean = prayerName.isFard,
  val alertMode: AlertMode = if (prayerName.isFard) AlertMode.FULL_ADHAN else AlertMode.SILENT,
  val sound: AdhanSound = if (prayerName == PrayerName.FAJR) AdhanSound.FAJR_SPECIAL else AdhanSound.NASSER_QATAMI,
  val offsetMinutes: Int = 0, // 0, 5, 10, 15, 30 minutes before
  val preAzanEnabled: Boolean = true,
  val preAzanMinutes: Int = 15,
  val iqamaEnabled: Boolean = prayerName.isFard,
  val iqamaDelayMinutes: Int = if (prayerName == PrayerName.MAGHRIB) 10 else 15,
  val volumePercent: Int = 100,
  val customSoundUri: String? = null,
) {
  fun normalizedVolume(): Float = volumePercent.coerceIn(0, 100) / 100f
}

data class PrayerTimeEntry(
  val prayer: PrayerName,
  val hour24: Int,
  val minute: Int,
  val epochMillis: Long,
  val formattedTime: String,
)

data class DailyPrayerSchedule(
  val dateKey: String,
  val hijriDate: String,
  val gregorianDate: String,
  val cityName: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val method: CalculationMethod,
  val entries: List<PrayerTimeEntry>,
  val qiblaBearingDegrees: Double,
  val distanceToMakkahKm: Int,
  val isPolarApproximation: Boolean = false,
  val polarApproximationLatitude: Double? = null,
)

data class TravelerCity(
  val id: String,
  val name: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneId: String,
)

data class AchievementBadge(
  val id: String,
  val titleKey: String,
  val descKey: String,
  val unlocked: Boolean,
)

enum class HighLatitudeRuleOption(val key: String) {
  MIDDLE_OF_THE_NIGHT("MIDDLE_OF_THE_NIGHT"),
  SEVENTH_OF_THE_NIGHT("SEVENTH_OF_THE_NIGHT"),
  TWILIGHT_ANGLE("TWILIGHT_ANGLE");

  companion object {
    fun fromKey(key: String?): HighLatitudeRuleOption =
      entries.firstOrNull { it.key == key } ?: MIDDLE_OF_THE_NIGHT
  }
}

enum class ForbiddenPrayerPeriod {
  AFTER_SUNRISE,
  SOLAR_ZENITH,
  BEFORE_SUNSET,
}

data class ForbiddenPrayerWindow(
  val period: ForbiddenPrayerPeriod,
  val startMillis: Long,
  val endMillis: Long,
  val startFormatted: String,
  val endFormatted: String,
) {
  fun isActiveAt(nowMillis: Long): Boolean = nowMillis in startMillis until endMillis
}

data class NightAndSunnahMilestones(
  val imsakMillis: Long,
  val imsakFormatted: String,
  val duhaMillis: Long,
  val duhaFormatted: String,
  val midnightMillis: Long,
  val midnightFormatted: String,
  val lastThirdMillis: Long,
  val lastThirdFormatted: String,
  val forbiddenWindows: List<ForbiddenPrayerWindow> = emptyList(),
) {
  fun activeForbiddenWindow(nowMillis: Long): ForbiddenPrayerWindow? =
    forbiddenWindows.firstOrNull { it.isActiveAt(nowMillis) }
}

