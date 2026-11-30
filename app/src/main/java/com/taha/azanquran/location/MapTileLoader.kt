package com.taha.azanquran.location

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Tile coordinate in Web Mercator (Slippy Map) projection.
 */
data class MapTileKey(
  val zoom: Int,
  val x: Int,
  val y: Int,
) {
  val cacheKey: String get() = "$zoom/$x/$y"
}

/**
 * Native OkHttp-backed slippy map tile fetcher with 2-level memory + disk caching
 * and automatic failover across reliable zero-API-key raster tile servers.
 */
object MapTileLoader {

  private data class TileProvider(
    val id: String,
    val buildUrl: (z: Int, x: Int, y: Int) -> String,
  )

  private val PROVIDERS = listOf(
    TileProvider("esri_street") { z, x, y ->
      "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$z/$y/$x"
    },
    TileProvider("osm_standard") { z, x, y ->
      "https://tile.openstreetmap.org/$z/$x/$y.png"
    },
    TileProvider("esri_topo") { z, x, y ->
      "https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/$z/$y/$x"
    },
    TileProvider("carto_voyager") { z, x, y ->
      val sub = listOf("a", "b", "c", "d")[((x + y) and 3)]
      "https://$sub.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png"
    },
  )

  private const val MAX_MEMORY_TILES = 72
  private const val MAX_DISK_FILES = 180
  private const val DISK_TTL_MS = 7L * 24 * 60 * 60 * 1000L
  private const val TILE_CACHE_DIR = "yaqeen_map_tiles"
  private const val USER_AGENT = "TahaAzanQuran-Android/3.0 (tahaquran.support@gmail.com)"

  private val preferredProviderIndex = AtomicInteger(0)

  private val memoryCache = object : LruCache<String, ImageBitmap>(MAX_MEMORY_TILES) {}
  private val inFlight = ConcurrentHashMap<String, Boolean>()

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(7, TimeUnit.SECONDS)
      .readTimeout(9, TimeUnit.SECONDS)
      .writeTimeout(7, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  fun getFromMemory(key: MapTileKey): ImageBitmap? = synchronized(memoryCache) {
    memoryCache.get(key.cacheKey)
  }

  suspend fun loadTile(
    context: Context,
    key: MapTileKey,
  ): ImageBitmap? {
    getFromMemory(key)?.let { return it }

    // Prevent duplicate concurrent fetches for the same tile
    if (inFlight.putIfAbsent(key.cacheKey, true) != null) {
      return null
    }

    return try {
      withContext(Dispatchers.IO) {
        // 1. Check disk cache
        val diskFile = tileDiskFile(context, key)
        if (diskFile != null && diskFile.exists()) {
          val age = System.currentTimeMillis() - diskFile.lastModified()
          if (age <= DISK_TTL_MS && diskFile.length() > 100L) {
            val decoded = runCatching {
              BitmapFactory.decodeFile(diskFile.absolutePath)?.asImageBitmap()
            }.getOrNull()
            if (decoded != null) {
              putInMemory(key, decoded)
              return@withContext decoded
            }
          }
        }

        // 2. Fetch from network with automatic failover, preferring the last working provider
        val startIdx = preferredProviderIndex.get().coerceIn(0, PROVIDERS.lastIndex)
        val orderedIndices = (0 until PROVIDERS.size).map { (startIdx + it) % PROVIDERS.size }

        for (idx in orderedIndices) {
          val provider = PROVIDERS[idx]
          val bytes = fetchBytes(provider.buildUrl(key.zoom, key.x, key.y)) ?: continue
          val bitmap = runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
          }.getOrNull() ?: continue

          preferredProviderIndex.set(idx)
          putInMemory(key, bitmap)
          writeToDisk(context, diskFile, bytes)
          return@withContext bitmap
        }
        null
      }
    } finally {
      inFlight.remove(key.cacheKey)
    }
  }

  private fun putInMemory(key: MapTileKey, bitmap: ImageBitmap) {
    synchronized(memoryCache) {
      memoryCache.put(key.cacheKey, bitmap)
    }
  }

  private fun fetchBytes(url: String): ByteArray? {
    return runCatching {
      val request = Request.Builder()
        .url(url)
        .get()
        .header("User-Agent", USER_AGENT)
        .header("Accept", "image/png,image/jpeg,image/webp,image/*;q=0.8")
        .build()
      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use null
        val contentType = response.header("Content-Type").orEmpty().lowercase()
        if (contentType.isNotEmpty() && !contentType.startsWith("image/")) {
          return@use null
        }
        val bytes = response.body?.bytes()
        if (bytes != null && bytes.size > 100) bytes else null
      }
    }.getOrNull()
  }

  private fun tileDiskFile(context: Context, key: MapTileKey): File? {
    return runCatching {
      val dir = File(context.cacheDir, TILE_CACHE_DIR)
      if (!dir.exists()) dir.mkdirs()
      File(dir, "t_${key.zoom}_${key.x}_${key.y}.tile")
    }.getOrNull()
  }

  private fun writeToDisk(context: Context, file: File?, bytes: ByteArray) {
    if (file == null) return
    runCatching {
      file.writeBytes(bytes)
      val dir = File(context.cacheDir, TILE_CACHE_DIR)
      val files = dir.listFiles()
      if (files != null && files.size > MAX_DISK_FILES) {
        files.sortedBy { it.lastModified() }
          .take(files.size - (MAX_DISK_FILES - 30))
          .forEach { it.delete() }
      }
    }
  }
}
