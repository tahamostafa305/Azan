package com.taha.azanquran.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * Lightweight, lifecycle-safe audio feedback helper for Digital Tasbeeh taps and goal chimes.
 * Uses Android ToneGenerator with AudioManager click fallback, guarded against headless/test
 * environments where audio hardware is unavailable.
 */
class TasbeehSoundPlayer(
  private val context: Context,
  private val view: View? = null,
) {
  private var toneGenerator: ToneGenerator? = null

  private fun getOrCreateToneGenerator(): ToneGenerator? {
    if (toneGenerator == null) {
      toneGenerator = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 42)
      }.getOrNull()
    }
    return toneGenerator
  }

  fun playTapClick() {
    val tonePlayed = runCatching {
      getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 30) ?: false
    }.getOrDefault(false)

    if (!tonePlayed) {
      runCatching {
        view?.playSoundEffect(SoundEffectConstants.CLICK)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK)
      }
    }
  }

  fun playGoalCompletedChime() {
    val chimePlayed = runCatching {
      getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_ACK, 150) ?: false
    }.getOrDefault(false)

    if (!chimePlayed) {
      runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
      }
    }
  }

  fun release() {
    runCatching {
      toneGenerator?.release()
    }
    toneGenerator = null
  }
}

@Composable
fun rememberTasbeehSoundPlayer(): TasbeehSoundPlayer {
  val context = LocalContext.current
  val view = LocalView.current
  val player = remember(context, view) {
    TasbeehSoundPlayer(context = context.applicationContext, view = view)
  }
  DisposableEffect(player) {
    onDispose {
      player.release()
    }
  }
  return player
}
