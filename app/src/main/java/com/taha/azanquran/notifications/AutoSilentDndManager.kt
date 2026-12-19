package com.taha.azanquran.notifications

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.taha.azanquran.R
import com.taha.azanquran.domain.prayer.IqamaMode
import com.taha.azanquran.domain.prayer.PrayerIqamaConfig
import com.taha.azanquran.domain.prayer.effectiveDisplayTimeZone
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class AutoSilentActivationOutcome {
  ACTIVATED_VIBRATE,
  ACTIVATED_DND_SILENT,
  ALREADY_ACTIVE,
  PERMISSION_REQUIRED,
  UNAVAILABLE,
}

enum class MosqueQuietToggleResult {
  ACTIVATED_VIBRATE,
  ACTIVATED_DND_SILENT,
  RESTORED_NORMAL,
  PERMISSION_REQUIRED,
  UNAVAILABLE,
}

data class MosqueQuietStatus(
  val isActive: Boolean = false,
  val remainingMinutes: Int = 0,
  val restoreAtMillis: Long = 0L,
)

/**
 * Manages Auto-Silent / DND Mode during prayer:
 * 1. Checks & requests Notification Policy Access (DND permission) via Settings.
 * 2. Saves previous ringer mode & DND interruption filter before muting/vibrating.
 * 3. Schedules automatic restoration after configurable duration (15-30 minutes).
 */
object AutoSilentDndManager {

  private const val PREFS_NAME = "noor_azan_auto_silent_prefs"
  private const val KEY_ACTIVE = "auto_silent_active"
  private const val KEY_PREV_RINGER_MODE = "prev_ringer_mode"
  private const val KEY_PREV_FILTER = "prev_interruption_filter"
  private const val KEY_RESTORE_AT_MILLIS = "restore_at_millis"
  private const val KEY_START_AT_IQAMA = "auto_silent_start_at_iqama"

  const val WORK_NAME_RESTORE_RINGER = "noor_azan_restore_ringer_work"
  const val TAG_RESTORE_RINGER = "noor_azan_restore_ringer"
  const val CHANNEL_SILENT = "noor_azan_silent"
  const val NOTIFICATION_ID_RINGER_RESTORED = 4105
  private const val REQUEST_CODE_RESTORE_ALARM = 4100

