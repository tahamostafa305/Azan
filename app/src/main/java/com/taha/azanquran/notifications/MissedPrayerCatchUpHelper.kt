package com.taha.azanquran.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Detects today's enabled Fard prayers whose Adhan notification was missed (at least 15 minutes
 * elapsed with no recorded AT_PRAYER dedup entry) and posts at most one non-intrusive summary
 * catch-up notification per day while respecting quiet mode and sleep DND.
 */
object MissedPrayerCatchUpHelper {

  internal const val PREFS_NAME = "taha_missed_prayer_catchup_prefs"
  internal const val KEY_LAST_CATCHUP_DATE = "last_catchup_date"
  internal const val KEY_APP_FIRST_SEEN_MILLIS = "app_first_seen_millis"
  private const val PREFS_NOTIFICATION_DEDUP = "taha_notification_dedup_prefs"
  internal const val NOTIFICATION_ID_CATCHUP = 4195
  private const val REQUEST_CODE_OPEN_APP = 4196
  internal const val MISSED_GRACE_MILLIS = 15L * 60_000L

  private val FARD_PRAYERS = listOf(
    PrayerName.FAJR,
    PrayerName.DHUHR,
    PrayerName.ASR,
    PrayerName.MAGHRIB,
    PrayerName.ISHA,
  )

  /**
   * Pure helper that filters today's 5 Fard prayers to those that are enabled, non-silent,
   * at least 15 minutes past on the same local day, and not yet recorded as shown.
   */
  fun findMissedEnabledPrayers(
    entries: List<PrayerTimeEntry>,
    configs: Map<PrayerName, PrayerReminderConfig>,
    timeZone: TimeZone,
    nowMillis: Long,
    minPrayerEpochMillis: Long = 0L,
    wasPrayerShown: (PrayerName, Long) -> Boolean,
  ): List<PrayerName> {
    val todayDateKey = formatDateKey(nowMillis, timeZone)
    val cutoffMillis = nowMillis - MISSED_GRACE_MILLIS
    val entryByPrayer = entries.associateBy { it.prayer }

    return FARD_PRAYERS.filter { prayer ->
      val entry = entryByPrayer[prayer] ?: return@filter false
      if (minPrayerEpochMillis > 0L && entry.epochMillis < minPrayerEpochMillis) return@filter false
      val cfg = configs[prayer] ?: PrayerReminderConfig(prayer)
      if (!cfg.enabled || cfg.alertMode == AlertMode.SILENT) return@filter false

      val prayerTimeMillis = entry.epochMillis - (cfg.offsetMinutes * 60_000L)
      if (prayerTimeMillis > cutoffMillis) return@filter false
      if (formatDateKey(prayerTimeMillis, timeZone) != todayDateKey) return@filter false

      !wasPrayerShown(prayer, prayerTimeMillis)
    }
  }

