package com.taha.azanquran.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.notifications.BootCompletedReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiSizeCountdownWidgetTest {

  private lateinit var app: Application
  private lateinit var arSettings: UserAppSettings
  private lateinit var enSettings: UserAppSettings

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    val cairo = OfflineCities.findById("cairo")
    arSettings = UserAppSettings(activeCity = cairo, language = AppLanguage.AR)
    enSettings = UserAppSettings(activeCity = cairo, language = AppLanguage.EN)
    WidgetStyleHelper.setWidgetColor(app, null)
  }

  @Test
  fun manifest_registersAllThreeWidgetProvidersWithoutDuplicateBootCompleted() {
    val pm = app.packageManager
    val flags = PackageManager.ResolveInfoFlags.of(0)
    val updateReceivers = pm.queryBroadcastReceivers(
      Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(app.packageName),
      flags,
    ).map { it.activityInfo.name }.toSet()
    val bootReceivers = pm.queryBroadcastReceivers(
      Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(app.packageName),
      flags,
    ).map { it.activityInfo.name }.toSet()

    val expected = listOf(
      BigNextPrayerWidget4x2Provider::class.java.name,
      BigNextPrayerWidget4x3Provider::class.java.name,
      BigNextPrayerWidget4x4Provider::class.java.name,
    )
    expected.forEach { name ->
      assertTrue("Expected $name registered for APPWIDGET_UPDATE", updateReceivers.contains(name))
      assertFalse("Expected $name NOT to duplicate BOOT_COMPLETED", bootReceivers.contains(name))
    }
    assertTrue(bootReceivers.contains(BootCompletedReceiver::class.java.name))
  }

  @Test
  fun resolveWidgetSize_readsMinMaxHeightAndWidthCleanly() {
    val opt4x2 = Bundle().apply {
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
      putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 280)
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
    }
    val opt4x3 = Bundle().apply {
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)
    }
    val opt4x4 = Bundle().apply {
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 250)
    }
    val optMaxOnly = Bundle().apply {
      putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 210)
      putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 195)
    }
    val empty = Bundle()

    assertEquals(CountdownWidgetSize.SIZE_4X2, CountdownWidgetShared.resolveWidgetSize(opt4x2, CountdownWidgetSize.SIZE_4X4))
    assertEquals(CountdownWidgetSize.SIZE_4X3, CountdownWidgetShared.resolveWidgetSize(opt4x3, CountdownWidgetSize.SIZE_4X4))
    assertEquals(CountdownWidgetSize.SIZE_4X4, CountdownWidgetShared.resolveWidgetSize(opt4x4, CountdownWidgetSize.SIZE_4X2))
    assertEquals(CountdownWidgetSize.SIZE_4X3, CountdownWidgetShared.resolveWidgetSize(optMaxOnly, CountdownWidgetSize.SIZE_4X2))
    assertEquals(CountdownWidgetSize.SIZE_4X4, CountdownWidgetShared.resolveWidgetSize(empty, CountdownWidgetSize.SIZE_4X4))
    assertEquals(210, CountdownWidgetShared.resolveEffectiveWidthDp(optMaxOnly))
    assertEquals(250, CountdownWidgetShared.resolveEffectiveWidthDp(opt4x2))
  }

  @Test
  fun layouts4x2And4x3_haveDistinctStructuresNoConstraintLayoutAndBalancedSpacing() {
    val now = 1_700_000_000_000L
    val elapsed = 100_000L

    val (rv4x2, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(app, arSettings, now, elapsed)
    assertEquals(R.layout.widget_big_next_prayer_4x2, rv4x2.layoutId)
    val v4x2 = rv4x2.apply(app, FrameLayout(app))
    assertNoConstraintLayout(v4x2)
    assertNotNull(v4x2.findViewById<TextView>(R.id.big4x2_next_prayer_name))
    assertNotNull(v4x2.findViewById<TextView>(R.id.big4x2_next_prayer_time))
    assertNotNull(v4x2.findViewById<ProgressBar>(R.id.big4x2_ring_progress))
    assertTrue(v4x2.findViewById<Chronometer>(R.id.big4x2_countdown).isCountDown)
    assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, v4x2.findViewById<TextView>(R.id.big4x2_next_prayer_name).textDirection)

    val (rv4x3, _) = BigNextPrayerWidget4x3Provider.buildRemoteViews(app, arSettings, now, elapsed)
    assertEquals(R.layout.widget_big_next_prayer_4x3, rv4x3.layoutId)
    val v4x3 = rv4x3.apply(app, FrameLayout(app))
    assertNoConstraintLayout(v4x3)
    assertNotNull(v4x3.findViewById<TextView>(R.id.big4x3_next_prayer_label))
    assertNotNull(v4x3.findViewById<TextView>(R.id.big4x3_next_prayer_name))
    assertNotNull(v4x3.findViewById<TextView>(R.id.big4x3_next_prayer_time))
    assertNotNull(v4x3.findViewById<TextView>(R.id.big4x3_starts_in))
    assertNotNull(v4x3.findViewById<ProgressBar>(R.id.big4x3_ring_progress))
    assertTrue(v4x3.findViewById<Chronometer>(R.id.big4x3_countdown).isCountDown)
    assertEquals(v4x3.paddingTop, v4x3.paddingBottom)

    val ring4x2 = v4x2.findViewById<View>(R.id.big4x2_ring_container).layoutParams.width
    val ring4x3 = v4x3.findViewById<View>(R.id.big4x3_ring_container).layoutParams.width
    assertTrue("Expected 4x3 ring ($ring4x3) > 4x2 ring ($ring4x2)", ring4x3 > ring4x2)
  }

  @Test
  fun allSixThemesPlusFollowSettings_renderOnAllThreeSizesWithAccessibleContrast() {
    val now = 1_700_000_000_000L
    val elapsed = 100_000L
    WidgetStyleHelper.setWidgetColor(app, WidgetStyleHelper.COLOR_ROYAL_NAVY)

    CountdownWidgetTheme.entries.forEach { theme ->
      val resolved = CountdownWidgetThemeStore.resolveDynamicPaletteOrNull(app, theme)
      val bgArgb = resolved?.effectiveCardBackgroundArgb ?: theme.previewSurfaceHex.toInt()
      val primary = resolved?.primaryTextColor ?: theme.primaryTextColor
      val accent = resolved?.accentTextColor ?: theme.accentTextColor
      val secondary = resolved?.secondaryTextColor ?: theme.secondaryTextColor

      assertTrue(
        "${theme.name} primary contrast must be >= 4.5",
        CountdownWidgetThemeStore.contrastRatio(primary, bgArgb) >= 4.5,
      )
      assertTrue(
        "${theme.name} accent contrast must be >= 4.5",
        CountdownWidgetThemeStore.contrastRatio(accent, bgArgb) >= 4.5,
      )
      assertTrue(
        "${theme.name} secondary contrast must be >= 4.5",
        CountdownWidgetThemeStore.contrastRatio(secondary, bgArgb) >= 4.5,
      )

      val (rv4x2, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(app, arSettings, now, elapsed, theme)
      val (rv4x3, _) = BigNextPrayerWidget4x3Provider.buildRemoteViews(app, enSettings, now, elapsed, theme)
      val (rv4x4, _) = BigNextPrayerWidget4x4Provider.buildRemoteViews(app, arSettings, now, elapsed, theme)

      assertEquals(primary, rv4x2.apply(app, FrameLayout(app)).findViewById<TextView>(R.id.big4x2_next_prayer_name).currentTextColor)
      assertEquals(accent, rv4x2.apply(app, FrameLayout(app)).findViewById<Chronometer>(R.id.big4x2_countdown).currentTextColor)
      assertEquals(primary, rv4x3.apply(app, FrameLayout(app)).findViewById<TextView>(R.id.big4x3_next_prayer_name).currentTextColor)
      assertEquals(accent, rv4x3.apply(app, FrameLayout(app)).findViewById<Chronometer>(R.id.big4x3_countdown).currentTextColor)
      assertEquals(primary, rv4x4.apply(app, FrameLayout(app)).findViewById<TextView>(R.id.big4x4_next_prayer_name).currentTextColor)
      assertEquals(accent, rv4x4.apply(app, FrameLayout(app)).findViewById<Chronometer>(R.id.big4x4_countdown).currentTextColor)
    }
  }

  private fun assertNoConstraintLayout(view: View) {
    assertFalse(
      "RemoteViews must not use ConstraintLayout: ${view.javaClass.name}",
      view.javaClass.name.contains("ConstraintLayout"),
    )
    if (view is ViewGroup) {
      for (i in 0 until view.childCount) {
        assertNoConstraintLayout(view.getChildAt(i))
      }
    }
  }
}
