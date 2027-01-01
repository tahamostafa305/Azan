package com.taha.azanquran.ui.components

import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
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

  const val BASE_BORDER_ALPHA = 0.65f
  const val PULSE_MIN_ALPHA = 0.85f
  const val PULSE_MAX_ALPHA = 1.00f
  const val PULSE_PERIOD_MS = 2_000

  const val ACTIVE_WINDOW_MS = 15L * 60L * 1_000L
  const val FAST_WINDOW_MS = 5L * 60L * 1_000L
  const val NORMAL_ORBIT_MS = 3_000
  const val FAST_ORBIT_MS = 1_500

  const val TAIL_FRACTION = 0.17f
  const val INTERIOR_GLOW_ALPHA = 0.06f

  val CoreStrokeWidth: Dp = 4.dp
  val HaloBlurRadius: Dp = 20.dp
  val InteriorGlowRadius: Dp = 220.dp

  // Layered halo strokes (widest -> narrowest), working identically from API 24+.
  val HaloLayerWidths: List<Dp> = listOf(44.dp, 28.dp, 16.dp, 8.dp)
  val HaloLayerAlphas: FloatArray = floatArrayOf(0.04f, 0.09f, 0.18f, 0.40f)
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
  val remaining = nextAzanMillis - nowMillis
  val inFastWindow = nextAzanMillis > 0L && remaining in 1L..CopperBeamDefaults.FAST_WINDOW_MS
  val inActiveWindow = nextAzanMillis > 0L && remaining in 1L..CopperBeamDefaults.ACTIVE_WINDOW_MS
  val orbitDuration = if (inFastWindow) {
    CopperBeamDefaults.FAST_ORBIT_MS
  } else {
    CopperBeamDefaults.NORMAL_ORBIT_MS
  }

  return when {
    isBeamMotionDisabled(mode, reducedMotion) -> CopperBeamState(
      isOrbitActive = false,
      orbitDurationMillis = CopperBeamDefaults.NORMAL_ORBIT_MS,
      pulseEnabled = false,
    )
    mode == CardMotionMode.ALWAYS -> CopperBeamState(
      isOrbitActive = true,
      orbitDurationMillis = orbitDuration,
      pulseEnabled = true,
    )
    !inActiveWindow -> CopperBeamState(
      isOrbitActive = false,
      orbitDurationMillis = CopperBeamDefaults.NORMAL_ORBIT_MS,
      pulseEnabled = true,
    )
    else -> CopperBeamState(
      isOrbitActive = true,
      orbitDurationMillis = orbitDuration,
      pulseEnabled = true,
    )
  }
}

private fun isBeamMotionDisabled(
  mode: CardMotionMode,
  reducedMotion: Boolean,
): Boolean = reducedMotion || mode == CardMotionMode.OFF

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
 * Uses layered copper strokes from API 24+ (44dp/28dp/16dp/8dp) plus a soft
 * `Modifier.blur(20.dp)` halo layer on API 31+, with an unblurred 4dp `#FFF6EE` core.
 * Zero allocations inside draw; never announces anything to TalkBack.
 */
@Composable
fun CopperPrayerCardBeamOverlay(
  beamState: CopperBeamState,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 20.dp,
  baseStrokeWidth: Dp = 1.dp,
) {
  val pulseFactor = rememberCopperPulseFactor(beamState.pulseEnabled)
  val orbitProgress = rememberCopperOrbitProgress(beamState)

  Box(modifier = modifier.clearAndSetSemantics { }) {
    // Layer 1: Base border (65% copper, subtle pulse) + subtle 220dp copper glow (max 6%)
    Box(
      modifier = Modifier
        .matchParentSize()
        .copperBaseAndGlow(
          orbitProgress = orbitProgress,
          pulseFactor = pulseFactor,
          cornerRadius = cornerRadius,
          baseStrokeWidth = baseStrokeWidth,
        ),
    )

    if (orbitProgress >= 0f) {
      // Layer 2: Multi-stroke copper halo (blurred on API 31+ for extra softness)
      val haloBlurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(
          radius = CopperBeamDefaults.HaloBlurRadius,
          edgeTreatment = BlurredEdgeTreatment.Unbounded,
        )
      } else {
        Modifier
      }
      Box(
        modifier = Modifier
          .matchParentSize()
          .then(haloBlurModifier)
          .copperBeamHaloStrokes(
            orbitProgress = orbitProgress,
            cornerRadius = cornerRadius,
            baseStrokeWidth = baseStrokeWidth,
          ),
      )

      // Layer 3: Crisp 4dp #FFF6EE core (no circle/dot at head; brightest at head)
      Box(
        modifier = Modifier
          .matchParentSize()
          .copperBeamCoreStroke(
            orbitProgress = orbitProgress,
            cornerRadius = cornerRadius,
            baseStrokeWidth = baseStrokeWidth,
          ),
      )
    }
  }
}

