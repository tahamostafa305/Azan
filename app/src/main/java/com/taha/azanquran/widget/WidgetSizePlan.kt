package com.taha.azanquran.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import com.taha.azanquran.R

/**
 * Exact vertical budget, in dp, of every countdown widget layout.
 *
 * The Quran radio strip is ALWAYS kept visible on every tier so the user never loses quick
 * playback controls when resizing. Every number below equals the sum of the fixed
 * `layout_height` / `layout_marginTop` / padding declared in the matching XML:
 *
 *  widget_big_next_prayer_4x4.xml (big hero ring 190dp + radio 34dp)
 *    padding (12) + ring (4+190=194) + radio (6+34=40)  = 246
 *      -> + header (26)                                 = 272
 *      -> + prayer grid (6+46+46=98)                    = 370
 *
 *  widget_big_next_prayer_4x4_mid.xml (mid hero ring 130dp + radio 34dp)
 *    padding (12) + ring (4+130=134) + radio (6+34=40)  = 186
 *      -> + header (26)                                 = 212
 *      -> + prayer grid (98, no header)                 = 284
 *      -> + header + prayer grid                        = 310
 *
 *  widget_big_next_prayer_4x3.xml (medium, 96dp ring + 30dp radio bar)
 *    padding (10+10) + top row (100) + radio (6+30)     = 156
 *
 *  widget_big_next_prayer_4x2.xml (compact, 58dp ring + 26dp radio bar)
 *    padding (7+7) + top row (60) + radio (4+26)        = 104
 *
 *  widget_countdown_mini.xml (1-row mini, 54dp ring + inline radio icons)
 *    padding (7+7) + ring (54)                          = 68
 */
internal object WidgetHeightBudget {
  const val FULL_PADDING = 12
  const val FULL_HEADER = 26
  const val FULL_RING_BLOCK = 194
  const val FULL_GRID_BLOCK = 98
  const val FULL_RADIO_BLOCK = 40

  const val FULL_CORE_WITH_RADIO = FULL_PADDING + FULL_RING_BLOCK + FULL_RADIO_BLOCK
  const val FULL_HEADER_WITH_RADIO = FULL_CORE_WITH_RADIO + FULL_HEADER
  const val FULL_WITH_ALL = FULL_HEADER_WITH_RADIO + FULL_GRID_BLOCK

  const val MID_RING_BLOCK = 134
  const val MID_CORE_WITH_RADIO = FULL_PADDING + MID_RING_BLOCK + FULL_RADIO_BLOCK
  const val MID_HEADER_WITH_RADIO = MID_CORE_WITH_RADIO + FULL_HEADER
  const val MID_GRID_WITH_RADIO = MID_CORE_WITH_RADIO + FULL_GRID_BLOCK
  const val MID_WITH_ALL = MID_GRID_WITH_RADIO + FULL_HEADER

  const val MEDIUM_MIN = 156
  const val COMPACT_MIN = 104
  const val MINI_MIN = 68

  /** Slack so a launcher that reports a rounded-up height can never clip the last row. */
  const val SAFETY = 2
}

private data class FullBlockVisibility(
  val header: Boolean,
  val grid: Boolean,
  val radio: Boolean,
)

/**
 * What the countdown widget should look like for the size the launcher reports right now.
 *
 * The widget has one entry in the picker and one provider; the layout, visible blocks, ring size,
 * typography, and radio icon sizes adapt automatically from `OPTION_APPWIDGET_MIN/MAX_WIDTH/HEIGHT`.
 *
 * Radio is NEVER removed. When height shrinks, optional header drops first (or the ring steps down
 * 190 -> 130 -> 96 -> 58 -> 54dp) while keeping the countdown, next prayer, and Quran radio
 * controls sized cleanly to the available space.
 */
