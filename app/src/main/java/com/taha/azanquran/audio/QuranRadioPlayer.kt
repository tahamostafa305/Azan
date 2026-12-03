package com.taha.azanquran.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.taha.azanquran.widget.NoorAzanWidgetProvider
import com.taha.azanquran.widget.QuranRadioWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.net.ConnectException
import java.net.InetAddress
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class QuranRadioStation(
  val id: String,
  val nameAr: String,
  val nameEn: String,
  val subtitleAr: String,
  val subtitleEn: String,
  val streamUrl: String,
  val fallbackUrls: List<String> = emptyList(),
)

data class QuranRadioUiState(
  val currentStation: QuranRadioStation? = null,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val errorMessage: String? = null,
  val errorMessageEn: String? = null,
  val isOfflineError: Boolean = false,
  val sleepTimerMinutes: Int? = null,
)

/**
 * Verified live Islamic & Quran Radio streaming player powered by Jetpack Media3 ExoPlayer
 * and OkHttpDataSource. Performs pre-flight network connectivity and DNS host resolution checks
 * before preparing ExoPlayer so offline/unreachable states surface a clean UI message instead of
 * triggering ExoPlayerImplInternal UnknownHostException playback errors.
 */
object QuranRadioPlayer {

  private const val PREFS_NAME = "taha_quran_radio_widget_prefs"
  private const val KEY_STATION_ID = "selected_station_id"

  private const val OFFLINE_ERROR_AR =
    "لا يوجد اتصال بالإنترنت — يرجى تشغيل Wi-Fi أو بيانات الهاتف للاستماع للبث المباشر"
  private const val OFFLINE_ERROR_EN =
    "No internet connection — connect to Wi-Fi or mobile data to stream live radio"
  private const val STREAM_ERROR_AR =
    "تعذر الاتصال بالبث المباشر — تأكد من الإنترنت أو جرّب إذاعة أخرى"
  private const val STREAM_ERROR_EN =
    "Unable to reach live stream — check your connection or try another station"