@Composable
private fun rememberCopperPulseFactor(pulseEnabled: Boolean): Float {
  if (!pulseEnabled) return 1f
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
  return CopperBeamDefaults.PULSE_MIN_ALPHA +
    (CopperBeamDefaults.PULSE_MAX_ALPHA - CopperBeamDefaults.PULSE_MIN_ALPHA) * wave
}

@Composable
private fun rememberCopperOrbitProgress(beamState: CopperBeamState): Float {
  if (!beamState.isOrbitActive) return -1f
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
  return progress
}

private fun extractTailSegment(
  pathMeasure: PathMeasure,
  perimeter: Float,
  segStartRaw: Float,
  segEndRaw: Float,
  outPath: AndroidPath,
) {
  outPath.rewind()
  when {
    segEndRaw < 0f -> pathMeasure.getSegment(segStartRaw + perimeter, segEndRaw + perimeter, outPath, true)
    segStartRaw < 0f -> {
      pathMeasure.getSegment(segStartRaw + perimeter, perimeter, outPath, true)
      pathMeasure.getSegment(0f, segEndRaw, outPath, true)
    }
    else -> pathMeasure.getSegment(segStartRaw, segEndRaw, outPath, true)
  }
}

private fun Modifier.copperBaseAndGlow(
  orbitProgress: Float,
  pulseFactor: Float,
  cornerRadius: Dp,
  baseStrokeWidth: Dp,
): Modifier = drawWithCache {
  val radiusPx = cornerRadius.toPx()
  val baseStrokePx = baseStrokeWidth.toPx()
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
  val clipPath = Path().apply { asAndroidPath().set(roundedRectPath) }
  val pathMeasure = PathMeasure(roundedRectPath, true)
  val perimeter = pathMeasure.length
  val headPos = FloatArray(2)
  val shaderMatrix = Matrix()

  val baseBorderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
    style = AndroidPaint.Style.STROKE
    strokeWidth = baseStrokePx
    color = CopperBeamDefaults.CopperBase.toArgb()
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

  onDrawWithContent {
    drawContent()
    drawIntoCanvas { canvas ->
      val native = canvas.nativeCanvas
      baseBorderPaint.alpha = (255f * CopperBeamDefaults.BASE_BORDER_ALPHA * pulseFactor).toInt()
      native.drawPath(roundedRectPath, baseBorderPaint)

      if (orbitProgress >= 0f && perimeter > 0f) {
        val headDist = orbitProgress * perimeter
        pathMeasure.getPosTan(headDist, headPos, null)
        native.save()
        native.clipPath(clipPath.asAndroidPath())
        shaderMatrix.setTranslate(headPos[0], headPos[1])
        interiorGlowShader.setLocalMatrix(shaderMatrix)
        native.drawRect(0f, 0f, size.width, size.height, interiorGlowPaint)
        native.restore()
      }
    }
  }
}

