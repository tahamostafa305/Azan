package com.taha.azanquran.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.ui.screens.PrayersDashboardScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HijriDashboardUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun dashboard_displaysCurrentHijriDate_and_opensBidirectionalConverter() {
    val schedule = PrayerTimesCalculator.calculateDay(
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
    val uiState = PrayerDashboardUiState(
      settings = UserAppSettings(),
      schedule = schedule,
      nextPrayer = schedule.entries.first { it.prayer == PrayerName.DHUHR },
      countdownText = "01:23:45",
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
    composeRule.onNodeWithTag("dashboard_brand_title")
      .assertIsDisplayed()
      .assertTextContains("Taha", substring = true)
    composeRule.onNodeWithTag("dashboard_hijri_date_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("hero_soundwave_pill").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_single_column_list")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("prayer_row_fajr"))
    composeRule.onNodeWithTag("prayer_row_fajr").assertIsDisplayed()

    composeRule.onNodeWithTag("dashboard_single_column_list")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("dashboard_hijri_card"))
    composeRule.onNodeWithTag("dashboard_hijri_card").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_hijri_full_text")
      .assertIsDisplayed()
      .assertTextContains("4 Jumada al-Thani 1448 AH", substring = true)

    // Open converter sheet from dashboard card
    composeRule.onNodeWithTag("open_hijri_converter_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("converter_result_hijri")
      .assertIsDisplayed()
      .assertTextContains("4 Jumada al-Thani 1448 AH", substring = true)
    composeRule.onNodeWithTag("converter_result_gregorian")
      .assertIsDisplayed()
      .assertTextContains("15 November 2026", substring = true)

    // Apply +1 lunar adjustment and verify Hijri day shifts to 5
    composeRule.onNodeWithTag("converter_adj_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("converter_result_hijri")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("5 Jumada al-Thani 1448 AH", substring = true)

    // Jump to 1 Ramadan milestone and verify Hijri -> Gregorian updates
    composeRule.onNodeWithTag("converter_preset_ramadan").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("converter_result_hijri")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("1 Ramadan 1448 AH", substring = true)
  }
}
