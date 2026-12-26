package com.taha.azanquran.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.screens.SettingsScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h5800dp-xxhdpi")
class RedesignFullSettingsRenderTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun screenshotsDir(): File {
    val userDir = File(System.getProperty("user.dir") ?: ".")
    val projectRoot = if (userDir.name == "app") userDir.parentFile ?: userDir else userDir
    return File(projectRoot, "screenshots").apply { mkdirs() }
  }

  @Test
  fun fullRedesignSettings_containsAllSections_fallbackWorks_andSavesFullPng() {
    var fallbackClicked = false
    var capturedView: View? = null
    val settings = UserAppSettings(
      language = AppLanguage.AR,
      activeCity = OfflineCities.findById("cairo"),
    )

    composeRule.setContent {
      NoorAzanTheme(
        themeMode = ThemeMode.DARK,
        themePalette = ThemePalette.TAHA_NAVY,
      ) {
        CompositionLocalProvider(
          LocalLayoutDirection provides LayoutDirection.Rtl,
          LocalAppStrings provides stringsFor(AppLanguage.AR),
        ) {
          capturedView = LocalView.current
          SettingsScreen(
            settings = settings,
            onBack = {},
            onOpenLanguageDialog = {},
            onThemeChange = {},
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
            onSyncWearOs = {},
            redesignTheme = true,
            onOpenClassicSettings = { fallbackClicked = true },
          )
        }
      }
    }
    composeRule.waitForIdle()

    val root = requireNotNull(capturedView).rootView
    val w = root.width.coerceAtLeast(1)
    val h = root.height.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    root.draw(canvas)

    val outFile = File(screenshotsDir(), "07_settings_full.png")
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    bitmap.recycle()
    assertTrue("Screenshot should be saved", outFile.exists() && outFile.length() > 10_000)

    val list = composeRule.onNodeWithTag("settings_list")
    val expectedSections = listOf(
      "المظهر واللغة والتقويم الهجري",
      "الواجهة الجديدة / القديمة",
      "حساب مواقيت الصلاة",
      "الأذان والخشوع والصوت المخصص",
      "تشخيص الأذان",
      "الأذكار والسنن والتذكير الصوتي",
      "الموثوقية، النسخ الاحتياطي والدعم",
      "ميزات إضافية",
    )
    expectedSections.forEach { title ->
      list.performScrollToNode(hasText(title))
      composeRule.onNodeWithText(title).assertIsDisplayed()
    }

    list.performScrollToNode(hasTestTag("settings_open_classic_button"))
    composeRule.onNodeWithTag("settings_open_classic_button").performClick()
    assertTrue("Classic settings fallback button must trigger callback", fallbackClicked)
  }
}
