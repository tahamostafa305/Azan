package com.taha.azanquran.audio

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranFallbackData
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android Auto & Media3 [MediaLibraryService] exposing a browsable media tree for:
 * 1. Live Quran Radio Stations ([QuranRadioPlayer.stations])
 * 2. Downloaded Offline Surahs ([QuranOfflineAudioManager])
 * 3. Recent & Favorite Recitations (reading progress, bookmarks, and curated popular Surahs)
 */
@OptIn(UnstableApi::class)
class TahaAutoMediaLibraryService : MediaLibraryService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var exoPlayer: ExoPlayer? = null
  private var mediaLibrarySession: MediaLibrarySession? = null

  private val isArabicLocale: Boolean
    get() = Locale.getDefault().language.equals("ar", ignoreCase = true)

  override fun onCreate() {
    super.onCreate()
    val okHttpFactory = OkHttpDataSource.Factory(QuranRadioPlayer.radioHttpClient)
      .setUserAgent(OkHttpAyahAudioFetcher.AUDIO_USER_AGENT)
    val dataSourceFactory = DefaultDataSource.Factory(this, okHttpFactory)

    val audioAttributes = AudioAttributes.Builder()
      .setUsage(C.USAGE_MEDIA)
      .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
      .build()

    val player = ExoPlayer.Builder(this)
      .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
      .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
      .setHandleAudioBecomingNoisy(true)
      .build()

    exoPlayer = player
    mediaLibrarySession = MediaLibrarySession.Builder(this, player, AutoLibraryCallback())
      .setId(SESSION_ID)
      .build()
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
    return mediaLibrarySession
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    val player = exoPlayer
    if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
      stopSelf()
    }
  }

  override fun onDestroy() {
    mediaLibrarySession?.release()
    mediaLibrarySession = null
    exoPlayer?.release()
    exoPlayer = null
    serviceScope.cancel()
    super.onDestroy()
  }

  private inner class AutoLibraryCallback : MediaLibrarySession.Callback {

    override fun onGetLibraryRoot(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> {
      val rootItem = MediaItem.Builder()
        .setMediaId(MEDIA_ID_ROOT)
        .setMediaMetadata(
          MediaMetadata.Builder()
            .setTitle(if (isArabicLocale) "طه أذان والقرآن" else "Taha Azan & Quran")
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
            .build(),
        )
        .build()
      return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
    }

    override fun onGetChildren(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      parentId: String,
      page: Int,
      pageSize: Int,
      params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
      val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
      serviceScope.launch {
        try {
          val items = when (parentId) {
            MEDIA_ID_ROOT -> buildRootCategories()
            MEDIA_ID_RADIO_ROOT -> buildRadioItems()
            MEDIA_ID_OFFLINE_ROOT -> buildOfflineSurahItems()
            MEDIA_ID_RECENT_ROOT -> buildRecentAndFavoriteItems()
            else -> emptyList()
          }
          val paged = applyPagination(items, page, pageSize)
          future.set(LibraryResult.ofItemList(ImmutableList.copyOf(paged), params))
        } catch (_: Throwable) {
          future.set(LibraryResult.ofError(SessionError.ERROR_UNKNOWN))
        }
      }
      return future
    }

    override fun onGetItem(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> {
      val future = SettableFuture.create<LibraryResult<MediaItem>>()
      val job = serviceScope.launch {
        try {
          val item = resolveSingleItem(mediaId)
          if (item != null) {
            future.set(LibraryResult.ofItem(item, null))
          } else {
            future.set(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
          }
        } catch (_: Throwable) {
          future.set(LibraryResult.ofError(SessionError.ERROR_UNKNOWN))
        }
      }
      job.invokeOnCompletion {
        if (!future.isDone) {
          future.set(LibraryResult.ofError(SessionError.ERROR_UNKNOWN))
        }
      }
      return future
    }

    override fun onSetMediaItems(
      mediaSession: MediaSession,
      controller: MediaSession.ControllerInfo,
      mediaItems: MutableList<MediaItem>,
      startIndex: Int,
      startPositionMs: Long,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
      val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
      serviceScope.launch {
        try {
          val expanded = mutableListOf<MediaItem>()
          for (item in mediaItems) {
            expanded += expandPlayableMediaItem(item)
          }
          if (expanded.isEmpty()) {
            future.set(
              MediaSession.MediaItemsWithStartPosition(
                emptyList(),
                C.INDEX_UNSET,
                C.TIME_UNSET,
              ),
            )
          } else {
            withContext(Dispatchers.Main) {
              QuranMediaPlaybackService.pauseAllQuranPlayback()
            }
            val safeStart = startIndex.coerceIn(0, expanded.lastIndex)
            future.set(
              MediaSession.MediaItemsWithStartPosition(
                expanded,
                safeStart,
                if (startPositionMs >= 0L) startPositionMs else C.TIME_UNSET,
              ),
            )
          }
        } catch (_: Throwable) {
          future.set(
            MediaSession.MediaItemsWithStartPosition(
              mediaItems,
              startIndex.coerceAtLeast(0),
              startPositionMs,
            ),
          )
        }
      }
      return future
    }

    override fun onSearch(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      query: String,
      params: LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> {
      serviceScope.launch {
        val matches = searchCatalog(query)
        session.notifySearchResultChanged(browser, query, matches.size, params)
      }
      return Futures.immediateFuture(LibraryResult.ofVoid(params))
    }

    override fun onGetSearchResult(
      session: MediaLibrarySession,
      browser: MediaSession.ControllerInfo,
      query: String,
      page: Int,
      pageSize: Int,
      params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
      val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
      val job = serviceScope.launch {
        try {
          val matches = applyPagination(searchCatalog(query), page, pageSize)
          future.set(LibraryResult.ofItemList(ImmutableList.copyOf(matches), params))
        } catch (_: Throwable) {
          future.set(LibraryResult.ofError(SessionError.ERROR_UNKNOWN))
        }
      }
      job.invokeOnCompletion {
        if (!future.isDone) {
          future.set(LibraryResult.ofError(SessionError.ERROR_UNKNOWN))
        }
      }
      return future
    }
  }

  private fun buildRootCategories(): List<MediaItem> {
    val ar = isArabicLocale
    return listOf(
      browsableFolder(
        mediaId = MEDIA_ID_RADIO_ROOT,
        title = if (ar) "إذاعات القرآن المباشرة" else "Live Quran Radio",
        subtitle = if (ar) "بث مباشر على مدار الساعة" else "24/7 Live Recitations",
        mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
      ),
      browsableFolder(
        mediaId = MEDIA_ID_OFFLINE_ROOT,
        title = if (ar) "السور المحمّلة (بدون إنترنت)" else "Downloaded Offline Surahs",
        subtitle = if (ar) "تلاوات محفوظة على الجهاز" else "Saved locally for offline listening",
        mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS,
      ),
      browsableFolder(
        mediaId = MEDIA_ID_RECENT_ROOT,
        title = if (ar) "التلاوات الأخيرة والمفضلة" else "Recent & Favorite Recitations",
        subtitle = if (ar) "آخر قراءة والمحفوظات والسور المختارة" else "Continue listening & favorites",
        mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS,
      ),
    )
  }

  private fun buildRadioItems(): List<MediaItem> {
    val ar = isArabicLocale
    return QuranRadioPlayer.stations.map { station ->
      MediaItem.Builder()
        .setMediaId("$PREFIX_RADIO${station.id}")
        .setUri(station.streamUrl)
        .setMediaMetadata(
          MediaMetadata.Builder()
            .setTitle(if (ar) station.nameAr else station.nameEn)
            .setSubtitle(if (ar) station.subtitleAr else station.subtitleEn)
            .setArtist(if (ar) "إذاعة مباشرة" else "Live Radio")
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            .build(),
        )
        .build()
    }
  }

  private suspend fun buildOfflineSurahItems(): List<MediaItem> {
    val dao = runCatching { NoorAzanDatabase.getInstance(applicationContext).quranDao() }.getOrNull()
    val downloaded = runCatching { dao?.observeAllDownloadedAudio()?.first().orEmpty() }.getOrDefault(emptyList())
    val ar = isArabicLocale
    return downloaded
      .filter { it.downloadedAyahs > 0 }
      .mapNotNull { entry ->
        val meta = QuranCatalog.allSurahsMeta.firstOrNull { it.number == entry.surahNumber }
          ?: return@mapNotNull null
        val reciter = QuranReciter.fromId(entry.reciterId)
        val title = if (ar) meta.arabicName else "${meta.number}. ${meta.englishName}"
        val subtitle = if (ar) {
          "${reciter.displayName} • ${entry.downloadedAyahs}/${entry.totalAyahs} آية"
        } else {
          "${reciter.displayName} • ${entry.downloadedAyahs}/${entry.totalAyahs} Ayahs (Offline)"
        }
        MediaItem.Builder()
          .setMediaId("$PREFIX_OFFLINE${reciter.editionId}:${meta.number}")
          .setMediaMetadata(
            MediaMetadata.Builder()
              .setTitle(title)
              .setSubtitle(subtitle)
              .setArtist(reciter.displayName)
              .setIsBrowsable(false)
              .setIsPlayable(true)
              .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER)
              .build(),
          )
          .build()
      }
  }

  private suspend fun buildRecentAndFavoriteItems(): List<MediaItem> {
    val dao = runCatching { NoorAzanDatabase.getInstance(applicationContext).quranDao() }.getOrNull()
    val progress = runCatching { dao?.getProgressOnce() }.getOrNull()
    val bookmarks = runCatching { dao?.observeBookmarks()?.first().orEmpty() }.getOrDefault(emptyList())
    val preferredReciter = QuranReciter.fromId(progress?.preferredReciterId ?: QuranReciter.ALAFASY.editionId)
    val ar = isArabicLocale

    val orderedSurahNumbers = LinkedHashSet<Int>()
    if (progress != null && progress.lastSurahNumber in 1..114) {
      orderedSurahNumbers += progress.lastSurahNumber
    }
    bookmarks.forEach { bookmark ->
      if (bookmark.surahNumber in 1..114) {
        orderedSurahNumbers += bookmark.surahNumber
      }
    }
    CURATED_RECITATION_SURAHS.forEach { orderedSurahNumbers += it }

    return orderedSurahNumbers.take(16).mapNotNull { surahNum ->
      val meta = QuranCatalog.allSurahsMeta.firstOrNull { it.number == surahNum } ?: return@mapNotNull null
      val isLastRead = progress?.lastSurahNumber == surahNum
      val title = if (ar) meta.arabicName else "${meta.number}. ${meta.englishName}"
      val badge = when {
        isLastRead && ar -> "متابعة القراءة"
        isLastRead -> "Continue Listening"
        bookmarks.any { it.surahNumber == surahNum } && ar -> "مفضلة"
        bookmarks.any { it.surahNumber == surahNum } -> "Bookmarked"
        ar -> meta.englishName
        else -> meta.englishTranslation
      }
      MediaItem.Builder()
        .setMediaId("$PREFIX_SURAH${preferredReciter.editionId}:$surahNum")
        .setMediaMetadata(
          MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle("${preferredReciter.displayName} • $badge")
            .setArtist(preferredReciter.displayName)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER)
            .build(),
        )
        .build()
    }
  }

  private suspend fun resolveSingleItem(mediaId: String): MediaItem? {
    return when {
      mediaId == MEDIA_ID_ROOT -> browsableFolder(MEDIA_ID_ROOT, "Taha Azan & Quran", "", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
      mediaId == MEDIA_ID_RADIO_ROOT || mediaId == MEDIA_ID_OFFLINE_ROOT || mediaId == MEDIA_ID_RECENT_ROOT ->
        buildRootCategories().firstOrNull { it.mediaId == mediaId }
      mediaId.startsWith(PREFIX_RADIO) ->
        buildRadioItems().firstOrNull { it.mediaId == mediaId }
      mediaId.startsWith(PREFIX_OFFLINE) ->
        buildOfflineSurahItems().firstOrNull { it.mediaId == mediaId }
      mediaId.startsWith(PREFIX_SURAH) -> {
        buildRecentAndFavoriteItems().firstOrNull { it.mediaId == mediaId }
          ?: buildSingleSurahMediaItem(mediaId)
      }
      else -> null
    }
  }

  private fun buildSingleSurahMediaItem(mediaId: String): MediaItem? {
    val payload = mediaId.removePrefix(PREFIX_SURAH)
    val parts = payload.split(":")
    if (parts.size < 2) return null
    val reciter = QuranReciter.fromId(parts[0])
    val surahNum = parts[1].toIntOrNull() ?: return null
    val meta = QuranCatalog.allSurahsMeta.firstOrNull { it.number == surahNum } ?: return null
    val ar = isArabicLocale
    return MediaItem.Builder()
      .setMediaId(mediaId)
      .setMediaMetadata(
        MediaMetadata.Builder()
          .setTitle(if (ar) meta.arabicName else "${meta.number}. ${meta.englishName}")
          .setSubtitle(reciter.displayName)
          .setArtist(reciter.displayName)
          .setIsBrowsable(false)
          .setIsPlayable(true)
          .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER)
          .build(),
      )
      .build()
  }

  private suspend fun expandPlayableMediaItem(item: MediaItem): List<MediaItem> {
    val id = item.mediaId
    if (id.startsWith(PREFIX_RADIO)) {
      val stationId = id.removePrefix(PREFIX_RADIO)
      val station = QuranRadioPlayer.stations.firstOrNull { it.id == stationId } ?: return emptyList()
      val ar = isArabicLocale
      return listOf(
        MediaItem.Builder()
          .setMediaId(id)
          .setUri(station.streamUrl)
          .setMediaMetadata(
            MediaMetadata.Builder()
              .setTitle(if (ar) station.nameAr else station.nameEn)
              .setSubtitle(if (ar) station.subtitleAr else station.subtitleEn)
              .setArtist(if (ar) "إذاعة القرآن المباشرة" else "Live Quran Radio")
              .setIsPlayable(true)
              .setIsBrowsable(false)
              .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
              .build(),
          )
          .build(),
      )
    }

    if (id.startsWith(PREFIX_OFFLINE) || id.startsWith(PREFIX_SURAH)) {
      val payload = id.removePrefix(PREFIX_OFFLINE).removePrefix(PREFIX_SURAH)
      val parts = payload.split(":")
      if (parts.size < 2) return emptyList()
      val reciter = QuranReciter.fromId(parts[0])
      val surahNumber = parts[1].toIntOrNull() ?: return emptyList()
      val meta = QuranCatalog.allSurahsMeta.firstOrNull { it.number == surahNumber } ?: return emptyList()
      val offlineManager = QuranOfflineAudioManager(applicationContext)
      val bundled = BundledQuranStore.getSurah(
        surahNumber = surahNumber,
        reciter = reciter,
        context = applicationContext,
      )
      val ayahs = bundled?.ayahs.orEmpty()
      val ar = isArabicLocale
      val extras = Bundle().apply {
        putInt("surah_number", surahNumber)
        putString("reciter_id", reciter.editionId)
      }
      return ayahs.mapNotNull { ayah ->
        val localFile = offlineManager.localAyahFile(reciter, ayah.globalNumber)
        val uri: Uri = if (localFile != null) {
          Uri.fromFile(localFile)
        } else if (id.startsWith(PREFIX_OFFLINE)) {
          return@mapNotNull null
        } else {
          val url = QuranFallbackData.candidateAudioUrlsFor(
            globalAyah = ayah.globalNumber,
            reciter = reciter,
            primaryUrl = ayah.audioUrl,
          ).firstOrNull() ?: return@mapNotNull null
          url.toUri()
        }

        val surahLabel = if (ar) meta.arabicName else meta.englishName
        MediaItem.Builder()
          .setMediaId("${id}:ayah:${ayah.numberInSurah}")
          .setUri(uri)
          .setMediaMetadata(
            MediaMetadata.Builder()
              .setTitle("$surahLabel • ${if (ar) "آية" else "Ayah"} ${ayah.numberInSurah}")
              .setArtist(reciter.displayName)
              .setAlbumTitle(surahLabel)
              .setTrackNumber(ayah.numberInSurah)
              .setTotalTrackCount(meta.ayahCount)
              .setIsPlayable(true)
              .setIsBrowsable(false)
              .setExtras(extras)
              .build(),
          )
          .build()
      }
    }

    return if (item.localConfiguration != null) listOf(item) else emptyList()
  }

  private fun searchCatalog(rawQuery: String): List<MediaItem> {
    val query = rawQuery.trim().lowercase(Locale.ROOT)
    if (query.isEmpty()) return buildRadioItems().take(6)

    val results = mutableListOf<MediaItem>()
    val ar = isArabicLocale

    QuranRadioPlayer.stations
      .filter {
        it.nameEn.lowercase(Locale.ROOT).contains(query) ||
          it.nameAr.contains(rawQuery.trim()) ||
          it.subtitleEn.lowercase(Locale.ROOT).contains(query)
      }
      .forEach { station ->
        results += MediaItem.Builder()
          .setMediaId("$PREFIX_RADIO${station.id}")
          .setUri(station.streamUrl)
          .setMediaMetadata(
            MediaMetadata.Builder()
              .setTitle(if (ar) station.nameAr else station.nameEn)
              .setSubtitle(if (ar) station.subtitleAr else station.subtitleEn)
              .setIsPlayable(true)
              .setIsBrowsable(false)
              .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
              .build(),
          )
          .build()
      }

    QuranCatalog.allSurahsMeta
      .filter {
        it.englishName.lowercase(Locale.ROOT).contains(query) ||
          it.englishTranslation.lowercase(Locale.ROOT).contains(query) ||
          it.arabicName.contains(rawQuery.trim())
      }
      .take(10)
      .forEach { meta ->
        results += MediaItem.Builder()
          .setMediaId("$PREFIX_SURAH${QuranReciter.ALAFASY.editionId}:${meta.number}")
          .setMediaMetadata(
            MediaMetadata.Builder()
              .setTitle(if (ar) meta.arabicName else "${meta.number}. ${meta.englishName}")
              .setSubtitle(QuranReciter.ALAFASY.displayName)
              .setIsPlayable(true)
              .setIsBrowsable(false)
              .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER)
              .build(),
          )
          .build()
      }

    return results
  }

  private fun browsableFolder(
    mediaId: String,
    title: String,
    subtitle: String,
    mediaType: Int,
  ): MediaItem {
    return MediaItem.Builder()
      .setMediaId(mediaId)
      .setMediaMetadata(
        MediaMetadata.Builder()
          .setTitle(title)
          .setSubtitle(subtitle)
          .setIsBrowsable(true)
          .setIsPlayable(false)
          .setMediaType(mediaType)
          .build(),
      )
      .build()
  }

  private fun applyPagination(items: List<MediaItem>, page: Int, pageSize: Int): List<MediaItem> {
    if (page < 0 || pageSize <= 0 || items.isEmpty()) return items
    val fromIndex = page * pageSize
    if (fromIndex >= items.size) return emptyList()
    val toIndex = minOf(fromIndex + pageSize, items.size)
    return items.subList(fromIndex, toIndex)
  }

  companion object {
    private const val SESSION_ID = "taha_auto_media_library"
    const val MEDIA_ID_ROOT = "taha_root"
    const val MEDIA_ID_RADIO_ROOT = "taha_radio_root"
    const val MEDIA_ID_OFFLINE_ROOT = "taha_offline_root"
    const val MEDIA_ID_RECENT_ROOT = "taha_recent_root"

    private const val PREFIX_RADIO = "radio:"
    private const val PREFIX_OFFLINE = "offline:"
    private const val PREFIX_SURAH = "surah:"

    private val CURATED_RECITATION_SURAHS = listOf(1, 18, 36, 55, 56, 67, 78, 112, 113, 114)
  }
}
