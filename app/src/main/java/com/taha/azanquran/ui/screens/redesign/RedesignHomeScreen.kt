package com.taha.azanquran.ui.screens.redesign

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignSkyBackdrop
import com.taha.azanquran.ui.components.RedesignStatusBar
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.theme.LocalRedesignPalette
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType

@Immutable
data class RedesignPrayerSlot(
  val prayer: PrayerName,
  val labelAr: String,
  val formattedTime: String,
  val isPast: Boolean,
  val isNext: Boolean,
)

@Immutable
data class RedesignHomeUiState(
  val cityName: String,
  val hijriDateText: String,
  val currentPrayer: PrayerName?,
  val nextPrayerLabel: String,
  val nextPrayerTime: String,
  val nextPrayerDateLine: String,
  val remainingText: String,
  val prevPrayerLabel: String,
  val prevPrayerTime: String,
  val progressFraction: Float,
  val prayers: List<RedesignPrayerSlot>,
  val prevEntryEpochMillis: Long = 0L,
  val nextEntryEpochMillis: Long = 0L,
  val isRtl: Boolean = true,
  val nextAzanEyebrow: String = "الأذان القادم",
  val todayScheduleTitle: String = "مواقيت اليوم",
)

@Immutable
data class RedesignHomeActions(
  val onSelectDockTab: (RedesignDockTab) -> Unit = {},
  val onOpenSettings: () -> Unit = {},
  val onOpenTools: () -> Unit = {},
  val onOpenLocation: () -> Unit = {},
  val onOpenPrayerRow: (PrayerName) -> Unit = {},
)

/**
 * Primary prayer countdown screen for Taha Azan (`ui-redesign-v1`, Section 5).
 * Supports dynamic Light/Dark + Palettes + Language + RTL/LTR + optional scrollable
 * reliability banners & dashboard cards below the prayer rail.
 */
@Composable
fun RedesignHomeScreen(
  state: RedesignHomeUiState,
  actions: RedesignHomeActions,
  modifier: Modifier = Modifier,
  countdownFlow: StateFlow<String>? = null,
  countdownFormatter: (String) -> String = { it },
  scrollState: ScrollState? = null,
  belowRailContent: (@Composable () -> Unit)? = null,
) {
  val palette = LocalRedesignPalette.current
  val ambientStrings = LocalAppStrings.current
  val strings = if (state.isRtl && ambientStrings.navPrayers == "Prayers") {
    stringsFor(AppLanguage.AR)
  } else {
    ambientStrings
  }
  val layoutDir = if (state.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val effectiveScroll = scrollState ?: rememberScrollState()

  CompositionLocalProvider(
    LocalLayoutDirection provides layoutDir,
    LocalAppStrings provides strings,
  ) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(palette.backgroundBrush),
    ) {
      RedesignSkyBackdrop(
        period = SkyPeriod.fromCurrentPrayer(state.currentPrayer),
        isCompact = false,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .graphicsLayer {
            alpha = (1f - (effectiveScroll.value / 360f)).coerceIn(0f, 1f)
            translationY = -effectiveScroll.value * 0.45f
          },
      )

      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding(),
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .then(
              if (belowRailContent != null) Modifier.verticalScroll(effectiveScroll) else Modifier,
            )
            .padding(
              horizontal = RedesignDimens.screenPadHorizontal,
              vertical = RedesignDimens.screenPadTop,
            ),
        ) {
          RedesignStatusBar(
            cityName = state.cityName,
            hijriDateText = state.hijriDateText,
            onLocationClick = actions.onOpenLocation,
          )

          HomeHeroRing(
            state = state,
            countdownFlow = countdownFlow,
            countdownFormatter = countdownFormatter,
            modifier = if (belowRailContent != null) {
              Modifier
                .fillMaxWidth()
                .height(350.dp)
            } else {
              Modifier
                .weight(1f)
                .fillMaxWidth()
            },
          )

          HomeTimelineBar(state = state)

          Spacer(Modifier.height(RedesignDimens.sp15))

          HomeScheduleHeader(
            sectionTitle = state.todayScheduleTitle,
            hijriDateText = state.hijriDateText,
            toolsContentDescription = strings.navTools,
            settingsContentDescription = strings.settingsTitle,
            onOpenTools = actions.onOpenTools,
            onOpenSettings = actions.onOpenSettings,
          )

          Spacer(Modifier.height(RedesignDimens.sp10))

          HomePrayerRail(
            prayers = state.prayers,
            onOpenPrayerRow = actions.onOpenPrayerRow,
          )

          if (belowRailContent != null) {
            Spacer(Modifier.height(RedesignDimens.sp17))
            belowRailContent()
            Spacer(Modifier.height(RedesignDimens.sp22))
          }
        }

        RedesignBottomBar(
          activeTab = RedesignDockTab.HOME,
          onSelectTab = actions.onSelectDockTab,
        )
      }
    }
  }
}

