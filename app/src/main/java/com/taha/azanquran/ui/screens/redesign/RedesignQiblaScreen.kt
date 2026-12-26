package com.taha.azanquran.ui.screens.redesign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignPillChip
import com.taha.azanquran.ui.components.RedesignScreenHeader
import com.taha.azanquran.ui.components.RedesignSkyBackdrop
import com.taha.azanquran.ui.components.RedesignStatusBar
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val FULL_CIRCLE_DEGREES = 360f
private const val TICK_COUNT = 72
private const val TICK_STEP_DEGREES = 5f
private const val CARDINAL_TICK_MOD = 18
private const val INTERCARDINAL_TICK_MOD = 9

@Immutable
data class RedesignQiblaUiState(
  val cityName: String,
  val hijriDateText: String,
  val currentPrayer: PrayerName?,
  val qiblaBearingDeg: Float,
  val deviceAzimuthDeg: Float,
  val distanceKmFormatted: String,
  val isAligned: Boolean,
  val directionLabelAr: String,
  val coordinatesText: String,
)

@Composable
fun RedesignQiblaScreen(
  state: RedesignQiblaUiState,
  onRefreshLocation: () -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val period = SkyPeriod.fromCurrentPrayer(state.currentPrayer)
  val relativeBearing = state.qiblaBearingDeg - state.deviceAzimuthDeg
  val bearingDegrees = state.qiblaBearingDeg.toInt()
  val alignmentLabel = if (state.isAligned) "الاتجاه مضبوط" else "أدر الهاتف نحو المؤشر"

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(RedesignColors.backgroundBrush),
    ) {
      RedesignSkyBackdrop(period = period, isCompact = true)

      Column(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
              horizontal = RedesignDimens.screenPadHorizontal,
              vertical = RedesignDimens.screenPadTop,
            ),
        ) {
          RedesignStatusBar(
            cityName = state.cityName,
            hijriDateText = state.hijriDateText,
            onLocationClick = onRefreshLocation,
          )
          Spacer(Modifier.height(RedesignDimens.headerTopGap))
          RedesignScreenHeader(
            title = "القبلة",
            subtitle = "اتجاه الكعبة من موقعك الحالي",
          )

          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            QiblaCompassDial(relativeBearing = relativeBearing)
            Text(
              text = "$bearingDegrees°",
              style = RedesignType.qiblaDegree,
            )
            Text(
              text = state.directionLabelAr,
              style = RedesignType.qiblaDirection,
            )
            Spacer(Modifier.height(RedesignDimens.sp10))
            Row(
              horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp6),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RedesignPillChip(text = "المسافة إلى الكعبة ${state.distanceKmFormatted} كم")
              RedesignPillChip(text = alignmentLabel)
            }
            Spacer(Modifier.height(RedesignDimens.sp7))
            Text(
              text = "حرّك الهاتف على شكل رقم 8 لمعايرة البوصلة",
              style = RedesignType.rowTrailing.copy(color = RedesignColors.textFaint),
              maxLines = 1,
            )
          }

          DockedLocationBar(
            cityName = state.cityName,
            coordinatesText = state.coordinatesText,
            onRefreshLocation = onRefreshLocation,
          )
        }

        RedesignBottomBar(
          activeTab = RedesignDockTab.QIBLA,
          onSelectTab = onSelectDockTab,
        )
      }
    }
  }
}

@Composable
private fun QiblaCompassDial(
  relativeBearing: Float,
  modifier: Modifier = Modifier,
) {
  val labelStyle = RedesignType.chip.copy(color = RedesignColors.textMuted)

  Box(
    modifier = modifier.size(312.dp),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      drawCompassRingsAndGlow(center = center)
      drawCompassTicks(center = center)
      drawGoldBearingArc(center = center, relativeBearing = relativeBearing)
      drawKaabaPointer(center = center, relativeBearing = relativeBearing)
      drawCenterHub(center = center)
    }

    Text(
      text = "شمال",
      style = labelStyle,
      modifier = Modifier.align(Alignment.TopCenter),
    )
    Text(
      text = "جنوب",
      style = labelStyle,
      modifier = Modifier.align(Alignment.BottomCenter),
    )
    Text(
      text = "شرق",
      style = labelStyle,
      modifier = Modifier
        .align(AbsoluteAlignment.CenterRight)
        .absoluteOffset(x = 14.dp),
    )
    Text(
      text = "غرب",
      style = labelStyle,
      modifier = Modifier.align(AbsoluteAlignment.CenterLeft),
    )
  }
}

private fun DrawScope.drawCompassRingsAndGlow(center: Offset) {
  val glowRadius = 140.dp.toPx()
  drawCircle(
    brush = Brush.radialGradient(
      0f to RedesignColors.qiblaReadoutGlow,
      1f to Color.Transparent,
      center = center,
      radius = glowRadius,
    ),
    radius = glowRadius,
    center = center,
    alpha = 0.55f,
  )

  drawCircle(
    color = RedesignColors.ringTrack,
    radius = 131.dp.toPx(),
    center = center,
    style = Stroke(width = RedesignDimens.hairline.toPx()),
  )
  drawCircle(
    color = RedesignColors.ringTrack.copy(alpha = 0.06f),
    radius = 114.dp.toPx(),
    center = center,
    style = Stroke(width = RedesignDimens.hairline.toPx()),
  )
}

