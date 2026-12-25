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
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.notifications.AzanPlaybackForegroundService
import com.taha.azanquran.ui.screens.SettingsScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.theme.colorSchemeFor
import com.taha.azanquran.ui.theme.dynamicSkyAccents
import com.taha.azanquran.ui.theme.nurAlFajrSkyGradient
import com.taha.azanquran.ui.theme.paletteAccentsFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
  fun allNinePalettesHaveDistinctSchemesAndMakkahDarkIsPureAmoledBlack() {
    assertEquals(9, ThemePalette.entries.size)

    val lightPrimaries = ThemePalette.entries.map { colorSchemeFor(it, darkTheme = false).primary }.toSet()
    val darkPrimaries = ThemePalette.entries.map { colorSchemeFor(it, darkTheme = true).primary }.toSet()
    val heroGradients = ThemePalette.entries.map { paletteAccentsFor(it).heroGradient }.toSet()

    assertEquals(9, lightPrimaries.size)
    assertEquals(9, darkPrimaries.size)
    assertEquals(9, heroGradients.size)

    val makkahDark = colorSchemeFor(ThemePalette.MAKKAH_AMOLED, darkTheme = true)
    assertEquals(Color(0xFF000000), makkahDark.background)

    ThemePalette.entries.forEach { palette ->
      assertEquals(palette, ThemePalette.fromKey(palette.key))
    }
    assertEquals(ThemePalette.TAHA_NAVY, ThemePalette.fromKey("unknown_key"))
  }

  @Test
  fun nurAlFajrSkyGradient_returnsValidStopsAndDiffersAcrossPrayersAndModes() {
    val allTargets: List<PrayerName?> = PrayerName.entries + null
    allTargets.forEach { prayer ->
      val darkStops = nurAlFajrSkyGradient(prayer, darkTheme = true)
      val lightStops = nurAlFajrSkyGradient(prayer, darkTheme = false)
      assertTrue("Expected 3 or 4 dark stops for $prayer", darkStops.size in 3..4)
      assertTrue("Expected 3 or 4 light stops for $prayer", lightStops.size in 3..4)
      assertNotEquals("Expected dark/light first stop to differ for $prayer", darkStops.first(), lightStops.first())
    }

    assertNotEquals(
      nurAlFajrSkyGradient(PrayerName.ISHA, darkTheme = true),
      nurAlFajrSkyGradient(PrayerName.FAJR, darkTheme = true),
    )
    assertNotEquals(
      nurAlFajrSkyGradient(PrayerName.ISHA, darkTheme = false),
      nurAlFajrSkyGradient(PrayerName.FAJR, darkTheme = false),
    )
    assertNotEquals(
      dynamicSkyAccents(PrayerName.FAJR, isDark = true).heroGradient,
      dynamicSkyAccents(PrayerName.MAGHRIB, isDark = true).heroGradient,
    )
    assertNotEquals(
      dynamicSkyAccents(PrayerName.DHUHR, isDark = false).heroGradient,
      dynamicSkyAccents(PrayerName.ISHA, isDark = false).heroGradient,
    )
  }

  @Test
  fun azanShouldStopForVolumeChange_handlesBoundaryCases() {
    assertFalse(AzanPlaybackForegroundService.azanShouldStopForVolumeChange(5, 5))
    assertTrue(AzanPlaybackForegroundService.azanShouldStopForVolumeChange(5, 6))
    assertFalse(AzanPlaybackForegroundService.azanShouldStopForVolumeChange(-1, 4))
    assertFalse(AzanPlaybackForegroundService.azanShouldStopForVolumeChange(0, 0))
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

    composeRule.onNodeWithTag("settings_palette_nur_alfajr").performScrollTo().performClick()
    assertEquals(ThemePalette.NUR_ALFAJR, selectedPalette)

    composeRule.onNodeWithTag("settings_palette_dynamic_sky").performScrollTo().performClick()
    assertEquals(ThemePalette.DYNAMIC_SKY, selectedPalette)

    composeRule.onNodeWithTag("settings_palette_sanctuary_light").performScrollTo().performClick()
    assertEquals(ThemePalette.SANCTUARY_LIGHT, selectedPalette)

    composeRule.onNodeWithTag("settings_palette_editorial_mono").performScrollTo().performClick()
    assertEquals(ThemePalette.EDITORIAL_MONO, selectedPalette)
  }
}
