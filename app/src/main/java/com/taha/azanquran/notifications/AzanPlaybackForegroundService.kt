package com.taha.azanquran.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.audio.QuranMediaPlaybackService
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.audio.WordPronunciationPlayer
import com.taha.azanquran.diagnostics.AppCrashReporter
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.localization.stringsFor
import java.io.File
import java.io.FileInputStream

/**
 * Play-compliant foreground service (`foregroundServiceType="mediaPlayback"`) dedicated to
 * uninterrupted Azan playback under Android 13–15 Doze and OEM battery restrictions.
 *
 * Features:
 * - Acquires a timed `PARTIAL_WAKE_LOCK` (auto-released on completion or 5-minute safety timeout).
 * - Uses `AudioAttributes.USAGE_ALARM` + `CONTENT_TYPE_SONIFICATION`.
 * - Supports progressive fade-in volume ramp, custom Azan URI with bundled raw fallback,
 *   and accelerometer flip-to-silence.
 * - Exposes one-tap Stop Azan, Snooze 5m, and "Prayed ✓" notification actions.
 */
class AzanPlaybackForegroundService : Service(), SensorEventListener {

  private var mediaPlayer: MediaPlayer? = null
  private var wakeLock: PowerManager.WakeLock? = null
  private var audioFocusRequest: AudioFocusRequest? = null
  private var hasAudioFocus: Boolean = false
  private var mediaSession: MediaSession? = null
  internal val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
    handleAudioFocusChange(focusChange)
  }
  private var sensorManager: SensorManager? = null
  private var flipListenerRegistered: Boolean = false
  private var sawNonFaceDown: Boolean = false
  private var faceDownSamples: Int = 0
  private val handler = Handler(Looper.getMainLooper())
  private var fadeRunnable: Runnable? = null
  private var fadeOutRunnable: Runnable? = null
  private var activePrayerDisplay: String = ""
  private var activeFormattedTime: String = ""
  private var wearAlertActive: Boolean = false
  private var smartFajrChallengeLocked: Boolean = false
  private var screenOffReceiver: BroadcastReceiver? = null
  private var volumeKeyReceiver: BroadcastReceiver? = null
  private var volumeContentObserver: ContentObserver? = null
  private var volumeBaselineRunnable: Runnable? = null
  private var volumePollRunnable: Runnable? = null
  private var volumeBaseline: Map<Int, Int> = emptyMap()
  private var ringerModeAtBaseline: Int = -1
  private var screenOnAtElapsed: Long = 0L
  private var wasScreenOffAtStart: Boolean = false
  private var pausedByTransientFocus: Boolean = false
  private var stoppedByUser: Boolean = false
  private var pausedPositionMs: Int = 0
  private var pausedDurationMs: Int = 0
  private var pausedAtElapsedMs: Long = 0L
  private var savedAzanVolume: Float = 1f
  private var savedAlarmStreamVolume: Int = -1
  private var activeMaxVolume: Float = 1f

  private val safetyTimeoutRunnable = Runnable {
    stopPlaybackAndSelf()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP_AZAN -> {
        stopPlaybackAndSelf(userInitiated = true)
        return START_NOT_STICKY
      }
      ACTION_SNOOZE_AZAN -> {
        val rawPrayer = intent.getStringExtra(EXTRA_PRAYER_ENUM) ?: PrayerName.DHUHR.name
        val prayer = PrayerName.entries.firstOrNull {
          it.name.equals(rawPrayer, ignoreCase = true) || it.key.equals(rawPrayer, ignoreCase = true)
        } ?: PrayerName.DHUHR
        val formattedTime = intent.getStringExtra(EXTRA_FORMATTED_TIME).orEmpty()
        val cityName = intent.getStringExtra(EXTRA_CITY_NAME).orEmpty()
        val sound = AdhanSound.fromKey(intent.getStringExtra(EXTRA_SOUND))
        val volumePercent = intent.getIntExtra(EXTRA_VOLUME_PERCENT, 100).coerceIn(0, 100)
        val language = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
        PrayerNotificationService.scheduleSnoozeReminder(
          context = applicationContext,
          prayer = prayer,
          formattedTime = formattedTime,
          cityName = cityName,
          sound = sound,
          minutes = 5,
          volumePercent = volumePercent,
          language = language,
        )
        stopPlaybackAndSelf(userInitiated = true)
        return START_NOT_STICKY
      }
      ACTION_START_AZAN -> {
        val prayerDisplay = intent.getStringExtra(EXTRA_PRAYER_DISPLAY) ?: "Prayer"
        val prayerEnumName = intent.getStringExtra(EXTRA_PRAYER_ENUM)
        val formattedTime = intent.getStringExtra(EXTRA_FORMATTED_TIME).orEmpty()
        val cityName = intent.getStringExtra(EXTRA_CITY_NAME).orEmpty()
        val sound = AdhanSound.fromKey(intent.getStringExtra(EXTRA_SOUND))
        val soundLabel = intent.getStringExtra(EXTRA_SOUND_LABEL).orEmpty()
        val language = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANGUAGE_CODE))
        val volumePercent = intent.getIntExtra(EXTRA_VOLUME_PERCENT, 100).coerceIn(0, 100)
        val customAzanUri = intent.getStringExtra(EXTRA_CUSTOM_AZAN_URI)
        val fadeInEnabled = intent.getBooleanExtra(EXTRA_FADE_IN, true)
        val flipToSilenceEnabled = intent.getBooleanExtra(EXTRA_FLIP_TO_SILENCE, true)
        val openFullScreenOnTap = intent.getBooleanExtra(EXTRA_OPEN_FULL_SCREEN_ON_TAP, false)
        val smartFajrChallengeEnabled = intent.getBooleanExtra(EXTRA_SMART_FAJR_CHALLENGE, false)
        val offsetMinutes = intent.getIntExtra(EXTRA_OFFSET_MINUTES, 0)
        val parsedPrayer = prayerEnumName?.let { raw ->
          PrayerName.entries.firstOrNull {
            it.name.equals(raw, ignoreCase = true) || it.key.equals(raw, ignoreCase = true)
          }
        }
        val enforceFajrChallenge = SmartFajrChallengeHelper.isChallengeRequired(
          prayer = parsedPrayer,
          smartFajrChallengeEnabled = smartFajrChallengeEnabled,
        )

        val notification = buildAzanNotification(
          prayerDisplay = prayerDisplay,
          prayerEnumName = prayerEnumName,
          formattedTime = formattedTime,
          cityName = cityName,
          sound = sound,
          soundLabel = soundLabel,
          language = language,
          volumePercent = volumePercent,
          customAzanUri = customAzanUri,
          fadeInEnabled = fadeInEnabled,
          flipToSilenceEnabled = flipToSilenceEnabled,
          openFullScreenOnTap = openFullScreenOnTap || enforceFajrChallenge,
          smartFajrChallengeEnabled = enforceFajrChallenge,
          offsetMinutes = offsetMinutes,
        )
        if (!startForegroundSafe(notification)) {
          postFallbackPrayerNotification(
            prayerDisplay = prayerDisplay,
            prayerEnum = parsedPrayer,
            formattedTime = formattedTime,
            cityName = cityName,
            sound = sound,
            soundLabel = soundLabel,
            language = language,
            offsetMinutes = offsetMinutes,
          )
          return START_NOT_STICKY
        }
        activePrayerDisplay = prayerDisplay
        activeFormattedTime = formattedTime
        isActivePlayback = true
        wearAlertActive = true
        activateMediaSession()
        com.taha.azanquran.wear.WearOsSyncManager.syncAzanPlaybackStateAsync(
          context = applicationContext,
          prayerName = prayerDisplay,
          formattedTime = formattedTime,
          isActive = true,
        )
        com.taha.azanquran.wear.SmartwatchBridgeManager.postAzanWatchMirrorAlertIfEnabled(
          context = applicationContext,
          prayerDisplay = prayerDisplay,
          formattedTime = formattedTime,
          cityName = cityName,
          language = language,
          prayerEnum = parsedPrayer,
          requireSmartFajrChallenge = enforceFajrChallenge,
        )
        startAzanPlayback(
          sound = sound,
          customUri = customAzanUri,
          volumePercent = volumePercent,
          fadeInEnabled = fadeInEnabled,
          flipToSilenceEnabled = flipToSilenceEnabled,
          smartFajrChallengeLocked = enforceFajrChallenge,
        )
      }
      else -> {
        stopPlaybackAndSelf()
      }
    }
    return START_NOT_STICKY
  }

  private fun startForegroundSafe(notification: Notification): Boolean {
    ensureChannel(this)
    val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
    } else {
      0
    }
    return runCatching {
      androidx.core.app.ServiceCompat.startForeground(
        this,
        NOTIFICATION_ID,
        notification,
        serviceType,
      )
      true
    }.onFailure { error ->
      AppCrashReporter.recordNonFatal(applicationContext, "AzanPlaybackForegroundService.startForeground", error)
      stopPlaybackAndSelf()
    }.getOrDefault(false)
  }

  private fun postFallbackPrayerNotification(
    prayerDisplay: String,
    prayerEnum: PrayerName?,
    formattedTime: String,
    cityName: String,
    sound: AdhanSound,
    soundLabel: String,
    language: AppLanguage,
    offsetMinutes: Int,
  ) {
    runCatching {
      AzanNotificationHelper.ensureChannels(applicationContext)
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val isAr = language == AppLanguage.AR || language == AppLanguage.UR
      val appBrand = stringsFor(language).appName
      val voiceSuffix = if (soundLabel.isNotBlank()) " • $soundLabel" else ""
      val body = when {
        offsetMinutes > 0 && isAr ->
          "متبقي $offsetMinutes د على صلاة $prayerDisplay ($formattedTime) • $cityName$voiceSuffix"
        offsetMinutes > 0 ->
          "$prayerDisplay in $offsetMinutes min ($formattedTime) • $cityName$voiceSuffix"
        isAr ->
          "حان الآن وقت صلاة $prayerDisplay ($formattedTime) • $cityName$voiceSuffix"
        else ->
          "It is time for $prayerDisplay ($formattedTime) • $cityName$voiceSuffix"
      }
      val openPending = PendingIntent.getActivity(
        this,
        3290,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      val channelId = AzanNotificationHelper.channelIdFor(
        com.taha.azanquran.domain.model.AlertMode.FULL_ADHAN,
        sound,
      )
      val fallbackNotif = NotificationCompat.Builder(this, channelId)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle("$appBrand • $prayerDisplay")
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setAutoCancel(true)
        .setContentIntent(openPending)
        .build()
      val fallbackId = prayerEnum?.let { 2100 + it.ordinal } ?: FALLBACK_NOTIFICATION_ID
      nm.notify(fallbackId, fallbackNotif)
    }
  }

  private fun startAzanPlayback(
    sound: AdhanSound,
    customUri: String?,
    volumePercent: Int,
    fadeInEnabled: Boolean,
    flipToSilenceEnabled: Boolean,
    smartFajrChallengeLocked: Boolean,
  ) {
    releaseMediaOnly()
    cancelFade()
    val maxVol = volumePercent.coerceIn(0, 100) / 100f
    // Avoid playing Azan over an active phone/VoIP call or incoming ring without READ_PHONE_STATE.
    if (isCallInProgress() || maxVol <= 0f) {
      stopPlaybackAndSelf()
      return
    }
    this.smartFajrChallengeLocked = smartFajrChallengeLocked
    this.stoppedByUser = false
    this.pausedByTransientFocus = false
    this.pausedPositionMs = 0
    this.pausedDurationMs = 0
    this.pausedAtElapsedMs = 0L
    this.activeMaxVolume = maxVol
    this.savedAzanVolume = maxVol
    this.savedAlarmStreamVolume = -1
    stopInternalAppAudio()
    handler.removeCallbacks(safetyTimeoutRunnable)
    handler.postDelayed(safetyTimeoutRunnable, MAX_AZAN_DURATION_MILLIS)

    val initialVol = if (fadeInEnabled) (0.18f * maxVol) else maxVol

    requestAudioFocus()
    acquireWakeLock()
    if (flipToSilenceEnabled && !smartFajrChallengeLocked) {
      registerFlipSensor()
    } else {
      unregisterFlipSensor()
    }
    // The smart-Fajr challenge must not be bypassed with hardware keys (volume or power button),
    // so the silence listeners are only registered once the challenge is unlocked.
    registerAzanSilenceListeners(hardwareKeySilenceEnabled = !smartFajrChallengeLocked)

    if (!customUri.isNullOrBlank()) {
      val startedCustom = runCatching {
        val parsedUri = customUri.toUri()
        val isFileUri = customUri.startsWith("file://", ignoreCase = true)
        val localFile = if (isFileUri) parsedUri.path?.let(::File) else null
        if (isFileUri && (localFile == null || !localFile.exists() || !localFile.isFile)) {
          return@runCatching false
        }
        val player = MediaPlayer()
        mediaPlayer = player
        player.setAudioAttributes(alarmAudioAttributes())
        if (localFile != null) {
          FileInputStream(localFile).use { fis ->
            player.setDataSource(fis.fd)
          }
        } else {
          player.setDataSource(applicationContext, parsedUri)
        }
        player.setVolume(initialVol, initialVol)
        player.setOnPreparedListener { mp ->
          if (mediaPlayer === mp) {
            mp.start()
            if (fadeInEnabled) scheduleFadeIn(mp, maxVol)
          }
        }
        player.setOnCompletionListener { stopPlaybackAndSelf() }
        player.setOnErrorListener { _, _, _ ->
          startBundledRaw(sound, initialVol, maxVol, fadeInEnabled)
          true
        }
        player.prepareAsync()
        true
      }.getOrDefault(false)
      if (startedCustom) return
    }

    startBundledRaw(sound, initialVol, maxVol, fadeInEnabled)
  }

  private fun startBundledRaw(
    sound: AdhanSound,
    initialVol: Float,
    maxVol: Float,
    fadeInEnabled: Boolean,
  ) {
    releaseMediaOnly()
    requestAudioFocus()
    runCatching {
      val afd = resources.openRawResourceFd(AzanNotificationHelper.rawResIdFor(sound))
        ?: run {
          stopPlaybackAndSelf()
          return
        }
      val player = MediaPlayer()
      mediaPlayer = player
      val effectiveFadeIn = fadeInEnabled && sound != AdhanSound.TWO_TAKBEERS
      val startVol = if (effectiveFadeIn) initialVol else maxVol
      afd.use { d ->
        player.setAudioAttributes(alarmAudioAttributes())
        player.setDataSource(d.fileDescriptor, d.startOffset, d.length)
        player.setVolume(startVol, startVol)
        player.setOnCompletionListener { stopPlaybackAndSelf() }
        player.setOnErrorListener { _, _, _ ->
          stopPlaybackAndSelf()
          true
        }
        player.prepare()
      }
      if (mediaPlayer === player) {
        player.setVolume(startVol, startVol)
        player.start()
        if (effectiveFadeIn) scheduleFadeIn(player, maxVol)
        if (sound == AdhanSound.TWO_TAKBEERS) scheduleShortFadeOut(player, maxVol)
      }
    }.onFailure { err ->
      AppCrashReporter.recordNonFatal(applicationContext, "AzanForegroundPlayback", err)
      stopPlaybackAndSelf()
    }
  }

  private fun scheduleFadeIn(player: MediaPlayer, maxVol: Float) {
    cancelFade()
    var step = 2
    val runnable = object : Runnable {
      override fun run() {
        if (mediaPlayer !== player) return
        val vol = ((step / 10f) * maxVol).coerceIn(0f, 1f)
        savedAzanVolume = vol
        runCatching { player.setVolume(vol, vol) }
        if (step < 10) {
          step += 1
          handler.postDelayed(this, 800L)
        }
      }
    }
    fadeRunnable = runnable
    handler.postDelayed(runnable, 800L)
  }

  private fun scheduleShortFadeOut(player: MediaPlayer, maxVol: Float) {
    fadeOutRunnable?.let { handler.removeCallbacks(it) }
    fadeOutRunnable = null
    val durationMs = runCatching { player.duration }.getOrDefault(0)
    if (durationMs <= 800) return
    val fadeWindowMs = 300L
    val fadeSteps = 6
    val stepDelayMs = fadeWindowMs / fadeSteps
    val startDelayMs = (durationMs - fadeWindowMs).coerceAtLeast(0L)
    var step = 1
    val runnable = object : Runnable {
      override fun run() {
        if (mediaPlayer !== player) return
        val factor = ((fadeSteps - step).toFloat() / fadeSteps.toFloat()).coerceIn(0f, 1f)
        val vol = (maxVol * factor).coerceIn(0f, 1f)
        runCatching { player.setVolume(vol, vol) }
        if (step < fadeSteps) {
          step += 1
          handler.postDelayed(this, stepDelayMs)
        }
      }
    }
    fadeOutRunnable = runnable
    handler.postDelayed(runnable, startDelayMs)
  }

  private fun cancelFade() {
    fadeRunnable?.let { handler.removeCallbacks(it) }
    fadeRunnable = null
    fadeOutRunnable?.let { handler.removeCallbacks(it) }
    fadeOutRunnable = null
  }

  internal fun stopInternalAppAudio() {
    // Pause Quran radio explicitly before playback starts because ExoPlayer's own focus loss reacts slightly later.
    runCatching { QuranRadioPlayer.pauseIfPlaying() }
    runCatching { QuranMediaPlaybackService.pauseAllQuranPlayback() }
    runCatching { WordPronunciationPlayer.stop() }
  }

  private fun isCallInProgress(): Boolean {
    // AudioManager.mode detects active/incoming calls and VoIP without requiring READ_PHONE_STATE.
    val mode = runCatching { audioManager()?.mode ?: AudioManager.MODE_NORMAL }.getOrDefault(AudioManager.MODE_NORMAL)
    return mode == AudioManager.MODE_IN_CALL ||
      mode == AudioManager.MODE_IN_COMMUNICATION ||
      mode == AudioManager.MODE_RINGTONE
  }

  internal fun handleAudioFocusChange(focusChange: Int) {
    val action = actionForAudioFocusChange(
      focusChange = focusChange,
      smartFajrChallengeLocked = smartFajrChallengeLocked,
      callInProgress = isCallInProgress(),
    )
    when (action) {
      AudioFocusAction.STOP -> stopPlaybackAndSelf()
      AudioFocusAction.PAUSE -> pauseForTransientAudioFocus()
      AudioFocusAction.RESUME -> resumeFromTransientAudioFocus()
      AudioFocusAction.NONE -> Unit
    }
  }

  private fun pauseForTransientAudioFocus() {
    val player = mediaPlayer
    if (!stoppedByUser && !pausedByTransientFocus && player != null) {
      val posMs = runCatching { player.currentPosition }.getOrDefault(0).coerceAtLeast(0)
      val durationMs = runCatching { player.duration }.getOrDefault(0).coerceAtLeast(0)
      if (durationMs > 0 && posMs >= durationMs - AZAN_END_TOLERANCE_MILLIS) {
        stopPlaybackAndSelf()
      } else {
        pausedPositionMs = posMs
        pausedDurationMs = durationMs
        pausedAtElapsedMs = SystemClock.elapsedRealtime()
        savedAlarmStreamVolume = currentStreamVolume(AudioManager.STREAM_ALARM)
        cancelFade()
        handler.removeCallbacks(safetyTimeoutRunnable)
        val paused = runCatching {
          if (player.isPlaying) {
            player.pause()
          }
          true
        }.getOrDefault(false)
        if (paused) {
          pausedByTransientFocus = true
        } else {
          stopPlaybackAndSelf()
        }
      }
    }
  }

  private fun resumeFromTransientAudioFocus() {
    if (pausedByTransientFocus) {
      val shouldResume = shouldResumeAfterTransientPause(
        TransientResumeState(
          pausedByTransientFocus = pausedByTransientFocus,
          stoppedByUser = stoppedByUser,
          pausedPositionMs = pausedPositionMs,
          durationMs = pausedDurationMs,
          pausedAtElapsedMs = pausedAtElapsedMs,
          nowElapsedMs = SystemClock.elapsedRealtime(),
        ),
      )
      val player = mediaPlayer
      pausedByTransientFocus = false
      if (!shouldResume || player == null) {
        stopPlaybackAndSelf()
      } else {
        performTransientResume(player)
      }
    }
  }

  private fun performTransientResume(player: MediaPlayer) {
    val resumeAlarmVol = savedAlarmStreamVolume
    if (resumeAlarmVol >= 0) {
      runCatching {
        val am = audioManager()
        if (am != null && am.getStreamVolume(AudioManager.STREAM_ALARM) != resumeAlarmVol) {
          am.setStreamVolume(AudioManager.STREAM_ALARM, resumeAlarmVol, 0)
        }
      }
    }
    val resumeVol = savedAzanVolume.coerceIn(0f, activeMaxVolume.coerceIn(0f, 1f))
    val remainingSafetyMs = if (pausedDurationMs > 0) {
      (pausedDurationMs - pausedPositionMs + 5_000L).coerceIn(5_000L, MAX_AZAN_DURATION_MILLIS)
    } else {
      MAX_AZAN_DURATION_MILLIS
    }
    val resumed = runCatching {
      player.setVolume(resumeVol, resumeVol)
      player.seekTo(pausedPositionMs.coerceAtLeast(0))
      player.start()
      true
    }.getOrDefault(false)
    if (!resumed) {
      stopPlaybackAndSelf()
    } else {
      captureVolumeBaseline()
      handler.removeCallbacks(safetyTimeoutRunnable)
      handler.postDelayed(safetyTimeoutRunnable, remainingSafetyMs)
    }
  }

  internal fun alarmAudioAttributes(): AudioAttributes =
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
      .build()

  private fun buildAzanNotification(
    prayerDisplay: String,
    prayerEnumName: String?,
    formattedTime: String,
    cityName: String,
    sound: AdhanSound,
    soundLabel: String,
    language: AppLanguage,
    volumePercent: Int,
    customAzanUri: String? = null,
    fadeInEnabled: Boolean = true,
    flipToSilenceEnabled: Boolean = true,
    openFullScreenOnTap: Boolean = false,
    smartFajrChallengeEnabled: Boolean = false,
    offsetMinutes: Int = 0,
  ): Notification {
    ensureChannel(this)
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    val appBrand = stringsFor(language).appName
    val prayerEnum = prayerEnumName?.let { raw ->
      PrayerName.entries.firstOrNull {
        it.name.equals(raw, ignoreCase = true) || it.key.equals(raw, ignoreCase = true)
      }
    }
    val enforceFajrChallenge = SmartFajrChallengeHelper.isChallengeRequired(
      prayer = prayerEnum,
      smartFajrChallengeEnabled = smartFajrChallengeEnabled,
    )
    val voiceSuffix = if (soundLabel.isNotBlank()) " • $soundLabel" else ""
    val body = when {
      offsetMinutes > 0 && isAr ->
        "متبقي $offsetMinutes د على صلاة $prayerDisplay ($formattedTime) • $cityName$voiceSuffix"
      offsetMinutes > 0 ->
        "$prayerDisplay in $offsetMinutes min ($formattedTime) • $cityName$voiceSuffix"
      isAr ->
        "حان الآن وقت صلاة $prayerDisplay ($formattedTime) • $cityName$voiceSuffix"
      else ->
        "It is time for $prayerDisplay ($formattedTime) • $cityName$voiceSuffix"
    }

    val fullScreenChallengeIntent = FullScreenAzanActivity.createIntent(
      context = this,
      prayerName = prayerEnum?.name ?: prayerDisplay,
      formattedTime = formattedTime,
      cityName = cityName,
      soundKey = sound.key,
      languageCode = language.code,
      playAudio = volumePercent > 0,
      volumePercent = volumePercent,
      notificationId = NOTIFICATION_ID,
      customAzanUri = customAzanUri,
      fadeInAzanEnabled = fadeInEnabled,
      flipToSilenceEnabled = flipToSilenceEnabled,
      smartFajrChallengeEnabled = enforceFajrChallenge,
    )

    val openIntent = if (openFullScreenOnTap || enforceFajrChallenge) {
      fullScreenChallengeIntent
    } else {
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    }
    val openPending = PendingIntent.getActivity(
      this,
      3200,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val stopPending = PendingIntent.getBroadcast(
      this,
      3201,
      Intent(this, AzanAlarmReceiver::class.java).apply {
        action = ACTION_STOP_AZAN
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val snoozePending = PendingIntent.getBroadcast(
      this,
      3202,
      Intent(this, AzanAlarmReceiver::class.java).apply {
        action = ACTION_SNOOZE_AZAN
        putExtra(EXTRA_PRAYER_ENUM, prayerEnum?.name ?: PrayerName.DHUHR.name)
        putExtra(EXTRA_FORMATTED_TIME, formattedTime)
        putExtra(EXTRA_CITY_NAME, cityName)
        putExtra(EXTRA_SOUND, sound.key)
        putExtra(EXTRA_VOLUME_PERCENT, volumePercent)
        putExtra(EXTRA_LANGUAGE_CODE, language.code)
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $prayerDisplay")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(openPending)

    if (enforceFajrChallenge) {
      builder.addAction(
        android.R.drawable.ic_lock_idle_alarm,
        if (isAr) "حل تحدي الاستيقاظ لإيقاف الأذان" else "Solve Challenge to Stop Azan",
        openPending,
      )
    } else {
      builder
        .setDeleteIntent(stopPending)
        .addAction(
          android.R.drawable.ic_lock_silent_mode,
          if (isAr) "إيقاف الأذان" else "Stop Azan",
          stopPending,
        )
        .addAction(
          android.R.drawable.ic_lock_idle_alarm,
          if (isAr) "تأجيل ٥ د" else "Snooze 5m",
          snoozePending,
        )

      if (prayerEnum != null && prayerEnum.isFard) {
        val markPrayedIntent = Intent(this, AzanAlarmReceiver::class.java).apply {
          action = AzanAlarmReceiver.ACTION_MARK_PRAYER_DONE
          putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, prayerEnum.name)
          putExtra(AzanAlarmReceiver.EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
          putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, language.code)
        }
        val markPrayedPending = PendingIntent.getBroadcast(
          this,
          3210 + prayerEnum.ordinal,
          markPrayedIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        builder.addAction(
          android.R.drawable.checkbox_on_background,
          if (isAr) "صليت ✓" else "Prayed ✓",
          markPrayedPending,
        )
      }

      val wearSilenceAction = NotificationCompat.Action.Builder(
        android.R.drawable.ic_lock_silent_mode,
        if (isAr) "كتم الأذان" else "Silence Azan",
        stopPending,
      ).build()
      val wearableExtender = NotificationCompat.WearableExtender()
        .setBridgeTag("taha_azan_foreground")
        .addAction(wearSilenceAction)

      builder.extend(wearableExtender)
    }

    return builder.build()
  }

  private fun registerFlipSensor() {
    unregisterFlipSensor()
    sawNonFaceDown = false
    faceDownSamples = 0
    val mgr = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
    val acc = mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
    sensorManager = mgr
    flipListenerRegistered = runCatching {
      mgr.registerListener(this, acc, SensorManager.SENSOR_DELAY_UI)
    }.getOrDefault(false)
  }

  private fun unregisterFlipSensor() {
    if (flipListenerRegistered) {
      runCatching { sensorManager?.unregisterListener(this) }
      flipListenerRegistered = false
    }
  }

  internal fun watchedVolumeStreams(): List<Int> = listOf(
    AudioManager.STREAM_MUSIC,
    AudioManager.STREAM_ALARM,
    AudioManager.STREAM_RING,
    AudioManager.STREAM_NOTIFICATION,
    AudioManager.STREAM_SYSTEM,
  )

  private fun audioManager(): AudioManager? =
    getSystemService(Context.AUDIO_SERVICE) as? AudioManager

  private fun currentStreamVolume(stream: Int): Int =
    runCatching { audioManager()?.getStreamVolume(stream) ?: -1 }.getOrDefault(-1)

  /**
   * One idempotent pair for everything that lets the user silence the Azan with a hardware key.
   *
   * [registerAzanSilenceListeners] runs once from [startAzanPlayback];
   * [unregisterAzanSilenceListeners] runs from both stop paths ([stopPlaybackAndSelf] and
   * [onDestroy]). Registering first unregisters, so calling either twice is harmless and no
   * listener survives a stopped Azan.
   *
   * `hardwareKeySilenceEnabled` is false while the smart-Fajr challenge is locked: the challenge
   * must not be bypassed with a volume key, so the volume listeners are never registered then.
   */
  private fun registerAzanSilenceListeners(hardwareKeySilenceEnabled: Boolean) {
    unregisterAzanSilenceListeners()
    if (!hardwareKeySilenceEnabled) return
    registerScreenOffListener()
    registerVolumeKeyReceiver()
    registerVolumeContentObserver()
    // AudioManager.getStreamVolume is the reliable source for STREAM_ALARM changes (including
    // while locked), backed by VOLUME_CHANGED_ACTION, a Settings.System ContentObserver checking
    // AudioManager.getStreamVolume, and a light poll for OEM skins that drop broadcasts.
    val baselineRunnable = Runnable {
      volumeBaselineRunnable = null
      if (!isActivePlayback) return@Runnable
      captureVolumeBaseline()
      scheduleVolumePoll()
    }
    volumeBaselineRunnable = baselineRunnable
    handler.postDelayed(baselineRunnable, VOLUME_BASELINE_DELAY_MILLIS)
  }

  private fun unregisterAzanSilenceListeners() {
    volumeBaselineRunnable?.let { handler.removeCallbacks(it) }
    volumeBaselineRunnable = null
    cancelVolumePoll()
    volumeBaseline = emptyMap()
    ringerModeAtBaseline = -1
    screenOnAtElapsed = 0L
    wasScreenOffAtStart = false
    volumeContentObserver?.let { obs -> runCatching { contentResolver.unregisterContentObserver(obs) } }
    volumeContentObserver = null
    screenOffReceiver?.let { receiver -> runCatching { unregisterReceiver(receiver) } }
    screenOffReceiver = null
    volumeKeyReceiver?.let { receiver -> runCatching { unregisterReceiver(receiver) } }
    volumeKeyReceiver = null
  }

  private fun registerVolumeContentObserver() {
    val observer = object : ContentObserver(handler) {
      override fun onChange(selfChange: Boolean) {
        if (!isActivePlayback || smartFajrChallengeLocked || pausedByTransientFocus) return
        if (volumeChangedFromBaseline()) {
          stopPlaybackAndSelf(userInitiated = true)
        }
      }
    }
    runCatching {
      contentResolver.registerContentObserver(
        Settings.System.CONTENT_URI,
        true,
        observer,
      )
      volumeContentObserver = observer
    }
  }

  /**
   * `android.media.VOLUME_CHANGED_ACTION` is a protected system broadcast, so it is registered
   * dynamically and not exported. It arrives even while the screen is off and locked, which is
   * exactly the case where the Azan used to keep playing after a volume press.
   */
  private fun registerVolumeKeyReceiver() {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
          // The app's own prayer silent mode, Do Not Disturb or an incoming call can move the ring
          // stream volume without any key press, so that only refreshes the baseline.
          AudioManager.RINGER_MODE_CHANGED_ACTION -> captureVolumeBaseline()
          VOLUME_CHANGED_ACTION -> {
            if (pausedByTransientFocus) return
            val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
            if (streamType >= 0 && streamType !in watchedVolumeStreams()) return
            if (volumeChangedFromBaseline()) {
              stopPlaybackAndSelf(userInitiated = true)
            }
          }
        }
      }
    }
    runCatching {
      ContextCompat.registerReceiver(
        this,
        receiver,
        IntentFilter().apply {
          addAction(VOLUME_CHANGED_ACTION)
          addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        },
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      volumeKeyReceiver = receiver
    }
  }

  private fun captureVolumeBaseline() {
    volumeBaseline = watchedVolumeStreams().associateWith { currentStreamVolume(it) }
    ringerModeAtBaseline = currentRingerMode()
  }

  private fun currentRingerMode(): Int =
    runCatching { audioManager()?.ringerMode ?: -1 }.getOrDefault(-1)

  private fun scheduleVolumePoll() {
    cancelVolumePoll()
    val runnable = object : Runnable {
      override fun run() {
        volumePollRunnable = null
        if (!isActivePlayback) return
        if (!pausedByTransientFocus && volumeChangedFromBaseline()) {
          stopPlaybackAndSelf(userInitiated = true)
          return
        }
        volumePollRunnable = this
        handler.postDelayed(this, VOLUME_POLL_INTERVAL_MILLIS)
      }
    }
    volumePollRunnable = runnable
    handler.postDelayed(runnable, VOLUME_POLL_INTERVAL_MILLIS)
  }

  private fun cancelVolumePoll() {
    volumePollRunnable?.let { handler.removeCallbacks(it) }
    volumePollRunnable = null
  }

  private fun volumeChangedFromBaseline(): Boolean {
    val baseline = volumeBaseline
    if (baseline.isEmpty()) return false
    // A ringer-mode change (prayer silent mode, Do Not Disturb, an incoming call) can move the ring
    // stream volume with no key press at all; refresh the baseline instead of stopping the Azan.
    if (ringerModeAtBaseline != currentRingerMode()) {
      captureVolumeBaseline()
      return false
    }
    val changed = watchedVolumeStreams().any { stream ->
      azanShouldStopForVolumeChange(
        baseline[stream] ?: -1,
        currentStreamVolume(stream),
      )
    }
    if (changed) {
      captureVolumeBaseline()
    }
    return changed
  }

  private fun registerScreenOffListener() {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
          Intent.ACTION_SCREEN_ON -> handleScreenOn()
          Intent.ACTION_USER_PRESENT -> screenOnAtElapsed = SystemClock.elapsedRealtime()
          Intent.ACTION_SCREEN_OFF -> handleScreenOff()
        }
      }
    }
    runCatching {
      ContextCompat.registerReceiver(
        this,
        receiver,
        IntentFilter().apply {
          addAction(Intent.ACTION_SCREEN_ON)
          addAction(Intent.ACTION_SCREEN_OFF)
          addAction(Intent.ACTION_USER_PRESENT)
        },
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      screenOffReceiver = receiver
    }
    val interactive = isScreenInteractive()
    wasScreenOffAtStart = !interactive
    // The Azan can also start while the screen is already on, so the reference point is set here
    // too; otherwise every power press would look like a timeout.
    screenOnAtElapsed = if (interactive) SystemClock.elapsedRealtime() else 0L
  }

  private fun handleScreenOn() {
    if (!pausedByTransientFocus && shouldStopForScreenOn(
        smartFajrChallengeLocked = smartFajrChallengeLocked,
        wasScreenOffAtStart = wasScreenOffAtStart,
      )
    ) {
      stopPlaybackAndSelf(userInitiated = true)
      return
    }
    screenOnAtElapsed = SystemClock.elapsedRealtime()
  }

  private fun isScreenInteractive(): Boolean =
    runCatching {
      (getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: false
    }.getOrDefault(false)

  /**
   * `ACTION_SCREEN_OFF` also fires when the display times out on its own, so a timeout must not
   * silence the Azan. Android does not expose the dim phase to apps (`android.view.Display` has no
   * `STATE_DIM`), so the closest available signal is the system screen-off timeout: the system's
   * own timer can only fire after that much idle time, while a power-button press almost always
   * comes earlier. When the timeout cannot be read, or the screen was already off when the Azan
   * started (no reference point), a press and a timeout cannot be told apart and the Azan keeps
   * playing: a press that fails to silence is less harmful than a call to prayer cut off by a
   * screen timeout. The notification's «كتم الأذان» action, the full-screen Azan screen,
   * flip-to-silence, snooze and the 5-minute safety timeout still stop playback.
   */
  private fun handleScreenOff() {
    if (smartFajrChallengeLocked || pausedByTransientFocus) return
    // FullScreenAzanActivity keeps FLAG_KEEP_SCREEN_ON while visible, so any SCREEN_OFF is a power press.
    if (FullScreenAzanActivity.isVisible()) {
      stopPlaybackAndSelf(userInitiated = true)
      return
    }
    val timeoutMillis = screenOffTimeoutMillis()
    val referenceElapsed = screenOnAtElapsed
    if (timeoutMillis <= 0L || referenceElapsed <= 0L) return
    val screenOnFor = SystemClock.elapsedRealtime() - referenceElapsed
    if (screenOnFor >= timeoutMillis - SCREEN_OFF_TIMEOUT_MARGIN_MILLIS) return
    stopPlaybackAndSelf(userInitiated = true)
  }

  private fun screenOffTimeoutMillis(): Long =
    runCatching {
      Settings.System.getInt(
        contentResolver,
        Settings.System.SCREEN_OFF_TIMEOUT,
        -1,
      ).toLong()
    }.getOrDefault(-1L)

  override fun onSensorChanged(event: SensorEvent?) {
    if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
    val z = event.values.getOrNull(2) ?: return
    if (z > -4.0f) {
      sawNonFaceDown = true
      faceDownSamples = 0
      return
    }
    if (sawNonFaceDown && z <= -7.5f) {
      faceDownSamples += 1
      if (faceDownSamples >= 3) {
        stopPlaybackAndSelf()
      }
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

  private fun acquireWakeLock() {
    releaseWakeLock()
    runCatching {
      val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
      wakeLock = pm.newWakeLock(
        PowerManager.PARTIAL_WAKE_LOCK,
        "TahaAzan:ForegroundAzanWakeLock",
      ).apply {
        setReferenceCounted(false)
        acquire(MAX_AZAN_DURATION_MILLIS)
      }
    }
  }

  private fun releaseWakeLock() {
    val lock = wakeLock
    wakeLock = null
    if (lock != null) {
      runCatching { if (lock.isHeld) lock.release() }
    }
  }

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

  private fun releaseMediaOnly() {
    val player = mediaPlayer
    mediaPlayer = null
    player?.run {
      runCatching { if (isPlaying) stop() }
      runCatching { release() }
    }
    abandonAudioFocus()
  }

  private fun clearWearAzanAlertIfNeeded() {
    if (!wearAlertActive) return
    wearAlertActive = false
    com.taha.azanquran.wear.SmartwatchBridgeManager.cancelAzanWatchMirrorAlert(applicationContext)
    com.taha.azanquran.wear.WearOsSyncManager.syncAzanPlaybackStateAsync(
      context = applicationContext,
      prayerName = activePrayerDisplay,
      formattedTime = activeFormattedTime,
      isActive = false,
    )
  }

  internal fun activateMediaSession() {
    releaseMediaSession()
    runCatching {
      val session = MediaSession(this, "TahaAzanPlayback")
      val state = PlaybackState.Builder()
        .setActions(
          PlaybackState.ACTION_STOP or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE,
        )
        .setState(PlaybackState.STATE_PLAYING, 0L, 1.0f)
        .build()
      session.setPlaybackState(state)
      session.setCallback(
        object : MediaSession.Callback() {
          override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
            val event = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
            } else {
              @Suppress("DEPRECATION")
              mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
            }
            if (event?.action == KeyEvent.ACTION_DOWN &&
              shouldStopForMediaButton(event.keyCode, smartFajrChallengeLocked)
            ) {
              stopPlaybackAndSelf(userInitiated = true)
              return true
            }
            return super.onMediaButtonEvent(mediaButtonIntent)
          }

          override fun onStop() {
            if (!smartFajrChallengeLocked) stopPlaybackAndSelf(userInitiated = true)
          }

          override fun onPause() {
            if (!smartFajrChallengeLocked) stopPlaybackAndSelf(userInitiated = true)
          }

          override fun onPlayFromSearch(query: String?, extras: android.os.Bundle?) {
            // Azan playback service is not voice-searchable on Android Auto.
          }
        },
        handler,
      )
      val volumeProvider = object : VolumeProvider(VOLUME_CONTROL_RELATIVE, 10, 5) {
        override fun onAdjustVolume(direction: Int) {
          if (shouldStopForVolumeAdjust(direction, smartFajrChallengeLocked)) {
            handler.post { stopPlaybackAndSelf(userInitiated = true) }
          }
        }
      }
      session.setPlaybackToRemote(volumeProvider)
      session.isActive = true
      mediaSession = session
    }.onFailure { error ->
      AppCrashReporter.recordNonFatal(applicationContext, "AzanPlaybackForegroundService.mediaSession", error)
    }
  }

  private fun releaseMediaSession() {
    val session = mediaSession ?: return
    mediaSession = null
    runCatching {
      session.isActive = false
      session.release()
    }
  }

  private fun stopPlaybackAndSelf(userInitiated: Boolean = false) {
    if (userInitiated) {
      stoppedByUser = true
    }
    pausedByTransientFocus = false
    pausedPositionMs = 0
    pausedDurationMs = 0
    pausedAtElapsedMs = 0L
    savedAlarmStreamVolume = -1
    isActivePlayback = false
    smartFajrChallengeLocked = false
    handler.removeCallbacks(safetyTimeoutRunnable)
    cancelFade()
    unregisterFlipSensor()
    unregisterAzanSilenceListeners()
    releaseMediaSession()
    releaseMediaOnly()
    releaseWakeLock()
    clearWearAzanAlertIfNeeded()
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  override fun onDestroy() {
    isActivePlayback = false
    smartFajrChallengeLocked = false
    handler.removeCallbacks(safetyTimeoutRunnable)
    cancelFade()
    unregisterFlipSensor()
    unregisterAzanSilenceListeners()
    releaseMediaSession()
    releaseMediaOnly()
    releaseWakeLock()
    clearWearAzanAlertIfNeeded()
    super.onDestroy()
  }

  internal enum class AudioFocusAction { STOP, PAUSE, RESUME, NONE }

  companion object {
    internal const val AZAN_END_TOLERANCE_MILLIS = 500L
    internal fun shouldStopForVolumeAdjust(direction: Int, smartFajrLocked: Boolean): Boolean =
      !smartFajrLocked && direction != 0

    internal fun shouldStopForMediaButton(keyCode: Int, smartFajrLocked: Boolean): Boolean {
      if (smartFajrLocked) return false
      return when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE,
        KeyEvent.KEYCODE_MEDIA_STOP,
        KeyEvent.KEYCODE_MEDIA_PAUSE,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        KeyEvent.KEYCODE_HEADSETHOOK,
        -> true
        else -> false
      }
    }

    internal fun azanShouldStopForVolumeChange(before: Int, now: Int): Boolean =
      before >= 0 && now >= 0 && now != before

    internal fun actionForAudioFocusChange(focusChange: Int): AudioFocusAction = when (focusChange) {
      AudioManager.AUDIOFOCUS_LOSS -> AudioFocusAction.STOP
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> AudioFocusAction.PAUSE
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> AudioFocusAction.STOP
      AudioManager.AUDIOFOCUS_GAIN -> AudioFocusAction.RESUME
      else -> AudioFocusAction.NONE
    }

    internal fun actionForAudioFocusChange(
      focusChange: Int,
      smartFajrChallengeLocked: Boolean,
      callInProgress: Boolean,
    ): AudioFocusAction = when (focusChange) {
      AudioManager.AUDIOFOCUS_GAIN -> AudioFocusAction.RESUME
      AudioManager.AUDIOFOCUS_LOSS -> AudioFocusAction.STOP
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> AudioFocusAction.PAUSE
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> when {
        callInProgress -> AudioFocusAction.PAUSE
        smartFajrChallengeLocked -> AudioFocusAction.NONE
        else -> AudioFocusAction.STOP
      }
      else -> AudioFocusAction.NONE
    }

    internal fun shouldStopForAudioFocusChange(focusChange: Int): Boolean =
      actionForAudioFocusChange(focusChange) == AudioFocusAction.STOP

    internal fun shouldStopForAudioFocusChange(
      focusChange: Int,
      smartFajrChallengeLocked: Boolean,
      callInProgress: Boolean,
    ): Boolean =
      actionForAudioFocusChange(focusChange, smartFajrChallengeLocked, callInProgress) ==
        AudioFocusAction.STOP

    internal data class TransientResumeState(
      val pausedByTransientFocus: Boolean,
      val stoppedByUser: Boolean,
      val pausedPositionMs: Int,
      val durationMs: Int,
      val pausedAtElapsedMs: Long,
      val nowElapsedMs: Long,
    )

    internal fun shouldResumeAfterTransientPause(state: TransientResumeState): Boolean {
      val activePause = state.pausedByTransientFocus && !state.stoppedByUser
      val withinDuration = if (state.durationMs > 0) {
        val beforeEnd = state.pausedPositionMs < state.durationMs - AZAN_END_TOLERANCE_MILLIS
        val elapsedMs = if (state.pausedAtElapsedMs > 0L && state.nowElapsedMs > state.pausedAtElapsedMs) {
          state.nowElapsedMs - state.pausedAtElapsedMs
        } else {
          0L
        }
        beforeEnd && elapsedMs < (state.durationMs - state.pausedPositionMs).toLong()
      } else {
        true
      }
      return activePause && withinDuration
    }

    internal fun shouldStopForScreenOn(
      smartFajrChallengeLocked: Boolean,
      wasScreenOffAtStart: Boolean,
    ): Boolean = !smartFajrChallengeLocked && wasScreenOffAtStart

    @Volatile
    var isActivePlayback: Boolean = false
      private set

    const val CHANNEL_ID = "taha_azan_foreground_playback"
    const val NOTIFICATION_ID = 3201
    private const val FALLBACK_NOTIFICATION_ID = 3299
    private const val MAX_AZAN_DURATION_MILLIS = 5L * 60L * 1000L
    private const val VOLUME_BASELINE_DELAY_MILLIS = 500L
    private const val VOLUME_POLL_INTERVAL_MILLIS = 500L
    private const val SCREEN_OFF_TIMEOUT_MARGIN_MILLIS = 1_000L
    private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
    private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"

    const val ACTION_START_AZAN = "com.taha.azanquran.notifications.ACTION_START_AZAN"
    const val ACTION_STOP_AZAN = "com.taha.azanquran.notifications.ACTION_STOP_AZAN"
    const val ACTION_SNOOZE_AZAN = "com.taha.azanquran.notifications.ACTION_SNOOZE_AZAN"

    const val EXTRA_PRAYER_DISPLAY = "extra_prayer_display"
    const val EXTRA_PRAYER_ENUM = "extra_prayer_enum"
    const val EXTRA_FORMATTED_TIME = "extra_formatted_time"
    const val EXTRA_CITY_NAME = "extra_city_name"
    const val EXTRA_SOUND = "extra_sound"
    const val EXTRA_SOUND_LABEL = "extra_sound_label"
    const val EXTRA_LANGUAGE_CODE = "extra_language_code"
    const val EXTRA_VOLUME_PERCENT = "extra_volume_percent"
    const val EXTRA_CUSTOM_AZAN_URI = "extra_custom_azan_uri"
    const val EXTRA_FADE_IN = "extra_fade_in"
    const val EXTRA_FLIP_TO_SILENCE = "extra_flip_to_silence"
    const val EXTRA_OPEN_FULL_SCREEN_ON_TAP = "extra_open_full_screen_on_tap"
    const val EXTRA_SMART_FAJR_CHALLENGE = "extra_smart_fajr_challenge"
    const val EXTRA_OFFSET_MINUTES = "extra_offset_minutes"

    fun ensureChannel(context: Context) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel = NotificationChannel(
        CHANNEL_ID,
        "Active Azan Playback",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Foreground service notification keeping Azan audio uninterrupted"
        setSound(null, null)
        enableVibration(true)
      }
      nm.createNotificationChannel(channel)
    }

    fun start(
      context: Context,
      prayerDisplay: String,
      prayerEnumName: String?,
      formattedTime: String,
      cityName: String,
      sound: AdhanSound,
      soundLabel: String,
      language: AppLanguage,
      volumePercent: Int,
      customAzanUri: String?,
      fadeInEnabled: Boolean,
      flipToSilenceEnabled: Boolean,
      openFullScreenOnTap: Boolean = false,
      smartFajrChallengeEnabled: Boolean = false,
      offsetMinutes: Int = 0,
    ): Boolean {
      val intent = Intent(context, AzanPlaybackForegroundService::class.java).apply {
        action = ACTION_START_AZAN
        putExtra(EXTRA_PRAYER_DISPLAY, prayerDisplay)
        if (!prayerEnumName.isNullOrBlank()) putExtra(EXTRA_PRAYER_ENUM, prayerEnumName)
        putExtra(EXTRA_FORMATTED_TIME, formattedTime)
        putExtra(EXTRA_CITY_NAME, cityName)
        putExtra(EXTRA_SOUND, sound.key)
        putExtra(EXTRA_SOUND_LABEL, soundLabel)
        putExtra(EXTRA_LANGUAGE_CODE, language.code)
        putExtra(EXTRA_VOLUME_PERCENT, volumePercent.coerceIn(0, 100))
        if (!customAzanUri.isNullOrBlank()) putExtra(EXTRA_CUSTOM_AZAN_URI, customAzanUri)
        putExtra(EXTRA_FADE_IN, fadeInEnabled)
        putExtra(EXTRA_FLIP_TO_SILENCE, flipToSilenceEnabled)
        putExtra(EXTRA_OPEN_FULL_SCREEN_ON_TAP, openFullScreenOnTap)
        putExtra(EXTRA_SMART_FAJR_CHALLENGE, smartFajrChallengeEnabled)
        putExtra(EXTRA_OFFSET_MINUTES, offsetMinutes)
      }
      return runCatching {
        ContextCompat.startForegroundService(context, intent)
        isActivePlayback = true
        true
      }.getOrDefault(false)
    }

    fun stop(context: Context) {
      isActivePlayback = false
      runCatching {
        context.stopService(Intent(context, AzanPlaybackForegroundService::class.java))
      }
    }
  }
}
