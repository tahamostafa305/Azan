package com.taha.azanquran.notifications

import android.Manifest
import android.app.NotificationChannel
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
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.IqamaScheduleCalculator
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * WorkManager-only pre-Iqama light reminder worker (5 minutes before each configured Iqama).
 * Uses its own silent LOW-importance notification channel completely independent of Azan channels
 * and strictly avoids AlarmManager or Azan scheduling.
 */
class IqamaReminderWorker(
  context: Context,
  params: WorkerParameters,
) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
    val appCtx = applicationContext
    var shouldChainNext = false
    var effectiveNowMillis = System.currentTimeMillis()
    var firedIqamaMillis = -1L
    var effectiveRawPrefs: String? = null
    var effectivePrefs: IqamaPreferences? = null
    var loadedSettings: UserAppSettings? = null

    runCatching {
      val settings = SettingsRepository(appCtx).settingsFlow.first()
      loadedSettings = settings

      val rawPrefs = readStoredPrefsRaw(appCtx) ?: inputData.getString(KEY_PREFS_RAW)
      val iqamaPrefs = if (rawPrefs != null) {
        IqamaPreferences.fromStorageString(rawPrefs)
      } else {
        settings.iqamaPreferences
      }
      if (!iqamaPrefs.notifyBefore5MinEnabled || !iqamaPrefs.hasAnyEnabled()) {
        runCatching { WorkManager.getInstance(appCtx).cancelUniqueWork(UNIQUE_WORK_NAME) }
        return Result.success()
      }

      effectivePrefs = iqamaPrefs
      effectiveRawPrefs = iqamaPrefs.toStorageString()
      shouldChainNext = true

      val tz = resolveTimeZone(settings.activeCity.timeZoneId)
      effectiveNowMillis = inputData.getLong(KEY_NOW_MILLIS, -1L).takeIf { it > 0L }
        ?: System.currentTimeMillis()
      firedIqamaMillis = inputData.getLong(KEY_IQAMA_TIME_MILLIS, -1L)

      // لا تعرض تذكير الإقامة لو وقت الإقامة عدّى (الجهاز كان مقفول أو التنفيذ اتأخر)
      if (firedIqamaMillis > 0L && effectiveNowMillis >= firedIqamaMillis) {
        return@runCatching
      }

      // Respect Auto-Silent / Mosque Quiet Mode
      if (AutoSilentDndManager.isAutoSilentCurrentlyActive(appCtx)) {
        return@runCatching
      }

      // Respect Sleep DND window
      if (MissedPrayerCatchUpHelper.isInSleepDndWindow(settings, tz, effectiveNowMillis)) {
        return@runCatching
      }

      if (!canPostNotifications(appCtx)) {
        return@runCatching
      }

      val prayerNameKey = inputData.getString(KEY_PRAYER_NAME)
      val prayer = IqamaPreferences.FIVE_PRAYERS.firstOrNull {
        it.name.equals(prayerNameKey, ignoreCase = true)
      } ?: return@runCatching

      val isArabic = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
      val strings = stringsFor(settings.language)
      val prayerLabel = strings.prayerLabel(prayer)
      val appName = if (isArabic) "طه أذان" else "Taha Azan"

      val title = if (isArabic) {
        "$appName • تذكير الإقامة"
      } else {
        "$appName • Iqama Reminder"
      }
      val body = if (isArabic) {
        "متبقي 5 دقائق على إقامة صلاة $prayerLabel"
      } else {
        "5 minutes until $prayerLabel Iqama"
      }

      val channelId = ensurePreIqamaChannel(appCtx, isArabic)
      val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return@runCatching

      val openIntent = Intent(appCtx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val openPendingIntent = PendingIntent.getActivity(
        appCtx,
        REQUEST_CODE_OPEN_APP,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val notification = NotificationCompat.Builder(appCtx, channelId)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setSilent(true)
        .setAutoCancel(true)
        .setContentIntent(openPendingIntent)
        .build()

      nm.notify(NOTIFICATION_ID, notification)
    }

    if (shouldChainNext) {
      val remainingRaw = inputData.getString(KEY_REMAINING_TRIGGERS)
        ?: readStoredRemainingTriggersRaw(appCtx)
      val remainingTriggers = deserializeTriggers(remainingRaw)
        .filter { it.iqamaTimeMillis > firedIqamaMillis && it.triggerAtMillis > effectiveNowMillis }
      if (remainingTriggers.isNotEmpty()) {
        enqueueNextTrigger(
          context = appCtx,
          orderedTriggers = remainingTriggers,
          rawPrefs = effectiveRawPrefs ?: "",
          nowMillis = effectiveNowMillis,
        )
      } else {
        val settings = loadedSettings ?: runCatching {
          SettingsRepository(appCtx).settingsFlow.first()
        }.getOrNull()
        val prefs = effectivePrefs ?: settings?.iqamaPreferences
        val tomorrowTriggers = if (
          settings != null &&
          prefs != null &&
          prefs.notifyBefore5MinEnabled &&
          prefs.hasAnyEnabled()
        ) {
          val tz = resolveTimeZone(settings.activeCity.timeZoneId)
          val tomorrowSchedule = computeTomorrowSchedule(settings, tz, effectiveNowMillis)
          buildTriggersForSchedule(
            schedule = tomorrowSchedule,
            prefs = prefs,
            nowMillis = effectiveNowMillis,
            timeZone = tz,
            isSummerTimeActive = settings.isSummerTimeActive,
          )
        } else {
          emptyList()
        }
        enqueueNextTrigger(
          context = appCtx,
          orderedTriggers = tomorrowTriggers,
          rawPrefs = effectiveRawPrefs ?: "",
          nowMillis = effectiveNowMillis,
        )
      }
    }

    return Result.success()
  }

  internal data class ScheduledIqamaTrigger(
    val prayer: PrayerName,
    val iqamaTimeMillis: Long,
    val triggerAtMillis: Long,
  )

  companion object {
    const val UNIQUE_WORK_NAME = "taha_iqama_pre_reminder_work"
    const val CHANNEL_PRE_IQAMA_SILENT = "taha_pre_iqama_silent_v1"
    const val LEAD_MINUTES = 5L
    const val NOTIFICATION_ID = 9415

    const val KEY_PRAYER_NAME = "key_iqama_prayer_name"
    const val KEY_IQAMA_TIME_MILLIS = "key_iqama_time_millis"
    const val KEY_PREFS_RAW = "key_iqama_prefs_raw"
    const val KEY_NOW_MILLIS = "key_iqama_now_millis"
    const val KEY_REMAINING_TRIGGERS = "key_iqama_remaining_triggers"

    private const val PREFS_NAME = "taha_iqama_reminder_prefs"
    private const val KEY_STORED_PREFS_RAW = "iqama_prefs_raw"
    private const val KEY_STORED_REMAINING_RAW = "iqama_remaining_triggers_raw"
    private const val REQUEST_CODE_OPEN_APP = 9416

    private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Creates an independent, silent, LOW-importance channel dedicated exclusively to
     * pre-Iqama reminders. Muting or customizing this channel never affects Azan channels.
     */
    fun ensurePreIqamaChannel(context: Context, isArabic: Boolean = true): String {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm != null && nm.getNotificationChannel(CHANNEL_PRE_IQAMA_SILENT) == null) {
          val name = if (isArabic) "تذكير ما قبل الإقامة" else "Pre-Iqama Reminder"
          val descriptionText = if (isArabic) {
            "إشعار صامت وخفيف قبل موعد الإقامة بـ 5 دقائق ومستقل عن تنبيهات الأذان"
          } else {
            "Silent low-priority reminder 5 minutes before Iqama, independent of Azan alerts"
          }
          val channel = NotificationChannel(
            CHANNEL_PRE_IQAMA_SILENT,
            name,
            NotificationManager.IMPORTANCE_LOW,
          ).apply {
            description = descriptionText
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
          }
          nm.createNotificationChannel(channel)
        }
      }
      return CHANNEL_PRE_IQAMA_SILENT
    }

    suspend fun rescheduleFromStoredSettings(context: Context) {
      rescheduleFromStoredSettings(context, System.currentTimeMillis())
    }

    internal suspend fun rescheduleFromStoredSettings(context: Context, nowMillis: Long) {
      val appCtx = context.applicationContext
      val settings = runCatching {
        SettingsRepository(appCtx).settingsFlow.first()
      }.getOrNull() ?: return
      val tz = resolveTimeZone(settings.activeCity.timeZoneId)
      val todaySchedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(nowMillis))
      val tomorrowSchedule = computeTomorrowSchedule(settings, tz, nowMillis)
      scheduleOrCancel(
        context = appCtx,
        schedule = todaySchedule,
        prefs = settings.iqamaPreferences,
        nowMillis = nowMillis,
        timeZone = tz,
        isSummerTimeActive = settings.isSummerTimeActive,
        tomorrowSchedule = tomorrowSchedule,
        settings = settings,
      )
    }

    fun scheduleOrCancel(
      context: Context,
      schedule: DailyPrayerSchedule?,
      prefs: IqamaPreferences,
      nowMillis: Long = System.currentTimeMillis(),
      timeZone: TimeZone = TimeZone.getDefault(),
      isSummerTimeActive: Boolean = false,
      tomorrowSchedule: DailyPrayerSchedule? = null,
      settings: UserAppSettings? = null,
    ) {
      val appCtx = context.applicationContext
      val rawPrefs = prefs.toStorageString()
      saveStoredPrefsRaw(appCtx, rawPrefs)

      val workManager = runCatching { WorkManager.getInstance(appCtx) }.getOrNull() ?: return

      if (!prefs.notifyBefore5MinEnabled || !prefs.hasAnyEnabled() || schedule == null) {
        saveStoredRemainingTriggersRaw(appCtx, "")
        workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
        return
      }

      val effectiveSummerTime = settings?.isSummerTimeActive ?: isSummerTimeActive
      val upcomingTriggers = buildTriggersForSchedule(
        schedule = schedule,
        prefs = prefs,
        nowMillis = nowMillis,
        timeZone = timeZone,
        isSummerTimeActive = effectiveSummerTime,
      )

      if (upcomingTriggers.isNotEmpty()) {
        enqueueNextTrigger(
          context = appCtx,
          orderedTriggers = upcomingTriggers,
          rawPrefs = rawPrefs,
          nowMillis = nowMillis,
        )
        return
      }

      val resolvedTomorrow = tomorrowSchedule ?: settings?.let {
        computeTomorrowSchedule(it, timeZone, nowMillis)
      }
      if (resolvedTomorrow != null) {
        val tomorrowTriggers = buildTriggersForSchedule(
          schedule = resolvedTomorrow,
          prefs = prefs,
          nowMillis = nowMillis,
          timeZone = timeZone,
          isSummerTimeActive = effectiveSummerTime,
        )
        enqueueNextTrigger(
          context = appCtx,
          orderedTriggers = tomorrowTriggers,
          rawPrefs = rawPrefs,
          nowMillis = nowMillis,
        )
      } else {
        workerScope.launch {
          rescheduleFromStoredSettings(appCtx, nowMillis)
        }
      }
    }

    internal fun buildTriggersForSchedule(
      schedule: DailyPrayerSchedule,
      prefs: IqamaPreferences,
      nowMillis: Long,
      timeZone: TimeZone,
      isSummerTimeActive: Boolean = false,
    ): List<ScheduledIqamaTrigger> {
      val leadMillis = LEAD_MINUTES * 60_000L
      val entryByPrayer = schedule.entries.associateBy { it.prayer }
      return buildList {
        for (prayer in IqamaPreferences.FIVE_PRAYERS) {
          val entry = entryByPrayer[prayer] ?: continue
          val config = prefs.configFor(prayer)
          val iqamaMillis = IqamaScheduleCalculator.computeIqamaTimeMillis(
            entry = entry,
            config = config,
            timeZone = timeZone,
            isSummerTimeActive = isSummerTimeActive,
          ) ?: continue
          val triggerAt = iqamaMillis - leadMillis
          if (triggerAt > nowMillis) {
            add(
              ScheduledIqamaTrigger(
                prayer = prayer,
                iqamaTimeMillis = iqamaMillis,
                triggerAtMillis = triggerAt,
              ),
            )
          }
        }
      }.sortedBy { it.triggerAtMillis }
    }

    private fun computeTomorrowSchedule(
      settings: UserAppSettings,
      timeZone: TimeZone,
      nowMillis: Long,
    ): DailyPrayerSchedule {
      val cal = Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, 1)
      }
      return PrayerTimesCalculator.calculateDailySchedule(settings, cal.time)
    }

    internal fun enqueueNextTrigger(
      context: Context,
      orderedTriggers: List<ScheduledIqamaTrigger>,
      rawPrefs: String,
      nowMillis: Long,
    ) {
      val appCtx = context.applicationContext
      val workManager = runCatching { WorkManager.getInstance(appCtx) }.getOrNull() ?: return
      val next = orderedTriggers.firstOrNull()
      if (next == null) {
        saveStoredRemainingTriggersRaw(appCtx, "")
        workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
        return
      }

      val remainingAfterNext = orderedTriggers.drop(1)
      val remainingSerialized = serializeTriggers(remainingAfterNext)
      saveStoredRemainingTriggersRaw(appCtx, remainingSerialized)

      val delayMillis = (next.triggerAtMillis - nowMillis).coerceAtLeast(1L)
      val request = OneTimeWorkRequestBuilder<IqamaReminderWorker>()
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        .setInputData(
          workDataOf(
            KEY_PRAYER_NAME to next.prayer.name,
            KEY_IQAMA_TIME_MILLIS to next.iqamaTimeMillis,
            KEY_PREFS_RAW to rawPrefs,
            KEY_REMAINING_TRIGGERS to remainingSerialized,
          ),
        )
        .addTag(UNIQUE_WORK_NAME)
        .addTag(prayerTag(next.prayer))
        .build()

      workManager.enqueueUniqueWork(
        UNIQUE_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request,
      )
    }

    internal fun prayerTag(prayer: PrayerName): String = "iqama_prayer_${prayer.name}"

    internal fun serializeTriggers(triggers: List<ScheduledIqamaTrigger>): String =
      triggers.joinToString(";") { "${it.prayer.name}:${it.iqamaTimeMillis}:${it.triggerAtMillis}" }

    internal fun deserializeTriggers(raw: String?): List<ScheduledIqamaTrigger> {
      if (raw.isNullOrBlank()) return emptyList()
      return raw.split(";").mapNotNull { token ->
        val parts = token.split(":")
        if (parts.size != 3) return@mapNotNull null
        val prayer = IqamaPreferences.FIVE_PRAYERS.firstOrNull {
          it.name.equals(parts[0], ignoreCase = true)
        } ?: return@mapNotNull null
        val iqamaMillis = parts[1].toLongOrNull() ?: return@mapNotNull null
        val triggerAt = parts[2].toLongOrNull() ?: return@mapNotNull null
        ScheduledIqamaTrigger(prayer, iqamaMillis, triggerAt)
      }.sortedBy { it.triggerAtMillis }
    }

    internal fun saveStoredPrefsRaw(context: Context, raw: String) {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit {
          putString(KEY_STORED_PREFS_RAW, raw)
        }
    }

    internal fun readStoredPrefsRaw(context: Context): String? =
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_STORED_PREFS_RAW, null)

    private fun saveStoredRemainingTriggersRaw(context: Context, raw: String) {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit {
          putString(KEY_STORED_REMAINING_RAW, raw)
        }
    }

    private fun readStoredRemainingTriggersRaw(context: Context): String? =
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_STORED_REMAINING_RAW, null)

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
  }
}