  val stations: List<QuranRadioStation> = listOf(
    QuranRadioStation(
      id = "cairo_quran",
      nameAr = "إذاعة القرآن الكريم — القاهرة",
      nameEn = "Cairo Quran Radio (Live)",
      subtitleAr = "بث مباشر على مدار الساعة • 98.2 FM",
      subtitleEn = "24/7 Live Broadcast • Cairo 98.2 FM",
      streamUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
      fallbackUrls = listOf(
        "https://n12.radiojar.com/8s5u5tpdtwzuv",
        "https://n0d.radiojar.com/8s5u5tpdtwzuv",
        "https://radio.garden/api/ara/content/listen/vtWTDbUW/channel.mp3",
        "https://n0a.radiojar.com/8s5u5tpdtwzuv",
        "https://n05.radiojar.com/8s5u5tpdtwzuv",
        "https://n0e.radiojar.com/8s5u5tpdtwzuv",
      ),
    ),
    QuranRadioStation(
      id = "alafasy",
      nameAr = "إذاعة مشاري راشد العفاسي",
      nameEn = "Mishary Rashid Alafasy Radio",
      subtitleAr = "تلاوات مرتلة • الكويت",
      subtitleEn = "Murattal Recitations • Kuwait",
      streamUrl = "https://backup.qurango.net/radio/mishary_alafasi",
    ),
    QuranRadioStation(
      id = "abdulbasit_mujawwad",
      nameAr = "إذاعة عبد الباسط عبد الصمد (مجوّد)",
      nameEn = "Abdul Basit (Mujawwad)",
      subtitleAr = "تلاوات مجودة خالدة • مصر",
      subtitleEn = "Classic Mujawwad • Egypt",
      streamUrl = "https://backup.qurango.net/radio/abdulbasit_abdulsamad_mojawwad",
    ),
    QuranRadioStation(
      id = "husary",
      nameAr = "إذاعة محمود خليل الحصري",
      nameEn = "Mahmoud Khalil Al-Husary",
      subtitleAr = "تلاوة متقنة بالتجويد • مصر",
      subtitleEn = "Master Tajweed • Egypt",
      streamUrl = "https://backup.qurango.net/radio/mahmoud_khalil_alhussary",
    ),
    QuranRadioStation(
      id = "minshawi",
      nameAr = "إذاعة محمد صديق المنشاوي",
      nameEn = "Mohamed Siddiq El-Minshawi",
      subtitleAr = "تلاوات خاشعة • مصر",
      subtitleEn = "Heartfelt Murattal • Egypt",
      streamUrl = "https://backup.qurango.net/radio/mohammed_siddiq_alminshawi",
    ),
    QuranRadioStation(
      id = "maher",
      nameAr = "إذاعة ماهر المعيقلي",
      nameEn = "Maher Al Muaiqly Radio",
      subtitleAr = "إمام المسجد الحرام • مكة",
      subtitleEn = "Haramain Recitations • Makkah",
      streamUrl = "https://backup.qurango.net/radio/maher",
    ),
    QuranRadioStation(
      id = "yasser_dosari",
      nameAr = "إذاعة ياسر الدوسري",
      nameEn = "Yasser Al-Dosari Radio",
      subtitleAr = "تلاوات المسجد الحرام • مكة",
      subtitleEn = "Haramain Recitations • Makkah",
      streamUrl = "https://backup.qurango.net/radio/yasser_aldosari",
    ),
    QuranRadioStation(
      id = "nasser_qatami",
      nameAr = "إذاعة ناصر القطامي",
      nameEn = "Nasser Al-Qatami Radio",
      subtitleAr = "تلاوات هادئة ومؤثرة",
      subtitleEn = "Calm & Reflective Recitations",
      streamUrl = "https://backup.qurango.net/radio/nasser_alqatami",
    ),
    QuranRadioStation(
      id = "tarateel",
      nameAr = "إذاعة التلاوات الخاشعة (تراتيل)",
      nameEn = "Humble Recitations (Tarateel)",
      subtitleAr = "مختارات روحانية للسكينة",
      subtitleEn = "Tranquil Curated Recitations",
      streamUrl = "https://backup.qurango.net/radio/tarateel",
    ),
    QuranRadioStation(
      id = "tafseer",
      nameAr = "إذاعة تفسير القرآن الكريم",
      nameEn = "Quran Tafseer Radio",
      subtitleAr = "تفسير وتدبّر آيات القرآن",
      subtitleEn = "Exegesis & Reflections",
      streamUrl = "https://backup.qurango.net/radio/tafseer",
    ),
    QuranRadioStation(
      id = "athkar_masa",
      nameAr = "إذاعة الأذكار والأدعية اليومية",
      nameEn = "Daily Athkar & Supplications Radio",
      subtitleAr = "أذكار صوتية متواصلة",
      subtitleEn = "Continuous Audio Athkar",
      streamUrl = "https://backup.qurango.net/radio/athkar_masa",
      fallbackUrls = listOf("https://backup.qurango.net/radio/tarateel"),
    ),
  )

  private val _state = MutableStateFlow(QuranRadioUiState())
  val state: StateFlow<QuranRadioUiState> = _state.asStateFlow()

  private const val MAX_STREAM_REDIRECTS = 8

  internal fun normalizeStreamRedirectUrl(location: String, baseUrl: HttpUrl? = null): String? {
    val trimmed = location.trim()
    if (trimmed.isEmpty()) return null
    val resolved = baseUrl?.resolve(trimmed) ?: trimmed.toHttpUrlOrNull() ?: return null
    val upgraded = if (resolved.scheme.equals("http", ignoreCase = true)) {
      resolved.newBuilder().scheme("https").build()
    } else {
      resolved
    }
    return upgraded.toString()
  }

