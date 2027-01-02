package com.taha.azanquran.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.PrayerTimeDisplayFormatter
import com.taha.azanquran.localization.stringsFor

/**
 * Content tier of the single countdown widget. The tier is picked at runtime from the size the
 * launcher reports (see [WidgetSizePlan]); it is not a fixed widget size the user chooses from.
 */
enum class CountdownWidgetSize {
  SIZE_4X2,
  SIZE_4X3,
  SIZE_4X4,
  SIZE_MINI,
}

internal data class MultiSizeBuildRequest(
  val context: Context,
  val settings: UserAppSettings,
  val nowMillis: Long,
  val elapsedRealtimeMillis: Long,
  val theme: CountdownWidgetTheme = CountdownWidgetTheme.REDESIGN_NIGHT,
  val loggedPrayers: Set<PrayerName> = emptySet(),
  val plan: WidgetSizePlan = WidgetSizePlan.fromHeightAndWidth(
    WidgetHeightBudget.FULL_WITH_HEADER,
    WidgetSizePlan.DEFAULT_WIDTH_DP,
  ),
)

private data class CompactViewIds(
  val layoutResId: Int,
  val nameId: Int,
  val timeId: Int,
  val ringId: Int,
  val countdownId: Int,
  val labelId: Int?,
  val startsInId: Int?,
)

internal object CountdownWidgetShared {
  const val NARROW_WIDTH_THRESHOLD_DP = 230
  private const val LAUNCH_REQUEST_CODE_4X2 = 7501
  private const val LAUNCH_REQUEST_CODE_4X3 = 7551
  private const val LAUNCH_REQUEST_CODE_MINI = 7561

  /**
   * Reads the effective widget width in dp from `MIN_WIDTH` / `MAX_WIDTH` options so narrow
   * Arabic widgets can step typography down cleanly instead of clipping.
   */
  fun resolveEffectiveWidthDp(options: Bundle?, defaultWidthDp: Int = 250): Int {
    if (options == null) return defaultWidthDp
    val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
    val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
    return when {
      minW > 0 -> minW
      maxW > 0 -> maxW
      else -> defaultWidthDp
    }
  }

  fun buildViewsForSize(request: MultiSizeBuildRequest): Pair<RemoteViews, Long> =
    when (request.plan.size) {
      CountdownWidgetSize.SIZE_4X4 -> BigNextPrayerWidget4x4Provider.buildRemoteViews(
        context = request.context,
        settings = request.settings,
        nowMillis = request.nowMillis,
        elapsedRealtimeMillis = request.elapsedRealtimeMillis,
        theme = request.theme,
        loggedPrayers = request.loggedPrayers,
        plan = request.plan,
      )
      CountdownWidgetSize.SIZE_4X3,
      CountdownWidgetSize.SIZE_4X2,
      CountdownWidgetSize.SIZE_MINI,
      -> buildCompactRemoteViews(request)
    }

