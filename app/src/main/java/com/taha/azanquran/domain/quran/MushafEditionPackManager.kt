package com.taha.azanquran.domain.quran

import android.content.Context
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

/**
 * Mushaf script/print editions supported by Taha Azan.
 * [MADINA_HAFS] is bundled and always available offline.
 * Other editions are manifest-driven external packs verified by SHA-256.
 */
enum class MushafEdition(
  val id: String,
  val titleAr: String,
  val titleEn: String,
  val subtitleAr: String,
  val subtitleEn: String,
  val isBundled: Boolean,
) {
  MADINA_HAFS(
    id = "madina_hafs",
    titleAr = "مصحف المدينة (حفص)",
    titleEn = "Madina Mushaf (Hafs)",
    subtitleAr = "الصفحات تُحفظ أوفلاين بعد أول تحميل (604 صفحات)",
    subtitleEn = "Pages are cached offline after the first download (604 pages)",
    isBundled = true,
  ),
  TAJWEED_COLORED(
    id = "tajweed_colored",
    titleAr = "مصحف التجويد الملون",
    titleEn = "Tajweed Colored Mushaf",
    subtitleAr = "تتطلب حزمة صفحات خارجية — مصحف المدينة مدمج ويعمل أوفلاين",
    subtitleEn = "Requires external page pack — Madina Mushaf is bundled offline",
    isBundled = false,
  ),
  INDO_PAK(
    id = "indo_pak",
    titleAr = "مصحف الهند وباكستان (15 سطراً)",
    titleEn = "IndoPak Mushaf (15 lines)",
    subtitleAr = "تتطلب حزمة صفحات خارجية — مصحف المدينة مدمج ويعمل أوفلاين",
    subtitleEn = "Requires external page pack — Madina Mushaf is bundled offline",
    isBundled = false,
  ),
  WARSH(
    id = "warsh",
    titleAr = "مصحف برواية ورش عن نافع",
    titleEn = "Warsh 'an Nafi' Mushaf",
    subtitleAr = "تتطلب حزمة صفحات خارجية — مصحف المدينة مدمج ويعمل أوفلاين",
    subtitleEn = "Requires external page pack — Madina Mushaf is bundled offline",
    isBundled = false,
  );

  companion object {
    fun fromId(id: String?): MushafEdition =
      entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: MADINA_HAFS
  }
}

data class MushafEditionPackManifestItem(
  val editionId: String,
  val nameAr: String,
  val nameEn: String,
  val downloadUrl: String,
  val sizeBytes: Long,
  val sha256: String,
  val pageCount: Int = 604,
)

object MushafEditionPackManager {

  const val DEFAULT_MANIFEST_URL =
    "https://github.com/tahamostafa305/Azan/releases/download/mushaf-editions/manifest.json"

  const val STATUS_UNAVAILABLE_AR =
    "تتطلب حزمة صفحات خارجية — مصحف المدينة مدمج ويعمل أوفلاين"

  const val STATUS_UNAVAILABLE_EN =
    "Requires external page pack — Madina Mushaf is bundled offline"

  private const val PREFS_NAME = "taha_mushaf_edition"
  private const val KEY_ACTIVE_EDITION = "active_edition_id"
  private const val PACKS_ROOT_DIR_NAME = "mushaf_editions"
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
  internal var manifestTextFetcher: ((String) -> String)? = null

  @Volatile
  internal var downloadStreamOpener: ((String) -> DownloadStream)? = null

  internal fun resetTestHooks() {
    manifestTextFetcher = null
    downloadStreamOpener = null
  }

  fun packsRootDirectory(filesRoot: File): File =
    File(filesRoot, PACKS_ROOT_DIR_NAME)

  fun editionDir(filesRoot: File, edition: MushafEdition): File =
    File(packsRootDirectory(filesRoot), edition.id)

