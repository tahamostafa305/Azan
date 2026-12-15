package com.taha.azanquran.domain.dhikr

import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.quran.QuranFallbackData

enum class PeriodicReminderMode(val key: String) {
  SALAWAT("SALAWAT"),
  QURAN_AYAH("QURAN_AYAH"),
  BOTH_ALTERNATING("BOTH_ALTERNATING");

  companion object {
    fun fromKey(key: String?): PeriodicReminderMode =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SALAWAT
  }
}

data class PeriodicQuranAyah(
  val id: String,
  val surahNumber: Int,
  val ayahNumber: Int,
  val globalAyahNumber: Int,
  val arabicText: String,
  val englishText: String,
  val surahNameAr: String,
  val surahNameEn: String,
) {
  fun referenceLabel(language: AppLanguage): String {
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    return if (isAr) {
      "$surahNameAr • آية $ayahNumber"
    } else {
      "$surahNameEn $surahNumber:$ayahNumber"
    }
  }

  fun audioUrl(reciter: QuranReciter): String =
    QuranFallbackData.audioUrlFor(globalAyahNumber, reciter)
}

object PeriodicReminderCatalog {

  val supportedIntervalsMinutes: List<Int> = listOf(15, 30, 60, 120, 180, 360)

  const val DEFAULT_INTERVAL_MINUTES: Int = 60
  const val MIN_INTERVAL_MINUTES: Int = 15
  const val MAX_INTERVAL_MINUTES: Int = 720

