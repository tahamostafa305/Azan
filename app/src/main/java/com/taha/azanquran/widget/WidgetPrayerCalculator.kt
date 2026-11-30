package com.taha.azanquran.widget

import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import java.util.Calendar
import java.util.TimeZone

data class WidgetPrayerSnapshot(
  val todaySchedule: DailyPrayerSchedule,
  val nextPrayer: PrayerTimeEntry,
  val remainingMillis: Long,
  val progressPercent: Int,
  val formattedCountdown: String,
  val chronometerBaseElapsedRealtime: Long,
  val nextRefreshDelayMillis: Long,
)

/**
 * Widget projection layer backed exclusively by [PrayerTimesCalculator] so all Home Screen
 * widgets match the in-app dashboard and Azan alarms to the exact minute (including method,
 * madhab, high-latitude rule, manual offsets, and summer time DST).
 */
object WidgetPrayerCalculator {

  const val PERIODIC_REFRESH_INTERVAL_MS: Long = 15 * 60 * 1000L
  private const val MIN_REFRESH_DELAY_MS: Long = 5_000L

  fun computeState(
    settings: UserAppSettings,
    nowMillis: Long,
    elapsedRealtimeMillis: Long,
  ): WidgetPrayerSnapshot {
    val (todaySchedule, nextEntry) = PrayerTimesCalculator.findNextFardPrayer(
      settings = settings,
      nowMillis = nowMillis,
    )

    val prevToday = todaySchedule.entries
      .filter { it.prayer.isFard }
      .lastOrNull { it.epochMillis <= nowMillis }
    val prevEpochMillis = if (prevToday != null) {
      prevToday.epochMillis
    } else {
      val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
      val yesterdayCal = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -1)
      }
      val yesterdaySchedule = PrayerTimesCalculator.calculateDailySchedule(settings, yesterdayCal.time)
      yesterdaySchedule.entries.first { it.prayer == PrayerName.ISHA }.epochMillis
    }

    val totalSpanMillis = (nextEntry.epochMillis - prevEpochMillis).coerceAtLeast(1L)
    val elapsedSincePrev = (nowMillis - prevEpochMillis).coerceIn(0L, totalSpanMillis)
    val progressPercent = ((elapsedSincePrev * 100.0) / totalSpanMillis).toInt().coerceIn(0, 100)

    val remainingMillis = (nextEntry.epochMillis - nowMillis).coerceAtLeast(0L)
    val formatted = PrayerTimesCalculator.formatCountdown(remainingMillis)

    val chronometerBase = elapsedRealtimeMillis + remainingMillis
    val boundaryDelay = (remainingMillis + 1_000L).coerceAtLeast(MIN_REFRESH_DELAY_MS)
    val nextRefreshDelay = minOf(boundaryDelay, PERIODIC_REFRESH_INTERVAL_MS)

    return WidgetPrayerSnapshot(
      todaySchedule = todaySchedule,
      nextPrayer = nextEntry,
      remainingMillis = remainingMillis,
      progressPercent = progressPercent,
      formattedCountdown = formatted,
      chronometerBaseElapsedRealtime = chronometerBase,
      nextRefreshDelayMillis = nextRefreshDelay,
    )
  }
}
