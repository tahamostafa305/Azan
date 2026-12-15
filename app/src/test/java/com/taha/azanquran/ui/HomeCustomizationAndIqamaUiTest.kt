package com.taha.azanquran.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.HomeCardId
import com.taha.azanquran.domain.model.HomeDisplayMode
import com.taha.azanquran.domain.model.HomeLayoutConfig
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.IqamaMode
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.PrayerIqamaConfig
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.components.HomeCustomizationSheetContent
import com.taha.azanquran.ui.screens.HeroCountdownCard
import com.taha.azanquran.ui.screens.PrayersDashboardScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeCustomizationAndIqamaUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun homeCustomizationSheet_togglesSimpleAndFullMode_andHidesCards() {
    var currentConfig by mutableStateOf(HomeLayoutConfig())
    val callbacks = mutableListOf<HomeLayoutConfig>()

    composeRule.setContent {
      NoorAzanTheme {
        HomeCustomizationSheetContent(
          config = currentConfig,
          isArabic = false,
          onConfigChange = { updated ->
            currentConfig = updated
            callbacks.add(updated)
          },
          onDismiss = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("Simple").performClick()
    composeRule.waitForIdle()
    assertEquals(HomeDisplayMode.SIMPLE, currentConfig.mode)
    assertTrue(currentConfig.visibleOrderedCards().isEmpty())

    composeRule.onNodeWithText("Full").performClick()
    composeRule.waitForIdle()
    assertEquals(HomeDisplayMode.FULL, currentConfig.mode)
    assertEquals(HomeCardId.entries.size, currentConfig.visibleOrderedCards().size)

    // Toggle the first optional card's Switch to hide it
    composeRule.onAllNodes(isToggleable()).onFirst().performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(1, currentConfig.hiddenCards.size)
    assertTrue(callbacks.size >= 3)
  }

  @Test
  fun heroCountdownCard_hidesIqamaPillByDefault_andShowsLivePillWhenEnabled() {
    val now = System.currentTimeMillis()
    val futureSchedule = DailyPrayerSchedule(
      dateKey = "2026-12-15",
      hijriDate = "6 Rajab 1448 AH",
      gregorianDate = "2026-12-15",
      cityName = "Cairo",
      country = "Egypt",
      latitude = 30.0444,
      longitude = 31.2357,
      method = CalculationMethod.EGYPT,
      entries = listOf(
        PrayerTimeEntry(PrayerName.FAJR, 5, 0, now - 3_600_000L, "05:00"),
        PrayerTimeEntry(PrayerName.SUNRISE, 6, 30, now - 1_800_000L, "06:30"),
        PrayerTimeEntry(PrayerName.DHUHR, 12, 0, now + 1_800_000L, "12:00"),
        PrayerTimeEntry(PrayerName.ASR, 15, 0, now + 7_200_000L, "15:00"),
        PrayerTimeEntry(PrayerName.MAGHRIB, 17, 30, now + 10_800_000L, "17:30"),
        PrayerTimeEntry(PrayerName.ISHA, 19, 0, now + 14_400_000L, "19:00"),
      ),
      qiblaBearingDegrees = 136.0,
      distanceToMakkahKm = 1285,
    )
    var iqamaPrefs by mutableStateOf(IqamaPreferences())
    val strings = stringsFor(AppLanguage.EN)

    composeRule.setContent {
      val ctx = LocalContext.current
      val uiState = PrayerDashboardUiState(
        settings = UserAppSettings(
          language = AppLanguage.EN,
          iqamaPreferences = iqamaPrefs,
        ),
        schedule = futureSchedule,
        nextPrayer = futureSchedule.entries.first { it.prayer == PrayerName.DHUHR },
        countdownText = "00:30:00",
      )
      NoorAzanTheme {
        HeroCountdownCard(
          uiState = uiState,
          schedule = futureSchedule,
          hasLocationPermission = true,
          strings = strings,
          context = ctx,
          onRefreshGps = {},
          onRequestLocation = {},
          onQuickToggleTheme = {},
          onOpenSettings = {},
          onOpenHijriConverter = {},
        )
      }
    }

    // Default (all OFF) -> pill must NOT exist
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hero_iqama_countdown_pill").assertDoesNotExist()

    // Enable Iqama for Dhuhr (+15 min after Azan) -> pill MUST appear with prayer & countdown
    iqamaPrefs = IqamaPreferences().withPrayerConfig(
      PrayerName.DHUHR,
      PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 15),
    )
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hero_iqama_countdown_pill")
      .assertIsDisplayed()
      .assertTextContains("Iqama (Dhuhr):", substring = true)
  }

  @Test
  fun dashboard_simpleMode_keepsHeroAndPrayerTimes_andHidesOptionalCards() {
    val schedule = sampleSchedule()
    val uiState = PrayerDashboardUiState(
      settings = UserAppSettings(
        language = AppLanguage.EN,
        homeLayoutConfig = HomeLayoutConfig(mode = HomeDisplayMode.SIMPLE),
      ),
      schedule = schedule,
      nextPrayer = schedule.entries.first { it.prayer == PrayerName.DHUHR },
      countdownText = "01:10:00",
      currentGregorianDate = GregorianDate(2026, 11, 15),
      currentHijriDate = HijriDate(1448, 6, 4),
    )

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
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dashboard_brand_title").assertIsDisplayed()
    composeRule.onNodeWithTag("hero_soundwave_pill").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_single_column_list")
      .performScrollToNode(hasTestTag("prayer_row_fajr"))
    composeRule.onNodeWithTag("prayer_row_fajr").assertIsDisplayed()

    // Optional cards must not be rendered in SIMPLE mode
    composeRule.onNodeWithTag("dashboard_hijri_card").assertDoesNotExist()
    composeRule.onNodeWithTag("dashboard_mosque_quiet_mode_card").assertDoesNotExist()
  }

  @Test
  fun dashboard_fullModeAllOptionalHidden_stillDisplaysHeroAndPrayerTimes() {
    val schedule = sampleSchedule()
    val uiState = PrayerDashboardUiState(
      settings = UserAppSettings(
        language = AppLanguage.EN,
        homeLayoutConfig = HomeLayoutConfig(
          mode = HomeDisplayMode.FULL,
          hiddenCards = HomeCardId.entries.toSet(),
        ),
      ),
      schedule = schedule,
      nextPrayer = schedule.entries.first { it.prayer == PrayerName.DHUHR },
      countdownText = "01:10:00",
      currentGregorianDate = GregorianDate(2026, 11, 15),
      currentHijriDate = HijriDate(1448, 6, 4),
    )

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
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dashboard_brand_title").assertIsDisplayed()
    composeRule.onNodeWithTag("hero_soundwave_pill").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_single_column_list")
      .performScrollToNode(hasTestTag("prayer_row_fajr"))
    composeRule.onNodeWithTag("prayer_row_fajr").assertIsDisplayed()

    composeRule.onNodeWithTag("dashboard_hijri_card").assertDoesNotExist()
    composeRule.onNodeWithTag("dashboard_mosque_quiet_mode_card").assertDoesNotExist()
  }

  private fun sampleSchedule(): DailyPrayerSchedule =
    PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 11,
      day = 15,
      latitude = 31.2653,
      longitude = 32.3019,
      timeZoneId = "Africa/Cairo",
      cityName = "Port Said",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      language = AppLanguage.EN,
    )
}