  fun sanitizeIntervalMinutes(minutes: Int): Int =
    minutes.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)

  fun formatIntervalLabel(minutes: Int, language: AppLanguage): String {
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    return when {
      minutes < 60 -> if (isAr) "كل $minutes دقيقة" else "Every $minutes min"
      minutes == 60 -> if (isAr) "كل ساعة" else "Every 1 hour"
      minutes == 120 -> if (isAr) "كل ساعتين" else "Every 2 hours"
      minutes % 60 == 0 -> {
        val hours = minutes / 60
        if (isAr) "كل $hours ساعات" else "Every $hours hours"
      }
      else -> {
        val hours = minutes / 60
        val rem = minutes % 60
        if (isAr) "كل $hours س و$rem د" else "Every ${hours}h ${rem}m"
      }
    }
  }

  fun shortIntervalChipLabel(minutes: Int, language: AppLanguage): String {
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    return when {
      minutes < 60 -> if (isAr) "$minutes د" else "${minutes}m"
      minutes == 60 -> if (isAr) "ساعة" else "1h"
      minutes == 120 -> if (isAr) "ساعتان" else "2h"
      minutes % 60 == 0 -> if (isAr) "${minutes / 60} س" else "${minutes / 60}h"
      else -> if (isAr) "${minutes} د" else "${minutes}m"
    }
  }

  val salawatPhrasesAr: List<String> = listOf(
    "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ ﷺ",
    "صَلِّ عَلَى مُحَمَّدٍ ﷺ — مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللَّهُ عَلَيْهِ بِهَا عَشْرًا",
    "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ ﷺ",
  )

  val salawatPhrasesEn: List<String> = listOf(
    "Allahumma salli wa sallim 'ala Nabiyyina Muhammad ﷺ",
    "Send blessings upon Prophet Muhammad ﷺ — Allah sends tenfold blessings in return.",
    "Allahumma salli 'ala Muhammad wa 'ala ali Muhammad ﷺ",
  )

  fun salawatMessageFor(cursor: Int, language: AppLanguage): String {
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    val list = if (isAr) salawatPhrasesAr else salawatPhrasesEn
    return list[Math.floorMod(cursor, list.size)]
  }

  /**
   * Verified Ayahs with exact global Ayah numbers matching AlQuran Cloud / Islamic Network CDN.
   * Index 0 (Surah Ar-Ra'd 13:28, global 1735) also matches the bundled offline audio fallback.
   */
  val ayahs: List<PeriodicQuranAyah> = listOf(
    PeriodicQuranAyah(
      id = "ayah_13_28",
      surahNumber = 13,
      ayahNumber = 28,
      globalAyahNumber = 1735,
      arabicText = "الَّذِينَ آمَنُوا وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ اللَّهِ ۗ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
      englishText = "Those who have believed and whose hearts are assured by the remembrance of Allah. Unquestionably, by the remembrance of Allah hearts are assured.",
      surahNameAr = "سورة الرعد",
      surahNameEn = "Surah Ar-Ra'd",
    ),
    PeriodicQuranAyah(
      id = "ayah_33_56",
      surahNumber = 33,
      ayahNumber = 56,
      globalAyahNumber = 3589,
      arabicText = "إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ ۚ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا",
      englishText = "Indeed, Allah confers blessing upon the Prophet, and His angels [ask Him to do so]. O you who have believed, ask [Allah to confer] blessing upon him and ask [Allah to grant him] peace.",
      surahNameAr = "سورة الأحزاب",
      surahNameEn = "Surah Al-Ahzab",
    ),
    PeriodicQuranAyah(
      id = "ayah_94_5",
      surahNumber = 94,
      ayahNumber = 5,
      globalAyahNumber = 6095,
      arabicText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
      englishText = "For indeed, with hardship will be ease.",
      surahNameAr = "سورة الشرح",
      surahNameEn = "Surah Ash-Sharh",
    ),
    PeriodicQuranAyah(
      id = "ayah_2_152",
      surahNumber = 2,
      ayahNumber = 152,
      globalAyahNumber = 159,
      arabicText = "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ",
      englishText = "So remember Me; I will remember you. And be grateful to Me and do not deny Me.",
      surahNameAr = "سورة البقرة",
      surahNameEn = "Surah Al-Baqarah",
    ),
    PeriodicQuranAyah(
      id = "ayah_2_153",
      surahNumber = 2,
      ayahNumber = 153,
      globalAyahNumber = 160,
      arabicText = "يَا أَيُّهَا الَّذِينَ آمَنُوا اسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ ۚ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
      englishText = "O you who have believed, seek help through patience and prayer. Indeed, Allah is with the patient.",
      surahNameAr = "سورة البقرة",
      surahNameEn = "Surah Al-Baqarah",
    ),
    PeriodicQuranAyah(
      id = "ayah_2_201",
      surahNumber = 2,
      ayahNumber = 201,
      globalAyahNumber = 208,
      arabicText = "وَمِنْهُم مَّن يَقُولُ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
      englishText = "Our Lord, give us in this world that which is good and in the Hereafter that which is good and protect us from the punishment of the Fire.",
      surahNameAr = "سورة البقرة",
      surahNameEn = "Surah Al-Baqarah",
    ),
    PeriodicQuranAyah(
      id = "ayah_65_3",
      surahNumber = 65,
      ayahNumber = 3,
      globalAyahNumber = 5220,
      arabicText = "وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ ۚ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ",
      englishText = "And will provide for him from where he does not expect. And whoever relies upon Allah — then He is sufficient for him.",
      surahNameAr = "سورة الطلاق",
      surahNameEn = "Surah At-Talaq",
    ),
    PeriodicQuranAyah(
      id = "ayah_93_5",
      surahNumber = 93,
      ayahNumber = 5,
      globalAyahNumber = 6084,
      arabicText = "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ",
      englishText = "And your Lord is going to give you, and you will be satisfied.",
      surahNameAr = "سورة الضحى",
      surahNameEn = "Surah Ad-Duha",
    ),
    PeriodicQuranAyah(
      id = "ayah_14_40",
      surahNumber = 14,
      ayahNumber = 40,
      globalAyahNumber = 1790,
      arabicText = "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي ۚ رَبَّنَا وَتَقَبَّلْ دُعَاءِ",
      englishText = "My Lord, make me an establisher of prayer, and from my descendants. Our Lord, and accept my supplication.",
      surahNameAr = "سورة إبراهيم",
      surahNameEn = "Surah Ibrahim",
    ),
    PeriodicQuranAyah(
      id = "ayah_3_8",
      surahNumber = 3,
      ayahNumber = 8,
      globalAyahNumber = 301,
      arabicText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ الْوَهَّابُ",
      englishText = "Our Lord, let not our hearts deviate after You have guided us and grant us from Yourself mercy. Indeed, You are the Bestower.",
      surahNameAr = "سورة آل عمران",
      surahNameEn = "Surah Aal-E-Imran",
    ),
    PeriodicQuranAyah(
      id = "ayah_25_74",
      surahNumber = 25,
      ayahNumber = 74,
      globalAyahNumber = 2929,
      arabicText = "وَالَّذِينَ يَقُولُونَ رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
      englishText = "Our Lord, grant us from among our wives and offspring comfort to our eyes and make us an example for the righteous.",
      surahNameAr = "سورة الفرقان",
      surahNameEn = "Surah Al-Furqan",
    ),
    PeriodicQuranAyah(
      id = "ayah_20_114",
      surahNumber = 20,
      ayahNumber = 114,
      globalAyahNumber = 2462,
      arabicText = "فَتَعَالَى اللَّهُ الْمَلِكُ الْحَقُّ ۗ وَلَا تَعْجَلْ بِالْقُرْآنِ مِن قَبْلِ أَن يُقْضَىٰ إِلَيْكَ وَحْيُهُ ۖ وَقُل رَّبِّ زِدْنِي عِلْمًا",
      englishText = "So high above all is Allah, the Sovereign, the Truth... and say: My Lord, increase me in knowledge.",
      surahNameAr = "سورة طه",
      surahNameEn = "Surah Taha",
    ),
  )

  val offlineFallbackAyah: PeriodicQuranAyah = ayahs.first()

  fun ayahByIndex(cursor: Int): PeriodicQuranAyah =
    ayahs[Math.floorMod(cursor, ayahs.size)]

  fun reciterDisplayLabel(reciter: QuranReciter, language: AppLanguage): String {
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    if (!isAr) return reciter.displayName
    return when (reciter) {
      QuranReciter.ALAFASY -> "مشاري العفاسي"
      QuranReciter.ABDUL_BASIT -> "عبد الباسط عبد الصمد"
      QuranReciter.HUSARY -> "محمود خليل الحصري"
      QuranReciter.MINSHAWI -> "محمد صديق المنشاوي"
      QuranReciter.MAHER -> "ماهر المعيقلي"
      QuranReciter.SHATRI -> "أبو بكر الشاطري"
      QuranReciter.HUDHAIFY -> "علي الحذيفي"
      QuranReciter.AJAMY -> "أحمد العجمي"
      QuranReciter.JIBREEL -> "محمد جبريل"
      QuranReciter.HUSARY_MUJAWWAD -> "الحصري (مجوّد)"
      else -> reciter.arabicName
    }
  }
}

