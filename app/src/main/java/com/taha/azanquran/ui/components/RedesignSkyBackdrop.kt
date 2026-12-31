@file:Suppress("MatchingDeclarationName")

package com.taha.azanquran.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.theme.LocalRedesignPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Exact 5-period sky layer from Section 6 (`ui-redesign-v1`).
 * - ZERO timers, ZERO continuous animation.
 * - Crossfades (450ms) ONLY when the prayer period changes.
 * - Exact gradient stops, celestial body geometry/glow, and deterministic fixed-seed stars.
 */
enum class SkyPeriod {
  FAJR,
  DHUHR,
  ASR,
  MAGHRIB,
  ISHA;

  companion object {
    fun fromCurrentPrayer(currentPrayer: PrayerName?): SkyPeriod = when (currentPrayer) {
      PrayerName.FAJR -> FAJR
      PrayerName.SUNRISE, PrayerName.DHUHR -> DHUHR
      PrayerName.ASR -> ASR
      PrayerName.MAGHRIB -> MAGHRIB
      PrayerName.ISHA, null -> ISHA
    }
  }
}

private enum class CelestialKind { CRESCENT, SUN, MOON }

private data class SkySpec(
  val radialColor: Color,
  val radialCenterX: Float,
  val radialCenterY: Float,
  val radialStop: Float,
  val linearStops: List<Pair<Float, Color>>,
  val celestialKind: CelestialKind,
  val angleDeg: Float,
  val bodySizeDp: Float,
  val bodyColor: Color,
  val glowColor: Color,
  val glowAlpha: Float,
  val starCount: Int,
  val starOpacity: Float,
)

private fun skySpecFor(period: SkyPeriod): SkySpec = when (period) {
  SkyPeriod.FAJR -> SkySpec(
    radialColor = Color(0x4DD68456), // rgba(214,132,86,.30)
    radialCenterX = 0.12f,
    radialCenterY = 0.62f,
    radialStop = 0.70f,
    linearStops = listOf(
      0.00f to Color(0xFF090E1D),
      0.30f to Color(0xFF12172C),
      0.52f to Color(0xFF1E2140),
      0.72f to Color(0xFF2C2A47),
      0.88f to Color(0xFF3A3249),
      0.97f to Color(0xFF443749),
    ),
    celestialKind = CelestialKind.CRESCENT,
    angleDeg = 248f,
    bodySizeDp = 41f,
    bodyColor = Color(0xFFF2E6CC),
    glowColor = Color(0xFFE0AE72),
    glowAlpha = 0.42f,
    starCount = 44,
    starOpacity = 0.50f,
  )
  SkyPeriod.DHUHR -> SkySpec(
    radialColor = Color(0x52FFE09E), // rgba(255,224,158,.32)
    radialCenterX = 0.69f,
    radialCenterY = 0.24f,
    radialStop = 0.68f,
    linearStops = listOf(
      0.00f to Color(0xFF071A2E),
      0.34f to Color(0xFF0B2B49),
      0.58f to Color(0xFF10446B),
      0.76f to Color(0xFF13527D),
      0.92f to Color(0xFF0E3A5C),
    ),
    celestialKind = CelestialKind.SUN,
    angleDeg = 27f,
    bodySizeDp = 50f,
    bodyColor = Color(0xFFFFF8E2),
    glowColor = Color(0xFFFFDC94),
    glowAlpha = 0.46f,
    starCount = 0,
    starOpacity = 0f,
  )
  SkyPeriod.ASR -> SkySpec(
    radialColor = Color(0x52FFA856), // rgba(255,168,86,.32)
    radialCenterX = 0.91f,
    radialCenterY = 0.44f,
    radialStop = 0.66f,
    linearStops = listOf(
      0.00f to Color(0xFF0A1B2E),
      0.30f to Color(0xFF123049),
      0.54f to Color(0xFF2B4A5A),
      0.74f to Color(0xFF6E5A44),
      0.90f to Color(0xFFA9702F),
    ),
    celestialKind = CelestialKind.SUN,
    angleDeg = 75f,
    bodySizeDp = 54f,
    bodyColor = Color(0xFFFFEFC9),
    glowColor = Color(0xFFFF9E45),
    glowAlpha = 0.44f,
    starCount = 0,
    starOpacity = 0f,
  )
  SkyPeriod.MAGHRIB -> SkySpec(
    radialColor = Color(0x61FF6E3A), // rgba(255,110,58,.38)
    radialCenterX = 0.92f,
    radialCenterY = 0.53f,
    radialStop = 0.64f,
    linearStops = listOf(
      0.00f to Color(0xFF0A0F22),
      0.28f to Color(0xFF1A1B3A),
      0.50f to Color(0xFF3A2246),
      0.68f to Color(0xFF6B2F44),
      0.84f to Color(0xFFA34A32),
      0.93f to Color(0xFFC4642A),
    ),
    celestialKind = CelestialKind.SUN,
    angleDeg = 84f,
    bodySizeDp = 55f,
    bodyColor = Color(0xFFFFD9A6),
    glowColor = Color(0xFFFF6B2C),
    glowAlpha = 0.48f,
    starCount = 8,
    starOpacity = 0.22f,
  )
  SkyPeriod.ISHA -> SkySpec(
    radialColor = Color(0x2996B2E8), // rgba(150,178,232,.16)
    radialCenterX = 0.20f,
    radialCenterY = 0.30f,
    radialStop = 0.70f,
    linearStops = listOf(
      0.00f to Color(0xFF05070F),
      0.32f to Color(0xFF0A1024),
      0.58f to Color(0xFF0D1730),
      0.80f to Color(0xFF101C38),
      0.94f to Color(0xFF0C1526),
    ),
    celestialKind = CelestialKind.MOON,
    angleDeg = 315f,
    bodySizeDp = 42f,
    bodyColor = Color(0xFFE6ECF7),
    glowColor = Color(0xFF9FB6E8),
    glowAlpha = 0.30f,
    starCount = 96,
    starOpacity = 0.72f,
  )
}

