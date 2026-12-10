package com.taha.azanquran.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BigNextPrayerWidgetThemeTest {

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    CountdownWidgetThemeStore.clearThemeForWidget(app, 101)
    CountdownWidgetThemeStore.clearThemeForWidget(app, 102)
    CountdownWidgetThemeStore.clearThemeForWidget(app, 103)
  }

  @Test
  fun themeStore_persistsPerWidgetIdAndClearsOnDeleted() {
    assertEquals(
      CountdownWidgetTheme.EMERALD_GOLD,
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
      CountdownWidgetTheme.EMERALD_GOLD,
      CountdownWidgetThemeStore.getThemeForWidget(app, 103),
    )

    BigNextPrayerWidget4x2Provider().onDeleted(app, intArrayOf(101))
    assertEquals(
      CountdownWidgetTheme.EMERALD_GOLD,
      CountdownWidgetThemeStore.getThemeForWidget(app, 101),
    )
    assertEquals(
      CountdownWidgetTheme.WARM_PARCHMENT,
      CountdownWidgetThemeStore.getThemeForWidget(app, 102),
    )

    BigNextPrayerWidget4x4Provider().onDeleted(app, intArrayOf(102))
    assertEquals(
      CountdownWidgetTheme.EMERALD_GOLD,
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

    assertEquals(3, observedPrimaryColors.values.toSet().size)
    assertEquals(3, observedSecondaryColors.values.toSet().size)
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

    assertEquals(3, observedPrimaryColors.values.toSet().size)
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
}
