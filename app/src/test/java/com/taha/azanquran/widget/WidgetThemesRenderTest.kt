package com.taha.azanquran.widget

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import java.io.File
import java.io.FileOutputStream
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetThemesRenderTest {

  private lateinit var app: Application
  private lateinit var settings: UserAppSettings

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

  private fun screenshotsDir(): File {
    val userDir = File(System.getProperty("user.dir") ?: ".")
    val projectRoot = if (userDir.name == "app") userDir.parentFile ?: userDir else userDir
    return File(projectRoot, "screenshots").apply { mkdirs() }
  }

  private fun saveWidgetPng(view: View, widthDp: Int, heightDp: Int, fileName: String) {
    val density = app.resources.displayMetrics.density
    val widthPx = (widthDp * density).toInt()
    val heightPx = (heightDp * density).toInt()
    view.measure(
      View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY),
    )
    view.layout(0, 0, widthPx, heightPx)
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    view.draw(canvas)
    val outFile = File(screenshotsDir(), fileName)
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    bitmap.recycle()
    assertTrue("Widget PNG not saved: ${outFile.absolutePath}", outFile.exists() && outFile.length() > 500L)
  }

  @Test
  fun renderAllWidgetThemesToPng() {
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    // 0. Redesign Night 4x2 & 4x4 (v4.5.0 default golden ring)
    val (rn4x2, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      app, settings, now, elapsed, CountdownWidgetTheme.REDESIGN_NIGHT,
    )
    saveWidgetPng(rn4x2.apply(app, FrameLayout(app)), 320, 141, "widget_00_redesign_night_4x2.png")

    val (rn4x4, _) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      app, settings, now, elapsed, CountdownWidgetTheme.REDESIGN_NIGHT,
    )
    saveWidgetPng(rn4x4.apply(app, FrameLayout(app)), 320, 320, "widget_00_redesign_night_4x4.png")

    // 1. Default NoorAzanWidget (new redesign dark palette)
    WidgetStyleHelper.setWidgetColor(app, null)
    val (noorRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, now, elapsed)
    saveWidgetPng(noorRv.apply(app, FrameLayout(app)), 320, 180, "widget_01_default.png")

    // 2. Emerald & Gold 4x2
    val (emRv, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      app, settings, now, elapsed, CountdownWidgetTheme.EMERALD_GOLD,
    )
    saveWidgetPng(emRv.apply(app, FrameLayout(app)), 320, 150, "widget_02_emerald_gold.png")

    // 3. Midnight Sapphire 4x2
    val (msRv, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      app, settings, now, elapsed, CountdownWidgetTheme.MIDNIGHT_SAPPHIRE,
    )
    saveWidgetPng(msRv.apply(app, FrameLayout(app)), 320, 150, "widget_03_midnight_sapphire.png")

    // 4. Warm Parchment 4x2 (الورق الدافئ)
    val (wpRv, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      app, settings, now, elapsed, CountdownWidgetTheme.WARM_PARCHMENT,
    )
    saveWidgetPng(wpRv.apply(app, FrameLayout(app)), 320, 150, "widget_04_warm_parchment.png")

    // 5. Follow Settings — Deep Emerald (#064E3B)
    WidgetStyleHelper.setWidgetColor(app, WidgetStyleHelper.COLOR_DEEP_EMERALD)
    val (deRv, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      app, settings, now, elapsed, CountdownWidgetTheme.FOLLOW_SETTINGS,
    )
    saveWidgetPng(deRv.apply(app, FrameLayout(app)), 320, 150, "widget_05_follow_deep_emerald.png")

    // 6. Follow Settings — OLED Black (#000000)
    WidgetStyleHelper.setWidgetColor(app, WidgetStyleHelper.COLOR_OLED_BLACK)
    val (olRv, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      app, settings, now, elapsed, CountdownWidgetTheme.FOLLOW_SETTINGS,
    )
    saveWidgetPng(olRv.apply(app, FrameLayout(app)), 320, 150, "widget_06_follow_oled_black.png")
  }
}
