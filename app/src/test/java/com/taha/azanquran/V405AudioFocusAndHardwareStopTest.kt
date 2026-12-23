package com.taha.azanquran

import android.media.AudioAttributes
import android.media.AudioManager
import com.taha.azanquran.audio.WordPronunciationPlayer
import com.taha.azanquran.notifications.AzanPlaybackForegroundService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V405AudioFocusAndHardwareStopTest {

  @Test
  fun alarmAudioAttributes_useAlarmUsageAndSpeechContentType() {
    val attrs = AzanPlaybackForegroundService().alarmAudioAttributes()
    assertEquals(AudioAttributes.USAGE_ALARM, attrs.usage)
    assertEquals(AudioAttributes.CONTENT_TYPE_SPEECH, attrs.contentType)
  }

  @Test
  fun shouldStopForAudioFocusChange_stopsOnlyOnPermanentLoss() {
    assertTrue(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS))
    assertFalse(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT))
    assertFalse(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK))
    assertFalse(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN))
  }

  @Test
  fun shouldStopForScreenOn_stopsWhenScreenWasOffAndFajrChallengeUnlocked() {
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForScreenOn(
        smartFajrChallengeLocked = false,
        wasScreenOffAtStart = true,
      ),
    )
    assertFalse(
      AzanPlaybackForegroundService.shouldStopForScreenOn(
        smartFajrChallengeLocked = true,
        wasScreenOffAtStart = true,
      ),
    )
    assertFalse(
      AzanPlaybackForegroundService.shouldStopForScreenOn(
        smartFajrChallengeLocked = false,
        wasScreenOffAtStart = false,
      ),
    )
  }

  @Test
  fun watchedVolumeStreams_onlyMonitorsAlarmStream_andStopInternalAudioClearsWordPlayer() {
    val service = AzanPlaybackForegroundService()
    assertEquals(listOf(AudioManager.STREAM_ALARM), service.watchedVolumeStreams())
    service.stopInternalAppAudio()
    assertNull(WordPronunciationPlayer.playingWordPosition.value)
  }
}
