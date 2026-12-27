package com.taha.azanquran.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.KeyEvent
import android.view.WindowManager
import androidx.annotation.DrawableRes
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.taha.azanquran.R
import com.taha.azanquran.audio.QuranMediaPlaybackService
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.audio.WordPronunciationPlayer
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.ui.theme.NoorAzanTheme
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.delay

data class AzanMosqueScene(
  @param:DrawableRes val drawableRes: Int,
  val mosqueNameAr: String,
  val mosqueNameEn: String,
  val accentColor: Color,
  val callTintColor: Color,
  val topScrim: Color,
  val midScrim: Color,
  val bottomScrim: Color,
)

class FullScreenAzanActivity : ComponentActivity(), SensorEventListener {

  private var azanPlayer: MediaPlayer? = null
  private var audioFocusRequest: AudioFocusRequest? = null
  private var hasAudioFocus: Boolean = false
  private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
    if (challengeLocked) return@OnAudioFocusChangeListener
    when (AzanPlaybackForegroundService.actionForAudioFocusChange(focusChange)) {
      AzanPlaybackForegroundService.AudioFocusAction.STOP -> {
        stopAzanAudio()
        dismissAndFinish()
      }
      AzanPlaybackForegroundService.AudioFocusAction.NONE -> Unit
    }
  }
  private var wakeLock: PowerManager.WakeLock? = null
  private val autoDismissHandler = Handler(Looper.getMainLooper())
  private var activeNotificationId: Int = -1
  private var sensorManager: SensorManager? = null
  private var accelerometer: Sensor? = null
  private var flipListenerRegistered: Boolean = false
  private var sawNonFaceDownReading: Boolean = false
  private var faceDownSampleCount: Int = 0
  private var silencedByFlipState = mutableStateOf(false)
  private var challengeLocked: Boolean = false
  private var activePrayerDisplay: String = ""
  private var activeFormattedTime: String = ""
  private var wearAlertActive: Boolean = false
  private var intentGeneration by mutableIntStateOf(0)

  private val autoDismissRunnable = Runnable {
    dismissAndFinish()
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    activeInstanceRef = java.lang.ref.WeakReference(this)
    acquireSafeWakeLock()
    enableEdgeToEdge()
    configureLockScreenWindow()
    bindAndPresentIntent(intent)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    configureLockScreenWindow()
    bindAndPresentIntent(intent)
  }

  private fun bindAndPresentIntent(targetIntent: Intent) {
    intentGeneration += 1
    val rawPrayer = targetIntent.getStringExtra(EXTRA_PRAYER_NAME) ?: PrayerName.DHUHR.name
    val formattedTime = targetIntent.getStringExtra(EXTRA_FORMATTED_TIME).orEmpty()
    val cityName = targetIntent.getStringExtra(EXTRA_CITY_NAME).orEmpty()
    val soundKey = targetIntent.getStringExtra(EXTRA_SOUND)
    val langCode = targetIntent.getStringExtra(EXTRA_LANGUAGE_CODE)
    val shouldPlayAudio = targetIntent.getBooleanExtra(EXTRA_PLAY_AUDIO, true)
    activeNotificationId = targetIntent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)

    val language = AppLanguage.fromCode(langCode)
    val sound = AdhanSound.fromKey(soundKey)
    val customUri = targetIntent.getStringExtra(EXTRA_CUSTOM_AZAN_URI)
    val fadeIn = targetIntent.getBooleanExtra(EXTRA_FADE_IN, true)
    val flipToSilenceEnabled = targetIntent.getBooleanExtra(EXTRA_FLIP_TO_SILENCE, true)
    val smartFajrRequested = targetIntent.getBooleanExtra(EXTRA_SMART_FAJR_CHALLENGE, false)
    val prayerEnum = PrayerName.entries.firstOrNull {
      it.name.equals(rawPrayer, ignoreCase = true) || it.key.equals(rawPrayer, ignoreCase = true)
    }
    val volumePercent = targetIntent.getIntExtra(EXTRA_VOLUME_PERCENT, 100).coerceIn(0, 100)
    val maxVolumeFraction = volumePercent / 100f
    val serviceAlreadyPlaying = AzanPlaybackForegroundService.isActivePlayback
    val hasActiveAudio = (shouldPlayAudio || serviceAlreadyPlaying) && volumePercent > 0
    val requireSmartFajrChallenge = SmartFajrChallengeHelper.isChallengeRequired(
      prayer = prayerEnum,
      smartFajrChallengeEnabled = smartFajrRequested,
    ) && hasActiveAudio
    challengeLocked = requireSmartFajrChallenge

    // Battery protection: automatically dismiss this alert and release screen wake lock after 5 minutes.
    scheduleAutoDismiss()
    silencedByFlipState.value = false

    if (serviceAlreadyPlaying) {
      // AzanPlaybackForegroundService is already playing audio; avoid starting duplicate playback.
      stopAzanAudio()
      if (flipToSilenceEnabled && !requireSmartFajrChallenge) {
        registerFlipToSilenceSensor()
      } else {
        unregisterFlipToSilenceSensor()
      }
    } else if (shouldPlayAudio && volumePercent > 0) {
      startAzanAudio(
        sound = sound,
        customUri = customUri,
        fadeIn = fadeIn,
        maxVolumeFraction = maxVolumeFraction,
      )
      if (flipToSilenceEnabled && !requireSmartFajrChallenge) {
        registerFlipToSilenceSensor()
      } else {
        unregisterFlipToSilenceSensor()
      }
    } else {
      stopAzanAudio()
      unregisterFlipToSilenceSensor()
    }

    val strings = stringsFor(language)
    val displayPrayer = prayerEnum?.let { strings.prayerLabel(it) } ?: rawPrayer
    activePrayerDisplay = displayPrayer
    activeFormattedTime = formattedTime
    wearAlertActive = hasActiveAudio
    val mosqueScene = mosqueSceneForPrayer(prayerEnum)

    setContent {
      NoorAzanTheme {
        FullScreenAzanContent(
          appBrand = strings.appName,
          prayerDisplay = displayPrayer,
          formattedTime = formattedTime,
          cityName = cityName,
          voiceLabel = if (!customUri.isNullOrBlank()) "Custom Azan" else strings.soundLabel(sound),
          mosqueScene = mosqueScene,
          isArabic = language == AppLanguage.AR || language == AppLanguage.UR,
          canMarkPrayed = prayerEnum?.isFard == true,
          fadeIn = fadeIn && volumePercent > 0,
          flipToSilenceEnabled = flipToSilenceEnabled && !requireSmartFajrChallenge,
          silencedByFlip = silencedByFlipState.value,
          requireSmartFajrChallenge = requireSmartFajrChallenge,
          autoDismissTotalSeconds = (AUTO_DISMISS_TIMEOUT_MILLIS / 1000L).toInt(),
          intentGeneration = intentGeneration,
          onFadeStep = { stepFraction ->
            val scaled = (stepFraction * maxVolumeFraction).coerceIn(0f, 1f)
            runCatching { azanPlayer?.setVolume(scaled, scaled) }
          },
          onChallengeSolved = {
            challengeLocked = false
            stopAzanAudio()
            AzanPlaybackForegroundService.stop(applicationContext)
            clearWearAzanAlertIfNeeded()
          },
          onMarkPrayed = {
            if (prayerEnum != null && prayerEnum.isFard) {
              sendBroadcast(
                Intent(applicationContext, AzanAlarmReceiver::class.java).apply {
                  action = AzanAlarmReceiver.ACTION_MARK_PRAYER_DONE
                  putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, prayerEnum.name)
                  putExtra(AzanAlarmReceiver.EXTRA_NOTIFICATION_ID, activeNotificationId)
                  putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, language.code)
                }
              )
            }
            dismissAndFinish()
          },
          onDismiss = {
            dismissAndFinish()
          },
          onSnooze = {
            PrayerNotificationService.scheduleSnoozeReminder(
              context = applicationContext,
              prayer = prayerEnum ?: PrayerName.DHUHR,
              formattedTime = formattedTime,
              cityName = cityName,
              sound = sound,
              minutes = 5,
              volumePercent = volumePercent,
              language = language,
            )
            dismissAndFinish()
          },
        )
      }
    }
  }

  private fun scheduleAutoDismiss() {
    autoDismissHandler.removeCallbacks(autoDismissRunnable)
    autoDismissHandler.postDelayed(autoDismissRunnable, AUTO_DISMISS_TIMEOUT_MILLIS)
  }

  private fun clearWearAzanAlertIfNeeded() {
    if (!wearAlertActive) return
    wearAlertActive = false
    com.taha.azanquran.wear.WearOsSyncManager.syncAzanPlaybackStateAsync(
      context = applicationContext,
      prayerName = activePrayerDisplay,
      formattedTime = activeFormattedTime,
      isActive = false,
    )
  }

  private fun acquireSafeWakeLock() {
    releaseSafeWakeLock()
    runCatching {
      val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
      wakeLock = pm.newWakeLock(
        PowerManager.PARTIAL_WAKE_LOCK,
        "TahaAzan::FullScreenAzanWakeLock",
      ).apply {
        setReferenceCounted(false)
        // Strict 3-minute upper bound protects battery even if screen is left unattended
        acquire(SAFE_WAKELOCK_TIMEOUT_MILLIS)
      }
    }
  }

  private fun releaseSafeWakeLock() {
    try {
      wakeLock?.let {
        if (it.isHeld) it.release()
      }
    } catch (_: Exception) {
    } finally {
      wakeLock = null
    }
  }

  private fun dismissAndFinish() {
    autoDismissHandler.removeCallbacks(autoDismissRunnable)
    unregisterFlipToSilenceSensor()
    stopAzanAudio()
    AzanPlaybackForegroundService.stop(applicationContext)
    clearWearAzanAlertIfNeeded()
    releaseSafeWakeLock()
    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    if (activeNotificationId >= 0) {
      runCatching {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(activeNotificationId)
      }
    }
    if (!isFinishing && !isDestroyed) {
      finish()
    }
  }

  private fun registerFlipToSilenceSensor() {
    unregisterFlipToSilenceSensor()
    sawNonFaceDownReading = false
    faceDownSampleCount = 0
    val mgr = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
    val acc = mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
    sensorManager = mgr
    accelerometer = acc
    flipListenerRegistered = runCatching {
      mgr.registerListener(this, acc, SensorManager.SENSOR_DELAY_UI)
    }.getOrDefault(false)
  }

  private fun unregisterFlipToSilenceSensor() {
    if (flipListenerRegistered) {
      runCatching { sensorManager?.unregisterListener(this) }
      flipListenerRegistered = false
    }
  }

  override fun onSensorChanged(event: SensorEvent?) {
    if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
    val z = event.values.getOrNull(2) ?: return
    if (z > -4.0f) {
      sawNonFaceDownReading = true
      faceDownSampleCount = 0
      return
    }
    if (sawNonFaceDownReading && z <= -7.5f) {
      faceDownSampleCount += 1
      if (faceDownSampleCount >= 3) {
        silencedByFlipState.value = true
        stopAzanAudio()
        AzanPlaybackForegroundService.stop(applicationContext)
        clearWearAzanAlertIfNeeded()
        unregisterFlipToSilenceSensor()
      }
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

  private fun configureLockScreenWindow() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
      )
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  private fun isCallInProgress(): Boolean {
    // AudioManager.mode detects active/incoming calls and VoIP without requiring READ_PHONE_STATE.
    val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
    val mode = runCatching { am.mode }.getOrDefault(AudioManager.MODE_NORMAL)
    return mode == AudioManager.MODE_IN_CALL ||
      mode == AudioManager.MODE_IN_COMMUNICATION ||
      mode == AudioManager.MODE_RINGTONE
  }

  private fun startAzanAudio(
    sound: AdhanSound,
    customUri: String?,
    fadeIn: Boolean,
    maxVolumeFraction: Float = 1.0f,
  ) {
    stopAzanAudio()
    // Avoid playing Azan over an active phone/VoIP call or incoming ring without READ_PHONE_STATE.
    if (isCallInProgress()) return
    runCatching { QuranRadioPlayer.pauseIfPlaying() }
    QuranMediaPlaybackService.pauseAllQuranPlayback()
    runCatching { WordPronunciationPlayer.stop() }
    val clampedMax = maxVolumeFraction.coerceIn(0f, 1f)
    if (clampedMax <= 0f) return
    val initialVol = if (fadeIn) (0.15f * clampedMax) else clampedMax

    fun startBundledRaw() {
      stopAzanAudio()
      requestAudioFocus()
      runCatching {
        val afd = resources.openRawResourceFd(AzanNotificationHelper.rawResIdFor(sound)) ?: return
        val player = MediaPlayer()
        azanPlayer = player
        afd.use { d ->
          player.setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ALARM)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          player.setDataSource(d.fileDescriptor, d.startOffset, d.length)
          player.setVolume(initialVol, initialVol)
          player.setOnCompletionListener { stopAzanAudio() }
          player.setOnErrorListener { _, _, _ ->
            stopAzanAudio()
            true
          }
          player.prepare()
        }
        if (azanPlayer === player) {
          player.setVolume(initialVol, initialVol)
          player.start()
        }
      }.onFailure {
        stopAzanAudio()
      }
    }

    if (!customUri.isNullOrBlank()) {
      requestAudioFocus()
      val startedCustom = runCatching {
        val player = MediaPlayer()
        azanPlayer = player
        player.setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        player.setDataSource(applicationContext, Uri.parse(customUri))
        player.setVolume(initialVol, initialVol)
        player.setOnPreparedListener { mp ->
          if (azanPlayer === mp) mp.start()
        }
        player.setOnCompletionListener { stopAzanAudio() }
        player.setOnErrorListener { _, _, _ ->
          startBundledRaw()
          true
        }
        player.prepareAsync()
        true
      }.getOrDefault(false)
      if (startedCustom) return
    }

    startBundledRaw()
  }

  private fun alarmAudioAttributes(): AudioAttributes =
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

  private fun requestAudioFocus() {
    val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    if (hasAudioFocus) return
    val result = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
          .setAudioAttributes(alarmAudioAttributes())
          .setWillPauseWhenDucked(false)
          .setOnAudioFocusChangeListener(audioFocusChangeListener)
          .build()
          .also { audioFocusRequest = it }
        am.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        am.requestAudioFocus(
          audioFocusChangeListener,
          AudioManager.STREAM_ALARM,
          AudioManager.AUDIOFOCUS_GAIN,
        )
      }
    }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
    hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
  }

  private fun abandonAudioFocus() {
    val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    if (!hasAudioFocus && audioFocusRequest == null) return
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
      } else {
        @Suppress("DEPRECATION")
        am.abandonAudioFocus(audioFocusChangeListener)
      }
    }
    hasAudioFocus = false
  }

  private fun stopAzanAudio() {
    val player = azanPlayer
    azanPlayer = null
    player?.run {
      runCatching { if (isPlaying) stop() }
      runCatching { release() }
    }
    abandonAudioFocus()
  }

  private fun isHardwareSilenceKey(keyCode: Int): Boolean =
    keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    if (isHardwareSilenceKey(keyCode)) {
      if (!challengeLocked) {
        wearAlertActive = false
        AzanNotificationHelper.silenceAllAzanAlerts(
          context = applicationContext,
          prayerName = activePrayerDisplay,
          formattedTime = activeFormattedTime,
          cancelNotificationId = activeNotificationId,
        )
      }
      // Swallowed either way: while the smart-Fajr challenge is locked the volume panel must not
      // open over the challenge and the Azan must keep playing.
      return true
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
    // Both volume keys are consumed on the way up as well, so releasing the key does not change
    // the stream volume or open the system volume panel under the Azan screen.
    if (isHardwareSilenceKey(keyCode)) return true
    return super.onKeyUp(keyCode, event)
  }

  override fun onDestroy() {
    if (activeInstanceRef?.get() === this) {
      activeInstanceRef = null
    }
    autoDismissHandler.removeCallbacks(autoDismissRunnable)
    unregisterFlipToSilenceSensor()
    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    stopAzanAudio()
    clearWearAzanAlertIfNeeded()
    releaseSafeWakeLock()
    super.onDestroy()
  }

  companion object {
    @Volatile
    private var activeInstanceRef: java.lang.ref.WeakReference<FullScreenAzanActivity>? = null

    fun isVisible(): Boolean {
      val activity = activeInstanceRef?.get() ?: return false
      return !activity.isFinishing && !activity.isDestroyed
    }

    fun silenceActiveIfRunning() {
      val activity = activeInstanceRef?.get() ?: return
      activity.runOnUiThread {
        activity.dismissAndFinish()
      }
    }

    const val SAFE_WAKELOCK_TIMEOUT_MILLIS = 3L * 60L * 1000L
    const val AUTO_DISMISS_TIMEOUT_MILLIS = 5L * 60L * 1000L

    const val EXTRA_PRAYER_NAME = "fs_prayer_name"
    const val EXTRA_FORMATTED_TIME = "fs_formatted_time"
    const val EXTRA_CITY_NAME = "fs_city_name"
    const val EXTRA_SOUND = "fs_sound"
    const val EXTRA_LANGUAGE_CODE = "fs_language_code"
    const val EXTRA_PLAY_AUDIO = "fs_play_audio"
    const val EXTRA_VOLUME_PERCENT = "fs_volume_percent"
    const val EXTRA_NOTIFICATION_ID = "fs_notification_id"
    const val EXTRA_CUSTOM_AZAN_URI = "fs_custom_azan_uri"
    const val EXTRA_FADE_IN = "fs_fade_in"
    const val EXTRA_FLIP_TO_SILENCE = "fs_flip_to_silence"
    const val EXTRA_SMART_FAJR_CHALLENGE = "fs_smart_fajr_challenge"

    private val fajrScene = AzanMosqueScene(
      drawableRes = R.drawable.img_azan_mosque_fajr,
      mosqueNameAr = "المسجد الحرام • فجر",
      mosqueNameEn = "Al-Masjid al-Haram • Fajr",
      accentColor = Color(0xFFFCD34D),
      callTintColor = Color(0xFFFDE68A),
      topScrim = Color(0xCC050505),
      midScrim = Color(0x882C1505),
      bottomScrim = Color(0xEB050505),
    )

    private val dhuhrScene = AzanMosqueScene(
      drawableRes = R.drawable.img_azan_mosque_dhuhr,
      mosqueNameAr = "المسجد النبوي • ظهر",
      mosqueNameEn = "Al-Masjid an-Nabawi • Dhuhr",
      accentColor = Color(0xFFF59E0B),
      callTintColor = Color(0xFFFCD34D),
      topScrim = Color(0xC7050505),
      midScrim = Color(0x80381B06),
      bottomScrim = Color(0xE8050505),
    )

    private val asrScene = AzanMosqueScene(
      drawableRes = R.drawable.img_azan_mosque_asr,
      mosqueNameAr = "المسجد الأقصى • عصر",
      mosqueNameEn = "Al-Aqsa & Dome of the Rock • Asr",
      accentColor = Color(0xFFFCD34D),
      callTintColor = Color(0xFFFDE68A),
      topScrim = Color(0xCC050505),
      midScrim = Color(0x85421F06),
      bottomScrim = Color(0xEB050505),
    )

    private val maghribScene = AzanMosqueScene(
      drawableRes = R.drawable.img_azan_mosque_maghrib,
      mosqueNameAr = "جامع السلطان أحمد • مغرب",
      mosqueNameEn = "Sultan Ahmed Mosque • Maghrib",
      accentColor = Color(0xFFF59E0B),
      callTintColor = Color(0xFFFCD34D),
      topScrim = Color(0xCC050505),
      midScrim = Color(0x8A522406),
      bottomScrim = Color(0xEB050505),
    )

    private val ishaScene = AzanMosqueScene(
      drawableRes = R.drawable.img_azan_mosque_isha,
      mosqueNameAr = "جامع الشيخ زايد • عشاء",
      mosqueNameEn = "Sheikh Zayed Grand Mosque • Isha",
      accentColor = Color(0xFFFCD34D),
      callTintColor = Color(0xFFFDE68A),
      topScrim = Color(0xD4050505),
      midScrim = Color(0x88261205),
      bottomScrim = Color(0xF0050505),
    )

    private val allScenes = listOf(fajrScene, dhuhrScene, asrScene, maghribScene, ishaScene)

    fun mosqueSceneForPrayer(prayer: PrayerName?): AzanMosqueScene = when (prayer) {
      PrayerName.FAJR -> fajrScene
      PrayerName.DHUHR -> dhuhrScene
      PrayerName.ASR -> asrScene
      PrayerName.MAGHRIB -> maghribScene
      PrayerName.ISHA -> ishaScene
      else -> {
        val idx = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) % allScenes.size
        allScenes[idx]
      }
    }

    fun createIntent(
      context: Context,
      prayerName: String,
      formattedTime: String,
      cityName: String,
      soundKey: String,
      languageCode: String,
      playAudio: Boolean = true,
      volumePercent: Int = 100,
      notificationId: Int = -1,
      customAzanUri: String? = null,
      fadeInAzanEnabled: Boolean = true,
      flipToSilenceEnabled: Boolean = true,
      smartFajrChallengeEnabled: Boolean = false,
    ): Intent = Intent(context, FullScreenAzanActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(EXTRA_PRAYER_NAME, prayerName)
      putExtra(EXTRA_FORMATTED_TIME, formattedTime)
      putExtra(EXTRA_CITY_NAME, cityName)
      putExtra(EXTRA_SOUND, soundKey)
      putExtra(EXTRA_LANGUAGE_CODE, languageCode)
      putExtra(EXTRA_PLAY_AUDIO, playAudio)
      putExtra(EXTRA_VOLUME_PERCENT, volumePercent.coerceIn(0, 100))
      putExtra(EXTRA_NOTIFICATION_ID, notificationId)
      if (!customAzanUri.isNullOrBlank()) {
        putExtra(EXTRA_CUSTOM_AZAN_URI, customAzanUri)
      }
      putExtra(EXTRA_FADE_IN, fadeInAzanEnabled)
      putExtra(EXTRA_FLIP_TO_SILENCE, flipToSilenceEnabled)
      putExtra(EXTRA_SMART_FAJR_CHALLENGE, smartFajrChallengeEnabled)
    }
  }
}

