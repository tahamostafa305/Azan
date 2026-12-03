package com.taha.azanquran.domain.prayer

import com.batoulapps.adhan.CalculationMethod as AdhanCalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.SunnahTimes
import com.batoulapps.adhan.data.DateComponents
import com.taha.azanquran.data.local.AsrJuristicMethod
import com.taha.azanquran.data.local.CalculationMethodType
import com.taha.azanquran.data.local.PrayerSettingsEntity
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.ForbiddenPrayerPeriod
import com.taha.azanquran.domain.model.ForbiddenPrayerWindow
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.NightAndSunnahMilestones
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerTimeEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.SimpleTimeZone
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class ScheduledPrayer(
  val prayerName: String, // "FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"
  val triggerAtMillis: Long,
)

/**
 * Single authoritative offline prayer time, Sunnah night milestone, and Qibla calculator
 * powered by `com.batoulapps.adhan` and great-circle spherical trigonometry.
 *
 * Used across the Dashboard UI, Monthly/Ramadan calendars, Home Widgets, Ongoing Countdown,
 * Quick Settings Tile, Offline Schedule cache, and Azan Notification scheduling so all surfaces
 * display and trigger identical minute-accurate prayer times.
 */
object PrayerTimesCalculator {

  private const val KAABA_LAT = 21.422487
  private const val KAABA_LNG = 39.826206
  private const val EARTH_RADIUS_KM = 6371.0
  private const val ONE_HOUR_MILLIS = 3_600_000L

  private const val POLAR_REFERENCE_WINDOW_MILLIS = 36L * ONE_HOUR_MILLIS
  private val POLAR_FALLBACK_LATITUDES = listOf(65.5, 64.0, 62.0, 60.0, 55.0, 48.0, 45.0)

  private data class ResolvedAdhanResult(
    val prayerTimes: PrayerTimes,
    val isPolarApproximation: Boolean,
    val approximationLatitude: Double?,
  )

  private fun sanitizeLatitude(latitude: Double): Double =
    if (latitude.isFinite()) latitude.coerceIn(-90.0, 90.0) else 0.0

  private fun sanitizeLongitude(longitude: Double): Double =
    if (longitude.isFinite()) longitude.coerceIn(-180.0, 180.0) else 0.0

  private fun isValidPrayerTimes(
    pt: PrayerTimes,
    referenceNoonUtcMillis: Long,
  ): Boolean {
    val fajr = pt.fajr?.time ?: return false
    val sunrise = pt.sunrise?.time ?: return false
    val dhuhr = pt.dhuhr?.time ?: return false
    val asr = pt.asr?.time ?: return false
    val maghrib = pt.maghrib?.time ?: return false
    val isha = pt.isha?.time ?: return false

    val allTimes = longArrayOf(fajr, sunrise, dhuhr, asr, maghrib, isha)
    if (allTimes.any { kotlin.math.abs(it - referenceNoonUtcMillis) > POLAR_REFERENCE_WINDOW_MILLIS }) {
      return false
    }
    if (!(fajr < sunrise && sunrise < dhuhr && dhuhr < asr && asr < maghrib && maghrib < isha)) {
      return false
    }
    if (isha - fajr > 24L * ONE_HOUR_MILLIS) {
      return false
    }
    val sunnahValid = runCatching {
      val st = SunnahTimes(pt)
      val mid = st.middleOfTheNight?.time ?: return@runCatching false
      val lastThird = st.lastThirdOfTheNight?.time ?: return@runCatching false
      kotlin.math.abs(mid - referenceNoonUtcMillis) <= POLAR_REFERENCE_WINDOW_MILLIS &&
        kotlin.math.abs(lastThird - referenceNoonUtcMillis) <= POLAR_REFERENCE_WINDOW_MILLIS
    }.getOrDefault(false)
    return sunnahValid
  }

