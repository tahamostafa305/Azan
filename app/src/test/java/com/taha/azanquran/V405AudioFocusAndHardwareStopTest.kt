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
  fun actionForAudioFocusChange_stopsOnAnyLoss_andIgnoresGain() {
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.STOP,
      AzanPlaybackForegroundService.actionForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.STOP,
      AzanPlaybackForegroundService.actionForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.STOP,
      AzanPlaybackForegroundService.actionForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.NONE,
      AzanPlaybackForegroundService.actionForAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN),
    )
    assertTrue(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS))
    assertTrue(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT))
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK),
    )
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
  fun watchedVolumeStreams_monitorsHardwareKeyStreams_andStopInternalAudioClearsPlayers() {
    val service = AzanPlaybackForegroundService()
    val expectedStreams = listOf(
      AudioManager.STREAM_MUSIC,
      AudioManager.STREAM_ALARM,
      AudioManager.STREAM_RING,
      AudioManager.STREAM_NOTIFICATION,
      AudioManager.STREAM_SYSTEM,
    )
    assertEquals(expectedStreams, service.watchedVolumeStreams())
    assertFalse(service.watchedVolumeStreams().contains(AudioManager.STREAM_VOICE_CALL))
    service.stopInternalAppAudio()
    assertNull(WordPronunciationPlayer.playingWordPosition.value)
    assertFalse(com.taha.azanquran.audio.QuranRadioPlayer.state.value.isPlaying)
  }

  @Test
  fun fajrChallengeLocked_stillStopsAzanOnIncomingCall() {
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS,
        smartFajrChallengeLocked = true,
        callInProgress = false,
      ),
    )
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
        smartFajrChallengeLocked = true,
        callInProgress = false,
      ),
    )
    assertFalse(
      AzanPlaybackForegroundService.shouldStopForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
        smartFajrChallengeLocked = true,
        callInProgress = false,
      ),
    )
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
        smartFajrChallengeLocked = false,
        callInProgress = false,
      ),
    )
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
        smartFajrChallengeLocked = true,
        callInProgress = true,
      ),
    )
    assertFalse(
      AzanPlaybackForegroundService.shouldStopForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_GAIN,
        smartFajrChallengeLocked = true,
        callInProgress = true,
      ),
    )
  }
}