@Composable
private fun FullScreenAzanContent(
  appBrand: String,
  prayerDisplay: String,
  formattedTime: String,
  cityName: String,
  voiceLabel: String,
  mosqueScene: AzanMosqueScene,
  isArabic: Boolean,
  canMarkPrayed: Boolean = false,
  fadeIn: Boolean,
  flipToSilenceEnabled: Boolean,
  silencedByFlip: Boolean,
  requireSmartFajrChallenge: Boolean = false,
  autoDismissTotalSeconds: Int,
  intentGeneration: Int = 0,
  onFadeStep: (Float) -> Unit,
  onChallengeSolved: () -> Unit = {},
  onMarkPrayed: () -> Unit = {},
  onDismiss: () -> Unit,
  onSnooze: () -> Unit,
) {
  var remainingSeconds by remember(autoDismissTotalSeconds, intentGeneration) {
    mutableIntStateOf(autoDismissTotalSeconds.coerceAtLeast(0))
  }
  var challengeUnlocked by remember(requireSmartFajrChallenge, intentGeneration) {
    mutableStateOf(!requireSmartFajrChallenge)
  }

  BackHandler(enabled = !challengeUnlocked) {}

  LaunchedEffect(fadeIn, intentGeneration) {
    if (fadeIn) {
      for (step in 2..10) {
        delay(800L)
        onFadeStep(step / 10f)
      }
    }
  }

  LaunchedEffect(autoDismissTotalSeconds, intentGeneration) {
    while (remainingSeconds > 0) {
      delay(1000L)
      remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
    }
  }

  val countdownFormatted = remember(remainingSeconds) {
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    String.format(Locale.US, "%d:%02d", mins, secs)
  }

  val textShadow = remember {
    Shadow(
      color = Color(0xB3000000),
      offset = Offset(0f, 3f),
      blurRadius = 10f,
    )
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // Full-bleed mosque photography background unique to each prayer
    Image(
      painter = painterResource(id = mosqueScene.drawableRes),
      contentDescription = if (isArabic) mosqueScene.mosqueNameAr else mosqueScene.mosqueNameEn,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .testTag("fullscreen_azan_mosque_bg"),
    )

    // Atmospheric scrim preserving mosque visibility while ensuring crisp text contrast
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colorStops = arrayOf(
              0.0f to mosqueScene.topScrim,
              0.42f to mosqueScene.midScrim,
              0.72f to Color(0x99000000),
              1.0f to mosqueScene.bottomScrim,
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top brand & mosque landmark pills
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color(0x66000000),
          border = BorderStroke(1.dp, mosqueScene.accentColor.copy(alpha = 0.55f)),
        ) {
          Text(
            text = appBrand,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = mosqueScene.accentColor,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = Color(0x4D000000),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Mosque,
              contentDescription = null,
              tint = mosqueScene.accentColor,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (isArabic) mosqueScene.mosqueNameAr else mosqueScene.mosqueNameEn,
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.92f),
              modifier = Modifier.testTag("fullscreen_azan_mosque_label"),
            )
          }
        }
      }

      // Center OLED royal black frosted glass panel with glowing amber sunset border
      Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color(0xCC120F0C),
        border = BorderStroke(
          width = 1.4.dp,
          brush = Brush.verticalGradient(
            colors = listOf(
              Color(0xD9FCD34D),
              Color(0x66F59E0B),
              Color(0xB3D97706),
            )
          ),
        ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.bg_arabesque_pattern),
            contentDescription = null,
            modifier = Modifier
              .align(Alignment.Center)
              .size(210.dp),
            alpha = 0.14f,
          )
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = Color(0x99241405),
              border = BorderStroke(1.5.dp, Color(0xCCF59E0B)),
              modifier = Modifier.size(78.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Mosque,
                  contentDescription = null,
                  tint = Color(0xFFFCD34D),
                  modifier = Modifier.size(38.dp),
                )
              }
            }
            Text(
              text = "حَيَّ عَلَى الصَّلَاةِ • حَيَّ عَلَى الْفَلَاحِ",
              style = MaterialTheme.typography.titleMedium.copy(shadow = textShadow),
              color = mosqueScene.callTintColor,
              textAlign = TextAlign.Center,
            )
            Text(
              text = prayerDisplay,
              style = MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Bold,
                shadow = textShadow,
              ),
              color = Color(0xFFFAF7F2),
              textAlign = TextAlign.Center,
            )
            if (formattedTime.isNotBlank()) {
              Text(
                text = formattedTime,
                style = MaterialTheme.typography.displayLarge.copy(
                  fontWeight = FontWeight.ExtraBold,
                  shadow = textShadow,
                ),
                color = Color(0xFFFCD34D),
              )
            }
            if (cityName.isNotBlank()) {
              Text(
                text = "$cityName • $voiceLabel",
                style = MaterialTheme.typography.bodyLarge.copy(shadow = textShadow),
                color = Color(0xFFFAF7F2).copy(alpha = 0.90f),
                textAlign = TextAlign.Center,
              )
            }
            Text(
              text = when {
                !challengeUnlocked ->
                  if (isArabic) "تحدي الاستيقاظ للفجر نشط — أجب عن المسألة أو اقرأ الذكر لإيقاف المنبه"
                  else "Smart Fajr Challenge active — solve the puzzle or recite dhikr to stop"
                silencedByFlip -> if (isArabic) "تم كتم صوت الأذان بقلب الهاتف" else "Azan silenced by flipping phone"
                flipToSilenceEnabled -> if (isArabic) "اضغط زر الصوت أو اقلب الهاتف لكتم الأذان" else "Press volume button or flip phone to silence"
                else -> if (isArabic) "اضغط زر خفض الصوت لكتم الأذان" else "Press volume button anytime to silence"
              },
              style = MaterialTheme.typography.labelMedium,
              color = if (silencedByFlip || !challengeUnlocked) Color(0xFFFCD34D) else Color(0xFFA8A29E),
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("fullscreen_azan_silence_hint"),
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = Color(0x9914100C),
              border = BorderStroke(0.8.dp, Color(0x66F59E0B)),
            ) {
              Row(
                modifier = Modifier
                  .padding(horizontal = 14.dp, vertical = 6.dp)
                  .testTag("fullscreen_azan_auto_dismiss_hint"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Timer,
                  contentDescription = null,
                  tint = Color(0xFFF59E0B),
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = if (isArabic) {
                    "تختفي تلقائياً خلال $countdownFormatted"
                  } else {
                    "Auto-dismisses in $countdownFormatted"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFFAF7F2).copy(alpha = 0.90f),
                )
              }
            }
          }
        }
      }

      if (requireSmartFajrChallenge) {
        Spacer(Modifier.height(12.dp))
        SmartFajrChallengePanel(
          isArabic = isArabic,
          isUnlocked = challengeUnlocked,
          onUnlock = {
            if (!challengeUnlocked) {
              challengeUnlocked = true
              onChallengeSolved()
            }
          },
        )
      }

      Spacer(Modifier.height(12.dp))

      // Bottom obsidian & luminous amber pill action controls
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!challengeUnlocked) {
          Text(
            text = if (isArabic) {
              "🔒 الأزرار مقفلة حتى إتمام تحدي الاستيقاظ لصلاة الفجر"
            } else {
              "🔒 Controls locked until Smart Fajr Awakening Challenge is completed"
            },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color(0xFFFDE68A),
            textAlign = TextAlign.Center,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("fajr_challenge_lock_banner"),
          )
        }
        if (canMarkPrayed) {
          OutlinedButton(
            onClick = onMarkPrayed,
            enabled = challengeUnlocked,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("fullscreen_azan_mark_prayed"),
            border = BorderStroke(
              1.2.dp,
              if (challengeUnlocked) Color(0xCC34D399) else Color(0x4434D399),
            ),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = Color(0xB80A1F18),
              contentColor = Color(0xFF6EE7B7),
              disabledContainerColor = Color(0x550A1F18),
              disabledContentColor = Color(0x666EE7B7),
            ),
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isArabic) "تم أداء الصلاة ✓ (تسجيل في السجل)" else "Prayed ✓ (Log Prayer)",
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onSnooze,
            enabled = challengeUnlocked,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1f)
              .height(56.dp)
              .testTag("fullscreen_azan_snooze"),
            border = BorderStroke(
              1.3.dp,
              if (challengeUnlocked) Color(0xCCF59E0B) else Color(0x44F59E0B),
            ),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = Color(0xB814100C),
              contentColor = Color(0xFFFCD34D),
              disabledContainerColor = Color(0x5514100C),
              disabledContentColor = Color(0x66FCD34D),
            ),
          ) {
            Icon(Icons.Default.Snooze, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isArabic) "تأجيل ٥ د" else "Snooze 5m", maxLines = 1)
          }
          Button(
            onClick = onDismiss,
            enabled = challengeUnlocked,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1.35f)
              .height(56.dp)
              .testTag("fullscreen_azan_dismiss"),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFFF59E0B),
              contentColor = Color(0xFF1A0F00),
              disabledContainerColor = Color(0x44F59E0B),
              disabledContentColor = Color(0x88FAF7F2),
            ),
          ) {
            Icon(Icons.Default.NotificationsOff, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isArabic) "إيقاف الأذان" else "Dismiss Azan", fontWeight = FontWeight.Bold, maxLines = 1)
          }
        }
      }
    }
  }
}