private const val HERO_RING_TICK_MILLIS = 30_000L

internal fun heroProgressFraction(
  nowMillis: Long,
  prevMillis: Long,
  nextMillis: Long,
): Float {
  val span = nextMillis - prevMillis
  if (span <= 0L) return 0f
  val elapsed = (nowMillis - prevMillis).coerceIn(0L, span)
  return (elapsed.toFloat() / span.toFloat()).coerceIn(0f, 1f)
}

@Composable
private fun HeroProgressRingCanvas(
  fallbackProgress: Float,
  prevMillis: Long,
  nextMillis: Long,
  modifier: Modifier = Modifier,
) {
  val hasEpochBounds = prevMillis > 0L && nextMillis > prevMillis
  val rawProgress by produceState(
    initialValue = if (hasEpochBounds) {
      heroProgressFraction(System.currentTimeMillis(), prevMillis, nextMillis)
    } else {
      fallbackProgress.coerceIn(0f, 1f)
    },
    key1 = prevMillis,
    key2 = nextMillis,
    key3 = fallbackProgress,
  ) {
    if (!hasEpochBounds) {
      value = fallbackProgress.coerceIn(0f, 1f)
      return@produceState
    }
    while (true) {
      value = heroProgressFraction(System.currentTimeMillis(), prevMillis, nextMillis)
      delay(HERO_RING_TICK_MILLIS)
    }
  }
  val animatedProgress by animateFloatAsState(
    targetValue = rawProgress.coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
    label = "hero_progress_ring",
  )

  val palette = LocalRedesignPalette.current
  Canvas(modifier = modifier) {
    val dimRadius = 150.dp.toPx()
    if (palette.isDark) {
      drawCircle(
        brush = Brush.radialGradient(
          0.0f to Color(0x9905080E),
          0.52f to Color(0x8A05080E),
          0.86f to Color.Transparent,
          center = center,
          radius = dimRadius,
        ),
        radius = dimRadius,
        center = center,
      )
    }

    val ringRadius = 152.dp.toPx()
    drawCircle(
      color = palette.ringTrack,
      radius = ringRadius,
      center = center,
      style = Stroke(width = 0.7.dp.toPx()),
    )

    if (animatedProgress > 0f) {
      val arcDiameter = ringRadius * 2f
      val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
      drawArc(
        brush = Brush.linearGradient(
          colors = listOf(palette.goldText, palette.goldBase),
          start = Offset(center.x, center.y - ringRadius),
          end = Offset(center.x, center.y + ringRadius),
        ),
        startAngle = -90f,
        sweepAngle = 360f * animatedProgress,
        useCenter = false,
        topLeft = arcTopLeft,
        size = Size(arcDiameter, arcDiameter),
        style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round),
      )
    }
  }
}

@Composable
private fun HomeHeroRing(
  state: RedesignHomeUiState,
  countdownFlow: StateFlow<String>? = null,
  countdownFormatter: (String) -> String = { it },
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier.size(320.dp),
      contentAlignment = Alignment.Center,
    ) {
      HeroProgressRingCanvas(
        fallbackProgress = state.progressFraction,
        prevMillis = state.prevEntryEpochMillis,
        nextMillis = state.nextEntryEpochMillis,
        modifier = Modifier.fillMaxSize(),
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = RedesignDimens.sp28),
      ) {
        Text(
          text = state.nextAzanEyebrow,
          style = RedesignType.nextAzanEyebrow.copy(color = palette.goldDim),
          maxLines = 1,
        )
        Spacer(Modifier.height(RedesignDimens.sp2))
        Text(
          text = state.nextPrayerLabel,
          style = RedesignType.heroPrayerName.copy(
            color = palette.textPrimary,
            shadow = Shadow(
              color = palette.heroTextShadow,
              offset = Offset.Zero,
              blurRadius = 30f,
            ),
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(RedesignDimens.sp7))
        HeroCountdownText(
          fallbackText = state.remainingText,
          countdownFlow = countdownFlow,
          countdownFormatter = countdownFormatter,
        )
        Spacer(Modifier.height(RedesignDimens.sp5))
        Text(
          text = "${state.nextPrayerTime} • ${state.nextPrayerDateLine}",
          style = RedesignType.heroTimeAndDate.copy(color = palette.textMuted),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun HeroCountdownText(
  fallbackText: String,
  countdownFlow: StateFlow<String>?,
  countdownFormatter: (String) -> String,
) {
  val palette = LocalRedesignPalette.current
  val text = if (countdownFlow != null) {
    val raw by countdownFlow.collectAsStateWithLifecycle()
    countdownFormatter(raw)
  } else {
    fallbackText
  }
  Text(
    text = text,
    style = RedesignType.heroRemaining.copy(color = palette.goldBright),
    maxLines = 1,
  )
}

@Composable
private fun HomeTimelineBar(
  state: RedesignHomeUiState,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  val clampedProgress = state.progressFraction.coerceIn(0f, 1f)
  val endpointStyle = RedesignType.chip.copy(color = palette.textMuted2)

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${state.prevPrayerLabel} ${state.prevPrayerTime}",
        style = endpointStyle,
        maxLines = 1,
      )
      Text(
        text = "${state.nextPrayerLabel} ${state.nextPrayerTime}",
        style = endpointStyle,
        maxLines = 1,
      )
    }

    Spacer(Modifier.height(RedesignDimens.sp6))

    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(10.dp),
    ) {
      val cy = size.height / 2f
      val trackStroke = RedesignDimens.hairline.toPx()
      val dotRadius = 2.dp.toPx()
      val haloRadius = 4.dp.toPx()
      val dotX = if (isRtl) size.width * (1f - clampedProgress) else size.width * clampedProgress

      drawLine(
        color = palette.ringTrack,
        start = Offset(0f, cy),
        end = Offset(size.width, cy),
        strokeWidth = trackStroke,
      )

      if (clampedProgress > 0f) {
        drawLine(
          color = palette.goldBase,
          start = Offset(if (isRtl) size.width else 0f, cy),
          end = Offset(dotX, cy),
          strokeWidth = trackStroke,
        )
      }

      val clampedDotX = dotX.coerceIn(haloRadius, (size.width - haloRadius).coerceAtLeast(haloRadius))
      val dotCenter = Offset(clampedDotX, cy)
      drawCircle(
        color = palette.progressDotHalo,
        radius = haloRadius,
        center = dotCenter,
      )
      drawCircle(
        color = palette.goldBase,
        radius = dotRadius,
        center = dotCenter,
      )
    }
  }
}