private fun DrawScope.drawCompassTicks(center: Offset) {
  val outerRadius = 131.dp.toPx()
  val cardinalColor = RedesignColors.ringTrack.copy(alpha = 0.35f)
  val intercardinalColor = RedesignColors.ringTrack.copy(alpha = 0.22f)
  val minorColor = RedesignColors.ringTrack.copy(alpha = 0.13f)

  for (i in 0 until TICK_COUNT) {
    val rad = (i * TICK_STEP_DEGREES - 90f) * (PI / 180.0)
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()

    val (tickLenDp, strokeDp, tickColor) = when {
      i % CARDINAL_TICK_MOD == 0 -> Triple(10.dp, 1.dp, cardinalColor)
      i % INTERCARDINAL_TICK_MOD == 0 -> Triple(7.dp, 0.7.dp, intercardinalColor)
      else -> Triple(4.dp, 0.5.dp, minorColor)
    }

    val innerRadius = outerRadius - tickLenDp.toPx()
    drawLine(
      color = tickColor,
      start = Offset(center.x + innerRadius * cosA, center.y + innerRadius * sinA),
      end = Offset(center.x + outerRadius * cosA, center.y + outerRadius * sinA),
      strokeWidth = strokeDp.toPx(),
    )
  }
}

private fun DrawScope.drawGoldBearingArc(
  center: Offset,
  relativeBearing: Float,
) {
  val sweep = ((relativeBearing % FULL_CIRCLE_DEGREES) + FULL_CIRCLE_DEGREES) % FULL_CIRCLE_DEGREES
  if (sweep <= 0.5f) return

  val arcRadius = 142.dp.toPx()
  val arcDiameter = arcRadius * 2f
  val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
  val sweepFraction = (sweep / FULL_CIRCLE_DEGREES).coerceIn(0.01f, 1f)
  val arcBrush = Brush.sweepGradient(
    0f to RedesignColors.goldText.copy(alpha = 0.35f),
    sweepFraction to RedesignColors.goldBase,
    1f to RedesignColors.goldBase,
    center = center,
  )

  rotate(degrees = -90f, pivot = center) {
    drawArc(
      brush = arcBrush,
      startAngle = 0f,
      sweepAngle = sweep,
      useCenter = false,
      topLeft = topLeft,
      size = Size(arcDiameter, arcDiameter),
      style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

private fun DrawScope.drawKaabaPointer(
  center: Offset,
  relativeBearing: Float,
) {
  val pointerLength = 98.dp.toPx()
  val boxSize = 26.dp.toPx()
  val halfBox = boxSize / 2f
  val cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
  val boxTopLeft = Offset(center.x - halfBox, center.y - pointerLength - halfBox)

  rotate(degrees = relativeBearing, pivot = center) {
    drawLine(
      color = RedesignColors.goldBright.copy(alpha = 0.55f),
      start = center,
      end = Offset(center.x, center.y - pointerLength),
      strokeWidth = 1.5.dp.toPx(),
    )
    drawRoundRect(
      color = RedesignColors.bgBase,
      topLeft = boxTopLeft,
      size = Size(boxSize, boxSize),
      cornerRadius = cornerRadius,
    )
    drawRoundRect(
      color = RedesignColors.surfaceIcon,
      topLeft = boxTopLeft,
      size = Size(boxSize, boxSize),
      cornerRadius = cornerRadius,
    )
    drawRect(
      color = RedesignColors.goldBase,
      topLeft = Offset(boxTopLeft.x + 1.dp.toPx(), boxTopLeft.y + 6.dp.toPx()),
      size = Size(boxSize - 2.dp.toPx(), 4.dp.toPx()),
    )
    drawRoundRect(
      color = RedesignColors.goldSoft,
      topLeft = boxTopLeft,
      size = Size(boxSize, boxSize),
      cornerRadius = cornerRadius,
      style = Stroke(width = RedesignDimens.hairline.toPx()),
    )
  }
}

private fun DrawScope.drawCenterHub(center: Offset) {
  val hubRadius = 15.dp.toPx()
  drawCircle(
    color = RedesignColors.bgBase,
    radius = hubRadius,
    center = center,
  )
  drawCircle(
    color = RedesignColors.goldBase.copy(alpha = 0.35f),
    radius = hubRadius,
    center = center,
    style = Stroke(width = RedesignDimens.hairline.toPx()),
  )
  drawCircle(
    color = RedesignColors.goldBright,
    radius = 1.75.dp.toPx(),
    center = center,
  )
}

@Composable
private fun DockedLocationBar(
  cityName: String,
  coordinatesText: String,
  onRefreshLocation: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = RedesignColors.borderStrong,
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = RedesignDimens.sp10),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Outlined.LocationOn,
          contentDescription = null,
          tint = RedesignColors.textMuted,
          modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(RedesignDimens.sp6))
        Column {
          Text(
            text = cityName,
            style = RedesignType.bottomLocationTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = coordinatesText,
              style = RedesignType.rowTrailing.copy(color = RedesignColors.textMuted),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      Spacer(Modifier.width(RedesignDimens.sp10))
      Text(
        text = "تحديث الموقع",
        style = RedesignType.bottomLocationTitle.copy(color = RedesignColors.goldBase),
        maxLines = 1,
        modifier = Modifier
          .clickable(onClick = onRefreshLocation)
          .padding(vertical = RedesignDimens.sp4),
      )
    }
  }
}
