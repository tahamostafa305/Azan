package com.taha.azanquran.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.notifications.BatteryOptimizationDiagnostics
import com.taha.azanquran.notifications.OemManufacturerGroup
import com.taha.azanquran.ui.components.CalculationAndSettingsDialog
import com.taha.azanquran.ui.screens.OptimizationGuideScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OptimizationGuideScreenTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  @Config(qualifiers = "w360dp-h640dp")
  fun phoneRestrictedXiaomiDevice_showsWarningsChecksAndTahaSteps() {
    val diagnostics = BatteryOptimizationDiagnostics(
      oemGroup = OemManufacturerGroup.XIAOMI,
      manufacturer = "Xiaomi",
      model = "Redmi Note 13",
      androidRelease = "14",
      sdkInt = 34,
      isIgnoringBatteryOptimizations = false,
      isPowerSaveModeActive = true,
      isBackgroundRestricted = true,
      areNotificationsEnabled = true,
      canScheduleExactAlarms = false,
    )

    composeRule.setContent {
      NoorAzanTheme {
        OptimizationGuideScreen(
          language = AppLanguage.EN,
          onBack = {},
          diagnosticsOverride = diagnostics,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_single_column").assertIsDisplayed()
    composeRule.onNodeWithTag("optimization_status_badge").assertTextContains("Action Needed")
    composeRule.onNodeWithTag("power_saver_active_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("background_restricted_banner").assertIsDisplayed()

    composeRule.onNodeWithTag("optimization_guide_single_list")
      .performScrollToNode(hasTestTag("guide_open_battery_settings_button"))
    composeRule.onNodeWithTag("guide_open_battery_settings_button").assertIsDisplayed()
    composeRule.onNodeWithTag("guide_open_oem_settings_button").assertIsDisplayed()
    composeRule.onNodeWithTag("guide_open_exact_alarm_button").assertIsDisplayed()

    composeRule.onNodeWithTag("optimization_guide_single_list")
      .performScrollToNode(hasTestTag("oem_step_1"))
    composeRule.onNodeWithTag("active_oem_guide_title").assertTextContains("Xiaomi", substring = true)
    composeRule.onNodeWithTag("oem_step_1").assertIsDisplayed()

    // Switch OEM guide chip to Samsung and verify Taha instructions update
    composeRule.onNodeWithTag("oem_chip_samsung").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("active_oem_guide_title").assertTextContains("Samsung", substring = true)
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun tabletOptimalDevice_rendersTwoPaneAnd100PercentReady() {
    val diagnostics = BatteryOptimizationDiagnostics(
      oemGroup = OemManufacturerGroup.SAMSUNG,
      manufacturer = "Samsung",
      model = "Galaxy Tab S9",
      androidRelease = "15",
      sdkInt = 35,
      isIgnoringBatteryOptimizations = true,
      isPowerSaveModeActive = false,
      isBackgroundRestricted = false,
      areNotificationsEnabled = true,
      canScheduleExactAlarms = true,
    )

    composeRule.setContent {
      NoorAzanTheme {
        OptimizationGuideScreen(
          language = AppLanguage.EN,
          onBack = {},
          diagnosticsOverride = diagnostics,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertIsDisplayed()
    composeRule.onNodeWithTag("optimization_guide_status_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("optimization_guide_steps_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("optimization_status_badge").assertTextContains("Ready")
    composeRule.onNodeWithTag("optimization_readiness_percent").assertTextContains("100%")
    composeRule.onNodeWithTag("power_saver_active_banner").assertDoesNotExist()
    composeRule.onNodeWithTag("background_restricted_banner").assertDoesNotExist()
    composeRule.onNodeWithTag("oem_step_1").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun arabicOptimizationGuide_displaysLocalizedArabicGuidanceForTaha() {
    val diagnostics = BatteryOptimizationDiagnostics(
      oemGroup = OemManufacturerGroup.HUAWEI_HONOR,
      manufacturer = "HUAWEI",
      model = "MatePad",
      androidRelease = "13",
      sdkInt = 33,
      isIgnoringBatteryOptimizations = false,
      isPowerSaveModeActive = false,
      isBackgroundRestricted = false,
      areNotificationsEnabled = true,
      canScheduleExactAlarms = true,
    )

    composeRule.setContent {
      NoorAzanTheme {
        OptimizationGuideScreen(
          language = AppLanguage.AR,
          onBack = {},
          diagnosticsOverride = diagnostics,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("optimization_guide_title").assertTextContains("دليل تحسين الإشعارات")
    composeRule.onNodeWithTag("active_oem_guide_title").assertTextContains("هواوي", substring = true)
    composeRule.onNodeWithTag("oem_step_1").assertIsDisplayed()
  }

  @Test
  fun settingsDialog_openOptimizationGuideButton_triggersNavigationCallback() {
    var openedGuide = false
    composeRule.setContent {
      NoorAzanTheme {
        CalculationAndSettingsDialog(
          selectedMethod = CalculationMethod.EGYPT,
          selectedAsr = AsrJuristic.STANDARD,
          selectedTheme = ThemeMode.SYSTEM,
          use24Hour = false,
          onMethodChange = {},
          onAsrChange = {},
          onThemeChange = {},
          onUse24HourChange = {},
          onOpenOptimizationGuide = { openedGuide = true },
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("open_optimization_guide_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertTrue(openedGuide)
  }
}
