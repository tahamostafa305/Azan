package com.taha.azanquran.notifications

import android.content.Context
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.ui.screens.redesign.UiModePreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V430MediaSessionStopTest {

  @Test
  fun volumeAdjust_stopsAzanForUpOrDownWhenNotChallengeLocked() {
    assertTrue(AzanPlaybackForegroundService.shouldStopForVolumeAdjust(1, smartFajrLocked = false))
    assertTrue(AzanPlaybackForegroundService.shouldStopForVolumeAdjust(-1, smartFajrLocked = false))
    assertFalse(AzanPlaybackForegroundService.shouldStopForVolumeAdjust(0, smartFajrLocked = false))
    assertFalse(AzanPlaybackForegroundService.shouldStopForVolumeAdjust(1, smartFajrLocked = true))
    assertFalse(AzanPlaybackForegroundService.shouldStopForVolumeAdjust(-1, smartFajrLocked = true))
  }

  @Test
  fun mediaButton_stopsAzanForVolumeAndMediaStopKeysWhenNotChallengeLocked() {
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForMediaButton(
        KeyEvent.KEYCODE_VOLUME_UP,
        smartFajrLocked = false,
      ),
    )
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForMediaButton(
        KeyEvent.KEYCODE_VOLUME_DOWN,
        smartFajrLocked = false,
      ),
    )
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForMediaButton(
        KeyEvent.KEYCODE_MEDIA_STOP,
        smartFajrLocked = false,
      ),
    )
    assertTrue(
      AzanPlaybackForegroundService.shouldStopForMediaButton(
        KeyEvent.KEYCODE_HEADSETHOOK,
        smartFajrLocked = false,
      ),
    )
    assertFalse(
      AzanPlaybackForegroundService.shouldStopForMediaButton(
        KeyEvent.KEYCODE_VOLUME_UP,
        smartFajrLocked = true,
      ),
    )
    assertFalse(
      AzanPlaybackForegroundService.shouldStopForMediaButton(
        KeyEvent.KEYCODE_HOME,
        smartFajrLocked = false,
      ),
    )
  }

  @Test
  fun uiModePreferences_defaultsToClassicUiAndPersistsToggle() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("taha_ui_mode_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    assertFalse(UiModePreferences.isEnabled(context))
    UiModePreferences.setUseNewUi(context, true)
    assertTrue(UiModePreferences.isEnabled(context))
    UiModePreferences.setUseNewUi(context, false)
    assertFalse(UiModePreferences.isEnabled(context))
  }
}
