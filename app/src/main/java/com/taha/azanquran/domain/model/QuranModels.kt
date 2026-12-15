package com.taha.azanquran.domain.model

enum class QuranReciter(
  val editionId: String,
  val displayName: String,
  val arabicName: String,
  val styleLabel: String,
  val primaryBitrate: Int = 128,
  val fallbackBitrates: List<Int> = listOf(64, 192),
) {
  ALAFASY("ar.alafasy", "Mishary Rashid Alafasy", "مشاري راشد العفاسي", "Murattal • Kuwait"),
  ABDUL_BASIT(
    "ar.abdulbasitmurattal",
    "Abdul Basit Abdus Samad",
    "عبد الباسط عبد الصمد",
    "Murattal • Egypt",
    primaryBitrate = 192,
    fallbackBitrates = listOf(64, 128),
  ),
  HUSARY("ar.husary", "Mahmoud Khalil Al-Husary", "محمود خليل الحصري", "Tajweed • Egypt"),
  MINSHAWI("ar.minshawi", "Mohamed Siddiq El-Minshawi", "محمد صديق المنشاوي", "Murattal • Egypt"),
  MAHER("ar.mahermuaiqly", "Maher Al Muaiqly", "ماهر المعيقلي", "Haramain • Makkah"),
  SHATRI("ar.shaatree", "Abu Bakr Al-Shatri", "أبو بكر الشاطري", "Murattal • Saudi"),
  HUDHAIFY("ar.hudhaify", "Ali Al-Hudhaify", "علي الحذيفي", "Haramain • Madinah"),
  AJAMY("ar.ahmedajamy", "Ahmed Al-Ajamy", "أحمد العجمي", "Murattal • Saudi"),
  JIBREEL("ar.muhammadjibreel", "Muhammad Jibreel", "محمد جبريل", "Murattal • Egypt"),
  HUSARY_MUJAWWAD("ar.husarymujawwad", "Al-Husary (Mujawwad)", "محمود خليل الحصري (مجود)", "Mujawwad • Egypt"),
  SUDAIS(
    "ar.abdurrahmaansudais",
    "Abdurrahman As-Sudais",
    "عبد الرحمن السديس",
    "Haramain • Makkah",
    primaryBitrate = 192,
    fallbackBitrates = listOf(64),
  ),
  SHURAIM(
    "ar.saoodshuraym",
    "Saud Al-Shuraim",
    "سعود الشريم",
    "Haramain • Makkah",
    primaryBitrate = 64,
    fallbackBitrates = emptyList(),
  ),
  AYYUB(
    "ar.muhammadayyoub",
    "Muhammad Ayyub",
    "محمد أيوب",
    "Haramain • Madinah",
    primaryBitrate = 128,
    fallbackBitrates = emptyList(),
  ),
  AYMAN_SUWAYD(
    "ar.aymanswoaid",
    "Ayman Suwayd",
    "أيمن سويد",
    "Tajweed • Syria",
    primaryBitrate = 64,
    fallbackBitrates = emptyList(),
  ),
  BASFAR(
    "ar.abdullahbasfar",
    "Abdullah Basfar",
    "عبد الله بصفر",
    "Murattal • Saudi",
    primaryBitrate = 192,
    fallbackBitrates = listOf(64),
  ),
  HANI_RIFAI(
    "ar.hanirifai",
    "Hani Ar-Rifai",
    "هاني الرفاعي",
    "Murattal • Saudi",
    primaryBitrate = 192,
    fallbackBitrates = listOf(64),
  ),
  MINSHAWI_MUJAWWAD(
    "ar.minshawimujawwad",
    "Al-Minshawi (Mujawwad)",
    "محمد صديق المنشاوي (مجود)",
    "Mujawwad • Egypt",
    primaryBitrate = 64,
    fallbackBitrates = emptyList(),
  ),
  ABDUL_BASIT_MUJAWWAD(
    "ar.abdulsamad",
    "Abdul Basit (Mujawwad)",
    "عبد الباسط عبد الصمد (مجود)",
    "Mujawwad • Egypt",
    primaryBitrate = 64,
    fallbackBitrates = emptyList(),
  );

  fun localizedName(isArabic: Boolean): String = if (isArabic) arabicName else displayName

  companion object {
    fun fromId(id: String?): QuranReciter =
      entries.firstOrNull { it.editionId == id } ?: ALAFASY
  }
}

enum class QuranTranslationEdition(
  val editionId: String,
  val displayName: String,
  val languageLabel: String,
) {
  EN_SAHIH("en.sahih", "Sahih International", "English"),
  EN_TRANSLITERATION("en.transliteration", "Transliteration", "English Phonetic"),
  FR_HAMIDULLAH("fr.hamidullah", "Muhammad Hamidullah", "Français"),
  TR_DIYANET("tr.diyanet", "Diyanet İşleri", "Türkçe"),
  ID_INDONESIAN("id.indonesian", "Kemenag RI", "Bahasa Indonesia"),
  MS_BASMEIH("ms.basmeih", "Abdullah Basmeih", "Bahasa Melayu"),
  BN_BENGALI("bn.bengali", "Muhiuddin Khan", "বাংলা"),
  DE_ABURIDA("de.aburida", "Abu Rida", "Deutsch"),
  ES_CORTES("es.cortes", "Julio Cortés", "Español"),
  UR_JALANDHRY("ur.jalandhry", "Fateh Muhammad Jalandhry", "اردو");

  companion object {
    fun fromId(id: String?): QuranTranslationEdition =
      entries.firstOrNull { it.editionId == id } ?: EN_SAHIH
  }
}

