package com.taha.azanquran.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.ui.screens.MonthlyPrayerCalendarScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MonthlyPrayerCalendarTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun calculateMonth_generatesExactDayCountForLeapAndStandardMonths() {
    val febLeap = PrayerTimesCalculator.calculateMonth(
      year = 2024,
      month = 2,
      latitude = 31.2653,
      longitude = 32.3019,
      timeZoneId = "Africa/Cairo",
      cityName = "Port Said",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
    )
    assertEquals(29, febLeap.size)
    assertEquals("2024-02-01", febLeap.first().dateKey)
    assertEquals("2024-02-29", febLeap.last().dateKey)

    val nov2026 = PrayerTimesCalculator.calculateMonth(
      year = 2026,
      month = 11,
      latitude = 31.2653,
      longitude = 32.3019,
      timeZoneId = "Africa/Cairo",
      cityName = "Port Said",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
    )
    assertEquals(30, nov2026.size)
    assertEquals("2026-11-30", nov2026.last().dateKey)
  }

  @Test
  fun monthlyPrayerCalendar_displaysGridSelectedDayAndSwitchesMonths() {
    val settings = UserAppSettings(
      calculationMethod = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
    )
    composeRule.setContent {
      NoorAzanTheme {
        MonthlyPrayerCalendarScreen(
          settings = settings,
          todayDate = GregorianDate(2026, 11, 15),
          onBack = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("monthly_header_label")
      .assertIsDisplayed()
      .assertTextContains("November 2026", substring = true)

    // Select day 20 in calendar grid and verify selected day card updates
    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_calendar_grid"))
    composeRule.onNodeWithTag("calendar_day_20").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_selected_day_card"))
    composeRule.onNodeWithTag("monthly_selected_gregorian")
      .assertIsDisplayed()
      .assertTextContains("20 November 2026", substring = true)
    composeRule.onNodeWithTag("monthly_selected_hijri")
      .assertIsDisplayed()
      .assertTextContains("9 Jumada al-Thani 1448 AH", substring = true)

    // Switch to next month (December 2026) and verify trend card updates
    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_calendar_navigator"))
    composeRule.onNodeWithTag("monthly_next_month").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("monthly_header_label")
      .assertIsDisplayed()
      .assertTextContains("December 2026", substring = true)

    // Switch focused trend prayer to Maghrib
    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_trend_card"))
    composeRule.onNodeWithTag("trend_prayer_chip_maghrib").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("monthly_trend_card").assertIsDisplayed()
  }
}
