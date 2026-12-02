package com.taha.azanquran

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.dhikr.DailyInspirationCatalog
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.IslamicCalendarEvents
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.notifications.BatteryOptimizationDiagnostics
import com.taha.azanquran.notifications.DeviceCompatibilityHelper
import com.taha.azanquran.notifications.IslamicGreetingCardHelper
import com.taha.azanquran.notifications.OemManufacturerGroup
import com.taha.azanquran.ui.components.AboutAndPrivacyBottomSheet
import com.taha.azanquran.ui.components.DailyInspirationCard
import com.taha.azanquran.ui.components.OnboardingWizard
import com.taha.azanquran.ui.components.PermissionRationaleDialog
import com.taha.azanquran.ui.components.PermissionRationaleType
import com.taha.azanquran.ui.components.WorshipAnalyticsCalculator
import com.taha.azanquran.ui.components.WorshipAnalyticsCard
import com.taha.azanquran.ui.theme.NoorAzanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayReadinessFeaturesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun recommendedCalculationMethodMatchesRegion() {
    assertEquals(CalculationMethod.EGYPT, CalculationMethod.recommendedForCountry("Egypt"))
    assertEquals(CalculationMethod.MAKKAH, CalculationMethod.recommendedForCountry("Saudi Arabia"))
    assertEquals(CalculationMethod.GULF, CalculationMethod.recommendedForCountry("UAE"))
    assertEquals(CalculationMethod.ISNA, CalculationMethod.recommendedForCountry("United States"))
    assertEquals(CalculationMethod.KARACHI, CalculationMethod.recommendedForCountry("Pakistan"))
    assertEquals(CalculationMethod.SINGAPORE, CalculationMethod.recommendedForCountry("Indonesia"))
    assertEquals(CalculationMethod.MWL, CalculationMethod.recommendedForCountry("Germany"))
  }

  @Test
  fun hijriDayAdjustmentShiftsFormattedDateAndEvents() {
    val normal = HijriDateConverter.gregorianToHijri(2026, 3, 15, dayAdjustment = 0)
    val plusOne = HijriDateConverter.gregorianToHijri(2026, 3, 15, dayAdjustment = 1)
    val minusOne = HijriDateConverter.gregorianToHijri(2026, 3, 15, dayAdjustment = -1)

    assertNotEquals(normal, plusOne)
    assertNotEquals(normal, minusOne)

    val normalStr = PrayerTimesCalculator.toHijriDateString(2026, 3, 15, AppLanguage.EN, hijriDayAdjustment = 0)
    val shiftedStr = PrayerTimesCalculator.toHijriDateString(2026, 3, 15, AppLanguage.EN, hijriDayAdjustment = 2)
    assertNotEquals(normalStr, shiftedStr)

    val events = IslamicCalendarEvents.upcomingIslamicEvents(
      fromGregorian = GregorianDate(2026, 3, 15),
      hijriDayAdjustment = 1,
    )
    assertTrue(events.isNotEmpty())
  }

  @Test
  fun worshipAnalyticsCalculatorComputesWeeklyAndMonthlyStats() {
    val refCal = Calendar.getInstance().apply {
      set(2026, Calendar.NOVEMBER, 18, 12, 0, 0)
    }
    val logs = listOf(
      WorshipLog(
        dateKey = "2026-11-18",
        fajrDone = true,
        dhuhrDone = true,
        asrDone = true,
        maghribDone = true,
        ishaDone = true,
        quranPages = 4,
        dhikrCount = 99,
        sunnahCount = 6,
      ),
      WorshipLog(
        dateKey = "2026-11-17",
        fajrDone = true,
        dhuhrDone = true,
        asrDone = false,
        maghribDone = true,
        ishaDone = false,
        quranPages = 2,
        dhikrCount = 33,
        sunnahCount = 2,
      ),
    )

    val weekly = WorshipAnalyticsCalculator.compute(
      logs = logs,
      periodDays = 7,
      isArabic = false,
      referenceCalendar = refCal,
    )
    assertEquals(7, weekly.periodDays)
    assertEquals(7, weekly.dailyBars.size)
    assertEquals(8, weekly.totalFardPrayers)
    assertEquals(35, weekly.maxPossibleFard)
    assertEquals(1, weekly.perfectDaysCount)
    assertEquals(6, weekly.totalQuranPages)
    assertEquals(132, weekly.totalDhikr)

    val monthly = WorshipAnalyticsCalculator.compute(
      logs = logs,
      periodDays = 30,
      isArabic = true,
      referenceCalendar = refCal,
    )
    assertEquals(30, monthly.periodDays)
    assertEquals(150, monthly.maxPossibleFard)
    assertEquals(8, monthly.totalFardPrayers)
  }

  @Test
  fun dailyInspirationCatalogAndSharePngCardsRenderNonEmptyFiles() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals(21, DailyInspirationCatalog.items.size)
    assertEquals(DailyInspirationCatalog.byIndex(0), DailyInspirationCatalog.byIndex(21))

    val item = DailyInspirationCatalog.byIndex(0)
    val inspirationPng = IslamicGreetingCardHelper.renderDailyInspirationPng(
      context = context,
      item = item,
      useArabic = true,
    )
    assertTrue(inspirationPng.exists())
    assertTrue(inspirationPng.length() > 500L)

    val rows = (1..5).map { day ->
      IslamicGreetingCardHelper.RamadanImsakiyahRowData(
        dayNumber = day,
        gregorianLabel = String.format(Locale.US, "Mar %02d", day),
        imsak = "04:45",
        fajr = "04:55",
        maghrib = "18:05",
      )
    }
    val imsakiyahPng = IslamicGreetingCardHelper.renderRamadanImsakiyahPng(
      context = context,
      hijriYear = 1448,
      cityName = "Cairo",
      rows = rows,
      useArabic = true,
    )
    assertTrue(imsakiyahPng.exists())
    assertTrue(imsakiyahPng.length() > 500L)
  }

  @Test
  fun fullScreenIntentDiagnosticsAndCandidateIntentsAreBuilt() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val candidates = DeviceCompatibilityHelper.buildFullScreenIntentSettingsCandidateIntents(context)
    assertTrue(candidates.isNotEmpty())

    val fullReady = BatteryOptimizationDiagnostics(
      oemGroup = OemManufacturerGroup.GENERIC,
      manufacturer = "Google",
      model = "Pixel 9",
      androidRelease = "15",
      sdkInt = 35,
      isIgnoringBatteryOptimizations = true,
      isPowerSaveModeActive = false,
      isBackgroundRestricted = false,
      areNotificationsEnabled = true,
      canScheduleExactAlarms = true,
      canUseFullScreenIntent = true,
    )
    assertEquals(6, fullReady.totalChecksCount)
    assertEquals(6, fullReady.checksPassedCount)
    assertEquals(100, fullReady.readinessPercent)

    val missingFullScreen = fullReady.copy(canUseFullScreenIntent = false)
    assertEquals(5, missingFullScreen.checksPassedCount)
  }

  @Test
  fun onboardingWizardStepsThroughAndCompletes() {
    var completed = false
    composeRule.setContent {
      NoorAzanTheme {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.EN)) {
          OnboardingWizard(
            settings = UserAppSettings(language = AppLanguage.EN, onboardingCompleted = false),
            isFetchingGps = false,
            onSelectLanguage = {},
            onSelectTheme = {},
            onRequestGpsWithRationale = {},
            onSelectCityWithAutoMethod = {},
            onSelectCalculationMethod = {},
            onRequestNotificationsWithRationale = {},
            onCompleteOnboarding = { completed = true },
          )
        }
      }
    }

    composeRule.onNodeWithTag("onboarding_wizard_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("onboarding_next_button").performClick()
    composeRule.onNodeWithTag("onboarding_gps_button").assertIsDisplayed()
    composeRule.onNodeWithTag("onboarding_next_button").performClick()
    composeRule.onNodeWithTag("onboarding_finish_button").performClick()
    assertTrue(completed)
  }

  @Test
  fun permissionRationaleDialogAndAboutSheetRenderAndRespond() {
    var confirmed = false
    composeRule.setContent {
      NoorAzanTheme {
        PermissionRationaleDialog(
          type = PermissionRationaleType.LOCATION,
          language = AppLanguage.EN,
          onConfirm = { confirmed = true },
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("permission_rationale_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("permission_rationale_confirm").performClick()
    assertTrue(confirmed)
  }

  @Test
  fun aboutAndPrivacyBottomSheetDisplaysVersionAndPrivacyPolicy() {
    composeRule.setContent {
      NoorAzanTheme {
        AboutAndPrivacyBottomSheet(
          language = AppLanguage.EN,
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("about_privacy_sheet").assertIsDisplayed()
    composeRule.onNodeWithText("Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Ad-Free").assertIsDisplayed()
    composeRule.onNodeWithTag("about_rate_app_button").assertIsDisplayed()
    composeRule.onNodeWithTag("about_contact_support_button")
      .performScrollTo()
      .assertIsDisplayed()
    assertEquals(
      "tahaquran.support@gmail.com",
      com.taha.azanquran.ui.components.PlayComplianceActions.SUPPORT_EMAIL,
    )
  }

  @Test
  fun dailyInspirationCardCyclesAndAnalyticsTogglesPeriod() {
    composeRule.setContent {
      NoorAzanTheme {
        androidx.compose.foundation.layout.Column {
          DailyInspirationCard(language = AppLanguage.AR)
          WorshipAnalyticsCard(logs = emptyList(), language = AppLanguage.EN)
        }
      }
    }

    composeRule.onNodeWithTag("daily_inspiration_card").assertIsDisplayed()
    composeRule.onNodeWithTag("daily_inspiration_next_button").performClick()
    composeRule.onNodeWithTag("worship_analytics_card").assertIsDisplayed()
    composeRule.onNodeWithTag("analytics_period_30d").performClick()
    composeRule.onNodeWithText("0% • 0/150").assertIsDisplayed()
  }
}
