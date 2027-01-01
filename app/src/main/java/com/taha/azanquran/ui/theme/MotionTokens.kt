package com.taha.azanquran.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp

/**
 * Unified motion curves, durations, and gentle springs for Taha Azan (Motion Phase 1).
 * Always honors the system reduced-motion setting (`ANIMATOR_DURATION_SCALE == 0f`).
 */
object MotionTokens {
  val emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
  val decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
  val accelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

  const val COUNTDOWN_SLIDE_MS = 350
  const val SECONDS_FADE_MS = 150
  const val NAV_TRANSITION_MS = 280
  const val PRAYER_HIGHLIGHT_MS = 600
  const val TAB_COLOR_MS = 220

  fun dockIndicatorSpring(): SpringSpec<Dp> = spring(
    dampingRatio = 0.82f,
    stiffness = 380f,
  )

  fun gentleFloatSpring(): SpringSpec<Float> = spring(
    dampingRatio = 0.82f,
    stiffness = 360f,
  )
}

/**
 * Returns true when the user has disabled system animations via
 * `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
  val context = LocalContext.current
  return remember(context) {
    runCatching {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
      ) == 0f
    }.getOrDefault(false)
  }
}
