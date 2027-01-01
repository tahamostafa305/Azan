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
  fun actionForAudioFocusChange_pausesOnTransient_resumesOnGain_stopsOnPermanentLoss() {
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.STOP,
      AzanPlaybackForegroundService.actionForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.PAUSE,
      AzanPlaybackForegroundService.actionForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.STOP,
      AzanPlaybackForegroundService.actionForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.RESUME,
      AzanPlaybackForegroundService.actionForAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN),
    )
    assertTrue(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS))
    assertFalse(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT))
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK),
    )
    assertFalse(AzanPlaybackForegroundService.shouldStopForAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN))
  }

  @Test
  fun shouldResumeAfterTransientPause_respectsUserStopAndElapsedDuration() {
    // Normal short call: paused at 30s of 180s, call lasted 40s -> RESUME
    assertTrue(
      AzanPlaybackForegroundService.shouldResumeAfterTransientPause(
        AzanPlaybackForegroundService.Companion.TransientResumeState(
          pausedByTransientFocus = true,
          stoppedByUser = false,
          pausedPositionMs = 30_000,
          durationMs = 180_000,
          pausedAtElapsedMs = 100_000L,
          nowElapsedMs = 140_000L,
        ),
      ),
    )
    // User explicitly stopped Azan -> DO NOT resume
    assertFalse(
      AzanPlaybackForegroundService.shouldResumeAfterTransientPause(
        AzanPlaybackForegroundService.Companion.TransientResumeState(
          pausedByTransientFocus = true,
          stoppedByUser = true,
          pausedPositionMs = 30_000,
          durationMs = 180_000,
          pausedAtElapsedMs = 100_000L,
          nowElapsedMs = 110_000L,
        ),
      ),
    )
    // Long call: Azan would have ended during the call -> DO NOT resume
    assertFalse(
      AzanPlaybackForegroundService.shouldResumeAfterTransientPause(
        AzanPlaybackForegroundService.Companion.TransientResumeState(
          pausedByTransientFocus = true,
          stoppedByUser = false,
          pausedPositionMs = 100_000,
          durationMs = 180_000,
          pausedAtElapsedMs = 100_000L,
          nowElapsedMs = 185_000L,
        ),
      ),
    )
    // Azan already reached end before pause -> DO NOT restart
    assertFalse(
      AzanPlaybackForegroundService.shouldResumeAfterTransientPause(
        AzanPlaybackForegroundService.Companion.TransientResumeState(
          pausedByTransientFocus = true,
          stoppedByUser = false,
          pausedPositionMs = 179_800,
          durationMs = 180_000,
          pausedAtElapsedMs = 100_000L,
          nowElapsedMs = 105_000L,
        ),
      ),
    )
    // Not paused by transient focus -> DO NOT resume
    assertFalse(
      AzanPlaybackForegroundService.shouldResumeAfterTransientPause(
        AzanPlaybackForegroundService.Companion.TransientResumeState(
          pausedByTransientFocus = false,
          stoppedByUser = false,
          pausedPositionMs = 30_000,
          durationMs = 180_000,
          pausedAtElapsedMs = 100_000L,
          nowElapsedMs = 110_000L,
        ),
      ),
    )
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
  fun fajrChallengeLocked_pausesOnIncomingCall_andStopsOnlyOnPermanentLoss() {
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.STOP,
      AzanPlaybackForegroundService.actionForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS,
        smartFajrChallengeLocked = true,
        callInProgress = false,
      ),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.PAUSE,
      AzanPlaybackForegroundService.actionForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
        smartFajrChallengeLocked = true,
        callInProgress = false,
      ),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.NONE,
      AzanPlaybackForegroundService.actionForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
        smartFajrChallengeLocked = true,
        callInProgress = false,
      ),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.STOP,
      AzanPlaybackForegroundService.actionForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
        smartFajrChallengeLocked = false,
        callInProgress = false,
      ),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.PAUSE,
      AzanPlaybackForegroundService.actionForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
        smartFajrChallengeLocked = true,
        callInProgress = true,
      ),
    )
    assertEquals(
      AzanPlaybackForegroundService.AudioFocusAction.RESUME,
      AzanPlaybackForegroundService.actionForAudioFocusChange(
        focusChange = AudioManager.AUDIOFOCUS_GAIN,
        smartFajrChallengeLocked = true,
        callInProgress = true,
      ),
    )
  }
}
