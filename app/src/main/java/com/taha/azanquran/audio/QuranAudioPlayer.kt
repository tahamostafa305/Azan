package com.taha.azanquran.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.quran.QuranFallbackData
import com.taha.azanquran.notifications.AzanNotificationHelper
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuranPlaybackState(
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val surahNumber: Int? = null,
  val surahName: String = "",
  val currentAyahIndex: Int = -1,
  val currentAyahNumber: Int = 0,
  val currentPageNumber: Int = 0,
  val totalAyahs: Int = 0,
  val reciter: QuranReciter = QuranReciter.ALAFASY,
  val isOfflineSource: Boolean = false,
  val playbackSpeed: Float = 1.0f,
  val repeatPerAyah: Int = 1, // 1 = once, 3, 5, 10, 0 = infinite
  val currentRepeatIteration: Int = 1,
  val repeatPauseSeconds: Int = 0, // 0, 2, 4, 6
  val rangeRepeatCount: Int = 0, // 0 = infinite, or 1, 3, 5, 10
  val currentRangeIteration: Int = 1,
  val loopStartAyah: Int? = null,
  val loopEndAyah: Int? = null,
  val sleepTimerMinutes: Int? = null,
  val sleepTimerEndMillis: Long? = null,
  val errorMessage: String? = null,
)

