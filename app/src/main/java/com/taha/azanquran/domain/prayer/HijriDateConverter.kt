package com.taha.azanquran.domain.prayer

import com.taha.azanquran.domain.model.AppLanguage
import java.util.Locale

data class GregorianDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..31
)

data class HijriDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..30
)

data class HijriConversionResult(
  val gregorian: GregorianDate,
  val hijri: HijriDate,
  val dayOfWeekIndex: Int, // 0 = Sunday .. 6 = Saturday
  val isHijriLeapYear: Boolean,
  val daysInHijriMonth: Int,
  val daysInGregorianMonth: Int,
)

/**
 * Pure Kotlin bidirectional Gregorian <-> Hijri (Kuwaiti / Tabular Islamic) date converter.
 * Uses Fliegel–Van Flandern Julian Day Number arithmetic so round-trip conversion is exact
 * and supported across all Android API levels (24+).
 */
object HijriDateConverter {

  private const val HIJRI_EPOCH_JDN = 1948440

  fun isGregorianLeapYear(year: Int): Boolean {
    return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
  }

  fun daysInGregorianMonth(year: Int, month: Int): Int {
    return when (month.coerceIn(1, 12)) {
      1, 3, 5, 7, 8, 10, 12 -> 31
      4, 6, 9, 11 -> 30
      2 -> if (isGregorianLeapYear(year)) 29 else 28
      else -> 30
    }
  }

  fun isHijriLeapYear(year: Int): Boolean {
    val cycleMod = ((11 * year + 14) % 30 + 30) % 30
    return cycleMod < 11
  }

  fun daysInHijriMonth(year: Int, month: Int): Int {
    val safeMonth = month.coerceIn(1, 12)
    return when {
      safeMonth % 2 == 1 -> 30
      safeMonth == 12 && isHijriLeapYear(year) -> 30
      else -> 29
    }
  }

  fun gregorianToJdn(year: Int, month: Int, day: Int): Int {
    val safeMonth = month.coerceIn(1, 12)
    val safeDay = day.coerceIn(1, daysInGregorianMonth(year, safeMonth))
    val a = (14 - safeMonth) / 12
    val y = year + 4800 - a
    val m = safeMonth + 12 * a - 3
    return safeDay + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
  }

  fun jdnToGregorian(jdn: Int): GregorianDate {
    val a = jdn + 32044
    val b = (4 * a + 3) / 146097
    val c = a - (146097 * b) / 4
    val d = (4 * c + 3) / 1461
    val e = c - (1461 * d) / 4
    val m = (5 * e + 2) / 153
    val day = e - (153 * m + 2) / 5 + 1
    val month = m + 3 - 12 * (m / 10)
    val year = 100 * b + d - 4800 + (m / 10)
    return GregorianDate(year = year, month = month, day = day)
  }

  fun hijriToJdn(year: Int, month: Int, day: Int): Int {
    val safeYear = year.coerceAtLeast(1)
    val safeMonth = month.coerceIn(1, 12)
    val safeDay = day.coerceIn(1, daysInHijriMonth(safeYear, safeMonth))
    return ((11 * safeYear + 3) / 30) +
      354 * safeYear +
      30 * safeMonth -
      ((safeMonth - 1) / 2) +
      safeDay +
      HIJRI_EPOCH_JDN -
      385
  }

  fun jdnToHijri(jdn: Int): HijriDate {
    val l0 = jdn - HIJRI_EPOCH_JDN + 10632
    val n = (l0 - 1) / 10631
    val l1 = l0 - 10631 * n + 354
    val j = ((10985 - l1) / 5316) * ((50 * l1) / 17719) +
      (l1 / 5670) * ((43 * l1) / 15238)
    val l2 = l1 - ((30 - j) / 15) * ((17719 * j) / 50) -
      (j / 16) * ((15238 * j) / 43) + 29
    val month = (24 * l2) / 709
    val day = l2 - (709 * month) / 24
    val year = 30 * n + j - 30
    return HijriDate(year = year, month = month, day = day)
  }

