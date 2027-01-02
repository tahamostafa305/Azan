package com.taha.azanquran.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import com.taha.azanquran.R

/**
 * Exact vertical budget, in dp, of every countdown widget layout.
 *
 * Every number below is the sum of the fixed `layout_height` / `layout_marginTop` / padding that
 * the matching layout XML actually declares, so the budget does not depend on font metrics and can
 * be checked by reading the XML:
 *
 *  widget_big_next_prayer_4x4.xml (big hero ring)
 *    paddingTop + paddingBottom ............ 6 + 6      = 12
 *    big4x4_header ......................... 26
 *    ring marginTop + ring container ....... 4 + 190    = 194
 *    grid marginTop + 2 rows * 46 .......... 6 + 92     = 98
 *    radio marginTop + radio row ........... 6 + 34     = 40
 *      -> ring only (header/grid/radio hidden)          = 206
 *      -> + header                                      = 232
 *      -> + prayer grid                                 = 330
 *      -> + radio row                                   = 370
 *
 *  widget_big_next_prayer_4x4_mid.xml (mid hero ring, same ids and block heights)
 *    paddingTop + paddingBottom + ring ..... 12 + 4 + 130 = 146
 *      -> + header                                        = 172
 *      -> + prayer grid                                   = 270
 *      -> + radio row                                     = 310
 *    (grid only, header hidden)                           = 244
 *
 *  widget_big_next_prayer_4x3.xml (medium)
 *    paddingTop + paddingBottom + ring ..... 16 + 16 + 124 = 156
 *  widget_big_next_prayer_4x2.xml (compact)
 *    paddingTop + paddingBottom + ring ..... 10 + 10 + 84  = 104
 *  widget_countdown_mini.xml (mini)
 *    paddingTop + paddingBottom + ring ..... 6 + 6 + 56    = 68
 *
 * If a layout changes, change the matching constant here in the same commit.
 */
internal object WidgetHeightBudget {
  const val FULL_PADDING = 12
  const val FULL_HEADER = 26
  const val FULL_RING_BLOCK = 194
  const val FULL_GRID_BLOCK = 98
  const val FULL_RADIO_BLOCK = 40

  const val FULL_CORE = FULL_PADDING + FULL_RING_BLOCK
  const val FULL_WITH_HEADER = FULL_CORE + FULL_HEADER
  const val FULL_WITH_GRID = FULL_WITH_HEADER + FULL_GRID_BLOCK
  const val FULL_WITH_RADIO = FULL_WITH_GRID + FULL_RADIO_BLOCK

  const val MID_RING_BLOCK = 134
  const val MID_CORE = FULL_PADDING + MID_RING_BLOCK
  const val MID_WITH_HEADER = MID_CORE + FULL_HEADER
  const val MID_WITH_GRID = MID_WITH_HEADER + FULL_GRID_BLOCK
  const val MID_GRID_ONLY = MID_CORE + FULL_GRID_BLOCK
  const val MID_WITH_RADIO = MID_WITH_GRID + FULL_RADIO_BLOCK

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
 * The widget has exactly one entry in the picker and one provider; the layout, the blocks that are
 * shown and the typography are all derived from the live `OPTION_APPWIDGET_MIN/MAX_WIDTH/HEIGHT`
 * values every time the widget is built or resized.
 *
 * The ring with the countdown and the next prayer, and the prayer grid, are the content that has to
 * stay. When height runs out the Quran radio row goes first, then the header, and only then does
 * the hero ring step down to a smaller variant (190 -> 130 -> 124 -> 84 -> 56dp).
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
    private const val MIN_WIDTH_MEDIUM = 240
    private const val MIN_WIDTH_COMPACT = 200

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
      val rawHeight = if (heightDp > 0) heightDp else WidgetHeightBudget.FULL_WITH_HEADER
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

    /** The ring-bearing tiers, richest first; null when the widget is too narrow for any of them. */
    private fun fullTier(usable: Int, heightDp: Int, widthDp: Int): WidgetSizePlan? {
      if (widthDp < MIN_WIDTH_FULL) return null
      return when {
        usable >= WidgetHeightBudget.FULL_WITH_RADIO ->
          full(BIG_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = true, radio = true))
        usable >= WidgetHeightBudget.FULL_WITH_GRID ->
          full(BIG_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = true, radio = false))
        usable >= WidgetHeightBudget.MID_WITH_RADIO ->
          full(MID_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = true, radio = true))
        usable >= WidgetHeightBudget.MID_WITH_GRID ->
          full(MID_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = true, radio = false))
        usable >= WidgetHeightBudget.MID_GRID_ONLY ->
          full(MID_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = false, grid = true, radio = false))
        usable >= WidgetHeightBudget.FULL_WITH_HEADER ->
          full(BIG_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = true, grid = false, radio = false))
        usable >= WidgetHeightBudget.FULL_CORE ->
          full(BIG_LAYOUT, heightDp, widthDp, FullBlockVisibility(header = false, grid = false, radio = false))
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
      showRadioRow = false,
      showStartsIn = size == CountdownWidgetSize.SIZE_4X3,
    )
  }
}
