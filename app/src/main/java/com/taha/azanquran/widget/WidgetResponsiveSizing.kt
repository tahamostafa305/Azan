package com.taha.azanquran.widget

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.taha.azanquran.R
import kotlin.math.min

/**
 * Computed dimensions and typography for a single responsive widget size bucket.
 *
 * This project renders widgets via native `AppWidgetProvider` + `RemoteViews` (not Jetpack Glance),
 * so on API 31+ we feed a `RemoteViews(Map<SizeF, RemoteViews>)` map (the exact platform backing
 * API that Glance `SizeMode.Responsive` uses) and fall back to option-based sizing on API 24–30.
 */
data class WidgetLayoutSpec(
  val widthDp: Float,
  val heightDp: Float,
  val ringDiameterDp: Float,
  val showPrayerGrid: Boolean,
  val showRadioRow: Boolean,
  val headerHeightDp: Float,
  val headerTextSp: Float,
  val rootPadHorizontalDp: Float,
  val rootPadVerticalDp: Float,
  val nextLabelSp: Float,
  val nextPrayerNameSp: Float,
  val nextPrayerTimeSp: Float,
  val startsInSp: Float,
  val countdownSp: Float,
  val railTimeSp: Float,
  val railNameSp: Float,
  val radioRowHeightDp: Float,
  val radioTextSp: Float,
  val radioPlayIconDp: Float,
  val radioNextIconDp: Float,
  val radioLeadIconDp: Float,
)

object WidgetResponsiveSizing {
  const val COMPACT_HEIGHT_THRESHOLD_DP = 190f
  const val MEDIUM_HEIGHT_THRESHOLD_DP = 260f
  const val MIN_RADIO_ICON_DP = 20f

  /** Standard launcher size buckets covering 4x2, 4x3, 4x4, and taller/wider resizes. */
  val RESPONSIVE_SIZES: List<SizeF> = listOf(
    SizeF(250f, 141f), // 4x2: ring only (max diameter)
    SizeF(250f, 220f), // 4x3: big ring + single 6-prayer row
    SizeF(250f, 300f), // 4x4: large ring + 3x2 grid + radio row
    SizeF(320f, 380f), // 5x5 / tall expanded
  )

  fun computeSpec(widthDp: Float, heightDp: Float): WidgetLayoutSpec {
    val safeW = widthDp.coerceAtLeast(140f)
    val safeH = heightDp.coerceAtLeast(110f)
    val isCompact = safeH < COMPACT_HEIGHT_THRESHOLD_DP
    val isMedium = !isCompact && safeH < MEDIUM_HEIGHT_THRESHOLD_DP

    val padH = (safeW * 0.036f).coerceIn(8f, 16f)
    val padV = when {
      isCompact -> 4f
      isMedium -> 6f
      else -> (safeH * 0.025f).coerceIn(6f, 12f)
    }
    val headerH = when {
      isCompact -> 16f
      isMedium -> 18f
      else -> (safeH * 0.07f).coerceIn(20f, 28f)
    }
    val headerTextSp = when {
      isCompact -> 8.5f
      isMedium -> 9.5f
      else -> 11f
    }

    val prayerGridH = when {
      isCompact -> 0f
      isMedium -> 36f // single 6-prayer horizontal row
      else -> (safeH * 0.21f).coerceIn(60f, 96f)
    }
    val radioRowH = when {
      isCompact || isMedium -> 0f
      else -> (safeH * 0.115f).coerceIn(32f, 46f)
    }
    val verticalGap = when {
      isCompact -> 4f
      isMedium -> 10f
      else -> 14f
    }

    val availableRingW = safeW - (padH * 2f)
    val availableRingH = safeH - headerH - prayerGridH - radioRowH - (padV * 2f) - verticalGap
    val rawRing = min(availableRingW, availableRingH)
    val ringDp = when {
      isCompact -> rawRing.coerceIn(96f, 190f)
      isMedium -> rawRing.coerceIn(124f, 220f)
      else -> rawRing.coerceIn(136f, 280f)
    }

    val showRadio = !isCompact && !isMedium
    val radioPlayDp = if (showRadio) (radioRowH * 0.78f).coerceIn(26f, 38f) else 0f
    val radioNextDp = if (showRadio) (radioRowH * 0.66f).coerceIn(22f, 32f) else 0f
    val radioLeadDp = if (showRadio) (radioRowH * 0.56f).coerceIn(MIN_RADIO_ICON_DP, 26f) else 0f

    return WidgetLayoutSpec(
      widthDp = safeW,
      heightDp = safeH,
      ringDiameterDp = ringDp,
      showPrayerGrid = !isCompact,
      showRadioRow = showRadio,
      headerHeightDp = headerH,
      headerTextSp = headerTextSp,
      rootPadHorizontalDp = padH,
      rootPadVerticalDp = padV,
      nextLabelSp = (ringDp * 0.062f).coerceIn(7.5f, 13f),
      nextPrayerNameSp = (ringDp * 0.185f).coerceIn(18f, 44f),
      nextPrayerTimeSp = (ringDp * 0.09f).coerceIn(10.5f, 21f),
      startsInSp = (ringDp * 0.055f).coerceIn(7.5f, 12f),
      countdownSp = (ringDp * 0.105f).coerceIn(11.5f, 24f),
      railTimeSp = (safeH * 0.045f).coerceIn(10.5f, 17f),
      railNameSp = (safeH * 0.036f).coerceIn(8.5f, 14f),
      radioRowHeightDp = radioRowH,
      radioTextSp = (safeH * 0.038f).coerceIn(11f, 15f),
      radioPlayIconDp = radioPlayDp,
      radioNextIconDp = radioNextDp,
      radioLeadIconDp = radioLeadDp,
    )
  }

