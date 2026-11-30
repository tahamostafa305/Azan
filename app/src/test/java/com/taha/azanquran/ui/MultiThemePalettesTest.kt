package com.taha.azanquran.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.data.local.WorshipBackupManager
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.screens.SettingsScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.theme.colorSchemeFor
import com.taha.azanquran.ui.theme.paletteAccentsFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiThemePalettesTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun allFivePalettesHaveDistinctSchemesAndMakkahDarkIsPureAmoledBlack() {
    assertEquals(5, ThemePalette.entries.size)

    val lightPrimaries = ThemePalette.entries.map { colorSchemeFor(it, darkTheme = false).primary }.toSet()
    val darkPrimaries = ThemePalette.entries.map { colorSchemeFor(it, darkTheme = true).primary }.toSet()
    val heroGradients = ThemePalette.entries.map { paletteAccentsFor(it).heroGradient }.toSet()

    assertEquals(5, lightPrimaries.size)
    assertEquals(5, darkPrimaries.size)
    assertEquals(5, heroGradients.size)

    val makkahDark = colorSchemeFor(ThemePalette.MAKKAH_AMOLED, darkTheme = true)
    assertEquals(Color(0xFF000000), makkahDark.background)

    ThemePalette.entries.forEach { palette ->
      assertEquals(palette, ThemePalette.fromKey(palette.key))
    }
    assertEquals(ThemePalette.TAHA_NAVY, ThemePalette.fromKey("unknown_key"))
  }

  @Test
  fun settingsRepositoryAndBackupPersistThemePalette() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = SettingsRepository(context)

    repo.setThemePalette(ThemePalette.ANDALUSIAN_EMERALD)
    assertEquals(ThemePalette.ANDALUSIAN_EMERALD, repo.settingsFlow.first().themePalette)

    val backupJson = WorshipBackupManager.exportToJsonString(context)
    val exportedPalette = org.json.JSONObject(backupJson)
      .getJSONObject("settings")
      .getString("themePalette")
    assertEquals(ThemePalette.ANDALUSIAN_EMERALD.key, exportedPalette)

    repo.setThemePalette(ThemePalette.TAHA_NAVY)
    assertEquals(ThemePalette.TAHA_NAVY, repo.settingsFlow.first().themePalette)

    val restoreResult = WorshipBackupManager.importFromJsonString(context, backupJson)
    assertTrue(restoreResult.isSuccess)
    assertEquals(ThemePalette.ANDALUSIAN_EMERALD, repo.settingsFlow.first().themePalette)
  }

  @Test
  fun settingsScreenShowsAllFivePalettesAndTriggersSelectionCallback() {
    var selectedPalette: ThemePalette? = null

    composeRule.setContent {
      NoorAzanTheme(
        themeMode = ThemeMode.LIGHT,
        themePalette = ThemePalette.TAHA_NAVY,
      ) {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.AR)) {
          SettingsScreen(
            settings = UserAppSettings(
              language = AppLanguage.AR,
              themeMode = ThemeMode.LIGHT,
              themePalette = ThemePalette.TAHA_NAVY,
            ),
            onBack = {},
            onOpenLanguageDialog = {},
            onThemeChange = {},
            onThemePaletteChange = { selectedPalette = it },
            onUse24HourChange = {},
            onHijriDayAdjustmentChange = {},
            onMethodChange = {},
            onAsrChange = {},
            onHighLatitudeRuleChange = {},
            onSummerTimeChange = {},
            onManualOffsetChange = { _, _ -> },
            onFullScreenAzanChange = {},
            onOngoingCountdownChange = {},
            onKhushuChange = { _, _, _, _ -> },
            onPreReminder15mChange = {},
            onIqamah15mChange = {},
            onCustomAzanUriChange = {},
            onMorningAthkarChange = { _, _, _ -> },
            onEveningAthkarChange = { _, _, _ -> },
            onFridayKahfChange = {},
            onTahajjudChange = {},
            onDuhaReminderChange = {},
            onSunnahFastingReminderChange = {},
            onDailyInspirationChange = {},
            onPeriodicReminderEnabledChange = {},
            onPeriodicReminderModeChange = {},
            onPeriodicReminderIntervalChange = {},
            onPeriodicReminderReciterChange = {},
            onTestPeriodicReminder = {},
            onOpenOptimizationGuide = {},
            onOpenAboutAndPrivacy = {},
            onNotifyStatus = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("settings_palette_picker").assertIsDisplayed()
    ThemePalette.entries.forEach { palette ->
      composeRule.onNodeWithTag("settings_palette_${palette.name.lowercase()}").assertExists()
    }

    composeRule.onNodeWithTag("settings_palette_makkah_amoled").performScrollTo().performClick()
    assertEquals(ThemePalette.MAKKAH_AMOLED, selectedPalette)

    composeRule.onNodeWithTag("settings_palette_fajr_dusk").performScrollTo().performClick()
    assertEquals(ThemePalette.FAJR_DUSK, selectedPalette)
  }
}
