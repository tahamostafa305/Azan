package com.taha.azanquran.domain.dhikr

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class HadithCollection(
  val id: String,
  val titleAr: String,
  val titleEn: String,
  val attributionAr: String,
  val attributionEn: String,
  val sourceUrl: String?,
) {
  FORTY_NAWAWI(
    id = "forty_nawawi",
    titleAr = "الأربعون النووية",
    titleEn = "Forty Nawawi",
    attributionAr = "الأربعون النووية للإمام النووي",
    attributionEn = "Forty Hadith of Imam al-Nawawi",
    sourceUrl = null,
  ),
  RIYAD_AS_SALIHIN(
    id = "riyad_assalihin",
    titleAr = "رياض الصالحين",
    titleEn = "Riyad as-Salihin",
    attributionAr = "رياض الصالحين للإمام النووي • AhmedBaset/hadith-json",
    attributionEn = "Riyad as-Salihin (Imam al-Nawawi) • AhmedBaset/hadith-json",
    sourceUrl = "https://cdn.jsdelivr.net/gh/AhmedBaset/hadith-json@main/db/by_book/other_books/riyad_assalihin.json",
  ),
  AL_ADHKAR(
    id = "al_adhkar",
    titleAr = "الأذكار للنووي",
    titleEn = "Al-Adhkar (al-Nawawi)",
    attributionAr = "كتاب الأذكار للإمام النووي",
    attributionEn = "Kitab al-Adhkar (Imam al-Nawawi)",
    sourceUrl = null,
  ),
}

data class HadithLibraryEntry(
  val id: Int,
  val numberInBook: Int,
  val chapterAr: String,
  val chapterEn: String,
  val arabicText: String,
  val narratorEn: String,
  val englishText: String,
  val attributionAr: String,
  val attributionEn: String,
)

sealed interface HadithLoadResult {
  data class Success(val items: List<HadithLibraryEntry>, val fromCache: Boolean) : HadithLoadResult
  data object SourceUnavailable : HadithLoadResult
  data class LoadError(val message: String) : HadithLoadResult
}

/**
 * Loads authentic Hadith collections from verified public datasets (such as Riyad as-Salihin
 * from AhmedBaset/hadith-json) with offline disk caching and Arabic-normalized search.
 *
 * Never invents, paraphrases, or substitutes hadith collections when a verified source is
 * unavailable (e.g., Imam al-Nawawi's Kitab al-Adhkar).
 */
object OnlineHadithRepository {

  const val CACHE_DIR_NAME = "hadith_cache_v1"
  const val SOURCE_UNAVAILABLE_MESSAGE_AR = "لا يتوفر مصدر عام موثّق لهذا الكتاب حاليًا."
  const val SOURCE_UNAVAILABLE_MESSAGE_EN = "No verified public source is currently available for this collection."

  private val ARABIC_DIACRITICS_REGEX = Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
  private val memoryCache = ConcurrentHashMap<String, List<HadithLibraryEntry>>()
  private const val DOWNLOAD_BUFFER_SIZE = 8192
  private const val PROGRESS_THROTTLE_BYTES = 32_768L

  /**
   * Formats download progress as `"45% (1.0 / 2.2 MB)"` when [totalBytes] is known,
   * or `"1.1 MB"` when [totalBytes] is unknown (`<= 0`).
   */
  fun formatByteProgress(downloadedBytes: Long, totalBytes: Long): String {
    val safeDownloaded = downloadedBytes.coerceAtLeast(0L)
    val downloadedMb = safeDownloaded / (1024.0 * 1024.0)
    return if (totalBytes > 0L) {
      val totalMb = totalBytes / (1024.0 * 1024.0)
      val percent = ((safeDownloaded.toDouble() / totalBytes.toDouble()) * 100.0)
        .toInt()
        .coerceIn(0, 100)
      String.format(Locale.US, "%d%% (%.1f / %.1f MB)", percent, downloadedMb, totalMb)
    } else {
      String.format(Locale.US, "%.1f MB", downloadedMb)
    }
  }

  /**
   * Returns only collections backed by bundled authentic data or a verified public dataset.
   * [HadithCollection.AL_ADHKAR] is intentionally hidden because no verified public JSON source exists.
   */
  fun visibleCollections(): List<HadithCollection> = listOf(
    HadithCollection.FORTY_NAWAWI,
    HadithCollection.RIYAD_AS_SALIHIN,
  )

  fun cacheFileFor(filesRoot: File, collection: HadithCollection): File =
    File(File(filesRoot, CACHE_DIR_NAME), "${collection.id}.json")

