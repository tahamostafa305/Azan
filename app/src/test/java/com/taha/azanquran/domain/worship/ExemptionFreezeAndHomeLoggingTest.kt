package com.taha.azanquran.domain.worship

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.data.local.WorshipLogEntity
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.PrayerTrackerReminderHelper
import com.taha.azanquran.ui.screens.PrayerRowCard
import com.taha.azanquran.ui.theme.NoorAzanTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExemptionFreezeAndHomeLoggingTest {

  @get:Rule
  val composeRule = createComposeRule()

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
    settingsRepo.setPrayerExemptionPauseEnabled(false)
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

  @Test
  fun calculator_excusedDateKeys_preservesStreakWithoutIncrementingOrBreaking() {
    val logs = listOf(
      fullDay("2026-12-01"),
      fullDay("2026-12-02"),
      // 2026-12-03 & 2026-12-04 are excused (0 prayers logged)
      fullDay("2026-12-05"),
      fullDay("2026-12-06"),
    )

    val withoutFreeze = PrayerStreakCalculator.compute(
      logs = logs,
      todayDateKey = "2026-12-06",
      excusedDateKeys = emptySet(),
    )
    assertEquals(2, withoutFreeze.currentStreakDays)
    assertEquals(2, withoutFreeze.bestStreakDays)

    val withFreeze = PrayerStreakCalculator.compute(
      logs = logs,
      todayDateKey = "2026-12-06",
      excusedDateKeys = setOf("2026-12-03", "2026-12-04"),
    )
    assertEquals(4, withFreeze.currentStreakDays)
    assertEquals(4, withFreeze.bestStreakDays)
  }

  @Test
  fun calculator_excusedToday_preservesPriorStreakWithoutBreaking() {
    val logs = listOf(
      fullDay("2026-12-03"),
      fullDay("2026-12-04"),
      fullDay("2026-12-05"),
    )

    val summary = PrayerStreakCalculator.compute(
      logs = logs,
      todayDateKey = "2026-12-06",
      excusedDateKeys = setOf("2026-12-06"),
    )
    assertEquals(3, summary.currentStreakDays)
    assertEquals(3, summary.bestStreakDays)
    assertEquals(0, summary.todayCompletedCount)
  }

  @Test
  fun exemptionPauseEnabled_recordsTodayDateKey_andSuppressesEveningReminder() = runBlocking {
    settingsRepo.setPrayerExemptionPauseEnabled(true)
    val settings = settingsRepo.settingsFlow.first()
    val todayLocalKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    assertTrue(settings.prayerExemptionPauseEnabled)
    assertTrue(todayLocalKey in settings.excusedDateKeys)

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
        fajrDone = false,
        dhuhrDone = false,
        asrDone = false,
        maghribDone = false,
        ishaDone = false,
      )
    )

    val posted = PrayerTrackerReminderHelper.onAlarmFired(app, nowMillis = nowMillis)
    assertFalse("Expected reminder to be suppressed when prayerExemptionPauseEnabled == true", posted)

    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)
    assertTrue(shadowNm.allNotifications.isEmpty())
    settingsRepo.setPrayerExemptionPauseEnabled(false)
  }

  @Test
  fun prayerRowCard_displaysFardCheckButton_andInvokesToggleCallbackOnTap() {
    var fajrLogged by mutableStateOf(false)
    var toggleCalls = 0
    var rowClicks = 0

    composeRule.setContent {
      NoorAzanTheme {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.EN)) {
          PrayerRowCard(
            entry = PrayerTimeEntry(
              prayer = PrayerName.FAJR,
              hour24 = 5,
              minute = 15,
              epochMillis = 1_765_000_000_000L,
              formattedTime = "05:15 AM",
            ),
            isNext = false,
            reminder = PrayerReminderConfig(PrayerName.FAJR),
            onClick = { rowClicks++ },
            isPrayerLogged = fajrLogged,
            onTogglePrayerLogged = {
              toggleCalls++
              fajrLogged = !fajrLogged
            },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_prayer_check_FAJR").assertIsDisplayed()
    composeRule.onNodeWithTag("home_prayer_check_FAJR").performClick()
    composeRule.waitForIdle()

    assertEquals(1, toggleCalls)
    assertTrue(fajrLogged)
    assertEquals(0, rowClicks)
  }

  @Test
  fun prayerRowCard_doesNotShowCheckButtonForSunrise() {
    composeRule.setContent {
      NoorAzanTheme {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.EN)) {
          PrayerRowCard(
            entry = PrayerTimeEntry(
              prayer = PrayerName.SUNRISE,
              hour24 = 6,
              minute = 30,
              epochMillis = 1_765_004_500_000L,
              formattedTime = "06:30 AM",
            ),
            isNext = false,
            reminder = PrayerReminderConfig(PrayerName.SUNRISE),
            onClick = {},
            isPrayerLogged = false,
            onTogglePrayerLogged = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_prayer_check_SUNRISE").assertDoesNotExist()
  }
}
