package com.taha.azanquran.audio

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.media3.common.PlaybackException
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.components.QuranRadioSheet
import com.taha.azanquran.ui.theme.NoorAzanTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranRadioPlayerOfflineTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    QuranRadioPlayer.stop()
    QuranRadioPlayer.resetTestHooks()
  }

  @After
  fun tearDown() {
    QuranRadioPlayer.stop()
    QuranRadioPlayer.resetTestHooks()
  }

  @Test
  fun playStation_whenOffline_skipsExoPlayerAndExposesOfflineError() {
    QuranRadioPlayer.networkChecker = { false }
    var resolverInvoked = false
    QuranRadioPlayer.hostResolver = {
      resolverInvoked = true
      true
    }

    val station = QuranRadioPlayer.stations.first()
    QuranRadioPlayer.playStation(context, station)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val state = QuranRadioPlayer.state.value
    assertEquals(station.id, state.currentStation?.id)
    assertFalse(state.isPlaying)
    assertFalse(state.isBuffering)
    assertTrue(state.isOfflineError)
    assertNotNull(state.errorMessage)
    assertNotNull(state.errorMessageEn)
    assertFalse("DNS resolver must not be invoked when network is unavailable", resolverInvoked)
    assertFalse("ExoPlayer must not be instantiated when device is offline", QuranRadioPlayer.hasActiveExoPlayer())
  }

  @Test
  fun playStation_whenDnsUnresolvable_skipsExoPlayerAndExposesOfflineError() {
    QuranRadioPlayer.networkChecker = { true }
    QuranRadioPlayer.hostResolver = { false }

    val station = QuranRadioPlayer.stations.first()
    QuranRadioPlayer.playStation(context, station)

    val deadline = System.currentTimeMillis() + 3_000L
    while (QuranRadioPlayer.state.value.isBuffering && System.currentTimeMillis() < deadline) {
      Thread.sleep(25L)
      Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val state = QuranRadioPlayer.state.value
    assertFalse(state.isPlaying)
    assertFalse(state.isBuffering)
    assertTrue(state.isOfflineError)
    assertNotNull(state.errorMessage)
    assertFalse("ExoPlayer must not be prepared when stream host cannot resolve DNS", QuranRadioPlayer.hasActiveExoPlayer())
  }

  @Test
  fun findFirstResolvableUrlIndex_skipsDeadPrimaryHostAndPicksReachableFallback() {
    QuranRadioPlayer.hostResolver = { host -> host == "backup.qurango.net" }

    val urls = listOf(
      "https://stream.radiojar.com/8s5u5tpdtwzuv",
      "https://backup.qurango.net/radio/tarateel",
    )
    assertEquals(1, QuranRadioPlayer.findFirstResolvableUrlIndex(urls, startIndex = 0))
  }

  @Test
  fun isNetworkThrowable_detectsNestedUnknownHostException() {
    val nested = PlaybackException(
      "Source error",
      IOException("Wrapped", UnknownHostException("stream.radiojar.com")),
      PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    )
    assertTrue(QuranRadioPlayer.isNetworkThrowable(nested))
    assertFalse(QuranRadioPlayer.isNetworkThrowable(IllegalStateException("codec")))
  }

  @Test
  fun quranRadioSheet_displaysOfflineBannerAndRetryButtonWhenOffline() {
    QuranRadioPlayer.networkChecker = { false }
    QuranRadioPlayer.playStation(context, QuranRadioPlayer.stations.first())
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    composeRule.setContent {
      NoorAzanTheme {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.AR)) {
          QuranRadioSheet(language = AppLanguage.AR, onDismiss = {})
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("radio_error_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("radio_retry_button").assertIsDisplayed()
  }

  @Test
  fun cairoStation_neverUsesTarateelOrOtherStationsAsFallback() {
    val cairo = QuranRadioPlayer.stations.first { it.id == "cairo_quran" }
    val allUrls = listOf(cairo.streamUrl) + cairo.fallbackUrls
    assertTrue("Cairo streamUrl should point to Cairo feed", cairo.streamUrl.contains("8s5u5tpdtwzuv"))
    assertTrue("Cairo fallbacks must not contain tarateel or unrelated reciters", allUrls.none {
      it.contains("tarateel", ignoreCase = true) ||
        it.contains("alafasi", ignoreCase = true) ||
        it.contains("athkar", ignoreCase = true)
    })
    assertTrue(
      "Cairo fallbacks should use Cairo Radiojar / Radio Garden mirrors",
      cairo.fallbackUrls.all { it.contains("8s5u5tpdtwzuv") || it.contains("vtWTDbUW") },
    )
  }

  @Test
  fun normalizeStreamRedirectUrl_upgradesHttpLocationAndPreservesQueryTokens() {
    val upgraded = QuranRadioPlayer.normalizeStreamRedirectUrl(
      "http://n0d.radiojar.com/8s5u5tpdtwzuv?rj-ttl=5&rj-tok=AJabcd123",
    )
    assertEquals(
      "https://n0d.radiojar.com/8s5u5tpdtwzuv?rj-ttl=5&rj-tok=AJabcd123",
      upgraded,
    )
  }
}