private data class StarPoint(val xFrac: Float, val yFrac: Float, val radiusDp: Float, val alphaMul: Float)

@Composable
fun RedesignSkyBackdrop(
  period: SkyPeriod,
  isCompact: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val height: Dp = if (isCompact) 207.dp else 487.dp
  val layerAlpha = if (isCompact) 0.85f else 1f

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .alpha(layerAlpha),
  ) {
    Crossfade(
      targetState = period,
      animationSpec = tween(durationMillis = 450),
      label = "redesign_sky_crossfade",
    ) { targetPeriod ->
      SkyPeriodCanvas(
        period = targetPeriod,
        isCompact = isCompact,
        modifier = Modifier
          .fillMaxWidth()
          .height(height),
      )
    }
  }
}

@Composable
private fun SkyPeriodCanvas(
  period: SkyPeriod,
  isCompact: Boolean,
  modifier: Modifier = Modifier,
) {
  val spec = remember(period) { skySpecFor(period) }
  val palette = LocalRedesignPalette.current
  val stars = remember(period) {
    if (spec.starCount == 0) {
      emptyList()
    } else {
      val rng = Random(seed = period.ordinal * 7919 + 42)
      List(spec.starCount) {
        StarPoint(
          xFrac = rng.nextFloat(),
          yFrac = rng.nextFloat() * 0.78f,
          radiusDp = 0.25f + rng.nextFloat() * 0.30f, // diameter 0.5..1.1dp
          alphaMul = 0.45f + rng.nextFloat() * 0.55f,
        )
      }
    }
  }

  Canvas(modifier = modifier) {
    if (!palette.isDark) {
      // Soft atmospheric light sky tinted by active palette/accent
      drawRect(
        brush = Brush.verticalGradient(
          0.0f to palette.goldBase.copy(alpha = 0.16f),
          0.55f to palette.bgMid.copy(alpha = 0.45f),
          1.0f to palette.bgBase,
        ),
      )
      drawRect(
        brush = Brush.radialGradient(
          0.0f to palette.goldBase.copy(alpha = 0.18f),
          0.7f to Color.Transparent,
          center = Offset(size.width * spec.radialCenterX, size.height * spec.radialCenterY),
          radius = size.width * 0.85f,
        ),
      )
      return@Canvas
    }
    // 1. Base linear gradient
    drawRect(
      brush = Brush.verticalGradient(
        colorStops = spec.linearStops.toTypedArray(),
        startY = 0f,
        endY = size.height,
      ),
    )
    // 2. Radial atmospheric bloom
    drawRect(
      brush = Brush.radialGradient(
        0.0f to spec.radialColor,
        spec.radialStop to spec.radialColor.copy(alpha = 0f),
        center = Offset(size.width * spec.radialCenterX, size.height * spec.radialCenterY),
        radius = size.width * 0.9f,
      ),
    )
    // 3. Fixed-seed stars (excluded inside 113dp from hero center)
    if (stars.isNotEmpty() && !isCompact) {
      val heroCenter = Offset(size.width / 2f, size.height * 0.56f)
      val exclusionPx = 113.dp.toPx()
      stars.forEach { star ->
        val pos = Offset(star.xFrac * size.width, star.yFrac * size.height)
        val dx = pos.x - heroCenter.x
        val dy = pos.y - heroCenter.y
        if (dx * dx + dy * dy > exclusionPx * exclusionPx) {
          drawCircle(
            color = Color.White.copy(alpha = spec.starOpacity * star.alphaMul),
            radius = star.radiusDp.dp.toPx(),
            center = pos,
          )
        }
      }
    }
    // 4. Celestial body on the 152dp ring circumference (only on full Home sky)
    if (!isCompact) {
      drawCelestialBody(spec = spec, canvasSize = size)
    }
    // 5. Bottom darkening scrim into the active theme background
    val scrimTarget = palette.bgScrimTarget
    drawRect(
      brush = Brush.verticalGradient(
        0.00f to scrimTarget.copy(alpha = 0f),
        0.46f to scrimTarget.copy(alpha = 0.80f),
        0.82f to scrimTarget,
        1.00f to scrimTarget,
        startY = if (isCompact) 0f else size.height * 0.42f,
        endY = size.height,
      ),
    )
  }
}