  fun parseManifestJson(rawJson: String): List<MushafEditionPackManifestItem> {
    if (rawJson.isBlank()) return emptyList()
    val rawArray: List<Any?> = runCatching {
      val rootObj = TafsirJsonCodec.parseObject(rawJson)
      if (rootObj != null) {
        rootObj.listField("editions")
          ?: rootObj.listField("packs")
          ?: emptyList()
      } else {
        TafsirJsonCodec.parseArray(rawJson) ?: emptyList()
      }
    }.getOrDefault(emptyList())

    val items = mutableListOf<MushafEditionPackManifestItem>()
    for (element in rawArray) {
      @Suppress("UNCHECKED_CAST")
      val obj = element as? Map<String, Any?> ?: continue
      val editionId = (obj.stringField("editionId") ?: obj.stringField("id")).orEmpty().trim()
      val downloadUrl = (obj.stringField("downloadUrl") ?: obj.stringField("fileUrl")).orEmpty().trim()
      val sha256 = obj.stringField("sha256").orEmpty().trim()
      if (editionId.isBlank() || downloadUrl.isBlank() || sha256.isBlank()) {
        continue
      }
      val matchedEdition = MushafEdition.entries.firstOrNull { it.id == editionId }
      val nameAr = obj.stringField("nameAr").orEmpty().trim()
        .ifBlank { matchedEdition?.titleAr ?: editionId }
      val nameEn = obj.stringField("nameEn").orEmpty().trim()
        .ifBlank { matchedEdition?.titleEn ?: nameAr }
      val sizeBytes = ((obj["sizeBytes"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
      val pageCount = (obj.intField("pageCount") ?: 604).coerceAtLeast(1)

      items.add(
        MushafEditionPackManifestItem(
          editionId = editionId,
          nameAr = nameAr,
          nameEn = nameEn,
          downloadUrl = downloadUrl,
          sizeBytes = sizeBytes,
          sha256 = sha256,
          pageCount = pageCount,
        ),
      )
    }
    return items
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

  fun getActiveEdition(context: Context): MushafEdition {
    val savedId = context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_ACTIVE_EDITION, null)
    return MushafEdition.fromId(savedId)
  }

  fun setActiveEdition(context: Context, edition: MushafEdition) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putString(KEY_ACTIVE_EDITION, edition.id)
      }
  }

  /**
   * Returns the active edition if it is bundled or installed on disk; otherwise falls back to
   * [MushafEdition.MADINA_HAFS] so the reader always stays functional offline.
   */
  fun resolveEffectiveEdition(context: Context): MushafEdition {
    val saved = getActiveEdition(context)
    return if (saved.isBundled || isPackInstalled(context.applicationContext.filesDir, saved)) {
      saved
    } else {
      MushafEdition.MADINA_HAFS
    }
  }

  fun isPackInstalled(filesRoot: File, edition: MushafEdition): Boolean {
    if (edition.isBundled) return true
    val dir = editionDir(filesRoot, edition)
    if (!dir.exists() || !dir.isDirectory) return false
    return dir.walkTopDown()
      .any { it.isFile && !it.name.endsWith(".tmp") && it.length() > 0L }
  }

  fun isPackInstalled(context: Context, edition: MushafEdition): Boolean =
    isPackInstalled(context.applicationContext.filesDir, edition)

  fun deletePack(filesRoot: File, edition: MushafEdition): Boolean {
    if (edition.isBundled) return false
    val dir = editionDir(filesRoot, edition)
    if (!dir.exists()) return false
    return dir.deleteRecursively()
  }

  fun deletePack(context: Context, edition: MushafEdition): Boolean {
    val deleted = deletePack(context.applicationContext.filesDir, edition)
    if (deleted && getActiveEdition(context) == edition) {
      setActiveEdition(context, MushafEdition.MADINA_HAFS)
    }
    return deleted
  }

  fun installedSizeBytes(filesRoot: File, edition: MushafEdition): Long {
    if (edition.isBundled) return 0L
    val dir = editionDir(filesRoot, edition)
    if (!dir.exists() || !dir.isDirectory) return 0L
    return dir.walkTopDown()
      .filter { it.isFile && !it.name.endsWith(".tmp") }
      .sumOf { it.length() }
  }

  fun installedSizeBytes(context: Context, edition: MushafEdition): Long =
    installedSizeBytes(context.applicationContext.filesDir, edition)

  suspend fun fetchManifest(
    manifestUrl: String = DEFAULT_MANIFEST_URL,
  ): Result<List<MushafEditionPackManifestItem>> = withContext(Dispatchers.IO) {
    runCatching {
      val trimmed = manifestUrl.trim()
      if (trimmed.isBlank()) {
        throw IllegalArgumentException("Manifest URL is blank")
      }
      val rawJson = manifestTextFetcher?.invoke(trimmed)
        ?: fetchTextWithRedirects(trimmed, MANIFEST_TIMEOUT_MS)
      if (TafsirJsonCodec.parseObject(rawJson) == null && TafsirJsonCodec.parseArray(rawJson) == null) {
        throw IOException("Invalid Mushaf edition manifest JSON")
      }
      parseManifestJson(rawJson)
    }
  }

  suspend fun downloadAndVerifyPack(
    filesRoot: File,
    item: MushafEditionPackManifestItem,
    onProgress: (Float) -> Unit = {},
  ): Result<File> = withContext(Dispatchers.IO) {
    val edition = MushafEdition.entries.firstOrNull { it.id == item.editionId && !it.isBundled }
      ?: return@withContext Result.failure(
        IllegalArgumentException("Unsupported external edition: ${item.editionId}"),
      )
    if (item.downloadUrl.isBlank() || item.sha256.isBlank()) {
      return@withContext Result.failure(
        IllegalArgumentException("Manifest item is missing downloadUrl or sha256"),
      )
    }

    val targetDir = editionDir(filesRoot, edition)
    if (!targetDir.exists() && !targetDir.mkdirs()) {
      return@withContext Result.failure(IOException("Unable to create directory: ${targetDir.absolutePath}"))
    }

    val tempFile = File(targetDir, "${edition.id}_pack.zip.tmp")
    val finalFile = File(targetDir, "${edition.id}_pack.zip")

    runCatching {
      if (tempFile.exists()) tempFile.delete()
      onProgress(0f)

      val stream = downloadStreamOpener?.invoke(item.downloadUrl)
        ?: openHttpStreamWithRedirects(
          urlString = item.downloadUrl,
          connectTimeoutMs = DOWNLOAD_CONNECT_TIMEOUT_MS,
          readTimeoutMs = DOWNLOAD_READ_TIMEOUT_MS,
        )

      val expectedTotalBytes = when {
        stream.contentLength > 0L -> stream.contentLength
        item.sizeBytes > 0L -> item.sizeBytes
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

      if (!verifyFileSha256(tempFile, item.sha256)) {
        tempFile.delete()
        throw SecurityException("SHA-256 verification failed for Mushaf edition: ${edition.id}")
      }

      if (finalFile.exists() && !finalFile.delete()) {
        tempFile.delete()
        throw IOException("Unable to replace existing pack file: ${finalFile.name}")
      }
      if (!tempFile.renameTo(finalFile)) {
        tempFile.copyTo(finalFile, overwrite = true)
        tempFile.delete()
      }

      onProgress(1f)
      finalFile
    }.onFailure {
      if (tempFile.exists()) {
        runCatching { tempFile.delete() }
      }
    }
  }

  suspend fun downloadAndVerifyPack(
    context: Context,
    item: MushafEditionPackManifestItem,
    onProgress: (Float) -> Unit = {},
  ): Result<File> = downloadAndVerifyPack(
    filesRoot = context.applicationContext.filesDir,
    item = item,
    onProgress = onProgress,
  )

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
        setRequestProperty("User-Agent", "TahaAzan/4.0.0")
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
      return DownloadStream(
        inputStream = conn.inputStream,
        contentLength = conn.contentLengthLong,
        onClose = { conn.disconnect() },
      )
    }
    throw IOException("Too many redirects while fetching $urlString")
  }
}
