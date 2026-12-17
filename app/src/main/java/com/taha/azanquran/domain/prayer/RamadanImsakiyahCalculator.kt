package com.taha.azanquran.domain.prayer

import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class RamadanStatus(
  val isRamadanActive: Boolean,
  val isAutoDetectedRamadan: Boolean,
  val isPreviewMode: Boolean,
  val hijriYear: Int,
  val ramadanDay: Int, // 1..30 when in Ramadan, else 0
  val daysInRamadan: Int,
)

enum class RamadanCountdownTarget {
  IMSAK_SUHOOR,
  IFTAR,
}

data class RamadanLiveCountdown(
  val target: RamadanCountdownTarget,
  val targetEpochMillis: Long,
  val remainingMillis: Long,
  val formattedCountdown: String,
  val imsakEpochMillis: Long,
  val imsakFormatted: String,
  val fajrFormatted: String,
  val maghribEpochMillis: Long,
  val maghribFormatted: String,
  val imsakOffsetMinutes: Int,
)

data class RamadanImsakiyahDayRow(
  val ramadanDay: Int,
  val gregorianDate: GregorianDate,
  val gregorianLabel: String,
  val imsakEpochMillis: Long,
  val imsakFormatted: String,
  val fajrFormatted: String,
  val maghribFormatted: String,
)

/**
 * Pure Kotlin Ramadan detection, Suhoor/Imsak & Iftar live countdown calculator,
 * and 30-day Ramadan Imsakiyah timetable generator backed by [HijriDateConverter]
 * and [PrayerTimesCalculator].
 */
object RamadanImsakiyahCalculator {

  const val RAMADAN_HIJRI_MONTH: Int = 9
  const val DEFAULT_IMSAK_OFFSET_MINUTES: Int = 10
  private const val ONE_DAY_MILLIS: Long = 24L * 60L * 60L * 1000L

  fun detectRamadanStatus(
    hijriDate: HijriDate,
    previewEnabled: Boolean = false,
  ): RamadanStatus {
    val isActualRamadan = hijriDate.month == RAMADAN_HIJRI_MONTH
    val targetYear = if (hijriDate.month <= RAMADAN_HIJRI_MONTH) hijriDate.year else hijriDate.year + 1
    val daysInMonth = HijriDateConverter.daysInHijriMonth(targetYear, RAMADAN_HIJRI_MONTH)
    return RamadanStatus(
      isRamadanActive = isActualRamadan || previewEnabled,
      isAutoDetectedRamadan = isActualRamadan,
      isPreviewMode = !isActualRamadan && previewEnabled,
      hijriYear = targetYear,
      ramadanDay = if (isActualRamadan) hijriDate.day.coerceIn(1, daysInMonth) else 0,
      daysInRamadan = daysInMonth,
    )
  }

  fun detectRamadanStatusForGregorian(
    year: Int,
    month: Int,
    day: Int,
    hijriDayAdjustment: Int = 0,
    previewEnabled: Boolean = false,
  ): RamadanStatus {
    val hijri = HijriDateConverter.gregorianToHijri(
      year = year,
      month = month,
      day = day,
      dayAdjustment = hijriDayAdjustment,
    )
    return detectRamadanStatus(hijriDate = hijri, previewEnabled = previewEnabled)
  }

  fun computeImsakEpochMillis(
    fajrEpochMillis: Long,
    imsakOffsetMinutes: Int = DEFAULT_IMSAK_OFFSET_MINUTES,
  ): Long {
    val safeOffset = imsakOffsetMinutes.coerceIn(5, 30)
    return fajrEpochMillis - safeOffset * 60_000L
  }

  fun computeLiveCountdown(
    schedule: DailyPrayerSchedule,
    nowMillis: Long,
    imsakOffsetMinutes: Int = DEFAULT_IMSAK_OFFSET_MINUTES,
    timeZoneId: String = TimeZone.getDefault().id,
    use24Hour: Boolean = false,
    tomorrowFajrEpochMillis: Long? = null,
    isSummerTimeActive: Boolean = false,
  ): RamadanLiveCountdown? {
    val fajr = schedule.entries.firstOrNull { it.prayer == PrayerName.FAJR } ?: return null
    val maghrib = schedule.entries.firstOrNull { it.prayer == PrayerName.MAGHRIB } ?: return null
    val safeOffset = imsakOffsetMinutes.coerceIn(5, 30)
    val todayImsakMillis = computeImsakEpochMillis(fajr.epochMillis, safeOffset)

    val (target, targetMillis) = when {
      nowMillis < todayImsakMillis -> RamadanCountdownTarget.IMSAK_SUHOOR to todayImsakMillis
      nowMillis < maghrib.epochMillis -> RamadanCountdownTarget.IFTAR to maghrib.epochMillis
      else -> {
        val nextImsak = if (tomorrowFajrEpochMillis != null && tomorrowFajrEpochMillis > nowMillis) {
          computeImsakEpochMillis(tomorrowFajrEpochMillis, safeOffset)
        } else {
          todayImsakMillis + ONE_DAY_MILLIS
        }
        RamadanCountdownTarget.IMSAK_SUHOOR to nextImsak
      }
    }

    val remaining = (targetMillis - nowMillis).coerceAtLeast(0L)
    return RamadanLiveCountdown(
      target = target,
      targetEpochMillis = targetMillis,
      remainingMillis = remaining,
      formattedCountdown = formatCountdownHms(remaining),
      imsakEpochMillis = todayImsakMillis,
      imsakFormatted = formatClockTime(todayImsakMillis, timeZoneId, use24Hour, isSummerTimeActive),
      fajrFormatted = fajr.formattedTime,
      maghribEpochMillis = maghrib.epochMillis,
      maghribFormatted = maghrib.formattedTime,
      imsakOffsetMinutes = safeOffset,
    )
  }