private fun DrawScope.drawCelestialBody(spec: SkySpec, canvasSize: Size) {
  val ringCenter = Offset(canvasSize.width / 2f, canvasSize.height * 0.56f)
  val orbitRadius = 152.dp.toPx()
  val rad = (spec.angleDeg - 90f) * (PI / 180.0)
  val bodyDiameter = spec.bodySizeDp.dp.toPx()
  val bodyRadius = bodyDiameter / 2f

  // Clamp so the 1.9x glow stays >= 3dp inside horizontal edges
  val glowRadiusRaw = bodyRadius * 1.9f
  val edgePad = 3.dp.toPx()
  val rawCenter = Offset(
    x = ringCenter.x + (orbitRadius * cos(rad)).toFloat(),
    y = ringCenter.y + (orbitRadius * sin(rad)).toFloat(),
  )
  val maxGlowRadius = minOf(
    glowRadiusRaw,
    (rawCenter.x - edgePad).coerceAtLeast(bodyRadius),
    (canvasSize.width - rawCenter.x - edgePad).coerceAtLeast(bodyRadius),
  )

  // Outer glow
  drawCircle(
    brush = Brush.radialGradient(
      0.00f to spec.glowColor.copy(alpha = spec.glowAlpha),
      0.42f to spec.glowColor.copy(alpha = spec.glowAlpha * 0.42f),
      0.72f to spec.glowColor.copy(alpha = 0f),
      center = rawCenter,
      radius = maxGlowRadius,
    ),
    radius = maxGlowRadius,
    center = rawCenter,
  )

  when (spec.celestialKind) {
    CelestialKind.SUN -> {
      val sunCenter = Offset(
        x = rawCenter.x - bodyRadius * 0.24f,
        y = rawCenter.y - bodyRadius * 0.32f,
      )
      drawCircle(
        brush = Brush.radialGradient(
          0.00f to Color.White,
          0.45f to spec.bodyColor,
          1.00f to spec.glowColor,
          center = sunCenter,
          radius = bodyRadius * 1.3f,
        ),
        radius = bodyRadius,
        center = rawCenter,
      )
    }
    CelestialKind.MOON -> {
      val cutOffset = Offset(rawCenter.x - bodyDiameter * 0.30f, rawCenter.y - bodyDiameter * 0.62f)
      val cutRadius = bodyDiameter * 0.46f
      val bodyPath = Path().apply {
        addOval(
          androidx.compose.ui.geometry.Rect(
            rawCenter.x - bodyRadius,
            rawCenter.y - bodyRadius,
            rawCenter.x + bodyRadius,
            rawCenter.y + bodyRadius,
          ),
        )
      }
      val cutPath = Path().apply {
        addOval(
          androidx.compose.ui.geometry.Rect(
            cutOffset.x - cutRadius,
            cutOffset.y - cutRadius,
            cutOffset.x + cutRadius,
            cutOffset.y + cutRadius,
          ),
        )
      }
      val path = Path.combine(PathOperation.Difference, bodyPath, cutPath)
      drawPath(path = path, color = spec.bodyColor)
      drawCircle(
        color = spec.glowColor.copy(alpha = 0.14f),
        radius = bodyRadius * 0.22f,
        center = Offset(rawCenter.x + bodyRadius * 0.25f, rawCenter.y + bodyRadius * 0.18f),
      )
      drawCircle(
        color = spec.glowColor.copy(alpha = 0.12f),
        radius = bodyRadius * 0.15f,
        center = Offset(rawCenter.x - bodyRadius * 0.12f, rawCenter.y + bodyRadius * 0.34f),
      )
    }
    CelestialKind.CRESCENT -> {
      val cutOffset = Offset(rawCenter.x + bodyDiameter * 0.30f, rawCenter.y - bodyDiameter * 0.14f)
      val cutRadius = bodyDiameter * 0.44f
      val bodyPath = Path().apply {
        addOval(
          androidx.compose.ui.geometry.Rect(
            rawCenter.x - bodyRadius,
            rawCenter.y - bodyRadius,
            rawCenter.x + bodyRadius,
            rawCenter.y + bodyRadius,
          ),
        )
      }
      val cutPath = Path().apply {
        addOval(
          androidx.compose.ui.geometry.Rect(
            cutOffset.x - cutRadius,
            cutOffset.y - cutRadius,
            cutOffset.x + cutRadius,
            cutOffset.y + cutRadius,
          ),
        )
      }
      val path = Path.combine(PathOperation.Difference, bodyPath, cutPath)
      drawPath(path = path, color = spec.bodyColor)
    }
  }
}