  fun readSizeFromOptions(options: Bundle, defaultWidthDp: Float, defaultHeightDp: Float): SizeF {
    val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).toFloat()
    val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0).toFloat()
    return SizeF(
      if (minW > 0f) minW else defaultWidthDp,
      if (minH > 0f) minH else defaultHeightDp,
    )
  }

  fun applyTo4x4Views(views: RemoteViews, spec: WidgetLayoutSpec) {
    views.setViewVisibility(R.id.big4x4_prayer_grid, if (spec.showPrayerGrid) View.VISIBLE else View.GONE)
    views.setViewVisibility(R.id.big4x4_radio_row, if (spec.showRadioRow) View.VISIBLE else View.GONE)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      views.setViewLayoutWidth(R.id.big4x4_ring_container, spec.ringDiameterDp, TypedValue.COMPLEX_UNIT_DIP)
      views.setViewLayoutHeight(R.id.big4x4_ring_container, spec.ringDiameterDp, TypedValue.COMPLEX_UNIT_DIP)

      views.setTextViewTextSize(R.id.big4x4_city_hijri, TypedValue.COMPLEX_UNIT_SP, spec.headerTextSp)
      views.setTextViewTextSize(R.id.big4x4_hijri, TypedValue.COMPLEX_UNIT_SP, (spec.headerTextSp - 0.5f).coerceAtLeast(8f))

      views.setTextViewTextSize(R.id.big4x4_next_prayer_label, TypedValue.COMPLEX_UNIT_SP, spec.nextLabelSp)
      views.setTextViewTextSize(R.id.big4x4_next_prayer_name, TypedValue.COMPLEX_UNIT_SP, spec.nextPrayerNameSp)
      views.setTextViewTextSize(R.id.big4x4_next_prayer_time, TypedValue.COMPLEX_UNIT_SP, spec.nextPrayerTimeSp)
      views.setTextViewTextSize(R.id.big4x4_starts_in, TypedValue.COMPLEX_UNIT_SP, spec.startsInSp)
      views.setTextViewTextSize(R.id.big4x4_countdown, TypedValue.COMPLEX_UNIT_SP, spec.countdownSp)

      if (spec.showPrayerGrid) {
        val timeIds = intArrayOf(
          R.id.big4x4_fajr_time,
          R.id.big4x4_sunrise_time,
          R.id.big4x4_dhuhr_time,
          R.id.big4x4_asr_time,
          R.id.big4x4_maghrib_time,
          R.id.big4x4_isha_time,
        )
        val nameIds = intArrayOf(
          R.id.big4x4_fajr_name,
          R.id.big4x4_sunrise_name,
          R.id.big4x4_dhuhr_name,
          R.id.big4x4_asr_name,
          R.id.big4x4_maghrib_name,
          R.id.big4x4_isha_name,
        )
        timeIds.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, spec.railTimeSp) }
        nameIds.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, spec.railNameSp) }
      }

      if (spec.showRadioRow) {
        views.setViewLayoutHeight(R.id.big4x4_radio_row, spec.radioRowHeightDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setTextViewTextSize(R.id.big4x4_radio_station, TypedValue.COMPLEX_UNIT_SP, spec.radioTextSp)
        views.setViewLayoutWidth(R.id.big4x4_radio_icon, spec.radioLeadIconDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(R.id.big4x4_radio_icon, spec.radioLeadIconDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutWidth(R.id.big4x4_radio_play, spec.radioPlayIconDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(R.id.big4x4_radio_play, spec.radioPlayIconDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutWidth(R.id.big4x4_radio_next, spec.radioNextIconDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(R.id.big4x4_radio_next, spec.radioNextIconDp, TypedValue.COMPLEX_UNIT_DIP)
      }
    }
  }

  fun applyTo4x2Views(views: RemoteViews, spec: WidgetLayoutSpec) {
    views.setViewVisibility(R.id.big4x2_prayer_rail, if (spec.showPrayerGrid) View.VISIBLE else View.GONE)
    views.setViewVisibility(R.id.big4x2_radio_row, if (spec.showRadioRow) View.VISIBLE else View.GONE)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      views.setViewLayoutWidth(R.id.big4x2_ring_container, spec.ringDiameterDp, TypedValue.COMPLEX_UNIT_DIP)
      views.setViewLayoutHeight(R.id.big4x2_ring_container, spec.ringDiameterDp, TypedValue.COMPLEX_UNIT_DIP)

      views.setTextViewTextSize(R.id.big4x2_brand, TypedValue.COMPLEX_UNIT_SP, (spec.headerTextSp - 0.5f).coerceAtLeast(7.5f))
      views.setTextViewTextSize(R.id.big4x2_city, TypedValue.COMPLEX_UNIT_SP, spec.headerTextSp)
      views.setTextViewTextSize(R.id.big4x2_hijri, TypedValue.COMPLEX_UNIT_SP, (spec.headerTextSp - 0.5f).coerceAtLeast(7.5f))

      views.setTextViewTextSize(R.id.big4x2_next_prayer_label, TypedValue.COMPLEX_UNIT_SP, spec.nextLabelSp)
      views.setTextViewTextSize(R.id.big4x2_next_prayer_name, TypedValue.COMPLEX_UNIT_SP, spec.nextPrayerNameSp)
      views.setTextViewTextSize(R.id.big4x2_next_prayer_time, TypedValue.COMPLEX_UNIT_SP, spec.nextPrayerTimeSp)
      views.setTextViewTextSize(R.id.big4x2_countdown, TypedValue.COMPLEX_UNIT_SP, spec.countdownSp)

      if (spec.showPrayerGrid) {
        val timeIds = intArrayOf(
          R.id.big4x2_fajr_time,
          R.id.big4x2_sunrise_time,
          R.id.big4x2_dhuhr_time,
          R.id.big4x2_asr_time,
          R.id.big4x2_maghrib_time,
          R.id.big4x2_isha_time,
        )
        val nameIds = intArrayOf(
          R.id.big4x2_fajr_name,
          R.id.big4x2_sunrise_name,
          R.id.big4x2_dhuhr_name,
          R.id.big4x2_asr_name,
          R.id.big4x2_maghrib_name,
          R.id.big4x2_isha_name,
        )
        timeIds.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, spec.railTimeSp) }
        nameIds.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, spec.railNameSp) }
      }
    }
  }
}
