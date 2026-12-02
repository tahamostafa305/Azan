package com.taha.azanquran.wear.tile

import android.content.Context
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.degrees
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.TypeBuilders
import androidx.wear.protolayout.expression.DynamicBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.taha.azanquran.wear.WearMainActivity
import com.taha.azanquran.wear.data.WearPrayerSnapshot
import com.taha.azanquran.wear.data.WearPrayerStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale

/**
 * Wear OS Tile displaying the user's city, next prayer name & time, live progress arc,
 * and one-tap deep links to the daily prayer schedule and Tasbeeh counter.
 */
class NextPrayerTileService : TileService() {

  private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onTileRequest(
    requestParams: RequestBuilders.TileRequest,
  ): ListenableFuture<TileBuilders.Tile> {
    val future = SettableFuture.create<TileBuilders.Tile>()
    tileScope.launch {
      try {
        val snapshot = WearPrayerStore.ensureLoaded(applicationContext)
        val (tasbeehCount, _, _) = WearPrayerStore.readTasbeehState(applicationContext)
        val isArabic = Locale.getDefault().language.equals("ar", ignoreCase = true)
        val nowMillis = System.currentTimeMillis()
        val timeline = buildPrayerTimeline(
          snapshot = snapshot,
          nowMillis = nowMillis,
          tasbeehCount = tasbeehCount,
          isArabic = isArabic,
        )
        val tile = TileBuilders.Tile.Builder()
          .setResourcesVersion(RESOURCES_VERSION)
          .setFreshnessIntervalMillis(REFRESH_INTERVAL_MILLIS)
          .setTileTimeline(timeline)
          .build()
        future.set(tile)
      } catch (err: Throwable) {
        future.setException(err)
      }
    }
    return future
  }

  override fun onTileResourcesRequest(
    requestParams: RequestBuilders.ResourcesRequest,
  ): ListenableFuture<ResourceBuilders.Resources> {
    return Futures.immediateFuture(
      ResourceBuilders.Resources.Builder()
        .setVersion(RESOURCES_VERSION)
        .build(),
    )
  }

  override fun onDestroy() {
    tileScope.cancel()
    super.onDestroy()
  }

  private fun buildPrayerTimeline(
    snapshot: WearPrayerSnapshot,
    nowMillis: Long,
    tasbeehCount: Int,
    isArabic: Boolean,
  ): TimelineBuilders.Timeline {
    val initialState = WearNextPrayerTileStateCalculator.compute(
      snapshot = snapshot,
      nowMillis = nowMillis,
      tasbeehCount = tasbeehCount,
      isArabic = isArabic,
    )
    val azanActiveNow = snapshot.isAzanAlertActive(nowMillis)
    if (!initialState.hasData && !azanActiveNow) {
      return TimelineBuilders.Timeline.fromLayoutElement(
        buildTileLayout(state = initialState, nowMillis = nowMillis, isArabic = isArabic),
      )
    }

    val builder = TimelineBuilders.Timeline.Builder()
    val horizonEnd = nowMillis + TIMELINE_HORIZON_MILLIS
    val boundarySet = sortedSetOf<Long>()
    boundarySet.add(nowMillis)
    if (azanActiveNow && snapshot.azanUpdatedAtMillis > 0L) {
      val azanExpiryBoundary = snapshot.azanUpdatedAtMillis + WearPrayerStore.AZAN_ALERT_STALE_MILLIS + 1L
      if (azanExpiryBoundary in (nowMillis + 1L)..horizonEnd) {
        boundarySet.add(azanExpiryBoundary)
      }
    }
    var step = nowMillis + TIMELINE_STEP_MILLIS
    while (step < horizonEnd) {
      boundarySet.add(step)
      step += TIMELINE_STEP_MILLIS
    }
    for (entry in snapshot.dailyPrayers) {
      if (entry.isFard && entry.epochMillis in (nowMillis + 1L)..horizonEnd) {
        boundarySet.add(entry.epochMillis)
      }
    }
    if (snapshot.nextPrayerEpochMillis in (nowMillis + 1L)..horizonEnd) {
      boundarySet.add(snapshot.nextPrayerEpochMillis)
    }
    boundarySet.add(horizonEnd)

    val boundaries = boundarySet.toList()
    val maxIntervals = (boundaries.size - 1).coerceAtMost(MAX_TIMELINE_ENTRIES)
    for (i in 0 until maxIntervals) {
      val start = boundaries[i]
      val end = boundaries[i + 1]
      if (end <= start) continue
      val entryState = WearNextPrayerTileStateCalculator.compute(
        snapshot = snapshot,
        nowMillis = start,
        tasbeehCount = tasbeehCount,
        isArabic = isArabic,
      )
      builder.addTimelineEntry(
        TimelineBuilders.TimelineEntry.Builder()
          .setValidity(
            TimelineBuilders.TimeInterval.Builder()
              .setStartMillis(start)
              .setEndMillis(end)
              .build(),
          )
          .setLayout(
            LayoutElementBuilders.Layout.fromLayoutElement(
              buildTileLayout(state = entryState, nowMillis = start, isArabic = isArabic),
            ),
          )
          .build(),
      )
    }

    val fallbackStart = boundaries[maxIntervals]
    val fallbackState = WearNextPrayerTileStateCalculator.compute(
      snapshot = snapshot,
      nowMillis = fallbackStart,
      tasbeehCount = tasbeehCount,
      isArabic = isArabic,
    )
    builder.addTimelineEntry(
      TimelineBuilders.TimelineEntry.Builder()
        .setLayout(
          LayoutElementBuilders.Layout.fromLayoutElement(
            buildTileLayout(state = fallbackState, nowMillis = fallbackStart, isArabic = isArabic),
          ),
        )
        .build(),
    )
    return builder.build()
  }

