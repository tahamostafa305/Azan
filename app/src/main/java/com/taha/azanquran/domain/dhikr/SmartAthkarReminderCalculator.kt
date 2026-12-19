package com.taha.azanquran.domain.dhikr

import android.content.Context
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName

/**
 * Computes prayer-relative trigger times for Morning and Evening Athkar reminders
 * and persists the optional user toggle in SharedPreferences.
 */
object SmartAthkarReminderCalculator {

  const val DEFAULT_AFTER_FAJR_MINUTES = 15
  const val DEFAULT_AFTER_ASR_MINUTES = 20

  private const val MIN_OFFSET_MINUTES = 0
  private const val MAX_OFFSET_MINUTES = 180
  private const val MILLIS_PER_MINUTE = 60_000L

  internal const val PREFS_NAME = "taha_smart_athkar_prefs"
  private const val KEY_PRAYER_RELATIVE_ENABLED = "prayer_relative_enabled"

  fun computeMorningAthkarTriggerMillis(
    schedule: DailyPrayerSchedule,
    afterFajrMinutes: Int = DEFAULT_AFTER_FAJR_MINUTES,
  ): Long? = computeRelativeTriggerMillis(schedule, PrayerName.FAJR, afterFajrMinutes)

  fun computeEveningAthkarTriggerMillis(
    schedule: DailyPrayerSchedule,
    afterAsrMinutes: Int = DEFAULT_AFTER_ASR_MINUTES,
  ): Long? = computeRelativeTriggerMillis(schedule, PrayerName.ASR, afterAsrMinutes)

  private fun computeRelativeTriggerMillis(
    schedule: DailyPrayerSchedule,
    prayer: PrayerName,
    offsetMinutes: Int,
  ): Long? {
    val entry = schedule.entries.firstOrNull { it.prayer == prayer } ?: return null
    val clampedMinutes = offsetMinutes.coerceIn(MIN_OFFSET_MINUTES, MAX_OFFSET_MINUTES)
    return entry.epochMillis + clampedMinutes * MILLIS_PER_MINUTE
  }

  fun isPrayerRelativeEnabled(context: Context): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_PRAYER_RELATIVE_ENABLED, false)

  fun setPrayerRelativeEnabled(context: Context, enabled: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_PRAYER_RELATIVE_ENABLED, enabled)
      .apply()
  }
}
