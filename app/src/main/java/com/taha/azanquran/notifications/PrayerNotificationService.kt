package com.taha.azanquran.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.widget.NoorAzanWidgetProvider
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class PrayerAlertStage {
  PRE_15_MIN,
  AT_PRAYER,
  IQAMAH_15_MIN,
}

class PrayerNotificationWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val rawPrayer = inputData.getString(PrayerNotificationService.KEY_PRAYER_ENUM)
      ?: inputData.getString(PrayerNotificationService.KEY_PRAYER_LABEL)
      ?: return Result.failure()

    val prayer = PrayerName.entries.firstOrNull {
      it.name.equals(rawPrayer, ignoreCase = true) || it.key.equals(rawPrayer, ignoreCase = true)
    }

    val stage = runCatching {
      PrayerAlertStage.valueOf(
        inputData.getString(PrayerNotificationService.KEY_ALERT_STAGE) ?: PrayerAlertStage.AT_PRAYER.name
      )
    }.getOrDefault(PrayerAlertStage.AT_PRAYER)

    val isTest = inputData.getBoolean(PrayerNotificationService.KEY_IS_TEST, false)
    val isSnooze = inputData.getBoolean(PrayerNotificationService.KEY_IS_SNOOZE, false)
    val scheduledTriggerAtMillis = inputData.getLong(PrayerNotificationService.KEY_TRIGGER_AT_MILLIS, 0L)
    val fallbackTime = inputData.getString(PrayerNotificationService.KEY_FORMATTED_TIME).orEmpty()
    val fallbackCity = inputData.getString(PrayerNotificationService.KEY_CITY_NAME).orEmpty()
    val fallbackMode = AlertMode.fromKey(inputData.getString(PrayerNotificationService.KEY_ALERT_MODE))
    val fallbackSound = AdhanSound.fromKey(inputData.getString(PrayerNotificationService.KEY_SOUND))
    val fallbackOffset = inputData.getInt(PrayerNotificationService.KEY_OFFSET_MIN, 0)
    val fallbackStageMinutes = inputData.getInt(
      PrayerNotificationService.KEY_STAGE_MINUTES,
      if (stage == PrayerAlertStage.IQAMAH_15_MIN) {
        PrayerNotificationService.IQAMAH_DELAY_MINUTES
      } else {
        PrayerNotificationService.PRE_REMINDER_MINUTES
      },
    )

    val liveSettings = runCatching {
      SettingsRepository(applicationContext).settingsFlow.first()
    }.getOrNull()

    val liveConfig = prayer?.let { liveSettings?.reminderConfigs?.get(it) }
    if (!isTest && !isSnooze && liveConfig != null && !liveConfig.enabled) {
      return Result.success()
    }
    if (!isTest && stage == PrayerAlertStage.PRE_15_MIN &&
      (liveSettings?.preReminder15mEnabled == false || liveConfig?.preAzanEnabled == false)
    ) {
      return Result.success()
    }
    if (!isTest && stage == PrayerAlertStage.IQAMAH_15_MIN &&
      (liveSettings?.iqamah15mEnabled == false || liveConfig?.iqamaEnabled == false)
    ) {
      return Result.success()
    }

    val resolvedPreMins = if (isTest) {
      fallbackStageMinutes.coerceIn(5, 30)
    } else {
      PrayerNotificationService.resolveEffectivePreMinutes(
        config = liveConfig,
        defaultPreMinutes = liveSettings?.preReminderMinutes ?: fallbackStageMinutes,
      )
    }
    val resolvedIqamahMins = if (isTest) {
      fallbackStageMinutes.coerceIn(5, 30)
    } else {
      PrayerNotificationService.resolveEffectiveIqamahMinutes(
        config = liveConfig,
        defaultIqamahMinutes = liveSettings?.iqamahDelayMinutes ?: fallbackStageMinutes,
      )
    }

    if (!isTest && prayer != null) {
      val slotKind = when {
        isSnooze -> PrayerNotificationService.ScheduleSlotKind.SNOOZE
        stage == PrayerAlertStage.PRE_15_MIN -> PrayerNotificationService.ScheduleSlotKind.PRE_AZAN
        stage == PrayerAlertStage.IQAMAH_15_MIN -> PrayerNotificationService.ScheduleSlotKind.IQAMAH
        else -> PrayerNotificationService.ScheduleSlotKind.AT_PRAYER
      }
      val slotKey = PrayerNotificationService.prayerSlotKey(prayer, stage, isSnooze)
      val validStageMins = when (stage) {
        PrayerAlertStage.PRE_15_MIN -> resolvedPreMins
        PrayerAlertStage.IQAMAH_15_MIN -> resolvedIqamahMins
        PrayerAlertStage.AT_PRAYER -> fallbackStageMinutes
      }
      if (!PrayerNotificationService.shouldFireScheduledEvent(
          context = applicationContext,
          slotKey = slotKey,
          kind = slotKind,
          triggerAtMillis = scheduledTriggerAtMillis,
          stageMinutes = validStageMins,
          isTest = false,
        )
      ) {
        if (!isSnooze) {
          val rescheduleNow = PrayerNotificationService.rescheduleNowMillis(scheduledTriggerAtMillis)
          runCatching {
            PrayerNotificationService.scheduleFromStoredSettings(applicationContext, rescheduleNow)
          }
        }
        return Result.success()
      }
    }

    val effectiveMode = if (isTest || isSnooze) fallbackMode else (liveConfig?.alertMode ?: fallbackMode)
    val effectiveSound = if (isTest || isSnooze) fallbackSound else (liveConfig?.sound ?: fallbackSound)
    val effectiveOffset = if (isTest || isSnooze) fallbackOffset else (liveConfig?.offsetMinutes ?: fallbackOffset)
    val fallbackVolume = inputData.getInt(PrayerNotificationService.KEY_VOLUME_PERCENT, 100).coerceIn(0, 100)
    val effectiveVolume = if (isTest || isSnooze) fallbackVolume else (liveConfig?.volumePercent ?: fallbackVolume).coerceIn(0, 100)
    val strings = stringsFor(liveSettings?.language ?: AppLanguage.EN)
    val prayerDisplayName = if (prayer != null) {
      strings.prayerLabel(prayer)
    } else {
      inputData.getString(PrayerNotificationService.KEY_PRAYER_LABEL) ?: rawPrayer
    }
    val cityDisplayName = liveSettings?.activeCity?.name ?: fallbackCity
    val effectiveLanguage = liveSettings?.language ?: AppLanguage.EN

    when (stage) {
      PrayerAlertStage.PRE_15_MIN -> {
        val targetPrayer = prayer ?: PrayerName.DHUHR
        val hasPreVolExtra = inputData.keyValueMap.containsKey(PrayerNotificationService.KEY_PRE_REMINDER_VOLUME)
        val preVolume = if (isTest && hasPreVolExtra) {
          inputData.getInt(PrayerNotificationService.KEY_PRE_REMINDER_VOLUME, liveSettings?.preReminderVolumePercent ?: 100)
        } else {
          liveSettings?.preReminderVolumePercent
            ?: inputData.getInt(PrayerNotificationService.KEY_PRE_REMINDER_VOLUME, 100)
        }.coerceIn(0, 100)
        val hasTathweebExtra = inputData.keyValueMap.containsKey(PrayerNotificationService.KEY_USE_FAJR_TATHWEEB)
        val useFajrTathweeb = if (isTest && hasTathweebExtra) {
          inputData.getBoolean(PrayerNotificationService.KEY_USE_FAJR_TATHWEEB, liveSettings?.useFajrTathweebPreAlert ?: false)
        } else {
          liveSettings?.useFajrTathweebPreAlert
            ?: inputData.getBoolean(PrayerNotificationService.KEY_USE_FAJR_TATHWEEB, false)
        }
        AzanNotificationHelper.showPrePrayerReminderNotification(
          context = applicationContext,
          title = strings.preReminderTitle(targetPrayer),
          subtitle = strings.preReminderBody(targetPrayer, fallbackTime, cityDisplayName, resolvedPreMins),
          notificationId = PRE_NOTIFICATION_ID_BASE + targetPrayer.ordinal,
          language = effectiveLanguage,
          isTest = isTest,
          prayer = targetPrayer,
          volumePercent = preVolume,
          useFajrTathweeb = useFajrTathweeb,
          scheduledTriggerAtMillis = scheduledTriggerAtMillis,
        )
      }

      PrayerAlertStage.AT_PRAYER -> {
        AzanNotificationHelper.showPrayerNotification(
          context = applicationContext,
          prayerName = prayerDisplayName,
          formattedTime = fallbackTime,
          cityName = cityDisplayName,
          mode = effectiveMode,
          sound = effectiveSound,
          offsetMinutes = effectiveOffset,
          soundDisplayLabel = strings.soundLabel(effectiveSound),
          notificationId = prayer?.let { PRAYER_NOTIFICATION_ID_BASE + it.ordinal } ?: rawPrayer.hashCode(),
          language = effectiveLanguage,
          fullScreenAzanEnabled = !isTest && (liveSettings?.fullScreenAzanEnabled == true),
          volumePercent = effectiveVolume,
          customAzanUri = liveConfig?.customSoundUri?.takeIf { it.isNotBlank() } ?: liveSettings?.customAzanUri,
          fadeInAzanEnabled = liveSettings?.fadeInAzanEnabled ?: true,
          flipToSilenceEnabled = liveSettings?.flipToSilenceEnabled ?: true,
          prayerEnum = prayer,
          isTest = isTest,
          smartFajrChallengeEnabled = !isTest && !isSnooze && (
            liveSettings?.smartFajrChallengeEnabled
              ?: inputData.getBoolean(PrayerNotificationService.KEY_SMART_FAJR_CHALLENGE, false)
            ),
          scheduledTriggerAtMillis = scheduledTriggerAtMillis,
          isSnooze = isSnooze,
        )
        if (!isTest && !isSnooze && liveSettings?.autoSilentDuringPrayer == true && (prayer?.isFard == true)) {
          AutoSilentDndManager.activatePrayerSilentMode(
            context = applicationContext,
            durationMinutes = liveSettings.silentDurationMinutes,
            preferDndSilent = AutoSilentDndManager.hasNotificationPolicyAccess(applicationContext),
          )
        }
      }

      PrayerAlertStage.IQAMAH_15_MIN -> {
        val targetPrayer = prayer ?: PrayerName.DHUHR
        val hasIqamahVolExtra = inputData.keyValueMap.containsKey(PrayerNotificationService.KEY_IQAMAH_VOLUME)
        val iqamahVolume = if (isTest && hasIqamahVolExtra) {
          inputData.getInt(PrayerNotificationService.KEY_IQAMAH_VOLUME, liveSettings?.iqamahVolumePercent ?: 100)
        } else {
          liveSettings?.iqamahVolumePercent
            ?: inputData.getInt(PrayerNotificationService.KEY_IQAMAH_VOLUME, 100)
        }.coerceIn(0, 100)
        AzanNotificationHelper.showIqamahNotification(
          context = applicationContext,
          title = strings.iqamahTitle(targetPrayer),
          subtitle = strings.iqamahBody(targetPrayer, fallbackTime, cityDisplayName, resolvedIqamahMins),
          notificationId = IQAMAH_NOTIFICATION_ID_BASE + targetPrayer.ordinal,
          speakPhrase = true,
          language = effectiveLanguage,
          isTest = isTest,
          volumePercent = iqamahVolume,
          scheduledTriggerAtMillis = scheduledTriggerAtMillis,
          prayer = targetPrayer,
        )
      }
    }

    NoorAzanWidgetProvider.requestUpdate(applicationContext)

    if (!isTest && !isSnooze) {
      val rescheduleNow = PrayerNotificationService.rescheduleNowMillis(scheduledTriggerAtMillis)
      runCatching {
        PrayerNotificationService.scheduleFromStoredSettings(applicationContext, rescheduleNow)
      }
    }

    return Result.success()
  }

  private companion object {
    const val PRAYER_NOTIFICATION_ID_BASE = 2100
    const val PRE_NOTIFICATION_ID_BASE = 2200
    const val IQAMAH_NOTIFICATION_ID_BASE = 2300
  }
}

class PrayerDailyRescheduleWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    return runCatching {
      val updatedByTravel = com.taha.azanquran.location.TravelLocationAutoUpdater
        .checkAndUpdateIfTraveled(applicationContext)
      if (!updatedByTravel) {
        PrayerNotificationService.scheduleFromStoredSettings(applicationContext)
      }
      runCatching {
        val settings = SettingsRepository(applicationContext).settingsFlow.first()
        MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
          context = applicationContext,
          settings = settings,
        )
      }
      Result.success()
    }.getOrElse {
      Result.retry()
    }
  }
}

class AthkarNotificationWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val isMorning = inputData.getBoolean(PrayerNotificationService.KEY_ATHKAR_IS_MORNING, true)
    val isTest = inputData.getBoolean(PrayerNotificationService.KEY_IS_TEST, false)
    val scheduledTriggerAtMillis = inputData.getLong(PrayerNotificationService.KEY_TRIGGER_AT_MILLIS, 0L)
    val liveSettings = runCatching {
      SettingsRepository(applicationContext).settingsFlow.first()
    }.getOrNull()

    if (!isTest && liveSettings != null) {
      val stillEnabled = if (isMorning) liveSettings.morningAthkarEnabled else liveSettings.eveningAthkarEnabled
      if (!stillEnabled) return Result.success()
    }

    val slotKey = if (isMorning) {
      PrayerNotificationService.SLOT_MORNING_ATHKAR
    } else {
      PrayerNotificationService.SLOT_EVENING_ATHKAR
    }
    val shouldFire = PrayerNotificationService.shouldFireScheduledEvent(
      context = applicationContext,
      slotKey = slotKey,
      kind = PrayerNotificationService.ScheduleSlotKind.ATHKAR,
      triggerAtMillis = scheduledTriggerAtMillis,
      isTest = isTest,
    )
    if (shouldFire) {
      val lang = liveSettings?.language ?: AppLanguage.fromCode(inputData.getString(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE))
      AzanNotificationHelper.showAthkarNotification(
        context = applicationContext,
        isMorning = isMorning,
        language = lang,
        isTest = isTest,
        scheduledTriggerAtMillis = scheduledTriggerAtMillis,
      )
    }

    if (!isTest) {
      val rescheduleNow = PrayerNotificationService.rescheduleNowMillis(scheduledTriggerAtMillis)
      runCatching {
        PrayerNotificationService.scheduleFromStoredSettings(applicationContext, rescheduleNow)
      }
    }
    return Result.success()
  }
}

class DailyInspirationWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val isTest = inputData.getBoolean(PrayerNotificationService.KEY_IS_TEST, false)
    val scheduledTriggerAtMillis = inputData.getLong(PrayerNotificationService.KEY_TRIGGER_AT_MILLIS, 0L)
    val liveSettings = runCatching {
      SettingsRepository(applicationContext).settingsFlow.first()
    }.getOrNull()
    if (!isTest && liveSettings != null && !liveSettings.dailyInspirationEnabled) {
      return Result.success()
    }
    val shouldFire = PrayerNotificationService.shouldFireScheduledEvent(
      context = applicationContext,
      slotKey = PrayerNotificationService.SLOT_DAILY_INSPIRATION,
      kind = PrayerNotificationService.ScheduleSlotKind.DAILY_INSPIRATION,
      triggerAtMillis = scheduledTriggerAtMillis,
      isTest = isTest,
    )
    if (shouldFire) {
      val lang = liveSettings?.language ?: AppLanguage.EN
      val tz = liveSettings?.activeCity?.timeZoneId?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault()
      val dayOfYear = Calendar.getInstance(tz).get(Calendar.DAY_OF_YEAR)
      val item = com.taha.azanquran.domain.dhikr.DailyInspirationCatalog.forDayOfYear(dayOfYear)
      AzanNotificationHelper.showDailyInspirationNotification(
        context = applicationContext,
        item = item,
        language = lang,
        isTest = isTest,
        scheduledTriggerAtMillis = scheduledTriggerAtMillis,
      )
      if (!isTest && liveSettings != null) {
        PrayerNotificationService.dispatchSeasonalRemindersIfEnabled(
          context = applicationContext,
          settings = liveSettings,
          nowMillis = System.currentTimeMillis(),
        )
      }
    }
    if (!isTest && liveSettings != null) {
      val rescheduleNow = PrayerNotificationService.rescheduleNowMillis(scheduledTriggerAtMillis)
      PrayerNotificationService.scheduleDailyInspirationReminder(
        context = applicationContext,
        settings = liveSettings,
        nowMillis = rescheduleNow,
      )
    }
    return Result.success()
  }
}

class PeriodicSpiritualReminderWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val isTest = inputData.getBoolean(PrayerNotificationService.KEY_IS_TEST, false)
    val scheduledTriggerAtMillis = inputData.getLong(PrayerNotificationService.KEY_TRIGGER_AT_MILLIS, 0L)
    PrayerNotificationService.dispatchPeriodicSpiritualReminderNow(
      context = applicationContext,
      isTest = isTest,
      expectedTriggerAtMillis = scheduledTriggerAtMillis,
    )
    return Result.success()
  }
}

object PrayerNotificationService {

  const val KEY_PRAYER_ENUM = "prayer_enum"
  const val KEY_PRAYER_LABEL = "prayer_label"
  const val KEY_FORMATTED_TIME = "formatted_time"
  const val KEY_CITY_NAME = "city_name"
  const val KEY_ALERT_MODE = "alert_mode"
  const val KEY_SOUND = "azan_sound"
  const val KEY_OFFSET_MIN = "offset_min"
  const val KEY_TRIGGER_AT_MILLIS = "trigger_at_millis"
  const val KEY_ALERT_STAGE = "alert_stage"
  const val KEY_STAGE_MINUTES = "stage_minutes"
  const val KEY_IS_TEST = "is_test"
  const val KEY_ATHKAR_IS_MORNING = "athkar_is_morning"
  const val KEY_VOLUME_PERCENT = "azan_volume_percent"
  const val KEY_PRE_REMINDER_VOLUME = "pre_reminder_volume_percent"
  const val KEY_IQAMAH_VOLUME = "iqamah_volume_percent"
  const val KEY_USE_FAJR_TATHWEEB = "use_fajr_tathweeb_pre_alert"
  const val KEY_SMART_FAJR_CHALLENGE = "smart_fajr_challenge"
  const val KEY_IS_SNOOZE = "is_snooze"

  const val TAG_PRAYER_NOTIFICATION = "noor_azan_prayer_notification"
  const val TAG_ADHAN_WORKMANAGER = "yaqeen_batoulapps_adhan_work"
  const val TAG_PRE_REMINDER = "noor_azan_pre_reminder_15m"
  const val TAG_IQAMAH_REMINDER = "noor_azan_iqamah_15m"
  const val TAG_ATHKAR_REMINDER = "noor_azan_athkar_reminder"
  const val TAG_SPIRITUAL_REMINDER = "yaqeen_spiritual_reminder"
  const val UNIQUE_WORK_MORNING_ATHKAR = "athkar_morning_reminder_work"
  const val UNIQUE_WORK_EVENING_ATHKAR = "athkar_evening_reminder_work"
  const val UNIQUE_WORK_TAHAJJUD = "yaqeen_tahajjud_reminder_work"
  const val UNIQUE_WORK_FRIDAY_KAHF = "yaqeen_friday_kahf_work"
  const val UNIQUE_WORK_DAILY_INSPIRATION = "yaqeen_daily_inspiration_work"
  const val UNIQUE_WORK_PERIODIC_SPIRITUAL = "yaqeen_periodic_spiritual_reminder_work"
  const val TAG_PERIODIC_SPIRITUAL = "yaqeen_periodic_spiritual_reminder"
  const val DAILY_RESCHEDULE_WORK_NAME = "noor_azan_daily_reschedule_work"
  const val PRE_REMINDER_MINUTES = 15
  const val IQAMAH_DELAY_MINUTES = 15

  internal const val SLOT_MORNING_ATHKAR = "athkar_morning"
  internal const val SLOT_EVENING_ATHKAR = "athkar_evening"
  internal const val SLOT_DAILY_INSPIRATION = "daily_inspiration"
  internal const val SLOT_TAHAJJUD = "spiritual_tahajjud"
  internal const val SLOT_FRIDAY_KAHF = "spiritual_friday_kahf"
  internal const val SLOT_DUHA = "spiritual_duha"
  internal const val SLOT_SUNNAH_FASTING = "spiritual_sunnah_fasting"

  private const val PREFS_PERIODIC_GUARD = "yaqeen_periodic_reminder_guard"
  private const val KEY_LAST_PERIODIC_POSTED_MILLIS = "last_periodic_posted_millis"
  private const val KEY_LAST_PERIODIC_TRIGGER_MILLIS = "last_periodic_trigger_millis"
  private const val KEY_NEXT_PERIODIC_TRIGGER_MILLIS = "next_periodic_trigger_millis"
  private const val KEY_LAST_PERIODIC_INTERVAL_MIN = "last_periodic_interval_min"
  private const val PERIODIC_DEDUP_WINDOW_MILLIS = 60_000L

  private const val PREFS_SCHEDULE_REGISTRY = "taha_notification_schedule_registry"
  private const val SLOT_DISABLED_SENTINEL = -1L

  private const val REQ_CODE_MAIN_BASE = 1000
  private const val REQ_CODE_PRE_BASE = 2000
  private const val REQ_CODE_IQAMAH_BASE = 3000
  private const val REQ_CODE_MORNING_ATHKAR = 4001
  private const val REQ_CODE_EVENING_ATHKAR = 4002
  private const val REQ_CODE_TAHAJJUD = 4003
  private const val REQ_CODE_FRIDAY_KAHF = 4004
  private const val REQ_CODE_PERIODIC_SPIRITUAL = 4005
  private const val REQ_CODE_DUHA = 4006
  private const val REQ_CODE_SUNNAH_FASTING = 4007
  private const val REQ_CODE_DAILY_INSPIRATION = 4008
  private const val REQ_CODE_SNOOZE_BASE = 4200

  enum class ScheduleSlotKind {
    PRE_AZAN,
    AT_PRAYER,
    SNOOZE,
    IQAMAH,
    ATHKAR,
    TAHAJJUD,
    DUHA,
    FRIDAY_KAHF,
    DAILY_INSPIRATION,
    SUNNAH_FASTING,
  }

  fun uniqueWorkName(prayer: PrayerName): String = "prayer_notification_${prayer.name.lowercase()}"

  fun uniquePreWorkName(prayer: PrayerName): String = "prayer_pre_15m_${prayer.name.lowercase()}"

  fun uniqueIqamahWorkName(prayer: PrayerName): String = "prayer_iqamah_15m_${prayer.name.lowercase()}"

