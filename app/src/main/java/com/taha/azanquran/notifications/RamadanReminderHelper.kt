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
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.prayer.RamadanImsakiyahCalculator
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * Schedules and dispatches seasonal Ramadan reminders:
 * 1. Musaharati (pre-Fajr Suhoor wake-up reminder) during Ramadan (or Preview mode).
 * 2. Laylat al-Qadr odd-night reminders (nights 21, 23, 25, 27, 29 — opt-in, strictly once per night).
 */
object RamadanReminderHelper {

  const val ACTION_MUSAHARATI_ALERT = "com.taha.azanquran.action.MUSAHARATI_ALERT"
  const val ACTION_LAYLAT_AL_QADR_ALERT = "com.taha.azanquran.action.LAYLAT_AL_QADR_ALERT"
  const val EXTRA_ODD_NIGHT = "extra_odd_night"

  val ODD_NIGHTS: List<Int> = listOf(21, 23, 25, 27, 29)

  private const val REQ_CODE_MUSAHARATI = 4009
  private const val REQ_CODE_LAYLAT_AL_QADR = 4010
  private const val REQ_CODE_OPEN_APP_MUSAHARATI = 4409
  private const val REQ_CODE_OPEN_APP_LAYLAT = 4410

  const val NOTIFICATION_ID_MUSAHARATI = 4409
  const val NOTIFICATION_ID_LAYLAT_AL_QADR = 4410
  const val PREFS_NAME = "taha_ramadan_reminders_prefs"

  private const val MINUTE_MILLIS = 60_000L