@Composable
private fun HomeScheduleHeader(
  sectionTitle: String,
  hijriDateText: String,
  toolsContentDescription: String,
  settingsContentDescription: String,
  onOpenTools: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = sectionTitle,
        style = RedesignType.railSectionTitle.copy(color = palette.textMuted),
        maxLines = 1,
      )
      Spacer(Modifier.weight(1f))
      Text(
        text = hijriDateText,
        style = RedesignType.chip.copy(color = palette.textFaint),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.width(RedesignDimens.sp9))
      HomeCompactIconButton(
        icon = Icons.Outlined.Apps,
        contentDescription = toolsContentDescription,
        onClick = onOpenTools,
        modifier = Modifier.testTag("redesign_home_tools"),
      )
      Spacer(Modifier.width(RedesignDimens.sp6))
      HomeCompactIconButton(
        icon = Icons.Outlined.Settings,
        contentDescription = settingsContentDescription,
        onClick = onOpenSettings,
        modifier = Modifier.testTag("redesign_home_settings"),
      )
    }
    Spacer(Modifier.height(RedesignDimens.sp7))
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = palette.borderStrong,
    )
  }
}

@Composable
private fun HomeCompactIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Box(
    modifier = modifier
      .size(28.dp)
      .clip(RedesignShapes.iconBox)
      .background(palette.surfaceIcon)
      .border(RedesignDimens.hairline, palette.borderHairline, RedesignShapes.iconBox)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = palette.textMuted,
      modifier = Modifier.size(14.dp),
    )
  }
}

@Composable
private fun HomePrayerRail(
  prayers: List<RedesignPrayerSlot>,
  onOpenPrayerRow: (PrayerName) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    prayers.forEach { slot ->
      val itemAlpha = if (slot.isPast && !slot.isNext) 0.45f else 1f
      val timeColor = if (slot.isNext) palette.goldBright else palette.textBody
      val timeWeight = if (slot.isNext) FontWeight.Bold else RedesignType.railTime.fontWeight
      val nameColor = if (slot.isNext) palette.goldBright else palette.textMuted
      val nameWeight = if (slot.isNext) FontWeight.Bold else RedesignType.railName.fontWeight

      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RedesignShapes.iconBox)
          .clickable { onOpenPrayerRow(slot.prayer) }
          .alpha(itemAlpha)
          .padding(vertical = RedesignDimens.sp3)
          .testTag("redesign_prayer_slot_${slot.prayer.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = slot.formattedTime,
          style = RedesignType.railTime.copy(
            fontSize = androidx.compose.ui.unit.TextUnit(11.5f, androidx.compose.ui.unit.TextUnitType.Sp),
            color = timeColor,
            fontWeight = timeWeight,
          ),
          maxLines = 1,
        )
        Spacer(Modifier.height(RedesignDimens.sp3))
        Text(
          text = slot.labelAr,
          style = RedesignType.railName.copy(color = nameColor, fontWeight = nameWeight),
          maxLines = 1,
        )
        if (slot.isNext) {
          Spacer(Modifier.height(RedesignDimens.sp10))
          Box(
            modifier = Modifier
              .width(RedesignDimens.sp11)
              .height(RedesignDimens.hairline)
              .background(palette.goldBright),
          )
        }
      }
    }
  }
}
