package com.taha.azanquran.widget

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class AllWidgetsAccessibilityAndShapeTest {

  private lateinit var app: Application
  private lateinit var settings: UserAppSettings

  private val sixSettingsBackgrounds: List<Pair<String, Int?>> = listOf(
    "Default (emerald gradient)" to null,
    "OLED Black (#000000)" to WidgetStyleHelper.COLOR_OLED_BLACK,
    "Royal Navy (#0F172A)" to WidgetStyleHelper.COLOR_ROYAL_NAVY,
    "Deep Emerald (#064E3B)" to WidgetStyleHelper.COLOR_DEEP_EMERALD,
    "Heritage Umber (#292018)" to WidgetStyleHelper.COLOR_HERITAGE_UMBER,
    "Twilight Plum (#2E1065)" to WidgetStyleHelper.COLOR_TWILIGHT_PLUM,
  )

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    settings = UserAppSettings(
      activeCity = OfflineCities.findById("cairo"),
      language = AppLanguage.AR,
    )
    WidgetStyleHelper.setWidgetColor(app, null)
  }

  @After
  fun tearDown() {
    WidgetStyleHelper.setWidgetColor(app, null)
  }

  @Test
  fun noorAzanWidget_meetsContrastAndRoundedShapeAcrossAllSixBackgrounds() {
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    sixSettingsBackgrounds.forEach { (label, _) ->
      val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, now, elapsed, minHeightDp = 250)
      val inflated = rv.apply(app, FrameLayout(app))

      val container = inflated.findViewById<View>(R.id.widget_container)
      assertNotNull("NoorAzanWidget $label container missing", container)

      val bgArgb = CountdownWidgetTheme.REDESIGN_NIGHT.previewSurfaceHex.toInt()
      val cardTextIds = listOf(
        "city" to R.id.big4x4_city_hijri,
        "hijri" to R.id.big4x4_hijri,
        "next_prayer_label" to R.id.big4x4_next_prayer_label,
        "next_prayer_name" to R.id.big4x4_next_prayer_name,
        "next_prayer_time" to R.id.big4x4_next_prayer_time,
        "countdown" to R.id.big4x4_countdown,
        "fajr_time" to R.id.big4x4_fajr_time,
        "isha_time" to R.id.big4x4_isha_time,
      )
      cardTextIds.forEach { (name, id) ->
        val color = inflated.findViewById<TextView>(id).currentTextColor
        val ratio = CountdownWidgetThemeStore.contrastRatio(color, bgArgb)
        assertTrue("NoorAzanWidget 4x4 $label $name contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
      }

      val (rv4x2, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, now, elapsed, minHeightDp = 141)
      val inflated4x2 = rv4x2.apply(app, FrameLayout(app))
      listOf(
        "next_prayer_name" to R.id.big4x2_next_prayer_name,
        "next_prayer_time" to R.id.big4x2_next_prayer_time,
        "countdown" to R.id.big4x2_countdown,
      ).forEach { (name, id) ->
        val color = inflated4x2.findViewById<TextView>(id).currentTextColor
        val ratio = CountdownWidgetThemeStore.contrastRatio(color, bgArgb)
        assertTrue("NoorAzanWidget 4x2 $label $name contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
      }

      val (rv4x3, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, now, elapsed, minHeightDp = 180)
      val inflated4x3 = rv4x3.apply(app, FrameLayout(app))
      listOf(
        "next_prayer_label" to R.id.big4x3_next_prayer_label,
        "next_prayer_name" to R.id.big4x3_next_prayer_name,
        "next_prayer_time" to R.id.big4x3_next_prayer_time,
        "starts_in" to R.id.big4x3_starts_in,
        "countdown" to R.id.big4x3_countdown,
      ).forEach { (name, id) ->
        val color = inflated4x3.findViewById<TextView>(id).currentTextColor
        val ratio = CountdownWidgetThemeStore.contrastRatio(color, bgArgb)
        assertTrue("NoorAzanWidget 4x3 $label $name contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
      }
    }
  }

  @Test
  fun compactPrayerWidget_meetsContrastAndRoundedShapeAcrossAllSixBackgrounds() {
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    sixSettingsBackgrounds.forEach { (label, savedArgb) ->
      WidgetStyleHelper.setWidgetColor(app, savedArgb)
      val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(savedArgb)
      val (rv, _) = CompactPrayerWidgetProvider.buildRemoteViews(app, settings, now, elapsed)
      val inflated = rv.apply(app, FrameLayout(app))

      val container = inflated.findViewById<View>(R.id.widget_container)
      assertRounded24dpBackground(label, "CompactPrayerWidget", container)

      val pillBgArgb = sampleOverlayPixel(
        container.background,
        inflated.findViewById<View>(R.id.compact_countdown_pill).background,
      )

      val cardTextIds = listOf(
        "brand_city" to R.id.compact_brand_city,
        "next_prayer" to R.id.compact_next_prayer,
        "next_time" to R.id.compact_next_time,
      )
      cardTextIds.forEach { (name, id) ->
        val color = inflated.findViewById<TextView>(id).currentTextColor
        val ratio = CountdownWidgetThemeStore.contrastRatio(color, palette.effectiveCardBackgroundArgb)
        assertTrue("CompactPrayerWidget $label $name contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
      }

      val pillTextIds = listOf(
        "starts_in" to R.id.compact_starts_in_label,
        "countdown" to R.id.compact_countdown,
      )
      pillTextIds.forEach { (name, id) ->
        val color = inflated.findViewById<TextView>(id).currentTextColor
        val ratio = CountdownWidgetThemeStore.contrastRatio(color, pillBgArgb)
        assertTrue("CompactPrayerWidget $label $name on pill contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
      }
    }
  }

  @Test
  fun dailyAyahWidget_meetsContrastAndRoundedShapeAcrossAllSixBackgrounds() {
    val now = System.currentTimeMillis()

    sixSettingsBackgrounds.forEach { (label, savedArgb) ->
      WidgetStyleHelper.setWidgetColor(app, savedArgb)
      val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(savedArgb)
      val rv = DailyAyahWidgetProvider.buildRemoteViews(app, settings, now)
      val inflated = rv.apply(app, FrameLayout(app))

      val container = inflated.findViewById<View>(R.id.widget_container)
      assertRounded24dpBackground(label, "DailyAyahWidget", container)

      val textIds = listOf(
        "header" to R.id.ayah_widget_header,
        "arabic" to R.id.ayah_widget_arabic,
        "ref" to R.id.ayah_widget_ref,
      )
      textIds.forEach { (name, id) ->
        val color = inflated.findViewById<TextView>(id).currentTextColor
        val ratio = CountdownWidgetThemeStore.contrastRatio(color, palette.effectiveCardBackgroundArgb)
        assertTrue("DailyAyahWidget $label $name contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
      }
    }
  }

  @Test
  fun quranRadioWidget_meetsContrastAndRoundedShapeAcrossAllSixBackgrounds() {
    sixSettingsBackgrounds.forEach { (label, savedArgb) ->
      WidgetStyleHelper.setWidgetColor(app, savedArgb)
      val palette = CountdownWidgetThemeStore.resolveFollowSettingsPalette(savedArgb)
      val rv = QuranRadioWidgetProvider.buildRemoteViews(app, settings)
      val inflated = rv.apply(app, FrameLayout(app))

      val container = inflated.findViewById<View>(R.id.widget_container)
      assertRounded24dpBackground(label, "QuranRadioWidget", container)

      val cardTextIds = listOf(
        "brand" to R.id.radio_widget_brand,
        "station_name" to R.id.radio_widget_station_name,
        "station_subtitle" to R.id.radio_widget_station_subtitle,
      )
      cardTextIds.forEach { (name, id) ->
        val color = inflated.findViewById<TextView>(id).currentTextColor
        val ratio = CountdownWidgetThemeStore.contrastRatio(color, palette.effectiveCardBackgroundArgb)
        assertTrue("QuranRadioWidget $label $name contrast %.2f < 4.5".format(ratio), ratio >= 4.5)
      }

      val statusView = inflated.findViewById<TextView>(R.id.radio_widget_status)
      val pillBgArgb = sampleOverlayPixel(container.background, statusView.background)
      val statusRatio = CountdownWidgetThemeStore.contrastRatio(statusView.currentTextColor, pillBgArgb)
      assertTrue("QuranRadioWidget $label status on pill contrast %.2f < 4.5".format(statusRatio), statusRatio >= 4.5)
    }
  }

  private fun assertRounded24dpBackground(label: String, widgetName: String, container: View) {
    val bg = container.background
    assertFalse("$widgetName ($label) must not use flat ColorDrawable", bg is ColorDrawable)
    assertTrue("$widgetName ($label) must use rounded GradientDrawable", bg is GradientDrawable)
    val expectedRadiusPx = 9f * app.resources.displayMetrics.density
    assertEquals("$widgetName ($label) corner radius", expectedRadiusPx, (bg as GradientDrawable).cornerRadius, 0.5f)
  }

  private fun sampleOverlayPixel(cardDrawable: Drawable, overlayDrawable: Drawable): Int {
    val size = 64
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    cardDrawable.mutate().apply {
      setBounds(0, 0, size, size)
      draw(canvas)
    }
    overlayDrawable.mutate().apply {
      setBounds(0, 0, size, size)
      draw(canvas)
    }
    val pixel = bitmap.getPixel(size / 2, size / 2)
    bitmap.recycle()
    assertEquals("Rendered overlay pixel must be opaque", 0xFF, pixel ushr 24)
    return pixel
  }
}
