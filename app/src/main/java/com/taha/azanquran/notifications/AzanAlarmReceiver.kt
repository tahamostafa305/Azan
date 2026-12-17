package com.taha.azanquran.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.taha.azanquran.data.local.AlertVolumePrefs
import com.taha.azanquran.data.local.LocalWorshipRepository
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.diagnostics.AppCrashReporter
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.localization.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale

class AzanAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      ACTION_PRE_AZAN_ALERT -> handlePreAzanAlert(context, intent)
      ACTION_IQAMAH_ALERT -> handleIqamahAlert(context, intent)
      ACTION_MORNING_ATHKAR_ALERT -> handleAthkarAlert(context, intent, isMorning = true)
      ACTION_EVENING_ATHKAR_ALERT -> handleAthkarAlert(context, intent, isMorning = false)
      ACTION_TAHAJJUD_ALERT -> {
        val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
        if (PrayerNotificationService.shouldFireScheduledEvent(
            context = context,
            slotKey = PrayerNotificationService.SLOT_TAHAJJUD,
            kind = PrayerNotificationService.ScheduleSlotKind.TAHAJJUD,
            triggerAtMillis = triggerAtMillis,
          )
        ) {
          val lang = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
          val timeText = intent.getStringExtra(EXTRA_FORMATTED_TIME).orEmpty()
          AzanNotificationHelper.showTahajjudNotification(
            context = context,
            formattedTime = timeText,
            language = lang,
            scheduledTriggerAtMillis = triggerAtMillis,
          )
        }
        rescheduleAsync(context, "AzanAlarmReceiver.tahajjudReschedule", triggerAtMillis)
      }
      ACTION_FRIDAY_KAHF_ALERT -> {
        val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
        if (PrayerNotificationService.shouldFireScheduledEvent(
            context = context,
            slotKey = PrayerNotificationService.SLOT_FRIDAY_KAHF,
            kind = PrayerNotificationService.ScheduleSlotKind.FRIDAY_KAHF,
            triggerAtMillis = triggerAtMillis,
          )
        ) {
          val lang = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
          AzanNotificationHelper.showFridayKahfNotification(
            context = context,
            language = lang,
            scheduledTriggerAtMillis = triggerAtMillis,
          )
        }
        rescheduleAsync(context, "AzanAlarmReceiver.kahfReschedule", triggerAtMillis)
      }
      ACTION_DUHA_ALERT -> {
        val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
        if (PrayerNotificationService.shouldFireScheduledEvent(
            context = context,
            slotKey = PrayerNotificationService.SLOT_DUHA,
            kind = PrayerNotificationService.ScheduleSlotKind.DUHA,
            triggerAtMillis = triggerAtMillis,
          )
        ) {
          val lang = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
          val timeText = intent.getStringExtra(EXTRA_FORMATTED_TIME).orEmpty()
          AzanNotificationHelper.showDuhaNotification(
            context = context,
            formattedTime = timeText,
            language = lang,
            scheduledTriggerAtMillis = triggerAtMillis,
          )
        }
        rescheduleAsync(context, "AzanAlarmReceiver.duhaReschedule", triggerAtMillis)
      }
      ACTION_SUNNAH_FASTING_ALERT -> {
        val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
        if (PrayerNotificationService.shouldFireScheduledEvent(
            context = context,
            slotKey = PrayerNotificationService.SLOT_SUNNAH_FASTING,
            kind = PrayerNotificationService.ScheduleSlotKind.SUNNAH_FASTING,
            triggerAtMillis = triggerAtMillis,
          )
        ) {
          val lang = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
          val occasionAr = intent.getStringExtra(EXTRA_OCCASION_AR).orEmpty().ifBlank { "صيام نافلة" }
          val occasionEn = intent.getStringExtra(EXTRA_OCCASION_EN).orEmpty().ifBlank { "Sunnah Fast" }
          AzanNotificationHelper.showSunnahFastingNotification(
            context = context,
            occasionAr = occasionAr,
            occasionEn = occasionEn,
            language = lang,
            scheduledTriggerAtMillis = triggerAtMillis,
          )
        }
        rescheduleAsync(context, "AzanAlarmReceiver.fastingReschedule", triggerAtMillis)
      }
      ACTION_DAILY_INSPIRATION_ALERT -> {
        PrayerNotificationService.cancelBackupWork(context, PrayerNotificationService.UNIQUE_WORK_DAILY_INSPIRATION)
        val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
        val shouldFire = PrayerNotificationService.shouldFireScheduledEvent(
          context = context,
          slotKey = PrayerNotificationService.SLOT_DAILY_INSPIRATION,
          kind = PrayerNotificationService.ScheduleSlotKind.DAILY_INSPIRATION,
          triggerAtMillis = triggerAtMillis,
        )
        val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
        trackIoJob {
          try {
            val liveSettings = runCatching {
              com.taha.azanquran.data.local.SettingsRepository(context).settingsFlow.first()
            }.getOrNull()
            if (shouldFire && liveSettings?.dailyInspirationEnabled != false) {
              val lang = liveSettings?.language ?: AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
              val tz = liveSettings?.activeCity?.timeZoneId?.let { java.util.TimeZone.getTimeZone(it) }
                ?: java.util.TimeZone.getDefault()
              val dayOfYear = java.util.Calendar.getInstance(tz).get(java.util.Calendar.DAY_OF_YEAR)
              val item = com.taha.azanquran.domain.dhikr.DailyInspirationCatalog.forDayOfYear(dayOfYear)
              AzanNotificationHelper.showDailyInspirationNotification(
                context = context,
                item = item,
                language = lang,
                scheduledTriggerAtMillis = triggerAtMillis,
              )
            }
            PrayerNotificationService.scheduleFromStoredSettings(
              context = context,
              nowMillis = effectiveRescheduleNow(triggerAtMillis),
            )
          } catch (err: Throwable) {
            AppCrashReporter.recordNonFatal(context, "AzanAlarmReceiver.dailyInspiration", err)
          } finally {
            pendingResult?.finish()
          }
        }
      }
      ACTION_RESTORE_RINGER -> {
        AutoSilentDndManager.restorePreviousRingerMode(context)
      }
      ACTION_STOP_PERIODIC_AUDIO -> {
        AzanNotificationHelper.stopPeriodicReminderAudio()
      }
      AzanPlaybackForegroundService.ACTION_STOP_AZAN -> {
        AzanNotificationHelper.silenceAllAzanAlerts(context)
      }
      AzanPlaybackForegroundService.ACTION_SNOOZE_AZAN -> {
        val rawPrayer = intent.getStringExtra(AzanPlaybackForegroundService.EXTRA_PRAYER_ENUM) ?: PrayerName.DHUHR.name
        val prayer = resolvePrayerEnum(rawPrayer) ?: PrayerName.DHUHR
        val formattedTime = intent.getStringExtra(AzanPlaybackForegroundService.EXTRA_FORMATTED_TIME).orEmpty()
        val cityName = intent.getStringExtra(AzanPlaybackForegroundService.EXTRA_CITY_NAME).orEmpty()
        val sound = AdhanSound.fromKey(intent.getStringExtra(AzanPlaybackForegroundService.EXTRA_SOUND))
        val volumePercent = intent.getIntExtra(AzanPlaybackForegroundService.EXTRA_VOLUME_PERCENT, 100).coerceIn(0, 100)
        val language = AppLanguage.fromCode(intent.getStringExtra(AzanPlaybackForegroundService.EXTRA_LANGUAGE_CODE))
        PrayerNotificationService.scheduleSnoozeReminder(
          context = context.applicationContext,
          prayer = prayer,
          formattedTime = formattedTime,
          cityName = cityName,
          sound = sound,
          minutes = 5,
          volumePercent = volumePercent,
          language = language,
        )
        AzanNotificationHelper.silenceAllAzanAlerts(
          context = context,
          prayerName = prayer.name,
          formattedTime = formattedTime,
        )
      }
      ACTION_SILENCE_AZAN_FROM_WEAR -> {
        AzanNotificationHelper.silenceAllAzanAlerts(
          context = context,
          prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME).orEmpty(),
          formattedTime = intent.getStringExtra(EXTRA_FORMATTED_TIME).orEmpty(),
          cancelNotificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1),
        )
      }
      ACTION_SYNC_WATCH_CARD -> {
        val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
        trackIoJob {
          try {
            val settings = com.taha.azanquran.data.local.SettingsRepository(context).settingsFlow.first()
            com.taha.azanquran.wear.SmartwatchBridgeManager.syncAllConnectedSmartwatches(
              context = context,
              settings = settings,
              pushWatchCard = true,
            )
          } catch (err: Throwable) {
            AppCrashReporter.recordNonFatal(context, "AzanAlarmReceiver.syncWatchCard", err)
          } finally {
            pendingResult?.finish()
          }
        }
      }
      ACTION_MARK_PRAYER_DONE -> {
        handleMarkPrayerDone(context, intent)
      }
      PrayerTrackerReminderHelper.ACTION_PRAYER_TRACKER_REMINDER -> {
        val appCtx = context.applicationContext
        val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
        trackIoJob {
          try {
            PrayerTrackerReminderHelper.onAlarmFired(appCtx)
          } catch (err: Throwable) {
            AppCrashReporter.recordNonFatal(appCtx, "AzanAlarmReceiver.prayerTrackerReminder", err)
          } finally {
            pendingResult?.finish()
          }
        }
      }
      RamadanReminderHelper.ACTION_MUSAHARATI_ALERT -> {
        val appCtx = context.applicationContext
        val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
        trackIoJob {
          try {
            val settings = com.taha.azanquran.data.local.SettingsRepository(appCtx).settingsFlow.first()
            RamadanReminderHelper.onMusaharatiFired(appCtx, settings)
            RamadanReminderHelper.scheduleRamadanReminders(
              context = appCtx,
              settings = settings,
              nowMillis = System.currentTimeMillis() + 60_000L,
            )
          } catch (err: Throwable) {
            AppCrashReporter.recordNonFatal(appCtx, "AzanAlarmReceiver.musaharatiAlert", err)
          } finally {
            pendingResult?.finish()
          }
        }
      }
      RamadanReminderHelper.ACTION_LAYLAT_AL_QADR_ALERT -> {
        val appCtx = context.applicationContext
        val oddNight = intent.getIntExtra(RamadanReminderHelper.EXTRA_ODD_NIGHT, 0)
        val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
        trackIoJob {
          try {
            val settings = com.taha.azanquran.data.local.SettingsRepository(appCtx).settingsFlow.first()
            RamadanReminderHelper.onLaylatAlQadrFired(appCtx, settings, oddNight)
            RamadanReminderHelper.scheduleRamadanReminders(
              context = appCtx,
              settings = settings,
              nowMillis = System.currentTimeMillis() + 60_000L,
            )
          } catch (err: Throwable) {
            AppCrashReporter.recordNonFatal(appCtx, "AzanAlarmReceiver.laylatAlQadrAlert", err)
          } finally {
            pendingResult?.finish()
          }
        }
      }
      ACTION_PERIODIC_SPIRITUAL_ALERT -> {
        PrayerNotificationService.cancelBackupWork(context, PrayerNotificationService.UNIQUE_WORK_PERIODIC_SPIRITUAL)
        val expectedTriggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
        val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
        trackIoJob {
          try {
            PrayerNotificationService.dispatchPeriodicSpiritualReminderNow(
              context = context,
              isTest = false,
              expectedTriggerAtMillis = expectedTriggerAt,
            )
          } catch (err: Throwable) {
            AppCrashReporter.recordNonFatal(context, "AzanAlarmReceiver.periodicSpiritual", err)
          } finally {
            pendingResult?.finish()
          }
        }
      }
      ACTION_PRAYER_ALERT -> {
        val stage = intent.getStringExtra(EXTRA_ALERT_STAGE)
        when (stage) {
          PrayerAlertStage.PRE_15_MIN.name -> handlePreAzanAlert(context, intent)
          PrayerAlertStage.IQAMAH_15_MIN.name -> handleIqamahAlert(context, intent)
          else -> handleAtPrayerAlert(context, intent)
        }
      }
    }
  }

  private fun handleAtPrayerAlert(context: Context, intent: Intent) {
    val rawPrayer = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Prayer"
    val prayerEnum = resolvePrayerEnum(rawPrayer)
    val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
    val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)
    val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
    if (!isTest && prayerEnum != null) {
      val workToCancel = if (isSnooze) {
        PrayerNotificationService.uniqueSnoozeWorkName(prayerEnum)
      } else {
        PrayerNotificationService.uniqueWorkName(prayerEnum)
      }
      PrayerNotificationService.cancelBackupWork(context, workToCancel)
    }

    val shouldFire = if (!isTest && prayerEnum != null) {
      PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = PrayerNotificationService.prayerSlotKey(prayerEnum, PrayerAlertStage.AT_PRAYER, isSnooze),
        kind = if (isSnooze) {
          PrayerNotificationService.ScheduleSlotKind.SNOOZE
        } else {
          PrayerNotificationService.ScheduleSlotKind.AT_PRAYER
        },
        triggerAtMillis = triggerAtMillis,
      )
    } else {
      true
    }

    val formattedTime = intent.getStringExtra(EXTRA_FORMATTED_TIME) ?: ""
    val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: ""
    val mode = AlertMode.fromKey(intent.getStringExtra(EXTRA_ALERT_MODE))
    val sound = AdhanSound.fromKey(intent.getStringExtra(EXTRA_SOUND))
    val offset = intent.getIntExtra(EXTRA_OFFSET_MIN, 0)
    val fullScreenAzan = intent.getBooleanExtra(EXTRA_FULL_SCREEN_AZAN, false)
    val volumePercent = intent.getIntExtra(EXTRA_VOLUME_PERCENT, 100).coerceIn(0, 100)
    val customAzanUri = intent.getStringExtra(EXTRA_CUSTOM_AZAN_URI)
    val fadeInAzan = intent.getBooleanExtra(EXTRA_FADE_IN_AZAN, true)
    val flipToSilence = intent.getBooleanExtra(EXTRA_FLIP_TO_SILENCE, true)
    val smartFajrChallenge = intent.getBooleanExtra(EXTRA_SMART_FAJR_CHALLENGE, false)
    val language = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
    val strings = stringsFor(language)
    val displayPrayer = prayerEnum?.let { strings.prayerLabel(it) } ?: rawPrayer
    val silentDuration = intent.getIntExtra(EXTRA_SILENT_DURATION_MIN, 20)

    if (shouldFire) {
      AzanNotificationHelper.showPrayerNotification(
        context = context,
        prayerName = displayPrayer,
        formattedTime = formattedTime,
        cityName = cityName,
        mode = mode,
        sound = sound,
        offsetMinutes = offset,
        soundDisplayLabel = strings.soundLabel(sound),
        notificationId = if (isTest) 2199 else (prayerEnum?.let { 2100 + it.ordinal } ?: rawPrayer.hashCode()),
        language = language,
        fullScreenAzanEnabled = fullScreenAzan,
        volumePercent = volumePercent,
        customAzanUri = customAzanUri,
        fadeInAzanEnabled = fadeInAzan,
        flipToSilenceEnabled = flipToSilence,
        prayerEnum = prayerEnum,
        isTest = isTest,
        smartFajrChallengeEnabled = smartFajrChallenge && !isSnooze && !isTest,
        scheduledTriggerAtMillis = triggerAtMillis,
        isSnooze = isSnooze,
      )

      val autoSilentEnabled = intent.getBooleanExtra(EXTRA_AUTO_SILENT, false)
      if (!isSnooze && !isTest && autoSilentEnabled && (prayerEnum == null || prayerEnum.isFard)) {
        AutoSilentDndManager.activatePrayerSilentMode(
          context = context,
          durationMinutes = silentDuration,
          preferDndSilent = AutoSilentDndManager.hasNotificationPolicyAccess(context),
        )
      }

      if (!isTest) {
        com.taha.azanquran.widget.NoorAzanWidgetProvider.requestUpdate(context)
      }
    }

    if (isSnooze || isTest) return

    // Keep the exact-alarm chain alive and check if user is inside a saved mosque (< 50 m).
    val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
    trackIoJob {
      try {
        if (shouldFire && (prayerEnum == null || prayerEnum.isFard)) {
          com.taha.azanquran.location.MosqueProximityChecker.checkPassiveLocationOnPrayerTime(
            context = context,
            durationMinutes = silentDuration,
          )
        }
        PrayerNotificationService.scheduleFromStoredSettings(
          context = context,
          nowMillis = effectiveRescheduleNow(triggerAtMillis),
        )
        if (shouldFire) {
          runCatching {
            val appCtx = context.applicationContext
            val s = SettingsRepository(appCtx).settingsFlow.first()
            MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(appCtx, s)
          }
        }
      } catch (err: Throwable) {
        AppCrashReporter.recordNonFatal(context, "AzanAlarmReceiver.reschedule", err)
      } finally {
        pendingResult?.finish()
      }
    }
  }

  private fun handleMarkPrayerDone(context: Context, intent: Intent) {
    val rawPrayer = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: return
    val prayer = resolvePrayerEnum(rawPrayer) ?: return
    if (!prayer.isFard) return

    val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 2100 + prayer.ordinal)
    AzanNotificationHelper.silenceAllAzanAlerts(
      context = context,
      prayerName = prayer.name,
      cancelNotificationId = notifId,
    )

    val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
    trackIoJob {
      try {
        val db = NoorAzanDatabase.getInstance(context.applicationContext)
        val dao = db.worshipDao()
        val repo = LocalWorshipRepository(dao)
        repo.ensureUserProfile()
        val cityTimeZoneId = runCatching {
          db.prayerSettingsDao().getPrayerSettingsOnce()?.timeZoneId
        }.getOrNull()?.takeIf { it.isNotBlank() }
        val activeTimeZone = if (cityTimeZoneId != null) {
          java.util.TimeZone.getTimeZone(cityTimeZoneId)
        } else {
          java.util.TimeZone.getDefault()
        }
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
          timeZone = activeTimeZone
        }.format(Date())
        val existing = dao.getWorshipLogForDate(dateKey)
        val alreadyDone = when (prayer) {
          PrayerName.FAJR -> existing?.fajrDone == true
          PrayerName.DHUHR -> existing?.dhuhrDone == true
          PrayerName.ASR -> existing?.asrDone == true
          PrayerName.MAGHRIB -> existing?.maghribDone == true
          PrayerName.ISHA -> existing?.ishaDone == true
          else -> true
        }
        if (!alreadyDone) {
          val profile = dao.getProfileOnce()
          val fajr = (existing?.fajrDone == true) || prayer == PrayerName.FAJR
          val dhuhr = (existing?.dhuhrDone == true) || prayer == PrayerName.DHUHR
          val asr = (existing?.asrDone == true) || prayer == PrayerName.ASR
          val maghrib = (existing?.maghribDone == true) || prayer == PrayerName.MAGHRIB
          val isha = (existing?.ishaDone == true) || prayer == PrayerName.ISHA
          val existingBadges = profile?.unlockedBadgesCsv
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: listOf("first_step")
          val streak = (profile?.streakDays ?: 0L).coerceAtLeast(1L)
          repo.upsertTodayLogAndStats(
            dateKey = dateKey,
            fajrDone = fajr,
            dhuhrDone = dhuhr,
            asrDone = asr,
            maghribDone = maghrib,
            ishaDone = isha,
            sunnahCount = existing?.sunnahCount ?: 0L,
            dhikrCount = existing?.dhikrCount ?: 0L,
            quranPages = existing?.quranPages ?: 0L,
            deltaPrayers = 1L,
            deltaDhikr = 0L,
            streakDays = streak,
            badges = existingBadges,
          )
        }
        com.taha.azanquran.widget.NoorAzanWidgetProvider.requestUpdate(context)
      } catch (err: Throwable) {
        AppCrashReporter.recordNonFatal(context, "AzanAlarmReceiver.markPrayerDone", err)
      } finally {
        pendingResult?.finish()
      }
    }
  }

  private fun handlePreAzanAlert(context: Context, intent: Intent) {
    val rawPrayer = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: PrayerName.FAJR.name
    val prayer = resolvePrayerEnum(rawPrayer) ?: PrayerName.FAJR
    val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
    PrayerNotificationService.cancelBackupWork(context, PrayerNotificationService.uniquePreWorkName(prayer))

    val preMinutes = intent.getIntExtra(EXTRA_PRE_AZAN_MIN, PrayerNotificationService.PRE_REMINDER_MINUTES)
      .coerceIn(5, 30)
    if (PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = PrayerNotificationService.prayerSlotKey(prayer, PrayerAlertStage.PRE_15_MIN),
        kind = PrayerNotificationService.ScheduleSlotKind.PRE_AZAN,
        triggerAtMillis = triggerAtMillis,
        stageMinutes = preMinutes,
      )
    ) {
      val formattedTime = intent.getStringExtra(EXTRA_FORMATTED_TIME) ?: ""
      val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: ""
      val language = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
      val strings = stringsFor(language)
      val extraVolume = intent.getIntExtra(EXTRA_PRE_REMINDER_VOLUME, 100).coerceIn(0, 100)
      val preVolume = AlertVolumePrefs.getPreVolume(context, fallback = extraVolume)
      val extraTathweeb = intent.getBooleanExtra(EXTRA_USE_FAJR_TATHWEEB, false)
      val useFajrTathweeb = AlertVolumePrefs.getUseFajrTathweeb(context, fallback = extraTathweeb)

      AzanNotificationHelper.showPrePrayerReminderNotification(
        context = context,
        title = strings.preReminderTitle(prayer),
        subtitle = strings.preReminderBody(prayer, formattedTime, cityName, preMinutes),
        notificationId = 2200 + prayer.ordinal,
        language = language,
        prayer = prayer,
        volumePercent = preVolume,
        useFajrTathweeb = useFajrTathweeb,
        scheduledTriggerAtMillis = triggerAtMillis,
      )
    }

    rescheduleAsync(context, "AzanAlarmReceiver.preReschedule", triggerAtMillis)
  }

  private fun handleIqamahAlert(context: Context, intent: Intent) {
    val rawPrayer = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: PrayerName.DHUHR.name
    val prayer = resolvePrayerEnum(rawPrayer) ?: PrayerName.DHUHR
    val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
    PrayerNotificationService.cancelBackupWork(context, PrayerNotificationService.uniqueIqamahWorkName(prayer))

    val iqamahMinutes = intent.getIntExtra(EXTRA_IQAMAH_DELAY_MIN, PrayerNotificationService.IQAMAH_DELAY_MINUTES)
      .coerceIn(5, 30)
    if (PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = PrayerNotificationService.prayerSlotKey(prayer, PrayerAlertStage.IQAMAH_15_MIN),
        kind = PrayerNotificationService.ScheduleSlotKind.IQAMAH,
        triggerAtMillis = triggerAtMillis,
        stageMinutes = iqamahMinutes,
      )
    ) {
      val formattedTime = intent.getStringExtra(EXTRA_FORMATTED_TIME) ?: ""
      val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: ""
      val language = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
      val strings = stringsFor(language)
      val extraVolume = intent.getIntExtra(EXTRA_IQAMAH_VOLUME, 100).coerceIn(0, 100)
      val iqamahVolume = AlertVolumePrefs.getIqamahVolume(context, fallback = extraVolume)

      AzanNotificationHelper.showIqamahNotification(
        context = context,
        title = strings.iqamahTitle(prayer),
        subtitle = strings.iqamahBody(prayer, formattedTime, cityName, iqamahMinutes),
        notificationId = 2300 + prayer.ordinal,
        speakPhrase = true,
        language = language,
        volumePercent = iqamahVolume,
        scheduledTriggerAtMillis = triggerAtMillis,
        prayer = prayer,
      )
    }

    rescheduleAsync(context, "AzanAlarmReceiver.iqamahReschedule", triggerAtMillis)
  }

  private fun handleAthkarAlert(
    context: Context,
    intent: Intent,
    isMorning: Boolean,
  ) {
    val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, 0L)
    PrayerNotificationService.cancelBackupWork(
      context,
      if (isMorning) PrayerNotificationService.UNIQUE_WORK_MORNING_ATHKAR else PrayerNotificationService.UNIQUE_WORK_EVENING_ATHKAR,
    )
    val slotKey = if (isMorning) {
      PrayerNotificationService.SLOT_MORNING_ATHKAR
    } else {
      PrayerNotificationService.SLOT_EVENING_ATHKAR
    }
    if (PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = slotKey,
        kind = PrayerNotificationService.ScheduleSlotKind.ATHKAR,
        triggerAtMillis = triggerAtMillis,
      )
    ) {
      val language = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
      AzanNotificationHelper.showAthkarNotification(
        context = context,
        isMorning = isMorning,
        language = language,
        scheduledTriggerAtMillis = triggerAtMillis,
      )
    }
    rescheduleAsync(context, "AzanAlarmReceiver.athkarReschedule", triggerAtMillis)
  }

  private fun rescheduleAsync(
    context: Context,
    tag: String,
    triggerAtMillis: Long,
  ) {
    val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
    trackIoJob {
      try {
        PrayerNotificationService.scheduleFromStoredSettings(
          context = context,
          nowMillis = effectiveRescheduleNow(triggerAtMillis),
        )
      } catch (err: Throwable) {
        AppCrashReporter.recordNonFatal(context, tag, err)
      } finally {
        pendingResult?.finish()
      }
    }
  }

  private fun effectiveRescheduleNow(triggerAtMillis: Long): Long =
    PrayerNotificationService.rescheduleNowMillis(triggerAtMillis)

  private fun resolvePrayerEnum(raw: String): PrayerName? =
    PrayerName.entries.firstOrNull {
      it.name.equals(raw, ignoreCase = true) || it.key.equals(raw, ignoreCase = true)
    }

  companion object {
    const val ACTION_PRAYER_ALERT = "com.taha.azanquran.ACTION_PRAYER_ALERT"
    const val ACTION_PRE_AZAN_ALERT = "com.taha.azanquran.ACTION_PRE_AZAN_ALERT"
    const val ACTION_IQAMAH_ALERT = "com.taha.azanquran.ACTION_IQAMAH_ALERT"
    const val ACTION_MORNING_ATHKAR_ALERT = "com.taha.azanquran.ACTION_MORNING_ATHKAR_ALERT"
    const val ACTION_EVENING_ATHKAR_ALERT = "com.taha.azanquran.ACTION_EVENING_ATHKAR_ALERT"
    const val ACTION_TAHAJJUD_ALERT = "com.taha.azanquran.ACTION_TAHAJJUD_ALERT"
    const val ACTION_FRIDAY_KAHF_ALERT = "com.taha.azanquran.ACTION_FRIDAY_KAHF_ALERT"
    const val ACTION_RESTORE_RINGER = "com.taha.azanquran.ACTION_RESTORE_RINGER"
    const val ACTION_PERIODIC_SPIRITUAL_ALERT = "com.taha.azanquran.ACTION_PERIODIC_SPIRITUAL_ALERT"
    const val ACTION_STOP_PERIODIC_AUDIO = "com.taha.azanquran.ACTION_STOP_PERIODIC_AUDIO"
    const val ACTION_DUHA_ALERT = "com.taha.azanquran.ACTION_DUHA_ALERT"
    const val ACTION_SUNNAH_FASTING_ALERT = "com.taha.azanquran.ACTION_SUNNAH_FASTING_ALERT"
    const val ACTION_DAILY_INSPIRATION_ALERT = "com.taha.azanquran.ACTION_DAILY_INSPIRATION_ALERT"
    const val ACTION_MARK_PRAYER_DONE = "com.taha.azanquran.ACTION_MARK_PRAYER_DONE"
    const val ACTION_SILENCE_AZAN_FROM_WEAR = "com.taha.azanquran.ACTION_SILENCE_AZAN_FROM_WEAR"
    const val ACTION_SYNC_WATCH_CARD = "com.taha.azanquran.ACTION_SYNC_WATCH_CARD"

    const val EXTRA_PRAYER_NAME = "prayer_name"
    const val EXTRA_FORMATTED_TIME = "formatted_time"
    const val EXTRA_CITY_NAME = "city_name"
    const val EXTRA_ALERT_MODE = "alert_mode"
    const val EXTRA_SOUND = "sound"
    const val EXTRA_OFFSET_MIN = "offset_min"
    const val EXTRA_PRE_AZAN_MIN = "pre_azan_min"
    const val EXTRA_IQAMAH_DELAY_MIN = "iqamah_delay_min"
    const val EXTRA_AUTO_SILENT = "auto_silent"
    const val EXTRA_SILENT_DURATION_MIN = "silent_duration_min"
    const val EXTRA_ALERT_STAGE = "alert_stage"
    const val EXTRA_LANGUAGE_CODE = "language_code"
    const val EXTRA_FULL_SCREEN_AZAN = "full_screen_azan"
    const val EXTRA_VOLUME_PERCENT = "volume_percent"
    const val EXTRA_PRE_REMINDER_VOLUME = "pre_reminder_volume_percent"
    const val EXTRA_IQAMAH_VOLUME = "iqamah_volume_percent"
    const val EXTRA_USE_FAJR_TATHWEEB = "use_fajr_tathweeb_pre_alert"
    const val EXTRA_CUSTOM_AZAN_URI = "custom_azan_uri"
    const val EXTRA_FADE_IN_AZAN = "fade_in_azan"
    const val EXTRA_FLIP_TO_SILENCE = "flip_to_silence"
    const val EXTRA_SMART_FAJR_CHALLENGE = "smart_fajr_challenge"
    const val EXTRA_OCCASION_AR = "occasion_ar"
    const val EXTRA_OCCASION_EN = "occasion_en"
    const val EXTRA_NOTIFICATION_ID = "notification_id"
    const val EXTRA_TRIGGER_AT_MILLIS = "trigger_at_millis"
    const val EXTRA_IS_SNOOZE = "is_snooze"
    const val EXTRA_IS_TEST = "is_test"

    private val pendingAsyncJobs: MutableSet<Job> = Collections.synchronizedSet(mutableSetOf())

    internal fun trackIoJob(block: suspend CoroutineScope.() -> Unit): Job {
      val job = CoroutineScope(Dispatchers.IO).launch {
        withTimeoutOrNull(8_500L) {
          block()
        }
      }
      pendingAsyncJobs.add(job)
      job.invokeOnCompletion { pendingAsyncJobs.remove(job) }
      return job
    }

    @androidx.annotation.VisibleForTesting
    internal fun awaitPendingWorkForTests(timeoutMillis: Long = 5_000L) {
      runBlocking {
        withTimeoutOrNull(timeoutMillis) {
          while (true) {
            val snapshot = synchronized(pendingAsyncJobs) { pendingAsyncJobs.toList() }
            if (snapshot.isEmpty()) break
            snapshot.forEach { it.join() }
          }
        }
      }
    }
  }
}

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val supported = action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_MY_PACKAGE_REPLACED ||
      action == Intent.ACTION_TIMEZONE_CHANGED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == "android.intent.action.TIME_SET" ||
      action == Intent.ACTION_DATE_CHANGED ||
      (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) ||
      action == "android.intent.action.QUICKBOOT_POWERON" ||
      action == "com.htc.intent.action.QUICKBOOT_POWERON"
    if (!supported) return
    val pendingResult: PendingResult? = runCatching { goAsync() }.getOrNull()
    AzanAlarmReceiver.trackIoJob {
      try {
        withTimeoutOrNull(8_500L) {
          if (action == Intent.ACTION_TIMEZONE_CHANGED) {
            runCatching {
              com.taha.azanquran.data.local.SettingsRepository(context).syncTimeZoneIfUsingGps()
            }
          }
          val updatedByTravel = if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
          ) {
            runCatching {
              com.taha.azanquran.location.TravelLocationAutoUpdater.checkAndUpdateIfTraveled(context)
            }.getOrDefault(false)
          } else {
            false
          }
          if (!updatedByTravel) {
            PrayerNotificationService.scheduleFromStoredSettings(context)
          }
          runCatching {
            IqamaReminderWorker.rescheduleFromStoredSettings(context)
          }
          runCatching {
            val appCtx = context.applicationContext
            val settings = com.taha.azanquran.data.local.SettingsRepository(appCtx).settingsFlow.first()
            MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(appCtx, settings)
          }
          com.taha.azanquran.widget.NoorAzanWidgetProvider.requestUpdate(context)
        }
      } catch (err: Throwable) {
        AppCrashReporter.recordNonFatal(context, "BootCompletedReceiver.onReceive", err)
      } finally {
        pendingResult?.finish()
      }
    }
  }
}