  fun hasNotificationPolicyAccess(context: Context): Boolean {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
    return runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)
  }

  fun buildDndPolicySettingsCandidateIntents(context: Context): List<Intent> {
    val addNewTask = context !is Activity
    fun Intent.withSafeFlags(): Intent = apply {
      if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return listOf(
      Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).withSafeFlags(),
      Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:${context.packageName}".toUri(),
      ).withSafeFlags(),
      Intent(Settings.ACTION_SETTINGS).withSafeFlags(),
    )
  }

  fun openDndPolicySettings(context: Context): Boolean {
    val pm = context.packageManager
    for (intent in buildDndPolicySettingsCandidateIntents(context)) {
      val canResolve = runCatching { intent.resolveActivity(pm) != null }.getOrDefault(false)
      if (canResolve) {
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (launched) return true
      }
    }
    return false
  }

  fun isAutoSilentCurrentlyActive(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_ACTIVE, false)

  fun getRestoreAtMillis(context: Context): Long =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getLong(KEY_RESTORE_AT_MILLIS, 0L)

  fun isStartAtIqamaEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_START_AT_IQAMA, false)

  fun setStartAtIqamaEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putBoolean(KEY_START_AT_IQAMA, enabled)
      }
  }

  /**
   * Computes when Auto-Silent should start: [prayerEpochMillis] when [startAtIqama] is false
   * or [iqamaConfig] is null/OFF, or the configured Iqama timestamp when [startAtIqama] is true.
   */
  fun computeAutoSilentStartMillis(
    prayerEpochMillis: Long,
    iqamaConfig: PrayerIqamaConfig?,
    startAtIqama: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
    isSummerTimeActive: Boolean = false,
  ): Long {
    if (!startAtIqama || iqamaConfig == null) return prayerEpochMillis
    val safe = iqamaConfig.sanitized()
    return when (safe.mode) {
      IqamaMode.OFF -> prayerEpochMillis
      IqamaMode.AFTER_AZAN -> prayerEpochMillis + safe.offsetMinutes * 60_000L
      IqamaMode.FIXED_TIME -> {
        val displayTz = effectiveDisplayTimeZone(timeZone, isSummerTimeActive, prayerEpochMillis)
        Calendar.getInstance(displayTz).apply {
          timeInMillis = prayerEpochMillis
          set(Calendar.HOUR_OF_DAY, safe.fixedHour)
          set(Calendar.MINUTE, safe.fixedMinute)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }.timeInMillis
      }
    }
  }

  fun getRemainingMinutes(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ): Int {
    if (!isAutoSilentCurrentlyActive(context)) return 0
    val restoreAt = getRestoreAtMillis(context)
    if (restoreAt <= nowMillis) return 0
    val diff = restoreAt - nowMillis
    return ((diff + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
  }

  fun getMosqueQuietStatus(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ): MosqueQuietStatus {
    val active = isAutoSilentCurrentlyActive(context)
    val restoreAt = getRestoreAtMillis(context)
    if (active && restoreAt > 0L && nowMillis >= restoreAt) {
      restorePreviousRingerMode(context)
      return MosqueQuietStatus(isActive = false, remainingMinutes = 0, restoreAtMillis = 0L)
    }
    val remaining = if (active) getRemainingMinutes(context, nowMillis) else 0
    return MosqueQuietStatus(
      isActive = active,
      remainingMinutes = remaining,
      restoreAtMillis = if (active) restoreAt else 0L,
    )
  }

  fun toggleMosqueQuietMode(
    context: Context,
    durationMinutes: Int = 30,
    nowMillis: Long = System.currentTimeMillis(),
  ): MosqueQuietToggleResult {
    val status = getMosqueQuietStatus(context, nowMillis)
    if (status.isActive) {
      restorePreviousRingerMode(context)
      return MosqueQuietToggleResult.RESTORED_NORMAL
    }
    val preferDnd = hasNotificationPolicyAccess(context)
    return when (
      activatePrayerSilentMode(
        context = context,
        durationMinutes = durationMinutes.coerceIn(15, 30),
        preferDndSilent = preferDnd,
        nowMillis = nowMillis,
      )
    ) {
      AutoSilentActivationOutcome.ACTIVATED_DND_SILENT,
      AutoSilentActivationOutcome.ALREADY_ACTIVE ->
        if (preferDnd) MosqueQuietToggleResult.ACTIVATED_DND_SILENT else MosqueQuietToggleResult.ACTIVATED_VIBRATE
      AutoSilentActivationOutcome.ACTIVATED_VIBRATE -> MosqueQuietToggleResult.ACTIVATED_VIBRATE
      AutoSilentActivationOutcome.PERMISSION_REQUIRED -> MosqueQuietToggleResult.PERMISSION_REQUIRED
      AutoSilentActivationOutcome.UNAVAILABLE -> MosqueQuietToggleResult.UNAVAILABLE
    }
  }

  fun activatePrayerSilentMode(
    context: Context,
    durationMinutes: Int,
    preferDndSilent: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
  ): AutoSilentActivationOutcome {
    val safeDuration = durationMinutes.coerceIn(15, 30)
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
      ?: return AutoSilentActivationOutcome.UNAVAILABLE
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val hasPolicyAccess = hasNotificationPolicyAccess(context)
    if (preferDndSilent && !hasPolicyAccess) {
      return AutoSilentActivationOutcome.PERMISSION_REQUIRED
    }

    val alreadyActive = prefs.getBoolean(KEY_ACTIVE, false)
    val prevRinger = if (!alreadyActive) {
      runCatching { audioManager.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
    } else {
      prefs.getInt(KEY_PREV_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)
    }
    val prevFilter = if (!alreadyActive) {
      runCatching {
        notificationManager?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
      }.getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
    } else {
      prefs.getInt(KEY_PREV_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
    }

    val appliedOutcome: AutoSilentActivationOutcome? = if (hasPolicyAccess) {
      val targetRinger = if (preferDndSilent) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_VIBRATE
      val applied = runCatching {
        audioManager.ringerMode = targetRinger
        if (preferDndSilent && notificationManager != null) {
          notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
      }.isSuccess
      if (applied) {
        if (preferDndSilent) AutoSilentActivationOutcome.ACTIVATED_DND_SILENT
        else AutoSilentActivationOutcome.ACTIVATED_VIBRATE
      } else {
        null
      }
    } else {
      val appliedVibrate = runCatching {
        audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
      }.isSuccess
      if (appliedVibrate) {
        AutoSilentActivationOutcome.ACTIVATED_VIBRATE
      } else {
        null
      }
    }

    if (appliedOutcome == null) {
      if (!alreadyActive) {
        prefs.edit {
          putBoolean(KEY_ACTIVE, false)
          remove(KEY_PREV_RINGER_MODE)
          remove(KEY_PREV_FILTER)
          remove(KEY_RESTORE_AT_MILLIS)
        }
      }
      return AutoSilentActivationOutcome.PERMISSION_REQUIRED
    }

    val restoreAtMillis = nowMillis + safeDuration * 60_000L
    if (!alreadyActive) {
      prefs.edit {
        putBoolean(KEY_ACTIVE, true)
        putInt(KEY_PREV_RINGER_MODE, prevRinger)
        putInt(KEY_PREV_FILTER, prevFilter)
        putLong(KEY_RESTORE_AT_MILLIS, restoreAtMillis)
      }
    } else {
      prefs.edit {
        putBoolean(KEY_ACTIVE, true)
        putLong(KEY_RESTORE_AT_MILLIS, restoreAtMillis)
      }
    }

    scheduleRestore(context, safeDuration, nowMillis)
    return if (alreadyActive) AutoSilentActivationOutcome.ALREADY_ACTIVE else appliedOutcome
  }

  fun restorePreviousRingerMode(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KEY_ACTIVE, false)) {
      cancelScheduledRestore(context)
      return false
    }

    val prevRinger = prefs.getInt(KEY_PREV_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)
    val prevFilter = prefs.getInt(KEY_PREV_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)

    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    val restored = runCatching {
      if (hasNotificationPolicyAccess(context) && notificationManager != null) {
        notificationManager.setInterruptionFilter(prevFilter)
      }
      if (audioManager != null) {
        audioManager.ringerMode = prevRinger
      }
    }.isSuccess

    prefs.edit {
      putBoolean(KEY_ACTIVE, false)
      remove(KEY_PREV_RINGER_MODE)
      remove(KEY_PREV_FILTER)
      remove(KEY_RESTORE_AT_MILLIS)
    }

    cancelScheduledRestore(context)
    if (restored) {
      postRingerRestoredNotification(context)
    }
    return restored
  }

  private fun postRingerRestoredNotification(context: Context) {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
      }
      AzanNotificationHelper.ensureChannels(context)
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val langCode = Locale.getDefault().language
      val isAr = langCode.equals("ar", ignoreCase = true) || langCode.equals("ur", ignoreCase = true)
      val title = if (isAr) {
        "تم إعادة الرنين تلقائياً بعد الصلاة"
      } else {
        "Ringer automatically restored after prayer"
      }
      val body = if (isAr) {
        "عاد هاتفك إلى وضع الرنين السابق بنجاح."
      } else {
        "Your phone's previous ringer mode has been restored."
      }
      val notification = NotificationCompat.Builder(context, CHANNEL_SILENT)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setSilent(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setAutoCancel(true)
        .build()
      nm.notify(NOTIFICATION_ID_RINGER_RESTORED, notification)
    }
  }

  private fun scheduleRestore(
    context: Context,
    durationMinutes: Int,
    nowMillis: Long,
  ) {
    val delayMillis = durationMinutes.coerceIn(15, 30) * 60_000L

    runCatching {
      val workManager = WorkManager.getInstance(context)
      val request = OneTimeWorkRequestBuilder<RestoreRingerWorker>()
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        .addTag(TAG_RESTORE_RINGER)
        .build()
      workManager.enqueueUniqueWork(
        WORK_NAME_RESTORE_RINGER,
        ExistingWorkPolicy.REPLACE,
        request,
      )
    }

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pending = restorePendingIntent(context)
    val triggerAt = nowMillis + delayMillis
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
      } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
      }
    }.onFailure {
      runCatching {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
      }
    }
  }

  fun cancelScheduledRestore(context: Context) {
    runCatching {
      WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME_RESTORE_RINGER)
    }
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pending = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_RESTORE_ALARM,
      Intent(context, AzanAlarmReceiver::class.java).apply {
        action = AzanAlarmReceiver.ACTION_RESTORE_RINGER
      },
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pending != null) {
      alarmManager.cancel(pending)
      pending.cancel()
    }
  }

  private fun restorePendingIntent(context: Context): PendingIntent =
    PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_RESTORE_ALARM,
      Intent(context, AzanAlarmReceiver::class.java).apply {
        action = AzanAlarmReceiver.ACTION_RESTORE_RINGER
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class RestoreRingerWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    AutoSilentDndManager.restorePreviousRingerMode(applicationContext)
    return Result.success()
  }
}