data class QuranSurahMeta(
  val number: Int,
  val arabicName: String,
  val englishName: String,
  val englishTranslation: String,
  val revelationType: String,
  val ayahCount: Int,
)

data class QuranAyah(
  val globalNumber: Int,
  val numberInSurah: Int,
  val arabicText: String,
  val translationText: String,
  val audioUrl: String,
  val juz: Int,
  val page: Int,
  val hizbQuarter: Int = 1,
)

data class QuranSurahContent(
  val meta: QuranSurahMeta,
  val ayahs: List<QuranAyah>,
  val reciter: QuranReciter,
  val translationEdition: String,
  val isOfflineCached: Boolean = false,
)

data class QuranBookmark(
  val surahNumber: Int,
  val ayahNumber: Int,
  val surahName: String,
  val arabicSnippet: String,
  val savedAtMillis: Long,
  val pageNumber: Int = 1,
)

data class MushafSurahSection(
  val meta: QuranSurahMeta,
  val ayahs: List<QuranAyah>,
  val startsOnThisPage: Boolean,
)

data class MushafPageData(
  val pageNumber: Int,
  val juzNumber: Int,
  val hizbQuarter: Int,
  val primarySurah: QuranSurahMeta,
  val sections: List<MushafSurahSection>,
)

enum class MushafReadingTheme(val key: String) {
  CLASSIC_CREAM("CLASSIC_CREAM"),
  WARM_SEPIA("WARM_SEPIA"),
  DARK_NIGHT("DARK_NIGHT");

  companion object {
    fun fromKey(key: String?): MushafReadingTheme =
      entries.firstOrNull { it.key == key } ?: DARK_NIGHT
  }
}

data class QuranWordSearchHit(
  val globalNumber: Int,
  val surahNumber: Int,
  val numberInSurah: Int,
  val surahArabicName: String,
  val surahEnglishName: String,
  val pageNumber: Int,
  val juzNumber: Int,
  val arabicText: String,
)

data class DownloadedSurahAudioInfo(
  val reciterId: String,
  val surahNumber: Int,
  val totalAyahs: Int,
  val downloadedAyahs: Int,
  val totalBytes: Long,
  val isComplete: Boolean,
)

data class AudioDownloadProgress(
  val surahNumber: Int,
  val surahName: String,
  val reciter: QuranReciter,
  val downloadedCount: Int,
  val totalCount: Int,
  val bytesDownloaded: Long = 0L,
  val errorMessage: String? = null,
) {
  val fraction: Float
    get() = if (totalCount > 0) (downloadedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
}

data class QuranSearchResponse(
  val totalOccurrences: Int = 0,
  val hits: List<QuranWordSearchHit> = emptyList(),
)

data class KhatmahPlanState(
  val dailyGoalPages: Int = 4,
  val currentPage: Int = 1,
  val highestPageReached: Int = 1,
  val todayPagesRead: Int = 0,
  val lastReadDateKey: String = "",
  val totalKhatmahsCompleted: Int = 0,
) {
  val totalMushafPages: Int get() = 604
  val remainingPages: Int get() = (totalMushafPages - highestPageReached).coerceAtLeast(0)
  val daysRemaining: Int
    get() {
      val goal = dailyGoalPages.coerceAtLeast(1)
      return if (remainingPages == 0) 0 else ((remainingPages + goal - 1) / goal)
    }
  val overallProgressFraction: Float
    get() = (highestPageReached.toFloat() / totalMushafPages.toFloat()).coerceIn(0f, 1f)
  val todayProgressFraction: Float
    get() = (todayPagesRead.toFloat() / dailyGoalPages.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
  val isKhatmahCompleted: Boolean get() = highestPageReached >= totalMushafPages
}

object KhatmahSmartPlanner {
  val presetTargetDays: List<Int> = listOf(15, 30, 60)

  fun recommendedDailyPages(remainingPages: Int, targetDays: Int): Int {
    val safeRemaining = remainingPages.coerceIn(0, 604)
    if (safeRemaining == 0) return 1
    val safeDays = targetDays.coerceAtLeast(1)
    return ((safeRemaining + safeDays - 1) / safeDays).coerceIn(1, 604)
  }

  fun redistributeAfterMissedDays(
    remainingPages: Int,
    totalTargetDays: Int,
    elapsedDays: Int,
  ): Int {
    val remainingDays = maxOf(1, totalTargetDays - elapsedDays.coerceAtLeast(0))
    return recommendedDailyPages(remainingPages, remainingDays)
  }
}
