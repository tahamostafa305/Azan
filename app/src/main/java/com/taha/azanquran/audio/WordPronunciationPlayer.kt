package com.taha.azanquran.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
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
    stop()
    val token = playbackToken.incrementAndGet()
    _playingWordPosition.value = wordPosition

    val cacheFile = cacheFileFor(appCtx.filesDir, normalizedUrl)
    if (cacheFile.exists() && cacheFile.isFile && cacheFile.length() > 128L) {
      playFromFile(cacheFile, token, onError)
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
        playFromFile(downloaded, token, onError)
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
  }

  private fun playFromFile(
    file: File,
    token: Long,
    onError: ((String) -> Unit)?,
  ) {
    if (playbackToken.get() != token) return
    val started = runCatching {
      val player = MediaPlayer()
      mediaPlayer = player
      player.apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        )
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
              onError?.invoke("Unable to play word pronunciation.")
            }
          }
        }
        setOnCompletionListener { mp ->
          if (mediaPlayer === mp && playbackToken.get() == token) {
            _playingWordPosition.value = null
            releasePlayerOnly()
          }
        }
        setOnErrorListener { mp, _, _ ->
          if (mediaPlayer === mp && playbackToken.get() == token) {
            _playingWordPosition.value = null
            releasePlayerOnly()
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