  private fun buildTileLayout(
    state: WearNextPrayerTileState,
    nowMillis: Long,
    isArabic: Boolean,
  ): LayoutElementBuilders.LayoutElement {
    val trackArc = LayoutElementBuilders.Arc.Builder()
      .setAnchorAngle(degrees(0f))
      .setAnchorType(LayoutElementBuilders.ARC_ANCHOR_START)
      .addContent(
        LayoutElementBuilders.ArcLine.Builder()
          .setLength(degrees(360f))
          .setThickness(dp(5f))
          .setColor(argb(COLOR_RING_TRACK))
          .build(),
      )
      .build()

    val progressArc = LayoutElementBuilders.Arc.Builder()
      .setAnchorAngle(degrees(0f))
      .setAnchorType(LayoutElementBuilders.ARC_ANCHOR_START)
      .addContent(
        LayoutElementBuilders.ArcLine.Builder()
          .setLength(degrees(state.progressSweepDegrees.coerceAtLeast(if (state.hasData) 6f else 0f)))
          .setThickness(dp(5f))
          .setColor(argb(if (state.isAzanActive) COLOR_AZAN_RED else COLOR_GOLD_PRIMARY))
          .build(),
      )
      .build()

    val scheduleLabel = if (isArabic) "المواقيت" else "Schedule"
    val tasbeehLabel = when {
      state.tasbeehCount > 0 && isArabic -> "تسبيح ${state.tasbeehCount}"
      state.tasbeehCount > 0 -> "Tasbeeh ${state.tasbeehCount}"
      isArabic -> "تسبيح"
      else -> "Tasbeeh"
    }

    val buttonsRow = LayoutElementBuilders.Row.Builder()
      .setWidth(wrap())
      .setHeight(wrap())
      .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
      .addContent(
        buildActionPill(
          label = scheduleLabel,
          pageKey = WearTileDeepLinks.PAGE_SCHEDULE,
          backgroundColor = COLOR_PILL_EMERALD,
          contentDescription = scheduleLabel,
        ),
      )
      .addContent(
        LayoutElementBuilders.Spacer.Builder()
          .setWidth(dp(6f))
          .build(),
      )
      .addContent(
        buildActionPill(
          label = tasbeehLabel,
          pageKey = WearTileDeepLinks.PAGE_TASBEEH,
          backgroundColor = COLOR_PILL_SURFACE,
          contentDescription = tasbeehLabel,
        ),
      )
      .build()

    val contentColumn = LayoutElementBuilders.Column.Builder()
      .setWidth(expand())
      .setHeight(wrap())
      .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
      .setModifiers(
        ModifiersBuilders.Modifiers.Builder()
          .setPadding(
            ModifiersBuilders.Padding.Builder()
              .setAll(dp(14f))
              .build(),
          )
          .setClickable(buildLaunchClickable(WearTileDeepLinks.PAGE_NEXT, "open_next_prayer"))
          .build(),
      )
      .addContent(
        LayoutElementBuilders.Text.Builder()
          .setText(state.cityName)
          .setMaxLines(1)
          .setFontStyle(
            LayoutElementBuilders.FontStyle.Builder()
              .setSize(sp(11f))
              .setColor(argb(COLOR_MUTED_SAND))
              .build(),
          )
          .build(),
      )
      .addContent(
        LayoutElementBuilders.Spacer.Builder()
          .setHeight(dp(2f))
          .build(),
      )
      .addContent(
        LayoutElementBuilders.Text.Builder()
          .setText(state.prayerName)
          .setMaxLines(1)
          .setFontStyle(
            LayoutElementBuilders.FontStyle.Builder()
              .setSize(sp(16f))
              .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
              .setColor(argb(COLOR_TEXT_PRIMARY))
              .build(),
          )
          .build(),
      )
      .addContent(
        LayoutElementBuilders.Text.Builder()
          .setText(state.prayerTime)
          .setMaxLines(1)
          .setFontStyle(
            LayoutElementBuilders.FontStyle.Builder()
              .setSize(sp(22f))
              .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
              .setColor(argb(COLOR_GOLD_PRIMARY))
              .build(),
          )
          .build(),
      )
      .addContent(
        buildCountdownText(
          state = state,
          nowMillis = nowMillis,
          isArabic = isArabic,
        ),
      )
      .addContent(
        LayoutElementBuilders.Spacer.Builder()
          .setHeight(dp(8f))
          .build(),
      )
      .addContent(buttonsRow)
      .build()

    return LayoutElementBuilders.Box.Builder()
      .setWidth(expand())
      .setHeight(expand())
      .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
      .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
      .setModifiers(
        ModifiersBuilders.Modifiers.Builder()
          .setBackground(
            ModifiersBuilders.Background.Builder()
              .setColor(argb(COLOR_OLED_BLACK))
              .build(),
          )
          .setSemantics(
            ModifiersBuilders.Semantics.Builder()
              .setContentDescription(
                "${state.cityName}, ${state.prayerName} ${state.prayerTime}, ${state.countdownLabel}",
              )
              .build(),
          )
          .build(),
      )
      .addContent(trackArc)
      .addContent(progressArc)
      .addContent(contentColumn)
      .build()
  }

