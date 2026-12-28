package com.taha.azanquran.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BigNextPrayerWidgetThemeTest {

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    WidgetStyleHelper.setWidgetColor(app, null)
    CountdownWidgetThemeStore.clearThemeForWidget(app, 101)
    CountdownWidgetThemeStore.clearThemeForWidget(app, 102)
    CountdownWidgetThemeStore.clearThemeForWidget(app, 103)
  }

  @Test
  fun themeStore_persistsPerWidgetIdAndClearsOnDeleted() {
    assertEquals(
      CountdownWidgetTheme.REDESIGN_NIGHT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 103),
    )

    CountdownWidgetThemeStore.setThemeForWidget(app, 101, CountdownWidgetTheme.MIDNIGHT_SAPPHIRE)
    CountdownWidgetThemeStore.setThemeForWidget(app, 102, CountdownWidgetTheme.WARM_PARCHMENT)

    assertEquals(
      CountdownWidgetTheme.MIDNIGHT_SAPPHIRE,
      CountdownWidgetThemeStore.getThemeForWidget(app, 101),
    )
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 102),
    )
    assertEquals(
      CountdownWidgetTheme.REDESIGN_NIGHT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 103),
    )

    BigNextPrayerWidget4x2Provider().onDeleted(app, intArrayOf(101))
    assertEquals(
      CountdownWidgetTheme.REDESIGN_NIGHT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 101),
    )
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 102),
    )

    BigNextPrayerWidget4x4Provider().onDeleted(app, intArrayOf(102))
    assertEquals(
      CountdownWidgetTheme.REDESIGN_NIGHT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 102),
    )
  }

  @Test
  fun buildRemoteViews_4x2_appliesAllThreeThemesWithDistinctColors() {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(activeCity = cairo, language = AppLanguage.AR)
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    val observedPrimaryColors = mutableMapOf<CountdownWidgetTheme, Int>()
    val observedAccentColors = mutableMapOf<CountdownWidgetTheme, Int>()
    val observedSecondaryColors = mutableMapOf<CountdownWidgetTheme, Int>()

    CountdownWidgetTheme.entries.forEach { theme ->
      val (remoteViews, rawDelay) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
        context = app,
        settings = settings,
        nowMillis = now,
        elapsedRealtimeMillis = elapsed,
        theme = theme,
      )
      assertTrue(rawDelay > 0L)

      val inflated = remoteViews.apply(app, FrameLayout(app))
      val container = inflated.findViewById<android.view.View>(R.id.widget_container)
      val brandView = inflated.findViewById<TextView>(R.id.big4x2_brand)
      val cityView = inflated.findViewById<TextView>(R.id.big4x2_city)
      val nextLabelView = inflated.findViewById<TextView>(R.id.big4x2_next_prayer_label)
      val nextNameView = inflated.findViewById<TextView>(R.id.big4x2_next_prayer_name)
      val nextTimeView = inflated.findViewById<TextView>(R.id.big4x2_next_prayer_time)
      val startsInView = inflated.findViewById<TextView>(R.id.big4x2_starts_in)
      val chronometer = inflated.findViewById<Chronometer>(R.id.big4x2_countdown)

      assertNotNull(container.background)
      assertEquals(theme.accentTextColor, brandView.currentTextColor)
      assertEquals(theme.primaryTextColor, cityView.currentTextColor)
      assertEquals(theme.secondaryTextColor, nextLabelView.currentTextColor)
      assertEquals(theme.primaryTextColor, nextNameView.currentTextColor)
      assertEquals(theme.accentTextColor, nextTimeView.currentTextColor)
      assertEquals(theme.secondaryTextColor, startsInView.currentTextColor)
      assertEquals(theme.accentTextColor, chronometer.currentTextColor)

      observedPrimaryColors[theme] = nextNameView.currentTextColor
      observedAccentColors[theme] = chronometer.currentTextColor
      observedSecondaryColors[theme] = startsInView.currentTextColor
    }

    assertEquals(4, observedPrimaryColors.values.toSet().size)
    assertEquals(4, observedSecondaryColors.values.toSet().size)
    assertNotEquals(
      observedAccentColors[CountdownWidgetTheme.EMERALD_GOLD],
      observedAccentColors[CountdownWidgetTheme.WARM_PARCHMENT],
    )
  }

  @Test
  fun buildRemoteViews_4x4_appliesAllThreeThemesWithDistinctColors() {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(activeCity = cairo, language = AppLanguage.EN)
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    val observedPrimaryColors = mutableMapOf<CountdownWidgetTheme, Int>()
    val observedAccentColors = mutableMapOf<CountdownWidgetTheme, Int>()

    CountdownWidgetTheme.entries.forEach { theme ->
      val (remoteViews, rawDelay) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
        context = app,
        settings = settings,
        nowMillis = now,
        elapsedRealtimeMillis = elapsed,
        theme = theme,
      )
      assertTrue(rawDelay > 0L)

      val inflated = remoteViews.apply(app, FrameLayout(app))
      val container = inflated.findViewById<android.view.View>(R.id.widget_container)
      val brandView = inflated.findViewById<TextView>(R.id.big4x4_brand)
      val cityHijriView = inflated.findViewById<TextView>(R.id.big4x4_city_hijri)
      val nextLabelView = inflated.findViewById<TextView>(R.id.big4x4_next_prayer_label)
      val nextNameView = inflated.findViewById<TextView>(R.id.big4x4_next_prayer_name)
      val nextTimeView = inflated.findViewById<TextView>(R.id.big4x4_next_prayer_time)
      val startsInView = inflated.findViewById<TextView>(R.id.big4x4_starts_in)
      val chronometer = inflated.findViewById<Chronometer>(R.id.big4x4_countdown)

      assertNotNull(container.background)
      assertEquals(theme.accentTextColor, brandView.currentTextColor)
      assertEquals(theme.primaryTextColor, cityHijriView.currentTextColor)
      assertEquals(theme.secondaryTextColor, nextLabelView.currentTextColor)
      assertEquals(theme.primaryTextColor, nextNameView.currentTextColor)
      assertEquals(theme.accentTextColor, nextTimeView.currentTextColor)
      assertEquals(theme.secondaryTextColor, startsInView.currentTextColor)
      assertEquals(theme.accentTextColor, chronometer.currentTextColor)

      observedPrimaryColors[theme] = nextNameView.currentTextColor
      observedAccentColors[theme] = chronometer.currentTextColor
    }

    assertEquals(4, observedPrimaryColors.values.toSet().size)
    assertNotEquals(
      observedAccentColors[CountdownWidgetTheme.MIDNIGHT_SAPPHIRE],
      observedAccentColors[CountdownWidgetTheme.WARM_PARCHMENT],
    )
  }

  @Test
  fun manifest_registersConfigActivityForAppWidgetConfigure() {
    val pm = app.packageManager
    val flags = PackageManager.ResolveInfoFlags.of(0)
    val activities = pm.queryIntentActivities(
      Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setPackage(app.packageName),
      flags,
    ).map { it.activityInfo.name }.toSet()

    assertTrue(
      "Expected BigNextPrayerWidgetConfigActivity to be registered for APPWIDGET_CONFIGURE",
      activities.contains(BigNextPrayerWidgetConfigActivity::class.java.name),
    )
  }

  @Test
  fun builtInThemes_meetWcagContrastOnCardAndPillBackgrounds() {
    val builtInThemes = listOf(
      CountdownWidgetTheme.EMERALD_GOLD to 0xFF14110E.toInt(),
      CountdownWidgetTheme.MIDNIGHT_SAPPHIRE to 0xFF14110E.toInt(),
      CountdownWidgetTheme.WARM_PARCHMENT to 0xFFE6D9BD.toInt(),
    )

    builtInThemes.forEach { (theme, _) ->
      val cardBgArgb = theme.previewSurfaceHex.toInt()
      val renderedPillBgArgb = sampleShippedPillPixel(
        cardDrawable = app.getDrawable(theme.backgroundResId)!!,
        pillDrawable = app.getDrawable(theme.pillBackgroundResId)!!,
      )
      val textColors = mapOf(
        "primary" to theme.primaryTextColor,
        "accent" to theme.accentTextColor,
        "secondary" to theme.secondaryTextColor,
      )

      textColors.forEach { (role, fgArgb) ->
        val cardRatio = CountdownWidgetThemeStore.contrastRatio(fgArgb, cardBgArgb)
        val pillRatio = CountdownWidgetThemeStore.contrastRatio(fgArgb, renderedPillBgArgb)
        assertTrue(
          "${theme.name} $role text contrast on card was $cardRatio (< 4.5)",
          cardRatio >= 4.5,
        )
        assertTrue(
          "${theme.name} $role text contrast on real shipped pill was $pillRatio (< 4.5)",
          pillRatio >= 4.5,
        )
      }
    }

    assertTrue(CountdownWidgetThemeStore.isLightColor(0xFFF3E9D2.toInt()))
    assertTrue(CountdownWidgetThemeStore.isLightColor(0xFFFFFFFF.toInt()))
    assertFalse(CountdownWidgetThemeStore.isLightColor(0xFF0D1F1A.toInt()))
    assertFalse(CountdownWidgetThemeStore.isLightColor(0xFF1E293B.toInt()))
  }

  @Test
  fun themeStore_autoSelectsFollowSettingsWhenGlobalWidgetColorSaved() {
    assertEquals(
      CountdownWidgetTheme.REDESIGN_NIGHT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 103),
    )

    WidgetStyleHelper.setWidgetColor(app, 0xFF1B3B5F.toInt())
    assertEquals(
      CountdownWidgetTheme.FOLLOW_SETTINGS,
      CountdownWidgetThemeStore.getThemeForWidget(app, 103),
    )

    CountdownWidgetThemeStore.setThemeForWidget(app, 103, CountdownWidgetTheme.WARM_PARCHMENT)
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 103),
    )

    CountdownWidgetThemeStore.clearThemeForWidget(app, 103)
    WidgetStyleHelper.setWidgetColor(app, null)
    assertEquals(
      CountdownWidgetTheme.REDESIGN_NIGHT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 103),
    )
  }

  @Test
  fun buildRemoteViews_followSettings_adaptsToDarkAndLightGlobalColors() {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(activeCity = cairo, language = AppLanguage.AR)
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    // Dark global color -> light text on dark background
    val darkColor = 0xFF1E293B.toInt()
    WidgetStyleHelper.setWidgetColor(app, darkColor)

    val (rv4x2Dark, delay4x2Dark) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = now,
      elapsedRealtimeMillis = elapsed,
      theme = CountdownWidgetTheme.FOLLOW_SETTINGS,
    )
    assertTrue(delay4x2Dark > 0L)
    val inflated4x2Dark = rv4x2Dark.apply(app, FrameLayout(app))
    val container4x2Dark = inflated4x2Dark.findViewById<View>(R.id.widget_container)
    assertRoundedGradientBackground(container4x2Dark, expectedTintArgb = darkColor)
    assertNotNull(inflated4x2Dark.findViewById<View>(R.id.big4x2_radio_row).background)
    assertEquals(
      CountdownWidgetTheme.FOLLOW_SETTINGS.primaryTextColor,
      inflated4x2Dark.findViewById<TextView>(R.id.big4x2_next_prayer_name).currentTextColor,
    )
    assertEquals(
      CountdownWidgetTheme.FOLLOW_SETTINGS.accentTextColor,
      inflated4x2Dark.findViewById<Chronometer>(R.id.big4x2_countdown).currentTextColor,
    )

    val (rv4x4Dark, delay4x4Dark) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = now,
      elapsedRealtimeMillis = elapsed,
      theme = CountdownWidgetTheme.FOLLOW_SETTINGS,
    )
    assertTrue(delay4x4Dark > 0L)
    val inflated4x4Dark = rv4x4Dark.apply(app, FrameLayout(app))
    val container4x4Dark = inflated4x4Dark.findViewById<View>(R.id.widget_container)
    assertRoundedGradientBackground(container4x4Dark, expectedTintArgb = darkColor)
    assertNotNull(inflated4x4Dark.findViewById<View>(R.id.big4x4_radio_row).background)
    assertEquals(
      CountdownWidgetTheme.FOLLOW_SETTINGS.primaryTextColor,
      inflated4x4Dark.findViewById<TextView>(R.id.big4x4_next_prayer_name).currentTextColor,
    )
    assertEquals(
      CountdownWidgetTheme.FOLLOW_SETTINGS.accentTextColor,
      inflated4x4Dark.findViewById<Chronometer>(R.id.big4x4_countdown).currentTextColor,
    )

    // Light global color -> dark text + light pill on light background
    val lightColor = 0xFFF5ECD7.toInt()
    WidgetStyleHelper.setWidgetColor(app, lightColor)

    val (rv4x2Light, delay4x2Light) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = now,
      elapsedRealtimeMillis = elapsed,
      theme = CountdownWidgetTheme.FOLLOW_SETTINGS,
    )
    assertTrue(delay4x2Light > 0L)
    val inflated4x2Light = rv4x2Light.apply(app, FrameLayout(app))
    val container4x2Light = inflated4x2Light.findViewById<View>(R.id.widget_container)
    assertRoundedGradientBackground(container4x2Light, expectedTintArgb = lightColor)
    assertNotNull(inflated4x2Light.findViewById<View>(R.id.big4x2_radio_row).background)
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT.primaryTextColor,
      inflated4x2Light.findViewById<TextView>(R.id.big4x2_next_prayer_name).currentTextColor,
    )
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT.accentTextColor,
      inflated4x2Light.findViewById<Chronometer>(R.id.big4x2_countdown).currentTextColor,
    )
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT.secondaryTextColor,
      inflated4x2Light.findViewById<TextView>(R.id.big4x2_starts_in).currentTextColor,
    )

    val (rv4x4Light, delay4x4Light) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = now,
      elapsedRealtimeMillis = elapsed,
      theme = CountdownWidgetTheme.FOLLOW_SETTINGS,
    )
    assertTrue(delay4x4Light > 0L)
    val inflated4x4Light = rv4x4Light.apply(app, FrameLayout(app))
    val container4x4Light = inflated4x4Light.findViewById<View>(R.id.widget_container)
    assertRoundedGradientBackground(container4x4Light, expectedTintArgb = lightColor)
    assertNotNull(inflated4x4Light.findViewById<View>(R.id.big4x4_radio_row).background)
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT.primaryTextColor,
      inflated4x4Light.findViewById<TextView>(R.id.big4x4_next_prayer_name).currentTextColor,
    )
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT.accentTextColor,
      inflated4x4Light.findViewById<Chronometer>(R.id.big4x4_countdown).currentTextColor,
    )
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT.secondaryTextColor,
      inflated4x4Light.findViewById<TextView>(R.id.big4x4_starts_in).currentTextColor,
    )
  }

  @Test
  fun followSettings_meetsWcagContrastForAllSixSettingsBackgrounds() {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(activeCity = cairo, language = AppLanguage.AR)
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    val sixSettingsBackgrounds: List<Pair<String, Int?>> = listOf(
      "Default (emerald gradient)" to null,
      "OLED Black (#000000)" to 0xFF000000.toInt(),
      "Royal Navy (#0F172A)" to 0xFF0F172A.toInt(),
      "Deep Emerald (#064E3B)" to 0xFF064E3B.toInt(),
      "Heritage Umber (#292018)" to 0xFF292018.toInt(),
      "Twilight Plum (#2E1065)" to 0xFF2E1065.toInt(),
    )

    sixSettingsBackgrounds.forEach { (label, savedArgb) ->
      WidgetStyleHelper.setWidgetColor(app, savedArgb)
      val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(savedArgb)
      val cardDrawable = app.getDrawable(WidgetStyleHelper.resolveBackgroundDrawableRes(savedArgb))!!
      val pillDrawable = app.getDrawable(palette.pillBackgroundResId)!!
      val renderedPillArgb = sampleShippedPillPixel(cardDrawable, pillDrawable)

      val textRoles = listOf(
        "primary" to palette.primaryTextColor,
        "accent" to palette.accentTextColor,
        "secondary" to palette.secondaryTextColor,
      )
      textRoles.forEach { (role, fg) ->
        val cardContrast = CountdownWidgetThemeStore.contrastRatio(fg, palette.effectiveCardBackgroundArgb)
        val pillContrast = CountdownWidgetThemeStore.contrastRatio(fg, renderedPillArgb)
        assertTrue(
          "$label $role on card contrast %.2f < 4.5".format(cardContrast),
          cardContrast >= 4.5,
        )
        assertTrue(
          "$label $role on real shipped pill contrast %.2f < 4.5".format(pillContrast),
          pillContrast >= 4.5,
        )
      }

      // Also verify the inflated 4x2 and 4x4 widgets keep rounded 24dp shape and apply the accessible colors
      val (rv4x2, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
        context = app,
        settings = settings,
        nowMillis = now,
        elapsedRealtimeMillis = elapsed,
        theme = CountdownWidgetTheme.FOLLOW_SETTINGS,
      )
      val inflated4x2 = rv4x2.apply(app, FrameLayout(app))
      assertRoundedGradientBackground(inflated4x2.findViewById(R.id.widget_container), expectedTintArgb = null)
      val startsIn4x2 = inflated4x2.findViewById<TextView>(R.id.big4x2_starts_in).currentTextColor
      assertEquals("$label 4x2 starts_in color", palette.secondaryTextColor, startsIn4x2)
      assertTrue(
        "$label 4x2 starts_in on real shipped pill must be >= 4.5:1",
        CountdownWidgetThemeStore.contrastRatio(startsIn4x2, renderedPillArgb) >= 4.5,
      )

      val (rv4x4, _) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
        context = app,
        settings = settings,
        nowMillis = now,
        elapsedRealtimeMillis = elapsed,
        theme = CountdownWidgetTheme.FOLLOW_SETTINGS,
      )
      val inflated4x4 = rv4x4.apply(app, FrameLayout(app))
      assertRoundedGradientBackground(inflated4x4.findViewById(R.id.widget_container), expectedTintArgb = null)
      val startsIn4x4 = inflated4x4.findViewById<TextView>(R.id.big4x4_starts_in).currentTextColor
      assertEquals("$label 4x4 starts_in color", palette.secondaryTextColor, startsIn4x4)
      assertTrue(
        "$label 4x4 starts_in on real shipped pill must be >= 4.5:1",
        CountdownWidgetThemeStore.contrastRatio(startsIn4x4, renderedPillArgb) >= 4.5,
      )
    }

    WidgetStyleHelper.setWidgetColor(app, null)
  }

  @Test
  fun configPreview_followSettingsMatchesResolvedWidgetPalette() {
    val backgrounds: List<Int?> = listOf(
      null,
      WidgetStyleHelper.COLOR_OLED_BLACK,
      WidgetStyleHelper.COLOR_ROYAL_NAVY,
      WidgetStyleHelper.COLOR_DEEP_EMERALD,
      WidgetStyleHelper.COLOR_HERITAGE_UMBER,
      WidgetStyleHelper.COLOR_TWILIGHT_PLUM,
      0xFFF5ECD7.toInt(),
    )

    backgrounds.forEach { savedColor ->
      val expectedPalette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(savedColor)
      val preview = resolveWidgetPreviewColors(CountdownWidgetTheme.FOLLOW_SETTINGS, savedColor)
      assertEquals(expectedPalette.primaryTextColor, preview.primaryTextArgb)
      assertEquals(expectedPalette.accentTextColor, preview.accentTextArgb)
      assertEquals(expectedPalette.secondaryTextColor, preview.secondaryTextArgb)
      assertEquals(expectedPalette.effectivePillBackgroundArgb, preview.pillBackgroundArgb)
      if (savedColor != null) {
        assertEquals(savedColor, preview.cardSurfaceArgb)
      }
    }

    // Fixed themes remain unchanged regardless of saved global color
    val emeraldPreview = resolveWidgetPreviewColors(CountdownWidgetTheme.EMERALD_GOLD, 0xFFF5ECD7.toInt())
    assertEquals(CountdownWidgetTheme.EMERALD_GOLD.previewSurfaceHex.toInt(), emeraldPreview.cardSurfaceArgb)
    assertEquals(CountdownWidgetTheme.EMERALD_GOLD.primaryTextColor, emeraldPreview.primaryTextArgb)
    assertEquals(CountdownWidgetTheme.EMERALD_GOLD.accentTextColor, emeraldPreview.accentTextArgb)
    assertEquals(CountdownWidgetTheme.EMERALD_GOLD.secondaryTextColor, emeraldPreview.secondaryTextArgb)
  }

  private fun assertRoundedGradientBackground(container: View, expectedTintArgb: Int?) {
    val bg = container.background
    assertFalse("Widget container must not use flat ColorDrawable", bg is ColorDrawable)
    assertTrue("Widget container must use rounded GradientDrawable", bg is GradientDrawable)
    val expectedRadiusPx = 9f * app.resources.displayMetrics.density
    assertEquals(expectedRadiusPx, (bg as GradientDrawable).cornerRadius, 0.5f)
    if (expectedTintArgb != null) {
      assertEquals(expectedTintArgb, container.backgroundTintList?.defaultColor)
    } else {
      assertEquals(null, container.backgroundTintList)
    }
  }

  private fun sampleShippedPillPixel(cardDrawable: Drawable, pillDrawable: Drawable): Int {
    val size = 64
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    cardDrawable.mutate().apply {
      setBounds(0, 0, size, size)
      draw(canvas)
    }
    pillDrawable.mutate().apply {
      setBounds(0, 0, size, size)
      draw(canvas)
    }
    val pixel = bitmap.getPixel(size / 2, size / 2)
    bitmap.recycle()
    assertEquals("Rendered pill pixel must be opaque", 0xFF, pixel ushr 24)
    return pixel
  }
}
