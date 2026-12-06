package com.taha.azanquran.audio

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object MuezzinSoundPackManager {

  const val DEFAULT_MANIFEST_URL =
    "https://github.com/tahamostafa305/Azan/releases/download/sounds/manifest.json"

  private const val PREFS_NAME = "taha_muezzin_packs_prefs"
  private const val KEY_MANIFEST_URL = "manifest_url"
  private const val KEY_DOWNLOADED_PACKS_JSON = "downloaded_packs_json"
  private const val PACKS_DIR_NAME = "muezzin_packs"
  private const val MANIFEST_TIMEOUT_MS = 10_000
  private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 10_000
  private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
  private const val MAX_REDIRECTS = 5

  internal data class DownloadStream(
    val inputStream: InputStream,
    val contentLength: Long,
    val onClose: () -> Unit = {},
  )

  @Volatile
  internal var downloadStreamOpener: ((String) -> DownloadStream)? = null

  @Volatile
  internal var manifestTextFetcher: ((String) -> String)? = null

  internal fun resetTestHooks() {
    downloadStreamOpener = null
    manifestTextFetcher = null
  }

  fun getManifestUrl(context: Context): String {
    val saved = context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_MANIFEST_URL, null)
      ?.trim()
    return if (!saved.isNullOrBlank()) saved else DEFAULT_MANIFEST_URL
  }

  fun setManifestUrl(context: Context, url: String?) {
    val cleaned = url?.trim()?.takeIf { it.isNotBlank() }
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        if (cleaned == null) {
          remove(KEY_MANIFEST_URL)
        } else {
          putString(KEY_MANIFEST_URL, cleaned)
        }
      }
  }

  fun packsDirectory(context: Context): File =
    File(context.applicationContext.filesDir, PACKS_DIR_NAME)

  fun parseManifestJson(jsonText: String): MuezzinSoundPackManifest {
    val root = JSONObject(jsonText)
    val version = root.optInt("version", 1).coerceAtLeast(1)
    val packsArray = root.getJSONArray("packs")
    val packs = mutableListOf<MuezzinSoundPackEntry>()

    for (index in 0 until packsArray.length()) {
      val item = packsArray.optJSONObject(index) ?: continue
      val id = item.optString("id", "").trim()
      val fileUrl = item.optString("fileUrl", "").trim()
      val sha256 = item.optString("sha256", "").trim()
      if (id.isBlank() || fileUrl.isBlank() || sha256.isBlank()) {
        continue
      }
      val nameAr = item.optString("nameAr", "").trim().ifBlank { id }
      val nameEn = item.optString("nameEn", "").trim().ifBlank { nameAr }
      val muezzinNameAr = item.optString("muezzinNameAr", "").trim().ifBlank { nameAr }
      val muezzinNameEn = item.optString("muezzinNameEn", "").trim().ifBlank { nameEn }
      val sizeBytes = item.optLong("sizeBytes", 0L).coerceAtLeast(0L)
      val isShortClip = item.optBoolean("isShortClip", false)
      val bundledRawResName = if (item.isNull("bundledRawResName")) {
        null
      } else {
        item.optString("bundledRawResName", "").trim().takeIf { it.isNotBlank() }
      }
      packs.add(
        MuezzinSoundPackEntry(
          id = id,
          nameAr = nameAr,
          nameEn = nameEn,
          muezzinNameAr = muezzinNameAr,
          muezzinNameEn = muezzinNameEn,
          fileUrl = fileUrl,
          sizeBytes = sizeBytes,
          sha256 = sha256,
          isShortClip = isShortClip,
          bundledRawResName = bundledRawResName,
        ),
      )
    }
    return MuezzinSoundPackManifest(version = version, packs = packs)
  }

  suspend fun fetchManifest(
    context: Context,
    manifestUrl: String = getManifestUrl(context),
  ): Result<MuezzinSoundPackManifest> = withContext(Dispatchers.IO) {
    runCatching {
      val jsonText = manifestTextFetcher?.invoke(manifestUrl)
        ?: fetchTextWithRedirects(manifestUrl, MANIFEST_TIMEOUT_MS)
      parseManifestJson(jsonText)
    }
  }

  fun computeSha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(8192)
    FileInputStream(file).use { input ->
      while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        digest.update(buffer, 0, read)
      }
    }
    val hashBytes = digest.digest()
    val sb = StringBuilder(hashBytes.size * 2)
    for (b in hashBytes) {
      sb.append(String.format(Locale.US, "%02x", b))
    }
    return sb.toString()
  }

  fun verifyFileSha256(file: File, expectedSha256: String): Boolean {
    val expected = expectedSha256.trim()
    if (expected.isBlank() || !file.exists() || !file.isFile) return false
    return runCatching {
      computeSha256Hex(file).equals(expected, ignoreCase = true)
    }.getOrDefault(false)
  }

  suspend fun downloadAndVerifyPack(
    context: Context,
    entry: MuezzinSoundPackEntry,
    onProgress: (Float) -> Unit = {},
  ): Result<DownloadedSoundPack> = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val packsDir = packsDirectory(appCtx)
    if (!packsDir.exists() && !packsDir.mkdirs()) {
      return@withContext Result.failure(IOException("Unable to create muezzin packs directory"))
    }

    val safeId = sanitizeId(entry.id)
    val tempFile = File(packsDir, "${safeId}.mp3.tmp")
    val finalFile = File(packsDir, "${safeId}.mp3")

    runCatching {
      if (tempFile.exists()) tempFile.delete()
      onProgress(0f)

      val stream = downloadStreamOpener?.invoke(entry.fileUrl)
        ?: openHttpStreamWithRedirects(
          urlString = entry.fileUrl,
          connectTimeoutMs = DOWNLOAD_CONNECT_TIMEOUT_MS,
          readTimeoutMs = DOWNLOAD_READ_TIMEOUT_MS,
        )

      val expectedTotalBytes = when {
        stream.contentLength > 0L -> stream.contentLength
        entry.sizeBytes > 0L -> entry.sizeBytes
        else -> -1L
      }

      var downloadedBytes = 0L
      try {
        stream.inputStream.use { input ->
          FileOutputStream(tempFile).use { output ->
            val buffer = ByteArray(8192)
            while (true) {
              val read = input.read(buffer)
              if (read <= 0) break
              output.write(buffer, 0, read)
              downloadedBytes += read
              if (expectedTotalBytes > 0L) {
                val fraction = (downloadedBytes.toFloat() / expectedTotalBytes.toFloat())
                  .coerceIn(0f, 0.98f)
                onProgress(fraction)
              }
            }
            output.flush()
          }
        }
      } finally {
        runCatching { stream.onClose() }
      }

      if (!verifyFileSha256(tempFile, entry.sha256)) {
        tempFile.delete()
        throw SecurityException("SHA-256 verification failed for sound pack: ${entry.id}")
      }

      if (finalFile.exists() && !finalFile.delete()) {
        tempFile.delete()
        throw IOException("Unable to replace existing sound pack file: ${finalFile.name}")
      }
      if (!tempFile.renameTo(finalFile)) {
        tempFile.copyTo(finalFile, overwrite = true)
        tempFile.delete()
      }

      val actualSha256 = computeSha256Hex(finalFile)
      val downloaded = DownloadedSoundPack(
        id = entry.id,
        nameAr = entry.nameAr,
        nameEn = entry.nameEn,
        muezzinNameAr = entry.muezzinNameAr,
        filePath = finalFile.absolutePath,
        sizeBytes = finalFile.length(),
        sha256 = actualSha256,
        isShortClip = entry.isShortClip,
      )
      upsertDownloadedPackMetadata(appCtx, downloaded)
      onProgress(1f)
      downloaded
    }.onFailure {
      if (tempFile.exists()) {
        runCatching { tempFile.delete() }
      }
    }
  }

  fun listDownloadedPacks(context: Context): List<DownloadedSoundPack> {
    val appCtx = context.applicationContext
    val stored = readStoredPacks(appCtx)
    val existing = stored.filter { pack ->
      val file = File(pack.filePath)
      file.exists() && file.isFile && file.length() > 0L
    }
    if (existing.size != stored.size) {
      writeStoredPacks(appCtx, existing)
    }
    return existing
  }

  fun deletePack(context: Context, packId: String): Boolean {
    val appCtx = context.applicationContext
    val stored = readStoredPacks(appCtx)
    val target = stored.firstOrNull { it.id == packId }
    var removed = false

    if (target != null) {
      val file = File(target.filePath)
      if (file.exists()) {
        file.delete()
      }
      writeStoredPacks(appCtx, stored.filterNot { it.id == packId })
      removed = true
    }

    val safeFile = File(packsDirectory(appCtx), "${sanitizeId(packId)}.mp3")
    if (safeFile.exists()) {
      if (safeFile.delete()) removed = true
    }
    return removed
  }

  fun fileUriFor(pack: DownloadedSoundPack): String =
    Uri.fromFile(File(pack.filePath)).toString()

  fun formatFileSize(sizeBytes: Long, isArabic: Boolean = false): String {
    if (sizeBytes <= 0L) return if (isArabic) "0 ك.ب" else "0 KB"
    val kb = sizeBytes / 1024.0
    return if (kb < 1024.0) {
      val rounded = kb.toInt().coerceAtLeast(1)
      if (isArabic) "$rounded ك.ب" else "$rounded KB"
    } else {
      val mb = kb / 1024.0
      val formatted = String.format(Locale.US, "%.1f", mb)
      if (isArabic) "$formatted م.ب" else "$formatted MB"
    }
  }

  private fun sanitizeId(id: String): String =
    id.trim()
      .replace(Regex("[^a-zA-Z0-9_-]"), "_")
      .ifBlank { "sound_pack" }

  private fun upsertDownloadedPackMetadata(context: Context, pack: DownloadedSoundPack) {
    val current = readStoredPacks(context).filterNot { it.id == pack.id }
    writeStoredPacks(context, current + pack)
  }

  private fun readStoredPacks(context: Context): List<DownloadedSoundPack> {
    val raw = context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_DOWNLOADED_PACKS_JSON, null)
      ?: return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      val result = mutableListOf<DownloadedSoundPack>()
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val id = obj.optString("id", "").trim()
        val filePath = obj.optString("filePath", "").trim()
        if (id.isBlank() || filePath.isBlank()) continue
        result.add(
          DownloadedSoundPack(
            id = id,
            nameAr = obj.optString("nameAr", id),
            nameEn = obj.optString("nameEn", id),
            muezzinNameAr = obj.optString("muezzinNameAr", id),
            filePath = filePath,
            sizeBytes = obj.optLong("sizeBytes", 0L),
            sha256 = obj.optString("sha256", ""),
            isShortClip = obj.optBoolean("isShortClip", false),
          ),
        )
      }
      result
    }.getOrDefault(emptyList())
  }

  private fun writeStoredPacks(context: Context, packs: List<DownloadedSoundPack>) {
    val array = JSONArray()
    packs.forEach { pack ->
      array.put(
        JSONObject().apply {
          put("id", pack.id)
          put("nameAr", pack.nameAr)
          put("nameEn", pack.nameEn)
          put("muezzinNameAr", pack.muezzinNameAr)
          put("filePath", pack.filePath)
          put("sizeBytes", pack.sizeBytes)
          put("sha256", pack.sha256)
          put("isShortClip", pack.isShortClip)
        },
      )
    }
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putString(KEY_DOWNLOADED_PACKS_JSON, array.toString())
      }
  }

  private fun fetchTextWithRedirects(urlString: String, timeoutMs: Int): String {
    val stream = openHttpStreamWithRedirects(urlString, timeoutMs, timeoutMs)
    return try {
      stream.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
      runCatching { stream.onClose() }
    }
  }

  private fun openHttpStreamWithRedirects(
    urlString: String,
    connectTimeoutMs: Int,
    readTimeoutMs: Int,
  ): DownloadStream {
    var currentUrl = urlString
    var redirects = 0
    while (redirects <= MAX_REDIRECTS) {
      val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
        connectTimeout = connectTimeoutMs
        readTimeout = readTimeoutMs
        instanceFollowRedirects = false
        requestMethod = "GET"
        setRequestProperty("Accept", "*/*")
        setRequestProperty("User-Agent", "TahaAzan/3.5.0")
      }
      val code = conn.responseCode
      if (code in listOf(
          HttpURLConnection.HTTP_MOVED_PERM,
          HttpURLConnection.HTTP_MOVED_TEMP,
          HttpURLConnection.HTTP_SEE_OTHER,
          307,
          308,
        )
      ) {
        val location = conn.getHeaderField("Location")
        conn.disconnect()
        if (location.isNullOrBlank()) {
          throw IOException("Redirect without Location header (HTTP $code)")
        }
        currentUrl = URL(URL(currentUrl), location).toString()
        redirects += 1
        continue
      }
      if (code !in 200..299) {
        conn.disconnect()
        throw IOException("HTTP $code while fetching $currentUrl")
      }
      val length = conn.contentLengthLong
      return DownloadStream(
        inputStream = conn.inputStream,
        contentLength = length,
        onClose = { conn.disconnect() },
      )
    }
    throw IOException("Too many redirects while fetching $urlString")
  }
}