  private fun buildCountdownText(
    state: WearNextPrayerTileState,
    nowMillis: Long,
    isArabic: Boolean,
  ): LayoutElementBuilders.Text {
    val textBuilder = LayoutElementBuilders.Text.Builder()
      .setMaxLines(1)
      .setFontStyle(
        LayoutElementBuilders.FontStyle.Builder()
          .setSize(sp(12f))
          .setColor(argb(COLOR_EMERALD_ACCENT))
          .build(),
      )

    if (state.hasData && !state.isAzanActive && state.targetEpochMillis > nowMillis) {
      val nowInstant = DynamicBuilders.DynamicInstant.platformTimeWithSecondsPrecision()
      val targetInstant = DynamicBuilders.DynamicInstant.withSecondsPrecision(
        Instant.ofEpochMilli(state.targetEpochMillis),
      )
      val remaining = nowInstant.durationUntil(targetInstant)
      val twoDigit = DynamicBuilders.DynamicInt32.IntFormatter.Builder()
        .setMinIntegerDigits(2)
        .setGroupingUsed(false)
        .build()
      val hours = remaining.toIntHours()
      val minutes = remaining.getMinutesPart()
      val seconds = remaining.getSecondsPart()

      val hmsString = DynamicBuilders.DynamicString.onCondition(hours.gt(0))
        .use(
          hours.format()
            .concat(DynamicBuilders.DynamicString.constant(":"))
            .concat(minutes.format(twoDigit))
            .concat(DynamicBuilders.DynamicString.constant(":"))
            .concat(seconds.format(twoDigit)),
        )
        .elseUse(
          minutes.format(twoDigit)
            .concat(DynamicBuilders.DynamicString.constant(":"))
            .concat(seconds.format(twoDigit)),
        )

      val prefix = if (isArabic) "بعد " else "in "
      val nowLabel = if (isArabic) "الآن" else "Now"
      val dynamicCountdown = DynamicBuilders.DynamicString.onCondition(remaining.toIntSeconds().gt(0))
        .use(DynamicBuilders.DynamicString.constant(prefix).concat(hmsString))
        .elseUse(nowLabel)

      val stringProp = TypeBuilders.StringProp.Builder(state.countdownLabel)
        .setDynamicValue(dynamicCountdown)
        .build()

      val layoutConstraint = TypeBuilders.StringLayoutConstraint.Builder(
        if (isArabic) "بعد 88:88:88" else "in 88:88:88",
      )
        .setAlignment(LayoutElementBuilders.TEXT_ALIGN_CENTER)
        .build()

      textBuilder
        .setText(stringProp)
        .setLayoutConstraintsForDynamicText(layoutConstraint)
    } else {
      textBuilder.setText(state.countdownLabel)
    }

    return textBuilder.build()
  }