  fun dayOfWeekIndex(jdn: Int): Int {
    // 0 = Sunday .. 6 = Saturday
    return ((jdn + 1) % 7 + 7) % 7
  }

  fun gregorianToHijri(
    year: Int,
    month: Int,
    day: Int,
    dayAdjustment: Int = 0,
  ): HijriDate {
    val jdn = gregorianToJdn(year, month, day) + dayAdjustment.coerceIn(-2, 2)
    return jdnToHijri(jdn)
  }

  fun hijriToGregorian(
    year: Int,
    month: Int,
    day: Int,
    dayAdjustment: Int = 0,
  ): GregorianDate {
    val jdn = hijriToJdn(year, month, day) - dayAdjustment.coerceIn(-2, 2)
    return jdnToGregorian(jdn)
  }

  fun convertFromGregorian(
    year: Int,
    month: Int,
    day: Int,
    dayAdjustment: Int = 0,
  ): HijriConversionResult {
    val safeYear = year.coerceIn(1900, 2200)
    val safeMonth = month.coerceIn(1, 12)
    val maxGregDays = daysInGregorianMonth(safeYear, safeMonth)
    val safeDay = day.coerceIn(1, maxGregDays)
    val greg = GregorianDate(safeYear, safeMonth, safeDay)
    val baseJdn = gregorianToJdn(safeYear, safeMonth, safeDay)
    val hijri = jdnToHijri(baseJdn + dayAdjustment.coerceIn(-2, 2))
    return HijriConversionResult(
      gregorian = greg,
      hijri = hijri,
      dayOfWeekIndex = dayOfWeekIndex(baseJdn),
      isHijriLeapYear = isHijriLeapYear(hijri.year),
      daysInHijriMonth = daysInHijriMonth(hijri.year, hijri.month),
      daysInGregorianMonth = maxGregDays,
    )
  }

  fun convertFromHijri(
    year: Int,
    month: Int,
    day: Int,
    dayAdjustment: Int = 0,
  ): HijriConversionResult {
    val safeYear = year.coerceIn(1300, 1600)
    val safeMonth = month.coerceIn(1, 12)
    val maxHijriDays = daysInHijriMonth(safeYear, safeMonth)
    val safeDay = day.coerceIn(1, maxHijriDays)
    val hijri = HijriDate(safeYear, safeMonth, safeDay)
    val gregJdn = hijriToJdn(safeYear, safeMonth, safeDay) - dayAdjustment.coerceIn(-2, 2)
    val greg = jdnToGregorian(gregJdn)
    return HijriConversionResult(
      gregorian = greg,
      hijri = hijri,
      dayOfWeekIndex = dayOfWeekIndex(gregJdn),
      isHijriLeapYear = isHijriLeapYear(safeYear),
      daysInHijriMonth = maxHijriDays,
      daysInGregorianMonth = daysInGregorianMonth(greg.year, greg.month),
    )
  }

  fun hijriMonthName(month: Int, language: AppLanguage = AppLanguage.EN): String {
    val idx = (month - 1).coerceIn(0, 11)
    return when (language) {
      AppLanguage.EN -> HIJRI_MONTHS_EN[idx]
      AppLanguage.AR -> HIJRI_MONTHS_AR[idx]
      AppLanguage.TR -> HIJRI_MONTHS_TR[idx]
      AppLanguage.ID -> HIJRI_MONTHS_ID[idx]
      AppLanguage.MS -> HIJRI_MONTHS_MS[idx]
      AppLanguage.BN -> HIJRI_MONTHS_BN[idx]
      AppLanguage.FR -> HIJRI_MONTHS_FR[idx]
      AppLanguage.DE -> HIJRI_MONTHS_DE[idx]
      AppLanguage.ES -> HIJRI_MONTHS_ES[idx]
      AppLanguage.UR -> HIJRI_MONTHS_UR[idx]
    }
  }

