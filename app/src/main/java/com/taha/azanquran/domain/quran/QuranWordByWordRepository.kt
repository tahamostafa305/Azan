package com.taha.azanquran.domain.quran

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class WordByWordEntry(
  val position: Int,
  val arabicWord: String,
  val translationEn: String,
  val audioUrl: String? = null,
)

data class WordTimingSegment(
  val wordPosition: Int,
  val startMs: Long,
  val endMs: Long,
)

sealed interface WordByWordLoadResult {
  data class Success(
    val words: List<WordByWordEntry>,
    val fromCache: Boolean,
    val effectiveLanguage: String = "en",
    val fellBackToEnglish: Boolean = false,
  ) : WordByWordLoadResult
  data object OfflineUnavailable : WordByWordLoadResult
  data class Error(val message: String) : WordByWordLoadResult
}

/**
 * Fetches verbatim Quran Word-by-Word entries (Uthmani Arabic + localized translation)
 * from the public Quran.com API v4 and caches verified responses verbatim on disk under
 * `filesDir/wbw_cache_v1/{lang}/{surah}_{ayah}.json` for offline reuse (also reading
 * legacy v3.6.0 `wbw_cache_v1/{surah}_{ayah}.json` files for English).
 *
 * Never invents or substitutes word translations when offline or uncached.
 */
object QuranWordByWordRepository {

