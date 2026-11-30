package com.taha.azanquran.audio

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import com.taha.azanquran.data.local.DownloadedSurahAudioEntity
import com.taha.azanquran.data.local.QuranDao
import com.taha.azanquran.domain.model.AudioDownloadProgress
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranFallbackData
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

fun interface AyahAudioFetcher {
  @Throws(IOException::class)
  fun fetchAudioBytes(url: String): ByteArray
}

class OkHttpAyahAudioFetcher(
  private val client: OkHttpClient = sharedAudioHttpClient,
) : AyahAudioFetcher {
  override fun fetchAudioBytes(url: String): ByteArray {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", AUDIO_USER_AGENT)
      .header("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
      .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        throw IOException("HTTP ${response.code} for $url")
      }
      val contentType = response.header("Content-Type")?.lowercase().orEmpty()
      if (contentType.contains("text/html") || contentType.contains("application/json")) {
        throw IOException("Unexpected content type '$contentType' for $url")
      }
      val body = response.body ?: throw IOException("Empty response body for $url")
      val bytes = body.bytes()
      if (!isLikelyValidAudioPayload(bytes)) {
        throw IOException("Invalid or truncated audio payload (${bytes.size} bytes) for $url")
      }
      return bytes
    }
  }

  fun fetchFirstValidAudio(urls: List<String>): ByteArray {
    var lastError: IOException? = null
    for (candidate in urls) {
      try {
        return fetchAudioBytes(candidate)
      } catch (ioe: IOException) {
        lastError = ioe
      }
    }
    throw lastError ?: IOException("No valid audio URLs provided")
  }

  companion object {
    const val AUDIO_USER_AGENT = "TahaIslamicApp/2.3 (Android; OkHttp)"

    val sharedAudioHttpClient: OkHttpClient by lazy {
      OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
    }

    fun isLikelyValidAudioPayload(bytes: ByteArray): Boolean {
      if (bytes.size < 256) return false
      // Reject HTML/XML/JSON responses mistakenly served with 200 OK
      val head = bytes.copyOfRange(0, minOf(bytes.size, 32))
        .toString(Charsets.US_ASCII)
        .trimStart()
      if (head.startsWith("<!DOCTYPE", ignoreCase = true) ||
        head.startsWith("<html", ignoreCase = true) ||
        head.startsWith("<?xml", ignoreCase = true) ||
        head.startsWith("{")
      ) {
        return false
      }
      // Accept ID3v2 tag, MPEG/ADTS frame sync (0xFF 0xE0..0xFF), OggS, RIFF/WAV, or MP4/M4A ftyp
      val b0 = bytes[0].toInt() and 0xFF
      val b1 = bytes[1].toInt() and 0xFF
      val b2 = bytes[2].toInt() and 0xFF
      val isId3 = b0 == 0x49 && b1 == 0x44 && b2 == 0x33 // "ID3"
      val isMpegOrAdtsSync = b0 == 0xFF && (b1 and 0xE0) == 0xE0
      val isOgg = b0 == 0x4F && b1 == 0x67 && b2 == 0x67 // "Ogg"
      val isRiff = b0 == 0x52 && b1 == 0x49 && b2 == 0x46 // "RIF"
      val isFtyp = bytes.size >= 8 &&
        bytes[4].toInt() == 0x66 && bytes[5].toInt() == 0x74 &&
        bytes[6].toInt() == 0x79 && bytes[7].toInt() == 0x70
      return isId3 || isMpegOrAdtsSync || isOgg || isRiff || isFtyp
    }
  }
}