private enum class FajrChallengeMode { MATH, DHIKR }

@Composable
private fun SmartFajrChallengePanel(
  isArabic: Boolean,
  isUnlocked: Boolean,
  onUnlock: () -> Unit,
) {
  var mode by remember { mutableStateOf(FajrChallengeMode.MATH) }
  var problem by remember { mutableStateOf(SmartFajrChallengeHelper.generateMathProblem()) }
  var wrongAnswerAttempted by remember { mutableStateOf(false) }
  var dhikrTapCount by remember { mutableIntStateOf(0) }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color(0xE014100C),
    border = BorderStroke(
      1.3.dp,
      if (isUnlocked) Color(0xCC34D399) else Color(0xCCF59E0B),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("smart_fajr_challenge_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
            contentDescription = null,
            tint = if (isUnlocked) Color(0xFF6EE7B7) else Color(0xFFFCD34D),
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (isUnlocked) {
              if (isArabic) "تم فتح الإيقاف بنجاح ✓" else "Challenge Completed ✓"
            } else {
              if (isArabic) "تحدي الاستيقاظ لصلاة الفجر" else "Smart Fajr Awakening Challenge"
            },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isUnlocked) Color(0xFF6EE7B7) else Color(0xFFFCD34D),
          )
        }
        if (!isUnlocked && mode == FajrChallengeMode.MATH) {
          IconButton(
            onClick = {
              problem = SmartFajrChallengeHelper.generateMathProblem()
              wrongAnswerAttempted = false
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("fajr_challenge_refresh_question"),
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = if (isArabic) "مسألة جديدة" else "New Question",
              tint = Color(0xFFFCD34D),
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      if (!isUnlocked) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = mode == FajrChallengeMode.MATH,
            onClick = { mode = FajrChallengeMode.MATH },
            label = {
              Text(
                text = if (isArabic) "مسألة حسابية" else "Math Puzzle",
                maxLines = 1,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = Color(0x4DF59E0B),
              selectedLabelColor = Color(0xFFFDE68A),
              labelColor = Color(0xFFD6D3D1),
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("fajr_challenge_tab_math"),
          )
          FilterChip(
            selected = mode == FajrChallengeMode.DHIKR,
            onClick = { mode = FajrChallengeMode.DHIKR },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
            },
            label = {
              Text(
                text = if (isArabic) "ذكر الاستيقاظ" else "Wake-up Dhikr",
                maxLines = 1,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = Color(0x4DF59E0B),
              selectedLabelColor = Color(0xFFFDE68A),
              selectedLeadingIconColor = Color(0xFFFDE68A),
              labelColor = Color(0xFFD6D3D1),
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("fajr_challenge_tab_dhikr"),
          )
        }

        if (mode == FajrChallengeMode.MATH) {
          Text(
            text = problem.questionLabel,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = Color(0xFFFAF7F2),
            modifier = Modifier.testTag("fajr_challenge_question"),
          )
          if (wrongAnswerAttempted) {
            Text(
              text = if (isArabic) "إجابة غير صحيحة — جرّب المسألة الجديدة" else "Incorrect — try the new question",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFFCA5A5),
              modifier = Modifier.testTag("fajr_challenge_error"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            problem.options.forEachIndexed { idx, option ->
              FilledTonalButton(
                onClick = {
                  if (option == problem.answer) {
                    wrongAnswerAttempted = false
                    onUnlock()
                  } else {
                    wrongAnswerAttempted = true
                    problem = SmartFajrChallengeHelper.generateMathProblem()
                  }
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                  containerColor = Color(0x3DF59E0B),
                  contentColor = Color(0xFFFDE68A),
                ),
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("fajr_challenge_option_$idx"),
              ) {
                Text(
                  text = option.toString(),
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
              }
            }
          }
        } else {
          Text(
            text = SmartFajrChallengeHelper.WAKE_UP_DHIKR_AR,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFFFDE68A),
            textAlign = TextAlign.Center,
          )
          if (!isArabic) {
            Text(
              text = SmartFajrChallengeHelper.WAKE_UP_DHIKR_EN,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFD6D3D1),
              textAlign = TextAlign.Center,
            )
          }
          Button(
            onClick = {
              val next = dhikrTapCount + 1
              dhikrTapCount = next
              if (next >= SmartFajrChallengeHelper.DHIKR_REQUIRED_TAPS) {
                onUnlock()
              }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFFF59E0B),
              contentColor = Color(0xFF1A0F00),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("fajr_challenge_dhikr_tap_button"),
          ) {
            Text(
              text = if (isArabic) {
                "قرأت ذكر الاستيقاظ ($dhikrTapCount / ${SmartFajrChallengeHelper.DHIKR_REQUIRED_TAPS})"
              } else {
                "I Recited Wake-up Dhikr ($dhikrTapCount / ${SmartFajrChallengeHelper.DHIKR_REQUIRED_TAPS})"
              },
              fontWeight = FontWeight.Bold,
            )
          }
        }
      } else {
        Text(
          text = if (isArabic) {
            "تقبّل الله طاعتك! يمكنك الآن إيقاف المنبه أو تسجيل الصلاة"
          } else {
            "Masha'Allah! You can now dismiss the alarm or log Fajr prayer"
          },
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFFA7F3D0),
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