  fun uniqueSnoozeWorkName(prayer: PrayerName): String = "prayer_snooze_${prayer.name.lowercase()}"

  fun prayerTag(prayer: PrayerName): String = "prayer_tag_${prayer.name.lowercase()}"

  fun resolveEffectivePreMinutes(
    config: PrayerReminderConfig?,
    defaultPreMinutes: Int = PRE_REMINDER_MINUTES,
  ): Int {
    val raw = if (config != null && config.preAzanMinutes != PRE_REMINDER_MINUTES) {
      config.preAzanMinutes
    } else {
      defaultPreMinutes
    }
    return raw.coerceIn(5, 30)
  }

  fun resolveEffectiveIqamahMinutes(
    config: PrayerReminderConfig?,
    defaultIqamahMinutes: Int = IQAMAH_DELAY_MINUTES,
  ): Int {
    val raw = if (config != null && config.iqamaDelayMinutes != IQAMAH_DELAY_MINUTES) {
      config.iqamaDelayMinutes
    } else {
      defaultIqamahMinutes
    }
    return raw.coerceIn(5, 30)
  }

  internal fun prayerSlotKey(
    prayer: PrayerName,
    stage: PrayerAlertStage,
    isSnooze: Boolean = false,
  ): String = if (isSnooze) {
    "prayer_snooze_${prayer.name.lowercase()}"
  } else {
    "prayer_${stage.name.lowercase()}_${prayer.name.lowercase()}"
  }

  internal fun recordScheduledSlot(context: Context, slotKey: String, triggerAtMillis: Long) {
    context.applicationContext
      .getSharedPreferences(PREFS_SCHEDULE_REGISTRY, Context.MODE_PRIVATE)
      .edit()
      .putLong(slotKey, triggerAtMillis)
      .apply()
  }

  internal fun markSlotDisabled(context: Context, slotKey: String) {
    context.applicationContext
      .getSharedPreferences(PREFS_SCHEDULE_REGISTRY, Context.MODE_PRIVATE)
      .edit()
      .putLong(slotKey, SLOT_DISABLED_SENTINEL)
      .apply()
  }

  internal fun rescheduleNowMillis(
    triggerAtMillis: Long,
    sysNow: Long = System.currentTimeMillis(),
  ): Long {
    if (triggerAtMillis <= 0L) return sysNow
    // If an alarm or worker woke up early (e.g., clock jump backward or premature wakeup),
    // reschedule from sysNow so today's upcoming occurrence is preserved rather than skipped.
    return if (triggerAtMillis - sysNow > EARLY_FIRE_TOLERANCE_MILLIS) {
      sysNow
    } else {
      maxOf(sysNow, triggerAtMillis + 1_000L)
    }
  }

  internal const val IQAMAH_LATE_GRACE_MILLIS = 5L * MINUTE_MILLIS

