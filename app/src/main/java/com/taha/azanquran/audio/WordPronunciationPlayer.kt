package com.taha.azanquran.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Lightweight singleton helper for tap-to-pronounce word-by-word Quran audio.
 * Caches fetched MP3 bytes under `filesDir/wbw_audio_cache/` and safely guards
 * MediaPlayer / offline errors so it never crashes on devices or Robolectric.
 */
object WordPronunciationPlayer {

  const val CACHE_DIR_NAME = "wbw_audio_cache"

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val playbackToken = AtomicLong(0L)
  private var mediaPlayer: MediaPlayer? = null
  private var fetchJob: Job? = null
  private var appContext: Context? = null
  private var audioFocusRequest: AudioFocusRequest? = null
  private var hasAudioFocus: Boolean = false
  private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { _ -> }

  private val _playingWordPosition = MutableStateFlow<Int?>(null)
  val playingWordPosition: StateFlow<Int?> = _playingWordPosition.asStateFlow()

  val isPlayingWordPosition: Int?
    get() = _playingWordPosition.value

  internal var audioBytesFetcher: (suspend (String) -> ByteArray)? = null

  fun cacheFileFor(filesRoot: File, audioUrl: String): File {
    val dir = File(filesRoot, CACHE_DIR_NAME)
    val digest = MessageDigest.getInstance("SHA-256")
      .digest(audioUrl.toByteArray(Charsets.UTF_8))
      .joinToString("") { "%02x".format(it) }
      .take(16)
    val leaf = audioUrl.substringAfterLast('/').substringBefore('?')
      .replace(Regex("[^A-Za-z0-9._-]"), "_")
      .ifBlank { "word.mp3" }
    val fileName = if (leaf.endsWith(".mp3", ignoreCase = true)) "${digest}_$leaf" else "${digest}_$leaf.mp3"
    return File(dir, fileName)
  }

  fun playWord(
    context: Context,
    wordPosition: Int,
    audioUrl: String?,
    onError: ((String) -> Unit)? = null,
  ) {
    val normalizedUrl = audioUrl?.trim().orEmpty()
    if (normalizedUrl.isEmpty()) {
      onError?.invoke("Pronunciation audio is unavailable for this word.")
      return
    }

    val appCtx = context.applicationContext ?: context
    appContext = appCtx
    stop()
    val token = playbackToken.incrementAndGet()
    _playingWordPosition.value = wordPosition

    val cacheFile = cacheFileFor(appCtx.filesDir, normalizedUrl)
    if (cacheFile.exists() && cacheFile.isFile && cacheFile.length() > 128L) {
      playFromFile(appCtx, cacheFile, token, onError)
      return
    }

    if (!QuranRadioPlayer.isNetworkAvailable(appCtx)) {
      if (playbackToken.get() == token) {
        _playingWordPosition.value = null
      }
      onError?.invoke("Pronunciation audio is unavailable offline.")
      return
    }

    fetchJob = scope.launch {
      val downloaded = withContext(Dispatchers.IO) {
        runCatching {
          val bytes = audioBytesFetcher?.invoke(normalizedUrl) ?: fetchWordAudioBytes(normalizedUrl)
          cacheFile.parentFile?.mkdirs()
          val tmp = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
          tmp.writeBytes(bytes)
          if (cacheFile.exists()) cacheFile.delete()
          if (!tmp.renameTo(cacheFile)) {
            cacheFile.writeBytes(bytes)
            tmp.delete()
          }
          cacheFile
        }.getOrNull()
      }
      if (playbackToken.get() != token) return@launch
      if (downloaded != null && downloaded.exists() && downloaded.length() > 128L) {
        playFromFile(appCtx, downloaded, token, onError)
      } else {
        _playingWordPosition.value = null
        onError?.invoke("Unable to play word pronunciation.")
      }
    }
  }

  fun stop() {
    playbackToken.incrementAndGet()
    fetchJob?.cancel()
    fetchJob = null
    _playingWordPosition.value = null
    releasePlayerOnly()
    abandonAudioFocus()
  }

  private fun wordAudioAttributes(): AudioAttributes =
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_MEDIA)
      .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
      .build()

  private fun requestAudioFocus(context: Context) {
    runCatching {
      val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      if (hasAudioFocus) return
      val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
          .setAudioAttributes(wordAudioAttributes())
          .setOnAudioFocusChangeListener(audioFocusChangeListener)
          .build()
          .also { audioFocusRequest = it }
        am.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        am.requestAudioFocus(
          audioFocusChangeListener,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
        )
      }
      hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }
  }

  private fun abandonAudioFocus() {
    runCatching {
      val ctx = appContext ?: return
      val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      val req = audioFocusRequest
      if (!hasAudioFocus && req == null) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        req?.let { am.abandonAudioFocusRequest(it) }
      } else {
        @Suppress("DEPRECATION")
        am.abandonAudioFocus(audioFocusChangeListener)
      }
      audioFocusRequest = null
      hasAudioFocus = false
    }
  }

  private fun playFromFile(
    context: Context,
    file: File,
    token: Long,
    onError: ((String) -> Unit)?,
  ) {
    if (playbackToken.get() != token) return
    runCatching { QuranMediaPlaybackService.pauseAllQuranPlayback() }
    requestAudioFocus(context)
    val started = runCatching {
      val player = MediaPlayer()
      mediaPlayer = player
      player.apply {
        setAudioAttributes(wordAudioAttributes())
        runCatching {
          setDataSource(file.absolutePath)
        }.onFailure {
          FileInputStream(file).use { fis -> setDataSource(fis.fd) }
        }
        setOnPreparedListener { mp ->
          if (mediaPlayer === mp && playbackToken.get() == token) {
            runCatching { mp.start() }.onFailure {
              _playingWordPosition.value = null
              releasePlayerOnly()
              abandonAudioFocus()
              onError?.invoke("Unable to play word pronunciation.")
            }
          }
        }
        setOnCompletionListener { mp ->
          if (mediaPlayer === mp && playbackToken.get() == token) {
            _playingWordPosition.value = null
            releasePlayerOnly()
            abandonAudioFocus()
          }
        }
        setOnErrorListener { mp, _, _ ->
          if (mediaPlayer === mp && playbackToken.get() == token) {
            _playingWordPosition.value = null
            releasePlayerOnly()
            abandonAudioFocus()
            onError?.invoke("Unable to play word pronunciation.")
          }
          true
        }
        prepareAsync()
      }
      true
    }.getOrElse {
      _playingWordPosition.value = null
      releasePlayerOnly()
      abandonAudioFocus()
      false
    }

    if (!started) {
      onError?.invoke("Unable to play word pronunciation.")
    }
  }

  private fun fetchWordAudioBytes(url: String): ByteArray {
    val req = Request.Builder()
      .url(url)
      .header("User-Agent", OkHttpAyahAudioFetcher.AUDIO_USER_AGENT)
      .header("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
      .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IOException("HTTP ${resp.code} for $url")
      }
      val contentType = resp.header("Content-Type")?.lowercase().orEmpty()
      if (contentType.contains("text/html") || contentType.contains("application/json")) {
        throw IOException("Unexpected content type '$contentType' for $url")
      }
      val bytes = resp.body?.bytes() ?: throw IOException("Empty response body for $url")
      if (bytes.size < 128) {
        throw IOException("Truncated word audio payload (${bytes.size} bytes)")
      }
      return bytes
    }
  }

  private fun releasePlayerOnly() {
    mediaPlayer?.let { mp ->
      runCatching { if (mp.isPlaying) mp.stop() }
      runCatching { mp.release() }
    }
    mediaPlayer = null
  }
}