class QuranOfflineAudioManager(
  private val rootDir: File,
  private val dao: QuranDao? = null,
  private val fetcher: AyahAudioFetcher = OkHttpAyahAudioFetcher(),
  private val appContext: Context? = null,
) {

  constructor(
    context: Context,
    dao: QuranDao? = null,
    fetcher: AyahAudioFetcher = OkHttpAyahAudioFetcher(),
  ) : this(
    rootDir = File(context.applicationContext.filesDir, "quran_audio"),
    dao = dao,
    fetcher = fetcher,
    appContext = context.applicationContext,
  )

  private val _downloadProgress = MutableStateFlow<AudioDownloadProgress?>(null)
  val downloadProgress: StateFlow<AudioDownloadProgress?> = _downloadProgress.asStateFlow()

  @Volatile
  private var activeDownloadJob: Job? = null

  fun ayahFileLocation(reciter: QuranReciter, globalNumber: Int): File =
    File(File(rootDir, reciter.editionId), "$globalNumber.mp3")

  fun localAyahFile(reciter: QuranReciter, globalNumber: Int): File? {
    val file = ayahFileLocation(reciter, globalNumber)
    return if (file.exists() && file.isFile && file.length() > 0L) file else null
  }

  fun countCachedAyahs(reciter: QuranReciter, globalNumbers: List<Int>): Int =
    globalNumbers.count { localAyahFile(reciter, it) != null }

  fun cachedBytesFor(reciter: QuranReciter, globalNumbers: List<Int>): Long =
    globalNumbers.sumOf { localAyahFile(reciter, it)?.length() ?: 0L }

  fun isSurahFullyCached(reciter: QuranReciter, globalNumbers: List<Int>): Boolean =
    globalNumbers.isNotEmpty() && globalNumbers.all { localAyahFile(reciter, it) != null }

  fun cancelActiveDownload() {
    activeDownloadJob?.cancel()
    activeDownloadJob = null
    _downloadProgress.value = null
  }

  suspend fun downloadSurah(
    surahNumber: Int,
    surahName: String,
    ayahs: List<QuranAyah>,
    reciter: QuranReciter,
  ): Result<Unit> = withContext(Dispatchers.IO) {
    if (ayahs.isEmpty()) {
      return@withContext Result.failure(IllegalArgumentException("No ayahs to download for Surah $surahNumber"))
    }
    activeDownloadJob = currentCoroutineContext()[Job]
    val reciterDir = File(rootDir, reciter.editionId)
    if (!reciterDir.exists()) {
      reciterDir.mkdirs()
    }

    var totalBytes = 0L
    var downloadedCount = 0
    val totalCount = ayahs.size

    _downloadProgress.value = AudioDownloadProgress(
      surahNumber = surahNumber,
      surahName = surahName,
      reciter = reciter,
      downloadedCount = 0,
      totalCount = totalCount,
      bytesDownloaded = 0L,
    )

    try {
      for (ayah in ayahs) {
        currentCoroutineContext().ensureActive()
        val destFile = ayahFileLocation(reciter, ayah.globalNumber)
        val existing = localAyahFile(reciter, ayah.globalNumber)
        if (existing != null) {
          totalBytes += existing.length()
        } else {
          val candidates = QuranFallbackData.candidateAudioUrlsFor(
            globalAyah = ayah.globalNumber,
            reciter = reciter,
            primaryUrl = ayah.audioUrl,
          )
          val bytes = if (fetcher is OkHttpAyahAudioFetcher) {
            fetcher.fetchFirstValidAudio(candidates)
          } else {
            fetcher.fetchAudioBytes(candidates.first())
          }
          val tmpFile = File(reciterDir, "${ayah.globalNumber}.mp3.tmp")
          tmpFile.writeBytes(bytes)
          if (destFile.exists()) destFile.delete()
          if (!tmpFile.renameTo(destFile)) {
            destFile.writeBytes(bytes)
            tmpFile.delete()
          }
          totalBytes += destFile.length()
        }
        downloadedCount++
        _downloadProgress.value = AudioDownloadProgress(
          surahNumber = surahNumber,
          surahName = surahName,
          reciter = reciter,
          downloadedCount = downloadedCount,
          totalCount = totalCount,
          bytesDownloaded = totalBytes,
        )
        if (downloadedCount == totalCount || downloadedCount % 5 == 0) {
          persistSurahStatus(
            reciter = reciter,
            surahNumber = surahNumber,
            totalAyahs = totalCount,
            downloadedAyahs = downloadedCount,
            totalBytes = totalBytes,
            isComplete = downloadedCount == totalCount,
          )
        }
      }

      persistSurahStatus(
        reciter = reciter,
        surahNumber = surahNumber,
        totalAyahs = totalCount,
        downloadedAyahs = downloadedCount,
        totalBytes = totalBytes,
        isComplete = true,
      )
      _downloadProgress.value = null
      Result.success(Unit)
    } catch (c: CancellationException) {
      _downloadProgress.value = null
      throw c
    } catch (e: Exception) {
      val msg = e.localizedMessage ?: "Download failed"
      persistSurahStatus(
        reciter = reciter,
        surahNumber = surahNumber,
        totalAyahs = totalCount,
        downloadedAyahs = downloadedCount,
        totalBytes = totalBytes,
        isComplete = false,
      )
      _downloadProgress.value = AudioDownloadProgress(
        surahNumber = surahNumber,
        surahName = surahName,
        reciter = reciter,
        downloadedCount = downloadedCount,
        totalCount = totalCount,
        bytesDownloaded = totalBytes,
        errorMessage = msg,
      )
      Result.failure(e)
    } finally {
      activeDownloadJob = null
    }
  }

  /**
   * Downloads the complete offline audio pack for a reciter (all 114 Surahs) into local storage
   * so recitation plays 100% offline. If a valid ZIP pack URL is provided, it downloads & extracts
   * the archive first; otherwise it downloads all uncached Surahs sequentially via verified audio mirrors.
   */
  suspend fun downloadReciterPack(
    reciterId: String,
    packZipUrl: String? = null,
    surahAyahsProvider: (suspend (Int) -> List<QuranAyah>)? = null,
  ): Result<Int> = withContext(Dispatchers.IO) {
    val reciter = QuranReciter.fromId(reciterId)
    activeDownloadJob = currentCoroutineContext()[Job]
    val reciterDir = File(rootDir, reciter.editionId)
    if (!reciterDir.exists()) reciterDir.mkdirs()

    try {
      // Optional direct ZIP archive download & extraction path when a valid pack URL is provided
      if (!packZipUrl.isNullOrBlank()) {
        val extracted = tryDownloadAndExtractReciterZip(packZipUrl, reciter, reciterDir)
        if (extracted > 0) {
          _downloadProgress.value = null
          return@withContext Result.success(extracted)
        }
      }

      val allSurahs = QuranCatalog.allSurahsMeta
      var completedSurahs = 0
      var cumulativeBytes = 0L

      for (meta in allSurahs) {
        currentCoroutineContext().ensureActive()
        val ayahs = surahAyahsProvider?.invoke(meta.number)
          ?: BundledQuranStore.getSurah(
            surahNumber = meta.number,
            reciter = reciter,
            context = appContext,
          )?.ayahs.orEmpty()
        if (ayahs.isEmpty()) continue

        val surahGlobalNums = ayahs.map { it.globalNumber }
        if (isSurahFullyCached(reciter, surahGlobalNums)) {
          val bytes = cachedBytesFor(reciter, surahGlobalNums)
          cumulativeBytes += bytes
          completedSurahs++
          persistSurahStatus(
            reciter = reciter,
            surahNumber = meta.number,
            totalAyahs = ayahs.size,
            downloadedAyahs = ayahs.size,
            totalBytes = bytes,
            isComplete = true,
          )
          _downloadProgress.value = AudioDownloadProgress(
            surahNumber = 0,
            surahName = "${reciter.displayName} (${completedSurahs}/114)",
            reciter = reciter,
            downloadedCount = completedSurahs,
            totalCount = allSurahs.size,
            bytesDownloaded = cumulativeBytes,
          )
          continue
        }

        var surahBytes = 0L
        var surahDownloaded = 0
        for (ayah in ayahs) {
          currentCoroutineContext().ensureActive()
          val destFile = ayahFileLocation(reciter, ayah.globalNumber)
          val existing = localAyahFile(reciter, ayah.globalNumber)
          if (existing != null) {
            surahBytes += existing.length()
          } else {
            val candidates = QuranFallbackData.candidateAudioUrlsFor(
              globalAyah = ayah.globalNumber,
              reciter = reciter,
              primaryUrl = ayah.audioUrl,
            )
            val bytes = if (fetcher is OkHttpAyahAudioFetcher) {
              fetcher.fetchFirstValidAudio(candidates)
            } else {
              fetcher.fetchAudioBytes(candidates.first())
            }
            val tmpFile = File(reciterDir, "${ayah.globalNumber}.mp3.tmp")
            tmpFile.writeBytes(bytes)
            if (destFile.exists()) destFile.delete()
            if (!tmpFile.renameTo(destFile)) {
              destFile.writeBytes(bytes)
              tmpFile.delete()
            }
            surahBytes += destFile.length()
          }
          surahDownloaded++
        }
        cumulativeBytes += surahBytes
        completedSurahs++
        persistSurahStatus(
          reciter = reciter,
          surahNumber = meta.number,
          totalAyahs = ayahs.size,
          downloadedAyahs = surahDownloaded,
          totalBytes = surahBytes,
          isComplete = surahDownloaded == ayahs.size,
        )
        _downloadProgress.value = AudioDownloadProgress(
          surahNumber = 0,
          surahName = "${meta.englishName} (${completedSurahs}/114)",
          reciter = reciter,
          downloadedCount = completedSurahs,
          totalCount = allSurahs.size,
          bytesDownloaded = cumulativeBytes,
        )
      }

      _downloadProgress.value = null
      Result.success(completedSurahs)
    } catch (c: CancellationException) {
      _downloadProgress.value = null
      throw c
    } catch (e: Exception) {
      _downloadProgress.value = AudioDownloadProgress(
        surahNumber = 0,
        surahName = reciter.displayName,
        reciter = reciter,
        downloadedCount = 0,
        totalCount = 114,
        bytesDownloaded = 0L,
        errorMessage = e.localizedMessage ?: "Reciter pack download failed",
      )
      Result.failure(e)
    } finally {
      activeDownloadJob = null
    }
  }

  private fun tryDownloadAndExtractReciterZip(
    url: String,
    reciter: QuranReciter,
    reciterDir: File,
  ): Int {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", OkHttpAyahAudioFetcher.AUDIO_USER_AGENT)
      .build()
    return runCatching {
      OkHttpAyahAudioFetcher.sharedAudioHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use 0
        val body = response.body ?: return@use 0
        val canonicalDir = reciterDir.canonicalFile
        var extractedFiles = 0
        ZipInputStream(body.byteStream()).use { zis ->
          var entry = zis.nextEntry
          val buffer = ByteArray(8192)
          while (entry != null) {
            val fileName = entry.name.substringAfterLast('/').substringAfterLast('\\')
            if (!entry.isDirectory && fileName.endsWith(".mp3", ignoreCase = true)) {
              val outFile = File(reciterDir, fileName).canonicalFile
              if (outFile.path.startsWith(canonicalDir.path + File.separator)) {
                FileOutputStream(outFile).use { fos ->
                  while (true) {
                    val len = zis.read(buffer)
                    if (len <= 0) break
                    fos.write(buffer, 0, len)
                  }
                }
                extractedFiles++
              }
            }
            zis.closeEntry()
            entry = zis.nextEntry
          }
        }
        extractedFiles
      }
    }.getOrDefault(0)
  }

  suspend fun deleteSurahAudio(
    surahNumber: Int,
    ayahs: List<QuranAyah>,
    reciter: QuranReciter,
  ) = withContext(Dispatchers.IO) {
    ayahs.forEach { ayah ->
      val file = ayahFileLocation(reciter, ayah.globalNumber)
      if (file.exists()) file.delete()
      val tmp = File(file.parentFile, "${file.name}.tmp")
      if (tmp.exists()) tmp.delete()
    }
    dao?.deleteDownloadedSurahAudio(cacheKey(reciter.editionId, surahNumber))
  }

  fun dismissError() {
    if (_downloadProgress.value?.errorMessage != null) {
      _downloadProgress.value = null
    }
  }

  private suspend fun persistSurahStatus(
    reciter: QuranReciter,
    surahNumber: Int,
    totalAyahs: Int,
    downloadedAyahs: Int,
    totalBytes: Long,
    isComplete: Boolean,
  ) {
    dao?.upsertDownloadedSurahAudio(
      DownloadedSurahAudioEntity(
        key = cacheKey(reciter.editionId, surahNumber),
        reciterId = reciter.editionId,
        surahNumber = surahNumber,
        totalAyahs = totalAyahs,
        downloadedAyahs = downloadedAyahs,
        totalBytes = totalBytes,
        isComplete = isComplete,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  companion object {
    fun cacheKey(reciterId: String, surahNumber: Int): String = "${reciterId}_${surahNumber}"
  }
}