  private fun buildActionPill(
    label: String,
    pageKey: String,
    backgroundColor: Int,
    contentDescription: String,
  ): LayoutElementBuilders.LayoutElement {
    val visualPill = LayoutElementBuilders.Box.Builder()
      .setWidth(wrap())
      .setHeight(wrap())
      .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
      .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
      .setModifiers(
        ModifiersBuilders.Modifiers.Builder()
          .setPadding(
            ModifiersBuilders.Padding.Builder()
              .setStart(dp(12f))
              .setEnd(dp(12f))
              .setTop(dp(8f))
              .setBottom(dp(8f))
              .build(),
          )
          .setBackground(
            ModifiersBuilders.Background.Builder()
              .setColor(argb(backgroundColor))
              .setCorner(
                ModifiersBuilders.Corner.Builder()
                  .setRadius(dp(18f))
                  .build(),
              )
              .build(),
          )
          .build(),
      )
      .addContent(
        LayoutElementBuilders.Text.Builder()
          .setText(label)
          .setMaxLines(1)
          .setFontStyle(
            LayoutElementBuilders.FontStyle.Builder()
              .setSize(sp(11f))
              .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
              .setColor(argb(COLOR_TEXT_PRIMARY))
              .build(),
          )
          .build(),
      )
      .build()

    // Outer touch target guarantees >= 48dp height for Wear OS accessibility compliance
    return LayoutElementBuilders.Box.Builder()
      .setWidth(wrap())
      .setHeight(dp(48f))
      .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
      .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
      .setModifiers(
        ModifiersBuilders.Modifiers.Builder()
          .setClickable(buildLaunchClickable(pageKey, "open_$pageKey"))
          .setSemantics(
            ModifiersBuilders.Semantics.Builder()
              .setContentDescription(contentDescription)
              .build(),
          )
          .build(),
      )
      .addContent(visualPill)
      .build()
  }

  private fun buildLaunchClickable(
    pageKey: String,
    clickId: String,
  ): ModifiersBuilders.Clickable {
    val activity = ActionBuilders.AndroidActivity.Builder()
      .setPackageName(packageName)
      .setClassName(WearMainActivity::class.java.name)
      .addKeyToExtraMapping(
        WearTileDeepLinks.EXTRA_WEAR_PAGE,
        ActionBuilders.AndroidStringExtra.Builder()
          .setValue(pageKey)
          .build(),
      )
      .build()

    val launchAction = ActionBuilders.LaunchAction.Builder()
      .setAndroidActivity(activity)
      .build()

    return ModifiersBuilders.Clickable.Builder()
      .setId(clickId)
      .setOnClick(launchAction)
      .build()
  }

  companion object {
    private const val RESOURCES_VERSION = "1"
    private const val REFRESH_INTERVAL_MILLIS = 30L * 60_000L
    private const val TIMELINE_HORIZON_MILLIS = 3L * 60L * 60_000L
    private const val TIMELINE_STEP_MILLIS = 15L * 60_000L
    private const val MAX_TIMELINE_ENTRIES = 16

    private const val COLOR_OLED_BLACK = 0xFF000000.toInt()
    private const val COLOR_RING_TRACK = 0xFF1D2B27.toInt()
    private const val COLOR_GOLD_PRIMARY = 0xFFE8B84B.toInt()
    private const val COLOR_EMERALD_ACCENT = 0xFF5EEAD4.toInt()
    private const val COLOR_MUTED_SAND = 0xFFD4C9B0.toInt()
    private const val COLOR_TEXT_PRIMARY = 0xFFFFFFFF.toInt()
    private const val COLOR_PILL_EMERALD = 0xFF0F4C3A.toInt()
    private const val COLOR_PILL_SURFACE = 0xFF232B2E.toInt()
    private const val COLOR_AZAN_RED = 0xFFEF5350.toInt()

    fun requestUpdate(context: Context) {
      runCatching {
        getUpdater(context.applicationContext).requestUpdate(NextPrayerTileService::class.java)
      }
    }
  }
}
