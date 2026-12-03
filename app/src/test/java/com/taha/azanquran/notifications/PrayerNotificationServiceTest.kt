package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import android.app.Notification
import android.os.Looper
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import java.util.Date
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerNotificationServiceTest {

  private lateinit var context: Context
  private lateinit var workManager: WorkManager

  @Before
  fun setup() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    context = app
    val config = Configuration.Builder()
      .setExecutor(SynchronousExecutor())
      .build()
    WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    workManager = WorkManager.getInstance(context)
    runBlocking {
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        com.taha.azanquran.data.local.NoorAzanDatabase.getInstance(context).clearAllTables()
      }
      SettingsRepository(context).setLanguage(AppLanguage.EN)
    }
  }

  @After
  fun teardown() {
    PrayerNotificationService.cancelAll(context)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun scheduleAllPrayers_enqueuesPerPrayerWorkWithDistinctAzanSounds_andCancelsDisabled() {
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

    val configs = mapOf(
      PrayerName.FAJR to PrayerReminderConfig(PrayerName.FAJR, enabled = true, alertMode = AlertMode.FULL_ADHAN, sound = AdhanSound.FAJR_SPECIAL),
      PrayerName.SUNRISE to PrayerReminderConfig(PrayerName.SUNRISE, enabled = false, alertMode = AlertMode.SILENT, sound = AdhanSound.SOFT_TAKBIR),
      PrayerName.DHUHR to PrayerReminderConfig(PrayerName.DHUHR, enabled = true, alertMode = AlertMode.FULL_ADHAN, sound = AdhanSound.ALAFASY),
      PrayerName.ASR to PrayerReminderConfig(PrayerName.ASR, enabled = true, alertMode = AlertMode.FULL_ADHAN, sound = AdhanSound.MINSHAWI),
      PrayerName.MAGHRIB to PrayerReminderConfig(PrayerName.MAGHRIB, enabled = true, alertMode = AlertMode.FULL_ADHAN, sound = AdhanSound.HUSARY),
      PrayerName.ISHA to PrayerReminderConfig(PrayerName.ISHA, enabled = true, alertMode = AlertMode.FULL_ADHAN, sound = AdhanSound.ABDUL_BASIT),
    )

    PrayerNotificationService.scheduleAllPrayers(
      context = context,
      schedule = schedule,
      configs = configs,
      nowMillis = beforeFajrMillis,
    )

    val fajrInfos = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniqueWorkName(PrayerName.FAJR)).get()
    val dhuhrInfos = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniqueWorkName(PrayerName.DHUHR)).get()
    val sunriseInfos = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniqueWorkName(PrayerName.SUNRISE)).get()
    val periodicInfos = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.DAILY_RESCHEDULE_WORK_NAME).get()

    assertEquals(1, fajrInfos.size)
    assertEquals(WorkInfo.State.ENQUEUED, fajrInfos.first().state)
    assertTrue(fajrInfos.first().tags.contains(PrayerNotificationService.prayerTag(PrayerName.FAJR)))

    assertEquals(1, dhuhrInfos.size)
    assertEquals(WorkInfo.State.ENQUEUED, dhuhrInfos.first().state)

    assertTrue("Disabled sunrise prayer should not have active WorkManager job", sunriseInfos.isEmpty())
    assertEquals(1, periodicInfos.size)
  }

  @Test
  fun prayerNotificationWorker_postsNotificationUsingPerPrayerSelectedAzanChannel() = runBlocking {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)

    val fajrWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.FAJR.name,
          PrayerNotificationService.KEY_PRAYER_LABEL to "Fajr",
          PrayerNotificationService.KEY_FORMATTED_TIME to "05:00",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.FULL_ADHAN.key,
          PrayerNotificationService.KEY_SOUND to AdhanSound.FAJR_SPECIAL.key,
          PrayerNotificationService.KEY_OFFSET_MIN to 0,
          PrayerNotificationService.KEY_IS_TEST to true,
        )
      )
      .build()

    val fajrResult = fajrWorker.doWork()
    assertEquals(ListenableWorker.Result.success(), fajrResult)

    val dhuhrWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.DHUHR.name,
          PrayerNotificationService.KEY_PRAYER_LABEL to "Dhuhr",
          PrayerNotificationService.KEY_FORMATTED_TIME to "12:00",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.FULL_ADHAN.key,
          PrayerNotificationService.KEY_SOUND to AdhanSound.ALAFASY.key,
          PrayerNotificationService.KEY_OFFSET_MIN to 5,
          PrayerNotificationService.KEY_IS_TEST to true,
        )
      )
      .build()

    val dhuhrResult = dhuhrWorker.doWork()
    assertEquals(ListenableWorker.Result.success(), dhuhrResult)

    val posted = shadowNm.allNotifications
    assertEquals(2, posted.size)
    val channels = posted.map { it.channelId }.toSet()
    assertTrue(channels.contains(AzanNotificationHelper.channelIdFor(AlertMode.FULL_ADHAN, AdhanSound.FAJR_SPECIAL)))
    assertTrue(channels.contains(AzanNotificationHelper.channelIdFor(AlertMode.FULL_ADHAN, AdhanSound.ALAFASY)))
    val titles = posted.map { it.extras.getString(Notification.EXTRA_TITLE).orEmpty() }
    assertTrue("Expected Taha Azan title prefix, got: $titles", titles.all { it.startsWith("Taha Azan •") })
  }

  @Test
  fun scheduleForSettings_usesBatoulappsAdhanAndWorkManagerForBackgroundReminders() = runBlocking {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(
      activeCity = cairo,
      calculationMethod = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      language = AppLanguage.EN,
    )
    val adhanSchedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(1_794_726_000_000L))
    assertEquals(6, adhanSchedule.entries.size)
    val beforeFajr = adhanSchedule.entries.first().epochMillis - 30 * 60 * 1000L

    PrayerNotificationService.scheduleForSettings(
      context = context,
      settings = settings,
      nowMillis = beforeFajr,
    )

    val taggedWork = workManager.getWorkInfosByTag(PrayerNotificationService.TAG_ADHAN_WORKMANAGER).get()
    assertTrue("Expected WorkManager Adhan jobs to be enqueued", taggedWork.isNotEmpty())
    assertTrue(taggedWork.any { it.state == WorkInfo.State.ENQUEUED })

    val periodic = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.DAILY_RESCHEDULE_WORK_NAME).get()
    assertEquals(1, periodic.size)
    assertEquals(WorkInfo.State.ENQUEUED, periodic.first().state)

    val rescheduleWorker = TestListenableWorkerBuilder<PrayerDailyRescheduleWorker>(context).build()
    assertEquals(ListenableWorker.Result.success(), rescheduleWorker.doWork())
  }
}
