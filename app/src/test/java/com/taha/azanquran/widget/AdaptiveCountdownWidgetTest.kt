package com.taha.azanquran.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.view.LayoutInflater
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
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Guards the single adaptive countdown widget with persistent Quran radio:
 *  - only one countdown widget is exposed to the launcher,
 *  - the Quran radio strip/controls NEVER disappear across any size tier,
 *  - ring, radio buttons, and typography scale cleanly to fit the reported size,
 *  - no tier ever needs more height than the launcher reports (nothing can be clipped),
 *  - the fixed heights in each layout match the dp budget the resolver uses.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdaptiveCountdownWidgetTest {

  private lateinit var app: Application
  private lateinit var settings: UserAppSettings

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    settings = UserAppSettings(
      activeCity = OfflineCities.findById("cairo"),
      language = AppLanguage.AR,
    )
    WidgetStyleHelper.setWidgetColor(app, null)
  }

  @Test
  fun manifest_exposesOneCountdownWidgetOnly() {
    val pm = app.packageManager
    val flags = PackageManager.ResolveInfoFlags.of(0)
    val updateReceivers = pm.queryBroadcastReceivers(
      Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(app.packageName),
      flags,
    ).map { it.activityInfo.name }.toSet()

    assertTrue(
      "The adaptive countdown widget must be registered for APPWIDGET_UPDATE",
      updateReceivers.contains(NoorAzanWidgetProvider::class.java.name),
    )
    listOf(
      "com.taha.azanquran.widget.BigNextPrayerWidget4x2Provider",
      "com.taha.azanquran.widget.BigNextPrayerWidget4x3Provider",
      "com.taha.azanquran.widget.BigNextPrayerWidget4x4Provider",
    ).forEach { legacy ->
      assertFalse(
        "Fixed-size countdown widget $legacy must not be offered to the launcher any more",
        updateReceivers.contains(legacy),
      )
    }
  }

  @Test
  fun plan_picksLargestTierAndAlwaysKeepsRadio() {
    assertEquals(CountdownWidgetSize.SIZE_MINI, resolvePlan(72, 250).size)
    assertEquals(CountdownWidgetSize.SIZE_4X2, resolvePlan(110, 250).size)
    assertEquals(CountdownWidgetSize.SIZE_4X3, resolvePlan(160, 250).size)

    // Mid ring + radio (no header, no grid)
    val midCore = resolvePlan(190, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, midCore.layoutResId)
    assertTrue(midCore.showRadioRow)
    assertFalse(midCore.showHeader)
    assertFalse(midCore.showPrayerGrid)

    // Mid ring + header + radio
    val midHeader = resolvePlan(220, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, midHeader.layoutResId)
    assertTrue(midHeader.showRadioRow)
    assertTrue(midHeader.showHeader)
    assertFalse(midHeader.showPrayerGrid)

    // Big ring + radio (no header, no grid)
    val bigCore = resolvePlan(250, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4, bigCore.layoutResId)
    assertTrue(bigCore.showRadioRow)
    assertFalse(bigCore.showHeader)
    assertFalse(bigCore.showPrayerGrid)

    // Mid ring + grid + radio (no header)
    val midGrid = resolvePlan(290, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, midGrid.layoutResId)
    assertTrue(midGrid.showRadioRow)
    assertTrue(midGrid.showPrayerGrid)
    assertFalse(midGrid.showHeader)

    // Mid ring + header + grid + radio
    val midAll = resolvePlan(320, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, midAll.layoutResId)
    assertTrue(midAll.showRadioRow)
    assertTrue(midAll.showPrayerGrid)
    assertTrue(midAll.showHeader)

    // Full 4x4: big ring + header + grid + radio
    val fullAll = resolvePlan(380, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4, fullAll.layoutResId)
    assertTrue(fullAll.showRadioRow)
    assertTrue(fullAll.showPrayerGrid)
    assertTrue(fullAll.showHeader)
  }

  @Test
  fun radioIsNeverDroppedAcrossEveryHeightAndWidth() {
    var height = 68
    while (height <= 420) {
      var width = 140
      while (width <= 400) {
        val plan = resolvePlan(height, width)
        assertTrue("Radio must stay visible at ${height}x${width}dp", plan.showRadioRow)
        val required = requiredHeightDp(plan)
        assertTrue(
          "Tier ${plan.size} needs ${required}dp but widget is ${height}x${width}dp",
          required <= height,
        )
        width += 10
      }
      height += 2
    }
  }

  @Test
  fun layoutFixedHeights_matchTheBudgetTheResolverUses() {
    assertEquals(WidgetHeightBudget.MINI_MIN, minimumMiniHeightDp())
    assertEquals(
      WidgetHeightBudget.COMPACT_MIN,
      minimumStackedHeightDp(R.layout.widget_big_next_prayer_4x2, R.id.big4x2_radio_row),
    )
    assertEquals(
      WidgetHeightBudget.MEDIUM_MIN,
      minimumStackedHeightDp(R.layout.widget_big_next_prayer_4x3, R.id.big4x3_radio_row),
    )
    assertEquals(
      WidgetHeightBudget.MID_CORE_WITH_RADIO,
      minimumHeroWithRadioHeightDp(R.layout.widget_big_next_prayer_4x4_mid),
    )
    assertEquals(
      WidgetHeightBudget.FULL_CORE_WITH_RADIO,
      minimumHeroWithRadioHeightDp(R.layout.widget_big_next_prayer_4x4),
    )
  }

  @Test
  fun provider_keepsRadioVisibleAndAdaptsIconsOnEveryTier() {
    val (miniRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 72)
    assertEquals(R.layout.widget_countdown_mini, miniRv.layoutId)
    val mini = miniRv.apply(app, FrameLayout(app))
    assertNoConstraintLayout(mini)
    assertEquals(View.VISIBLE, mini.findViewById<View>(R.id.bigmini_radio_row).visibility)
    assertEquals(View.VISIBLE, mini.findViewById<View>(R.id.bigmini_radio_play).visibility)
    assertEquals(View.VISIBLE, mini.findViewById<View>(R.id.bigmini_radio_next).visibility)
    assertTrue(mini.findViewById<TextView>(R.id.bigmini_next_prayer_name).text.toString().isNotBlank())
    assertTrue(mini.findViewById<Chronometer>(R.id.bigmini_countdown).isCountDown)

    val (compactRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 110)
    assertEquals(R.layout.widget_big_next_prayer_4x2, compactRv.layoutId)
    val compact = compactRv.apply(app, FrameLayout(app))
    assertEquals(View.VISIBLE, compact.findViewById<View>(R.id.big4x2_radio_row).visibility)
    assertNotNull(compact.findViewById<ProgressBar>(R.id.big4x2_ring_progress))

    val (medRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 160)
    assertEquals(R.layout.widget_big_next_prayer_4x3, medRv.layoutId)
    val med = medRv.apply(app, FrameLayout(app))
    assertEquals(View.VISIBLE, med.findViewById<View>(R.id.big4x3_radio_row).visibility)
    assertNotNull(med.findViewById<ProgressBar>(R.id.big4x3_ring_progress))

    // Play icon scales up across compact -> medium -> full
    val play4x2 = compact.findViewById<View>(R.id.big4x2_radio_play).layoutParams.width
    val play4x3 = med.findViewById<View>(R.id.big4x3_radio_play).layoutParams.width
    val (fullRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 380)
    assertEquals(R.layout.widget_big_next_prayer_4x4, fullRv.layoutId)
    val full = fullRv.apply(app, FrameLayout(app))
    val play4x4 = full.findViewById<View>(R.id.big4x4_radio_play).layoutParams.width
    assertTrue("Expected play icon scaling $play4x2 < $play4x3 < $play4x4", play4x2 < play4x3 && play4x3 < play4x4)
    assertEquals(View.VISIBLE, full.findViewById<View>(R.id.big4x4_radio_row).visibility)
    assertEquals(View.VISIBLE, full.findViewById<View>(R.id.big4x4_prayer_grid).visibility)
    assertEquals(View.VISIBLE, full.findViewById<View>(R.id.big4x4_header).visibility)

    val (midAllRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 320)
    val midAll = midAllRv.apply(app, FrameLayout(app))
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, midAllRv.layoutId)
    assertEquals(View.VISIBLE, midAll.findViewById<View>(R.id.big4x4_radio_row).visibility)
    assertEquals(View.VISIBLE, midAll.findViewById<View>(R.id.big4x4_prayer_grid).visibility)
    assertEquals(View.VISIBLE, midAll.findViewById<View>(R.id.big4x4_header).visibility)
  }

  @Test
  fun miniTier_hidesStationLabelOnlyWhenNarrow() {
    val (wideRv, _) = NoorAzanWidgetProvider.buildRemoteViewsForSize(
      app, settings, NOW, ELAPSED, WidgetSizePlan.fromHeightAndWidth(72, 250),
    )
    val wide = wideRv.apply(app, FrameLayout(app))
    assertEquals(View.VISIBLE, wide.findViewById<View>(R.id.bigmini_radio_station).visibility)

    val (narrowRv, _) = NoorAzanWidgetProvider.buildRemoteViewsForSize(
      app, settings, NOW, ELAPSED, WidgetSizePlan.fromHeightAndWidth(72, 180),
    )
    val narrow = narrowRv.apply(app, FrameLayout(app))
    assertEquals(View.GONE, narrow.findViewById<View>(R.id.bigmini_radio_station).visibility)
    assertEquals(View.VISIBLE, narrow.findViewById<View>(R.id.bigmini_radio_play).visibility)
    assertEquals(View.VISIBLE, narrow.findViewById<View>(R.id.bigmini_radio_next).visibility)
  }

  @Test
  fun everyTierRendersInBothLanguagesWithoutConstraintLayout() {
    listOf(AppLanguage.AR, AppLanguage.EN).forEach { language ->
      val s = UserAppSettings(activeCity = OfflineCities.findById("cairo"), language = language)
      listOf(72, 110, 160, 190, 220, 250, 290, 320, 380).forEach { height ->
        val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, s, NOW, ELAPSED, minHeightDp = height)
        assertNoConstraintLayout(rv.apply(app, FrameLayout(app)))
      }
    }
  }

  private fun resolvePlan(heightDp: Int, widthDp: Int) =
    WidgetSizePlan.fromHeightAndWidth(heightDp, widthDp)

  private fun requiredHeightDp(plan: WidgetSizePlan): Int = when (plan.size) {
    CountdownWidgetSize.SIZE_4X4 -> {
      val core = if (plan.layoutResId == R.layout.widget_big_next_prayer_4x4_mid) {
        WidgetHeightBudget.MID_CORE_WITH_RADIO
      } else {
        WidgetHeightBudget.FULL_CORE_WITH_RADIO
      }
      core +
        (if (plan.showHeader) WidgetHeightBudget.FULL_HEADER else 0) +
        (if (plan.showPrayerGrid) WidgetHeightBudget.FULL_GRID_BLOCK else 0)
    }
    CountdownWidgetSize.SIZE_4X3 -> WidgetHeightBudget.MEDIUM_MIN
    CountdownWidgetSize.SIZE_4X2 -> WidgetHeightBudget.COMPACT_MIN
    CountdownWidgetSize.SIZE_MINI -> WidgetHeightBudget.MINI_MIN
  }

  private fun minimumMiniHeightDp(): Int {
    val root = LayoutInflater.from(app).inflate(R.layout.widget_countdown_mini, FrameLayout(app), false)
    val ring = root.findViewById<View>(R.id.bigmini_ring_container)
    val px = root.paddingTop + root.paddingBottom + ring.layoutParams.height
    return (px / app.resources.displayMetrics.density).roundToInt()
  }

  private fun minimumStackedHeightDp(layoutResId: Int, radioRowId: Int): Int {
    val root = LayoutInflater.from(app).inflate(layoutResId, FrameLayout(app), false) as ViewGroup
    val topRow = root.getChildAt(0)
    val radio = root.findViewById<View>(radioRowId)
    val radioParams = radio.layoutParams as ViewGroup.MarginLayoutParams
    val px = root.paddingTop + root.paddingBottom + topRow.layoutParams.height +
      radioParams.topMargin + radioParams.height
    return (px / app.resources.displayMetrics.density).roundToInt()
  }

  private fun minimumHeroWithRadioHeightDp(layoutResId: Int): Int {
    val root = LayoutInflater.from(app).inflate(layoutResId, FrameLayout(app), false)
    val ring = root.findViewById<View>(R.id.big4x4_ring_container)
    val wrapperParams = (ring.parent as View).layoutParams as ViewGroup.MarginLayoutParams
    val radio = root.findViewById<View>(R.id.big4x4_radio_row)
    val radioParams = radio.layoutParams as ViewGroup.MarginLayoutParams
    val px = root.paddingTop + root.paddingBottom + wrapperParams.topMargin + ring.layoutParams.height +
      radioParams.topMargin + radioParams.height
    return (px / app.resources.displayMetrics.density).roundToInt()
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

  private companion object {
    const val NOW = 1_700_000_000_000L
    const val ELAPSED = 100_000L
  }
}