  fun gregorianMonthName(month: Int, language: AppLanguage = AppLanguage.EN): String {
    val idx = (month - 1).coerceIn(0, 11)
    return when (language) {
      AppLanguage.EN -> GREG_MONTHS_EN[idx]
      AppLanguage.AR -> GREG_MONTHS_AR[idx]
      AppLanguage.TR -> GREG_MONTHS_TR[idx]
      AppLanguage.ID -> GREG_MONTHS_ID[idx]
      AppLanguage.MS -> GREG_MONTHS_MS[idx]
      AppLanguage.BN -> GREG_MONTHS_BN[idx]
      AppLanguage.FR -> GREG_MONTHS_FR[idx]
      AppLanguage.DE -> GREG_MONTHS_DE[idx]
      AppLanguage.ES -> GREG_MONTHS_ES[idx]
      AppLanguage.UR -> GREG_MONTHS_UR[idx]
    }
  }

  fun dayOfWeekName(dayOfWeekIndex: Int, language: AppLanguage = AppLanguage.EN): String {
    val idx = ((dayOfWeekIndex % 7) + 7) % 7
    return when (language) {
      AppLanguage.EN -> WEEKDAYS_EN[idx]
      AppLanguage.AR -> WEEKDAYS_AR[idx]
      AppLanguage.TR -> WEEKDAYS_TR[idx]
      AppLanguage.ID -> WEEKDAYS_ID[idx]
      AppLanguage.MS -> WEEKDAYS_MS[idx]
      AppLanguage.BN -> WEEKDAYS_BN[idx]
      AppLanguage.FR -> WEEKDAYS_FR[idx]
      AppLanguage.DE -> WEEKDAYS_DE[idx]
      AppLanguage.ES -> WEEKDAYS_ES[idx]
      AppLanguage.UR -> WEEKDAYS_UR[idx]
    }
  }

  fun formatHijriDate(
    date: HijriDate,
    language: AppLanguage = AppLanguage.EN,
    includeWeekday: Boolean = false,
    dayAdjustment: Int = 0,
  ): String {
    val monthName = hijriMonthName(date.month, language)
    val eraSuffix = when (language) {
      AppLanguage.AR, AppLanguage.UR -> "هـ"
      AppLanguage.TR, AppLanguage.MS, AppLanguage.DE -> "H"
      AppLanguage.BN -> "হি."
      AppLanguage.EN, AppLanguage.ID, AppLanguage.FR, AppLanguage.ES -> "AH"
    }
    val core = "${date.day} $monthName ${date.year} $eraSuffix"
    if (!includeWeekday) return core
    val weekday = dayOfWeekName(
      dayOfWeekIndex(hijriToJdn(date.year, date.month, date.day) - dayAdjustment.coerceIn(-2, 2)),
      language,
    )
    return "$weekday، $core".takeIf { language == AppLanguage.AR || language == AppLanguage.UR }
      ?: "$weekday, $core"
  }

  fun formatGregorianDate(
    date: GregorianDate,
    language: AppLanguage = AppLanguage.EN,
    includeWeekday: Boolean = true,
  ): String {
    val monthName = gregorianMonthName(date.month, language)
    val core = String.format(Locale.US, "%d %s %d", date.day, monthName, date.year)
    if (!includeWeekday) return core
    val weekday = dayOfWeekName(dayOfWeekIndex(gregorianToJdn(date.year, date.month, date.day)), language)
    return "$weekday، $core".takeIf { language == AppLanguage.AR || language == AppLanguage.UR }
      ?: "$weekday, $core"
  }

  private val HIJRI_MONTHS_EN = listOf(
    "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
    "Jumada al-Ula", "Jumada al-Thani", "Rajab", "Sha'ban",
    "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah",
  )