internal data class WidgetSizePlan(
  val size: CountdownWidgetSize,
  val layoutResId: Int,
  val heightDp: Int,
  val widthDp: Int,
  val showHeader: Boolean,
  val showPrayerGrid: Boolean,
  val showRadioRow: Boolean,
  val showStartsIn: Boolean,
) {
  val isNarrow: Boolean get() = widthDp < CountdownWidgetShared.NARROW_WIDTH_THRESHOLD_DP

  companion object {
    const val DEFAULT_WIDTH_DP = 250

    private const val MIN_WIDTH_FULL = 210
    private const val MIN_WIDTH_MEDIUM = 220
    private const val MIN_WIDTH_COMPACT = 180

    private val BIG_LAYOUT = R.layout.widget_big_next_prayer_4x4
    private val MID_LAYOUT = R.layout.widget_big_next_prayer_4x4_mid

    fun fromOptions(options: Bundle?, defaultWidthDp: Int = DEFAULT_WIDTH_DP): WidgetSizePlan =
      fromHeightAndWidth(
        heightDp = resolveHeightDp(options),
        widthDp = CountdownWidgetShared.resolveEffectiveWidthDp(options, defaultWidthDp),
      )

    fun resolveHeightDp(options: Bundle?): Int {
      if (options == null) return 0
      val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
      val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
      return if (minHeight > 0) minHeight else maxHeight
    }

    fun fromHeightAndWidth(heightDp: Int, widthDp: Int): WidgetSizePlan {
      val rawHeight = if (heightDp > 0) heightDp else WidgetHeightBudget.FULL_CORE_WITH_RADIO
      val rawWidth = if (widthDp > 0) widthDp else DEFAULT_WIDTH_DP
      val usable = (rawHeight - WidgetHeightBudget.SAFETY).coerceAtLeast(0)
      fullTier(usable, rawHeight, rawWidth)?.let { return it }
      return when {
        usable >= WidgetHeightBudget.MEDIUM_MIN && rawWidth >= MIN_WIDTH_MEDIUM ->
          compactTier(CountdownWidgetSize.SIZE_4X3, rawHeight, rawWidth)
        usable >= WidgetHeightBudget.COMPACT_MIN && rawWidth >= MIN_WIDTH_COMPACT ->
          compactTier(CountdownWidgetSize.SIZE_4X2, rawHeight, rawWidth)
        else -> compactTier(CountdownWidgetSize.SIZE_MINI, rawHeight, rawWidth)
      }
    }

    /** Ring-bearing tiers, richest first; radio stays ON in every single tier. */
    private fun fullTier(usable: Int, heightDp: Int, widthDp: Int): WidgetSizePlan? {
      if (widthDp < MIN_WIDTH_FULL) return null
      return when {
        usable >= WidgetHeightBudget.FULL_WITH_ALL ->
          full(BIG_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = true, radio = true))
        usable >= WidgetHeightBudget.MID_WITH_ALL ->
          full(MID_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = true, radio = true))
        usable >= WidgetHeightBudget.MID_GRID_WITH_RADIO ->
          full(MID_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = false, grid = true, radio = true))
        usable >= WidgetHeightBudget.FULL_HEADER_WITH_RADIO ->
          full(BIG_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = false, radio = true))
        usable >= WidgetHeightBudget.FULL_CORE_WITH_RADIO ->
          full(BIG_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = false, grid = false, radio = true))
        usable >= WidgetHeightBudget.MID_HEADER_WITH_RADIO ->
          full(MID_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = false, radio = true))
        usable >= WidgetHeightBudget.MID_CORE_WITH_RADIO ->
          full(MID_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = false, grid = false, radio = true))
        else -> null
      }
    }

    private fun full(
      layoutResId: Int,
      heightDp: Int,
      widthDp: Int,
      blocks: FullBlockVisibility,
    ) = WidgetSizePlan(
      size = CountdownWidgetSize.SIZE_4X4,
      layoutResId = layoutResId,
      heightDp = heightDp,
      widthDp = widthDp,
      showHeader = blocks.header,
      showPrayerGrid = blocks.grid,
      showRadioRow = blocks.radio,
      showStartsIn = true,
    )

    private fun compactTier(size: CountdownWidgetSize, heightDp: Int, widthDp: Int) = WidgetSizePlan(
      size = size,
      layoutResId = when (size) {
        CountdownWidgetSize.SIZE_4X3 -> R.layout.widget_big_next_prayer_4x3
        CountdownWidgetSize.SIZE_4X2 -> R.layout.widget_big_next_prayer_4x2
        else -> R.layout.widget_countdown_mini
      },
      heightDp = heightDp,
      widthDp = widthDp,
      showHeader = false,
      showPrayerGrid = false,
      showRadioRow = true,
      showStartsIn = size == CountdownWidgetSize.SIZE_4X3,
    )
  }
}
