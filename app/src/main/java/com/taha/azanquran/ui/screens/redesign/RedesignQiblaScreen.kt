package com.taha.azanquran.ui.screens.redesign

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.localization.EnhancementCopy
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.components.ArQiblaCameraOverlay
import com.taha.azanquran.ui.components.PermissionRationaleDialog
import com.taha.azanquran.ui.components.PermissionRationaleType
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignPillChip
import com.taha.azanquran.ui.components.RedesignScreenHeader
import com.taha.azanquran.ui.components.RedesignSkyBackdrop
import com.taha.azanquran.ui.components.RedesignStatusBar
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.screens.QiblaKaabaMapCard
import com.taha.azanquran.ui.theme.LocalRedesignPalette
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignModalTheme
import com.taha.azanquran.ui.theme.RedesignPalette
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val FULL_CIRCLE_DEGREES = 360f
private const val TICK_COUNT = 72
private const val TICK_STEP_DEGREES = 5f
private const val CARDINAL_TICK_MOD = 18
private const val INTERCARDINAL_TICK_MOD = 9

enum class RedesignQiblaMode { COMPASS_2D, CAMERA_AR, MAP }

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
  val hasSensor: Boolean = true,
  val needsCalibration: Boolean = false,
  val latitude: Double = 30.0444,
  val longitude: Double = 31.2357,
  val distanceKmInt: Int = 0,
  val language: AppLanguage = AppLanguage.AR,
)