object PeriodicReminderScheduleWindow {
  const val DEFAULT_ACTIVE_START_MINUTES: Int = 8 * 60
  const val DEFAULT_ACTIVE_END_MINUTES: Int = 22 * 60
  const val DEFAULT_SLEEP_START_MINUTES: Int = 23 * 60
  const val DEFAULT_SLEEP_END_MINUTES: Int = 6 * 60
  const val DEFAULT_VOLUME_PERCENT: Int = 80

  private const val MINUTES_PER_DAY: Int = 24 * 60
  private const val FALLBACK_DELAY_MILLIS: Long = 60L * 60_000L

  fun formatMinutesOfDay(minutesOfDay: Int, isArabic: Boolean): String {
    val normalized = Math.floorMod(minutesOfDay, MINUTES_PER_DAY)
    val hour = normalized / 60
    val minute = normalized % 60
    return String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
  }

  fun isMinuteInRange(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean {
    val minute = Math.floorMod(minuteOfDay, MINUTES_PER_DAY)
    val start = Math.floorMod(startMinute, MINUTES_PER_DAY)
    val end = Math.floorMod(endMinute, MINUTES_PER_DAY)
    if (start == end) return true
    return if (start < end) {
      minute in start until end
    } else {
      minute >= start || minute < end
    }
  }

  fun isAllowedAt(
    minuteOfDay: Int,
    activeStartMinute: Int,
    activeEndMinute: Int,
    sleepDndEnabled: Boolean,
    sleepStartMinute: Int,
    sleepEndMinute: Int,
  ): Boolean {
    val inActive = isMinuteInRange(minuteOfDay, activeStartMinute, activeEndMinute)
    if (!inActive) return false
    if (sleepDndEnabled && isMinuteInRange(minuteOfDay, sleepStartMinute, sleepEndMinute)) {
      return false
    }
    return true
  }

  fun nextAllowedEpochMillis(
    candidateMillis: Long,
    timeZone: java.util.TimeZone,
    activeStartMinute: Int,
    activeEndMinute: Int,
    sleepDndEnabled: Boolean,
    sleepStartMinute: Int,
    sleepEndMinute: Int,
  ): Long {
    val cal = java.util.Calendar.getInstance(timeZone).apply {
      timeInMillis = candidateMillis
    }
    val initialMinute = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
    if (
      isAllowedAt(
        minuteOfDay = initialMinute,
        activeStartMinute = activeStartMinute,
        activeEndMinute = activeEndMinute,
        sleepDndEnabled = sleepDndEnabled,
        sleepStartMinute = sleepStartMinute,
        sleepEndMinute = sleepEndMinute,
      )
    ) {
      return candidateMillis
    }

    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    for (step in 1..MINUTES_PER_DAY) {
      cal.add(java.util.Calendar.MINUTE, 1)
      val minuteOfDay = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
      if (
        isAllowedAt(
          minuteOfDay = minuteOfDay,
          activeStartMinute = activeStartMinute,
          activeEndMinute = activeEndMinute,
          sleepDndEnabled = sleepDndEnabled,
          sleepStartMinute = sleepStartMinute,
          sleepEndMinute = sleepEndMinute,
        )
      ) {
        return cal.timeInMillis
      }
    }

    return candidateMillis + FALLBACK_DELAY_MILLIS
  }
}