  fun build30DayImsakiyah(
    ramadanHijriYear: Int,
    settings: UserAppSettings,
  ): List<RamadanImsakiyahDayRow> = build30DayImsakiyah(
    ramadanHijriYear = ramadanHijriYear,
    latitude = settings.activeCity.latitude,
    longitude = settings.activeCity.longitude,
    timeZoneId = settings.activeCity.timeZoneId,
    cityName = settings.activeCity.name,
    country = settings.activeCity.country,
    method = settings.calculationMethod,
    asrJuristic = settings.asrJuristic,
    use24Hour = settings.use24Hour,
    isSummerTimeActive = settings.isSummerTimeActive,
    manualOffsets = settings.manualOffsets,
    language = settings.language,
    hijriDayAdjustment = settings.hijriDayAdjustment,
    imsakOffsetMinutes = settings.ramadanImsakOffsetMinutes,
  )

  fun build30DayImsakiyah(
    ramadanHijriYear: Int,
    latitude: Double,
    longitude: Double,
    timeZoneId: String,
    cityName: String,
    country: String,
    method: CalculationMethod,
    asrJuristic: AsrJuristic,
    use24Hour: Boolean,
    isSummerTimeActive: Boolean,
    manualOffsets: Map<PrayerName, Int>,
    language: AppLanguage,
    hijriDayAdjustment: Int = 0,
    imsakOffsetMinutes: Int = DEFAULT_IMSAK_OFFSET_MINUTES,
  ): List<RamadanImsakiyahDayRow> {
    val safeOffset = imsakOffsetMinutes.coerceIn(5, 30)
    return (1..30).map { ramadanDay ->
      val greg = HijriDateConverter.hijriToGregorian(
        year = ramadanHijriYear,
        month = RAMADAN_HIJRI_MONTH,
        day = ramadanDay,
        dayAdjustment = hijriDayAdjustment,
      )
      val daySchedule = PrayerTimesCalculator.calculateDay(
        year = greg.year,
        month = greg.month,
        day = greg.day,
        latitude = latitude,
        longitude = longitude,
        timeZoneId = timeZoneId,
        cityName = cityName,
        country = country,
        method = method,
        asrJuristic = asrJuristic,
        use24Hour = use24Hour,
        isSummerTimeActive = isSummerTimeActive,
        manualOffsets = manualOffsets,
        language = language,
        hijriDayAdjustment = hijriDayAdjustment,
      )
      val fajrEntry = daySchedule.entries.first { it.prayer == PrayerName.FAJR }
      val maghribEntry = daySchedule.entries.first { it.prayer == PrayerName.MAGHRIB }
      val imsakMillis = computeImsakEpochMillis(fajrEntry.epochMillis, safeOffset)
      RamadanImsakiyahDayRow(
        ramadanDay = ramadanDay,
        gregorianDate = greg,
        gregorianLabel = String.format(Locale.US, "%02d/%02d", greg.day, greg.month),
        imsakEpochMillis = imsakMillis,
        imsakFormatted = formatClockTime(imsakMillis, timeZoneId, use24Hour, isSummerTimeActive),
        fajrFormatted = fajrEntry.formattedTime,
        maghribFormatted = maghribEntry.formattedTime,
      )
    }
  }

  fun formatCountdownHms(remainingMillis: Long): String {
    val totalSeconds = remainingMillis.coerceAtLeast(0L) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
  }

  fun formatClockTime(
    epochMillis: Long,
    timeZoneId: String,
    use24Hour: Boolean,
    isSummerTimeActive: Boolean = false,
  ): String {
    val baseTz = if (timeZoneId.isBlank()) {
      TimeZone.getDefault()
    } else {
      runCatching { TimeZone.getTimeZone(timeZoneId) }.getOrDefault(TimeZone.getDefault())
    }
    val displayTz = effectiveDisplayTimeZone(baseTz, isSummerTimeActive, epochMillis)
    val pattern = if (use24Hour) "HH:mm" else "h:mm a"
    return SimpleDateFormat(pattern, Locale.US).apply {
      timeZone = displayTz
    }.format(Date(epochMillis))
  }
}