  /**
   * Resolves today's Fard prayer schedule and checks `taha_notification_dedup_prefs` to find
   * missed enabled prayers.
   */
  fun findMissedEnabledPrayers(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<PrayerName> {
    if (!settings.onboardingCompleted || settings.prayerExemptionPauseEnabled) {
      return emptyList()
    }
    val appCtx = context.applicationContext
    val minPrayerEpochMillis = resolveInstallOrFirstSeenMillis(appCtx, nowMillis)
    val tz = resolveTimeZone(settings.activeCity.timeZoneId)
    val schedule = PrayerTimesCalculator.calculateDailySchedule(
      settings = settings,
      targetDate = Date(nowMillis),
    )
    val dedupPrefs = appCtx.getSharedPreferences(
      PREFS_NOTIFICATION_DEDUP,
      Context.MODE_PRIVATE,
    )
    return findMissedEnabledPrayers(
      entries = schedule.entries,
      configs = settings.reminderConfigs,
      timeZone = tz,
      nowMillis = nowMillis,
      minPrayerEpochMillis = minPrayerEpochMillis,
      wasPrayerShown = { prayer, prayerTimeMillis ->
        val dedupKey = AzanNotificationHelper.buildPrayerDedupKey(
          prayerName = prayer.name,
          stage = PrayerAlertStage.AT_PRAYER.name,
          dateMillis = prayerTimeMillis,
          timeZone = tz,
        )
        dedupPrefs.getLong(dedupKey, 0L) > 0L
      },
    )
  }

  /**
   * Checks whether any enabled Fard prayers were missed today and posts ONE summary catch-up
   * notification (at most once per local day), respecting Auto-Silent quiet mode and Sleep DND.
   *
   * @return `true` if a catch-up notification was posted, `false` otherwise.
   */
  fun checkAndNotifyIfNeeded(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!settings.onboardingCompleted || settings.prayerExemptionPauseEnabled) {
      return false
    }
    val appCtx = context.applicationContext
    val tz = resolveTimeZone(settings.activeCity.timeZoneId)
    val todayDateKey = formatDateKey(nowMillis, tz)

    val catchUpPrefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (catchUpPrefs.getString(KEY_LAST_CATCHUP_DATE, null) == todayDateKey) {
      return false
    }

    // Respect active Auto-Silent / Mosque Quiet mode
    if (AutoSilentDndManager.isAutoSilentCurrentlyActive(appCtx)) {
      return false
    }

    // Respect Sleep DND window
    if (isInSleepDndWindow(settings, tz, nowMillis)) {
      return false
    }

    if (!canPostNotifications(appCtx)) {
      return false
    }

    val missedPrayers = findMissedEnabledPrayers(appCtx, settings, nowMillis)
    if (missedPrayers.isEmpty()) {
      return false
    }

    val isArabic = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
    val strings = stringsFor(settings.language)
    val separator = if (isArabic) "، " else ", "
    val prayerNamesText = missedPrayers.joinToString(separator) { strings.prayerLabel(it) }

    val title = if (isArabic) {
      "فاتك أذان $prayerNamesText"
    } else {
      "Missed Adhan: $prayerNamesText"
    }
    val body = if (isArabic) {
      "لم يصل تنبيه الأذان في وقته. يمكنك مراجعة «فحص الأذان» في الإعدادات لتحسين الوصول."
    } else {
      "Adhan alert did not arrive on time. Open Azan Self-Check in Settings to improve reliability."
    }

    return runCatching {
      AzanNotificationHelper.ensureChannels(appCtx)
      val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return@runCatching false

      val openIntent = Intent(appCtx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(
          AzanNotificationHelper.EXTRA_NAV_DESTINATION,
          AzanNotificationHelper.NAV_DESTINATION_OPTIMIZATION_GUIDE,
        )
      }
      val openPendingIntent = PendingIntent.getActivity(
        appCtx,
        REQUEST_CODE_OPEN_APP,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val notification = NotificationCompat.Builder(appCtx, AzanNotificationHelper.CHANNEL_VIBRATE)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(openPendingIntent)
        .build()

      nm.notify(NOTIFICATION_ID_CATCHUP, notification)
      catchUpPrefs.edit {
        putString(KEY_LAST_CATCHUP_DATE, todayDateKey)
      }
      true
    }.getOrDefault(false)
  }

  internal fun isInSleepDndWindow(
    settings: UserAppSettings,
    timeZone: TimeZone,
    nowMillis: Long,
  ): Boolean {
    if (!settings.periodicReminderSleepDndEnabled) return false
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
    val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return PeriodicReminderScheduleWindow.isMinuteInRange(
      minuteOfDay = nowMin,
      startMinute = settings.periodicReminderSleepStartMinutes,
      endMinute = settings.periodicReminderSleepEndMinutes,
    )
  }

  internal fun resolveInstallOrFirstSeenMillis(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    val appCtx = context.applicationContext
    val catchUpPrefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    var firstSeen = catchUpPrefs.getLong(KEY_APP_FIRST_SEEN_MILLIS, 0L)
    if (firstSeen <= 0L) {
      firstSeen = nowMillis
      catchUpPrefs.edit {
        putLong(KEY_APP_FIRST_SEEN_MILLIS, firstSeen)
      }
    }
    val firstInstallTime = runCatching {
      val pm = appCtx.packageManager
      val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(appCtx.packageName, PackageManager.PackageInfoFlags.of(0))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(appCtx.packageName, 0)
      }
      pkgInfo.firstInstallTime
    }.getOrDefault(0L)

    return when {
      firstInstallTime > 0L && firstSeen > 0L -> minOf(firstInstallTime, firstSeen)
      firstInstallTime > 0L -> firstInstallTime
      else -> firstSeen
    }
  }

  internal fun setFirstSeenMillisForTests(context: Context, millis: Long) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putLong(KEY_APP_FIRST_SEEN_MILLIS, millis)
      }
  }

  internal fun clearStateForTests(context: Context) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        clear()
      }
  }

  private fun canPostNotifications(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    return runCatching {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }.getOrDefault(true)
  }

  private fun resolveTimeZone(timeZoneId: String): TimeZone =
    timeZoneId.takeIf { it.isNotBlank() }?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault()

  private fun formatDateKey(epochMillis: Long, timeZone: TimeZone): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      this.timeZone = timeZone
    }.format(Date(epochMillis))
}