private fun Modifier.copperBeamHaloStrokes(
  orbitProgress: Float,
  cornerRadius: Dp,
  baseStrokeWidth: Dp,
): Modifier = drawWithCache {
  val radiusPx = cornerRadius.toPx()
  val baseStrokePx = baseStrokeWidth.toPx()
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
  val pathMeasure = PathMeasure(roundedRectPath, true)
  val perimeter = pathMeasure.length
  val segmentPath = AndroidPath()
  val copperRgb = CopperBeamDefaults.CopperBase.toArgb()

  val haloPaints = CopperBeamDefaults.HaloLayerWidths.map { widthDp ->
    AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
      style = AndroidPaint.Style.STROKE
      strokeCap = AndroidPaint.Cap.BUTT
      strokeWidth = widthDp.toPx()
      color = copperRgb
    }
  }
  val haloAlphas = CopperBeamDefaults.HaloLayerAlphas
  val tailLength = perimeter * CopperBeamDefaults.TAIL_FRACTION
  val sliceCount = 14
  val sliceLen = tailLength / sliceCount

  onDrawWithContent {
    drawContent()
    if (orbitProgress < 0f || perimeter <= 0f) return@onDrawWithContent
    drawIntoCanvas { canvas ->
      val native = canvas.nativeCanvas
      val headDist = orbitProgress * perimeter
      for (i in 0 until sliceCount) {
        val tStart = i.toFloat() / sliceCount
        val fade = (1f - tStart) * (1f - tStart)
        val segEnd = headDist - (i * sliceLen)
        val segStart = segEnd - sliceLen
        extractTailSegment(pathMeasure, perimeter, segStart, segEnd, segmentPath)

        for (layerIdx in haloPaints.indices) {
          val paint = haloPaints[layerIdx]
          paint.alpha = (255f * haloAlphas[layerIdx] * fade).toInt()
          native.drawPath(segmentPath, paint)
        }
      }
    }
  }
}

private fun Modifier.copperBeamCoreStroke(
  orbitProgress: Float,
  cornerRadius: Dp,
  baseStrokeWidth: Dp,
): Modifier = drawWithCache {
  val radiusPx = cornerRadius.toPx()
  val baseStrokePx = baseStrokeWidth.toPx()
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
  val pathMeasure = PathMeasure(roundedRectPath, true)
  val perimeter = pathMeasure.length
  val segmentPath = AndroidPath()
  val corePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
    style = AndroidPaint.Style.STROKE
    strokeCap = AndroidPaint.Cap.BUTT
    strokeWidth = CopperBeamDefaults.CoreStrokeWidth.toPx()
    color = CopperBeamDefaults.BeamCore.toArgb()
  }
  val tailLength = perimeter * CopperBeamDefaults.TAIL_FRACTION
  val sliceCount = 14
  val sliceLen = tailLength / sliceCount

  onDrawWithContent {
    drawContent()
    if (orbitProgress < 0f || perimeter <= 0f) return@onDrawWithContent
    drawIntoCanvas { canvas ->
      val native = canvas.nativeCanvas
      val headDist = orbitProgress * perimeter
      for (i in 0 until sliceCount) {
        val tStart = i.toFloat() / sliceCount
        val fade = (1f - tStart) * (1f - tStart)
        val segEnd = headDist - (i * sliceLen)
        val segStart = segEnd - sliceLen
        extractTailSegment(pathMeasure, perimeter, segStart, segEnd, segmentPath)

        corePaint.alpha = (255f * fade).toInt()
        native.drawPath(segmentPath, corePaint)
      }
    }
  }
}

/**
 * Convenience modifier variant matching the previous API signature.
 * Draws the 65% base border, 220dp @ 6% copper glow, layered copper halo, and 4dp `#FFF6EE` core.
 */
@Composable
fun Modifier.copperPrayerCardBeam(
  beamState: CopperBeamState,
  cornerRadius: Dp = 8.dp,
  baseStrokeWidth: Dp = 1.dp,
): Modifier {
  val pulseFactor = rememberCopperPulseFactor(beamState.pulseEnabled)
  val orbitProgress = rememberCopperOrbitProgress(beamState)
  return this
    .clearAndSetSemantics { }
    .copperBaseAndGlow(
      orbitProgress = orbitProgress,
      pulseFactor = pulseFactor,
      cornerRadius = cornerRadius,
      baseStrokeWidth = baseStrokeWidth,
    )
    .copperBeamHaloStrokes(
      orbitProgress = orbitProgress,
      cornerRadius = cornerRadius,
      baseStrokeWidth = baseStrokeWidth,
    )
    .copperBeamCoreStroke(
      orbitProgress = orbitProgress,
      cornerRadius = cornerRadius,
      baseStrokeWidth = baseStrokeWidth,
    )
}
