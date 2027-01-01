package com.taha.azanquran.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.taha.azanquran.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * User preference for the copper light beam on the next-prayer card.
 */
enum class CardMotionMode(val storageKey: String, val labelAr: String, val labelEn: String) {
  BEFORE_AZAN_ONLY(
    storageKey = "before_azan_only",
    labelAr = "قبل الأذان بس",
    labelEn = "Before Azan only",
  ),
  ALWAYS(
    storageKey = "always",
    labelAr = "دايماً",
    labelEn = "Always",
  ),
  OFF(
    storageKey = "off",
    labelAr = "مقفول",
    labelEn = "Off",
  );

  companion object {
    fun fromStorageKey(key: String?): CardMotionMode =
      entries.firstOrNull { it.storageKey == key } ?: BEFORE_AZAN_ONLY
  }
}

/**
 * Resolved visual state for the copper beam border.
 */
@Immutable
data class CopperBeamState(
  val isOrbitActive: Boolean,
  val orbitDurationMillis: Int,
  val pulseEnabled: Boolean,
)

object CopperBeamDefaults {
  val CopperBase = Color(0xFFBE704A)
  val BeamCore = Color(0xFFFFF6EE)

  const val BASE_BORDER_ALPHA = 0.58f
  const val PULSE_MIN_ALPHA = 0.85f
  const val PULSE_MAX_ALPHA = 1.00f
  const val PULSE_PERIOD_MS = 2_000

  const val ACTIVE_WINDOW_MS = 15L * 60L * 1_000L
  const val FAST_WINDOW_MS = 5L * 60L * 1_000L
  const val NORMAL_ORBIT_MS = 3_000
  const val FAST_ORBIT_MS = 1_500

  const val TAIL_FRACTION = 0.17f
  const val INTERIOR_GLOW_ALPHA = 0.15f

  val HeadStrokeWidth: Dp = 6.dp
  val BodyStrokeWidth: Dp = 32.dp
  val HaloInnerBlur: Dp = 20.dp
  val HaloOuterBlur: Dp = 60.dp
  val InteriorGlowRadius: Dp = 300.dp
}

/**
 * Pure timing resolver for the next-prayer card copper beam.
 * - Idle outside the 15-minute window before Azan (when [mode] is [CardMotionMode.BEFORE_AZAN_ONLY]).
 * - Active at 3s per clockwise orbit in `[15m, 5m)` before Azan.
 * - Accelerates to 1.5s per orbit in `(5m, 0m]` before Azan.
 * - Returns to idle after Azan (`remainingMillis <= 0`).
 * - Honors [reducedMotion]: stops motion completely when system animator scale is 0.
 */
fun resolveCopperBeamState(
  nowMillis: Long,
  nextAzanMillis: Long,
  mode: CardMotionMode,
  reducedMotion: Boolean,
): CopperBeamState {
  if (reducedMotion || mode == CardMotionMode.OFF) {
    return CopperBeamState(
      isOrbitActive = false,
      orbitDurationMillis = CopperBeamDefaults.NORMAL_ORBIT_MS,
      pulseEnabled = false,
    )
  }
  if (mode == CardMotionMode.ALWAYS) {
    val remaining = nextAzanMillis - nowMillis
    val duration = if (nextAzanMillis > 0L && remaining in 1L..CopperBeamDefaults.FAST_WINDOW_MS) {
      CopperBeamDefaults.FAST_ORBIT_MS
    } else {
      CopperBeamDefaults.NORMAL_ORBIT_MS
    }
    return CopperBeamState(
      isOrbitActive = true,
      orbitDurationMillis = duration,
      pulseEnabled = true,
    )
  }
  val remaining = nextAzanMillis - nowMillis
  if (nextAzanMillis <= 0L || remaining <= 0L || remaining > CopperBeamDefaults.ACTIVE_WINDOW_MS) {
    return CopperBeamState(
      isOrbitActive = false,
      orbitDurationMillis = CopperBeamDefaults.NORMAL_ORBIT_MS,
      pulseEnabled = true,
    )
  }
  val duration = if (remaining <= CopperBeamDefaults.FAST_WINDOW_MS) {
    CopperBeamDefaults.FAST_ORBIT_MS
  } else {
    CopperBeamDefaults.NORMAL_ORBIT_MS
  }
  return CopperBeamState(
    isOrbitActive = true,
    orbitDurationMillis = duration,
    pulseEnabled = true,
  )
}

/**
 * Pure helper computing the exact delay until the next timing boundary
 * so zero background animation or frequent polling runs outside the 15-minute window.
 */
