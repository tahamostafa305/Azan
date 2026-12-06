package com.taha.azanquran.domain.worship

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.data.local.WorshipLogEntity
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.PrayerTrackerReminderHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerStreakAndReminderTest {

  private lateinit var app: Application
  private lateinit var settingsRepo: SettingsRepository

  @Before
  fun setup() = runBlocking {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    AutoSilentDndManager.restorePreviousRingerMode(app)
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()
    settingsRepo = SettingsRepository(app)
    settingsRepo.ensureDefaultsSeeded()
    settingsRepo.setPrayerTrackerReminder(enabled = true, minutesOfDay = 21 * 60)
    settingsRepo.setPeriodicReminderSleepDnd(
      enabled = false,
      startMinutes = 23 * 60,
      endMinutes = 6 * 60,
    )
  }

  @After
  fun teardown() {
    PrayerTrackerReminderHelper.cancelEveningReminder(app)
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()
  }

  private fun fullDay(dateKey: String): WorshipLog = WorshipLog(
    dateKey = dateKey,
    fajrDone = true,
    dhuhrDone = true,
    asrDone = true,
    maghribDone = true,
    ishaDone = true,
  )

  private fun partialDay(dateKey: String, count: Int): WorshipLog = WorshipLog(
    dateKey = dateKey,
    fajrDone = count >= 1,
    dhuhrDone = count >= 2,
    asrDone = count >= 3,
    maghribDone = count >= 4,
    ishaDone = count >= 5,
  )

  @Test
  fun calculator_zeroDays_whenEmptyOrNoFullDays() {
    val emptySummary = PrayerStreakCalculator.compute(
      logs = emptyList(),
      todayDateKey = "2026-12-06",
    )
    assertEquals(0, emptySummary.currentStreakDays)
    assertEquals(0, emptySummary.bestStreakDays)
    assertEquals(0, emptySummary.todayCompletedCount)
    assertEquals(5, emptySummary.todayTotalCount)

    val partialOnly = PrayerStreakCalculator.compute(
      logs = listOf(
        partialDay("2026-12-04", 3),
        partialDay("2026-12-05", 4),
        partialDay("2026-12-06", 2),
      ),
      todayDateKey = "2026-12-06",
    )
    assertEquals(0, partialOnly.currentStreakDays)
    assertEquals(0, partialOnly.bestStreakDays)
    assertEquals(2, partialOnly.todayCompletedCount)
  }

  @Test
  fun calculator_threeDayActiveStreak_endingToday() {
    val summary = PrayerStreakCalculator.compute(
      logs = listOf(
        fullDay("2026-12-04"),
        fullDay("2026-12-05"),
        fullDay("2026-12-06"),
      ),
      todayDateKey = "2026-12-06",
    )
    assertEquals(3, summary.currentStreakDays)
    assertEquals(3, summary.bestStreakDays)
    assertEquals(5, summary.todayCompletedCount)
  }

  @Test
  fun calculator_yesterdayEndingStreak_preservedBeforeTodayCompletes() {
    val summary = PrayerStreakCalculator.compute(
      logs = listOf(
        fullDay("2026-12-03"),
        fullDay("2026-12-04"),
        fullDay("2026-12-05"),
        partialDay("2026-12-06", 2),
      ),
      todayDateKey = "2026-12-06",
    )
    assertEquals(3, summary.currentStreakDays)
    assertEquals(3, summary.bestStreakDays)
    assertEquals(2, summary.todayCompletedCount)
  }

  @Test
  fun calculator_bestStreakAcrossGaps_tracksLongestRun() {
    val summary = PrayerStreakCalculator.compute(
      logs = listOf(
        // Earlier 5-day streak
        fullDay("2026-11-20"),
        fullDay("2026-11-21"),
        fullDay("2026-11-22"),
        fullDay("2026-11-23"),
        fullDay("2026-11-24"),
        // Gap, then current 2-day streak
        fullDay("2026-12-05"),
        fullDay("2026-12-06"),
      ),
      todayDateKey = "2026-12-06",
    )
    assertEquals(2, summary.currentStreakDays)
    assertEquals(5, summary.bestStreakDays)
    assertEquals(5, summary.todayCompletedCount)
  }

  @Test
  fun calculator_partialFourOfFiveDay_breaksStreak() {
    val summary = PrayerStreakCalculator.compute(
      logs = listOf(
        fullDay("2026-12-01"),
        fullDay("2026-12-02"),
        fullDay("2026-12-03"),
        partialDay("2026-12-04", 4),
        fullDay("2026-12-05"),
        fullDay("2026-12-06"),
      ),
      todayDateKey = "2026-12-06",
    )
    assertEquals(2, summary.currentStreakDays)
    assertEquals(3, summary.bestStreakDays)
    assertEquals(5, summary.todayCompletedCount)
  }

  @Test
  fun eveningReminder_firesWhenLessThanFiveLogged_andNavigatesToProfile() = runBlocking {
    val settings = settingsRepo.settingsFlow.first()
    val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
    val nowMillis = Calendar.getInstance(tz).apply {
      set(2026, Calendar.DECEMBER, 6, 21, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val todayKey = PrayerTrackerReminderHelper.formatDateKey(nowMillis, tz)

    val dao = NoorAzanDatabase.getInstance(app).worshipDao()
    dao.upsertWorshipLog(
      WorshipLogEntity(
        dateKey = todayKey,
        fajrDone = true,
        dhuhrDone = true,
        asrDone = false,
        maghribDone = false,
        ishaDone = false,
      )
    )

    val posted = PrayerTrackerReminderHelper.onAlarmFired(app, nowMillis = nowMillis)
    assertTrue("Expected evening reminder notification when <5 prayers logged", posted)

    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)
    val notification = shadowNm.getNotification(
      PrayerTrackerReminderHelper.NOTIFICATION_ID_PRAYER_TRACKER_REMINDER
    )
    assertNotNull("Expected notification to be posted", notification)

    val contentIntent = Shadows.shadowOf(notification.contentIntent).savedIntent
    assertEquals(
      AzanNotificationHelper.NAV_DESTINATION_PROFILE,
      contentIntent.getStringExtra(AzanNotificationHelper.EXTRA_NAV_DESTINATION),
    )

    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val nextAlarm = Shadows.shadowOf(alarmManager).nextScheduledAlarm
    assertNotNull("Expected next day's evening reminder to be rescheduled", nextAlarm)
    assertTrue(nextAlarm!!.triggerAtTime > nowMillis)
  }

  @Test
  fun eveningReminder_skipsWhenAllFivePrayersLogged() = runBlocking {
    val settings = settingsRepo.settingsFlow.first()
    val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
    val nowMillis = Calendar.getInstance(tz).apply {
      set(2026, Calendar.DECEMBER, 6, 21, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val todayKey = PrayerTrackerReminderHelper.formatDateKey(nowMillis, tz)

    val dao = NoorAzanDatabase.getInstance(app).worshipDao()
    dao.upsertWorshipLog(
      WorshipLogEntity(
        dateKey = todayKey,
        fajrDone = true,
        dhuhrDone = true,
        asrDone = true,
        maghribDone = true,
        ishaDone = true,
      )
    )

    val posted = PrayerTrackerReminderHelper.onAlarmFired(app, nowMillis = nowMillis)
    assertFalse("Expected reminder to be skipped when 5/5 prayers are logged", posted)

    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)
    assertTrue(shadowNm.allNotifications.isEmpty())
  }

  @Test
  fun eveningReminder_skipsDuringSleepDndWindow() = runBlocking {
    settingsRepo.setPeriodicReminderSleepDnd(
      enabled = true,
      startMinutes = 20 * 60,
      endMinutes = 6 * 60,
    )
    val settings = settingsRepo.settingsFlow.first()
    val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
    val nowMillis = Calendar.getInstance(tz).apply {
      set(2026, Calendar.DECEMBER, 6, 21, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val todayKey = PrayerTrackerReminderHelper.formatDateKey(nowMillis, tz)

    val dao = NoorAzanDatabase.getInstance(app).worshipDao()
    dao.upsertWorshipLog(
      WorshipLogEntity(
        dateKey = todayKey,
        fajrDone = true,
        dhuhrDone = false,
        asrDone = false,
        maghribDone = false,
        ishaDone = false,
      )
    )

    val posted = PrayerTrackerReminderHelper.onAlarmFired(app, nowMillis = nowMillis)
    assertFalse("Expected reminder to be skipped during Sleep DND window", posted)

    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)
    assertTrue(shadowNm.allNotifications.isEmpty())
  }
}