@Composable
fun RedesignQiblaScreen(
  state: RedesignQiblaUiState,
  onRefreshLocation: () -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val strings = remember(state.language) { stringsFor(state.language) }
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptic = LocalHapticFeedback.current
  val isRtl = state.language.isRtl
  val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val copy = remember(state.language) { EnhancementCopy.forLanguage(state.language) }
  val period = SkyPeriod.fromCurrentPrayer(state.currentPrayer)
  val relativeBearing = state.qiblaBearingDeg - state.deviceAzimuthDeg
  val bearingDegrees = state.qiblaBearingDeg.toInt()

  var mode by rememberSaveable { mutableStateOf(RedesignQiblaMode.COMPASS_2D) }
  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var showCameraRationale by remember { mutableStateOf(false) }
  var wasAligned by remember { mutableStateOf(false) }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasCameraPermission =
          ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val cameraLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  LaunchedEffect(state.isAligned, state.hasSensor) {
    if (state.hasSensor && state.isAligned && !wasAligned) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    wasAligned = state.hasSensor && state.isAligned
  }

  if (showCameraRationale) {
    RedesignModalTheme(enabled = true) {
      PermissionRationaleDialog(
        type = PermissionRationaleType.CAMERA_AR,
        language = state.language,
        onConfirm = {
          showCameraRationale = false
          cameraLauncher.launch(Manifest.permission.CAMERA)
        },
        onDismiss = { showCameraRationale = false },
      )
    }
  }

  val alignmentLabel = when {
    !state.hasSensor -> if (isRtl) "لا يوجد مستشعر بوصلة" else "No compass sensor"
    state.isAligned -> if (isRtl) "الاتجاه مضبوط" else "Aligned with Qibla"
    else -> if (isRtl) "أدر الهاتف نحو المؤشر" else "Rotate toward the marker"
  }

  CompositionLocalProvider(
    LocalLayoutDirection provides layoutDir,
    LocalAppStrings provides strings,
  ) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(palette.backgroundBrush),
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
            title = strings.navQibla,
            subtitle = if (isRtl) "اتجاه الكعبة من موقعك الحالي" else "Direction to the Kaaba from your location",
          )
          Spacer(Modifier.height(RedesignDimens.sp10))

          // 3-mode switcher: 2D Compass / AR Camera / Map
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp6, Alignment.CenterHorizontally),
          ) {
            QiblaModePill(
              icon = Icons.Outlined.Explore,
              label = copy.mode2dCompass,
              selected = mode == RedesignQiblaMode.COMPASS_2D,
              onClick = { mode = RedesignQiblaMode.COMPASS_2D },
              modifier = Modifier.testTag("redesign_qibla_mode_2d"),
            )
            QiblaModePill(
              icon = Icons.Outlined.CameraAlt,
              label = copy.modeCameraAr,
              selected = mode == RedesignQiblaMode.CAMERA_AR,
              onClick = {
                mode = RedesignQiblaMode.CAMERA_AR
                if (!hasCameraPermission) showCameraRationale = true
              },
              modifier = Modifier.testTag("redesign_qibla_mode_ar"),
            )
            QiblaModePill(
              icon = Icons.Outlined.Map,
              label = strings.qiblaMapModeLabel,
              selected = mode == RedesignQiblaMode.MAP,
              onClick = { mode = RedesignQiblaMode.MAP },
              modifier = Modifier.testTag("redesign_qibla_mode_map"),
            )
          }

          Spacer(Modifier.height(RedesignDimens.sp10))

          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            when (mode) {
              RedesignQiblaMode.COMPASS_2D -> {
                QiblaCompassDial(
                  relativeBearing = relativeBearing,
                  deviceAzimuthDeg = if (state.hasSensor) state.deviceAzimuthDeg else 0f,
                  isRtl = isRtl,
                  palette = palette,
                )
              }
              RedesignQiblaMode.CAMERA_AR -> {
                if (hasCameraPermission) {
                  ArQiblaCameraOverlay(
                    azimuthDegrees = if (state.hasSensor) state.deviceAzimuthDeg else state.qiblaBearingDeg,
                    qiblaBearingDegrees = state.qiblaBearingDeg.toDouble(),
                    hasSensor = state.hasSensor,
                    copy = copy,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(310.dp)
                      .clip(RoundedCornerShape(16.dp))
                      .testTag("redesign_qibla_ar_overlay"),
                  )
                } else {
                  RedesignModalTheme(enabled = true) {
                    Card(
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redesign_qibla_camera_permission_card"),
                      shape = RoundedCornerShape(16.dp),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                      border = BorderStroke(RedesignDimens.hairline, palette.borderStrong),
                    ) {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Outlined.CameraAlt,
                          contentDescription = copy.cameraPermissionTitle,
                          tint = palette.goldBright,
                          modifier = Modifier.size(34.dp),
                        )
                        Text(
                          text = copy.cameraPermissionTitle,
                          style = RedesignType.rowTitle.copy(color = palette.textPrimary),
                          textAlign = TextAlign.Center,
                        )
                        Text(
                          text = copy.cameraPermissionRationale,
                          style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
                          textAlign = TextAlign.Center,
                        )
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          OutlinedButton(
                            onClick = { mode = RedesignQiblaMode.COMPASS_2D },
                            modifier = Modifier
                              .weight(1f)
                              .minimumInteractiveComponentSize(),
                          ) {
                            Text(copy.use2dCompassFallback, maxLines = 1)
                          }
                          Button(
                            onClick = { showCameraRationale = true },
                            modifier = Modifier
                              .weight(1f)
                              .minimumInteractiveComponentSize(),
                          ) {
                            Text(copy.grantCameraPermission, maxLines = 1)
                          }
                        }
                      }
                    }
                  }
                }
              }
              RedesignQiblaMode.MAP -> {
                RedesignModalTheme(enabled = true) {
                  QiblaKaabaMapCard(
                    latitude = state.latitude,
                    longitude = state.longitude,
                    qiblaBearing = state.qiblaBearingDeg.toDouble(),
                    distanceKm = state.distanceKmInt,
                    strings = strings,
                  )
                }
              }
            }

            Spacer(Modifier.height(RedesignDimens.sp15))
            Text(
              text = "$bearingDegrees°",
              style = RedesignType.qiblaDegree.copy(color = palette.goldReadout),
            )
            Spacer(Modifier.height(RedesignDimens.sp4))
            Text(
              text = state.directionLabelAr,
              style = RedesignType.qiblaDirection.copy(color = palette.goldSoft),
            )
            Spacer(Modifier.height(RedesignDimens.sp10))
            Row(
              horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp6),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RedesignPillChip(
                text = if (isRtl) {
                  "المسافة إلى الكعبة ${state.distanceKmFormatted} كم"
                } else {
                  "Distance ${state.distanceKmFormatted} km"
                },
              )
              RedesignPillChip(
                text = alignmentLabel,
                selected = state.hasSensor && state.isAligned,
              )
            }
            if (state.needsCalibration && state.hasSensor) {
              Spacer(Modifier.height(RedesignDimens.sp7))
              Text(
                text = if (isRtl) {
                  "حرّك الهاتف على شكل رقم 8 لمعايرة البوصلة"
                } else {
                  "Move your phone in a figure-8 to calibrate"
                },
                style = RedesignType.rowTrailing.copy(color = palette.goldSoft),
                maxLines = 1,
              )
            }
          }

          DockedLocationBar(
            cityName = state.cityName,
            coordinatesText = state.coordinatesText,
            refreshLabel = if (isRtl) "تحديث الموقع" else "Refresh GPS",
            palette = palette,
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
private fun QiblaModePill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val borderColor = if (selected) palette.goldBright else palette.borderChip
  val bgColor = if (selected) palette.surahBadgeBg else palette.surfaceCard
  val fgColor = if (selected) palette.goldBright else palette.textDock
  Row(
    modifier = modifier
      .clip(RedesignShapes.pill)
      .background(bgColor)
      .border(RedesignDimens.hairline, borderColor, RedesignShapes.pill)
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(13.dp))
    Text(
      text = label,
      style = RedesignType.chip.copy(
        color = fgColor,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
      ),
      maxLines = 1,
    )
  }
}