fun nextCopperBeamTickDelayMillis(
  nowMillis: Long,
  nextAzanMillis: Long,
  mode: CardMotionMode,
): Long {
  if (mode != CardMotionMode.BEFORE_AZAN_ONLY || nextAzanMillis <= 0L) {
    return 60_000L
  }
  val remaining = nextAzanMillis - nowMillis
  return when {
    remaining > CopperBeamDefaults.ACTIVE_WINDOW_MS ->
      (remaining - CopperBeamDefaults.ACTIVE_WINDOW_MS).coerceAtLeast(1_000L)
    remaining > CopperBeamDefaults.FAST_WINDOW_MS ->
      (remaining - CopperBeamDefaults.FAST_WINDOW_MS).coerceAtLeast(1_000L)
    remaining > 0L -> remaining.coerceAtLeast(500L)
    else -> 60_000L
  }
}

/**
 * Observes the copper beam state using the app's exact [nextAzanMillis] source.
 * Recomputes immediately whenever [nextAzanMillis] (city/time change), [mode], or
 * system reduced-motion scale changes.
 */
@Composable
fun rememberCopperBeamState(
  nextAzanMillis: Long,
  mode: CardMotionMode = CardMotionMode.BEFORE_AZAN_ONLY,
): CopperBeamState {
  val reducedMotion = rememberReducedMotionEnabled()
  return produceState(
    initialValue = resolveCopperBeamState(
      nowMillis = System.currentTimeMillis(),
      nextAzanMillis = nextAzanMillis,
      mode = mode,
      reducedMotion = reducedMotion,
    ),
    key1 = nextAzanMillis,
    key2 = mode,
    key3 = reducedMotion,
  ) {
    while (true) {
      val now = System.currentTimeMillis()
      val resolved = resolveCopperBeamState(
        nowMillis = now,
        nextAzanMillis = nextAzanMillis,
        mode = mode,
        reducedMotion = reducedMotion,
      )
      value = resolved
      val waitMs = nextCopperBeamTickDelayMillis(
        nowMillis = now,
        nextAzanMillis = nextAzanMillis,
        mode = mode,
      )
      delay(waitMs)
    }
  }.value
}

/**
 * Purely decorative copper border & orbiting beam overlay for the next-prayer card.
 * - Zero allocations inside draw (all [Paint], [Path], [PathMeasure], [Matrix], and [RadialGradient]
 *   objects are cached in [drawWithCache]).
 * - Follows rounded corners via [PathMeasure] clockwise.
 * - Never announces anything to TalkBack.
 * - Does not start an infinite transition for the beam orbit when [beamState.isOrbitActive] is false.
 */
