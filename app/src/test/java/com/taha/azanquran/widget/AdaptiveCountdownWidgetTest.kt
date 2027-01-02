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
 * Guards the single adaptive countdown widget:
 *  - only one countdown widget is exposed to the launcher,
 *  - the layout tier and the visible blocks are derived from the reported widget size,
 *  - the ring, the countdown and the prayer grid survive as long as possible, the radio row goes
 *    first and the header after it,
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
  fun plan_picksTheLargestTierThatFits() {
    assertEquals(CountdownWidgetSize.SIZE_MINI, resolvePlan(72, 250).size)
    assertEquals(CountdownWidgetSize.SIZE_4X2, resolvePlan(110, 250).size)
    assertEquals(CountdownWidgetSize.SIZE_4X3, resolvePlan(160, 250).size)
  }

  @Test
  fun plan_keepsThePrayerGridAndDropsTheRadioRowFirst() {
    // 4x4: everything fits, radio included.
    val everything = resolvePlan(380, 250)
    assertTrue(everything.showHeader)
    assertTrue(everything.showPrayerGrid)
    assertTrue(everything.showRadioRow)
    assertEquals(R.layout.widget_big_next_prayer_4x4, everything.layoutResId)

    // A 4x3 height: radio goes first, the prayer grid and the countdown stay.
    val fourByThree = resolvePlan(280, 250)
    assertEquals(CountdownWidgetSize.SIZE_4X4, fourByThree.size)
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, fourByThree.layoutResId)
    assertTrue("Header stays while it fits", fourByThree.showHeader)
    assertTrue("Prayer grid must stay at a 4x3 height", fourByThree.showPrayerGrid)
    assertFalse("Radio row goes first", fourByThree.showRadioRow)

    // Tall enough for the mid ring plus the grid, not for the header.
    val gridOnly = resolvePlan(250, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, gridOnly.layoutResId)
    assertFalse(gridOnly.showHeader)
    assertTrue("Prayer grid survives even without the header", gridOnly.showPrayerGrid)
    assertFalse(gridOnly.showRadioRow)

    // Radio comes back before the header once there is room again.
    val midAll = resolvePlan(320, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, midAll.layoutResId)
    assertTrue(midAll.showHeader)
    assertTrue(midAll.showPrayerGrid)
    assertTrue(midAll.showRadioRow)

    // Big ring with header and grid but no radio.
    val bigGrid = resolvePlan(350, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4, bigGrid.layoutResId)
    assertTrue(bigGrid.showHeader)
    assertTrue(bigGrid.showPrayerGrid)
    assertFalse(bigGrid.showRadioRow)
  }

  @Test
  fun plan_shrinksTheRingOnlyAfterTheGridNoLongerFits() {
    // Between the mid core and the big header+grid the ring stays big while the grid is dropped.
    val bigRingOnly = resolvePlan(210, 250)
    assertEquals(R.layout.widget_big_next_prayer_4x4, bigRingOnly.layoutResId)
    assertFalse(bigRingOnly.showHeader)
    assertFalse(bigRingOnly.showPrayerGrid)

    val medium = resolvePlan(160, 250)
    assertEquals(CountdownWidgetSize.SIZE_4X3, medium.size)
    assertEquals(R.layout.widget_big_next_prayer_4x3, medium.layoutResId)
  }

  @Test
  fun plan_usesTheNarrowWidthsForSmallerTiers() {
    assertEquals(CountdownWidgetSize.SIZE_4X2, resolvePlan(200, 200).size)
    assertEquals(CountdownWidgetSize.SIZE_MINI, resolvePlan(200, 150).size)
    assertTrue(resolvePlan(400, 200).size != CountdownWidgetSize.SIZE_4X3)
  }

  @Test
  fun noTierEverNeedsMoreHeightThanTheLauncherReports() {
    var height = 68
    while (height <= 420) {
      var width = 140
      while (width <= 400) {
        val plan = resolvePlan(height, width)
        val required = requiredHeightDp(plan)
        assertTrue(
          "Tier ${plan.size} needs ${required}dp but the widget is ${height}x${width}dp",
          required <= height,
        )
        width += 10
      }
      height += 2
    }
  }

  @Test
  fun layoutFixedHeights_matchTheBudgetTheResolverUses() {
    assertEquals(WidgetHeightBudget.MINI_MIN, minimumHeightDp(R.layout.widget_countdown_mini, R.id.bigmini_ring_container))
    assertEquals(WidgetHeightBudget.COMPACT_MIN, minimumHeightDp(R.layout.widget_big_next_prayer_4x2, R.id.big4x2_ring_container))
    assertEquals(WidgetHeightBudget.MEDIUM_MIN, minimumHeightDp(R.layout.widget_big_next_prayer_4x3, R.id.big4x3_ring_container))
    assertEquals(WidgetHeightBudget.FULL_CORE, minimumHeightDp(R.layout.widget_big_next_prayer_4x4, R.id.big4x4_ring_container))
    assertEquals(WidgetHeightBudget.MID_CORE, minimumHeightDp(R.layout.widget_big_next_prayer_4x4_mid, R.id.big4x4_ring_container))
  }

  @Test
  fun provider_buildsTheTierLayoutAndHidesWhatDoesNotFit() {
    assertTier(72, R.layout.widget_countdown_mini)
    assertTier(110, R.layout.widget_big_next_prayer_4x2)
    assertTier(160, R.layout.widget_big_next_prayer_4x3)
    assertTier(210, R.layout.widget_big_next_prayer_4x4)
    assertTier(280, R.layout.widget_big_next_prayer_4x4_mid)
    assertTier(380, R.layout.widget_big_next_prayer_4x4)

    val (tightRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 280)
    val tight = tightRv.apply(app, FrameLayout(app))
    assertEquals(View.GONE, tight.findViewById<View>(R.id.big4x4_radio_row).visibility)
    assertEquals(View.VISIBLE, tight.findViewById<View>(R.id.big4x4_prayer_grid).visibility)
    assertEquals(View.VISIBLE, tight.findViewById<View>(R.id.big4x4_header).visibility)
    assertTrue(tight.findViewById<TextView>(R.id.big4x4_fajr_time).text.toString().isNotBlank())

    val (gridOnlyRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 250)
    val gridOnly = gridOnlyRv.apply(app, FrameLayout(app))
    assertEquals(View.GONE, gridOnly.findViewById<View>(R.id.big4x4_header).visibility)
    assertEquals(View.VISIBLE, gridOnly.findViewById<View>(R.id.big4x4_prayer_grid).visibility)

    val (fullRv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 380)
    val full = fullRv.apply(app, FrameLayout(app))
    assertEquals(View.VISIBLE, full.findViewById<View>(R.id.big4x4_radio_row).visibility)
    assertEquals(View.VISIBLE, full.findViewById<View>(R.id.big4x4_prayer_grid).visibility)
    assertNotNull(full.findViewById<TextView>(R.id.big4x4_next_prayer_name))
    assertTrue(full.findViewById<Chronometer>(R.id.big4x4_countdown).isCountDown)
  }

  @Test
  fun miniTierStillShowsNextPrayerTimeAndCountdown() {
    val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = 72)
    val view = rv.apply(app, FrameLayout(app))
    assertNoConstraintLayout(view)
    assertTrue(view.findViewById<TextView>(R.id.bigmini_next_prayer_name).text.toString().isNotBlank())
    assertTrue(view.findViewById<TextView>(R.id.bigmini_next_prayer_time).text.toString().isNotBlank())
    assertNotNull(view.findViewById<ProgressBar>(R.id.bigmini_ring_progress))
    assertTrue(view.findViewById<Chronometer>(R.id.bigmini_countdown).isCountDown)
  }

  @Test
  fun everyTierRendersInBothLanguagesWithoutConstraintLayout() {
    listOf(AppLanguage.AR, AppLanguage.EN).forEach { language ->
      val s = UserAppSettings(activeCity = OfflineCities.findById("cairo"), language = language)
      listOf(72, 110, 160, 210, 250, 280, 320, 350, 380).forEach { height ->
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
        WidgetHeightBudget.MID_CORE
      } else {
        WidgetHeightBudget.FULL_CORE
      }
      core +
        (if (plan.showHeader) WidgetHeightBudget.FULL_HEADER else 0) +
        (if (plan.showPrayerGrid) WidgetHeightBudget.FULL_GRID_BLOCK else 0) +
        (if (plan.showRadioRow) WidgetHeightBudget.FULL_RADIO_BLOCK else 0)
    }
    CountdownWidgetSize.SIZE_4X3 -> WidgetHeightBudget.MEDIUM_MIN
    CountdownWidgetSize.SIZE_4X2 -> WidgetHeightBudget.COMPACT_MIN
    CountdownWidgetSize.SIZE_MINI -> WidgetHeightBudget.MINI_MIN
  }

  /** padding + ring container + its top margin, i.e. the shortest height the layout can render at. */
  private fun minimumHeightDp(layoutResId: Int, ringContainerId: Int): Int {
    val root = LayoutInflater.from(app).inflate(layoutResId, FrameLayout(app), false)
    val ring = root.findViewById<View>(ringContainerId)
    val ringParams = ring.layoutParams as ViewGroup.MarginLayoutParams
    // In the ring-bearing layouts the ring sits inside a wrapper FrameLayout that carries the margin.
    val wrapperParams = (ring.parent as? View)?.layoutParams as? ViewGroup.MarginLayoutParams
    val extraMargin = if (ring.parent === root) 0 else (wrapperParams?.topMargin ?: 0)
    val px = root.paddingTop + root.paddingBottom + ringParams.topMargin + extraMargin + ringParams.height
    return (px / app.resources.displayMetrics.density).roundToInt()
  }

  private fun assertTier(heightDp: Int, expectedLayout: Int) {
    val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(app, settings, NOW, ELAPSED, minHeightDp = heightDp)
    assertEquals("height ${heightDp}dp", expectedLayout, rv.layoutId)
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
