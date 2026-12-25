package com.taha.azanquran.domain.tools

import android.content.Context
import android.content.SharedPreferences

/**
 * SharedPreferences store and pure lunar-year progress calculator for Zakat Hawl reminders.
 */
object ZakatHawlReminderStore {

  const val PREFS_NAME = "taha_zakat_hawl_prefs"
  const val LUNAR_YEAR_DAYS = 354
  private const val MILLIS_PER_DAY = 86_400_000L

  private const val KEY_HAWL_REMINDER_ENABLED = "hawl_reminder_enabled"
  private const val KEY_HAWL_START_EPOCH_MILLIS = "hawl_start_epoch_millis"

  data class HawlProgress(
    val daysElapsed: Int,
    val daysRemaining: Int,
    val isDue: Boolean,
    val lunarYearDays: Int = LUNAR_YEAR_DAYS,
  )

  private fun prefs(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun isHawlReminderEnabled(context: Context): Boolean =
    prefs(context).getBoolean(KEY_HAWL_REMINDER_ENABLED, false)

  fun setHawlReminderEnabled(context: Context, enabled: Boolean) {
    prefs(context).edit().putBoolean(KEY_HAWL_REMINDER_ENABLED, enabled).apply()
  }

  fun getHawlStartEpochMillis(context: Context): Long? {
    val sharedPrefs = prefs(context)
    if (!sharedPrefs.contains(KEY_HAWL_START_EPOCH_MILLIS)) return null
    return sharedPrefs.getLong(KEY_HAWL_START_EPOCH_MILLIS, 0L)
  }

  fun setHawlStartEpochMillis(context: Context, millis: Long) {
    prefs(context).edit().putLong(KEY_HAWL_START_EPOCH_MILLIS, millis).apply()
  }

  fun clearHawlStartEpochMillis(context: Context) {
    prefs(context).edit().remove(KEY_HAWL_START_EPOCH_MILLIS).apply()
  }

  fun computeHawlProgress(
    startMillis: Long,
    nowMillis: Long,
  ): HawlProgress {
    val elapsedMillis = (nowMillis - startMillis).coerceAtLeast(0L)
    val daysElapsed = (elapsedMillis / MILLIS_PER_DAY).toInt()
    val daysRemaining = (LUNAR_YEAR_DAYS - daysElapsed).coerceAtLeast(0)
    return HawlProgress(
      daysElapsed = daysElapsed,
      daysRemaining = daysRemaining,
      isDue = daysElapsed >= LUNAR_YEAR_DAYS,
      lunarYearDays = LUNAR_YEAR_DAYS,
    )
  }
}
