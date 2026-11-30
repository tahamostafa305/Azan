package com.taha.azanquran.domain.quran

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.core.content.edit
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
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

data class MadinaOfflineDownloadProgress(
  val completedPages: Int,
  val totalPages: Int = MadinaMushafPageCache.TOTAL_PAGES,
  val isRunning: Boolean = true,
  val errorMessage: String? = null,
) {
  val fraction: Float
    get() = if (totalPages <= 0) 0f else (completedPages.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
}

/**
 * 3-tier offline-first loader and LRU cache for the 604-page authentic Madina Mushaf
 * (15 lines/page, Hafs 'an Asim):
 *   Tier 1: Play Asset Delivery `fast-follow` pack (`:mushaf_pages_pack`) or bundled APK assets
 *           (`madina_pages/page_%03d.webp` or `.png`).
 *   Tier 2: App-private disk cache (`filesDir/madina_mushaf_pages/page_%03d.png`, >= 4096 bytes).
 *   Tier 3: Fallback HTTPS fetch via OkHttp (`width_1260` -> fallback `width_1024`) with atomic write.
 */
object MadinaMushafPageCache {

  const val TOTAL_PAGES: Int = 604
  const val MIN_VALID_PAGE_BYTES: Long = 4096L
  private const val PREFS_NAME = "taha_madina_mushaf_prefs"
  private const val KEY_USE_MADINA_PAGES = "use_madina_pages"
  private const val ASSET_DIR = "madina_pages"
  private const val DISK_CACHE_DIR = "madina_mushaf_pages"
  private const val LRU_MAX_ENTRIES = 6

  private val memoryCache: LruCache<Int, Bitmap> = LruCache(LRU_MAX_ENTRIES)
  private val prefetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val isDownloadingAll = AtomicBoolean(false)
  @Volatile
  private var bulkDownloadJob: Job? = null

  private val _bulkDownloadProgress = MutableStateFlow<MadinaOfflineDownloadProgress?>(null)
  val bulkDownloadProgress: StateFlow<MadinaOfflineDownloadProgress?> = _bulkDownloadProgress.asStateFlow()

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  fun isValidPageNumber(pageNumber: Int): Boolean = pageNumber in 1..TOTAL_PAGES

  fun assetPathWebp(pageNumber: Int): String =
    String.format(Locale.US, "%s/page_%03d.webp", ASSET_DIR, pageNumber)

  fun assetPathPng(pageNumber: Int): String =
    String.format(Locale.US, "%s/page_%03d.png", ASSET_DIR, pageNumber)

  fun diskPageFile(context: Context, pageNumber: Int): File {
    val dir = File(context.applicationContext.filesDir, DISK_CACHE_DIR)
    if (!dir.exists()) dir.mkdirs()
    return File(dir, String.format(Locale.US, "page_%03d.png", pageNumber))
  }

  fun remoteUrlHighRes(pageNumber: Int): String =
    String.format(Locale.US, "https://android.quran.com/data/width_1260/page%03d.png", pageNumber)

  fun remoteUrlStandardRes(pageNumber: Int): String =
    String.format(Locale.US, "https://android.quran.com/data/width_1024/page%03d.png", pageNumber)

  fun isUseMadinaPagesEnabled(context: Context): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean(KEY_USE_MADINA_PAGES, true)
  }

  fun setUseMadinaPagesEnabled(context: Context, enabled: Boolean) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit { putBoolean(KEY_USE_MADINA_PAGES, enabled) }
  }

  fun getCachedInMemory(pageNumber: Int): Bitmap? {
    if (!isValidPageNumber(pageNumber)) return null
    val bmp = memoryCache.get(pageNumber)
    return if (bmp != null && !bmp.isRecycled) bmp else null
  }

  fun clearMemoryCache() {
    memoryCache.evictAll()
  }

  /**
   * Returns how many of the 604 Madina Mushaf pages are already available offline
   * (either bundled inside `assets/madina_pages/` or cached on disk).
   */
  suspend fun countOfflineAvailablePages(context: Context): Int = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val packNames = MadinaMushafAssetPackHelper.listAvailableFilenames(appCtx)
    val bundledNames = runCatching {
      appCtx.assets.list(ASSET_DIR)?.toHashSet() ?: emptySet()
    }.getOrDefault(emptySet())
    val diskDir = File(appCtx.filesDir, DISK_CACHE_DIR)

    var count = 0
    for (p in 1..TOTAL_PAGES) {
      val webpName = String.format(Locale.US, "page_%03d.webp", p)
      val pngName = String.format(Locale.US, "page_%03d.png", p)
      if (webpName in packNames || pngName in packNames || webpName in bundledNames || pngName in bundledNames) {
        count++
        continue
      }
      val diskFile = File(diskDir, pngName)
      if (diskFile.exists() && diskFile.length() >= MIN_VALID_PAGE_BYTES) {
        count++
      }
    }
    count
  }

  /**
   * Loads a Madina Mushaf page bitmap using the 3-tier offline-first hierarchy on [Dispatchers.IO].
   */
  suspend fun loadPageBitmap(
    context: Context,
    pageNumber: Int,
  ): Bitmap? = withContext(Dispatchers.IO) {
    if (!isValidPageNumber(pageNumber)) return@withContext null

    getCachedInMemory(pageNumber)?.let { return@withContext it }

    val appCtx = context.applicationContext
    val decodeOptions = BitmapFactory.Options().apply {
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }

    // Tier 1a: Decode from Play Asset Delivery fast-follow pack (:mushaf_pages_pack)
    val packFile = MadinaMushafAssetPackHelper.resolvePageFile(appCtx, pageNumber, MIN_VALID_PAGE_BYTES)
    if (packFile != null) {
      val fromPack = runCatching {
        BitmapFactory.decodeFile(packFile.absolutePath, decodeOptions)
      }.getOrNull()
      if (fromPack != null) {
        memoryCache.put(pageNumber, fromPack)
        return@withContext fromPack
      }
    } else {
      MadinaMushafAssetPackHelper.ensurePackFetched(appCtx)
    }

    // Tier 1b: Decode directly from bundled APK assets (.webp then .png)
    val fromAssets = decodeFromAssets(appCtx, pageNumber, decodeOptions)
    if (fromAssets != null) {
      memoryCache.put(pageNumber, fromAssets)
      return@withContext fromAssets
    }

    // Tier 2: Decode from local disk cache (filesDir/madina_mushaf_pages/page_%03d.png)
    val diskFile = diskPageFile(appCtx, pageNumber)
    if (diskFile.exists() && diskFile.length() >= MIN_VALID_PAGE_BYTES) {
      val fromDisk = runCatching {
        BitmapFactory.decodeFile(diskFile.absolutePath, decodeOptions)
      }.getOrNull()
      if (fromDisk != null) {
        memoryCache.put(pageNumber, fromDisk)
        return@withContext fromDisk
      } else {
        // Remove corrupt cached file so Tier 3 can re-fetch cleanly
        runCatching { diskFile.delete() }
      }
    }

    // Tier 3: Fallback HTTPS fetch via OkHttp (width_1260, fallback width_1024) with atomic write
    val fetched = fetchAndCacheToDisk(appCtx, pageNumber, diskFile)
    if (fetched && diskFile.exists() && diskFile.length() >= MIN_VALID_PAGE_BYTES) {
      val decoded = runCatching {
        BitmapFactory.decodeFile(diskFile.absolutePath, decodeOptions)
      }.getOrNull()
      if (decoded != null) {
        memoryCache.put(pageNumber, decoded)
        return@withContext decoded
      }
    }
    null
  }

  /**
   * Warms the LRU memory cache for adjacent Mushaf pages ([centerPage] - 1, + 1, + 2)
   * on a background IO dispatcher for smooth zero-lag page flipping.
   */
  fun prefetchAdjacentPages(context: Context, centerPage: Int) {
    if (!isValidPageNumber(centerPage)) return
    val appCtx = context.applicationContext
    val targets = listOf(centerPage + 1, centerPage - 1, centerPage + 2)
      .filter { isValidPageNumber(it) && getCachedInMemory(it) == null }
    if (targets.isEmpty()) return

    prefetchScope.launch {
      for (page in targets) {
        if (getCachedInMemory(page) != null) continue
        runCatching { loadPageBitmap(appCtx, page) }
      }
    }
  }

  /**
   * Downloads any missing Madina Mushaf pages (1..604) to `filesDir/madina_mushaf_pages/`
   * with live progress reporting via [bulkDownloadProgress].
   */
  fun downloadAllPagesOffline(context: Context) {
    if (!isDownloadingAll.compareAndSet(false, true)) return
    val appCtx = context.applicationContext
    bulkDownloadJob?.cancel()
    bulkDownloadJob = prefetchScope.launch {
      try {
        val packNames = MadinaMushafAssetPackHelper.listAvailableFilenames(appCtx)
        val bundledNames = runCatching {
          appCtx.assets.list(ASSET_DIR)?.toHashSet() ?: emptySet()
        }.getOrDefault(emptySet())

        var done = 0
        var failures = 0
        _bulkDownloadProgress.value = MadinaOfflineDownloadProgress(
          completedPages = 0,
          totalPages = TOTAL_PAGES,
          isRunning = true,
        )

        for (page in 1..TOTAL_PAGES) {
          val webpName = String.format(Locale.US, "page_%03d.webp", page)
          val pngName = String.format(Locale.US, "page_%03d.png", page)
          val diskFile = diskPageFile(appCtx, page)
          val alreadyLocal = webpName in packNames ||
            pngName in packNames ||
            webpName in bundledNames ||
            pngName in bundledNames ||
            (diskFile.exists() && diskFile.length() >= MIN_VALID_PAGE_BYTES)

          if (alreadyLocal) {
            done++
          } else {
            val ok = fetchAndCacheToDisk(appCtx, page, diskFile)
            if (ok) done++ else failures++
          }

          if (page % 4 == 0 || page == TOTAL_PAGES) {
            _bulkDownloadProgress.value = MadinaOfflineDownloadProgress(
              completedPages = done,
              totalPages = TOTAL_PAGES,
              isRunning = page < TOTAL_PAGES,
              errorMessage = if (page == TOTAL_PAGES && failures > 0) {
                "Downloaded $done/$TOTAL_PAGES pages ($failures failed)"
              } else {
                null
              },
            )
          }
        }
      } catch (ce: CancellationException) {
        _bulkDownloadProgress.value = null
        throw ce
      } catch (e: Exception) {
        _bulkDownloadProgress.value = MadinaOfflineDownloadProgress(
          completedPages = _bulkDownloadProgress.value?.completedPages ?: 0,
          totalPages = TOTAL_PAGES,
          isRunning = false,
          errorMessage = e.localizedMessage ?: "Download failed",
        )
      } finally {
        isDownloadingAll.set(false)
      }
    }
  }

  fun cancelOfflineDownload() {
    bulkDownloadJob?.cancel()
    bulkDownloadJob = null
    isDownloadingAll.set(false)
    _bulkDownloadProgress.value = null
  }

  private fun decodeFromAssets(
    context: Context,
    pageNumber: Int,
    options: BitmapFactory.Options,
  ): Bitmap? {
    val candidates = listOf(assetPathWebp(pageNumber), assetPathPng(pageNumber))
    for (assetPath in candidates) {
      val bmp = runCatching {
        context.assets.open(assetPath).use { stream ->
          BitmapFactory.decodeStream(stream, null, options)
        }
      }.getOrNull()
      if (bmp != null) return bmp
    }
    return null
  }

  private fun fetchAndCacheToDisk(
    context: Context,
    pageNumber: Int,
    targetFile: File,
  ): Boolean {
    val urls = listOf(remoteUrlHighRes(pageNumber), remoteUrlStandardRes(pageNumber))
    val tmpFile = File(
      targetFile.parentFile ?: File(context.filesDir, DISK_CACHE_DIR),
      "${targetFile.name}.tmp",
    )
    for (url in urls) {
      val ok = runCatching {
        val request = Request.Builder()
          .url(url)
          .header("User-Agent", "TahaAzanQuran/3.0")
          .get()
          .build()
        httpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) return@use false
          val body = response.body ?: return@use false
          val bytes = body.bytes()
          if (bytes.size < MIN_VALID_PAGE_BYTES) return@use false
          tmpFile.parentFile?.mkdirs()
          tmpFile.outputStream().use { out ->
            out.write(bytes)
            out.flush()
          }
          if (targetFile.exists()) targetFile.delete()
          if (tmpFile.renameTo(targetFile)) {
            true
          } else {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
            targetFile.exists() && targetFile.length() >= MIN_VALID_PAGE_BYTES
          }
        }
      }.getOrDefault(false)
      if (ok) return true
      runCatching { if (tmpFile.exists()) tmpFile.delete() }
    }
    return false
  }
}