@Composable
private fun QiblaCompassDial(
  relativeBearing: Float,
  deviceAzimuthDeg: Float,
  isRtl: Boolean,
  palette: RedesignPalette,
  modifier: Modifier = Modifier,
) {
  val labelStyle = RedesignType.chip.copy(color = palette.textMuted)
  val labels = remember(isRtl) {
    if (isRtl) listOf("شمال" to 0f, "شرق" to 90f, "جنوب" to 180f, "غرب" to 270f)
    else listOf("N" to 0f, "E" to 90f, "S" to 180f, "W" to 270f)
  }

  Box(
    modifier = modifier.size(292.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      drawCompassRingsAndGlow(center = center, palette = palette)
      drawCompassTicks(center = center, palette = palette)
      drawGoldBearingArc(center = center, relativeBearing = relativeBearing, palette = palette)
      drawKaabaPointer(center = center, relativeBearing = relativeBearing, palette = palette)
      drawCenterHub(center = center, palette = palette)
    }

    // Rotate cardinal labels around the dial so North/East/South/West track the real compass azimuth.
    labels.forEach { (text, baseDeg) ->
      val rad = ((baseDeg - deviceAzimuthDeg - 90f) * PI / 180.0)
      val radiusDp = 132f
      val dx = (radiusDp * cos(rad)).toFloat().dp
      val dy = (radiusDp * sin(rad)).toFloat().dp
      Text(
        text = text,
        style = labelStyle,
        maxLines = 1,
        modifier = Modifier.absoluteOffset(x = dx, y = dy),
      )
    }
  }
}

private fun DrawScope.drawCompassRingsAndGlow(center: Offset, palette: RedesignPalette) {
  val glowRadius = 128.dp.toPx()
  drawCircle(
    brush = Brush.radialGradient(
      0f to palette.qiblaReadoutGlow,
      1f to Color.Transparent,
      center = center,
      radius = glowRadius,
    ),
    radius = glowRadius,
    center = center,
    alpha = 0.55f,
  )

  drawCircle(
    color = palette.ringTrack,
    radius = 114.dp.toPx(),
    center = center,
    style = Stroke(width = RedesignDimens.hairline.toPx()),
  )
  drawCircle(
    color = palette.ringTrack.copy(alpha = 0.06f),
    radius = 98.dp.toPx(),
    center = center,
    style = Stroke(width = RedesignDimens.hairline.toPx()),
  )
}