  fun isCachedOffline(filesRoot: File, collection: HadithCollection): Boolean {
    if (collection == HadithCollection.FORTY_NAWAWI) return true
    if (collection.sourceUrl == null) return false
    val file = cacheFileFor(filesRoot, collection)
    return file.isFile && file.length() > 0L
  }

  fun isCachedOffline(context: Context, collection: HadithCollection): Boolean =
    isCachedOffline(context.filesDir, collection)

  /**
   * Pure parser for AhmedBaset/hadith-json book payloads.
   * Maps each hadith's `chapterId` to its Arabic and English chapter titles and skips blank entries.
   */
  fun parseAhmedBasetBookJson(
    rawJson: String,
    collection: HadithCollection,
  ): List<HadithLibraryEntry> {
    if (rawJson.isBlank()) return emptyList()
    val root = JSONObject(rawJson)

    val chaptersAr = HashMap<Int, String>()
    val chaptersEn = HashMap<Int, String>()
    val chaptersArray = root.optJSONArray("chapters")
    if (chaptersArray != null) {
      for (i in 0 until chaptersArray.length()) {
        val ch = chaptersArray.optJSONObject(i) ?: continue
        val chId = ch.optInt("id", -1)
        if (chId >= 0) {
          chaptersAr[chId] = ch.optString("arabic", "").trim()
          chaptersEn[chId] = ch.optString("english", "").trim()
        }
      }
    }

    val hadithsArray = root.optJSONArray("hadiths") ?: return emptyList()
    val result = ArrayList<HadithLibraryEntry>(hadithsArray.length())
    for (i in 0 until hadithsArray.length()) {
      val item = hadithsArray.optJSONObject(i) ?: continue
      val arabicText = item.optString("arabic", "").trim()
      if (arabicText.isBlank()) continue

      val id = item.optInt("id", i + 1)
      val idInBook = item.optInt("idInBook", 0).let { if (it > 0) it else i + 1 }
      val chapterId = item.optInt("chapterId", -1)
      val chapterAr = chaptersAr[chapterId].orEmpty()
      val chapterEn = chaptersEn[chapterId].orEmpty()

      val englishObj = item.optJSONObject("english")
      val narratorEn = englishObj?.optString("narrator", "")?.trim().orEmpty()
      val englishText = englishObj?.optString("text", "")?.trim()
        ?: item.optString("english", "").trim().takeUnless { it.startsWith("{") }.orEmpty()

      result.add(
        HadithLibraryEntry(
          id = id,
          numberInBook = idInBook,
          chapterAr = chapterAr,
          chapterEn = chapterEn,
          arabicText = arabicText,
          narratorEn = narratorEn,
          englishText = englishText,
          attributionAr = collection.attributionAr,
          attributionEn = collection.attributionEn,
        ),
      )
    }
    return result
  }

  /**
   * Loads [collection] using offline disk cache first, then fetching from its verified [HadithCollection.sourceUrl]
   * when [allowNetwork] is true. Never fabricates or substitutes unavailable collections.
   */
  fun loadCollectionFromFilesRoot(
    filesRoot: File,
    collection: HadithCollection,
    allowNetwork: Boolean = true,
    networkFetcher: ((String) -> String)? = null,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
  ): HadithLoadResult {
    if (collection == HadithCollection.FORTY_NAWAWI) {
      val bundled = HadithLibraryCatalog.fortyNawawi.map { h ->
        HadithLibraryEntry(
          id = h.number,
          numberInBook = h.number,
          chapterAr = h.titleAr,
          chapterEn = h.titleEn,
          arabicText = h.arabicText,
          narratorEn = h.narratorEn,
          englishText = h.englishSummary,
          attributionAr = "${h.narratorAr} • ${h.sourceAr}",
          attributionEn = "${h.narratorEn} • ${h.sourceEn}",
        )
      }
      return HadithLoadResult.Success(items = bundled, fromCache = true)
    }

    val url = collection.sourceUrl ?: return HadithLoadResult.SourceUnavailable
    val cacheFile = cacheFileFor(filesRoot, collection)
    val cacheKey = cacheFile.absolutePath

    if (cacheFile.isFile && cacheFile.length() > 0L) {
      memoryCache[cacheKey]?.let { cached ->
        return HadithLoadResult.Success(items = cached, fromCache = true)
      }
      val parsedFromDisk = runCatching {
        parseAhmedBasetBookJson(cacheFile.readText(Charsets.UTF_8), collection)
      }.getOrNull()
      if (!parsedFromDisk.isNullOrEmpty()) {
        memoryCache[cacheKey] = parsedFromDisk
        return HadithLoadResult.Success(items = parsedFromDisk, fromCache = true)
      }
      // Corrupted or empty cache file; remove before attempting fresh download.
      runCatching { cacheFile.delete() }
    }

    if (!allowNetwork) {
      return HadithLoadResult.LoadError("Collection is not cached offline and network is disabled.")
    }

    return try {
      val rawJson = if (networkFetcher != null) {
        val fetched = networkFetcher(url)
        val total = fetched.toByteArray(Charsets.UTF_8).size.toLong()
        onProgress(total, total)
        fetched
      } else {
        fetchRaw(url, onProgress)
      }
      val parsed = parseAhmedBasetBookJson(rawJson, collection)
      if (parsed.isEmpty()) {
        HadithLoadResult.LoadError("Received empty or invalid hadith dataset.")
      } else {
        cacheFile.parentFile?.mkdirs()
        val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
        tempFile.writeText(rawJson, Charsets.UTF_8)
        if (!tempFile.renameTo(cacheFile)) {
          cacheFile.writeText(rawJson, Charsets.UTF_8)
          tempFile.delete()
        }
        memoryCache[cacheKey] = parsed
        HadithLoadResult.Success(items = parsed, fromCache = false)
      }
    } catch (e: Exception) {
      HadithLoadResult.LoadError(e.message ?: "Failed to load hadith collection.")
    }
  }