  private val HIJRI_MONTHS_AR = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
    "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
    "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
  )

  private val HIJRI_MONTHS_TR = listOf(
    "Muharrem", "Safer", "Rebiülevvel", "Rebiülahir",
    "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban",
    "Ramazan", "Şevval", "Zilkade", "Zilhicce",
  )

  private val HIJRI_MONTHS_ID = listOf(
    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
    "Jumadil Awal", "Jumadil Akhir", "Rajab", "Syaban",
    "Ramadan", "Syawal", "Dzulqaidah", "Dzulhijjah",
  )

  private val HIJRI_MONTHS_MS = listOf(
    "Muharam", "Safar", "Rabiulawal", "Rabiulakhir",
    "Jamadilawal", "Jamadilakhir", "Rejab", "Syaaban",
    "Ramadan", "Syawal", "Zulkaedah", "Zulhijjah",
  )

  private val HIJRI_MONTHS_BN = listOf(
    "মহররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি",
    "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান",
    "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ",
  )

  private val HIJRI_MONTHS_FR = listOf(
    "Mouharram", "Safar", "Rabia al-Awal", "Rabia al-Thani",
    "Joumada al-Oula", "Joumada al-Thania", "Rajab", "Chaabane",
    "Ramadan", "Chawwal", "Dhou al-Qi'da", "Dhou al-Hijja",
  )

  private val HIJRI_MONTHS_DE = listOf(
    "Muharram", "Safar", "Rabi al-Awwal", "Rabi ath-Thani",
    "Dschumada l-Ula", "Dschumada th-Thaniya", "Radschab", "Scha'ban",
    "Ramadan", "Schawwal", "Dhu l-Qa'da", "Dhu l-Hiddscha",
  )

  private val HIJRI_MONTHS_ES = listOf(
    "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
    "Yumada al-Ula", "Yumada al-Thani", "Rayab", "Sha'bán",
    "Ramadán", "Shawwal", "Du al-Qa'da", "Du al-Hiyya",
  )

  private val HIJRI_MONTHS_UR = listOf(
    "محرم", "صفر", "ربیع الاول", "ربیع الثانی",
    "جمادی الاول", "جمادی الثانی", "رجب", "شعبان",
    "رمضان", "شوال", "ذوالقعدہ", "ذوالحجہ",
  )

  private val GREG_MONTHS_EN = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
  )

  private val GREG_MONTHS_AR = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
  )

  private val GREG_MONTHS_TR = listOf(
    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
  )

  private val GREG_MONTHS_ID = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember",
  )

  private val GREG_MONTHS_MS = listOf(
    "Januari", "Februari", "Mac", "April", "Mei", "Jun",
    "Julai", "Ogos", "September", "Oktober", "November", "Disember",
  )

  private val GREG_MONTHS_BN = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
  )

  private val GREG_MONTHS_FR = listOf(
    "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
    "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre",
  )

  private val GREG_MONTHS_DE = listOf(
    "Januar", "Februar", "März", "April", "Mai", "Juni",
    "Juli", "August", "September", "Oktober", "November", "Dezember",
  )

  private val GREG_MONTHS_ES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
  )

  private val GREG_MONTHS_UR = listOf(
    "جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون",
    "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر",
  )

  private val WEEKDAYS_EN = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
  private val WEEKDAYS_AR = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
  private val WEEKDAYS_TR = listOf("Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi")
  private val WEEKDAYS_ID = listOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
  private val WEEKDAYS_MS = listOf("Ahad", "Isnin", "Selasa", "Rabu", "Khamis", "Jumaat", "Sabtu")
  private val WEEKDAYS_BN = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
  private val WEEKDAYS_FR = listOf("Dimanche", "Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi")
  private val WEEKDAYS_DE = listOf("Sonntag", "Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag")
  private val WEEKDAYS_ES = listOf("Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")
  private val WEEKDAYS_UR = listOf("اتوار", "پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ")
}