  /**
   * Always calculates with the user's exact coordinates first (no silent clamping).
   * Only when a polar day (midnight sun) or polar night prevents a natural sunrise/sunset
   * on [dateComponents] does this step inward along the user's true longitude meridian to
   * the nearest latitude with a valid solar cycle, flagging [ResolvedAdhanResult.isPolarApproximation]
   * so the UI transparently discloses the approximation.
   */
  private fun resolveAdhanTimes(
    latitude: Double,
    longitude: Double,
    dateComponents: DateComponents,
    params: CalculationParameters,
  ): ResolvedAdhanResult {
    val exactLat = sanitizeLatitude(latitude)
    val exactLng = sanitizeLongitude(longitude)
    val referenceNoonUtcMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      set(Calendar.YEAR, dateComponents.year)
      set(Calendar.MONTH, dateComponents.month - 1)
      set(Calendar.DAY_OF_MONTH, dateComponents.day)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val direct = runCatching {
      PrayerTimes(Coordinates(exactLat, exactLng), dateComponents, params)
    }.getOrNull()
    if (direct != null && isValidPrayerTimes(direct, referenceNoonUtcMillis)) {
      return ResolvedAdhanResult(
        prayerTimes = direct,
        isPolarApproximation = false,
        approximationLatitude = null,
      )
    }

    val hemisphereSign = if (exactLat < 0.0) -1.0 else 1.0
    val absLat = kotlin.math.abs(exactLat)
    val candidates = POLAR_FALLBACK_LATITUDES
      .filter { it < absLat }
      .ifEmpty { listOf(45.0) }

    for (candidateAbsLat in candidates) {
      val fallbackLat = hemisphereSign * candidateAbsLat
      val candidate = runCatching {
        PrayerTimes(Coordinates(fallbackLat, exactLng), dateComponents, params)
      }.getOrNull()
      if (candidate != null && isValidPrayerTimes(candidate, referenceNoonUtcMillis)) {
        return ResolvedAdhanResult(
          prayerTimes = candidate,
          isPolarApproximation = true,
          approximationLatitude = fallbackLat,
        )
      }
    }

    val safeFallbackLat = hemisphereSign * 45.0
    val lastResort = runCatching {
      PrayerTimes(Coordinates(safeFallbackLat, exactLng), dateComponents, params)
    }.getOrElse {
      PrayerTimes(
        Coordinates(KAABA_LAT, KAABA_LNG),
        dateComponents,
        AdhanCalculationMethod.MUSLIM_WORLD_LEAGUE.parameters,
      )
    }
    return ResolvedAdhanResult(
      prayerTimes = lastResort,
      isPolarApproximation = true,
      approximationLatitude = safeFallbackLat,
    )
  }

  private fun toAdhanHighLatitudeRule(option: HighLatitudeRuleOption): HighLatitudeRule = when (option) {
    HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
    HighLatitudeRuleOption.SEVENTH_OF_THE_NIGHT -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
    HighLatitudeRuleOption.TWILIGHT_ANGLE -> HighLatitudeRule.TWILIGHT_ANGLE
  }

  private fun buildParams(
    method: CalculationMethod,
    asrJuristic: AsrJuristic,
    highLatitudeRule: HighLatitudeRuleOption = HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT,
    manualOffsets: Map<PrayerName, Int> = emptyMap(),
  ): CalculationParameters = when (method) {
    CalculationMethod.MWL -> AdhanCalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
    CalculationMethod.ISNA -> AdhanCalculationMethod.NORTH_AMERICA.parameters
    CalculationMethod.EGYPT -> AdhanCalculationMethod.EGYPTIAN.parameters
    CalculationMethod.MAKKAH -> AdhanCalculationMethod.UMM_AL_QURA.parameters
    CalculationMethod.KARACHI -> AdhanCalculationMethod.KARACHI.parameters
    CalculationMethod.TEHRAN -> AdhanCalculationMethod.OTHER.parameters.apply {
      fajrAngle = 17.7
      // adhan-java 1.2.x CalculationParameters does not expose maghribAngle (standard Tehran is 4.5°)
      ishaAngle = 14.0
    }
    CalculationMethod.SINGAPORE -> AdhanCalculationMethod.SINGAPORE.parameters
    CalculationMethod.GULF -> AdhanCalculationMethod.DUBAI.parameters
  }.apply {
    madhab = when (asrJuristic) {
      AsrJuristic.STANDARD -> Madhab.SHAFI
      AsrJuristic.HANAFI -> Madhab.HANAFI
    }
    this.highLatitudeRule = toAdhanHighLatitudeRule(highLatitudeRule)
    adjustments.fajr = manualOffsets[PrayerName.FAJR] ?: 0
    adjustments.sunrise = manualOffsets[PrayerName.SUNRISE] ?: 0
    adjustments.dhuhr = manualOffsets[PrayerName.DHUHR] ?: 0
    adjustments.asr = manualOffsets[PrayerName.ASR] ?: 0
    adjustments.maghrib = manualOffsets[PrayerName.MAGHRIB] ?: 0
    adjustments.isha = manualOffsets[PrayerName.ISHA] ?: 0
  }