  private val redirectHttpsUpgradeInterceptor = Interceptor { chain ->
    var request = chain.request()
    var response: Response = chain.proceed(request)
    var redirectCount = 0
    while (response.code in intArrayOf(301, 302, 303, 307, 308) && redirectCount < MAX_STREAM_REDIRECTS) {
      val location = response.header("Location") ?: break
      val nextUrl = normalizeStreamRedirectUrl(location, request.url) ?: break
      val preserveMethod = response.code == 307 || response.code == 308
      response.close()
      val nextBuilder = request.newBuilder().url(nextUrl)
      if (!preserveMethod && request.method != "GET" && request.method != "HEAD") {
        nextBuilder.method("GET", null)
      }
      request = nextBuilder.build()
      response = chain.proceed(request)
      redirectCount++
    }
    response
  }

  internal val radioHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .followRedirects(false)
      .followSslRedirects(false)
      .addInterceptor(redirectHttpsUpgradeInterceptor)
      .retryOnConnectionFailure(true)
      .build()
  }

  private val probeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var probeJob: Job? = null
  private val requestToken = AtomicLong(0L)

  private var exoPlayer: ExoPlayer? = null
  private var lastAppContext: Context? = null
  private var activeUrls: List<String> = emptyList()
  private var activeUrlIndex: Int = 0
  private var reconnectAttempts: Int = 0
  private const val MAX_RECONNECT_ATTEMPTS: Int = 3
  private var reconnectRunnable: Runnable? = null

  internal var networkChecker: (Context) -> Boolean = ::isNetworkAvailable
  internal var hostResolver: (String) -> Boolean = ::isHostResolvable

  internal fun resetTestHooks() {
    networkChecker = ::isNetworkAvailable
    hostResolver = ::isHostResolvable
  }

  internal fun hasActiveExoPlayer(): Boolean = exoPlayer != null

  private val handler = Handler(Looper.getMainLooper())
  private val sleepRunnable = Runnable {
    stop()
  }

  private fun cancelPendingReconnect() {
    reconnectRunnable?.let { handler.removeCallbacks(it) }
    reconnectRunnable = null
  }

  fun onPlaybackReady() {
    reconnectAttempts = 0
    cancelPendingReconnect()
  }

  private fun retryCurrentStationWithBackoff(context: Context, delayMillis: Long) {
    cancelPendingReconnect()
    val station = _state.value.currentStation ?: return
    val token = requestToken.get()
    updateState(
      _state.value.copy(
        isPlaying = false,
        isBuffering = true,
        isOfflineError = false,
        errorMessage = null,
        errorMessageEn = null,
      )
    )
    val runnable = Runnable {
      if (requestToken.get() != token) return@Runnable
      if (!networkChecker(context.applicationContext)) {
        reconnectAttempts = 0
        runCatching { exoPlayer?.stop() }
        updateState(
          _state.value.copy(
            isPlaying = false,
            isBuffering = false,
            isOfflineError = true,
            errorMessage = OFFLINE_ERROR_AR,
            errorMessageEn = OFFLINE_ERROR_EN,
          )
        )
        return@Runnable
      }
      playStationInternal(context.applicationContext, station, resetReconnectCounter = false)
    }
    reconnectRunnable = runnable
    handler.postDelayed(runnable, delayMillis)
  }

  fun handlePlaybackError(context: Context, onOfflineError: () -> Unit) {
    val appCtx = context.applicationContext
    if (!networkChecker(appCtx)) {
      reconnectAttempts = 0
      cancelPendingReconnect()
      runCatching { exoPlayer?.stop() }
      onOfflineError()
      return
    }

    if (reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
      reconnectAttempts++
      retryCurrentStationWithBackoff(appCtx, delayMillis = reconnectAttempts * 2_000L)
    } else {
      reconnectAttempts = 0
      cancelPendingReconnect()
      runCatching { exoPlayer?.stop() }
      onOfflineError()
    }
  }

  private fun runOnMain(block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
      block()
    } else {
      handler.post(block)
    }
  }

  fun getPersistedStation(context: Context): QuranRadioStation {
    val savedId = runCatching {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_STATION_ID, null)
    }.getOrNull()
    return stations.firstOrNull { it.id == savedId } ?: stations.first()
  }

  private fun persistStationId(context: Context, stationId: String) {
    runCatching {
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_STATION_ID, stationId)
        .apply()
    }
  }

  private fun updateState(newState: QuranRadioUiState) {
    _state.value = newState
    val ctx = lastAppContext ?: return
    newState.currentStation?.let { persistStationId(ctx, it.id) }
    runCatching { QuranMediaPlaybackService.updateOrStartRadio(ctx, newState) }
    runCatching { QuranRadioWidgetProvider.requestUpdate(ctx) }
    runCatching { NoorAzanWidgetProvider.requestMainWidgetUpdate(ctx) }
    runCatching { com.taha.azanquran.notifications.QuranRadioTileService.requestTileUpdate(ctx) }
  }

  fun selectAndPlayAdjacentStation(context: Context, delta: Int) {
    val appCtx = context.applicationContext
    lastAppContext = appCtx
    val current = _state.value.currentStation ?: getPersistedStation(appCtx)
    val currentIdx = stations.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
    val nextIdx = (currentIdx + delta).mod(stations.size)
    val target = stations[nextIdx]
    persistStationId(appCtx, target.id)
    playStation(appCtx, target)
  }

  fun isNetworkAvailable(context: Context): Boolean {
    return runCatching {
      val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
      val activeNetwork = cm.activeNetwork ?: return false
      val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
      capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
  }

  internal fun isHostResolvable(host: String): Boolean {
    if (host.isBlank()) return false
    return runCatching {
      InetAddress.getAllByName(host).isNotEmpty()
    }.getOrDefault(false)
  }

  internal fun findFirstResolvableUrlIndex(urls: List<String>, startIndex: Int = 0): Int {
    for (idx in startIndex until urls.size) {
      val host = runCatching { urls[idx].toUri().host.orEmpty() }.getOrDefault("")
      if (host.isNotBlank() && hostResolver(host)) {
        return idx
      }
    }
    return -1
  }

  internal fun isNetworkThrowable(throwable: Throwable?): Boolean {
    var cursor = throwable
    var depth = 0
    while (cursor != null && depth < 12) {
      if (
        cursor is UnknownHostException ||
        cursor is ConnectException ||
        cursor is NoRouteToHostException ||
        cursor is SocketTimeoutException
      ) {
        return true
      }
      cursor = cursor.cause
      depth++
    }
    return false
  }

  @OptIn(UnstableApi::class)
  private fun ensureExoPlayer(context: Context): ExoPlayer {
    val existing = exoPlayer
    if (existing != null) return existing

    val appCtx = context.applicationContext
    lastAppContext = appCtx

    val dataSourceFactory = OkHttpDataSource.Factory(radioHttpClient)
      .setUserAgent(OkHttpAyahAudioFetcher.AUDIO_USER_AGENT)
      .setDefaultRequestProperties(
        mapOf(
          "Icy-MetaData" to "0",
          "Accept" to "*/*",
        )
      )

    val audioAttributes = AudioAttributes.Builder()
      .setUsage(C.USAGE_MEDIA)
      .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
      .build()

    val player = ExoPlayer.Builder(appCtx)
      .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
      .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
      .setHandleAudioBecomingNoisy(true)
      .build()

    player.addListener(object : Player.Listener {
      override fun onPlaybackStateChanged(playbackState: Int) {
        when (playbackState) {
          Player.STATE_BUFFERING -> {
            updateState(
              _state.value.copy(
                isBuffering = true,
                errorMessage = null,
                errorMessageEn = null,
                isOfflineError = false,
              )
            )
          }
          Player.STATE_READY -> {
            onPlaybackReady()
            updateState(
              _state.value.copy(
                isPlaying = player.playWhenReady,
                isBuffering = false,
                errorMessage = null,
                errorMessageEn = null,
                isOfflineError = false,
              )
            )
          }
          Player.STATE_ENDED, Player.STATE_IDLE -> {
            updateState(
              _state.value.copy(
                isPlaying = false,
                isBuffering = false,
              )
            )
          }
        }
      }

      override fun onIsPlayingChanged(isPlaying: Boolean) {
        updateState(
          _state.value.copy(
            isPlaying = isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
          )
        )
      }

      override fun onPlayerError(error: PlaybackException) {
        val ctx = lastAppContext
        val offlineNow = ctx != null && !networkChecker(ctx)
        if (offlineNow) {
          reconnectAttempts = 0
          cancelPendingReconnect()
          runCatching { player.stop() }
          updateState(
            _state.value.copy(
              isPlaying = false,
              isBuffering = false,
              isOfflineError = true,
              errorMessage = OFFLINE_ERROR_AR,
              errorMessageEn = OFFLINE_ERROR_EN,
            )
          )
          return
        }

        val nextStartIndex = activeUrlIndex + 1
        if (nextStartIndex in activeUrls.indices && ctx != null) {
          val urlsSnapshot = activeUrls
          val token = requestToken.get()
          probeJob?.cancel()
          probeJob = probeScope.launch {
            val resolvedIndex = findFirstResolvableUrlIndex(urlsSnapshot, nextStartIndex)
            runOnMain {
              if (requestToken.get() != token) return@runOnMain
              if (resolvedIndex in urlsSnapshot.indices) {
                prepareAndPlayResolvedUrl(ctx, urlsSnapshot, resolvedIndex)
              } else {
                reconnectAttempts = 0
                updateState(
                  _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    isOfflineError = true,
                    errorMessage = OFFLINE_ERROR_AR,
                    errorMessageEn = OFFLINE_ERROR_EN,
                  )
                )
              }
            }
          }
          return
        }

        if (ctx != null) {
          handlePlaybackError(ctx) {
            updateState(
              _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                isOfflineError = !networkChecker(ctx),
                errorMessage = if (!networkChecker(ctx)) OFFLINE_ERROR_AR else STREAM_ERROR_AR,
                errorMessageEn = if (!networkChecker(ctx)) OFFLINE_ERROR_EN else STREAM_ERROR_EN,
              )
            )
          }
        } else {
          updateState(
            _state.value.copy(
              isPlaying = false,
              isBuffering = false,
              isOfflineError = false,
              errorMessage = STREAM_ERROR_AR,
              errorMessageEn = STREAM_ERROR_EN,
            )
          )
        }
      }
    })

    exoPlayer = player
    return player
  }

  private fun prepareAndPlayResolvedUrl(
    context: Context,
    urls: List<String>,
    index: Int,
  ) {
    activeUrls = urls
    activeUrlIndex = index
    runCatching {
      val player = ensureExoPlayer(context)
      player.stop()
      player.clearMediaItems()
      player.setMediaItem(MediaItem.fromUri(urls[index]))
      player.prepare()
      player.playWhenReady = true
    }.onFailure {
      releasePlayerOnly()
      updateState(
        _state.value.copy(
          isPlaying = false,
          isBuffering = false,
          isOfflineError = false,
          errorMessage = STREAM_ERROR_AR,
          errorMessageEn = STREAM_ERROR_EN,
        )
      )
    }
  }

  fun playStation(context: Context, station: QuranRadioStation) {
    playStationInternal(context, station, resetReconnectCounter = true)
  }

  private fun playStationInternal(
    context: Context,
    station: QuranRadioStation,
    resetReconnectCounter: Boolean,
  ) {
    val appCtx = context.applicationContext
    lastAppContext = appCtx
    persistStationId(appCtx, station.id)
    QuranMediaPlaybackService.pauseRecitationOnly()
    runOnMain {
      cancelPendingReconnect()
      if (resetReconnectCounter) {
        reconnectAttempts = 0
      }
      probeJob?.cancel()
      val token = requestToken.incrementAndGet()
      val candidateUrls = listOf(station.streamUrl) + station.fallbackUrls
      activeUrls = candidateUrls
      activeUrlIndex = 0

      if (!networkChecker(appCtx)) {
        runCatching { exoPlayer?.stop() }
        updateState(
          _state.value.copy(
            currentStation = station,
            isPlaying = false,
            isBuffering = false,
            isOfflineError = true,
            errorMessage = OFFLINE_ERROR_AR,
            errorMessageEn = OFFLINE_ERROR_EN,
          )
        )
        return@runOnMain
      }

      updateState(
        _state.value.copy(
          currentStation = station,
          isPlaying = false,
          isBuffering = true,
          isOfflineError = false,
          errorMessage = null,
          errorMessageEn = null,
        )
      )

      // Pre-resolve stream host on IO before preparing ExoPlayer so unreachable DNS/offline
      // environments never trigger noisy ExoPlayerImplInternal UnknownHostException errors.
      probeJob = probeScope.launch {
        val resolvedIndex = findFirstResolvableUrlIndex(candidateUrls, 0)
        runOnMain {
          if (requestToken.get() != token) return@runOnMain
          if (resolvedIndex in candidateUrls.indices && networkChecker(appCtx)) {
            prepareAndPlayResolvedUrl(appCtx, candidateUrls, resolvedIndex)
          } else {
            runCatching { exoPlayer?.stop() }
            updateState(
              _state.value.copy(
                currentStation = station,
                isPlaying = false,
                isBuffering = false,
                isOfflineError = true,
                errorMessage = OFFLINE_ERROR_AR,
                errorMessageEn = OFFLINE_ERROR_EN,
              )
            )
          }
        }
      }
    }
  }

  fun togglePlayPause(context: Context) {
    lastAppContext = context.applicationContext
    runOnMain {
      val cur = _state.value
      val station = cur.currentStation ?: getPersistedStation(context)
      val player = exoPlayer
      if (player != null && cur.isPlaying) {
        runCatching { player.pause() }
        updateState(cur.copy(isPlaying = false, isBuffering = false))
      } else if (cur.isBuffering) {
        probeJob?.cancel()
        requestToken.incrementAndGet()
        runCatching { player?.pause() }
        updateState(cur.copy(isPlaying = false, isBuffering = false))
      } else if (player != null && player.playbackState == Player.STATE_READY && networkChecker(context.applicationContext)) {
        runCatching {
          player.seekToDefaultPosition()
          player.play()
        }
        updateState(cur.copy(isPlaying = true, errorMessage = null, errorMessageEn = null, isOfflineError = false))
      } else {
        playStation(context, station)
      }
    }
  }

  fun setSleepTimer(minutes: Int?) {
    handler.removeCallbacks(sleepRunnable)
    if (minutes != null && minutes > 0) {
      handler.postDelayed(sleepRunnable, minutes * 60_000L)
      updateState(_state.value.copy(sleepTimerMinutes = minutes))
    } else {
      updateState(_state.value.copy(sleepTimerMinutes = null))
    }
  }

  fun pauseIfPlaying() {
    val cur = _state.value
    if (!cur.isPlaying && !cur.isBuffering) return
    cancelPendingReconnect()
    reconnectAttempts = 0
    probeJob?.cancel()
    requestToken.incrementAndGet()
    runOnMain {
      runCatching { exoPlayer?.pause() }
      updateState(_state.value.copy(isPlaying = false, isBuffering = false))
    }
  }

  fun stop() {
    handler.removeCallbacks(sleepRunnable)
    cancelPendingReconnect()
    reconnectAttempts = 0
    probeJob?.cancel()
    requestToken.incrementAndGet()
    runOnMain {
      releasePlayerOnly()
      updateState(QuranRadioUiState())
    }
  }

  private fun releasePlayerOnly() {
    val player = exoPlayer
    exoPlayer = null
    activeUrls = emptyList()
    activeUrlIndex = 0
    player?.run {
      runCatching { stop() }
      runCatching { release() }
    }
  }
}