class QuranAudioPlayer(
  private val appContext: Context? = null,
  mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
  private val localFileProvider: ((QuranReciter, Int) -> File?)? = null,
) {

  private val _state = MutableStateFlow(QuranPlaybackState())
  val state: StateFlow<QuranPlaybackState> = _state.asStateFlow()

  private var mediaPlayer: MediaPlayer? = null
  private var playlist: List<QuranAyah> = emptyList()
  private var continuousPlay: Boolean = true
  private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
  private var sleepTimerJob: Job? = null
  private var fetchJob: Job? = null
  private var prefetchJob: Job? = null
  private var repeatPauseJob: Job? = null
  private val playbackToken = AtomicLong(0L)
  private val audioFetcher by lazy { OkHttpAyahAudioFetcher() }

  /** Optional hook invoked when the final ayah of Surah 1..113 completes or [playNext] passes it. */
  var onSurahCompleted: ((completedSurahNumber: Int) -> Unit)? = null

  /** Internal test hook to intercept remote audio fetches without touching the network. */
  internal var audioBytesFetcher: (suspend (List<String>) -> ByteArray)? = null

  private val audioManager: AudioManager? by lazy {
    appContext?.applicationContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
  }
  private val playbackAudioAttributes: AudioAttributes by lazy {
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_MEDIA)
      .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
      .build()
  }
  private var audioFocusRequest: AudioFocusRequest? = null
  private var hasAudioFocus: Boolean = false
  private var pausedForTransientFocusLoss: Boolean = false
  private var pendingPlaybackSpeed: Float? = null

  private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
    when (focusChange) {
      AudioManager.AUDIOFOCUS_LOSS -> {
        hasAudioFocus = false
        pausedForTransientFocusLoss = false
        pauseForFocusLoss(abandonFocus = true)
      }
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
        val wasPlaying = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false) || _state.value.isPlaying
        pausedForTransientFocusLoss = wasPlaying
        pauseForFocusLoss(abandonFocus = false)
      }
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
        runCatching { mediaPlayer?.setVolume(DUCK_VOLUME, DUCK_VOLUME) }
      }
      AudioManager.AUDIOFOCUS_GAIN -> {
        hasAudioFocus = true
        runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
        if (pausedForTransientFocusLoss) {
          pausedForTransientFocusLoss = false
          val mp = mediaPlayer
          if (mp != null) {
            runCatching {
              applyPendingSpeedAndStart(mp)
              _state.value = _state.value.copy(isPlaying = true)
              appContext?.let { QuranMediaPlaybackService.updateOrStart(it, _state.value) }
            }
          }
        }
      }
    }
  }

  private fun pauseForFocusLoss(abandonFocus: Boolean) {
    repeatPauseJob?.cancel()
    repeatPauseJob = null
    runCatching {
      mediaPlayer?.let { mp ->
        if (mp.isPlaying) mp.pause()
      }
    }
    if (_state.value.isPlaying) {
      _state.value = _state.value.copy(isPlaying = false)
      appContext?.let { QuranMediaPlaybackService.updateOrStart(it, _state.value) }
    }
    if (abandonFocus) {
      abandonAudioFocus()
    }
  }

  private fun requestAudioFocus(): Boolean {
    val manager = audioManager ?: return true
    if (hasAudioFocus) return true
    val result = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val request = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
          .setAudioAttributes(playbackAudioAttributes)
          .setWillPauseWhenDucked(false)
          .setOnAudioFocusChangeListener(audioFocusChangeListener)
          .build()
          .also { audioFocusRequest = it }
        manager.requestAudioFocus(request)
      } else {
        @Suppress("DEPRECATION")
        manager.requestAudioFocus(
          audioFocusChangeListener,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN,
        )
      }
    }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
    hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    return hasAudioFocus
  }

  private fun abandonAudioFocus() {
    val manager = audioManager ?: return
    if (!hasAudioFocus && audioFocusRequest == null) return
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        audioFocusRequest?.let { manager.abandonAudioFocusRequest(it) }
      } else {
        @Suppress("DEPRECATION")
        manager.abandonAudioFocus(audioFocusChangeListener)
      }
    }
    hasAudioFocus = false
    pausedForTransientFocusLoss = false
  }

  private fun applyPendingSpeedAndStart(mp: MediaPlayer) {
    val speedToApply = pendingPlaybackSpeed
    pendingPlaybackSpeed = null
    if (speedToApply != null) {
      runCatching { mp.playbackParams = PlaybackParams().setSpeed(speedToApply) }
    }
    if (!mp.isPlaying) {
      mp.start()
    }
  }

  fun setPlaybackSpeed(speed: Float) {
    val safeSpeed = speed.coerceIn(0.75f, 1.5f)
    _state.value = _state.value.copy(playbackSpeed = safeSpeed)
    runCatching {
      val mp = mediaPlayer ?: return
      if (mp.isPlaying) {
        mp.playbackParams = PlaybackParams().setSpeed(safeSpeed)
        pendingPlaybackSpeed = null
      } else {
        // Setting playbackParams on a paused MediaPlayer auto-resumes it on Android;
        // defer applying the new speed until the next resume/start.
        pendingPlaybackSpeed = safeSpeed
      }
    }
  }

  fun setRepeatPerAyah(count: Int) {
    val valid = if (count in setOf(0, 1, 3, 5, 10)) count else 1
    _state.value = _state.value.copy(repeatPerAyah = valid, currentRepeatIteration = 1)
  }

  fun setRepeatPauseSeconds(seconds: Int) {
    val valid = if (seconds in VALID_REPEAT_PAUSE_SECONDS) seconds else 0
    _state.value = _state.value.copy(repeatPauseSeconds = valid)
  }

  fun setRangeRepeatCount(count: Int) {
    val valid = if (count in VALID_RANGE_REPEAT_COUNTS) count else 0
    _state.value = _state.value.copy(rangeRepeatCount = valid, currentRangeIteration = 1)
  }

  fun setAyahLoopRange(startAyah: Int?, endAyah: Int?) {
    if (startAyah == null || endAyah == null) {
      _state.value = _state.value.copy(
        loopStartAyah = null,
        loopEndAyah = null,
        currentRangeIteration = 1,
      )
    } else {
      val s = minOf(startAyah, endAyah)
      val e = maxOf(startAyah, endAyah)
      _state.value = _state.value.copy(
        loopStartAyah = s,
        loopEndAyah = e,
        currentRangeIteration = 1,
      )
    }
  }

  fun setSleepTimer(minutes: Int?) {
    sleepTimerJob?.cancel()
    if (minutes == null || minutes <= 0) {
      _state.value = _state.value.copy(sleepTimerMinutes = null, sleepTimerEndMillis = null)
      return
    }
    val endAt = System.currentTimeMillis() + minutes * 60_000L
    _state.value = _state.value.copy(sleepTimerMinutes = minutes, sleepTimerEndMillis = endAt)
    sleepTimerJob = scope.launch {
      delay(minutes * 60_000L)
      stop()
    }
  }

  fun playAyah(
    surahNumber: Int,
    surahName: String,
    ayahs: List<QuranAyah>,
    startIndex: Int,
    reciter: QuranReciter,
    autoAdvance: Boolean = true,
    iteration: Int = 1,
  ) {
    if (startIndex !in ayahs.indices) return
    playlist = ayahs
    continuousPlay = autoAdvance
    val target = ayahs[startIndex]
    val offlineFile = localFileProvider?.invoke(reciter, target.globalNumber)
      ?.takeIf { it.exists() && it.isFile && it.length() > 0L }
    val streamCacheFile = resolveStreamCacheFile(reciter, target.globalNumber)
      ?.takeIf { it.exists() && it.isFile && it.length() > 256L }
    val readyLocalFile = offlineFile ?: streamCacheFile

    if (readyLocalFile == null && target.audioUrl.isBlank()) {
      _state.value = _state.value.copy(errorMessage = "Audio unavailable for Ayah ${target.numberInSurah}")
      return
    }

    AzanNotificationHelper.stopPreview()
    QuranRadioPlayer.pauseIfPlaying()
    fetchJob?.cancel()
    fetchJob = null
    prefetchJob?.cancel()
    prefetchJob = null
    repeatPauseJob?.cancel()
    repeatPauseJob = null
    releasePlayerOnly()
    val token = playbackToken.incrementAndGet()

    val prev = _state.value
    _state.value = prev.copy(
      isPlaying = false,
      isBuffering = true,
      surahNumber = surahNumber,
      surahName = surahName,
      currentAyahIndex = startIndex,
      currentAyahNumber = target.numberInSurah,
      currentPageNumber = target.page,
      totalAyahs = ayahs.size,
      reciter = reciter,
      isOfflineSource = offlineFile != null,
      currentRepeatIteration = iteration,
      errorMessage = null,
    )

    if (readyLocalFile != null) {
      startMediaPlayerFromFile(
        file = readyLocalFile,
        isCachedOffline = offlineFile != null,
        token = token,
        surahNumber = surahNumber,
        surahName = surahName,
        reciter = reciter,
        playbackSpeed = prev.playbackSpeed,
      )
      return
    }

    if (appContext != null && !QuranRadioPlayer.isNetworkAvailable(appContext)) {
      _state.value = _state.value.copy(
        isPlaying = false,
        isBuffering = false,
        errorMessage = "No internet connection. Connect to stream or download this Surah for offline listening.",
      )
      return
    }

    // Fetch remote MP3 reliably via OkHttp with bitrate fallback and audio payload validation
    // so Android's native MediaPlayer never directly opens fragile HTTPS connections.
    val cacheTarget = resolveStreamCacheFile(reciter, target.globalNumber)
    val candidates = QuranFallbackData.candidateAudioUrlsFor(
      globalAyah = target.globalNumber,
      reciter = reciter,
      primaryUrl = target.audioUrl,
    )
    fetchJob = scope.launch {
      val downloadedFile = withContext(Dispatchers.IO) {
        runCatching {
          val bytes = audioBytesFetcher?.invoke(candidates) ?: audioFetcher.fetchFirstValidAudio(candidates)
          val dest = cacheTarget ?: File.createTempFile("ayah_${target.globalNumber}_", ".mp3")
          dest.parentFile?.mkdirs()
          val tmp = File(dest.parentFile, "${dest.name}.tmp")
          tmp.writeBytes(bytes)
          if (dest.exists()) dest.delete()
          if (!tmp.renameTo(dest)) {
            dest.writeBytes(bytes)
            tmp.delete()
          }
          dest
        }.getOrNull()
      }
      if (playbackToken.get() != token) return@launch
      if (downloadedFile != null && downloadedFile.exists() && downloadedFile.length() > 256L) {
        startMediaPlayerFromFile(
          file = downloadedFile,
          isCachedOffline = false,
          token = token,
          surahNumber = surahNumber,
          surahName = surahName,
          reciter = reciter,
          playbackSpeed = _state.value.playbackSpeed,
        )
      } else {
        _state.value = _state.value.copy(
          isPlaying = false,
          isBuffering = false,
          errorMessage = "Unable to stream audio. Check your connection or download this Surah for offline listening.",
        )
      }
    }
  }

  private fun prefetchNextAyah(currentIndex: Int, reciter: QuranReciter, token: Long) {
    if (!continuousPlay) return
    val nextAyah = playlist.getOrNull(currentIndex + 1) ?: return
    val offlineFile = localFileProvider?.invoke(reciter, nextAyah.globalNumber)
      ?.takeIf { it.exists() && it.isFile && it.length() > 0L }
    if (offlineFile != null) return
    val cacheTarget = resolveStreamCacheFile(reciter, nextAyah.globalNumber) ?: return
    if (cacheTarget.exists() && cacheTarget.isFile && cacheTarget.length() > 256L) return
    if (nextAyah.audioUrl.isBlank()) return
    if (appContext != null && !QuranRadioPlayer.isNetworkAvailable(appContext)) return

    val candidates = QuranFallbackData.candidateAudioUrlsFor(
      globalAyah = nextAyah.globalNumber,
      reciter = reciter,
      primaryUrl = nextAyah.audioUrl,
    )
    prefetchJob?.cancel()
    prefetchJob = scope.launch(Dispatchers.IO) {
      if (playbackToken.get() != token) return@launch
      runCatching {
        val bytes = audioBytesFetcher?.invoke(candidates) ?: audioFetcher.fetchFirstValidAudio(candidates)
        if (playbackToken.get() != token || bytes.size <= 256) return@runCatching
        cacheTarget.parentFile?.mkdirs()
        val tmp = File(cacheTarget.parentFile, "${cacheTarget.name}.prefetch.tmp")
        tmp.writeBytes(bytes)
        if (!cacheTarget.exists()) {
          if (!tmp.renameTo(cacheTarget)) {
            cacheTarget.writeBytes(bytes)
            tmp.delete()
          }
        } else {
          tmp.delete()
        }
      }
    }
  }

  private fun resolveStreamCacheFile(reciter: QuranReciter, globalNumber: Int): File? {
    val ctx = appContext ?: return null
    val dir = File(ctx.applicationContext.cacheDir, "ayah_stream_cache/${reciter.editionId}")
    return File(dir, "$globalNumber.mp3")
  }

  private fun startMediaPlayerFromFile(
    file: File,
    isCachedOffline: Boolean,
    token: Long,
    surahNumber: Int,
    surahName: String,
    reciter: QuranReciter,
    playbackSpeed: Float,
  ) {
    if (playbackToken.get() != token) return
    try {
      val player = MediaPlayer()
      mediaPlayer = player
      player.apply {
        setAudioAttributes(playbackAudioAttributes)
        runCatching {
          setDataSource(file.absolutePath)
        }.onFailure {
          FileInputStream(file).use { fis -> setDataSource(fis.fd) }
        }
        setOnPreparedListener { mp ->
          if (mediaPlayer === mp && playbackToken.get() == token) {
            try {
              if (requestAudioFocus()) {
                val targetSpeed = _state.value.playbackSpeed
                if (targetSpeed != 1.0f || pendingPlaybackSpeed != null) {
                  runCatching { mp.playbackParams = PlaybackParams().setSpeed(targetSpeed) }
                }
                pendingPlaybackSpeed = null
                mp.setVolume(1.0f, 1.0f)
                if (!mp.isPlaying) {
                  mp.start()
                }
                _state.value = _state.value.copy(isPlaying = true, isBuffering = false, errorMessage = null)
                appContext?.let { QuranMediaPlaybackService.updateOrStart(it, _state.value) }
                prefetchNextAyah(
                  currentIndex = _state.value.currentAyahIndex,
                  reciter = reciter,
                  token = token,
                )
              } else {
                _state.value = _state.value.copy(isPlaying = false, isBuffering = false)
              }
            } catch (_: IllegalStateException) {
              stop()
            }
          }
        }
        setOnCompletionListener { mp ->
          if (mediaPlayer !== mp || playbackToken.get() != token) return@setOnCompletionListener
          val cur = _state.value
          val repeatLimit = cur.repeatPerAyah
          val pauseMillis = cur.repeatPauseSeconds.coerceAtLeast(0) * 1_000L

          fun scheduleOrRunAfterPause(action: () -> Unit) {
            if (pauseMillis > 0L) {
              repeatPauseJob?.cancel()
              repeatPauseJob = scope.launch {
                delay(pauseMillis)
                if (playbackToken.get() != token) return@launch
                repeatPauseJob = null
                action()
              }
            } else {
              action()
            }
          }

          if (repeatLimit == 0 || cur.currentRepeatIteration < repeatLimit) {
            scheduleOrRunAfterPause {
              playAyah(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahs = playlist,
                startIndex = cur.currentAyahIndex,
                reciter = reciter,
                autoAdvance = continuousPlay,
                iteration = cur.currentRepeatIteration + 1,
              )
            }
            return@setOnCompletionListener
          }

          val nextIdx = cur.currentAyahIndex + 1
          val loopStart = cur.loopStartAyah
          val loopEnd = cur.loopEndAyah
          if (loopStart != null && loopEnd != null && cur.currentAyahNumber >= loopEnd) {
            if (shouldStopRangeLoop(cur.rangeRepeatCount, cur.currentRangeIteration)) {
              stop()
              return@setOnCompletionListener
            }
            val loopStartIdx = playlist.indexOfFirst { it.numberInSurah == loopStart }
            if (loopStartIdx >= 0) {
              val nextRangeIteration = cur.currentRangeIteration + 1
              scheduleOrRunAfterPause {
                _state.value = _state.value.copy(currentRangeIteration = nextRangeIteration)
                playAyah(
                  surahNumber = surahNumber,
                  surahName = surahName,
                  ayahs = playlist,
                  startIndex = loopStartIdx,
                  reciter = reciter,
                  autoAdvance = continuousPlay,
                  iteration = 1,
                )
              }
              return@setOnCompletionListener
            }
          }

          if (continuousPlay && nextIdx in playlist.indices) {
            playAyah(
              surahNumber = surahNumber,
              surahName = surahName,
              ayahs = playlist,
              startIndex = nextIdx,
              reciter = reciter,
              autoAdvance = true,
              iteration = 1,
            )
          } else if (continuousPlay && surahNumber in 1..113 && onSurahCompleted != null) {
            onSurahCompleted?.invoke(surahNumber)
          } else {
            stop()
          }
        }
        setOnErrorListener { mp, _, _ ->
          if (mediaPlayer === mp) {
            // Remove corrupt cached file if non-offline stream cache failed
            if (!isCachedOffline) {
              runCatching { file.delete() }
            }
            _state.value = _state.value.copy(
              isPlaying = false,
              isBuffering = false,
              errorMessage = if (isCachedOffline) {
                "Could not play cached Ayah audio file."
              } else {
                "Unable to play Ayah audio. Please try again."
              },
            )
            releasePlayerOnly()
          }
          true
        }
        prepareAsync()
      }
    } catch (e: Exception) {
      _state.value = _state.value.copy(
        isPlaying = false,
        isBuffering = false,
        errorMessage = e.localizedMessage ?: "Audio playback failed",
      )
      releasePlayerOnly()
    }
  }

  fun pause() {
    repeatPauseJob?.cancel()
    repeatPauseJob = null
    val player = mediaPlayer
    try {
      if (player != null && player.isPlaying) {
        player.pause()
      }
      pausedForTransientFocusLoss = false
      abandonAudioFocus()
      val wasBuffering = _state.value.isBuffering || fetchJob?.isActive == true
      if (_state.value.isPlaying || wasBuffering) {
        if (wasBuffering) {
          fetchJob?.cancel()
          fetchJob = null
          playbackToken.incrementAndGet()
        }
        _state.value = _state.value.copy(isPlaying = false, isBuffering = false)
        appContext?.let { QuranMediaPlaybackService.updateOrStart(it, _state.value) }
      }
    } catch (_: Exception) {
    }
  }

  fun togglePlayPause() {
    if (_state.value.isBuffering || fetchJob?.isActive == true) {
      pause()
      return
    }
    val player = mediaPlayer
    if (player == null) {
      val cur = _state.value
      val sNum = cur.surahNumber
      if (sNum != null && cur.currentAyahIndex in playlist.indices) {
        playAyah(
          surahNumber = sNum,
          surahName = cur.surahName,
          ayahs = playlist,
          startIndex = cur.currentAyahIndex,
          reciter = cur.reciter,
          autoAdvance = continuousPlay,
          iteration = cur.currentRepeatIteration,
        )
      }
      return
    }
    try {
      if (player.isPlaying) {
        player.pause()
        pausedForTransientFocusLoss = false
        abandonAudioFocus()
        _state.value = _state.value.copy(isPlaying = false)
      } else {
        if (requestAudioFocus()) {
          player.setVolume(1.0f, 1.0f)
          applyPendingSpeedAndStart(player)
          _state.value = _state.value.copy(isPlaying = true)
        }
      }
      appContext?.let { QuranMediaPlaybackService.updateOrStart(it, _state.value) }
    } catch (_: Exception) {
    }
  }

  fun playNext() {
    val cur = _state.value
    val sNum = cur.surahNumber ?: return
    val nextIdx = cur.currentAyahIndex + 1
    if (nextIdx in playlist.indices) {
      playAyah(sNum, cur.surahName, playlist, nextIdx, cur.reciter, continuousPlay, iteration = 1)
    } else if (sNum in 1..113 && onSurahCompleted != null) {
      onSurahCompleted?.invoke(sNum)
    } else {
      stop()
    }
  }

  fun playPrevious() {
    val cur = _state.value
    val sNum = cur.surahNumber ?: return
    val prevIdx = cur.currentAyahIndex - 1
    if (prevIdx in playlist.indices) {
      playAyah(sNum, cur.surahName, playlist, prevIdx, cur.reciter, continuousPlay, iteration = 1)
    }
  }

  fun stop() {
    playbackToken.incrementAndGet()
    fetchJob?.cancel()
    fetchJob = null
    prefetchJob?.cancel()
    prefetchJob = null
    repeatPauseJob?.cancel()
    repeatPauseJob = null
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    releasePlayerOnly()
    abandonAudioFocus()
    _state.value = QuranPlaybackState(
      reciter = _state.value.reciter,
      playbackSpeed = _state.value.playbackSpeed,
      repeatPerAyah = _state.value.repeatPerAyah,
      repeatPauseSeconds = _state.value.repeatPauseSeconds,
      rangeRepeatCount = _state.value.rangeRepeatCount,
    )
    appContext?.let { QuranMediaPlaybackService.stopService(it) }
  }

  fun release() {
    stop()
    scope.cancel()
  }

  fun getCurrentPositionMs(): Long =
    runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)

  fun clearError() {
    _state.value = _state.value.copy(errorMessage = null)
  }

  private fun releasePlayerOnly() {
    mediaPlayer?.let { mp ->
      try {
        if (mp.isPlaying) mp.stop()
      } catch (_: Exception) {
      }
      try {
        mp.release()
      } catch (_: Exception) {
      }
    }
    mediaPlayer = null
  }

  companion object {
    private const val DUCK_VOLUME = 0.25f
    val VALID_REPEAT_PAUSE_SECONDS: Set<Int> = setOf(0, 2, 4, 6)
    val VALID_RANGE_REPEAT_COUNTS: Set<Int> = setOf(0, 1, 3, 5, 10)

    internal fun shouldStopRangeLoop(
      rangeRepeatCount: Int,
      currentRangeIteration: Int,
    ): Boolean = rangeRepeatCount > 0 && currentRangeIteration >= rangeRepeatCount
  }
}
