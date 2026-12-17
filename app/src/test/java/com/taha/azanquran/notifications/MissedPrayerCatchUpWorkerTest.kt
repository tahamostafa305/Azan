package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MissedPrayerCatchUpWorkerTest {

  private lateinit var app: Application
  private lateinit var context: Context

  @Before
  fun setup() = runBlocking {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    context = app
    clearNotificationAndPrefState()
    resetSettingsToBaseline()
  }

  @After
  fun teardown() = runBlocking {
    clearNotificationAndPrefState()
    resetSettingsToBaseline()
  }

  @Test
  fun doWork_postsSingleArabicCatchUpNotification_andSuppressesSecondRunSameDay() = runBlocking {
    val repo = SettingsRepository(context)
    val cairo = OfflineCities.findById("cairo")
    repo.selectCity(cairo, fromGps = false)
    repo.setCalculationMethod(CalculationMethod.EGYPT)
    repo.setLanguage(AppLanguage.AR)
    repo.setOnboardingCompleted(true)
    repo.setPrayerExemptionPauseEnabled(false)
    MissedPrayerCatchUpHelper.setFirstSeenMillisForTests(context, fixedDayMillis(0, 0))
    repo.setPeriodicReminderSleepDnd(
      enabled = false,
      startMinutes = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_START_MINUTES,
      endMinutes = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_END_MINUTES,
    )
    PrayerName.entries.forEach { prayer ->
      repo.updatePrayerReminder(
        PrayerReminderConfig(
          prayerName = prayer,
          enabled = true,
          alertMode = AlertMode.FULL_ADHAN,
        ),
      )
    }

    val settings = repo.settingsFlow.first()
    val schedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(fixedDayMillis(13, 0)))
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    val asrMillis = schedule.entries.first { it.prayer == PrayerName.ASR }.epochMillis

    val firstNowMillis = dhuhrMillis + 25L * 60_000L
    val firstWorker = TestListenableWorkerBuilder<MissedPrayerCatchUpWorker>(context)
      .setInputData(workDataOf(MissedPrayerCatchUpWorker.KEY_NOW_MILLIS to firstNowMillis))
      .build()

    assertEquals(ListenableWorker.Result.success(), firstWorker.doWork())

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notificationsAfterFirst = Shadows.shadowOf(nm).allNotifications
    assertEquals(1, notificationsAfterFirst.size)
    val title = notificationsAfterFirst.first().extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
    assertNotNull(title)
    assertTrue("Expected Arabic catch-up title starting with فاتك أذان, got: $title", title!!.startsWith("فاتك أذان "))
    assertTrue("Expected title to mention الفجر: $title", title.contains("الفجر"))
    assertTrue("Expected title to mention الظهر: $title", title.contains("الظهر"))

    // Second run later on the same local day must respect the once-per-day guard
    val secondNowMillis = asrMillis + 25L * 60_000L
    val secondWorker = TestListenableWorkerBuilder<MissedPrayerCatchUpWorker>(context)
      .setInputData(workDataOf(MissedPrayerCatchUpWorker.KEY_NOW_MILLIS to secondNowMillis))
      .build()

    assertEquals(ListenableWorker.Result.success(), secondWorker.doWork())
    assertEquals(
      "Second worker run on the same day must not post a second notification",
      1,
      Shadows.shadowOf(nm).allNotifications.size,
    )
  }

  @Test
  fun doWork_postsZeroNotificationsWhenSleepDndIsActive() = runBlocking {
    val repo = SettingsRepository(context)
    val cairo = OfflineCities.findById("cairo")
    repo.selectCity(cairo, fromGps = false)
    repo.setCalculationMethod(CalculationMethod.EGYPT)
    repo.setLanguage(AppLanguage.AR)
    // Sleep DND covers 12:00–16:00 (around 25 min after Dhuhr in Cairo)
    repo.setPeriodicReminderSleepDnd(
      enabled = true,
      startMinutes = 12 * 60,
      endMinutes = 16 * 60,
    )

    val settings = repo.settingsFlow.first()
    val schedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(fixedDayMillis(13, 0)))
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    val nowMillis = dhuhrMillis + 25L * 60_000L

    val worker = TestListenableWorkerBuilder<MissedPrayerCatchUpWorker>(context)
      .setInputData(workDataOf(MissedPrayerCatchUpWorker.KEY_NOW_MILLIS to nowMillis))
      .build()

    assertEquals(ListenableWorker.Result.success(), worker.doWork())

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals(0, Shadows.shadowOf(nm).allNotifications.size)
  }

  @Test
  fun doWork_postsZeroNotificationsWhenNotificationPermissionIsDenied() = runBlocking {
    Shadows.shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val repo = SettingsRepository(context)
    val cairo = OfflineCities.findById("cairo")
    repo.selectCity(cairo, fromGps = false)
    repo.setCalculationMethod(CalculationMethod.EGYPT)
    repo.setLanguage(AppLanguage.AR)
    repo.setOnboardingCompleted(true)
    repo.setPrayerExemptionPauseEnabled(false)
    MissedPrayerCatchUpHelper.setFirstSeenMillisForTests(context, fixedDayMillis(0, 0))
    repo.setPeriodicReminderSleepDnd(
      enabled = false,
      startMinutes = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_START_MINUTES,
      endMinutes = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_END_MINUTES,
    )

    val settings = repo.settingsFlow.first()
    val schedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(fixedDayMillis(13, 0)))
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    val nowMillis = dhuhrMillis + 25L * 60_000L

    val worker = TestListenableWorkerBuilder<MissedPrayerCatchUpWorker>(context)
      .setInputData(workDataOf(MissedPrayerCatchUpWorker.KEY_NOW_MILLIS to nowMillis))
      .build()

    assertEquals(ListenableWorker.Result.success(), worker.doWork())

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals(0, Shadows.shadowOf(nm).allNotifications.size)
  }

  private fun clearNotificationAndPrefState() {
    MissedPrayerCatchUpHelper.clearStateForTests(context)
    AzanNotificationHelper.clearDedupStateForTests(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()
  }

  private suspend fun resetSettingsToBaseline() {
    val repo = SettingsRepository(context)
    repo.ensureDefaultsSeeded()
    repo.setLanguage(AppLanguage.EN)
    repo.setPeriodicReminderSleepDnd(
      enabled = false,
      startMinutes = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_START_MINUTES,
      endMinutes = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_END_MINUTES,
    )
    PrayerName.entries.forEach { prayer ->
      repo.updatePrayerReminder(
        PrayerReminderConfig(
          prayerName = prayer,
          enabled = true,
          alertMode = AlertMode.FULL_ADHAN,
        ),
      )
    }
  }

  private fun fixedDayMillis(hour: Int, minute: Int): Long {
    val tz = TimeZone.getTimeZone("Africa/Cairo")
    return Calendar.getInstance(tz).apply {
      set(2026, Calendar.NOVEMBER, 15, hour, minute, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
}
