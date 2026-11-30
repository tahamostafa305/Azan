package com.taha.azanquran.ui

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.FastingRepository
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.IslamicCalendarEvents
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.prayer.SunnahFastType
import com.taha.azanquran.location.MosqueFinderHelper
import com.taha.azanquran.ui.components.CalculationAndSettingsDialog
import com.taha.azanquran.ui.screens.PrayersDashboardScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FastingEventsMosqueTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var db: NoorAzanDatabase
  private lateinit var fastingRepository: FastingRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    fastingRepository = FastingRepository(db.fastingDao())
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun islamicCalendarEvents_detectsMondayThursdayWhiteDays_andSortsEvents() {
    // 2026-11-16 is a Monday
    val monday = GregorianDate(2026, 11, 16)
    val mondayStatus = IslamicCalendarEvents.inspectFastingDay(monday)
    assertTrue(mondayStatus.isMonday)
    assertFalse(mondayStatus.isThursday)
    assertTrue(mondayStatus.recommendedTypes.contains(SunnahFastType.MONDAY))

    // 2026-11-19 is a Thursday
    val thursday = GregorianDate(2026, 11, 19)
    val thursdayStatus = IslamicCalendarEvents.inspectFastingDay(thursday)
    assertTrue(thursdayStatus.isThursday)
    assertTrue(thursdayStatus.recommendedTypes.contains(SunnahFastType.THURSDAY))

    // 14 Jumada al-Thani 1448 is a White Day
    val whiteJdn = HijriDateConverter.hijriToJdn(1448, 6, 14)
    val whiteGreg = HijriDateConverter.jdnToGregorian(whiteJdn)
    val whiteStatus = IslamicCalendarEvents.inspectFastingDay(whiteGreg, HijriDate(1448, 6, 14))
    assertTrue(whiteStatus.isWhiteDay)
    assertTrue(whiteStatus.recommendedTypes.contains(SunnahFastType.WHITE_DAYS))

    val upcomingFasts = IslamicCalendarEvents.upcomingSunnahFasts(monday, limit = 6)
    assertEquals(6, upcomingFasts.size)
    assertTrue(upcomingFasts.all { it.hasSunnahRecommendation })

    val events = IslamicCalendarEvents.upcomingIslamicEvents(monday, limit = 4)
    assertEquals(4, events.size)
    assertTrue(events.zipWithNext().all { (a, b) -> a.daysUntil <= b.daysUntil })
  }

  @Test
  fun fastingRepository_togglesAndPersistsFastingLogsInRoom() = runBlocking {
    val added = fastingRepository.toggleFastingDay(
      dateKey = "2026-11-16",
      hijriDateLabel = "5 Jumada al-Thani 1448 AH",
      fastType = SunnahFastType.MONDAY,
    )
    assertTrue(added)
    val afterInsert = fastingRepository.observeFastingLogs().first()
    assertEquals(1, afterInsert.size)
    assertEquals("2026-11-16", afterInsert.first().dateKey)

    val removed = fastingRepository.toggleFastingDay(
      dateKey = "2026-11-16",
      hijriDateLabel = "5 Jumada al-Thani 1448 AH",
      fastType = SunnahFastType.MONDAY,
    )
    assertFalse(removed)
    val afterDelete = fastingRepository.observeFastingLogs().first()
    assertTrue(afterDelete.isEmpty())
  }

  @Test
  fun mosqueFinderHelper_buildsGeoAndFallbackMapIntents() {
    val intents = MosqueFinderHelper.buildMosqueSearchIntents(
      context = context,
      latitude = 30.0444,
      longitude = 31.2357,
      cityName = "Cairo",
    )
    assertEquals(3, intents.size)
    assertEquals(Intent.ACTION_VIEW, intents[0].action)
    val geoUri = intents[0].data.toString()
    assertTrue(geoUri.startsWith("geo:30.044400,31.235700"))
    assertTrue(geoUri.contains("mosque"))
    assertTrue(intents[1].data.toString().startsWith("https://www.google.com/maps/search/"))
    assertTrue(intents[2].data.toString().startsWith("https://www.openstreetmap.org/search"))
  }

  @Test
  fun dashboard_displaysFastingEventsCardsAndMosqueFinderChip() {
    val greg = GregorianDate(2026, 11, 16)
    val hijri = HijriDateConverter.gregorianToHijri(greg.year, greg.month, greg.day)
    val schedule = PrayerTimesCalculator.calculateDay(
      year = greg.year,
      month = greg.month,
      day = greg.day,
      latitude = 31.2653,
      longitude = 32.3019,
      timeZoneId = "Africa/Cairo",
      cityName = "Port Said",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      language = AppLanguage.EN,
    )
    val uiState = PrayerDashboardUiState(
      settings = UserAppSettings(),
      schedule = schedule,
      nextPrayer = schedule.entries.first { it.prayer == PrayerName.DHUHR },
      countdownText = "01:00:00",
      currentGregorianDate = greg,
      currentHijriDate = hijri,
      todayFastingStatus = IslamicCalendarEvents.inspectFastingDay(greg, hijri),
      upcomingSunnahFasts = IslamicCalendarEvents.upcomingSunnahFasts(greg, limit = 5),
      completedFastsCount = 3,
      upcomingIslamicEvents = IslamicCalendarEvents.upcomingIslamicEvents(greg, limit = 4),
    )

    var fastingToggled = false

    composeRule.setContent {
      NoorAzanTheme {
        PrayersDashboardScreen(
          uiState = uiState,
          hasLocationPermission = true,
          hasNotificationPermission = true,
          onRequestLocation = {},
          onRequestNotification = {},
          onRefreshGps = {},
          onOpenQibla = {},
          onOpenOffline = {},
          onOpenSettings = {},
          onOpenLanguage = {},
          onQuickToggleTheme = {},
          onUpdateReminder = {},
          onApplySoundToAll = { _, _ -> },
          onToggleTodayFasting = { fastingToggled = true },
          onFindNearbyMosques = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dashboard_single_column_list")
      .performScrollToNode(hasTestTag("dashboard_fasting_tracker_card"))
    composeRule.onNodeWithTag("dashboard_fasting_tracker_card").assertIsDisplayed()
    composeRule.onNodeWithTag("fasting_completed_count_badge").assertTextContains("3", substring = true)
    composeRule.onNodeWithTag("toggle_today_fast_button").performClick()
    assertTrue(fastingToggled)

    composeRule.onNodeWithTag("dashboard_single_column_list")
      .performScrollToNode(hasTestTag("dashboard_islamic_events_card"))
    composeRule.onNodeWithTag("dashboard_islamic_events_card").assertIsDisplayed()
  }

  @Test
  fun toolsHubScreen_groupsAllUtilitiesAndTriggersNearbyMosquesFinder() {
    var mosqueFinderClicked = false
    val uiState = PrayerDashboardUiState(
      settings = UserAppSettings(language = AppLanguage.AR),
      currentGregorianDate = GregorianDate(2026, 2, 23),
    )

    composeRule.setContent {
      NoorAzanTheme {
        com.taha.azanquran.ui.screens.IslamicToolsHubScreen(
          uiState = uiState,
          onFindNearbyMosques = { mosqueFinderClicked = true },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tools_hub_list")
      .performScrollToNode(hasTestTag("quick_mosque_finder_chip"))
    composeRule.onNodeWithTag("quick_mosque_finder_chip").assertIsDisplayed().performClick()
    assertTrue(mosqueFinderClicked)
  }

  @Test
  fun settingsDialog_exposesAutoSilentDndHelperAndConfigurablePreAndIqamahDurations() {
    var updatedSilentMinutes = 20
    var updatedAutoSilent = false
    var updatedPreMinutes = 15
    var updatedIqamahMinutes = 15

    composeRule.setContent {
      NoorAzanTheme {
        CalculationAndSettingsDialog(
          selectedMethod = CalculationMethod.EGYPT,
          selectedAsr = AsrJuristic.STANDARD,
          selectedTheme = com.taha.azanquran.domain.model.ThemeMode.SYSTEM,
          use24Hour = false,
          autoSilentDuringPrayer = false,
          silentDurationMinutes = 20,
          preReminder15mEnabled = true,
          preReminderMinutes = 15,
          iqamah15mEnabled = true,
          iqamahDelayMinutes = 15,
          onMethodChange = {},
          onAsrChange = {},
          onThemeChange = {},
          onUse24HourChange = {},
          onKhushuChange = { _, _, autoSilent, duration ->
            updatedAutoSilent = autoSilent
            updatedSilentMinutes = duration
          },
          onPreReminderMinutesChange = { updatedPreMinutes = it },
          onIqamahDelayMinutesChange = { updatedIqamahMinutes = it },
          onDismiss = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("auto_silent_switch").performScrollTo().performClick()
    assertTrue(updatedAutoSilent)

    composeRule.onNodeWithTag("auto_silent_duration_30").performScrollTo().performClick()
    assertEquals(30, updatedSilentMinutes)

    composeRule.onNodeWithTag("dnd_permission_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("pre_reminder_min_10").performScrollTo().performClick()
    assertEquals(10, updatedPreMinutes)

    composeRule.onNodeWithTag("iqamah_delay_min_20").performScrollTo().performClick()
    assertEquals(20, updatedIqamahMinutes)
  }
}