@Composable
fun Modifier.copperPrayerCardBeam(
  beamState: CopperBeamState,
  cornerRadius: Dp = 8.dp,
  baseStrokeWidth: Dp = 1.dp,
): Modifier {
  val pulseFactor = if (beamState.pulseEnabled) {
    val pulseTransition = rememberInfiniteTransition(label = "copper_border_pulse")
    val p by pulseTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(
          durationMillis = CopperBeamDefaults.PULSE_PERIOD_MS,
          easing = LinearEasing,
        ),
        repeatMode = RepeatMode.Restart,
      ),
      label = "copper_pulse_phase",
    )
    val wave = 0.5f - 0.5f * sin((p * 2f * PI).toFloat())
    CopperBeamDefaults.PULSE_MIN_ALPHA +
      (CopperBeamDefaults.PULSE_MAX_ALPHA - CopperBeamDefaults.PULSE_MIN_ALPHA) * wave
  } else {
    1f
  }

  val orbitProgress = if (beamState.isOrbitActive) {
    val orbitTransition = rememberInfiniteTransition(label = "copper_beam_orbit")
    val progress by orbitTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(
          durationMillis = beamState.orbitDurationMillis,
          easing = LinearEasing,
        ),
        repeatMode = RepeatMode.Restart,
      ),
      label = "copper_orbit_phase",
    )
    progress
  } else {
    -1f
  }

  return this
    .clearAndSetSemantics { }
    .drawWithCache {
      val radiusPx = cornerRadius.toPx()
      val baseStrokePx = baseStrokeWidth.toPx()
      val headStrokePx = CopperBeamDefaults.HeadStrokeWidth.toPx()
      val bodyStrokePx = CopperBeamDefaults.BodyStrokeWidth.toPx()
      val haloInnerBlurPx = CopperBeamDefaults.HaloInnerBlur.toPx()
      val haloOuterBlurPx = CopperBeamDefaults.HaloOuterBlur.toPx()
      val glowRadiusPx = CopperBeamDefaults.InteriorGlowRadius.toPx()

      val roundedRectPath = AndroidPath().apply {
        addRoundRect(
          baseStrokePx / 2f,
          baseStrokePx / 2f,
          size.width - baseStrokePx / 2f,
          size.height - baseStrokePx / 2f,
          radiusPx,
          radiusPx,
          AndroidPath.Direction.CW,
        )
      }
      val clipPath = Path().apply {
        asAndroidPath().set(roundedRectPath)
      }
      val pathMeasure = PathMeasure(roundedRectPath, true)
      val perimeter = pathMeasure.length
      val segmentPath = AndroidPath()
      val headPos = FloatArray(2)
      val shaderMatrix = Matrix()

      val copperRgb = CopperBeamDefaults.CopperBase.toArgb()
      val coreRgb = CopperBeamDefaults.BeamCore.toArgb()

      val baseBorderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = baseStrokePx
        color = copperRgb
      }

      val haloOuterPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.BUTT
        strokeWidth = bodyStrokePx
        color = copperRgb
        maskFilter = BlurMaskFilter(haloOuterBlurPx, BlurMaskFilter.Blur.NORMAL)
      }

      val haloInnerPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.BUTT
        strokeWidth = bodyStrokePx * 0.65f
        color = copperRgb
        maskFilter = BlurMaskFilter(haloInnerBlurPx, BlurMaskFilter.Blur.NORMAL)
      }

      val bodyBeamPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.BUTT
        color = copperRgb
      }

      val headBeamPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.BUTT
        strokeWidth = headStrokePx
        color = coreRgb
      }

      val interiorGlowShader = RadialGradient(
        0f,
        0f,
        glowRadiusPx,
        CopperBeamDefaults.CopperBase.copy(alpha = CopperBeamDefaults.INTERIOR_GLOW_ALPHA).toArgb(),
        Color.Transparent.toArgb(),
        Shader.TileMode.CLAMP,
      )
      val interiorGlowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.FILL
        shader = interiorGlowShader
      }

      val tailLength = perimeter * CopperBeamDefaults.TAIL_FRACTION
      val sliceCount = 12
      val sliceLen = tailLength / sliceCount

      onDrawWithContent {
        drawContent()

        drawIntoCanvas { canvas ->
          val native = canvas.nativeCanvas

          // 1) Always-visible base copper border (58% alpha) with 2s subtle pulse (85% -> 100%).
          baseBorderPaint.alpha = (255f * CopperBeamDefaults.BASE_BORDER_ALPHA * pulseFactor).toInt()
          native.drawPath(roundedRectPath, baseBorderPaint)

          if (orbitProgress >= 0f && perimeter > 0f) {
            val headDist = orbitProgress * perimeter
            pathMeasure.getPosTan(headDist, headPos, null)

            // 2) Interior radial glow (300dp radius, 15% alpha), clipped to rounded card.
            native.save()
            native.clipPath(clipPath.asAndroidPath())
            shaderMatrix.setTranslate(headPos[0], headPos[1])
            interiorGlowShader.setLocalMatrix(shaderMatrix)
            native.drawRect(0f, 0f, size.width, size.height, interiorGlowPaint)
            native.restore()

            // 3) Clockwise tapering beam tail (17% of perimeter), 6dp head -> 32dp body.
            //    No circle/dot at the head — the bright core stroke itself is the head.
            for (i in 0 until sliceCount) {
              val tStart = i.toFloat() / sliceCount
              val tEnd = (i + 1).toFloat() / sliceCount
              val fade = (1f - tStart) * (1f - tStart) // brightest near head, fades to 0 at tail

              var segEnd = headDist - (i * sliceLen)
              var segStart = segEnd - sliceLen

              segmentPath.rewind()
              if (segEnd < 0f) {
                segStart += perimeter
                segEnd += perimeter
                pathMeasure.getSegment(segStart, segEnd, segmentPath, true)
              } else if (segStart < 0f) {
                pathMeasure.getSegment(segStart + perimeter, perimeter, segmentPath, true)
                pathMeasure.getSegment(0f, segEnd, segmentPath, true)
              } else {
                pathMeasure.getSegment(segStart, segEnd, segmentPath, true)
              }

              // Outer 60dp halo (lower alpha)
              haloOuterPaint.alpha = (255f * 0.22f * fade).toInt()
              native.drawPath(segmentPath, haloOuterPaint)

              // Inner 20dp halo
              haloInnerPaint.alpha = (255f * 0.45f * fade).toInt()
              native.drawPath(segmentPath, haloInnerPaint)

              // Copper beam body: widens from 6dp near head up to 32dp across bright section
              val widthT = (tEnd / 0.45f).coerceIn(0f, 1f)
              bodyBeamPaint.strokeWidth = headStrokePx + (bodyStrokePx - headStrokePx) * widthT
              bodyBeamPaint.alpha = (255f * 0.72f * fade).toInt()
              native.drawPath(segmentPath, bodyBeamPaint)

              // Crisp #FFF6EE core near the head only (no circular dot)
              if (i < 4) {
                val coreFade = 1f - (i / 4f)
                headBeamPaint.alpha = (255f * coreFade).toInt()
                native.drawPath(segmentPath, headBeamPaint)
              }
            }
          }
        }
      }
    }
}