  const val CACHE_DIR_NAME = "wbw_cache_v1"
  const val SOURCE_ATTRIBUTION = "Quran.com API"
  val SUPPORTED_LANGUAGES: Set<String> = setOf("en", "ur", "tr", "id", "bn")

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(10, TimeUnit.SECONDS)
      .build()
  }

  private const val WORD_AUDIO_CDN_BASE = "https://audio.qurancdn.com/"

  fun normalizeWordAudioUrl(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (trimmed.startsWith("https://", ignoreCase = true) ||
      trimmed.startsWith("http://", ignoreCase = true)
    ) {
      return trimmed
    }
    if (trimmed.startsWith("//")) {
      return "https:$trimmed"
    }
    val relative = trimmed.trimStart('/')
    return WORD_AUDIO_CDN_BASE + relative
  }

  /**
   * Resolves a requested app language code to a live-verified Quran.com WBW language.
   * Returns `(effectiveLang, fellBackToEnglish)`.
   */
  fun resolveEffectiveLanguage(requestedCode: String): Pair<String, Boolean> {
    val normalized = requestedCode.trim().lowercase()
    val effectiveLang = if (normalized in SUPPORTED_LANGUAGES) normalized else "en"
    val fellBackToEnglish = (effectiveLang == "en" && !normalized.equals("en", ignoreCase = true))
    return effectiveLang to fellBackToEnglish
  }

  fun cacheFileFor(
    filesRoot: File,
    surahNumber: Int,
    ayahNumber: Int,
    languageCode: String = "en",
  ): File {
    val (effectiveLang, _) = resolveEffectiveLanguage(languageCode)
    val dir = File(File(filesRoot, CACHE_DIR_NAME), effectiveLang)
    return File(dir, "${surahNumber}_${ayahNumber}.json")
  }

  private fun legacyCacheFileFor(filesRoot: File, surahNumber: Int, ayahNumber: Int): File {
    val dir = File(filesRoot, CACHE_DIR_NAME)
    return File(dir, "${surahNumber}_${ayahNumber}.json")
  }

  /**
   * Pure JSON parser for Quran.com API v4 `/verses/by_key/{surah}:{ayah}?words=true&language={lang}&word_fields=text_uthmani,translation`.
   * Skips verse-end markers (`char_type_name == "end"`) and keeps only entries with non-blank
   * `text_uthmani` and `translation.text`.
   */
  fun parseWordsJson(rawJson: String): List<WordByWordEntry> {
    if (rawJson.isBlank()) return emptyList()
    val root = TafsirJsonCodec.parseObject(rawJson) ?: return emptyList()
    val verse = root.objectField("verse") ?: return emptyList()
    val rawWords = verse.listField("words") ?: return emptyList()

    val entries = ArrayList<WordByWordEntry>(rawWords.size)
    rawWords.forEachIndexed { index, item ->
      @Suppress("UNCHECKED_CAST")
      val wordObj = item as? Map<String, Any?> ?: return@forEachIndexed
      val charType = wordObj.stringField("char_type_name")?.trim()
      if (charType.equals("end", ignoreCase = true)) return@forEachIndexed

      val arabicWord = wordObj.stringField("text_uthmani")?.trim().orEmpty()
      val translationEn = wordObj.objectField("translation")?.stringField("text")?.trim().orEmpty()
      if (arabicWord.isBlank() || translationEn.isBlank()) return@forEachIndexed

      val position = wordObj.intField("position") ?: (index + 1)
      val rawAudioUrl = wordObj.stringField("audio_url")
        ?: wordObj.objectField("audio")?.stringField("url")
      entries.add(
        WordByWordEntry(
          position = position,
          arabicWord = arabicWord,
          translationEn = translationEn,
          audioUrl = normalizeWordAudioUrl(rawAudioUrl),
        )
      )
    }
    return entries.sortedBy { it.position }
  }

  fun isCachedOffline(
    context: Context,
    surahNumber: Int,
    ayahNumber: Int,
    languageCode: String = "en",
  ): Boolean =
    isCachedOffline(context.applicationContext.filesDir, surahNumber, ayahNumber, languageCode)

  fun isCachedOffline(
    filesRoot: File,
    surahNumber: Int,
    ayahNumber: Int,
    languageCode: String = "en",
  ): Boolean {
    if (!BundledTafsirStore.isValidSurahAyah(surahNumber, ayahNumber)) return false
    val (effectiveLang, _) = resolveEffectiveLanguage(languageCode)
    val candidates = buildList {
      add(cacheFileFor(filesRoot, surahNumber, ayahNumber, effectiveLang))
      if (effectiveLang == "en") {
        add(legacyCacheFileFor(filesRoot, surahNumber, ayahNumber))
      }
    }
    return candidates.any { file ->
      if (!file.exists() || !file.isFile || file.length() <= 0L) return@any false
      val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return@any false
      parseWordsJson(raw).isNotEmpty()
    }
  }

  suspend fun resolveWords(
    context: Context,
    surahNumber: Int,
    ayahNumber: Int,
    allowNetwork: Boolean = true,
    languageCode: String = "en",
  ): WordByWordLoadResult = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val (effectiveLang, _) = resolveEffectiveLanguage(languageCode)
    resolveWords(
      filesRoot = appCtx.filesDir,
      surahNumber = surahNumber,
      ayahNumber = ayahNumber,
      allowNetwork = allowNetwork,
      isOnline = isNetworkConnected(appCtx),
      networkFetch = { s, a -> fetchFromQuranComRaw(s, a, effectiveLang) },
      languageCode = languageCode,
    )
  }

  /**
   * Pure-JVM testable resolution pipeline:
   * 1. Validate Surah/Ayah coordinates.
   * 2. Check offline disk cache (`wbw_cache_v1/{lang}/{surah}_{ayah}.json`, plus legacy
   *    `wbw_cache_v1/{surah}_{ayah}.json` for English).
   * 3. If offline or network disallowed -> return [WordByWordLoadResult.OfflineUnavailable].
   * 4. Fetch from Quran.com API v4, parse & validate, cache verbatim JSON, and return.
   */
  suspend fun resolveWords(
    filesRoot: File,
    surahNumber: Int,
    ayahNumber: Int,
    allowNetwork: Boolean,
    isOnline: Boolean,
    networkFetch: suspend (Int, Int) -> String,
    languageCode: String = "en",
  ): WordByWordLoadResult {
    if (!BundledTafsirStore.isValidSurahAyah(surahNumber, ayahNumber)) {
      return WordByWordLoadResult.Error("Invalid Surah/Ayah coordinates: $surahNumber:$ayahNumber")
    }

    val (effectiveLang, fellBackToEnglish) = resolveEffectiveLanguage(languageCode)
    val cacheFile = cacheFileFor(filesRoot, surahNumber, ayahNumber, effectiveLang)
    val cacheCandidates = buildList {
      add(cacheFile)
      if (effectiveLang == "en") {
        add(legacyCacheFileFor(filesRoot, surahNumber, ayahNumber))
      }
    }
    for (candidate in cacheCandidates) {
      if (candidate.exists() && candidate.isFile && candidate.length() > 0L) {
        val cachedRaw = runCatching { candidate.readText(Charsets.UTF_8) }.getOrNull()
        val cachedWords = if (!cachedRaw.isNullOrBlank()) parseWordsJson(cachedRaw) else emptyList()
        if (cachedWords.isNotEmpty()) {
          return WordByWordLoadResult.Success(
            words = cachedWords,
            fromCache = true,
            effectiveLanguage = effectiveLang,
            fellBackToEnglish = fellBackToEnglish,
          )
        } else {
          runCatching { candidate.delete() }
        }
      }
    }

    if (!allowNetwork || !isOnline) {
      return WordByWordLoadResult.OfflineUnavailable
    }

    val rawJson = try {
      networkFetch(surahNumber, ayahNumber)
    } catch (t: Throwable) {
      return WordByWordLoadResult.Error(t.message ?: "Failed to load word-by-word data")
    }

    val parsedWords = parseWordsJson(rawJson)
    if (parsedWords.isEmpty()) {
      return WordByWordLoadResult.Error("No verified word-by-word data returned")
    }

    runCatching {
      cacheFile.parentFile?.mkdirs()
      cacheFile.writeText(rawJson, Charsets.UTF_8)
    }

    return WordByWordLoadResult.Success(
      words = parsedWords,
      fromCache = false,
      effectiveLanguage = effectiveLang,
      fellBackToEnglish = fellBackToEnglish,
    )
  }

  private fun isNetworkConnected(context: Context): Boolean {
    return runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
      val activeNetwork = cm.activeNetwork ?: return false
      val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
      capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
  }

  private fun fetchFromQuranComRaw(
    surahNumber: Int,
    ayahNumber: Int,
    effectiveLanguage: String = "en",
  ): String {
    val url =
      "https://api.quran.com/api/v4/verses/by_key/$surahNumber:$ayahNumber?words=true&language=$effectiveLanguage&word_fields=text_uthmani,translation,audio_url"
    val req = Request.Builder()
      .url(url)
      .header("Accept", "application/json")
      .header("User-Agent", "TahaAndroid/3.6.1")
      .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IOException("HTTP ${resp.code}")
      }
      val body = resp.body?.string()
      if (body.isNullOrBlank()) {
        throw IOException("Empty response body")
      }
      return body
    }
  }

  fun segmentsCacheFileFor(
    filesRoot: File,
    recitationId: Int,
    surahNumber: Int,
    ayahNumber: Int,
  ): File {
    val dir = File(File(File(filesRoot, CACHE_DIR_NAME), "segments"), recitationId.toString())
    return File(dir, "${surahNumber}_${ayahNumber}.json")
  }

  fun recitationIdFor(reciter: com.taha.azanquran.domain.model.QuranReciter): Int? = when (reciter) {
    com.taha.azanquran.domain.model.QuranReciter.ALAFASY -> 7
    com.taha.azanquran.domain.model.QuranReciter.ABDUL_BASIT -> 2
    com.taha.azanquran.domain.model.QuranReciter.MINSHAWI -> 9
    com.taha.azanquran.domain.model.QuranReciter.HUSARY -> 6
    com.taha.azanquran.domain.model.QuranReciter.SHURAIM -> 10
    com.taha.azanquran.domain.model.QuranReciter.SUDAIS -> 3
    com.taha.azanquran.domain.model.QuranReciter.SHATRI -> 4
    com.taha.azanquran.domain.model.QuranReciter.HANI_RIFAI -> 5
    else -> null
  }

  /**
   * Parses Quran.com API v4 `/recitations/{recitationId}/by_ayah/{surah}:{ayah}?fields=segments`
   * responses where `audio_files[0].segments` contains `[wordIdx, wordPosition, startMs, endMs]` tuples.
   */
  fun parseRecitationSegmentsJson(rawJson: String): List<WordTimingSegment> {
    if (rawJson.isBlank()) return emptyList()
    val root = TafsirJsonCodec.parseObject(rawJson) ?: return emptyList()
    val audioFileObj = root.listField("audio_files")
      ?.firstOrNull() as? Map<*, *>
      ?: root.objectField("audio_file")
      ?: return emptyList()
    @Suppress("UNCHECKED_CAST")
    val rawSegments = (audioFileObj as? Map<String, Any?>)?.listField("segments") ?: return emptyList()

    val segments = ArrayList<WordTimingSegment>(rawSegments.size)
    for (item in rawSegments) {
      val tuple = item as? List<*> ?: continue
      if (tuple.size < 4) continue
      val wordPosition = (tuple[1] as? Number)?.toInt() ?: continue
      val startMs = (tuple[2] as? Number)?.toLong() ?: continue
      val endMs = (tuple[3] as? Number)?.toLong() ?: continue
      if (wordPosition <= 0 || startMs < 0L || endMs < startMs) continue
      segments.add(
        WordTimingSegment(
          wordPosition = wordPosition,
          startMs = startMs,
          endMs = endMs,
        )
      )
    }
    return segments.sortedWith(compareBy<WordTimingSegment> { it.startMs }.thenBy { it.wordPosition })
  }

  fun findActiveWordPosition(segments: List<WordTimingSegment>, positionMs: Long): Int? {
    if (positionMs < 0L || segments.isEmpty()) return null
    return segments.firstOrNull { positionMs in it.startMs..it.endMs }?.wordPosition
  }

  suspend fun resolveWordTimingSegments(
    context: Context,
    recitationId: Int,
    surahNumber: Int,
    ayahNumber: Int,
    allowNetwork: Boolean = true,
  ): List<WordTimingSegment> = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    resolveWordTimingSegments(
      filesRoot = appCtx.filesDir,
      recitationId = recitationId,
      surahNumber = surahNumber,
      ayahNumber = ayahNumber,
      allowNetwork = allowNetwork,
      isOnline = isNetworkConnected(appCtx),
      networkFetch = { recId, s, a -> fetchRecitationSegmentsRaw(recId, s, a) },
    )
  }

  suspend fun resolveWordTimingSegments(
    filesRoot: File,
    recitationId: Int,
    surahNumber: Int,
    ayahNumber: Int,
    allowNetwork: Boolean,
    isOnline: Boolean,
    networkFetch: suspend (Int, Int, Int) -> String,
  ): List<WordTimingSegment> {
    if (recitationId <= 0 || !BundledTafsirStore.isValidSurahAyah(surahNumber, ayahNumber)) {
      return emptyList()
    }
    val cacheFile = segmentsCacheFileFor(filesRoot, recitationId, surahNumber, ayahNumber)
    if (cacheFile.exists() && cacheFile.isFile && cacheFile.length() > 0L) {
      val cachedRaw = runCatching { cacheFile.readText(Charsets.UTF_8) }.getOrNull()
      val cachedSegments = if (!cachedRaw.isNullOrBlank()) parseRecitationSegmentsJson(cachedRaw) else emptyList()
      if (cachedSegments.isNotEmpty()) {
        return cachedSegments
      } else {
        runCatching { cacheFile.delete() }
      }
    }

    if (!allowNetwork || !isOnline) {
      return emptyList()
    }

    val rawJson = runCatching { networkFetch(recitationId, surahNumber, ayahNumber) }.getOrNull()
      ?: return emptyList()
    val parsedSegments = parseRecitationSegmentsJson(rawJson)
    if (parsedSegments.isEmpty()) {
      return emptyList()
    }

    runCatching {
      cacheFile.parentFile?.mkdirs()
      cacheFile.writeText(rawJson, Charsets.UTF_8)
    }
    return parsedSegments
  }

  private fun fetchRecitationSegmentsRaw(
    recitationId: Int,
    surahNumber: Int,
    ayahNumber: Int,
  ): String {
    val url =
      "https://api.quran.com/api/v4/recitations/$recitationId/by_ayah/$surahNumber:$ayahNumber?fields=segments"
    val req = Request.Builder()
      .url(url)
      .header("Accept", "application/json")
      .header("User-Agent", "TahaAndroid/4.0.0")
      .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IOException("HTTP ${resp.code}")
      }
      val body = resp.body?.string()
      if (body.isNullOrBlank()) {
        throw IOException("Empty response body")
      }
      return body
    }
  }
}
