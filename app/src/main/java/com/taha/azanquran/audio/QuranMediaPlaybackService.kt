package com.taha.azanquran.audio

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
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import java.lang.ref.WeakReference

/**
 * Play-compliant foreground service (`foregroundServiceType="mediaPlayback"`) backed by a
 * Jetpack Media3 [MediaSession] that keeps Quran recitation & live Quran Radio playing in
 * the background with native Lock Screen, Bluetooth headset, and Car/MediaStyle controls.
 */
class QuranMediaPlaybackService : Service() {

  private var mediaSession: MediaSession? = null
  private var sessionPlayer: QuranMediaSessionBridgePlayer? = null

  @Volatile private var currentTitle: String = "Taha Azan"
  @Volatile private var currentSubtitle: String = "Reciting Holy Quran"
  @Volatile private var currentIsPlaying: Boolean = true
  @Volatile private var currentIsRadio: Boolean = false
  @Volatile private var isForegroundStarted: Boolean = false

  private var noisyReceiverRegistered: Boolean = false
  private val becomingNoisyReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
        pauseAllQuranPlayback()
      }
    }
  }

  override fun onCreate() {
    super.onCreate()
    isServiceRunning = true
    ensureMediaSession()
    registerNoisyReceiver()
  }

  private fun registerNoisyReceiver() {
    if (noisyReceiverRegistered) return
    noisyReceiverRegistered = runCatching {
      val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
      ContextCompat.registerReceiver(
        this,
        becomingNoisyReceiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      true
    }.getOrDefault(false)
  }

  private fun unregisterNoisyReceiver() {
    if (!noisyReceiverRegistered) return
    runCatching { unregisterReceiver(becomingNoisyReceiver) }
    noisyReceiverRegistered = false
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    ensureMediaSession()
    when (intent?.action) {
      ACTION_TOGGLE_PAUSE -> {
        activePlayerRef?.get()?.togglePlayPause()
      }
      ACTION_NEXT_AYAH -> {
        activePlayerRef?.get()?.playNext()
      }
      ACTION_PREV_AYAH -> {
        activePlayerRef?.get()?.playPrevious()
      }
      ACTION_STOP -> {
        activePlayerRef?.get()?.stop()
        ensureForegroundBeforeStopIfNeeded(isRadio = false)
        stopForegroundCompat()
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_RADIO_TOGGLE -> {
        QuranRadioPlayer.togglePlayPause(this)
      }
      ACTION_RADIO_NEXT -> {
        QuranRadioPlayer.selectAndPlayAdjacentStation(this, delta = 1)
      }
      ACTION_RADIO_PREV -> {
        QuranRadioPlayer.selectAndPlayAdjacentStation(this, delta = -1)
      }
      ACTION_RADIO_STOP -> {
        QuranRadioPlayer.stop()
        ensureForegroundBeforeStopIfNeeded(isRadio = true)
        stopForegroundCompat()
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_RADIO_UPDATE -> {
        currentTitle = intent.getStringExtra(EXTRA_TITLE) ?: "إذاعة القرآن الكريم"
        currentSubtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: "بث مباشر"
        currentIsPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, true)
        currentIsRadio = true
        sessionPlayer?.syncExternalState(currentTitle, currentSubtitle, currentIsPlaying, isRadio = true)
        val notification = buildMediaNotification(
          context = this,
          title = currentTitle,
          subtitle = currentSubtitle,
          isPlaying = currentIsPlaying,
          isRadio = true,
          mediaSession = mediaSession,
        )
        applyNotificationForPlaybackState(notification, currentIsPlaying)
      }
      else -> {
        currentTitle = intent?.getStringExtra(EXTRA_TITLE) ?: "Taha Azan"
        currentSubtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: "Reciting Holy Quran"
        currentIsPlaying = intent?.getBooleanExtra(EXTRA_IS_PLAYING, true) ?: true
        currentIsRadio = false
        sessionPlayer?.syncExternalState(currentTitle, currentSubtitle, currentIsPlaying, isRadio = false)
        val notification = buildMediaNotification(
          context = this,
          title = currentTitle,
          subtitle = currentSubtitle,
          isPlaying = currentIsPlaying,
          isRadio = false,
          mediaSession = mediaSession,
        )
        applyNotificationForPlaybackState(notification, currentIsPlaying)
      }
    }
    return START_NOT_STICKY
  }

  @OptIn(UnstableApi::class)
  private fun ensureMediaSession() {
    if (mediaSession != null) return
    runCatching {
      val bridge = QuranMediaSessionBridgePlayer(
        onTogglePlayPause = { isRadio ->
          if (isRadio) {
            QuranRadioPlayer.togglePlayPause(this@QuranMediaPlaybackService)
          } else {
            activePlayerRef?.get()?.togglePlayPause()
          }
        },
        onNext = { isRadio ->
          if (isRadio) {
            QuranRadioPlayer.selectAndPlayAdjacentStation(this@QuranMediaPlaybackService, delta = 1)
          } else {
            activePlayerRef?.get()?.playNext()
          }
        },
        onPrevious = { isRadio ->
          if (isRadio) {
            QuranRadioPlayer.selectAndPlayAdjacentStation(this@QuranMediaPlaybackService, delta = -1)
          } else {
            activePlayerRef?.get()?.playPrevious()
          }
        },
        onStopRequested = { isRadio ->
          if (isRadio) {
            QuranRadioPlayer.stop()
          } else {
            activePlayerRef?.get()?.stop()
          }
          stopForegroundCompat()
          stopSelf()
        },
      )
      sessionPlayer = bridge
      mediaSession = MediaSession.Builder(this, bridge)
        .setId("taha_quran_media_session")
        .build()
    }
  }

  override fun onDestroy() {
    isServiceRunning = false
    isForegroundStarted = false
    unregisterNoisyReceiver()
    runCatching { mediaSession?.release() }
    mediaSession = null
    sessionPlayer = null
    super.onDestroy()
  }

  private fun ensureForegroundBeforeStopIfNeeded(isRadio: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isForegroundStarted) {
      val notification = buildMediaNotification(
        context = this,
        title = currentTitle,
        subtitle = currentSubtitle,
        isPlaying = false,
        isRadio = isRadio,
        mediaSession = mediaSession,
      )
      startForegroundSafe(notification)
    }
  }

  private fun startForegroundSafe(notification: Notification) {
    ensureChannel(this)
    val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
    } else {
      0
    }
    runCatching {
      androidx.core.app.ServiceCompat.startForeground(
        this,
        NOTIFICATION_ID,
        notification,
        serviceType,
      )
      isForegroundStarted = true
    }.onFailure {
      isForegroundStarted = false
      stopSelf()
    }
  }

  private fun applyNotificationForPlaybackState(notification: Notification, isPlaying: Boolean) {
    if (isPlaying) {
      startForegroundSafe(notification)
    } else {
      // Keep the service and MediaSession alive when paused so notification / lock screen /
      // Bluetooth Play buttons can resume cleanly; detach foreground priority so it's dismissible.
      runCatching {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, notification)
      }
      if (isForegroundStarted) {
        stopForeground(STOP_FOREGROUND_DETACH)
        isForegroundStarted = false
      }
    }
  }

  private fun stopForegroundCompat() {
    stopForeground(STOP_FOREGROUND_REMOVE)
    isForegroundStarted = false
    runCatching {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.cancel(NOTIFICATION_ID)
    }
  }

  @OptIn(UnstableApi::class)
  private class QuranMediaSessionBridgePlayer(
    private val onTogglePlayPause: (isRadio: Boolean) -> Unit,
    private val onNext: (isRadio: Boolean) -> Unit,
    private val onPrevious: (isRadio: Boolean) -> Unit,
    private val onStopRequested: (isRadio: Boolean) -> Unit,
  ) : SimpleBasePlayer(Looper.getMainLooper()) {

    private var trackTitle: String = "Taha Azan"
    private var trackSubtitle: String = "Reciting Holy Quran"
    private var isPlayingNow: Boolean = false
    private var isRadioMode: Boolean = false

    fun syncExternalState(
      title: String,
      subtitle: String,
      isPlaying: Boolean,
      isRadio: Boolean,
    ) {
      trackTitle = title
      trackSubtitle = subtitle
      isPlayingNow = isPlaying
      isRadioMode = isRadio
      invalidateState()
    }

    override fun getState(): State {
      val commands = Player.Commands.Builder()
        .addAll(
          Player.COMMAND_PLAY_PAUSE,
          Player.COMMAND_STOP,
          Player.COMMAND_SEEK_TO_NEXT,
          Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
          Player.COMMAND_SEEK_TO_PREVIOUS,
          Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
          Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
          Player.COMMAND_GET_METADATA,
          Player.COMMAND_GET_TIMELINE,
        )
        .build()

      val metadata = MediaMetadata.Builder()
        .setTitle(trackTitle)
        .setArtist(trackSubtitle)
        .setAlbumTitle(if (isRadioMode) "Taha Azan Quran Radio" else "Taha Azan Holy Quran")
        .build()

      val mediaItem = MediaItem.Builder()
        .setMediaId(if (isRadioMode) "taha_radio_live" else "taha_quran_ayah")
        .setMediaMetadata(metadata)
        .build()

      val itemData = MediaItemData.Builder("taha_active_media_uid")
        .setMediaItem(mediaItem)
        .setMediaMetadata(metadata)
        .setIsDynamic(isRadioMode)
        .build()

      return State.Builder()
        .setAvailableCommands(commands)
        .setPlayWhenReady(isPlayingNow, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        .setPlaybackState(Player.STATE_READY)
        .setPlaylist(listOf(itemData))
        .setPlaylistMetadata(metadata)
        .build()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
      if (playWhenReady != isPlayingNow) {
        isPlayingNow = playWhenReady
        onTogglePlayPause(isRadioMode)
        invalidateState()
      }
      return Futures.immediateVoidFuture()
    }

    override fun handleSeek(
      mediaItemIndex: Int,
      positionMs: Long,
      seekCommand: Int,
    ): ListenableFuture<*> {
      if (seekCommand == Player.COMMAND_SEEK_TO_NEXT ||
        seekCommand == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
      ) {
        onNext(isRadioMode)
      } else if (seekCommand == Player.COMMAND_SEEK_TO_PREVIOUS ||
        seekCommand == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
      ) {
        onPrevious(isRadioMode)
      }
      return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
      isPlayingNow = false
      onStopRequested(isRadioMode)
      invalidateState()
      return Futures.immediateVoidFuture()
    }
  }

  companion object {
    const val CHANNEL_ID = "yaqeen_quran_playback"
    const val NOTIFICATION_ID = 3101

    const val ACTION_UPDATE = "com.taha.azanquran.audio.ACTION_UPDATE"
    const val ACTION_TOGGLE_PAUSE = "com.taha.azanquran.audio.ACTION_TOGGLE_PAUSE"
    const val ACTION_NEXT_AYAH = "com.taha.azanquran.audio.ACTION_NEXT_AYAH"
    const val ACTION_PREV_AYAH = "com.taha.azanquran.audio.ACTION_PREV_AYAH"
    const val ACTION_STOP = "com.taha.azanquran.audio.ACTION_STOP"

    const val ACTION_RADIO_UPDATE = "com.taha.azanquran.audio.ACTION_RADIO_UPDATE"
    const val ACTION_RADIO_TOGGLE = "com.taha.azanquran.audio.ACTION_RADIO_TOGGLE"
    const val ACTION_RADIO_NEXT = "com.taha.azanquran.audio.ACTION_RADIO_NEXT"
    const val ACTION_RADIO_PREV = "com.taha.azanquran.audio.ACTION_RADIO_PREV"
    const val ACTION_RADIO_STOP = "com.taha.azanquran.audio.ACTION_RADIO_STOP"

    private const val EXTRA_TITLE = "extra_title"
    private const val EXTRA_SUBTITLE = "extra_subtitle"
    private const val EXTRA_IS_PLAYING = "extra_is_playing"

    @Volatile
    private var isServiceRunning: Boolean = false

    @Volatile
    private var activePlayerRef: WeakReference<QuranAudioPlayer>? = null

    fun registerPlayer(player: QuranAudioPlayer) {
      activePlayerRef = WeakReference(player)
    }

    fun unregisterPlayer(player: QuranAudioPlayer) {
      if (activePlayerRef?.get() === player) {
        activePlayerRef = null
      }
    }

    internal fun toggleRecitationPlayPause() {
      runCatching { activePlayerRef?.get()?.togglePlayPause() }
    }

    internal fun playNextRecitation() {
      runCatching { activePlayerRef?.get()?.playNext() }
    }

    internal fun playPreviousRecitation() {
      runCatching { activePlayerRef?.get()?.playPrevious() }
    }

    internal fun stopRecitationAndService(context: Context) {
      runCatching { activePlayerRef?.get()?.stop() }
      stopService(context)
    }

    fun pauseRecitationOnly() {
      runCatching { activePlayerRef?.get()?.pause() }
    }

    fun pauseAllQuranPlayback() {
      runCatching { activePlayerRef?.get()?.pause() }
      runCatching { QuranRadioPlayer.pauseIfPlaying() }
    }

    fun updateOrStart(context: Context, state: QuranPlaybackState) {
      val sNum = state.surahNumber ?: return
      val title = "Taha Azan • ${state.surahName.ifBlank { "Surah $sNum" }} (Ayah ${state.currentAyahNumber})"
      val repeatTag = when (state.repeatPerAyah) {
        0 -> " • Loop ∞"
        in 2..10 -> " • Repeat ${state.currentRepeatIteration}/${state.repeatPerAyah}"
        else -> ""
      }
      val subtitle = "${state.reciter.displayName} • ${state.playbackSpeed}x$repeatTag"

      val intent = Intent(context, QuranMediaPlaybackService::class.java).apply {
        action = ACTION_UPDATE
        putExtra(EXTRA_TITLE, title)
        putExtra(EXTRA_SUBTITLE, subtitle)
        putExtra(EXTRA_IS_PLAYING, state.isPlaying)
      }
      if (state.isPlaying) {
        runCatching {
          ContextCompat.startForegroundService(context, intent)
        }
      } else if (isServiceRunning) {
        runCatching {
          context.startService(intent)
        }
      }
    }

    fun updateOrStartRadio(context: Context, state: QuranRadioUiState) {
      val station = state.currentStation
      if (station == null) {
        stopService(context)
        return
      }
      if (!state.isPlaying && !state.isBuffering && (state.errorMessage != null || state.isOfflineError)) {
        stopService(context)
        return
      }
      val subtitle = when {
        state.isBuffering -> "جاري الاتصال بالبث المباشر..."
        state.isPlaying -> station.subtitleAr
        else -> "متوقف مؤقتاً • ${station.subtitleAr}"
      }
      val activePlayback = state.isPlaying || state.isBuffering
      val intent = Intent(context, QuranMediaPlaybackService::class.java).apply {
        action = ACTION_RADIO_UPDATE
        putExtra(EXTRA_TITLE, station.nameAr)
        putExtra(EXTRA_SUBTITLE, subtitle)
        putExtra(EXTRA_IS_PLAYING, activePlayback)
      }
      if (activePlayback) {
        runCatching {
          ContextCompat.startForegroundService(context, intent)
        }
      } else if (isServiceRunning) {
        runCatching {
          context.startService(intent)
        }
      }
    }

    fun stopService(context: Context) {
      runCatching {
        context.stopService(Intent(context, QuranMediaPlaybackService::class.java))
      }
      runCatching {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
      }
    }

    private fun ensureChannel(context: Context) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel = NotificationChannel(
        CHANNEL_ID,
        "Taha Azan Quran Recitation",
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = "Background Quran recitation playback controls"
        setShowBadge(false)
      }
      nm.createNotificationChannel(channel)
    }

    @OptIn(UnstableApi::class)
    private fun buildMediaNotification(
      context: Context,
      title: String,
      subtitle: String,
      isPlaying: Boolean,
      isRadio: Boolean = false,
      mediaSession: MediaSession? = null,
    ): Notification {
      ensureChannel(context)
      val openPending = PendingIntent.getActivity(
        context,
        3100,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          putExtra("extra_nav_destination", "quran")
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      fun broadcastAction(req: Int, action: String): PendingIntent =
        PendingIntent.getBroadcast(
          context,
          req,
          Intent(context, QuranMediaActionReceiver::class.java).apply { this.action = action },
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val prevAction = if (isRadio) ACTION_RADIO_PREV else ACTION_PREV_AYAH
      val toggleAction = if (isRadio) ACTION_RADIO_TOGGLE else ACTION_TOGGLE_PAUSE
      val nextAction = if (isRadio) ACTION_RADIO_NEXT else ACTION_NEXT_AYAH
      val stopAction = if (isRadio) ACTION_RADIO_STOP else ACTION_STOP

      val builder = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(subtitle)
        .setOngoing(isPlaying)
        .setOnlyAlertOnce(true)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(openPending)
        .addAction(
          android.R.drawable.ic_media_previous,
          "Prev",
          broadcastAction(3102, prevAction),
        )
        .addAction(
          if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
          if (isPlaying) "Pause" else "Play",
          broadcastAction(3103, toggleAction),
        )
        .addAction(
          android.R.drawable.ic_media_next,
          "Next",
          broadcastAction(3104, nextAction),
        )
        .addAction(
          android.R.drawable.ic_menu_close_clear_cancel,
          "Stop",
          broadcastAction(3105, stopAction),
        )

      if (mediaSession != null) {
        runCatching {
          builder.setStyle(
            MediaStyleNotificationHelper.MediaStyle(mediaSession)
              .setShowActionsInCompactView(0, 1, 2)
          )
        }
      }

      return builder.build()
    }
  }
}
