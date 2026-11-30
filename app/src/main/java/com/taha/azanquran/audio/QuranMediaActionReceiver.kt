package com.taha.azanquran.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Internal (android:exported="false") BroadcastReceiver handling notification media controls
 * (Prev / Play-Pause / Next / Stop) for Quran recitation and live Quran Radio.
 * Using PendingIntent.getBroadcast avoids Android 8+ IllegalStateException when tapping
 * notification actions while the service is paused or the app is in the background.
 */
class QuranMediaActionReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val appContext = context.applicationContext
    when (action) {
      QuranMediaPlaybackService.ACTION_TOGGLE_PAUSE -> {
        QuranMediaPlaybackService.toggleRecitationPlayPause()
      }
      QuranMediaPlaybackService.ACTION_NEXT_AYAH -> {
        QuranMediaPlaybackService.playNextRecitation()
      }
      QuranMediaPlaybackService.ACTION_PREV_AYAH -> {
        QuranMediaPlaybackService.playPreviousRecitation()
      }
      QuranMediaPlaybackService.ACTION_STOP -> {
        QuranMediaPlaybackService.stopRecitationAndService(appContext)
      }
      QuranMediaPlaybackService.ACTION_RADIO_TOGGLE -> {
        QuranRadioPlayer.togglePlayPause(appContext)
      }
      QuranMediaPlaybackService.ACTION_RADIO_NEXT -> {
        QuranRadioPlayer.selectAndPlayAdjacentStation(appContext, delta = 1)
      }
      QuranMediaPlaybackService.ACTION_RADIO_PREV -> {
        QuranRadioPlayer.selectAndPlayAdjacentStation(appContext, delta = -1)
      }
      QuranMediaPlaybackService.ACTION_RADIO_STOP -> {
        QuranRadioPlayer.stop()
        QuranMediaPlaybackService.stopService(appContext)
      }
    }
  }
}