  internal fun isIqamahAlertTooLate(
    iqamahTimeMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean = iqamahTimeMillis > 0L && (nowMillis - iqamahTimeMillis) > IQAMAH_LATE_GRACE_MILLIS

  internal fun shouldFireScheduledEvent(
    context: Context,
    slotKey: String,
    kind: ScheduleSlotKind,
    triggerAtMillis: Long,
    stageMinutes: Int = PRE_REMINDER_MINUTES,
    nowMillis: Long = System.currentTimeMillis(),
    isTest: Boolean = false,
  ): Boolean {
    if (isTest || triggerAtMillis <= 0L) return true
    val prefs = context.applicationContext.getSharedPreferences(PREFS_SCHEDULE_REGISTRY, Context.MODE_PRIVATE)
    val registered = prefs.getLong(slotKey, 0L)
    if (registered == SLOT_DISABLED_SENTINEL || registered <= 0L) {
      return false
    }
    if (kotlin.math.abs(registered - triggerAtMillis) > 60_000L) {
      return false
    }
    val earlyMillis = triggerAtMillis - nowMillis
    if (earlyMillis > EARLY_FIRE_TOLERANCE_MILLIS) {
      return false
    }
    val lateMillis = nowMillis - triggerAtMillis
    val isStale = when (kind) {
      ScheduleSlotKind.PRE_AZAN -> {
        val preWindowMillis = stageMinutes.coerceIn(5, 30) * MINUTE_MILLIS
        val maxPreLateMillis = minOf(
          10L * MINUTE_MILLIS,
          (preWindowMillis - MINUTE_MILLIS).coerceAtLeast(3L * MINUTE_MILLIS),
        )
        lateMillis > maxPreLateMillis
      }
      ScheduleSlotKind.AT_PRAYER, ScheduleSlotKind.SNOOZE -> lateMillis > 15L * MINUTE_MILLIS
      ScheduleSlotKind.IQAMAH -> lateMillis > IQAMAH_LATE_GRACE_MILLIS
      ScheduleSlotKind.ATHKAR, ScheduleSlotKind.TAHAJJUD, ScheduleSlotKind.DUHA -> lateMillis > 30L * MINUTE_MILLIS
      ScheduleSlotKind.FRIDAY_KAHF, ScheduleSlotKind.DAILY_INSPIRATION, ScheduleSlotKind.SUNNAH_FASTING ->
        lateMillis > 60L * MINUTE_MILLIS
    }
    return !isStale
  }

  internal fun cancelBackupWork(context: Context, uniqueWorkName: String) {
    getWorkManagerOrNull(context)?.cancelUniqueWork(uniqueWorkName)
  }

  fun scheduleAllPrayers(
    context: Context,
    schedule: DailyPrayerSchedule,
    configs: Map<PrayerName, PrayerReminderConfig>,
    nowMillis: Long = System.currentTimeMillis(),
    tomorrowSchedule: DailyPrayerSchedule? = null,
    preReminder15mEnabled: Boolean = true,
    iqamah15mEnabled: Boolean = true,
    defaultPreMinutes: Int = PRE_REMINDER_MINUTES,
    defaultIqamahMinutes: Int = IQAMAH_DELAY_MINUTES,
    autoSilentDuringPrayer: Boolean = false,
    silentDurationMinutes: Int = 20,
    language: AppLanguage = AppLanguage.EN,
    fullScreenAzanEnabled: Boolean = false,
    customAzanUri: String? = null,
    fadeInAzanEnabled: Boolean = true,
    flipToSilenceEnabled: Boolean = true,
    smartFajrChallengeEnabled: Boolean = false,
    preReminderVolumePercent: Int = 100,
    iqamahVolumePercent: Int = 100,
    useFajrTathweebPreAlert: Boolean = false,
  ) {
    AzanNotificationHelper.ensureChannels(context)
    AzanNotificationHelper.cancelLegacyPrayerAlarms(context)

    val workManager = getWorkManagerOrNull(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val tomorrowByPrayer = tomorrowSchedule?.entries?.associateBy { it.prayer }.orEmpty()

    schedule.entries.forEach { entry ->
      val cfg = configs[entry.prayer] ?: PrayerReminderConfig(entry.prayer)
      val mainWorkName = uniqueWorkName(entry.prayer)
      val preWorkName = uniquePreWorkName(entry.prayer)
      val iqamahWorkName = uniqueIqamahWorkName(entry.prayer)

      if (!cfg.enabled) {
        workManager?.cancelUniqueWork(mainWorkName)
        workManager?.cancelUniqueWork(preWorkName)
        workManager?.cancelUniqueWork(iqamahWorkName)
        markSlotDisabled(context, prayerSlotKey(entry.prayer, PrayerAlertStage.AT_PRAYER))
        markSlotDisabled(context, prayerSlotKey(entry.prayer, PrayerAlertStage.PRE_15_MIN))
        markSlotDisabled(context, prayerSlotKey(entry.prayer, PrayerAlertStage.IQAMAH_15_MIN))
        cancelAlarmBroadcast(context, alarmManager, REQ_CODE_MAIN_BASE + entry.prayer.ordinal, AzanAlarmReceiver.ACTION_PRAYER_ALERT)
        cancelAlarmBroadcast(context, alarmManager, REQ_CODE_PRE_BASE + entry.prayer.ordinal, AzanAlarmReceiver.ACTION_PRE_AZAN_ALERT)
        cancelAlarmBroadcast(context, alarmManager, REQ_CODE_IQAMAH_BASE + entry.prayer.ordinal, AzanAlarmReceiver.ACTION_IQAMAH_ALERT)
        return@forEach
      }

      // 1. Main Azan Notification (at prayer time or custom offset)
      val todayMainTriggerAt = entry.epochMillis - (cfg.offsetMinutes * MINUTE_MILLIS)
      val resolvedMain = resolveFutureOrTomorrow(
        todayEntry = entry,
        todayTriggerAt = todayMainTriggerAt,
        tomorrowEntry = tomorrowByPrayer[entry.prayer],
        shiftMillis = -(cfg.offsetMinutes * MINUTE_MILLIS),
        nowMillis = nowMillis,
      )
      recordScheduledSlot(context, prayerSlotKey(entry.prayer, PrayerAlertStage.AT_PRAYER), resolvedMain.second)
      if (workManager != null) {
        enqueueStageWork(
          workManager = workManager,
          workName = mainWorkName,
          stage = PrayerAlertStage.AT_PRAYER,
          stageTag = TAG_PRAYER_NOTIFICATION,
          prayer = resolvedMain.first.prayer,
          formattedTime = resolvedMain.first.formattedTime,
          cityName = schedule.cityName,
          config = cfg,
          triggerAtMillis = resolvedMain.second,
          stageMinutes = cfg.offsetMinutes,
          nowMillis = nowMillis,
          smartFajrChallengeEnabled = smartFajrChallengeEnabled,
        )
      }
      scheduleAlarmBroadcast(
        context = context,
        alarmManager = alarmManager,
        requestCode = REQ_CODE_MAIN_BASE + entry.prayer.ordinal,
        action = AzanAlarmReceiver.ACTION_PRAYER_ALERT,
        prayer = resolvedMain.first.prayer,
        formattedTime = resolvedMain.first.formattedTime,
        cityName = schedule.cityName,
        config = cfg,
        stage = PrayerAlertStage.AT_PRAYER,
        stageMinutes = cfg.offsetMinutes,
        triggerAtMillis = resolvedMain.second,
        autoSilent = autoSilentDuringPrayer && entry.prayer.isFard,
        silentDurationMinutes = silentDurationMinutes,
        language = language,
        fullScreenAzanEnabled = fullScreenAzanEnabled,
        customAzanUri = cfg.customSoundUri?.takeIf { it.isNotBlank() } ?: customAzanUri,
        fadeInAzanEnabled = fadeInAzanEnabled,
        flipToSilenceEnabled = flipToSilenceEnabled,
        smartFajrChallengeEnabled = smartFajrChallengeEnabled,
        useAlarmClock = entry.prayer.isFard && cfg.alertMode != AlertMode.SILENT,
      )

      // 2. Configurable Pre-Azan Reminder (e.g. 15 min before Fajr)
      val effectivePreEnabled = preReminder15mEnabled && cfg.preAzanEnabled
      if (effectivePreEnabled) {
        val preMinutes = resolveEffectivePreMinutes(cfg, defaultPreMinutes)
        val preShift = -(preMinutes * MINUTE_MILLIS)
        val todayPreTriggerAt = entry.epochMillis + preShift
        val resolvedPre = resolveFutureOrTomorrow(
          todayEntry = entry,
          todayTriggerAt = todayPreTriggerAt,
          tomorrowEntry = tomorrowByPrayer[entry.prayer],
          shiftMillis = preShift,
          nowMillis = nowMillis,
        )
        recordScheduledSlot(context, prayerSlotKey(entry.prayer, PrayerAlertStage.PRE_15_MIN), resolvedPre.second)
        if (workManager != null) {
          enqueueStageWork(
            workManager = workManager,
            workName = preWorkName,
            stage = PrayerAlertStage.PRE_15_MIN,
            stageTag = TAG_PRE_REMINDER,
            prayer = resolvedPre.first.prayer,
            formattedTime = resolvedPre.first.formattedTime,
            cityName = schedule.cityName,
            config = cfg,
            triggerAtMillis = resolvedPre.second,
            stageMinutes = preMinutes,
            nowMillis = nowMillis,
            preReminderVolumePercent = preReminderVolumePercent,
            iqamahVolumePercent = iqamahVolumePercent,
            useFajrTathweebPreAlert = useFajrTathweebPreAlert,
          )
        }
        scheduleAlarmBroadcast(
          context = context,
          alarmManager = alarmManager,
          requestCode = REQ_CODE_PRE_BASE + entry.prayer.ordinal,
          action = AzanAlarmReceiver.ACTION_PRE_AZAN_ALERT,
          prayer = resolvedPre.first.prayer,
          formattedTime = resolvedPre.first.formattedTime,
          cityName = schedule.cityName,
          config = cfg,
          stage = PrayerAlertStage.PRE_15_MIN,
          stageMinutes = preMinutes,
          triggerAtMillis = resolvedPre.second,
          autoSilent = false,
          silentDurationMinutes = silentDurationMinutes,
          language = language,
          preReminderVolumePercent = preReminderVolumePercent,
          iqamahVolumePercent = iqamahVolumePercent,
          useFajrTathweebPreAlert = useFajrTathweebPreAlert,
        )
      } else {
        workManager?.cancelUniqueWork(preWorkName)
        markSlotDisabled(context, prayerSlotKey(entry.prayer, PrayerAlertStage.PRE_15_MIN))
        cancelAlarmBroadcast(context, alarmManager, REQ_CODE_PRE_BASE + entry.prayer.ordinal, AzanAlarmReceiver.ACTION_PRE_AZAN_ALERT)
      }

      // 3. Configurable Post-Prayer Iqamah Reminder ("Hayya 'ala as-Salah") for Fard prayers
      val effectiveIqamahEnabled = iqamah15mEnabled && cfg.iqamaEnabled && entry.prayer.isFard
      if (effectiveIqamahEnabled) {
        val iqamahMinutes = resolveEffectiveIqamahMinutes(cfg, defaultIqamahMinutes)
        val iqamahShift = iqamahMinutes * MINUTE_MILLIS
        val todayIqamahTriggerAt = entry.epochMillis + iqamahShift
        val resolvedIqamah = resolveFutureOrTomorrow(
          todayEntry = entry,
          todayTriggerAt = todayIqamahTriggerAt,
          tomorrowEntry = tomorrowByPrayer[entry.prayer],
          shiftMillis = iqamahShift,
          nowMillis = nowMillis,
        )
        val iqamahSlotKey = prayerSlotKey(entry.prayer, PrayerAlertStage.IQAMAH_15_MIN)
        val existingRegisteredIqamahAt = if (entry.prayer == PrayerName.ISHA) {
          context.applicationContext
            .getSharedPreferences(PREFS_SCHEDULE_REGISTRY, Context.MODE_PRIVATE)
            .getLong(iqamahSlotKey, 0L)
        } else {
          0L
        }
        val preservePendingPostMidnightIshaIqamah = entry.prayer == PrayerName.ISHA &&
          existingRegisteredIqamahAt > nowMillis &&
          (existingRegisteredIqamahAt - nowMillis) <= 45L * MINUTE_MILLIS &&
          (resolvedIqamah.second - existingRegisteredIqamahAt) > 12L * 60L * MINUTE_MILLIS
        if (!preservePendingPostMidnightIshaIqamah) {
          recordScheduledSlot(context, iqamahSlotKey, resolvedIqamah.second)
          if (workManager != null) {
            enqueueStageWork(
              workManager = workManager,
              workName = iqamahWorkName,
              stage = PrayerAlertStage.IQAMAH_15_MIN,
              stageTag = TAG_IQAMAH_REMINDER,
              prayer = resolvedIqamah.first.prayer,
              formattedTime = resolvedIqamah.first.formattedTime,
              cityName = schedule.cityName,
              config = cfg,
              triggerAtMillis = resolvedIqamah.second,
              stageMinutes = iqamahMinutes,
              nowMillis = nowMillis,
              preReminderVolumePercent = preReminderVolumePercent,
              iqamahVolumePercent = iqamahVolumePercent,
              useFajrTathweebPreAlert = useFajrTathweebPreAlert,
            )
          }
          scheduleAlarmBroadcast(
            context = context,
            alarmManager = alarmManager,
            requestCode = REQ_CODE_IQAMAH_BASE + entry.prayer.ordinal,
            action = AzanAlarmReceiver.ACTION_IQAMAH_ALERT,
            prayer = resolvedIqamah.first.prayer,
            formattedTime = resolvedIqamah.first.formattedTime,
            cityName = schedule.cityName,
            config = cfg,
            stage = PrayerAlertStage.IQAMAH_15_MIN,
            stageMinutes = iqamahMinutes,
            triggerAtMillis = resolvedIqamah.second,
            autoSilent = false,
            silentDurationMinutes = silentDurationMinutes,
            language = language,
            preReminderVolumePercent = preReminderVolumePercent,
            iqamahVolumePercent = iqamahVolumePercent,
            useFajrTathweebPreAlert = useFajrTathweebPreAlert,
          )
        }
      } else {
        workManager?.cancelUniqueWork(iqamahWorkName)
        markSlotDisabled(context, prayerSlotKey(entry.prayer, PrayerAlertStage.IQAMAH_15_MIN))
        cancelAlarmBroadcast(context, alarmManager, REQ_CODE_IQAMAH_BASE + entry.prayer.ordinal, AzanAlarmReceiver.ACTION_IQAMAH_ALERT)
      }
    }

    ensurePeriodicRescheduler(context)
  }

  private fun scheduleAlarmBroadcast(
    context: Context,
    alarmManager: AlarmManager?,
    requestCode: Int,
    action: String,
    prayer: PrayerName,
    formattedTime: String,
    cityName: String,
    config: PrayerReminderConfig,
    stage: PrayerAlertStage,
    stageMinutes: Int,
    triggerAtMillis: Long,
    autoSilent: Boolean,
    silentDurationMinutes: Int,
    language: AppLanguage,
    fullScreenAzanEnabled: Boolean = false,
    customAzanUri: String? = null,
    fadeInAzanEnabled: Boolean = true,
    flipToSilenceEnabled: Boolean = true,
    smartFajrChallengeEnabled: Boolean = false,
    preReminderVolumePercent: Int = 100,
    iqamahVolumePercent: Int = 100,
    useFajrTathweebPreAlert: Boolean = false,
    isSnooze: Boolean = false,
    useAlarmClock: Boolean = false,
  ) {
    if (alarmManager == null) return
    val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
      this.action = action
      putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, prayer.name)
      putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, formattedTime)
      putExtra(AzanAlarmReceiver.EXTRA_CITY_NAME, cityName)
      putExtra(AzanAlarmReceiver.EXTRA_ALERT_MODE, config.alertMode.key)
      putExtra(AzanAlarmReceiver.EXTRA_SOUND, config.sound.key)
      putExtra(AzanAlarmReceiver.EXTRA_OFFSET_MIN, config.offsetMinutes)
      putExtra(AzanAlarmReceiver.EXTRA_PRE_AZAN_MIN, stageMinutes)
      putExtra(AzanAlarmReceiver.EXTRA_IQAMAH_DELAY_MIN, stageMinutes)
      putExtra(AzanAlarmReceiver.EXTRA_ALERT_STAGE, stage.name)
      putExtra(AzanAlarmReceiver.EXTRA_AUTO_SILENT, autoSilent)
      putExtra(AzanAlarmReceiver.EXTRA_SILENT_DURATION_MIN, silentDurationMinutes)
      putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, language.code)
      putExtra(AzanAlarmReceiver.EXTRA_FULL_SCREEN_AZAN, fullScreenAzanEnabled)
      putExtra(AzanAlarmReceiver.EXTRA_VOLUME_PERCENT, config.volumePercent.coerceIn(0, 100))
      putExtra(AzanAlarmReceiver.EXTRA_PRE_REMINDER_VOLUME, preReminderVolumePercent.coerceIn(0, 100))
      putExtra(AzanAlarmReceiver.EXTRA_IQAMAH_VOLUME, iqamahVolumePercent.coerceIn(0, 100))
      putExtra(AzanAlarmReceiver.EXTRA_USE_FAJR_TATHWEEB, useFajrTathweebPreAlert)
      if (!customAzanUri.isNullOrBlank()) {
        putExtra(AzanAlarmReceiver.EXTRA_CUSTOM_AZAN_URI, customAzanUri)
      }
      putExtra(AzanAlarmReceiver.EXTRA_FADE_IN_AZAN, fadeInAzanEnabled)
      putExtra(AzanAlarmReceiver.EXTRA_FLIP_TO_SILENCE, flipToSilenceEnabled)
      putExtra(AzanAlarmReceiver.EXTRA_SMART_FAJR_CHALLENGE, smartFajrChallengeEnabled)
      putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, triggerAtMillis)
      putExtra(AzanAlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
    }
    val pending = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    scheduleExactOrIdleAlarm(
      context = context,
      alarmManager = alarmManager,
      triggerAtMillis = triggerAtMillis,
      pending = pending,
      useAlarmClock = useAlarmClock,
    )
  }

  private fun scheduleExactOrIdleAlarm(
    context: Context,
    alarmManager: AlarmManager?,
    triggerAtMillis: Long,
    pending: PendingIntent,
    useAlarmClock: Boolean = false,
  ) {
    if (alarmManager == null) return
    val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    runCatching {
      when {
        useAlarmClock && canExact -> {
          val showIntent = Intent(context, com.taha.azanquran.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          }
          val showPending = PendingIntent.getActivity(
            context,
            5500,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
          alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showPending), pending)
        }
        canExact -> {
          alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
        else -> {
          alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
      }
    }.onFailure {
      runCatching {
        if (canExact) {
          alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } else {
          alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
      }.onFailure {
        runCatching {
          alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
      }
    }
  }

  private fun cancelAlarmBroadcast(
    context: Context,
    alarmManager: AlarmManager?,
    requestCode: Int,
    action: String,
  ) {
    if (alarmManager == null) return
    val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
      this.action = action
    }
    val pending = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pending != null) {
      alarmManager.cancel(pending)
      pending.cancel()
    }
  }

  private fun resolveFutureOrTomorrow(
    todayEntry: com.taha.azanquran.domain.model.PrayerTimeEntry,
    todayTriggerAt: Long,
    tomorrowEntry: com.taha.azanquran.domain.model.PrayerTimeEntry?,
    shiftMillis: Long,
    nowMillis: Long,
  ): Pair<com.taha.azanquran.domain.model.PrayerTimeEntry, Long> {
    return if (todayTriggerAt > nowMillis) {
      todayEntry to todayTriggerAt
    } else {
      val nextEntry = tomorrowEntry ?: todayEntry.copy(epochMillis = todayEntry.epochMillis + DAY_MILLIS)
      nextEntry to (nextEntry.epochMillis + shiftMillis)
    }
  }

  private fun enqueueStageWork(
    workManager: WorkManager,
    workName: String,
    stage: PrayerAlertStage,
    stageTag: String,
    prayer: PrayerName,
    formattedTime: String,
    cityName: String,
    config: PrayerReminderConfig,
    triggerAtMillis: Long,
    stageMinutes: Int,
    nowMillis: Long,
    smartFajrChallengeEnabled: Boolean = false,
    preReminderVolumePercent: Int = 100,
    iqamahVolumePercent: Int = 100,
    useFajrTathweebPreAlert: Boolean = false,
  ) {
    val delayMillis = (triggerAtMillis - nowMillis).coerceAtLeast(1_000L)
    val inputData = buildPrayerData(
      prayer = prayer,
      formattedTime = formattedTime,
      cityName = cityName,
      config = config,
      triggerAtMillis = triggerAtMillis,
      stage = stage,
      stageMinutes = stageMinutes,
      isTest = false,
      smartFajrChallengeEnabled = smartFajrChallengeEnabled,
      preReminderVolumePercent = preReminderVolumePercent,
      iqamahVolumePercent = iqamahVolumePercent,
      useFajrTathweebPreAlert = useFajrTathweebPreAlert,
    )
    val request = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
      .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
      .setInputData(inputData)
      .addTag(TAG_PRAYER_NOTIFICATION)
      .addTag(TAG_ADHAN_WORKMANAGER)
      .addTag(stageTag)
      .addTag(prayerTag(prayer))
      .build()

    workManager.enqueueUniqueWork(
      workName,
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  suspend fun scheduleFromStoredSettings(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val settingsRepo = SettingsRepository(context)
    runCatching { settingsRepo.syncTimeZoneIfUsingGps() }
    val settings = settingsRepo.settingsFlow.first()
    scheduleForSettings(context, settings, nowMillis)
  }

  fun scheduleForSettings(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
    val todayCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

    val todaySchedule = PrayerTimesCalculator.calculateDailySchedule(
      settings = settings,
      targetDate = Date(nowMillis),
    )

    val tomorrowSchedule = PrayerTimesCalculator.calculateDailySchedule(
      settings = settings,
      targetDate = tomorrowCal.time,
    )

    scheduleAllPrayers(
      context = context,
      schedule = todaySchedule,
      configs = settings.reminderConfigs,
      nowMillis = nowMillis,
      tomorrowSchedule = tomorrowSchedule,
      preReminder15mEnabled = settings.preReminder15mEnabled,
      iqamah15mEnabled = settings.iqamah15mEnabled,
      defaultPreMinutes = settings.preReminderMinutes,
      defaultIqamahMinutes = settings.iqamahDelayMinutes,
      autoSilentDuringPrayer = settings.autoSilentDuringPrayer,
      silentDurationMinutes = settings.silentDurationMinutes,
      language = settings.language,
      fullScreenAzanEnabled = settings.fullScreenAzanEnabled,
      customAzanUri = settings.customAzanUri,
      fadeInAzanEnabled = settings.fadeInAzanEnabled,
      flipToSilenceEnabled = settings.flipToSilenceEnabled,
      smartFajrChallengeEnabled = settings.smartFajrChallengeEnabled,
      preReminderVolumePercent = settings.preReminderVolumePercent,
      iqamahVolumePercent = settings.iqamahVolumePercent,
      useFajrTathweebPreAlert = settings.useFajrTathweebPreAlert,
    )

    scheduleAthkarReminders(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    scheduleSpiritualReminders(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    scheduleDailyInspirationReminder(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    schedulePeriodicSpiritualReminder(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    runCatching {
      PrayerTrackerReminderHelper.scheduleEveningReminder(
        context = context,
        settings = settings,
        nowMillis = nowMillis,
      )
    }

    runCatching {
      RamadanReminderHelper.scheduleRamadanReminders(
        context = context,
        settings = settings,
        nowMillis = nowMillis,
      )
    }

    OngoingCountdownNotificationHelper.updateOngoingNotification(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    // Keep paired Wear OS watches synchronized even when the ongoing status-bar notification is disabled.
    com.taha.azanquran.wear.WearOsSyncManager.syncScheduleFromSettingsAsync(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    if (settings.smartwatchMirrorEnabled &&
      com.taha.azanquran.wear.SmartwatchBridgeManager.shouldAutoMirrorAzan(context)
    ) {
      com.taha.azanquran.wear.SmartwatchBridgeManager.pushWatchScheduleNotification(
        context = context,
        settings = settings,
        forceNotify = false,
        nowMillis = nowMillis,
      )
    }
  }

  fun schedulePeriodicSpiritualReminder(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
    forceReset: Boolean = false,
  ) {
    AzanNotificationHelper.ensureChannels(context)
    val workManager = getWorkManagerOrNull(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val prefs = context.applicationContext.getSharedPreferences(PREFS_PERIODIC_GUARD, Context.MODE_PRIVATE)

    if (!settings.periodicReminderEnabled) {
      prefs.edit()
        .putLong(KEY_NEXT_PERIODIC_TRIGGER_MILLIS, 0L)
        .putInt(KEY_LAST_PERIODIC_INTERVAL_MIN, -1)
        .apply()
      workManager?.cancelUniqueWork(UNIQUE_WORK_PERIODIC_SPIRITUAL)
      cancelAlarmBroadcast(
        context,
        alarmManager,
        REQ_CODE_PERIODIC_SPIRITUAL,
        AzanAlarmReceiver.ACTION_PERIODIC_SPIRITUAL_ALERT,
      )
      return
    }

    val intervalMinutes = com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog
      .sanitizeIntervalMinutes(settings.periodicReminderIntervalMinutes)
    val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)

    val existingNextTrigger = prefs.getLong(KEY_NEXT_PERIODIC_TRIGGER_MILLIS, 0L)
    val previousInterval = prefs.getInt(KEY_LAST_PERIODIC_INTERVAL_MIN, -1)
    if (
      !forceReset &&
      previousInterval == intervalMinutes &&
      existingNextTrigger > 0L &&
      existingNextTrigger <= nowMillis &&
      nowMillis - existingNextTrigger <= PERIODIC_INFLIGHT_GRACE_MILLIS
    ) {
      // Trigger is currently due or in-flight; avoid overwriting activeExpected or re-arming a past alarm.
      return
    }
    val rawTriggerAtMillis = nowMillis + intervalMinutes * MINUTE_MILLIS
    val snappedTriggerAt = com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
      .nextAllowedEpochMillis(
        candidateMillis = rawTriggerAtMillis,
        timeZone = tz,
        activeStartMinute = settings.periodicReminderStartMinutes,
        activeEndMinute = settings.periodicReminderEndMinutes,
        sleepDndEnabled = settings.periodicReminderSleepDndEnabled,
        sleepStartMinute = settings.periodicReminderSleepStartMinutes,
        sleepEndMinute = settings.periodicReminderSleepEndMinutes,
      )
    val existingAllowed = if (existingNextTrigger > nowMillis) {
      val existingCal = Calendar.getInstance(tz).apply { timeInMillis = existingNextTrigger }
      val existingMinuteOfDay = existingCal.get(Calendar.HOUR_OF_DAY) * 60 + existingCal.get(Calendar.MINUTE)
      com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow.isAllowedAt(
        minuteOfDay = existingMinuteOfDay,
        activeStartMinute = settings.periodicReminderStartMinutes,
        activeEndMinute = settings.periodicReminderEndMinutes,
        sleepDndEnabled = settings.periodicReminderSleepDndEnabled,
        sleepStartMinute = settings.periodicReminderSleepStartMinutes,
        sleepEndMinute = settings.periodicReminderSleepEndMinutes,
      )
    } else {
      false
    }
    val triggerAt = if (
      !forceReset &&
      previousInterval == intervalMinutes &&
      existingAllowed &&
      existingNextTrigger <= snappedTriggerAt + 60_000L
    ) {
      existingNextTrigger
    } else {
      prefs.edit()
        .putLong(KEY_NEXT_PERIODIC_TRIGGER_MILLIS, snappedTriggerAt)
        .putInt(KEY_LAST_PERIODIC_INTERVAL_MIN, intervalMinutes)
        .apply()
      snappedTriggerAt
    }

    if (workManager != null) {
      val delayMillis = (triggerAt - nowMillis).coerceAtLeast(1_000L)
      val backupWork = OneTimeWorkRequestBuilder<PeriodicSpiritualReminderWorker>()
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        .setInputData(
          Data.Builder()
            .putBoolean(KEY_IS_TEST, false)
            .putLong(KEY_TRIGGER_AT_MILLIS, triggerAt)
            .build()
        )
        .addTag(TAG_PERIODIC_SPIRITUAL)
        .addTag(TAG_SPIRITUAL_REMINDER)
        .build()
      workManager.enqueueUniqueWork(
        UNIQUE_WORK_PERIODIC_SPIRITUAL,
        ExistingWorkPolicy.REPLACE,
        backupWork,
      )
    }

    if (alarmManager != null) {
      val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
        action = AzanAlarmReceiver.ACTION_PERIODIC_SPIRITUAL_ALERT
        putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, triggerAt)
      }
      val pending = PendingIntent.getBroadcast(
        context,
        REQ_CODE_PERIODIC_SPIRITUAL,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      scheduleExactOrIdleAlarm(
        context = context,
        alarmManager = alarmManager,
        triggerAtMillis = triggerAt,
        pending = pending,
      )
    }
  }

  private fun periodicMaxLateMillis(intervalMinutes: Int): Long =
    minOf(15L * MINUTE_MILLIS, (intervalMinutes * MINUTE_MILLIS) / 2L).coerceAtLeast(3L * MINUTE_MILLIS)

  suspend fun dispatchPeriodicSpiritualReminderNow(
    context: Context,
    isTest: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
    expectedTriggerAtMillis: Long = 0L,
  ) {
    val repo = SettingsRepository(context)
    val settings = runCatching { repo.settingsFlow.first() }.getOrNull() ?: return
    if (!isTest && !settings.periodicReminderEnabled) return

    if (!isTest) {
      val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
      val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
      val nowMinuteOfDay = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
      val allowedNow = com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow.isAllowedAt(
        minuteOfDay = nowMinuteOfDay,
        activeStartMinute = settings.periodicReminderStartMinutes,
        activeEndMinute = settings.periodicReminderEndMinutes,
        sleepDndEnabled = settings.periodicReminderSleepDndEnabled,
        sleepStartMinute = settings.periodicReminderSleepStartMinutes,
        sleepEndMinute = settings.periodicReminderSleepEndMinutes,
      )
      if (!allowedNow) {
        schedulePeriodicSpiritualReminder(
          context = context,
          settings = settings,
          nowMillis = nowMillis,
          forceReset = true,
        )
        return
      }
      val prefs = context.applicationContext.getSharedPreferences(PREFS_PERIODIC_GUARD, Context.MODE_PRIVATE)
      val intervalMinutes = com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog
        .sanitizeIntervalMinutes(settings.periodicReminderIntervalMinutes)
      val activeExpected = prefs.getLong(KEY_NEXT_PERIODIC_TRIGGER_MILLIS, 0L)
      if (expectedTriggerAtMillis > 0L) {
        if (activeExpected > 0L && kotlin.math.abs(activeExpected - expectedTriggerAtMillis) > 60_000L) {
          return
        }
        if (expectedTriggerAtMillis - nowMillis > EARLY_FIRE_TOLERANCE_MILLIS) {
          return
        }
        val maxLateMillis = periodicMaxLateMillis(intervalMinutes)
        if (nowMillis - expectedTriggerAtMillis > maxLateMillis) {
          schedulePeriodicSpiritualReminder(
            context = context,
            settings = settings,
            nowMillis = nowMillis,
            forceReset = true,
          )
          return
        }
      }
      val cooldownMillis = (intervalMinutes * MINUTE_MILLIS - 90_000L).coerceAtLeast(PERIODIC_DEDUP_WINDOW_MILLIS)
      val lastPosted = prefs.getLong(KEY_LAST_PERIODIC_POSTED_MILLIS, 0L)
      if (nowMillis - lastPosted in 0L until cooldownMillis) {
        return
      }
      val lastPostedTrigger = prefs.getLong(KEY_LAST_PERIODIC_TRIGGER_MILLIS, 0L)
      if (expectedTriggerAtMillis > 0L && lastPostedTrigger > 0L &&
        kotlin.math.abs(expectedTriggerAtMillis - lastPostedTrigger) <= 30_000L
      ) {
        return
      }
      prefs.edit()
        .putLong(KEY_LAST_PERIODIC_POSTED_MILLIS, nowMillis)
        .apply {
          if (expectedTriggerAtMillis > 0L) {
            putLong(KEY_LAST_PERIODIC_TRIGGER_MILLIS, expectedTriggerAtMillis)
          }
        }
        .apply()
    }

    val cursor = runCatching { repo.advancePeriodicReminderCursor() }.getOrDefault(settings.periodicReminderCursor)
    val showAyah = when (settings.periodicReminderMode) {
      com.taha.azanquran.domain.dhikr.PeriodicReminderMode.SALAWAT -> false
      com.taha.azanquran.domain.dhikr.PeriodicReminderMode.QURAN_AYAH -> true
      com.taha.azanquran.domain.dhikr.PeriodicReminderMode.BOTH_ALTERNATING -> (cursor % 2 == 1)
    }

    if (showAyah) {
      val ayahIndex = if (settings.periodicReminderMode == com.taha.azanquran.domain.dhikr.PeriodicReminderMode.BOTH_ALTERNATING) {
        cursor / 2
      } else {
        cursor
      }
      val ayah = com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog.ayahByIndex(ayahIndex)
      val localAudio = AzanNotificationHelper.resolveOrCachePeriodicAyahAudio(
        context = context,
        ayah = ayah,
        reciter = settings.periodicReminderReciter,
      )
      AzanNotificationHelper.showPeriodicQuranAyahNotification(
        context = context,
        ayah = ayah,
        reciter = settings.periodicReminderReciter,
        language = settings.language,
        localAudioFile = localAudio,
        playAudio = true,
        volumePercent = settings.periodicReminderVolumePercent,
      )
    } else {
      AzanNotificationHelper.showPeriodicSalawatNotification(
        context = context,
        language = settings.language,
        cursor = cursor,
        forcePlayAudio = isTest,
        volumePercent = settings.periodicReminderVolumePercent,
      )
    }

    if (!isTest) {
      schedulePeriodicSpiritualReminder(
        context = context,
        settings = settings,
        nowMillis = maxOf(nowMillis, expectedTriggerAtMillis + 1_000L),
        forceReset = true,
      )
    }
  }

  fun dispatchSeasonalRemindersIfEnabled(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    if (!settings.fridayKahfReminderEnabled && !settings.sunnahFastingReminderEnabled) return
    runCatching {
      val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
      val seasonalReminders = com.taha.azanquran.domain.prayer.SeasonalReminderEngine.evaluateForToday(
        nowMillis = nowMillis,
        timeZone = tz,
        hijriDayAdjustment = settings.hijriDayAdjustment,
      ).filter { reminder ->
        when (reminder.category) {
          com.taha.azanquran.domain.prayer.SeasonalReminderCategory.FRIDAY_KAHF ->
            settings.fridayKahfReminderEnabled
          else ->
            settings.sunnahFastingReminderEnabled
        }
      }
      seasonalReminders.firstOrNull()?.let { seasonal ->
        AzanNotificationHelper.showSeasonalReminderNotification(
          context = context,
          reminder = seasonal,
          language = settings.language,
        )
      }
    }
  }

  fun triggerImmediatePeriodicReminderTest(context: Context) {
    AzanNotificationHelper.ensureChannels(context)
    val workManager = getWorkManagerOrNull(context) ?: return
    val request = OneTimeWorkRequestBuilder<PeriodicSpiritualReminderWorker>()
      .setInputData(
        Data.Builder()
          .putBoolean(KEY_IS_TEST, true)
          .build()
      )
      .addTag("periodic_spiritual_test")
      .build()
    workManager.enqueueUniqueWork(
      "periodic_spiritual_test_work",
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  fun scheduleDailyInspirationReminder(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val workManager = getWorkManagerOrNull(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    if (!settings.dailyInspirationEnabled) {
      workManager?.cancelUniqueWork(UNIQUE_WORK_DAILY_INSPIRATION)
      markSlotDisabled(context, SLOT_DAILY_INSPIRATION)
      cancelAlarmBroadcast(context, alarmManager, REQ_CODE_DAILY_INSPIRATION, AzanAlarmReceiver.ACTION_DAILY_INSPIRATION_ALERT)
      return
    }
    val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
    val triggerAt = nextDailyOccurrenceMillis(
      hour = settings.dailyInspirationHour,
      minute = settings.dailyInspirationMinute,
      timeZone = tz,
      nowMillis = nowMillis,
    )
    recordScheduledSlot(context, SLOT_DAILY_INSPIRATION, triggerAt)

    if (workManager != null) {
      val delayMillis = (triggerAt - nowMillis).coerceAtLeast(1_000L)
      val request = OneTimeWorkRequestBuilder<DailyInspirationWorker>()
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        .setInputData(
          Data.Builder()
            .putLong(KEY_TRIGGER_AT_MILLIS, triggerAt)
            .putBoolean(KEY_IS_TEST, false)
            .build()
        )
        .addTag(TAG_SPIRITUAL_REMINDER)
        .build()
      workManager.enqueueUniqueWork(
        UNIQUE_WORK_DAILY_INSPIRATION,
        ExistingWorkPolicy.REPLACE,
        request,
      )
    }

    if (alarmManager != null) {
      val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
        action = AzanAlarmReceiver.ACTION_DAILY_INSPIRATION_ALERT
        putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, settings.language.code)
        putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, triggerAt)
      }
      val pending = PendingIntent.getBroadcast(
        context,
        REQ_CODE_DAILY_INSPIRATION,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      scheduleExactOrIdleAlarm(
        context = context,
        alarmManager = alarmManager,
        triggerAtMillis = triggerAt,
        pending = pending,
      )
    }
  }

  fun scheduleSpiritualReminders(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    AzanNotificationHelper.ensureChannels(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)

    // 1. Tahajjud (Last Third of the Night via batoulapps.adhan.SunnahTimes)
    if (settings.tahajjudReminderEnabled) {
      val yesterday = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -1)
      }
      val milestonesYesterday = PrayerTimesCalculator.calculateNightMilestones(settings, yesterday.time)
      val milestonesToday = PrayerTimesCalculator.calculateNightMilestones(settings, Date(nowMillis))
      val targetMilestones = when {
        milestonesYesterday.lastThirdMillis > nowMillis -> milestonesYesterday
        milestonesToday.lastThirdMillis > nowMillis -> milestonesToday
        else -> {
          val tomorrow = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
          }
          PrayerTimesCalculator.calculateNightMilestones(settings, tomorrow.time)
        }
      }
      val triggerAt = targetMilestones.lastThirdMillis
      recordScheduledSlot(context, SLOT_TAHAJJUD, triggerAt)
      if (alarmManager != null) {
        val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
          action = AzanAlarmReceiver.ACTION_TAHAJJUD_ALERT
          putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, targetMilestones.lastThirdFormatted)
          putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, settings.language.code)
          putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, triggerAt)
        }
        val pending = PendingIntent.getBroadcast(
          context,
          REQ_CODE_TAHAJJUD,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleExactOrIdleAlarm(context, alarmManager, triggerAt, pending)
      }
    } else {
      markSlotDisabled(context, SLOT_TAHAJJUD)
      cancelAlarmBroadcast(context, alarmManager, REQ_CODE_TAHAJJUD, AzanAlarmReceiver.ACTION_TAHAJJUD_ALERT)
    }

    // 2. Friday Surah Al-Kahf reminder (every Friday at 09:00 AM local time)
    if (settings.fridayKahfReminderEnabled) {
      val friCal = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 9)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        while (get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY || timeInMillis <= nowMillis) {
          add(Calendar.DAY_OF_YEAR, 1)
        }
      }
      val triggerAt = friCal.timeInMillis
      recordScheduledSlot(context, SLOT_FRIDAY_KAHF, triggerAt)
      if (alarmManager != null) {
        val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
          action = AzanAlarmReceiver.ACTION_FRIDAY_KAHF_ALERT
          putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, settings.language.code)
          putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, triggerAt)
        }
        val pending = PendingIntent.getBroadcast(
          context,
          REQ_CODE_FRIDAY_KAHF,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleExactOrIdleAlarm(context, alarmManager, triggerAt, pending)
      }
    } else {
      markSlotDisabled(context, SLOT_FRIDAY_KAHF)
      cancelAlarmBroadcast(context, alarmManager, REQ_CODE_FRIDAY_KAHF, AzanAlarmReceiver.ACTION_FRIDAY_KAHF_ALERT)
    }

    // 3. Duha prayer reminder (15 minutes after Sunrise)
    if (settings.duhaReminderEnabled) {
      val todaySched = PrayerTimesCalculator.calculateDailySchedule(settings, Date(nowMillis))
      val sunriseToday = todaySched.entries.firstOrNull { it.prayer == PrayerName.SUNRISE }
      val duhaOffsetMillis = 15L * MINUTE_MILLIS
      val triggerAt = if (sunriseToday != null && sunriseToday.epochMillis + duhaOffsetMillis > nowMillis) {
        sunriseToday.epochMillis + duhaOffsetMillis
      } else {
        val tomorrow = Calendar.getInstance(tz).apply {
          timeInMillis = nowMillis
          add(Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrowSched = PrayerTimesCalculator.calculateDailySchedule(settings, tomorrow.time)
        val sunriseTomorrow = tomorrowSched.entries.firstOrNull { it.prayer == PrayerName.SUNRISE }
        (sunriseTomorrow?.epochMillis ?: (nowMillis + DAY_MILLIS)) + duhaOffsetMillis
      }
      recordScheduledSlot(context, SLOT_DUHA, triggerAt)
      val duhaCal = Calendar.getInstance(tz).apply { timeInMillis = triggerAt }
      val duhaTimeText = if (settings.use24Hour) {
        String.format(java.util.Locale.US, "%02d:%02d", duhaCal.get(Calendar.HOUR_OF_DAY), duhaCal.get(Calendar.MINUTE))
      } else {
        val h12 = duhaCal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val amPm = if (duhaCal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
        String.format(java.util.Locale.US, "%d:%02d %s", h12, duhaCal.get(Calendar.MINUTE), amPm)
      }
      if (alarmManager != null) {
        val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
          action = AzanAlarmReceiver.ACTION_DUHA_ALERT
          putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, duhaTimeText)
          putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, settings.language.code)
          putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, triggerAt)
        }
        val pending = PendingIntent.getBroadcast(
          context,
          REQ_CODE_DUHA,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleExactOrIdleAlarm(context, alarmManager, triggerAt, pending)
      }
    } else {
      markSlotDisabled(context, SLOT_DUHA)
      cancelAlarmBroadcast(context, alarmManager, REQ_CODE_DUHA, AzanAlarmReceiver.ACTION_DUHA_ALERT)
    }

    // 4. Sunnah Fasting Eve reminder (20:00 the evening before Mon/Thu, White Days 13-15, Arafah, Ashura)
    if (settings.sunnahFastingReminderEnabled) {
      val nextFast = findNextSunnahFastingEve(
        nowMillis = nowMillis,
        timeZone = tz,
        hijriDayAdjustment = settings.hijriDayAdjustment,
      )
      if (nextFast != null) {
        recordScheduledSlot(context, SLOT_SUNNAH_FASTING, nextFast.triggerAtMillis)
      }
      if (alarmManager != null && nextFast != null) {
        val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
          action = AzanAlarmReceiver.ACTION_SUNNAH_FASTING_ALERT
          putExtra(AzanAlarmReceiver.EXTRA_OCCASION_AR, nextFast.occasionAr)
          putExtra(AzanAlarmReceiver.EXTRA_OCCASION_EN, nextFast.occasionEn)
          putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, settings.language.code)
          putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, nextFast.triggerAtMillis)
        }
        val pending = PendingIntent.getBroadcast(
          context,
          REQ_CODE_SUNNAH_FASTING,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleExactOrIdleAlarm(context, alarmManager, nextFast.triggerAtMillis, pending)
      }
    } else {
      markSlotDisabled(context, SLOT_SUNNAH_FASTING)
      cancelAlarmBroadcast(context, alarmManager, REQ_CODE_SUNNAH_FASTING, AzanAlarmReceiver.ACTION_SUNNAH_FASTING_ALERT)
    }
  }

  data class SunnahFastEveSchedule(
    val triggerAtMillis: Long,
    val occasionAr: String,
    val occasionEn: String,
  )

  fun findNextSunnahFastingEve(
    nowMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
    hijriDayAdjustment: Int = 0,
  ): SunnahFastEveSchedule? {
    val probe = Calendar.getInstance(timeZone).apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 20)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    for (dayOffset in 0..35) {
      val eveCal = (probe.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
      if (eveCal.timeInMillis <= nowMillis) continue
      val tomorrowCal = (eveCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
      val hijriTomorrow = com.taha.azanquran.domain.prayer.HijriDateConverter.gregorianToHijri(
        year = tomorrowCal.get(Calendar.YEAR),
        month = tomorrowCal.get(Calendar.MONTH) + 1,
        day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
        dayAdjustment = hijriDayAdjustment,
      )
      val dowTomorrow = tomorrowCal.get(Calendar.DAY_OF_WEEK)
      val occasion = when {
        hijriTomorrow.month == 12 && hijriTomorrow.day == 9 ->
          "يوم عرفة" to "Day of Arafah (9 Dhul Hijjah)"
        hijriTomorrow.month == 1 && hijriTomorrow.day == 10 ->
          "يوم عاشوراء" to "Day of Ashura (10 Muharram)"
        hijriTomorrow.day in 13..15 ->
          "أيام البيض (${hijriTomorrow.day} هـ)" to "White Days (${hijriTomorrow.day} Hijri)"
        dowTomorrow == Calendar.MONDAY ->
          "صيام يوم الإثنين" to "Monday Sunnah Fast"
        dowTomorrow == Calendar.THURSDAY ->
          "صيام يوم الخميس" to "Thursday Sunnah Fast"
        else -> null
      }
      if (occasion != null) {
        return SunnahFastEveSchedule(
          triggerAtMillis = eveCal.timeInMillis,
          occasionAr = occasion.first,
          occasionEn = occasion.second,
        )
      }
    }
    return null
  }

  fun scheduleSnoozeReminder(
    context: Context,
    prayer: PrayerName,
    formattedTime: String,
    cityName: String,
    sound: AdhanSound,
    minutes: Int = 5,
    volumePercent: Int = 100,
    language: AppLanguage = AppLanguage.EN,
  ) {
    val delayMins = minutes.coerceIn(1, 15).toLong()
    val triggerAtMillis = System.currentTimeMillis() + delayMins * MINUTE_MILLIS
    val snoozeConfig = PrayerReminderConfig(
      prayerName = prayer,
      sound = sound,
      volumePercent = volumePercent.coerceIn(0, 100),
    )
    recordScheduledSlot(context, prayerSlotKey(prayer, PrayerAlertStage.AT_PRAYER, isSnooze = true), triggerAtMillis)

    // Primary: AlarmClock wakeup so a 5-minute prayer snooze rings punctually even under Doze mode.
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    scheduleAlarmBroadcast(
      context = context,
      alarmManager = alarmManager,
      requestCode = REQ_CODE_SNOOZE_BASE + prayer.ordinal,
      action = AzanAlarmReceiver.ACTION_PRAYER_ALERT,
      prayer = prayer,
      formattedTime = formattedTime,
      cityName = cityName,
      config = snoozeConfig,
      stage = PrayerAlertStage.AT_PRAYER,
      stageMinutes = 0,
      triggerAtMillis = triggerAtMillis,
      autoSilent = false,
      silentDurationMinutes = 0,
      language = language,
      isSnooze = true,
      useAlarmClock = true,
    )

    // Backup: WorkManager fallback (occurrence + registry dedup prevents any double trigger).
    val workManager = getWorkManagerOrNull(context) ?: return
    val request = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
      .setInitialDelay(delayMins, TimeUnit.MINUTES)
      .setInputData(
        buildPrayerData(
          prayer = prayer,
          formattedTime = formattedTime,
          cityName = cityName,
          config = snoozeConfig,
          triggerAtMillis = triggerAtMillis,
          stage = PrayerAlertStage.AT_PRAYER,
          stageMinutes = 0,
          isTest = false,
          isSnooze = true,
        )
      )
      .addTag(TAG_PRAYER_NOTIFICATION)
      .build()
    workManager.enqueueUniqueWork(
      uniqueSnoozeWorkName(prayer),
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  fun scheduleAthkarReminders(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    AzanNotificationHelper.ensureChannels(context)
    val workManager = getWorkManagerOrNull(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)

    scheduleSingleAthkarSlot(
      context = context,
      workManager = workManager,
      alarmManager = alarmManager,
      enabled = settings.morningAthkarEnabled,
      hour = settings.morningAthkarHour,
      minute = settings.morningAthkarMinute,
      isMorning = true,
      slotKey = SLOT_MORNING_ATHKAR,
      workName = UNIQUE_WORK_MORNING_ATHKAR,
      requestCode = REQ_CODE_MORNING_ATHKAR,
      action = AzanAlarmReceiver.ACTION_MORNING_ATHKAR_ALERT,
      language = settings.language,
      timeZone = tz,
      nowMillis = nowMillis,
    )

    scheduleSingleAthkarSlot(
      context = context,
      workManager = workManager,
      alarmManager = alarmManager,
      enabled = settings.eveningAthkarEnabled,
      hour = settings.eveningAthkarHour,
      minute = settings.eveningAthkarMinute,
      isMorning = false,
      slotKey = SLOT_EVENING_ATHKAR,
      workName = UNIQUE_WORK_EVENING_ATHKAR,
      requestCode = REQ_CODE_EVENING_ATHKAR,
      action = AzanAlarmReceiver.ACTION_EVENING_ATHKAR_ALERT,
      language = settings.language,
      timeZone = tz,
      nowMillis = nowMillis,
    )
  }

  private fun scheduleSingleAthkarSlot(
    context: Context,
    workManager: WorkManager?,
    alarmManager: AlarmManager?,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    isMorning: Boolean,
    slotKey: String,
    workName: String,
    requestCode: Int,
    action: String,
    language: AppLanguage,
    timeZone: TimeZone,
    nowMillis: Long,
  ) {
    if (!enabled) {
      workManager?.cancelUniqueWork(workName)
      markSlotDisabled(context, slotKey)
      cancelAlarmBroadcast(context, alarmManager, requestCode, action)
      return
    }
    val triggerAt = nextDailyOccurrenceMillis(hour, minute, timeZone, nowMillis)
    recordScheduledSlot(context, slotKey, triggerAt)
    if (workManager != null) {
      val delayMillis = (triggerAt - nowMillis).coerceAtLeast(1_000L)
      val req = OneTimeWorkRequestBuilder<AthkarNotificationWorker>()
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        .setInputData(
          Data.Builder()
            .putBoolean(KEY_ATHKAR_IS_MORNING, isMorning)
            .putBoolean(KEY_IS_TEST, false)
            .putLong(KEY_TRIGGER_AT_MILLIS, triggerAt)
            .putString(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, language.code)
            .build()
        )
        .addTag(TAG_ATHKAR_REMINDER)
        .build()
      workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, req)
    }

    if (alarmManager != null) {
      val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
        this.action = action
        putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, language.code)
        putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, triggerAt)
      }
      val pending = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      scheduleExactOrIdleAlarm(context, alarmManager, triggerAt, pending)
    }
  }

  fun nextDailyOccurrenceMillis(
    hour: Int,
    minute: Int,
    timeZone: TimeZone = TimeZone.getDefault(),
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    val cal = Calendar.getInstance(timeZone).apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
      set(Calendar.MINUTE, minute.coerceIn(0, 59))
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMillis) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return cal.timeInMillis
  }

  fun triggerImmediateTestAlert(
    context: Context,
    prayer: PrayerName,
    formattedTime: String,
    cityName: String,
    config: PrayerReminderConfig,
    stage: PrayerAlertStage = PrayerAlertStage.AT_PRAYER,
    stageMinutes: Int = when (stage) {
      PrayerAlertStage.PRE_15_MIN -> config.preAzanMinutes
      PrayerAlertStage.IQAMAH_15_MIN -> config.iqamaDelayMinutes
      PrayerAlertStage.AT_PRAYER -> config.offsetMinutes
    },
    preReminderVolumePercent: Int = 100,
    iqamahVolumePercent: Int = 100,
    useFajrTathweebPreAlert: Boolean = false,
  ) {
    AzanNotificationHelper.ensureChannels(context)
    val workManager = getWorkManagerOrNull(context) ?: return
    val request = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
      .setInputData(
        buildPrayerData(
          prayer = prayer,
          formattedTime = formattedTime,
          cityName = cityName,
          config = config,
          triggerAtMillis = System.currentTimeMillis(),
          stage = stage,
          stageMinutes = stageMinutes,
          isTest = true,
          preReminderVolumePercent = preReminderVolumePercent,
          iqamahVolumePercent = iqamahVolumePercent,
          useFajrTathweebPreAlert = useFajrTathweebPreAlert,
        )
      )
      .addTag("prayer_test_${prayer.name.lowercase()}_${stage.name.lowercase()}")
      .build()
    workManager.enqueueUniqueWork(
      "prayer_test_alert_${prayer.name.lowercase()}_${stage.name.lowercase()}",
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  /**
   * Schedules a one-shot exact alarm [delaySeconds] seconds in the future through the exact same
   * [AzanAlarmReceiver] -> [AzanPlaybackForegroundService] / [FullScreenAzanActivity] pipeline
   * used by real prayers so users can lock their screen and verify reliability.
   */
  fun scheduleLockScreenTestAzan(
    context: Context,
    delaySeconds: Int = 10,
    settings: UserAppSettings? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    val appCtx = context.applicationContext
    AzanNotificationHelper.ensureChannels(appCtx)
    val clampedDelay = delaySeconds.coerceIn(3, 60)
    val triggerAtMillis = nowMillis + clampedDelay * 1_000L
    val language = settings?.language ?: AppLanguage.EN
    val sampleConfig = settings?.reminderConfigs?.get(PrayerName.DHUHR)
      ?: PrayerReminderConfig(PrayerName.DHUHR)
    val formattedTime = java.text.SimpleDateFormat(
      if (settings?.use24Hour == true) "HH:mm" else "h:mm a",
      java.util.Locale.getDefault(),
    ).format(Date(triggerAtMillis))

    val intent = Intent(appCtx, AzanAlarmReceiver::class.java).apply {
      action = AzanAlarmReceiver.ACTION_PRAYER_ALERT
      putExtra(AzanAlarmReceiver.EXTRA_ALERT_STAGE, PrayerAlertStage.AT_PRAYER.name)
      putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, PrayerName.DHUHR.name)
      putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, formattedTime)
      putExtra(AzanAlarmReceiver.EXTRA_CITY_NAME, settings?.activeCity?.name ?: "Lock-Screen Test")
      putExtra(AzanAlarmReceiver.EXTRA_ALERT_MODE, AlertMode.FULL_ADHAN.key)
      putExtra(AzanAlarmReceiver.EXTRA_SOUND, sampleConfig.sound.key)
      putExtra(AzanAlarmReceiver.EXTRA_OFFSET_MIN, 0)
      putExtra(AzanAlarmReceiver.EXTRA_FULL_SCREEN_AZAN, true)
      putExtra(AzanAlarmReceiver.EXTRA_VOLUME_PERCENT, sampleConfig.volumePercent.coerceIn(40, 100))
      putExtra(
        AzanAlarmReceiver.EXTRA_CUSTOM_AZAN_URI,
        sampleConfig.customSoundUri?.takeIf { it.isNotBlank() } ?: settings?.customAzanUri,
      )
      putExtra(AzanAlarmReceiver.EXTRA_FADE_IN_AZAN, settings?.fadeInAzanEnabled ?: true)
      putExtra(AzanAlarmReceiver.EXTRA_FLIP_TO_SILENCE, settings?.flipToSilenceEnabled ?: true)
      putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, language.code)
      putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, triggerAtMillis)
      putExtra(AzanAlarmReceiver.EXTRA_IS_TEST, true)
    }

    val pending = PendingIntent.getBroadcast(
      appCtx,
      REQ_CODE_LOCKSCREEN_TEST,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    if (alarmManager != null) {
      scheduleExactOrIdleAlarm(appCtx, alarmManager, triggerAtMillis, pending)
    }
    return triggerAtMillis
  }

  fun cancelLockScreenTestAzan(context: Context) {
    val appCtx = context.applicationContext
    val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    cancelAlarmBroadcast(appCtx, am, REQ_CODE_LOCKSCREEN_TEST, AzanAlarmReceiver.ACTION_PRAYER_ALERT)
  }

  private const val REQ_CODE_LOCKSCREEN_TEST = 9910

  fun ensurePeriodicRescheduler(context: Context) {
    val workManager = getWorkManagerOrNull(context) ?: return
    val periodic = PeriodicWorkRequestBuilder<PrayerDailyRescheduleWorker>(24L, TimeUnit.HOURS)
      .setInitialDelay(12L, TimeUnit.HOURS)
      .addTag(TAG_PRAYER_NOTIFICATION)
      .build()
    workManager.enqueueUniquePeriodicWork(
      DAILY_RESCHEDULE_WORK_NAME,
      ExistingPeriodicWorkPolicy.KEEP,
      periodic,
    )
    MissedPrayerCatchUpWorker.ensureScheduled(context)
  }

  fun cancelPrayer(context: Context, prayer: PrayerName) {
    val wm = getWorkManagerOrNull(context)
    wm?.cancelUniqueWork(uniqueWorkName(prayer))
    wm?.cancelUniqueWork(uniquePreWorkName(prayer))
    wm?.cancelUniqueWork(uniqueIqamahWorkName(prayer))
    wm?.cancelUniqueWork(uniqueSnoozeWorkName(prayer))
    markSlotDisabled(context, prayerSlotKey(prayer, PrayerAlertStage.AT_PRAYER))
    markSlotDisabled(context, prayerSlotKey(prayer, PrayerAlertStage.PRE_15_MIN))
    markSlotDisabled(context, prayerSlotKey(prayer, PrayerAlertStage.IQAMAH_15_MIN))
    markSlotDisabled(context, prayerSlotKey(prayer, PrayerAlertStage.AT_PRAYER, isSnooze = true))
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    cancelAlarmBroadcast(context, am, REQ_CODE_MAIN_BASE + prayer.ordinal, AzanAlarmReceiver.ACTION_PRAYER_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_PRE_BASE + prayer.ordinal, AzanAlarmReceiver.ACTION_PRE_AZAN_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_IQAMAH_BASE + prayer.ordinal, AzanAlarmReceiver.ACTION_IQAMAH_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_SNOOZE_BASE + prayer.ordinal, AzanAlarmReceiver.ACTION_PRAYER_ALERT)
  }

  fun cancelAll(context: Context) {
    val workManager = getWorkManagerOrNull(context)
    workManager?.cancelAllWorkByTag(TAG_PRAYER_NOTIFICATION)
    workManager?.cancelAllWorkByTag(TAG_PRE_REMINDER)
    workManager?.cancelAllWorkByTag(TAG_IQAMAH_REMINDER)
    workManager?.cancelAllWorkByTag(TAG_ATHKAR_REMINDER)
    workManager?.cancelUniqueWork(UNIQUE_WORK_MORNING_ATHKAR)
    workManager?.cancelUniqueWork(UNIQUE_WORK_EVENING_ATHKAR)
    workManager?.cancelUniqueWork(UNIQUE_WORK_DAILY_INSPIRATION)
    workManager?.cancelUniqueWork(UNIQUE_WORK_PERIODIC_SPIRITUAL)
    workManager?.cancelAllWorkByTag(TAG_PERIODIC_SPIRITUAL)
    workManager?.cancelUniqueWork(DAILY_RESCHEDULE_WORK_NAME)
    workManager?.cancelUniqueWork(MissedPrayerCatchUpWorker.UNIQUE_WORK_NAME)
    workManager?.pruneWork()
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    PrayerName.entries.forEach { prayer ->
      cancelAlarmBroadcast(context, am, REQ_CODE_MAIN_BASE + prayer.ordinal, AzanAlarmReceiver.ACTION_PRAYER_ALERT)
      cancelAlarmBroadcast(context, am, REQ_CODE_PRE_BASE + prayer.ordinal, AzanAlarmReceiver.ACTION_PRE_AZAN_ALERT)
      cancelAlarmBroadcast(context, am, REQ_CODE_IQAMAH_BASE + prayer.ordinal, AzanAlarmReceiver.ACTION_IQAMAH_ALERT)
      cancelAlarmBroadcast(context, am, REQ_CODE_SNOOZE_BASE + prayer.ordinal, AzanAlarmReceiver.ACTION_PRAYER_ALERT)
    }
    cancelAlarmBroadcast(context, am, REQ_CODE_MORNING_ATHKAR, AzanAlarmReceiver.ACTION_MORNING_ATHKAR_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_EVENING_ATHKAR, AzanAlarmReceiver.ACTION_EVENING_ATHKAR_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_TAHAJJUD, AzanAlarmReceiver.ACTION_TAHAJJUD_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_FRIDAY_KAHF, AzanAlarmReceiver.ACTION_FRIDAY_KAHF_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_PERIODIC_SPIRITUAL, AzanAlarmReceiver.ACTION_PERIODIC_SPIRITUAL_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_DUHA, AzanAlarmReceiver.ACTION_DUHA_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_SUNNAH_FASTING, AzanAlarmReceiver.ACTION_SUNNAH_FASTING_ALERT)
    cancelAlarmBroadcast(context, am, REQ_CODE_DAILY_INSPIRATION, AzanAlarmReceiver.ACTION_DAILY_INSPIRATION_ALERT)
    context.applicationContext
      .getSharedPreferences(PREFS_SCHEDULE_REGISTRY, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .apply()
    context.applicationContext
      .getSharedPreferences(PREFS_PERIODIC_GUARD, Context.MODE_PRIVATE)
      .edit()
      .remove(KEY_NEXT_PERIODIC_TRIGGER_MILLIS)
      .remove(KEY_LAST_PERIODIC_INTERVAL_MIN)
      .remove(KEY_LAST_PERIODIC_POSTED_MILLIS)
      .remove(KEY_LAST_PERIODIC_TRIGGER_MILLIS)
      .apply()
    OngoingCountdownNotificationHelper.cancelOngoingNotification(context)
    AutoSilentDndManager.cancelScheduledRestore(context)
    runCatching {
      PrayerTrackerReminderHelper.cancelEveningReminder(context)
    }
    runCatching {
      RamadanReminderHelper.cancelRamadanReminders(context)
    }
  }

  private fun buildPrayerData(
    prayer: PrayerName,
    formattedTime: String,
    cityName: String,
    config: PrayerReminderConfig,
    triggerAtMillis: Long,
    stage: PrayerAlertStage,
    stageMinutes: Int,
    isTest: Boolean,
    smartFajrChallengeEnabled: Boolean = false,
    preReminderVolumePercent: Int = 100,
    iqamahVolumePercent: Int = 100,
    useFajrTathweebPreAlert: Boolean = false,
    isSnooze: Boolean = false,
  ): Data = Data.Builder()
    .putString(KEY_PRAYER_ENUM, prayer.name)
    .putString(KEY_PRAYER_LABEL, prayer.key)
    .putString(KEY_FORMATTED_TIME, formattedTime)
    .putString(KEY_CITY_NAME, cityName)
    .putString(KEY_ALERT_MODE, config.alertMode.key)
    .putString(KEY_SOUND, config.sound.key)
    .putInt(KEY_OFFSET_MIN, config.offsetMinutes)
    .putLong(KEY_TRIGGER_AT_MILLIS, triggerAtMillis)
    .putString(KEY_ALERT_STAGE, stage.name)
    .putInt(KEY_STAGE_MINUTES, stageMinutes)
    .putBoolean(KEY_IS_TEST, isTest)
    .putBoolean(KEY_IS_SNOOZE, isSnooze)
    .putInt(KEY_VOLUME_PERCENT, config.volumePercent.coerceIn(0, 100))
    .putInt(KEY_PRE_REMINDER_VOLUME, preReminderVolumePercent.coerceIn(0, 100))
    .putInt(KEY_IQAMAH_VOLUME, iqamahVolumePercent.coerceIn(0, 100))
    .putBoolean(KEY_USE_FAJR_TATHWEEB, useFajrTathweebPreAlert)
    .putBoolean(KEY_SMART_FAJR_CHALLENGE, smartFajrChallengeEnabled)
    .build()

  private fun getWorkManagerOrNull(context: Context): WorkManager? =
    runCatching { WorkManager.getInstance(context) }.getOrNull()

  private const val EARLY_FIRE_TOLERANCE_MILLIS = 30_000L
  private const val PERIODIC_INFLIGHT_GRACE_MILLIS = 2L * 60_000L
  private const val MINUTE_MILLIS = 60_000L
  private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
}
