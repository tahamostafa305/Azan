package com.taha.azanquran.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.sensors.CompassReading
import com.taha.azanquran.sensors.QiblaCompassManager
import androidx.compose.foundation.BorderStroke
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Self-contained Jetpack Compose Qibla compass driven by device magnetometer and accelerometer
 * sensors, rendered with the ornate metallic champagne-gold 8-point compass rose star on a
 * luminous celestial navy dial.
 */
@Composable
fun QiblaCompass(
  userLatitude: Double,
  userLongitude: Double,
  modifier: Modifier = Modifier,
  qiblaBearingDegrees: Double = PrayerTimesCalculator.qiblaBearing(userLatitude, userLongitude),
  externalCompassReading: CompassReading? = null,
  alignmentToleranceDegrees: Float = 4f,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val haptic = LocalHapticFeedback.current
  val palette = LocalTahaPaletteColors.current

  val sensorReading by produceState(
    initialValue = CompassReading(),
    key1 = userLatitude,
    key2 = userLongitude,
    key3 = externalCompassReading == null,
  ) {
    if (externalCompassReading != null) {
      value = externalCompassReading
    } else {
      QiblaCompassManager(context)
        .observeCompass(latitude = userLatitude, longitude = userLongitude)
        .collect { value = it }
    }
  }

  val reading = externalCompassReading ?: sensorReading
  val targetQibla = qiblaBearingDegrees.toFloat()
  val rawAzimuth = if (reading.hasSensor) reading.azimuthDegrees else 0f

  // Shortest-path unwrapped angle so crossing 359° <-> 0° never spins backwards
  val animatedAzimuth = remember { Animatable(rawAzimuth) }
  LaunchedEffect(rawAzimuth) {
    val current = animatedAzimuth.value
    val wrappedCurrent = ((current % 360f) + 360f) % 360f
    val shortestDelta = ((rawAzimuth - wrappedCurrent + 540f) % 360f) - 180f
    animatedAzimuth.animateTo(
      targetValue = current + shortestDelta,
      animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
    )
  }

  val qiblaDelta = ((targetQibla - rawAzimuth + 540f) % 360f) - 180f
  val isAligned = reading.hasSensor && abs(qiblaDelta) <= alignmentToleranceDegrees

  var wasAligned by remember { mutableStateOf(false) }
  LaunchedEffect(isAligned) {
    if (isAligned && !wasAligned) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    wasAligned = isAligned
  }

  val goldLight = Color(0xFFFCD34D)
  val goldMid = Color(0xFFF59E0B)
  val goldDark = Color(0xFFB45309)
  val dialGlowColor by animateColorAsState(
    targetValue = if (isAligned) goldLight else goldMid,
    label = "qiblaDialGlow",
  )

  val outerRingBrush = remember(goldDark, goldMid, goldLight) {
    Brush.sweepGradient(
      colors = listOf(goldDark, goldMid, goldLight, goldMid, goldDark, goldLight, goldDark),
    )
  }
  val topNotchPath = remember { Path() }
  val leftHalfPath = remember { Path() }
  val rightHalfPath = remember { Path() }
  val cardinalTextPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      typeface = Typeface.DEFAULT_BOLD
    }
  }
  val cardinals = remember { listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W") }
  val minorAngles = remember { floatArrayOf(45f, 135f, 225f, 315f) }
  val majorAngles = remember { floatArrayOf(0f, 90f, 180f, 270f) }
  val radialBrushCache = remember {
    object {
      var cachedSize: Size = Size.Unspecified
      var cachedAligned: Boolean = false
      var topFlareBrush: Brush? = null
      var innerDialBrush: Brush? = null
    }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = if (isAligned) Color(0x3DF59E0B) else Color(0xCC141414),
      border = BorderStroke(
        width = 1.dp,
        color = if (isAligned) goldLight.copy(alpha = 0.92f) else Color(0xFF3D2E18),
      ),
      modifier = Modifier.testTag("qibla_status_pill"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (isAligned) Icons.Default.CheckCircle else Icons.Default.Explore,
          contentDescription = null,
          tint = if (isAligned) goldLight else goldMid,
          modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = when {
            !reading.hasSensor -> strings.noMagnetometer
            isAligned -> strings.qiblaFacingAligned
            else -> "${strings.qiblaRotateDevice} (${abs(qiblaDelta).roundToInt()}°)"
          },
          style = MaterialTheme.typography.labelLarge,
          color = if (isAligned) goldLight else Color(0xFFFAF7F2),
        )
      }
    }

    Spacer(Modifier.height(18.dp))

    Box(
      modifier = Modifier
        .fillMaxWidth(0.86f)
        .aspectRatio(1f)
        .semantics {
          contentDescription = "${strings.qiblaDirection}: ${targetQibla.roundToInt()}°"
        }
        .testTag("qibla_compass_dial"),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        // Deferred state read inside draw phase avoids per-frame recomposition
        val azimuth = animatedAzimuth.value
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        if (radialBrushCache.cachedSize != size || radialBrushCache.cachedAligned != isAligned) {
          radialBrushCache.cachedSize = size
          radialBrushCache.cachedAligned = isAligned
          radialBrushCache.topFlareBrush = Brush.radialGradient(
            colors = listOf(
              goldLight.copy(alpha = if (isAligned) 0.50f else 0.22f),
              Color.Transparent,
            ),
            center = Offset(center.x, center.y - radius * 0.90f),
            radius = radius * 0.35f,
          )
          radialBrushCache.innerDialBrush = Brush.radialGradient(
            colors = listOf(
              Color(0xFF261708),
              Color(0xFF14110E),
              Color(0xFF070707),
            ),
            center = center,
            radius = radius * 0.74f,
          )
        }

        // Subtle golden top alignment flare matching Screen 4
        radialBrushCache.topFlareBrush?.let { flareBrush ->
          drawCircle(
            brush = flareBrush,
            radius = radius * 0.35f,
            center = Offset(center.x, center.y - radius * 0.90f),
          )
        }

        // Outer metallic glowing amber ring + OLED obsidian bezel
        drawCircle(
          color = Color(0xFF0A0908),
          radius = radius * 0.94f,
          center = center,
        )
        drawCircle(
          brush = outerRingBrush,
          radius = radius * 0.94f,
          center = center,
          style = Stroke(width = if (isAligned) 6.5f else 4.2f),
        )
        drawCircle(
          color = goldMid.copy(alpha = 0.55f),
          radius = radius * 0.87f,
          center = center,
          style = Stroke(width = 1.5f),
        )

        // Inner obsidian charcoal glass dial with subtle warm amber core glow
        radialBrushCache.innerDialBrush?.let { dialBrush ->
          drawCircle(
            brush = dialBrush,
            radius = radius * 0.74f,
            center = center,
          )
        }
        drawCircle(
          color = goldMid.copy(alpha = 0.72f),
          radius = radius * 0.74f,
          center = center,
          style = Stroke(width = 2.0f),
        )
        drawCircle(
          color = goldLight.copy(alpha = 0.22f),
          radius = radius * 0.52f,
          center = center,
          style = Stroke(width = 1.2f),
        )

        // Fixed top alignment golden pointer triangle
        topNotchPath.reset()
        topNotchPath.moveTo(center.x, center.y - radius * 0.99f)
        topNotchPath.lineTo(center.x - 9f, center.y - radius * 0.91f)
        topNotchPath.lineTo(center.x + 9f, center.y - radius * 0.91f)
        topNotchPath.close()
        drawPath(path = topNotchPath, color = dialGlowColor)

        // Rotating degree ticks + N/E/S/W cardinal letters (rotates by -azimuth)
        rotate(degrees = -azimuth, pivot = center) {
          for (deg in 0 until 360 step 5) {
            val isMajor = deg % 90 == 0
            val isMid = deg % 30 == 0
            val len = when {
              isMajor -> radius * 0.085f
              isMid -> radius * 0.06f
              else -> radius * 0.036f
            }
            val rad = Math.toRadians(deg.toDouble() - 90.0)
            val outerR = radius * 0.855f
            val outer = Offset(
              center.x + outerR * cos(rad).toFloat(),
              center.y + outerR * sin(rad).toFloat(),
            )
            val inner = Offset(
              center.x + (outerR - len) * cos(rad).toFloat(),
              center.y + (outerR - len) * sin(rad).toFloat(),
            )
            drawLine(
              color = if (isMajor) goldLight else goldMid.copy(alpha = if (isMid) 0.85f else 0.50f),
              start = inner,
              end = outer,
              strokeWidth = if (isMajor) 3.4f else if (isMid) 2.2f else 1.2f,
              cap = StrokeCap.Round,
            )
          }

          cardinalTextPaint.textSize = radius * 0.115f
          cardinals.forEach { (deg, label) ->
            val rad = Math.toRadians(deg.toDouble() - 90.0)
            val labelR = radius * 0.635f
            val tx = center.x + labelR * cos(rad).toFloat()
            val ty = center.y + labelR * sin(rad).toFloat() + cardinalTextPaint.textSize * 0.35f
            cardinalTextPaint.color = if (deg == 0) goldLight.toArgb() else Color(0xFFEBD6A4).toArgb()
            drawContext.canvas.nativeCanvas.drawText(label, tx, ty, cardinalTextPaint)
          }
        }

        // Rotating ornate 8-point metallic brushed-gold compass rose star pointing toward Qibla
        rotate(degrees = targetQibla - azimuth, pivot = center) {
          val minorTip = radius * 0.38f
          val minorBase = radius * 0.115f
          for (angleDeg in minorAngles) {
            rotate(degrees = angleDeg, pivot = center) {
              leftHalfPath.reset()
              leftHalfPath.moveTo(center.x, center.y - minorTip)
              leftHalfPath.lineTo(center.x - minorBase, center.y)
              leftHalfPath.lineTo(center.x, center.y)
              leftHalfPath.close()

              rightHalfPath.reset()
              rightHalfPath.moveTo(center.x, center.y - minorTip)
              rightHalfPath.lineTo(center.x + minorBase, center.y)
              rightHalfPath.lineTo(center.x, center.y)
              rightHalfPath.close()

              drawPath(leftHalfPath, color = goldMid.copy(alpha = 0.92f))
              drawPath(rightHalfPath, color = goldDark.copy(alpha = 0.92f))
            }
          }

          val majorTip = radius * 0.56f
          val majorBase = radius * 0.135f
          for (angleDeg in majorAngles) {
            val rayTip = if (angleDeg == 0f) radius * 0.66f else majorTip
            rotate(degrees = angleDeg, pivot = center) {
              leftHalfPath.reset()
              leftHalfPath.moveTo(center.x, center.y - rayTip)
              leftHalfPath.lineTo(center.x - majorBase, center.y)
              leftHalfPath.lineTo(center.x, center.y)
              leftHalfPath.close()

              rightHalfPath.reset()
              rightHalfPath.moveTo(center.x, center.y - rayTip)
              rightHalfPath.lineTo(center.x + majorBase, center.y)
              rightHalfPath.lineTo(center.x, center.y)
              rightHalfPath.close()

              drawPath(leftHalfPath, color = if (angleDeg == 0f) goldLight else Color(0xFFEBD199))
              drawPath(rightHalfPath, color = if (angleDeg == 0f) goldMid else goldDark)
            }
          }

          // Subtle Kaaba marker perched at Qibla bearing edge
          val kaabaSize = radius * 0.11f
          val kaabaTop = center.y - radius * 0.81f
          drawRect(
            color = Color(0xFF090909),
            topLeft = Offset(center.x - kaabaSize / 2f, kaabaTop),
            size = Size(kaabaSize, kaabaSize),
          )
          drawRect(
            color = goldLight,
            topLeft = Offset(center.x - kaabaSize / 2f, kaabaTop + kaabaSize * 0.22f),
            size = Size(kaabaSize, kaabaSize * 0.18f),
          )
        }

        // Centered obsidian circular hub with glowing amber border and Kaaba emblem
        val hubR = radius * 0.145f
        drawCircle(color = Color(0xFF0C0A08), radius = hubR, center = center)
        drawCircle(color = goldLight, radius = hubR, center = center, style = Stroke(width = 2.8f))

        val centerKaaba = hubR * 0.96f
        drawRect(
          color = Color(0xFF141210),
          topLeft = Offset(center.x - centerKaaba / 2f, center.y - centerKaaba / 2f),
          size = Size(centerKaaba, centerKaaba),
        )
        drawRect(
          color = goldLight,
          topLeft = Offset(center.x - centerKaaba / 2f, center.y - centerKaaba * 0.28f),
          size = Size(centerKaaba, centerKaaba * 0.20f),
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    Text(
      text = "${targetQibla.roundToInt()}°",
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = goldMid,
      modifier = Modifier.testTag("qibla_bearing_text"),
    )
  }
}
