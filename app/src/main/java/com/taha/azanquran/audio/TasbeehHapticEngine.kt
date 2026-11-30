package com.taha.azanquran.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

enum class TasbeehHapticIntensity(
  val key: String,
  val clickDurationMs: Long,
  val clickAmplitude: Int,
  val milestoneAmplitude: Int,
) {
  SOFT(key = "SOFT", clickDurationMs = 14L, clickAmplitude = 70, milestoneAmplitude = 130),
  MEDIUM(key = "MEDIUM", clickDurationMs = 24L, clickAmplitude = 150, milestoneAmplitude = 210),
  STRONG(key = "STRONG", clickDurationMs = 38L, clickAmplitude = 235, milestoneAmplitude = 255);

  companion object {
    fun fromKey(raw: String?): TasbeehHapticIntensity =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MEDIUM
  }
}

/**
 * Provides crisp physical haptic feedback for the Digital Tasbeeh counter using Android's
 * [Vibrator] / [VibrationEffect] APIs paired with [View.performHapticFeedback] so every count,
 * 33-bead cycle completion, daily goal milestone, and reset gives distinct tactile confirmation.
 */
class TasbeehHapticEngine(context: Context) {

  private val appContext = context.applicationContext

  private val vibrator: Vibrator? by lazy {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    }.getOrNull()
  }

  fun hasVibratorHardware(): Boolean = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)

  /**
   * Short crisp bead-click pulse on every single Tasbeeh count.
   */
  fun performCountTap(
    intensity: TasbeehHapticIntensity = TasbeehHapticIntensity.MEDIUM,
    view: View? = null,
  ) {
    runCatching {
      view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
    vibrateOneShot(intensity.clickDurationMs, intensity.clickAmplitude)
  }

  /**
   * Distinct double-pulse pattern when completing every 33-bead cycle (33, 66, 99, ...).
   */
  fun performCycleMilestone(
    intensity: TasbeehHapticIntensity = TasbeehHapticIntensity.MEDIUM,
    view: View? = null,
  ) {
    runCatching {
      val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
      } else {
        HapticFeedbackConstants.LONG_PRESS
      }
      view?.performHapticFeedback(constant)
    }
    val timings = longArrayOf(0L, 30L, 55L, 45L)
    val amplitudes = intArrayOf(0, intensity.clickAmplitude, 0, intensity.milestoneAmplitude)
    vibrateWaveform(timings, amplitudes)
  }

  /**
   * Celebratory triple-pulse pattern when reaching a daily Dhikr target goal.
   */
  fun performGoalCompleted(
    intensity: TasbeehHapticIntensity = TasbeehHapticIntensity.MEDIUM,
    view: View? = null,
  ) {
    runCatching {
      val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
      } else {
        HapticFeedbackConstants.LONG_PRESS
      }
      view?.performHapticFeedback(constant)
    }
    val timings = longArrayOf(0L, 32L, 50L, 42L, 55L, 70L)
    val amplitudes = intArrayOf(
      0,
      intensity.clickAmplitude,
      0,
      intensity.milestoneAmplitude,
      0,
      255,
    )
    vibrateWaveform(timings, amplitudes)
  }

  /**
   * Subtle physical confirmation tick when resetting a counter.
   */
  fun performResetTick(view: View? = null) {
    runCatching {
      val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.REJECT
      } else {
        HapticFeedbackConstants.VIRTUAL_KEY
      }
      view?.performHapticFeedback(constant)
    }
    vibrateOneShot(18L, 110)
  }

  private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
    val vib = vibrator ?: return
    runCatching {
      if (!vib.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val safeAmp = if (vib.hasAmplitudeControl()) {
          amplitude.coerceIn(1, 255)
        } else {
          VibrationEffect.DEFAULT_AMPLITUDE
        }
        vib.vibrate(VibrationEffect.createOneShot(durationMs.coerceAtLeast(10L), safeAmp))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(durationMs.coerceAtLeast(10L))
      }
    }
  }

  private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
    val vib = vibrator ?: return
    runCatching {
      if (!vib.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val effect = if (vib.hasAmplitudeControl()) {
          VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
          VibrationEffect.createWaveform(timings, -1)
        }
        vib.vibrate(effect)
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(timings, -1)
      }
    }
  }
}

@Composable
fun rememberTasbeehHapticEngine(): TasbeehHapticEngine {
  val context = LocalContext.current
  return remember(context) { TasbeehHapticEngine(context) }
}