  fun buildCompactRemoteViews(request: MultiSizeBuildRequest): Pair<RemoteViews, Long> {
    val context = request.context
    val settings = request.settings
    val strings = stringsFor(settings.language)
    val isAr = settings.language.isRtl
    val plan = request.plan
    val snapshot = WidgetPrayerCalculator.computeState(
      settings,
      request.nowMillis,
      request.elapsedRealtimeMillis,
    )
    val schedule = snapshot.todaySchedule
    val nextEntry = snapshot.nextPrayer

    val ids = resolveCompactViewIds(plan.size)
    val resolvedDynamic = CountdownWidgetThemeStore.resolveDynamicPaletteOrNull(context, request.theme)
    val primaryTextColor = resolvedDynamic?.primaryTextColor ?: request.theme.primaryTextColor
    val accentTextColor = resolvedDynamic?.accentTextColor ?: request.theme.accentTextColor
    val secondaryTextColor = resolvedDynamic?.secondaryTextColor ?: request.theme.secondaryTextColor
    val isLightBg = CountdownWidgetThemeStore.isLightColor(
      resolvedDynamic?.effectiveCardBackgroundArgb ?: request.theme.previewSurfaceHex.toInt(),
    )
    val trackColor = resolvedDynamic?.trackColor ?: if (isLightBg) 0x29162B24 else 0x338B94A6
    val progressValue = BigNextPrayerWidget4x4Provider.computeRingProgress(
      schedule.entries.map { it.epochMillis },
      nextEntry.epochMillis,
      request.nowMillis,
    )
    val launchRequestCode = when (plan.size) {
      CountdownWidgetSize.SIZE_4X3 -> LAUNCH_REQUEST_CODE_4X3
      CountdownWidgetSize.SIZE_MINI -> LAUNCH_REQUEST_CODE_MINI
      else -> LAUNCH_REQUEST_CODE_4X2
    }
    val launchPending = PendingIntent.getActivity(
      context,
      launchRequestCode,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val textGravity = (if (isAr) Gravity.RIGHT else Gravity.LEFT) or Gravity.CENTER_VERTICAL

    val views = RemoteViews(context.packageName, ids.layoutResId).apply {
      CountdownWidgetThemeStore.applyThemeBackground(
        context = context,
        views = this,
        theme = request.theme,
        resolvedPalette = resolvedDynamic,
      )
      setOnClickPendingIntent(R.id.widget_container, launchPending)

      setTextViewText(ids.nameId, strings.prayerLabel(nextEntry.prayer))
      setTextViewText(
        ids.timeId,
        PrayerTimeDisplayFormatter.format(nextEntry.formattedTime, settings.language),
      )
      setTextColor(ids.nameId, primaryTextColor)
      setTextColor(ids.timeId, accentTextColor)
      setTextColor(ids.countdownId, accentTextColor)
      setInt(ids.nameId, "setGravity", textGravity)
      setInt(ids.timeId, "setGravity", textGravity)

      applyCompactTypography(this, ids, plan, isAr)

      ids.labelId?.let { labelId ->
        setTextViewText(labelId, widgetString(context, R.string.widget_next_prayer_title, settings.language))
        setTextColor(labelId, secondaryTextColor)
        setInt(labelId, "setGravity", textGravity)
        setViewVisibility(labelId, if (plan.size == CountdownWidgetSize.SIZE_4X3) View.VISIBLE else View.GONE)
      }
      ids.startsInId?.let { startsInId ->
        setTextViewText(startsInId, widgetString(context, R.string.widget_remaining, settings.language))
        setTextColor(startsInId, secondaryTextColor)
        setViewVisibility(startsInId, if (plan.showStartsIn) View.VISIBLE else View.GONE)
      }

      setProgressBar(ids.ringId, 1000, progressValue, false)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        setColorStateList(
          ids.ringId,
          "setProgressTintList",
          ColorStateList.valueOf(accentTextColor),
        )
        setColorStateList(
          ids.ringId,
          "setProgressBackgroundTintList",
          ColorStateList.valueOf(trackColor),
        )
      }

      setChronometer(ids.countdownId, snapshot.chronometerBaseElapsedRealtime, null, true)
      setChronometerCountDown(ids.countdownId, true)
    }

    return views to snapshot.nextRefreshDelayMillis
  }

  private fun applyCompactTypography(
    views: RemoteViews,
    ids: CompactViewIds,
    plan: WidgetSizePlan,
    isAr: Boolean,
  ) {
    val nameSp: Float
    val timeSp: Float
    val countdownSp: Float
    when (plan.size) {
      CountdownWidgetSize.SIZE_MINI -> {
        nameSp = 17f
        timeSp = if (plan.isNarrow) 10.5f else 11.5f
        countdownSp = if (plan.isNarrow) 9.5f else 10.5f
      }
      CountdownWidgetSize.SIZE_4X2 -> {
        nameSp = if (plan.isNarrow || isAr) 20f else 22f
        timeSp = if (plan.isNarrow) 13f else 14f
        countdownSp = if (plan.isNarrow) 11.5f else 12.5f
      }
      else -> {
        nameSp = if (plan.isNarrow) 25f else 28f
        timeSp = if (plan.isNarrow) 15.5f else 17f
        countdownSp = if (plan.isNarrow) 15f else 16.5f
      }
    }
    views.setTextViewTextSize(ids.nameId, TypedValue.COMPLEX_UNIT_SP, nameSp)
    views.setTextViewTextSize(ids.timeId, TypedValue.COMPLEX_UNIT_SP, timeSp)
    views.setTextViewTextSize(ids.countdownId, TypedValue.COMPLEX_UNIT_SP, countdownSp)
  }

  private fun resolveCompactViewIds(size: CountdownWidgetSize): CompactViewIds =
    when (size) {
      CountdownWidgetSize.SIZE_4X3 -> CompactViewIds(
        layoutResId = R.layout.widget_big_next_prayer_4x3,
        nameId = R.id.big4x3_next_prayer_name,
        timeId = R.id.big4x3_next_prayer_time,
        ringId = R.id.big4x3_ring_progress,
        countdownId = R.id.big4x3_countdown,
        labelId = R.id.big4x3_next_prayer_label,
        startsInId = R.id.big4x3_starts_in,
      )
      CountdownWidgetSize.SIZE_MINI -> CompactViewIds(
        layoutResId = R.layout.widget_countdown_mini,
        nameId = R.id.bigmini_next_prayer_name,
        timeId = R.id.bigmini_next_prayer_time,
        ringId = R.id.bigmini_ring_progress,
        countdownId = R.id.bigmini_countdown,
        labelId = null,
        startsInId = null,
      )
      else -> CompactViewIds(
        layoutResId = R.layout.widget_big_next_prayer_4x2,
        nameId = R.id.big4x2_next_prayer_name,
        timeId = R.id.big4x2_next_prayer_time,
        ringId = R.id.big4x2_ring_progress,
        countdownId = R.id.big4x2_countdown,
        labelId = null,
        startsInId = null,
      )
    }
}
