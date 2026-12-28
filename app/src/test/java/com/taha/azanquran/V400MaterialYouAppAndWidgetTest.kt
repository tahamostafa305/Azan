package com.taha.azanquran

import android.app.Application
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.screens.SettingsScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.theme.isDynamicColorEnabled
import com.taha.azanquran.ui.theme.setDynamicColorEnabled
import com.taha.azanquran.widget.BigNextPrayerWidget4x2Provider
import com.taha.azanquran.widget.BigNextPrayerWidget4x4Provider
import com.taha.azanquran.widget.CountdownWidgetTheme
import com.taha.azanquran.widget.CountdownWidgetThemeStore
import com.taha.azanquran.widget.WidgetStyleHelper
import com.taha.azanquran.widget.resolveWidgetPreviewColors
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V400MaterialYouAppAndWidgetTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    setDynamicColorEnabled(app, false)
    WidgetStyleHelper.setWidgetColor(app, null)
  }

  @After
  fun tearDown() {
    setDynamicColorEnabled(app, false)
    WidgetStyleHelper.setWidgetColor(app, null)
  }

  @Test
  fun countdownWidgetTheme_fromKeyResolvesMaterialYouAndExistingThemes() {
    assertEquals(CountdownWidgetTheme.MATERIAL_YOU, CountdownWidgetTheme.fromKey("material_you"))
    assertEquals("material_you", CountdownWidgetTheme.MATERIAL_YOU.key)
    assertEquals("ألوان النظام (Material You)", CountdownWidgetTheme.MATERIAL_YOU.titleAr)
    assertEquals("Material You (Dynamic)", CountdownWidgetTheme.MATERIAL_YOU.titleEn)

    assertEquals(CountdownWidgetTheme.REDESIGN_NIGHT, CountdownWidgetTheme.fromKey("redesign_night"))
    assertEquals(CountdownWidgetTheme.EMERALD_GOLD, CountdownWidgetTheme.fromKey("emerald_gold"))
    assertEquals(CountdownWidgetTheme.MIDNIGHT_SAPPHIRE, CountdownWidgetTheme.fromKey("midnight_sapphire"))
    assertEquals(CountdownWidgetTheme.WARM_PARCHMENT, CountdownWidgetTheme.fromKey("warm_parchment"))
    assertEquals(CountdownWidgetTheme.FOLLOW_SETTINGS, CountdownWidgetTheme.fromKey("follow_settings"))
    assertEquals(CountdownWidgetTheme.REDESIGN_NIGHT, CountdownWidgetTheme.fromKey("unknown"))
  }

  @Test
  fun resolveMaterialYouPalette_returnsOpaqueColorsMeetingWcagContrastInDarkAndLightModes() {
    listOf(true, false).forEach { isDark ->
      val palette = CountdownWidgetThemeStore.resolveMaterialYouPalette(app, isDark = isDark)

      listOf(
        "primaryTextColor" to palette.primaryTextColor,
        "accentTextColor" to palette.accentTextColor,
        "secondaryTextColor" to palette.secondaryTextColor,
        "effectiveCardBackgroundArgb" to palette.effectiveCardBackgroundArgb,
        "effectivePillBackgroundArgb" to palette.effectivePillBackgroundArgb,
      ).forEach { (role, argb) ->
        assertEquals(
          "Expected opaque alpha for $role (isDark=$isDark)",
          0xFF,
          argb ushr 24,
        )
      }

      listOf(
        "primary" to palette.primaryTextColor,
        "accent" to palette.accentTextColor,
        "secondary" to palette.secondaryTextColor,
      ).forEach { (role, fg) ->
        val cardContrast = CountdownWidgetThemeStore.contrastRatio(fg, palette.effectiveCardBackgroundArgb)
        val pillContrast = CountdownWidgetThemeStore.contrastRatio(fg, palette.effectivePillBackgroundArgb)
        assertTrue(
          "Material You (isDark=$isDark) $role on card contrast %.2f < 4.5".format(cardContrast),
          cardContrast >= 4.5,
        )
        assertTrue(
          "Material You (isDark=$isDark) $role on pill contrast %.2f < 4.5".format(pillContrast),
          pillContrast >= 4.5,
        )
      }

      val preview = resolveWidgetPreviewColors(
        theme = CountdownWidgetTheme.MATERIAL_YOU,
        savedWidgetColorArgb = null,
        materialYouPalette = palette,
      )
      assertEquals(palette.effectiveCardBackgroundArgb, preview.cardSurfaceArgb)
      assertEquals(palette.effectivePillBackgroundArgb, preview.pillBackgroundArgb)
      assertEquals(palette.primaryTextColor, preview.primaryTextArgb)
      assertEquals(palette.accentTextColor, preview.accentTextArgb)
      assertEquals(palette.secondaryTextColor, preview.secondaryTextArgb)
    }
  }

  @Test
  fun buildRemoteViews_4x2And4x4_renderCleanlyWithMaterialYouTheme() {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(activeCity = cairo, language = AppLanguage.AR)
    val now = System.currentTimeMillis()
    val elapsed = 100_000L
    val isDark = (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES
    val expectedPalette = CountdownWidgetThemeStore.resolveMaterialYouPalette(app, isDark = isDark)

    val (rv4x2, delay4x2) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = now,
      elapsedRealtimeMillis = elapsed,
      theme = CountdownWidgetTheme.MATERIAL_YOU,
    )
    assertTrue(delay4x2 > 0L)
    val inflated4x2 = rv4x2.apply(app, FrameLayout(app))
    val container4x2 = inflated4x2.findViewById<View>(R.id.widget_container)
    assertRounded9dpBackground("4x2 Material You", container4x2)
    assertEquals(
      expectedPalette.effectiveCardBackgroundArgb,
      container4x2.backgroundTintList?.defaultColor,
    )
    assertEquals(
      expectedPalette.primaryTextColor,
      inflated4x2.findViewById<TextView>(R.id.big4x2_next_prayer_name).currentTextColor,
    )
    assertEquals(
      expectedPalette.accentTextColor,
      inflated4x2.findViewById<Chronometer>(R.id.big4x2_countdown).currentTextColor,
    )
    assertEquals(
      expectedPalette.secondaryTextColor,
      inflated4x2.findViewById<TextView>(R.id.big4x2_starts_in).currentTextColor,
    )

    val (rv4x4, delay4x4) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = now,
      elapsedRealtimeMillis = elapsed,
      theme = CountdownWidgetTheme.MATERIAL_YOU,
    )
    assertTrue(delay4x4 > 0L)
    val inflated4x4 = rv4x4.apply(app, FrameLayout(app))
    val container4x4 = inflated4x4.findViewById<View>(R.id.widget_container)
    assertRounded9dpBackground("4x4 Material You", container4x4)
    assertEquals(
      expectedPalette.effectiveCardBackgroundArgb,
      container4x4.backgroundTintList?.defaultColor,
    )
    assertEquals(
      expectedPalette.primaryTextColor,
      inflated4x4.findViewById<TextView>(R.id.big4x4_next_prayer_name).currentTextColor,
    )
    assertEquals(
      expectedPalette.accentTextColor,
      inflated4x4.findViewById<Chronometer>(R.id.big4x4_countdown).currentTextColor,
    )
    assertEquals(
      expectedPalette.secondaryTextColor,
      inflated4x4.findViewById<TextView>(R.id.big4x4_starts_in).currentTextColor,
    )
  }

  @Test
  fun dynamicColorPreference_roundTripAndSettingsTogglePersist() {
    assertFalse(isDynamicColorEnabled(app))
    setDynamicColorEnabled(app, true)
    assertTrue(isDynamicColorEnabled(app))
    setDynamicColorEnabled(app, false)
    assertFalse(isDynamicColorEnabled(app))

    composeRule.setContent {
      NoorAzanTheme(
        themeMode = ThemeMode.DARK,
        themePalette = ThemePalette.TAHA_NAVY,
      ) {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.EN)) {
          SettingsScreen(
            settings = UserAppSettings(
              language = AppLanguage.EN,
              themeMode = ThemeMode.DARK,
              themePalette = ThemePalette.TAHA_NAVY,
            ),
            onBack = {},
            onOpenLanguageDialog = {},
            onThemeChange = {},
            onThemePaletteChange = {},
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

    val toggle = composeRule.onNodeWithTag("settings_material_you_toggle")
    toggle.performScrollTo()
    toggle.assertIsOff()

    toggle.performClick()
    toggle.assertIsOn()
    assertTrue(isDynamicColorEnabled(app))

    toggle.performClick()
    toggle.assertIsOff()
    assertFalse(isDynamicColorEnabled(app))
  }

  private fun assertRounded9dpBackground(label: String, container: View) {
    val bg = container.background
    assertNotNull("$label background must not be null", bg)
    assertFalse("$label must not use flat ColorDrawable", bg is ColorDrawable)
    assertTrue("$label must use rounded GradientDrawable", bg is GradientDrawable)
    val expectedRadiusPx = 9f * app.resources.displayMetrics.density
    assertEquals("$label corner radius", expectedRadiusPx, (bg as GradientDrawable).cornerRadius, 0.5f)
  }
}
