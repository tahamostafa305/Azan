package com.taha.azanquran

import android.content.Context
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.audio.WordPronunciationPlayer
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.domain.prayer.IqamaMode
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.PrayerIqamaConfig
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.notifications.AzanPlaybackForegroundService
import com.taha.azanquran.notifications.CountdownPhase
import com.taha.azanquran.notifications.OngoingCountdownNotificationHelper
import com.taha.azanquran.ui.theme.dynamicColorFlow
import com.taha.azanquran.ui.theme.setDynamicColorEnabled
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V404FixesRegressionTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    setDynamicColorEnabled(context, false)
    WordPronunciationPlayer.audioBytesFetcher = null
    WordPronunciationPlayer.stop()
  }

  @After
  fun tearDown() {
    setDynamicColorEnabled(context, false)
    WordPronunciationPlayer.audioBytesFetcher = null
    WordPronunciationPlayer.stop()
  }

  @Test
  fun azanPlaybackService_watchedVolumeStreams_monitorsHardwareStreamsExcludingVoiceCall() {
    val streams = AzanPlaybackForegroundService().watchedVolumeStreams()
    assertEquals(
      listOf(
        AudioManager.STREAM_MUSIC,
        AudioManager.STREAM_ALARM,
        AudioManager.STREAM_RING,
        AudioManager.STREAM_NOTIFICATION,
        AudioManager.STREAM_SYSTEM,
      ),
      streams,
    )
    assertFalse(streams.contains(AudioManager.STREAM_VOICE_CALL))
  }

  @Test
  fun dynamicColorFlow_emitsUpdatedValuesImmediatelyOnToggle() = runBlocking {
    setDynamicColorEnabled(context, false)
    val emitted = mutableListOf<Boolean>()
    val collectorJob = launch(start = CoroutineStart.UNDISPATCHED) {
      dynamicColorFlow(context).take(3).toList(emitted)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    yield()

    setDynamicColorEnabled(context, true)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    yield()

    setDynamicColorEnabled(context, false)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    yield()

    withTimeout(2_000L) {
      collectorJob.join()
    }
    assertEquals(listOf(false, true, false), emitted)
  }

  @Test
  fun resolveActiveCountdownTarget_keepsYesterdaysLateIshaIqamaActiveAfterMidnight() {
    val tz = TimeZone.getTimeZone("Asia/Riyadh")
    val baseSettings = UserAppSettings(
      language = AppLanguage.EN,
      calculationMethod = CalculationMethod.MAKKAH,
      ongoingCountdownEnabled = true,
      activeCity = TravelerCity(
        id = "makkah",
        name = "Makkah",
        country = "Saudi Arabia",
        latitude = 21.4225,
        longitude = 39.8262,
        timeZoneId = "Asia/Riyadh",
      ),
    )

    val yesterdayNoon = Calendar.getInstance(tz).apply {
      set(2026, Calendar.NOVEMBER, 14, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val baseYesterdayIsha = PrayerTimesCalculator.calculateDailySchedule(
      baseSettings,
      Date(yesterdayNoon),
    ).entries.first { it.prayer == PrayerName.ISHA }

    val targetLateIshaMillis = Calendar.getInstance(tz).apply {
      set(2026, Calendar.NOVEMBER, 14, 23, 50, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val ishaOffsetMinutes = ((targetLateIshaMillis - baseYesterdayIsha.epochMillis) / 60_000L).toInt()
    val lateIshaSettings = baseSettings.copy(
      manualOffsets = mapOf(PrayerName.ISHA to ishaOffsetMinutes),
    )

    val yesterdayIsha = PrayerTimesCalculator.calculateDailySchedule(
      lateIshaSettings,
      Date(yesterdayNoon),
    ).entries.first { it.prayer == PrayerName.ISHA }
    assertEquals(23, yesterdayIsha.hour24)
    assertEquals(50, yesterdayIsha.minute)

    val iqamaPrefs = IqamaPreferences().withPrayerConfig(
      PrayerName.ISHA,
      PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 20),
    )

    val afterMidnightMillis = Calendar.getInstance(tz).apply {
      set(2026, Calendar.NOVEMBER, 15, 0, 5, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val target = OngoingCountdownNotificationHelper.resolveActiveCountdownTarget(
      context = context,
      settings = lateIshaSettings,
      nowMillis = afterMidnightMillis,
      iqamaPreferences = iqamaPrefs,
    )

    assertEquals(CountdownPhase.IQAMA, target.phase)
    assertEquals(PrayerName.ISHA, target.prayerEntry.prayer)
    assertEquals(yesterdayIsha.epochMillis, target.prayerEntry.epochMillis)
    assertEquals(yesterdayIsha.epochMillis + 20 * 60_000L, target.targetMillis)
  }

  @Test
  fun wordPronunciationPlayer_stopAndCleanupAreSafeOnRobolectric() {
    // Calling stop() repeatedly while idle is a safe no-op
    WordPronunciationPlayer.stop()
    WordPronunciationPlayer.stop()
    assertNull(WordPronunciationPlayer.playingWordPosition.value)
    assertNull(WordPronunciationPlayer.isPlayingWordPosition)

    // Ensure network capability so playWord enters the in-flight fetch state
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val activeNetwork = cm.activeNetwork
    if (activeNetwork != null) {
      val caps = ShadowNetworkCapabilities.newInstance()
      Shadows.shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      Shadows.shadowOf(cm).setNetworkCapabilities(activeNetwork, caps)
    }

    var errorMessage: String? = null
    WordPronunciationPlayer.audioBytesFetcher = { awaitCancellation() }
    WordPronunciationPlayer.playWord(
      context = context,
      wordPosition = 3,
      audioUrl = "https://audio.qurancdn.com/wbw/001_001_003.mp3",
      onError = { errorMessage = it },
    )
    assertEquals(3, WordPronunciationPlayer.playingWordPosition.value)
    assertEquals(3, WordPronunciationPlayer.isPlayingWordPosition)

    WordPronunciationPlayer.stop()
    assertNull(WordPronunciationPlayer.playingWordPosition.value)
    assertNull(WordPronunciationPlayer.isPlayingWordPosition)
    assertNull(errorMessage)

    // Also verify cached-file MediaPlayer setup + stop cleanup is safe on Robolectric
    val testUrl = "https://audio.qurancdn.com/wbw/001_001_001.mp3"
    val cacheFile = WordPronunciationPlayer.cacheFileFor(context.filesDir, testUrl)
    try {
      cacheFile.parentFile?.mkdirs()
      cacheFile.writeBytes(ByteArray(256) { 0x11 })
      WordPronunciationPlayer.playWord(
        context = context,
        wordPosition = 1,
        audioUrl = testUrl,
      )
      WordPronunciationPlayer.stop()
      assertNull(WordPronunciationPlayer.playingWordPosition.value)
      assertNull(WordPronunciationPlayer.isPlayingWordPosition)
    } finally {
      cacheFile.delete()
    }
  }
}