  fun scheduleRamadanReminders(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val appCtx = context.applicationContext
    val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val tz = resolveTimeZone(settings.activeCity.timeZoneId)
    val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val hijriToday = HijriDateConverter.gregorianToHijri(
      year = nowCal.get(Calendar.YEAR),
      month = nowCal.get(Calendar.MONTH) + 1,
      day = nowCal.get(Calendar.DAY_OF_MONTH),
      dayAdjustment = settings.hijriDayAdjustment,
    )

    // 1. Musaharati (pre-Fajr Suhoor alert)
    val shouldScheduleMusaharati = settings.ramadanMusaharatiEnabled &&
      (hijriToday.month == RamadanImsakiyahCalculator.RAMADAN_HIJRI_MONTH || settings.ramadanPreviewModeEnabled)
    if (shouldScheduleMusaharati) {
      val minutesBeforeFajr = settings.ramadanMusaharatiMinutesBeforeFajr.coerceIn(15, 120)
      val offsetMillis = minutesBeforeFajr * MINUTE_MILLIS
      val todaySchedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(nowMillis))
      val todayFajr = todaySchedule.entries.firstOrNull { it.prayer == PrayerName.FAJR }
      val todayTrigger = todayFajr?.let { it.epochMillis - offsetMillis }
      val triggerAt = if (todayTrigger != null && todayTrigger > nowMillis) {
        todayTrigger
      } else {
        val tomorrowCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowSchedule = PrayerTimesCalculator.calculateDailySchedule(settings, tomorrowCal.time)
        val tomorrowFajr = tomorrowSchedule.entries.firstOrNull { it.prayer == PrayerName.FAJR }
        tomorrowFajr?.let { it.epochMillis - offsetMillis }
      }
      if (triggerAt != null && triggerAt > nowMillis) {
        val intent = Intent(appCtx, AzanAlarmReceiver::class.java).apply {
          action = ACTION_MUSAHARATI_ALERT
        }
        val pending = PendingIntent.getBroadcast(
          appCtx,
          REQ_CODE_MUSAHARATI,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleExactOrIdleAlarm(alarmManager, triggerAt, pending)
      } else {
        cancelAlarm(appCtx, alarmManager, REQ_CODE_MUSAHARATI, ACTION_MUSAHARATI_ALERT)
      }
    } else {
      cancelAlarm(appCtx, alarmManager, REQ_CODE_MUSAHARATI, ACTION_MUSAHARATI_ALERT)
    }

    // 2. Laylat al-Qadr odd-night reminders (Maghrib of 20th -> Night 21, ..., Maghrib of 28th -> Night 29)
    if (settings.ramadanLaylatAlQadrEnabled) {
      val nextOddNight = findNextOddNightTrigger(
        settings = settings,
        currentHijriYear = hijriToday.year,
        nowMillis = nowMillis,
      )
      if (nextOddNight != null) {
        val (oddNight, triggerAt) = nextOddNight
        val intent = Intent(appCtx, AzanAlarmReceiver::class.java).apply {
          action = ACTION_LAYLAT_AL_QADR_ALERT
          putExtra(EXTRA_ODD_NIGHT, oddNight)
        }
        val pending = PendingIntent.getBroadcast(
          appCtx,
          REQ_CODE_LAYLAT_AL_QADR,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleExactOrIdleAlarm(alarmManager, triggerAt, pending)
      } else {
        cancelAlarm(appCtx, alarmManager, REQ_CODE_LAYLAT_AL_QADR, ACTION_LAYLAT_AL_QADR_ALERT)
      }
    } else {
      cancelAlarm(appCtx, alarmManager, REQ_CODE_LAYLAT_AL_QADR, ACTION_LAYLAT_AL_QADR_ALERT)
    }
  }

  fun cancelRamadanReminders(context: Context) {
    val appCtx = context.applicationContext
    val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    cancelAlarm(appCtx, alarmManager, REQ_CODE_MUSAHARATI, ACTION_MUSAHARATI_ALERT)
    cancelAlarm(appCtx, alarmManager, REQ_CODE_LAYLAT_AL_QADR, ACTION_LAYLAT_AL_QADR_ALERT)
  }

  fun onMusaharatiFired(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val appCtx = context.applicationContext
    if (!settings.ramadanMusaharatiEnabled) return false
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

    val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
    val minsBefore = settings.ramadanMusaharatiMinutesBeforeFajr.coerceIn(15, 120)
    val title = if (isAr) {
      "تنبيه المسحّراتي — وقت السحور"
    } else {
      "Musaharati — Suhoor Time"
    }
    val body = if (isAr) {
      "تسحّروا فإن في السحور بركة • قبل أذان الفجر بـ $minsBefore دقيقة."
    } else {
      "Have Suhoor, for there is blessing in Suhoor • $minsBefore min before Fajr."
    }

    val openIntent = Intent(appCtx, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      appCtx,
      REQ_CODE_OPEN_APP_MUSAHARATI,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(appCtx, AzanNotificationHelper.CHANNEL_SPIRITUAL)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    return runCatching {
      nm.notify(NOTIFICATION_ID_MUSAHARATI, notification)
      true
    }.getOrDefault(false)
  }

  fun onLaylatAlQadrFired(
    context: Context,
    settings: UserAppSettings,
    oddNight: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val appCtx = context.applicationContext
    if (!settings.ramadanLaylatAlQadrEnabled) return false
    if (oddNight !in ODD_NIGHTS) return false

    val tz = resolveTimeZone(settings.activeCity.timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val hijri = HijriDateConverter.gregorianToHijri(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
      dayAdjustment = settings.hijriDayAdjustment,
    )
    val dedupKey = "${hijri.year}_$oddNight"
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (prefs.getBoolean(dedupKey, false)) {
      return false
    }

    if (!canPostNotifications(appCtx)) return false
    AzanNotificationHelper.ensureChannels(appCtx)
    val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      ?: return false

    val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
    val title = if (isAr) {
      "ليلة $oddNight من رمضان — تحرّ ليلة القدر"
    } else {
      "Night $oddNight of Ramadan — Seek Laylat al-Qadr"
    }
    val body = if (isAr) {
      "اللهم إنك عفو تحب العفو فاعف عني • اغتنم هذه الليلة الوترية المباركة بالقيام والدعاء."
    } else {
      "O Allah, You are Forgiving and love forgiveness, so forgive me • Make the most of this blessed odd night."
    }

    val openIntent = Intent(appCtx, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      appCtx,
      REQ_CODE_OPEN_APP_LAYLAT,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(appCtx, AzanNotificationHelper.CHANNEL_SPIRITUAL)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    val posted = runCatching {
      nm.notify(NOTIFICATION_ID_LAYLAT_AL_QADR, notification)
      true
    }.getOrDefault(false)

    if (posted) {
      prefs.edit().putBoolean(dedupKey, true).apply()
    }
    return posted
  }

  internal fun findNextOddNightTrigger(
    settings: UserAppSettings,
    currentHijriYear: Int,
    nowMillis: Long,
  ): Pair<Int, Long>? {
    for (yearOffset in 0..1) {
      val hijriYear = currentHijriYear + yearOffset
      for (oddNight in ODD_NIGHTS) {
        val eveDay = oddNight - 1
        val greg = HijriDateConverter.hijriToGregorian(
          year = hijriYear,
          month = RamadanImsakiyahCalculator.RAMADAN_HIJRI_MONTH,
          day = eveDay,
          dayAdjustment = settings.hijriDayAdjustment,
        )
        val daySchedule = PrayerTimesCalculator.calculateDay(
          year = greg.year,
          month = greg.month,
          day = greg.day,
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
        )
        val maghrib = daySchedule.entries.firstOrNull { it.prayer == PrayerName.MAGHRIB } ?: continue
        if (maghrib.epochMillis > nowMillis) {
          return oddNight to maghrib.epochMillis
        }
      }
    }
    return null
  }

  private fun scheduleExactOrIdleAlarm(
    alarmManager: AlarmManager,
    triggerAtMillis: Long,
    pending: PendingIntent,
  ) {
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

  private fun cancelAlarm(
    context: Context,
    alarmManager: AlarmManager,
    requestCode: Int,
    action: String,
  ) {
    val pending = PendingIntent.getBroadcast(
      context,
      requestCode,
      Intent(context, AzanAlarmReceiver::class.java).apply {
        this.action = action
      },
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pending != null) {
      alarmManager.cancel(pending)
      pending.cancel()
    }
  }

  private fun resolveTimeZone(timeZoneId: String): TimeZone =
    runCatching { TimeZone.getTimeZone(timeZoneId) }.getOrDefault(TimeZone.getDefault())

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