private fun DrawScope.drawCompassTicks(center: Offset, palette: RedesignPalette) {
  val outerRadius = 114.dp.toPx()
  val cardinalColor = palette.textMuted.copy(alpha = 0.45f)
  val intercardinalColor = palette.textMuted.copy(alpha = 0.28f)
  val minorColor = palette.textMuted.copy(alpha = 0.16f)

  for (i in 0 until TICK_COUNT) {
    val rad = (i * TICK_STEP_DEGREES - 90f) * (PI / 180.0)
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()

    val (tickLenDp, strokeDp, tickColor) = when {
      i % CARDINAL_TICK_MOD == 0 -> Triple(9.dp, 1.dp, cardinalColor)
      i % INTERCARDINAL_TICK_MOD == 0 -> Triple(6.dp, 0.7.dp, intercardinalColor)
      else -> Triple(3.5.dp, 0.5.dp, minorColor)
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
  palette: RedesignPalette,
) {
  val sweep = ((relativeBearing % FULL_CIRCLE_DEGREES) + FULL_CIRCLE_DEGREES) % FULL_CIRCLE_DEGREES
  if (sweep <= 0.5f) return

  val arcRadius = 122.dp.toPx()
  val arcDiameter = arcRadius * 2f
  val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
  val sweepFraction = (sweep / FULL_CIRCLE_DEGREES).coerceIn(0.01f, 1f)
  val arcBrush = Brush.sweepGradient(
    0f to palette.goldText.copy(alpha = 0.35f),
    sweepFraction to palette.goldBase,
    1f to palette.goldBase,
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
      style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

private fun DrawScope.drawKaabaPointer(
  center: Offset,
  relativeBearing: Float,
  palette: RedesignPalette,
) {
  val pointerLength = 84.dp.toPx()
  val boxSize = 24.dp.toPx()
  val halfBox = boxSize / 2f
  val cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
  val boxTopLeft = Offset(center.x - halfBox, center.y - pointerLength - halfBox)

  rotate(degrees = relativeBearing, pivot = center) {
    drawLine(
      color = palette.goldBright.copy(alpha = 0.65f),
      start = center,
      end = Offset(center.x, center.y - pointerLength),
      strokeWidth = 1.5.dp.toPx(),
    )
    drawRoundRect(
      color = palette.bgBase,
      topLeft = boxTopLeft,
      size = Size(boxSize, boxSize),
      cornerRadius = cornerRadius,
    )
    drawRoundRect(
      color = palette.surfaceIcon,
      topLeft = boxTopLeft,
      size = Size(boxSize, boxSize),
      cornerRadius = cornerRadius,
    )
    drawRect(
      color = palette.goldBase,
      topLeft = Offset(boxTopLeft.x + 1.dp.toPx(), boxTopLeft.y + 6.dp.toPx()),
      size = Size(boxSize - 2.dp.toPx(), 4.dp.toPx()),
    )
    drawRoundRect(
      color = palette.goldSoft,
      topLeft = boxTopLeft,
      size = Size(boxSize, boxSize),
      cornerRadius = cornerRadius,
      style = Stroke(width = RedesignDimens.hairline.toPx()),
    )
  }
}

private fun DrawScope.drawCenterHub(center: Offset, palette: RedesignPalette) {
  val hubRadius = 13.dp.toPx()
  drawCircle(color = palette.bgBase, radius = hubRadius, center = center)
  drawCircle(
    color = palette.goldBase.copy(alpha = 0.35f),
    radius = hubRadius,
    center = center,
    style = Stroke(width = RedesignDimens.hairline.toPx()),
  )
  drawCircle(color = palette.goldBright, radius = 2.dp.toPx(), center = center)
}

@Composable
private fun DockedLocationBar(
  cityName: String,
  coordinatesText: String,
  refreshLabel: String,
  palette: RedesignPalette,
  onRefreshLocation: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = palette.borderStrong,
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
          tint = palette.textMuted,
          modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(RedesignDimens.sp6))
        Column {
          Text(
            text = cityName,
            style = RedesignType.bottomLocationTitle.copy(color = palette.textBody),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = coordinatesText,
              style = RedesignType.rowTrailing.copy(color = palette.textMuted),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      Spacer(Modifier.width(RedesignDimens.sp10))
      Text(
        text = refreshLabel,
        style = RedesignType.bottomLocationTitle.copy(color = palette.goldBase),
        maxLines = 1,
        modifier = Modifier
          .clickable(onClick = onRefreshLocation)
          .padding(vertical = RedesignDimens.sp4),
      )
    }
  }
}