  /**
   * When the user enables the manual Summer Time / DST toggle on a device whose OS timezone
   * database does not already report DST for [date], shift only the wall-clock display timezone
   * by +1 hour rather than shifting the astronomical UTC epochMillis (which would cause
   * RTC_WAKEUP prayer alarms to fire 1 hour late).
   */
  private fun displayTimeZoneFor(
    baseTz: TimeZone,
    isSummerTimeActive: Boolean,
    date: Date,
  ): TimeZone {
    if (!isSummerTimeActive || baseTz.inDaylightTime(date)) return baseTz
    val shiftedOffset = baseTz.getOffset(date.time) + ONE_HOUR_MILLIS.toInt()
    return SimpleTimeZone(shiftedOffset, baseTz.id)
  }

  private fun resolveTimeZone(timeZoneId: String?): TimeZone =
    if (timeZoneId.isNullOrBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(timeZoneId)

  /**
   * Strips non-deterministic sub-second milliseconds that `com.batoulapps.adhan`
   * can inherit from `Calendar.getInstance()` during date resolution.
   */
  private fun normalizeToSecond(date: Date): Long = Math.floorDiv(date.time, 1000L) * 1000L

  fun calculateDay(
    year: Int,
    month: Int, // 1..12
    day: Int,
    latitude: Double,
    longitude: Double,
    timeZoneId: String,
    cityName: String,
    country: String,
    method: CalculationMethod,
    asrJuristic: AsrJuristic,
    use24Hour: Boolean = false,
    isSummerTimeActive: Boolean = false,
    manualOffsets: Map<PrayerName, Int> = emptyMap(),
    language: AppLanguage = AppLanguage.EN,
    hijriDayAdjustment: Int = 0,
    highLatitudeRule: HighLatitudeRuleOption = HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT,
  ): DailyPrayerSchedule {
    val tz = resolveTimeZone(timeZoneId)
    val cal = Calendar.getInstance(tz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val dateComponents = DateComponents(year, month, day)
    val params = buildParams(
      method = method,
      asrJuristic = asrJuristic,
      highLatitudeRule = highLatitudeRule,
      manualOffsets = manualOffsets,
    )
    val resolved = resolveAdhanTimes(
      latitude = latitude,
      longitude = longitude,
      dateComponents = dateComponents,
      params = params,
    )
    val adhanTimes = resolved.prayerTimes
    val timePattern = if (use24Hour) "HH:mm" else "h:mm a"

    fun toEntry(prayer: PrayerName, rawDate: Date): PrayerTimeEntry {
      val exactUtcMillis = normalizeToSecond(rawDate)
      val displayTz = displayTimeZoneFor(tz, isSummerTimeActive, rawDate)
      val formatter = SimpleDateFormat(timePattern, Locale.US).apply { timeZone = displayTz }
      val entryCal = Calendar.getInstance(displayTz).apply { timeInMillis = exactUtcMillis }
      return PrayerTimeEntry(
        prayer = prayer,
        hour24 = entryCal.get(Calendar.HOUR_OF_DAY),
        minute = entryCal.get(Calendar.MINUTE),
        epochMillis = exactUtcMillis,
        formattedTime = formatter.format(Date(exactUtcMillis)),
      )
    }

    val entries = listOf(
      toEntry(PrayerName.FAJR, adhanTimes.fajr),
      toEntry(PrayerName.SUNRISE, adhanTimes.sunrise),
      toEntry(PrayerName.DHUHR, adhanTimes.dhuhr),
      toEntry(PrayerName.ASR, adhanTimes.asr),
      toEntry(PrayerName.MAGHRIB, adhanTimes.maghrib),
      toEntry(PrayerName.ISHA, adhanTimes.isha),
    )

    val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    val gregFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.ENGLISH).apply { timeZone = tz }
    val gregorianDate = gregFormat.format(cal.time)
    val hijriDate = toHijriDateString(year, month, day, language, hijriDayAdjustment)
    val qibla = qiblaBearing(latitude, longitude)
    val distanceKm = distanceToKaabaKm(latitude, longitude)

    return DailyPrayerSchedule(
      dateKey = dateKey,
      hijriDate = hijriDate,
      gregorianDate = gregorianDate,
      cityName = cityName,
      country = country,
      latitude = latitude,
      longitude = longitude,
      method = method,
      entries = entries,
      qiblaBearingDegrees = qibla,
      distanceToMakkahKm = distanceKm,
      isPolarApproximation = resolved.isPolarApproximation,
      polarApproximationLatitude = resolved.approximationLatitude,
    )
  }

  fun calculateMonth(
    year: Int,
    month: Int, // 1..12
    latitude: Double,
    longitude: Double,
    timeZoneId: String,
    cityName: String,
    country: String,
    method: CalculationMethod,
    asrJuristic: AsrJuristic,
    use24Hour: Boolean = false,
    isSummerTimeActive: Boolean = false,
    manualOffsets: Map<PrayerName, Int> = emptyMap(),
    language: AppLanguage = AppLanguage.EN,
    hijriDayAdjustment: Int = 0,
    highLatitudeRule: HighLatitudeRuleOption = HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT,
  ): List<DailyPrayerSchedule> {
    val safeMonth = month.coerceIn(1, 12)
    val days = HijriDateConverter.daysInGregorianMonth(year, safeMonth)
    return (1..days).map { day ->
      calculateDay(
        year = year,
        month = safeMonth,
        day = day,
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
        highLatitudeRule = highLatitudeRule,
      )
    }
  }

  /**
   * Computes a full [DailyPrayerSchedule] (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha)
   * for [UserAppSettings] and a target calendar date.
   */
  fun calculateDailySchedule(
    settings: UserAppSettings,
    targetDate: Date = Date(),
  ): DailyPrayerSchedule {
    val city = settings.activeCity
    val tz = resolveTimeZone(city.timeZoneId)
    val cal = Calendar.getInstance(tz).apply { time = targetDate }
    return calculateDay(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
      latitude = city.latitude,
      longitude = city.longitude,
      timeZoneId = city.timeZoneId,
      cityName = city.name,
      country = city.country,
      method = settings.calculationMethod,
      asrJuristic = settings.asrJuristic,
      use24Hour = settings.use24Hour,
      isSummerTimeActive = settings.isSummerTimeActive,
      manualOffsets = settings.manualOffsets,
      language = settings.language,
      hijriDayAdjustment = settings.hijriDayAdjustment,
      highLatitudeRule = settings.highLatitudeRule,
    )
  }

  /**
   * Resolves today's [DailyPrayerSchedule] and the next upcoming Fard [PrayerTimeEntry]
   * (automatically rolling over to tomorrow's Fajr after Isha).
   */
  fun findNextFardPrayer(
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ): Pair<DailyPrayerSchedule, PrayerTimeEntry> {
    val todaySchedule = calculateDailySchedule(settings, Date(nowMillis))
    val upcomingToday = todaySchedule.entries
      .firstOrNull { it.prayer.isFard && it.epochMillis > nowMillis }
    if (upcomingToday != null) {
      return todaySchedule to upcomingToday
    }
    val tz = resolveTimeZone(settings.activeCity.timeZoneId)
    val tomorrowCal = Calendar.getInstance(tz).apply {
      timeInMillis = nowMillis
      add(Calendar.DAY_OF_YEAR, 1)
    }
    val tomorrowSchedule = calculateDailySchedule(settings, tomorrowCal.time)
    val tomorrowFajr = tomorrowSchedule.entries.first { it.prayer == PrayerName.FAJR }
    return todaySchedule to tomorrowFajr
  }

  /**
   * Formats a remaining prayer countdown duration in canonical `HH:mm:ss` format.
   * Shared across Dashboard, Home Widgets, and Ongoing Notification surfaces.
   */
  fun formatCountdown(remainingMillis: Long): String {
    val totalSec = remainingMillis.coerceAtLeast(0L) / 1000L
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
  }

  /**
   * Computes Sunnah night milestones (Midnight & Last Third via `batoulapps.adhan.SunnahTimes`),
   * Imsak (10 min before Fajr), and Duha (15 min after Sunrise).
   */
  fun calculateNightMilestones(
    settings: UserAppSettings,
    targetDate: Date = Date(),
  ): NightAndSunnahMilestones {
    val city = settings.activeCity
    val tz = resolveTimeZone(city.timeZoneId)
    val cal = Calendar.getInstance(tz).apply { time = targetDate }
    val dateComponents = DateComponents(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
    val params = buildParams(
      method = settings.calculationMethod,
      asrJuristic = settings.asrJuristic,
      highLatitudeRule = settings.highLatitudeRule,
      manualOffsets = settings.manualOffsets,
    )
    val adhanTimes = resolveAdhanTimes(
      latitude = city.latitude,
      longitude = city.longitude,
      dateComponents = dateComponents,
      params = params,
    ).prayerTimes
    val sunnahTimes = runCatching { SunnahTimes(adhanTimes) }.getOrNull()
    val timePattern = if (settings.use24Hour) "HH:mm" else "h:mm a"

    fun formatWallClock(utcMillis: Long, rawDate: Date): String {
      val displayTz = displayTimeZoneFor(tz, settings.isSummerTimeActive, rawDate)
      return SimpleDateFormat(timePattern, Locale.US).apply { timeZone = displayTz }.format(Date(utcMillis))
    }

    val imsakMillis = normalizeToSecond(adhanTimes.fajr) - 10 * 60_000L
    val sunriseMillis = normalizeToSecond(adhanTimes.sunrise)
    val dhuhrMillis = normalizeToSecond(adhanTimes.dhuhr)
    val maghribMillis = normalizeToSecond(adhanTimes.maghrib)
    val duhaMillis = sunriseMillis + 15 * 60_000L
    val fallbackNextFajr = normalizeToSecond(adhanTimes.fajr) + 24L * ONE_HOUR_MILLIS
    val fallbackNightDuration = (fallbackNextFajr - maghribMillis).coerceAtLeast(0L)
    val midnightDate = sunnahTimes?.middleOfTheNight ?: Date(maghribMillis + fallbackNightDuration / 2L)
    val lastThirdDate = sunnahTimes?.lastThirdOfTheNight ?: Date(maghribMillis + (fallbackNightDuration * 2L) / 3L)
    val midnightMillis = normalizeToSecond(midnightDate)
    val lastThirdMillis = normalizeToSecond(lastThirdDate)

    val solarZenithStartMillis = dhuhrMillis - 10 * 60_000L
    val beforeSunsetStartMillis = maghribMillis - 15 * 60_000L
    val forbiddenWindows = listOf(
      ForbiddenPrayerWindow(
        period = ForbiddenPrayerPeriod.AFTER_SUNRISE,
        startMillis = sunriseMillis,
        endMillis = duhaMillis,
        startFormatted = formatWallClock(sunriseMillis, adhanTimes.sunrise),
        endFormatted = formatWallClock(duhaMillis, adhanTimes.sunrise),
      ),
      ForbiddenPrayerWindow(
        period = ForbiddenPrayerPeriod.SOLAR_ZENITH,
        startMillis = solarZenithStartMillis,
        endMillis = dhuhrMillis,
        startFormatted = formatWallClock(solarZenithStartMillis, adhanTimes.dhuhr),
        endFormatted = formatWallClock(dhuhrMillis, adhanTimes.dhuhr),
      ),
      ForbiddenPrayerWindow(
        period = ForbiddenPrayerPeriod.BEFORE_SUNSET,
        startMillis = beforeSunsetStartMillis,
        endMillis = maghribMillis,
        startFormatted = formatWallClock(beforeSunsetStartMillis, adhanTimes.maghrib),
        endFormatted = formatWallClock(maghribMillis, adhanTimes.maghrib),
      ),
    )

    return NightAndSunnahMilestones(
      imsakMillis = imsakMillis,
      imsakFormatted = formatWallClock(imsakMillis, adhanTimes.fajr),
      duhaMillis = duhaMillis,
      duhaFormatted = formatWallClock(duhaMillis, adhanTimes.sunrise),
      midnightMillis = midnightMillis,
      midnightFormatted = formatWallClock(midnightMillis, midnightDate),
      lastThirdMillis = lastThirdMillis,
      lastThirdFormatted = formatWallClock(lastThirdMillis, lastThirdDate),
      forbiddenWindows = forbiddenWindows,
    )
  }

  /**
   * Computes the 5 Fard prayer trigger timestamps for a Room [PrayerSettingsEntity].
   */
  fun getPrayersForDate(
    settings: PrayerSettingsEntity,
    targetDate: Date = Date(),
  ): List<ScheduledPrayer> {
    val tz = resolveTimeZone(settings.timeZoneId)
    val cal = Calendar.getInstance(tz).apply { time = targetDate }
    val dateComponents = DateComponents(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )

    val domainMethod = settings.calculationMethod.toDomain()
    val domainAsr = when (settings.asrJuristicMethod) {
      AsrJuristicMethod.SHAFII -> AsrJuristic.STANDARD
      AsrJuristicMethod.HANAFI -> AsrJuristic.HANAFI
    }
    val params = buildParams(
      method = domainMethod,
      asrJuristic = domainAsr,
      highLatitudeRule = HighLatitudeRuleOption.fromKey(settings.highLatitudeRule),
      manualOffsets = mapOf(
        PrayerName.FAJR to settings.fajrOffsetMinutes,
        PrayerName.SUNRISE to settings.sunriseOffsetMinutes,
        PrayerName.DHUHR to settings.dhuhrOffsetMinutes,
        PrayerName.ASR to settings.asrOffsetMinutes,
        PrayerName.MAGHRIB to settings.maghribOffsetMinutes,
        PrayerName.ISHA to settings.ishaOffsetMinutes,
      ),
    )

    val prayerTimes = resolveAdhanTimes(
      latitude = settings.latitude,
      longitude = settings.longitude,
      dateComponents = dateComponents,
      params = params,
    ).prayerTimes

    fun triggerMillis(rawDate: Date): Long = normalizeToSecond(rawDate)

    return listOf(
      ScheduledPrayer("FAJR", triggerMillis(prayerTimes.fajr)),
      ScheduledPrayer("DHUHR", triggerMillis(prayerTimes.dhuhr)),
      ScheduledPrayer("ASR", triggerMillis(prayerTimes.asr)),
      ScheduledPrayer("MAGHRIB", triggerMillis(prayerTimes.maghrib)),
      ScheduledPrayer("ISHA", triggerMillis(prayerTimes.isha)),
    )
  }

  /**
   * Finds the next upcoming Fard prayer for a Room [PrayerSettingsEntity] (rolling over to tomorrow's Fajr).
   */
  fun findNextPrayer(
    settings: PrayerSettingsEntity,
    nowMillis: Long = System.currentTimeMillis(),
  ): ScheduledPrayer {
    val todayPrayers = getPrayersForDate(settings, Date(nowMillis))
    val upcomingToday = todayPrayers.firstOrNull { it.triggerAtMillis > nowMillis }
    if (upcomingToday != null) {
      return upcomingToday
    }
    val calendar = Calendar.getInstance(resolveTimeZone(settings.timeZoneId)).apply {
      timeInMillis = nowMillis
      add(Calendar.DAY_OF_YEAR, 1)
    }
    return getPrayersForDate(settings, calendar.time).first()
  }

  fun qiblaBearing(latDeg: Double, lngDeg: Double): Double {
    if (!latDeg.isFinite() || !lngDeg.isFinite()) return 0.0
    val phi1 = Math.toRadians(latDeg.coerceIn(-90.0, 90.0))
    val phi2 = Math.toRadians(KAABA_LAT)
    val deltaLambda = Math.toRadians(KAABA_LNG - lngDeg.coerceIn(-180.0, 180.0))
    val y = sin(deltaLambda) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
    val theta = Math.toDegrees(atan2(y, x))
    return if (theta.isFinite()) (theta + 360.0) % 360.0 else 0.0
  }

  fun distanceToKaabaKm(latDeg: Double, lngDeg: Double): Int {
    if (!latDeg.isFinite() || !lngDeg.isFinite()) return 0
    val safeLat = latDeg.coerceIn(-90.0, 90.0)
    val safeLng = lngDeg.coerceIn(-180.0, 180.0)
    val phi1 = Math.toRadians(safeLat)
    val phi2 = Math.toRadians(KAABA_LAT)
    val dPhi = Math.toRadians(KAABA_LAT - safeLat)
    val dLambda = Math.toRadians(KAABA_LNG - safeLng)
    val a = (sin(dPhi / 2) * sin(dPhi / 2) +
      cos(phi1) * cos(phi2) * sin(dLambda / 2) * sin(dLambda / 2)).coerceIn(0.0, 1.0)
    val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceIn(0.0, 1.0)))
    val km = EARTH_RADIUS_KM * c
    return if (km.isFinite()) km.roundToInt() else 0
  }

  /**
   * Formats a Gregorian date as a Hijri date string using [HijriDateConverter].
   */
  fun toHijriDateString(
    year: Int,
    month: Int,
    day: Int,
    language: AppLanguage = AppLanguage.EN,
    hijriDayAdjustment: Int = 0,
  ): String {
    val hijri = HijriDateConverter.gregorianToHijri(
      year = year,
      month = month,
      day = day,
      dayAdjustment = hijriDayAdjustment.coerceIn(-2, 2),
    )
    return HijriDateConverter.formatHijriDate(hijri, language)
  }
}
