package com.taha.azanquran.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutoSilentAndRemindersTest {

  private lateinit var app: Application
  private lateinit var context: Context
  private lateinit var workManager: WorkManager

  @Before
  fun setup() {
    AzanAlarmReceiver.awaitPendingWorkForTests()
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    context = app
    val config = Configuration.Builder()
      .setExecutor(SynchronousExecutor())
      .build()
    WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    workManager = WorkManager.getInstance(context)
  }

  @After
  fun teardown() {
    AzanAlarmReceiver.awaitPendingWorkForTests()
    AutoSilentDndManager.restorePreviousRingerMode(context)
    PrayerNotificationService.cancelAll(context)
  }

  @Test
  fun dndSettingsCandidateIntents_startsWithNotificationPolicyAccessSettings() {
    val candidates = AutoSilentDndManager.buildDndPolicySettingsCandidateIntents(context)
    assertTrue(candidates.isNotEmpty())
    assertEquals(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, candidates.first().action)
  }

  @Test
  fun activateAndRestoreRinger_switchesToVibrateSchedulesRestoreAndRestoresOriginalMode() = runBlocking {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL

    val outcome = AutoSilentDndManager.activatePrayerSilentMode(
      context = context,
      durationMinutes = 25,
    )

    assertEquals(AutoSilentActivationOutcome.ACTIVATED_VIBRATE, outcome)
    assertEquals(AudioManager.RINGER_MODE_VIBRATE, audioManager.ringerMode)
    assertTrue(AutoSilentDndManager.isAutoSilentCurrentlyActive(context))

    val restoreWork = workManager.getWorkInfosForUniqueWork(AutoSilentDndManager.WORK_NAME_RESTORE_RINGER).get()
    assertEquals(1, restoreWork.size)
    assertEquals(WorkInfo.State.ENQUEUED, restoreWork.first().state)

    val worker = TestListenableWorkerBuilder<RestoreRingerWorker>(context).build()
    val result = worker.doWork()
    assertEquals(ListenableWorker.Result.success(), result)

    assertFalse(AutoSilentDndManager.isAutoSilentCurrentlyActive(context))
    assertEquals(AudioManager.RINGER_MODE_NORMAL, audioManager.ringerMode)
  }

  @Test
  fun azanAlarmReceiver_handlesPreAzanIqamahAndAutoSilentRestoreBroadcasts() {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL

    val receiver = AzanAlarmReceiver()

    // 1. Pre-Azan alert (20 min before Fajr)
    receiver.onReceive(
      context,
      Intent(AzanAlarmReceiver.ACTION_PRE_AZAN_ALERT).apply {
        putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, PrayerName.FAJR.name)
        putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, "05:00")
        putExtra(AzanAlarmReceiver.EXTRA_CITY_NAME, "Cairo")
        putExtra(AzanAlarmReceiver.EXTRA_PRE_AZAN_MIN, 20)
        putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, "en")
      },
    )

    // 2. Iqamah alert (25 min after Dhuhr)
    receiver.onReceive(
      context,
      Intent(AzanAlarmReceiver.ACTION_IQAMAH_ALERT).apply {
        putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, PrayerName.DHUHR.name)
        putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, "12:05")
        putExtra(AzanAlarmReceiver.EXTRA_CITY_NAME, "Cairo")
        putExtra(AzanAlarmReceiver.EXTRA_IQAMAH_DELAY_MIN, 25)
        putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, "en")
      },
    )

    // 3. Prayer alert with auto-silent enabled
    receiver.onReceive(
      context,
      Intent(AzanAlarmReceiver.ACTION_PRAYER_ALERT).apply {
        putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, PrayerName.ASR.name)
        putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, "15:15")
        putExtra(AzanAlarmReceiver.EXTRA_CITY_NAME, "Cairo")
        putExtra(AzanAlarmReceiver.EXTRA_ALERT_MODE, AlertMode.FULL_ADHAN.key)
        putExtra(AzanAlarmReceiver.EXTRA_SOUND, AdhanSound.ALAFASY.key)
        putExtra(AzanAlarmReceiver.EXTRA_AUTO_SILENT, true)
        putExtra(AzanAlarmReceiver.EXTRA_SILENT_DURATION_MIN, 15)
        putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, "en")
      },
    )

    assertEquals(2, shadowNm.allNotifications.size)
    val startedServices = generateSequence { Shadows.shadowOf(app).nextStartedService }.toList()
    val startedAzanService = startedServices.firstOrNull {
      it.component?.className == AzanPlaybackForegroundService::class.java.name
    }
    assertEquals(
      AzanPlaybackForegroundService::class.java.name,
      startedAzanService?.component?.className,
    )
    assertEquals(AzanPlaybackForegroundService.ACTION_START_AZAN, startedAzanService?.action)
    assertEquals(AudioManager.RINGER_MODE_VIBRATE, audioManager.ringerMode)
    assertTrue(AutoSilentDndManager.isAutoSilentCurrentlyActive(context))

    // 4. Restore ringer via broadcast
    receiver.onReceive(context, Intent(AzanAlarmReceiver.ACTION_RESTORE_RINGER))
    assertFalse(AutoSilentDndManager.isAutoSilentCurrentlyActive(context))
    assertEquals(AudioManager.RINGER_MODE_NORMAL, audioManager.ringerMode)
  }

  @Test
  fun scheduleAllPrayers_enqueuesConfigurablePreAzanAndIqamahWorkAndAlarms() {
    val cairo = OfflineCities.findById("cairo")
    val schedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 11,
      day = 15,
      latitude = cairo.latitude,
      longitude = cairo.longitude,
      timeZoneId = cairo.timeZoneId,
      cityName = cairo.name,
      country = cairo.country,
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
    )
    val beforeFajrMillis = schedule.entries.first().epochMillis - 60 * 60 * 1000L

    val configs = PrayerName.entries.associateWith { prayer ->
      PrayerReminderConfig(
        prayerName = prayer,
        enabled = prayer.isFard,
        preAzanEnabled = prayer.isFard,
        preAzanMinutes = 20,
        iqamaEnabled = prayer.isFard,
        iqamaDelayMinutes = 25,
      )
    }

    PrayerNotificationService.scheduleAllPrayers(
      context = context,
      schedule = schedule,
      configs = configs,
      nowMillis = beforeFajrMillis,
      preReminder15mEnabled = true,
      iqamah15mEnabled = true,
      defaultPreMinutes = 20,
      defaultIqamahMinutes = 25,
      autoSilentDuringPrayer = true,
      silentDurationMinutes = 20,
    )

    val preFajrInfos = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniquePreWorkName(PrayerName.FAJR)).get()
    val iqamahFajrInfos = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniqueIqamahWorkName(PrayerName.FAJR)).get()
    val sunrisePreInfos = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniquePreWorkName(PrayerName.SUNRISE)).get()

    assertEquals(1, preFajrInfos.size)
    assertEquals(WorkInfo.State.ENQUEUED, preFajrInfos.first().state)
    assertEquals(1, iqamahFajrInfos.size)
    assertEquals(WorkInfo.State.ENQUEUED, iqamahFajrInfos.first().state)
    assertTrue(sunrisePreInfos.isEmpty())

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAm = Shadows.shadowOf(alarmManager)
    assertTrue(shadowAm.scheduledAlarms.isNotEmpty())
  }

  @Test
  fun restorePreviousRingerMode_postsSilentRestoreNotificationOnlyWhenSessionWasActive() {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)
    nm.cancelAll()

    // Restoring when no active session exists should return false and post no notification
    assertFalse(AutoSilentDndManager.restorePreviousRingerMode(context))
    assertTrue(
      shadowNm.allNotifications.none { it.channelId == AutoSilentDndManager.CHANNEL_SILENT }
    )

    // Activate then restore -> posts silent notification on CHANNEL_SILENT (ID 4105)
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
    val outcome = AutoSilentDndManager.activatePrayerSilentMode(context, durationMinutes = 20)
    assertEquals(AutoSilentActivationOutcome.ACTIVATED_VIBRATE, outcome)

    assertTrue(AutoSilentDndManager.restorePreviousRingerMode(context))
    val restoreNotif = shadowNm.getNotification(AutoSilentDndManager.NOTIFICATION_ID_RINGER_RESTORED)
    assertTrue(restoreNotif != null)
    assertEquals(AutoSilentDndManager.CHANNEL_SILENT, restoreNotif!!.channelId)
  }
}