  suspend fun loadCollection(
    context: Context,
    collection: HadithCollection,
    allowNetwork: Boolean = true,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
  ): HadithLoadResult = withContext(Dispatchers.IO) {
    loadCollectionFromFilesRoot(
      filesRoot = context.filesDir,
      collection = collection,
      allowNetwork = allowNetwork,
      onProgress = onProgress,
    )
  }

  /**
   * Normalizes Arabic text by removing diacritics/tashkeel and unifying alef/ya/ta-marbuta forms.
   */
  fun normalizeArabicForSearch(text: String): String {
    if (text.isBlank()) return ""
    val stripped = ARABIC_DIACRITICS_REGEX.replace(text, "")
    val sb = StringBuilder(stripped.length)
    for (ch in stripped) {
      when (ch) {
        'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
        'ى' -> sb.append('ي')
        'ة' -> sb.append('ه')
        else -> sb.append(ch.lowercaseChar())
      }
    }
    return sb.toString().trim()
  }

  /**
   * Searches [items] across Arabic text (ignoring tashkeel and alef variants), chapter titles
   * (Arabic & English), English text, narrator name, and hadith number in book.
   */
  fun searchEntries(
    items: List<HadithLibraryEntry>,
    query: String,
  ): List<HadithLibraryEntry> {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return items
    val normalizedQuery = normalizeArabicForSearch(trimmed)
    return items.filter { entry ->
      entry.numberInBook.toString() == trimmed ||
        normalizeArabicForSearch(entry.arabicText).contains(normalizedQuery) ||
        normalizeArabicForSearch(entry.chapterAr).contains(normalizedQuery) ||
        entry.chapterEn.contains(trimmed, ignoreCase = true) ||
        entry.englishText.contains(trimmed, ignoreCase = true) ||
        entry.narratorEn.contains(trimmed, ignoreCase = true)
    }
  }

  internal fun readStreamWithProgress(
    input: InputStream,
    totalBytes: Long,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
  ): ByteArray {
    val initialCapacity = if (totalBytes in 1..Int.MAX_VALUE) totalBytes.toInt() else 16_384
    val output = ByteArrayOutputStream(initialCapacity)
    val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
    var downloaded = 0L
    var lastReported = 0L
    onProgress(0L, totalBytes)
    while (true) {
      val read = input.read(buffer)
      if (read == -1) break
      output.write(buffer, 0, read)
      downloaded += read
      if (downloaded - lastReported >= PROGRESS_THROTTLE_BYTES) {
        onProgress(downloaded, totalBytes)
        lastReported = downloaded
      }
    }
    if (downloaded != lastReported || downloaded == 0L) {
      onProgress(downloaded, totalBytes)
    }
    return output.toByteArray()
  }

  private fun fetchRaw(
    url: String,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
  ): String {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 20_000
      readTimeout = 30_000
      setRequestProperty("Accept", "application/json")
      setRequestProperty("Accept-Encoding", "identity")
    }
    try {
      val code = connection.responseCode
      if (code !in 200..299) {
        throw IOException("HTTP $code fetching $url")
      }
      val totalBytes = connection.contentLengthLong
      val bytes = connection.inputStream.use { input ->
        readStreamWithProgress(input, totalBytes, onProgress)
      }
      val body = bytes.toString(Charsets.UTF_8)
      if (body.isBlank()) {
        throw IOException("Empty response body from $url")
      }
      return body
    } finally {
      connection.disconnect()
    }
  }
}
