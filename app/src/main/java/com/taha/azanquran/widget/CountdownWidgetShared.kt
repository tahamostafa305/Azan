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
    WidgetHeightBudget.FULL_CORE_WITH_RADIO,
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
  val radioRowId: Int,
  val radioIconId: Int,
  val radioStationId: Int,
  val radioPlayId: Int,
  val radioNextId: Int,
)

internal object CountdownWidgetShared {
  const val NARROW_WIDTH_THRESHOLD_DP = 230
  private const val LAUNCH_REQUEST_CODE_4X2 = 7501
  private const val LAUNCH_REQUEST_CODE_4X3 = 7551
  private const val LAUNCH_REQUEST_CODE_MINI = 7561

  /**
   * Reads the effective widget width in dp from `MIN_WIDTH` / `MAX_WIDTH` options so narrow
   * Arabic widgets can step typography and inline radio elements down cleanly instead of clipping.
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
    val pillBackgroundResId = if (isLightBg) R.drawable.widget_chip_bg_light else R.drawable.widget_chip_bg
    val trackColor = resolvedDynamic?.trackColor ?: if (isLightBg) 0x29162B24 else 0x338B94A6
    val playIconTint = if (isLightBg) 0xFFFCF7ED.toInt() else 0xFF070A11.toInt()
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
      setInt(ids.radioRowId, "setBackgroundResource", pillBackgroundResId)
      setOnClickPendingIntent(ids.radioRowId, QuranRadioWidgetProvider.togglePlayPendingIntent(context))
      setViewVisibility(ids.radioRowId, View.VISIBLE)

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

      WidgetRadioRowBinder.bind(
        context = context,
        views = this,
        language = settings.language,
        iconViewId = ids.radioIconId,
        stationViewId = ids.radioStationId,
        playViewId = ids.radioPlayId,
        nextViewId = ids.radioNextId,
        primaryTextColor = primaryTextColor,
        accentTextColor = accentTextColor,
        playIconTintColor = playIconTint,
      )
      if (plan.size == CountdownWidgetSize.SIZE_MINI) {
        val showStation = !plan.isNarrow
        setViewVisibility(ids.radioStationId, if (showStation) View.VISIBLE else View.GONE)
        setViewVisibility(ids.radioIconId, if (showStation) View.VISIBLE else View.GONE)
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
    val radioSp: Float
    when (plan.size) {
      CountdownWidgetSize.SIZE_MINI -> {
        nameSp = if (plan.isNarrow) 14.5f else 15.5f
        timeSp = if (plan.isNarrow) 10f else 10.5f
        countdownSp = if (plan.isNarrow) 9f else 9.5f
        radioSp = 9f
      }
      CountdownWidgetSize.SIZE_4X2 -> {
        nameSp = if (plan.isNarrow || isAr) 18.5f else 20f
        timeSp = if (plan.isNarrow) 12f else 13f
        countdownSp = if (plan.isNarrow) 10.5f else 11f
        radioSp = if (plan.isNarrow) 9f else 9.5f
      }
      else -> {
        nameSp = if (plan.isNarrow) 22f else 24f
        timeSp = if (plan.isNarrow) 14f else 15.5f
        countdownSp = if (plan.isNarrow) 12.5f else 13.5f
        radioSp = if (plan.isNarrow) 10f else 10.5f
      }
    }
    views.setTextViewTextSize(ids.nameId, TypedValue.COMPLEX_UNIT_SP, nameSp)
    views.setTextViewTextSize(ids.timeId, TypedValue.COMPLEX_UNIT_SP, timeSp)
    views.setTextViewTextSize(ids.countdownId, TypedValue.COMPLEX_UNIT_SP, countdownSp)
    views.setTextViewTextSize(ids.radioStationId, TypedValue.COMPLEX_UNIT_SP, radioSp)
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
        radioRowId = R.id.big4x3_radio_row,
        radioIconId = R.id.big4x3_radio_icon,
        radioStationId = R.id.big4x3_radio_station,
        radioPlayId = R.id.big4x3_radio_play,
        radioNextId = R.id.big4x3_radio_next,
      )
      CountdownWidgetSize.SIZE_MINI -> CompactViewIds(
        layoutResId = R.layout.widget_countdown_mini,
        nameId = R.id.bigmini_next_prayer_name,
        timeId = R.id.bigmini_next_prayer_time,
        ringId = R.id.bigmini_ring_progress,
        countdownId = R.id.bigmini_countdown,
        labelId = null,
        startsInId = null,
        radioRowId = R.id.bigmini_radio_row,
        radioIconId = R.id.bigmini_radio_icon,
        radioStationId = R.id.bigmini_radio_station,
        radioPlayId = R.id.bigmini_radio_play,
        radioNextId = R.id.bigmini_radio_next,
      )
      else -> CompactViewIds(
        layoutResId = R.layout.widget_big_next_prayer_4x2,
        nameId = R.id.big4x2_next_prayer_name,
        timeId = R.id.big4x2_next_prayer_time,
        ringId = R.id.big4x2_ring_progress,
        countdownId = R.id.big4x2_countdown,
        labelId = null,
        startsInId = null,
        radioRowId = R.id.big4x2_radio_row,
        radioIconId = R.id.big4x2_radio_icon,
        radioStationId = R.id.big4x2_radio_station,
        radioPlayId = R.id.big4x2_radio_play,
        radioNextId = R.id.big4x2_radio_next,
      )
    }
}
