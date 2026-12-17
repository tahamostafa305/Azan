package com.taha.azanquran.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.LocalWorshipRepository
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
import com.taha.azanquran.domain.model.AppLanguage
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Schedules and handles the daily evening unlogged-prayer reminder (default 21:00).
 * Only notifies when fewer than 5 fard prayers are logged for today and neither
 * Auto-Silent nor Sleep DND is currently active.
 */
object PrayerTrackerReminderHelper {

  const val ACTION_PRAYER_TRACKER_REMINDER = "com.taha.azanquran.action.PRAYER_TRACKER_REMINDER"
  const val NOTIFICATION_ID_PRAYER_TRACKER_REMINDER = 4310

  private const val REQUEST_CODE_ALARM = 4310
  private const val REQUEST_CODE_OPEN_PROFILE = 4311
  private const val TOTAL_DAILY_FARD = 5

  fun scheduleEveningReminder(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val appCtx = context.applicationContext
    if (!settings.prayerTrackerReminderEnabled || settings.prayerExemptionPauseEnabled) {
      cancelEveningReminder(appCtx)
      return
    }

    val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val triggerAtMillis = computeNextTriggerMillis(
      minutesOfDay = settings.prayerTrackerReminderMinutes,
      timeZone = resolveTimeZone(settings.activeCity.timeZoneId),
      nowMillis = nowMillis,
    )
    val pending = reminderAlarmPendingIntent(appCtx)

    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
      } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
      }
    }.onFailure {
      runCatching {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
      }
    }
  }

  fun cancelEveningReminder(context: Context) {
    val appCtx = context.applicationContext
    val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pending = PendingIntent.getBroadcast(
      appCtx,
      REQUEST_CODE_ALARM,
      Intent(appCtx, AzanAlarmReceiver::class.java).apply {
        action = ACTION_PRAYER_TRACKER_REMINDER
      },
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pending != null) {
      alarmManager.cancel(pending)
      pending.cancel()
    }
  }

  suspend fun onAlarmFired(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val appCtx = context.applicationContext
    val settings = SettingsRepository(appCtx).settingsFlow.first()
    val tz = resolveTimeZone(settings.activeCity.timeZoneId)
    val todayKey = formatDateKey(nowMillis, tz)
    val worshipRepo = LocalWorshipRepository(NoorAzanDatabase.getInstance(appCtx).worshipDao())
    val todayLog = worshipRepo.getWorshipLogForDateOnce(todayKey)
    val completedCount = todayLog?.completedFardCount() ?: 0

    return handleAlarmFired(
      context = appCtx,
      settings = settings,
      completedFardCount = completedCount,
      nowMillis = nowMillis,
    )
  }

  internal fun handleAlarmFired(
    context: Context,
    settings: UserAppSettings,
    completedFardCount: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val appCtx = context.applicationContext
    var posted = false

    try {
      if (!settings.prayerTrackerReminderEnabled) return false
      if (settings.prayerExemptionPauseEnabled) return false
      val done = completedFardCount.coerceIn(0, TOTAL_DAILY_FARD)
      if (done >= TOTAL_DAILY_FARD) return false
      if (AutoSilentDndManager.isAutoSilentCurrentlyActive(appCtx)) return false

      val tz = resolveTimeZone(settings.activeCity.timeZoneId)
      val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
      val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
      if (
        settings.periodicReminderSleepDndEnabled &&
        PeriodicReminderScheduleWindow.isMinuteInRange(
          minuteOfDay = minuteOfDay,
          startMinute = settings.periodicReminderSleepStartMinutes,
          endMinute = settings.periodicReminderSleepEndMinutes,
        )
      ) {
        return false
      }

      if (!canPostNotifications(appCtx)) return false

      AzanNotificationHelper.ensureChannels(appCtx)
      val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return false

      val remaining = TOTAL_DAILY_FARD - done
      val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
      val title = if (isAr) {
        "تذكير متابعة الصلوات"
      } else {
        "Prayer Tracker Reminder"
      }
      val body = if (isAr) {
        "تبقى لك $remaining صلوات لم تُسجَّل اليوم في طه أذان"
      } else {
        "You have $remaining unlogged prayers remaining today in Taha Azan"
      }

      val openProfileIntent = Intent(appCtx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(
          AzanNotificationHelper.EXTRA_NAV_DESTINATION,
          AzanNotificationHelper.NAV_DESTINATION_PROFILE,
        )
      }
      val contentPendingIntent = PendingIntent.getActivity(
        appCtx,
        REQUEST_CODE_OPEN_PROFILE,
        openProfileIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val notification = NotificationCompat.Builder(appCtx, AzanNotificationHelper.CHANNEL_DAILY_INSPIRATION)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

      runCatching {
        nm.notify(NOTIFICATION_ID_PRAYER_TRACKER_REMINDER, notification)
        posted = true
      }
    } finally {
      // Always reschedule tomorrow's reminder afterwards (or cancel if disabled/excused).
      if (settings.prayerTrackerReminderEnabled && !settings.prayerExemptionPauseEnabled) {
        // Advance baseline by 60s so even an early wakeup schedules tomorrow rather than repeating today.
        scheduleEveningReminder(
          context = appCtx,
          settings = settings,
          nowMillis = nowMillis + 60_000L,
        )
      } else {
        cancelEveningReminder(appCtx)
      }
    }

    return posted
  }

  internal fun computeNextTriggerMillis(
    minutesOfDay: Int,
    timeZone: TimeZone,
    nowMillis: Long,
  ): Long {
    val clamped = minutesOfDay.coerceIn(0, 1439)
    val hour = clamped / 60
    val minute = clamped % 60
    val cal = Calendar.getInstance(timeZone).apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMillis) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return cal.timeInMillis
  }

  private fun reminderAlarmPendingIntent(context: Context): PendingIntent =
    PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_ALARM,
      Intent(context, AzanAlarmReceiver::class.java).apply {
        action = ACTION_PRAYER_TRACKER_REMINDER
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

  private fun resolveTimeZone(timeZoneId: String): TimeZone =
    runCatching { TimeZone.getTimeZone(timeZoneId) }.getOrDefault(TimeZone.getDefault())

  internal fun formatDateKey(epochMillis: Long, timeZone: TimeZone): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      this.timeZone = timeZone
    }.format(Date(epochMillis))

  private fun canPostNotifications(context: Context): Boolean {
    val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
    return runtimeGranted && DeviceCompatibilityHelper.areNotificationsEnabled(context)
  }
}
