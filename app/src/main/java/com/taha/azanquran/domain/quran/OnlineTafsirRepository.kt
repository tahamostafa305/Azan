package com.taha.azanquran.domain.quran

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

enum class TafsirLanguage(
  val code: String,
  val labelNative: String,
  val labelAr: String,
  val labelEn: String,
  val isRtl: Boolean,
) {
  AR("ar", "العربية", "العربية", "Arabic", true),
  EN("en", "English", "الإنجليزية", "English", false),
  UR("ur", "اردو", "الأردية", "Urdu", true),
  FR("fr", "Français", "الفرنسية", "French", false),
  TR("tr", "Türkçe", "التركية", "Turkish", false),
  ID("id", "Bahasa Indonesia", "الإندونيسية", "Indonesian", false),
  BN("bn", "বাংলা", "البنغالية", "Bengali", false),
}

enum class TafsirBook(
  val editionId: String,
  val titleAr: String,
  val titleEn: String,
  val attributionAr: String,
  val attributionEn: String,
  val isRtl: Boolean,
  val language: TafsirLanguage = TafsirLanguage.AR,
  val providerId: String = OnlineTafsirRepository.PROVIDER_ALQURAN_CLOUD,
) {
  MUYASSAR(
    editionId = "ar.muyassar",
    titleAr = "التفسير الميسر",
    titleEn = "Tafsir Al-Muyassar",
    attributionAr = "التفسير الميسر • مجمع الملك فهد لطباعة المصحف الشريف (عبر AlQuran Cloud / Tanzil)",
    attributionEn = "Tafsir Al-Muyassar • King Fahd Glorious Quran Printing Complex (via AlQuran Cloud / Tanzil)",
    isRtl = true,
    language = TafsirLanguage.AR,
    providerId = OnlineTafsirRepository.PROVIDER_ALQURAN_CLOUD,
  ),
  JALALAYN(
    editionId = "ar.jalalayn",
    titleAr = "تفسير الجلالين",
    titleEn = "Tafsir Al-Jalalayn",
    attributionAr = "تفسير الجلالين • عبر AlQuran Cloud / Tanzil",
    attributionEn = "Tafsir Al-Jalalayn • via AlQuran Cloud / Tanzil",
    isRtl = true,
    language = TafsirLanguage.AR,
    providerId = OnlineTafsirRepository.PROVIDER_ALQURAN_CLOUD,
  ),
  ENGLISH_IBN_KATHIR(
    editionId = "en-tafisr-ibn-kathir",
    titleAr = "تفسير ابن كثير (إنجليزي)",
    titleEn = "Tafsir Ibn Kathir (English)",
    attributionAr = "تفسير ابن كثير (مختصر) • spa5k/tafsir_api",
    attributionEn = "Tafsir Ibn Kathir (Abridged) • spa5k/tafsir_api",
    isRtl = false,
    language = TafsirLanguage.EN,
    providerId = OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR,
  ),
  ENGLISH_SAHIH(
    editionId = "en.sahih",
    titleAr = "الترجمة الإنجليزية (صحيح إنترناشيونال)",
    titleEn = "Sahih International (Translation)",
    attributionAr = "ترجمة صحيح إنترناشيونال • عبر AlQuran Cloud / Tanzil",
    attributionEn = "Saheeh International • via AlQuran Cloud / Tanzil",
    isRtl = false,
    language = TafsirLanguage.EN,
    providerId = OnlineTafsirRepository.PROVIDER_ALQURAN_CLOUD,
  ),
  URDU_IBN_KATHIR(
    editionId = "ur-tafseer-ibn-e-kaseer",
    titleAr = "تفسير ابن كثير (أردو)",
    titleEn = "Tafsir Ibn Kathir (Urdu)",
    attributionAr = "تفسير ابن كثير (أردو) • spa5k/tafsir_api",
    attributionEn = "Tafsir Ibn Kathir (Urdu) • spa5k/tafsir_api",
    isRtl = true,
    language = TafsirLanguage.UR,
    providerId = OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR,
  ),
  FRENCH_MUKHTASAR(
    editionId = "french-mokhtasar",
    titleAr = "المختصر في التفسير (فرنسي)",
    titleEn = "Al-Mukhtasar (French)",
    attributionAr = "المختصر في التفسير (فرنسي) • spa5k/tafsir_api",
    attributionEn = "Al-Mukhtasar in Interpreting the Noble Quran (French) • spa5k/tafsir_api",
    isRtl = false,
    language = TafsirLanguage.FR,
    providerId = OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR,
  ),
  TURKISH_MUKHTASAR(
    editionId = "turkish-mokhtasar",
    titleAr = "المختصر في التفسير (تركي)",
    titleEn = "Al-Mukhtasar (Turkish)",
    attributionAr = "المختصر في التفسير (تركي) • spa5k/tafsir_api",
    attributionEn = "Al-Mukhtasar in Interpreting the Noble Quran (Turkish) • spa5k/tafsir_api",
    isRtl = false,
    language = TafsirLanguage.TR,
    providerId = OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR,
  ),
  INDONESIAN_MUKHTASAR(
    editionId = "indonesian-mokhtasar",
    titleAr = "المختصر في التفسير (إندونيسي)",
    titleEn = "Al-Mukhtasar (Indonesian)",
    attributionAr = "المختصر في التفسير (إندونيسي) • spa5k/tafsir_api",
    attributionEn = "Al-Mukhtasar in Interpreting the Noble Quran (Indonesian) • spa5k/tafsir_api",
    isRtl = false,
    language = TafsirLanguage.ID,
    providerId = OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR,
  ),
  BENGALI_MUKHTASAR(
    editionId = "bengali-mokhtasar",
    titleAr = "المختصر في التفسير (بنغالي)",
    titleEn = "Al-Mukhtasar (Bengali)",
    attributionAr = "المختصر في التفسير (بنغالي) • spa5k/tafsir_api",
    attributionEn = "Al-Mukhtasar in Interpreting the Noble Quran (Bengali) • spa5k/tafsir_api",
    isRtl = false,
    language = TafsirLanguage.BN,
    providerId = OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR,
  );
}

enum class TafsirOrigin {
  VERIFIED_LOCAL_BUNDLE,
  VERIFIED_DISK_CACHE,
  VERIFIED_ONLINE_API,
}

enum class TafsirErrorReason {
  NETWORK_FAILURE,
  HTTP_ERROR,
  INVALID_OR_MISMATCHED_RESPONSE,
}

data class VerifiedTafsirEntry(
  val surahNumber: Int,
  val ayahNumber: Int,
  val book: TafsirBook,
  val text: String,
  val origin: TafsirOrigin,
  val providerName: String,
  val attributionAr: String,
  val attributionEn: String,
)

sealed class TafsirLoadResult {
  data class Success(val entry: VerifiedTafsirEntry) : TafsirLoadResult()

  data class OfflineUnavailable(
    val book: TafsirBook,
    val surahNumber: Int,
    val ayahNumber: Int,
  ) : TafsirLoadResult()

  data class NetworkError(
    val book: TafsirBook,
    val surahNumber: Int,
    val ayahNumber: Int,
    val reason: TafsirErrorReason,
  ) : TafsirLoadResult()
}

data class RawTafsirHttpResponse(
  val httpCode: Int,
  val body: String?,
  val networkException: Throwable? = null,
)

/**
 * Fetches verbatim Tafsir for Quran Ayahs from the AlQuran Cloud API (`api.alquran.cloud`,
 * Islamic Network — serving verbatim `ar.muyassar`, `ar.jalalayn`, and `en.sahih` editions
 * sourced from King Fahd Glorious Quran Printing Complex / Tanzil) with strict Surah, Ayah,
 * and Edition verification plus schema-versioned verified disk caching.
 *
 * Never generates synthetic explanations, never substitutes one Tafsir book for another,
 * and automatically purges legacy unverified plain-text caches (`tafsir_cache/`) on upgrade
 * without touching user bookmarks, reading progress, or personal notes.
 */
object OnlineTafsirRepository {

  const val PROVIDER_ALQURAN_CLOUD = "AlQuran Cloud (api.alquran.cloud)"
  const val PROVIDER_SPA5K_TAFSIR = "spa5k.tafsir_api"
  const val VERIFIED_CACHE_SCHEMA_VERSION = 2
  const val LEGACY_CACHE_DIR_NAME = "tafsir_cache"
  const val VERIFIED_CACHE_DIR_NAME = "tafsir_cache_v2"

  const val OFFLINE_UNAVAILABLE_MESSAGE_AR = "التفسير غير متاح حاليًا دون اتصال بالإنترنت"
  const val OFFLINE_UNAVAILABLE_MESSAGE_EN = "Tafsir is currently unavailable offline."

  private val VERIFIED_PROVIDERS = setOf(
    PROVIDER_ALQURAN_CLOUD,
    PROVIDER_SPA5K_TAFSIR,
  )

  private val HTML_BREAK_REGEX = Regex("""(?i)<br\s*/?>|</p>|</div>|</h[1-6]>""")
  private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
  private val EXCESS_NEWLINES_REGEX = Regex("""\n{3,}""")

  /**
   * Returns only languages that have at least one verified [TafsirBook].
   * Never exposes unsupported languages or substitutes AI/machine-generated text.
   */
  fun availableLanguages(): List<TafsirLanguage> =
    TafsirLanguage.entries.filter { lang -> TafsirBook.entries.any { it.language == lang } }

  /**
   * Returns all verified [TafsirBook] editions available for [language].
   */
  fun booksForLanguage(language: TafsirLanguage): List<TafsirBook> =
    TafsirBook.entries.filter { it.language == language }

  /**
   * Returns `true` if a verified offline Tafsir exists in the local bundle or v2 disk cache.
   */
  fun isCachedOffline(
    context: Context,
    book: TafsirBook,
    surahNumber: Int,
    ayahNumber: Int,
  ): Boolean {
    val appCtx = context.applicationContext
    if (BundledTafsirStore.getVerifiedTafsir(appCtx, book, surahNumber, ayahNumber) != null) {
      return true
    }
    return readVerifiedCache(appCtx.filesDir, book, surahNumber, ayahNumber) != null
  }

  /**
   * Pure-JVM helper to check if a verified offline Tafsir exists in [filesRoot] or [localBundleLookup].
   */
  fun isCachedOffline(
    filesRoot: File,
    book: TafsirBook,
    surahNumber: Int,
    ayahNumber: Int,
    localBundleLookup: (TafsirBook, Int, Int) -> OfflineTafsirEntry? = { _, _, _ -> null },
  ): Boolean {
    if (!BundledTafsirStore.isValidSurahAyah(surahNumber, ayahNumber)) return false
    if (localBundleLookup(book, surahNumber, ayahNumber) != null) return true
    return readVerifiedCache(filesRoot, book, surahNumber, ayahNumber) != null
  }

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(10, TimeUnit.SECONDS)
      .build()
  }

  /**
   * Removes legacy unverified plain-text cache files (`filesDir/tafsir_cache/`) from earlier
   * versions so unverified or generated text can never resurface after upgrading.
   * Leaves all user data (`ayah_notes.json`, `personal_duas.json`, `quran_audio/`,
   * Room bookmarks/progress, and DataStore preferences) completely untouched.
   */
  fun purgeLegacyUnverifiedCache(filesRoot: File): Boolean {
    val legacyDir = File(filesRoot, LEGACY_CACHE_DIR_NAME)
    if (!legacyDir.exists()) return false
    return runCatching { legacyDir.deleteRecursively() }.getOrDefault(false)
  }

  fun purgeLegacyUnverifiedCacheIfNeeded(context: Context): Boolean =
    purgeLegacyUnverifiedCache(context.applicationContext.filesDir)

  fun verifiedCacheFileFor(
    filesRoot: File,
    book: TafsirBook,
    surahNumber: Int,
    ayahNumber: Int,
  ): File {
    val dir = File(filesRoot, "$VERIFIED_CACHE_DIR_NAME/${book.editionId}")
    return File(dir, "${surahNumber}_${ayahNumber}.json")
  }

  fun readVerifiedCache(
    filesRoot: File,
    book: TafsirBook,
    surahNumber: Int,
    ayahNumber: Int,
  ): VerifiedTafsirEntry? {
    if (!BundledTafsirStore.isValidSurahAyah(surahNumber, ayahNumber)) return null
    val file = verifiedCacheFileFor(filesRoot, book, surahNumber, ayahNumber)
    if (!file.exists() || !file.isFile || file.length() <= 0L) return null

    val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    if (raw.isNullOrBlank()) {
      runCatching { file.delete() }
      return null
    }

    val parsed = parseAndValidateVerifiedCacheRecord(
      json = raw,
      expectedBook = book,
      expectedSurah = surahNumber,
      expectedAyah = ayahNumber,
    )
    if (parsed == null) {
      // Corrupt, outdated schema, unknown provenance, legacy generated, or mismatched coordinates.
      runCatching { file.delete() }
    }
    return parsed
  }

  fun writeVerifiedCache(filesRoot: File, entry: VerifiedTafsirEntry) {
    if (!BundledTafsirStore.isValidSurahAyah(entry.surahNumber, entry.ayahNumber)) return
    if (entry.text.isBlank() || BundledTafsirStore.isLegacyGeneratedTafsirText(entry.text)) return

    runCatching {
      val file = verifiedCacheFileFor(filesRoot, entry.book, entry.surahNumber, entry.ayahNumber)
      file.parentFile?.mkdirs()
      val payload = TafsirJsonCodec.encodeObject(
        linkedMapOf(
          "schemaVersion" to VERIFIED_CACHE_SCHEMA_VERSION,
          "surahNumber" to entry.surahNumber,
          "ayahNumber" to entry.ayahNumber,
          "editionId" to entry.book.editionId,
          "provider" to entry.providerName,
          "attributionAr" to entry.attributionAr,
          "attributionEn" to entry.attributionEn,
          "text" to entry.text.trim(),
        )
      )
      file.writeText(payload, Charsets.UTF_8)
    }
  }

  fun parseAndValidateVerifiedCacheRecord(
    json: String,
    expectedBook: TafsirBook,
    expectedSurah: Int,
    expectedAyah: Int,
  ): VerifiedTafsirEntry? {
    val obj = TafsirJsonCodec.parseObject(json) ?: return null
    if (obj.intField("schemaVersion") != VERIFIED_CACHE_SCHEMA_VERSION) return null
    if (obj.intField("surahNumber") != expectedSurah) return null
    if (obj.intField("ayahNumber") != expectedAyah) return null
    if (obj.stringField("editionId")?.trim() != expectedBook.editionId) return null

    val provider = obj.stringField("provider")?.trim().orEmpty()
    if (provider !in VERIFIED_PROVIDERS) return null

    val text = obj.stringField("text")?.trim().orEmpty()
    if (text.isBlank() || BundledTafsirStore.isLegacyGeneratedTafsirText(text)) return null

    val attributionAr = obj.stringField("attributionAr")?.trim().orEmpty().ifBlank { expectedBook.attributionAr }
    val attributionEn = obj.stringField("attributionEn")?.trim().orEmpty().ifBlank { expectedBook.attributionEn }

    return VerifiedTafsirEntry(
      surahNumber = expectedSurah,
      ayahNumber = expectedAyah,
      book = expectedBook,
      text = text,
      origin = TafsirOrigin.VERIFIED_DISK_CACHE,
      providerName = provider,
      attributionAr = attributionAr,
      attributionEn = attributionEn,
    )
  }

  /**
   * Parses and strictly validates an AlQuran Cloud `/v1/ayah/{surah}:{ayah}/{editionId}` payload.
   * Rejects any response whose HTTP/JSON status is not 200, or whose returned `surah.number`,
   * `numberInSurah`, or `edition.identifier` does not exactly match the requested coordinates.
   */
  fun parseAndValidateAlQuranCloudResponse(
    json: String,
    expectedBook: TafsirBook,
    expectedSurah: Int,
    expectedAyah: Int,
  ): VerifiedTafsirEntry? {
    if (!BundledTafsirStore.isValidSurahAyah(expectedSurah, expectedAyah)) return null
    val root = TafsirJsonCodec.parseObject(json) ?: return null
    if (root.intField("code") != 200) return null

    val data = root.objectField("data") ?: return null
    val returnedSurah = data.objectField("surah")?.intField("number") ?: return null
    val returnedAyah = data.intField("numberInSurah") ?: return null
    val returnedEdition = data.objectField("edition")?.stringField("identifier")?.trim() ?: return null

    if (returnedSurah != expectedSurah) return null
    if (returnedAyah != expectedAyah) return null
    if (returnedEdition != expectedBook.editionId) return null

    val text = data.stringField("text")?.trim().orEmpty()
    if (text.isBlank() || BundledTafsirStore.isLegacyGeneratedTafsirText(text)) return null

    return VerifiedTafsirEntry(
      surahNumber = expectedSurah,
      ayahNumber = expectedAyah,
      book = expectedBook,
      text = text,
      origin = TafsirOrigin.VERIFIED_ONLINE_API,
      providerName = PROVIDER_ALQURAN_CLOUD,
      attributionAr = expectedBook.attributionAr,
      attributionEn = expectedBook.attributionEn,
    )
  }

  /**
   * Parses and strictly validates a `spa5k/tafsir_api` JSON payload for a single Ayah.
   * Cleans any simple HTML tags if present and rejects blank, malformed, or mismatched responses
   * without ever inventing or substituting text.
   */
  fun parseAndValidateSpa5kResponse(
    rawJson: String,
    expectedBook: TafsirBook,
    expectedSurah: Int,
    expectedAyah: Int,
  ): VerifiedTafsirEntry? {
    if (!BundledTafsirStore.isValidSurahAyah(expectedSurah, expectedAyah)) return null
    val root = TafsirJsonCodec.parseObject(rawJson) ?: return null

    val returnedSurah = root.intField("surah")
    if (returnedSurah != null && returnedSurah != expectedSurah) return null
    val returnedAyah = root.intField("ayah")
    if (returnedAyah != null && returnedAyah != expectedAyah) return null

    val rawText = root.stringField("text")?.trim().orEmpty()
    if (rawText.isBlank()) return null

    val cleanedText = cleanSimpleHtml(rawText)
    if (cleanedText.isBlank() || BundledTafsirStore.isLegacyGeneratedTafsirText(cleanedText)) return null

    return VerifiedTafsirEntry(
      surahNumber = expectedSurah,
      ayahNumber = expectedAyah,
      book = expectedBook,
      text = cleanedText,
      origin = TafsirOrigin.VERIFIED_ONLINE_API,
      providerName = PROVIDER_SPA5K_TAFSIR,
      attributionAr = expectedBook.attributionAr,
      attributionEn = expectedBook.attributionEn,
    )
  }

  private fun cleanSimpleHtml(raw: String): String {
    val withBreaks = HTML_BREAK_REGEX.replace(raw, "\n")
    val withoutTags = HTML_TAG_REGEX.replace(withBreaks, "")
    val decoded = withoutTags
      .replace("&nbsp;", " ")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .replace("&apos;", "'")
    return EXCESS_NEWLINES_REGEX.replace(
      decoded.lines().joinToString("\n") { it.trim() },
      "\n\n",
    ).trim()
  }

  suspend fun fetchTafsir(
    context: Context,
    surahNumber: Int,
    ayahNumber: Int,
    book: TafsirBook = TafsirBook.MUYASSAR,
    allowNetwork: Boolean = true,
  ): TafsirLoadResult = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    resolveTafsir(
      filesRoot = appCtx.filesDir,
      surahNumber = surahNumber,
      ayahNumber = ayahNumber,
      book = book,
      allowNetwork = allowNetwork,
      isOnline = { isNetworkConnected(appCtx) },
      localBundleLookup = { requestedBook, s, a ->
        BundledTafsirStore.getVerifiedTafsir(appCtx, requestedBook, s, a)
      },
      networkFetch = { requestedBook, s, a ->
        fetchFromProviderRaw(requestedBook, s, a)
      },
    )
  }

  /**
   * Core resolution pipeline (pure Kotlin, deterministic, fully unit-testable):
   * 1. Purge legacy unverified `tafsir_cache/` directory.
   * 2. Validate requested Surah/Ayah coordinates.
   * 3. Check verified local bundle (if packaged).
   * 4. Check schema-validated verified v2 disk cache.
   * 5. If offline or network disallowed -> return [TafsirLoadResult.OfflineUnavailable].
   * 6. Fetch from the book's verified provider (`AlQuran Cloud` or `spa5k/tafsir_api`),
   *    strictly verify response, cache verbatim in `tafsir_cache_v2`, and return.
   */
  fun resolveTafsir(
    filesRoot: File,
    surahNumber: Int,
    ayahNumber: Int,
    book: TafsirBook = TafsirBook.MUYASSAR,
    allowNetwork: Boolean = true,
    isOnline: () -> Boolean = { true },
    localBundleLookup: (TafsirBook, Int, Int) -> OfflineTafsirEntry? = { _, _, _ -> null },
    networkFetch: (TafsirBook, Int, Int) -> RawTafsirHttpResponse = { requestedBook, s, a ->
      fetchFromProviderRaw(requestedBook, s, a)
    },
  ): TafsirLoadResult {
    purgeLegacyUnverifiedCache(filesRoot)

    if (!BundledTafsirStore.isValidSurahAyah(surahNumber, ayahNumber)) {
      return TafsirLoadResult.NetworkError(
        book = book,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        reason = TafsirErrorReason.INVALID_OR_MISMATCHED_RESPONSE,
      )
    }

    val bundled = localBundleLookup(book, surahNumber, ayahNumber)
    if (
      bundled != null &&
      bundled.surahNumber == surahNumber &&
      bundled.ayahNumber == ayahNumber &&
      bundled.book == book &&
      bundled.tafsirText.isNotBlank() &&
      !BundledTafsirStore.isLegacyGeneratedTafsirText(bundled.tafsirText)
    ) {
      return TafsirLoadResult.Success(
        VerifiedTafsirEntry(
          surahNumber = bundled.surahNumber,
          ayahNumber = bundled.ayahNumber,
          book = bundled.book,
          text = bundled.tafsirText.trim(),
          origin = TafsirOrigin.VERIFIED_LOCAL_BUNDLE,
          providerName = bundled.providerName,
          attributionAr = bundled.attributionAr,
          attributionEn = bundled.attributionEn,
        )
      )
    }

    val cached = readVerifiedCache(filesRoot, book, surahNumber, ayahNumber)
    if (cached != null) {
      return TafsirLoadResult.Success(cached)
    }

    if (!allowNetwork || !isOnline()) {
      return TafsirLoadResult.OfflineUnavailable(
        book = book,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
      )
    }

    val rawResponse = networkFetch(book, surahNumber, ayahNumber)
    if (rawResponse.networkException != null) {
      return TafsirLoadResult.NetworkError(
        book = book,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        reason = TafsirErrorReason.NETWORK_FAILURE,
      )
    }
    if (rawResponse.httpCode !in 200..299 || rawResponse.body.isNullOrBlank()) {
      return TafsirLoadResult.NetworkError(
        book = book,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        reason = TafsirErrorReason.HTTP_ERROR,
      )
    }

    val validated = when (book.providerId) {
      PROVIDER_SPA5K_TAFSIR -> parseAndValidateSpa5kResponse(
        rawJson = rawResponse.body,
        expectedBook = book,
        expectedSurah = surahNumber,
        expectedAyah = ayahNumber,
      )
      else -> parseAndValidateAlQuranCloudResponse(
        json = rawResponse.body,
        expectedBook = book,
        expectedSurah = surahNumber,
        expectedAyah = ayahNumber,
      )
    } ?: return TafsirLoadResult.NetworkError(
      book = book,
      surahNumber = surahNumber,
      ayahNumber = ayahNumber,
      reason = TafsirErrorReason.INVALID_OR_MISMATCHED_RESPONSE,
    )

    writeVerifiedCache(filesRoot, validated)
    return TafsirLoadResult.Success(validated)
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

  private fun fetchFromProviderRaw(
    book: TafsirBook,
    surahNumber: Int,
    ayahNumber: Int,
  ): RawTafsirHttpResponse = when (book.providerId) {
    PROVIDER_SPA5K_TAFSIR -> fetchFromSpa5kHttp(surahNumber, ayahNumber, book.editionId)
    else -> fetchFromAlQuranCloudRaw(surahNumber, ayahNumber, book.editionId)
  }

  /**
   * Fetches raw JSON for a single Ayah from `spa5k/tafsir_api` via jsDelivr CDN.
   */
  fun fetchFromSpa5kRaw(
    surahNumber: Int,
    ayahNumber: Int,
    editionId: String,
  ): String {
    val resp = fetchFromSpa5kHttp(surahNumber, ayahNumber, editionId)
    return if (resp.networkException == null && resp.httpCode in 200..299) {
      resp.body.orEmpty()
    } else {
      ""
    }
  }

  private fun fetchFromSpa5kHttp(
    surahNumber: Int,
    ayahNumber: Int,
    editionId: String,
  ): RawTafsirHttpResponse {
    val url = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$editionId/$surahNumber/$ayahNumber.json"
    return try {
      val req = Request.Builder()
        .url(url)
        .header("Accept", "application/json")
        .header("User-Agent", "TahaAndroid/3.5")
        .build()
      client.newCall(req).execute().use { resp ->
        RawTafsirHttpResponse(
          httpCode = resp.code,
          body = resp.body?.string(),
        )
      }
    } catch (t: Throwable) {
      RawTafsirHttpResponse(
        httpCode = 0,
        body = null,
        networkException = t,
      )
    }
  }

  private fun fetchFromAlQuranCloudRaw(
    surahNumber: Int,
    ayahNumber: Int,
    editionId: String,
  ): RawTafsirHttpResponse {
    val url = "https://api.alquran.cloud/v1/ayah/$surahNumber:$ayahNumber/$editionId"
    return try {
      val req = Request.Builder()
        .url(url)
        .header("Accept", "application/json")
        .header("User-Agent", "TahaAndroid/3.0")
        .build()
      client.newCall(req).execute().use { resp ->
        RawTafsirHttpResponse(
          httpCode = resp.code,
          body = resp.body?.string(),
        )
      }
    } catch (t: Throwable) {
      RawTafsirHttpResponse(
        httpCode = 0,
        body = null,
        networkException = t,
      )
    }
  }
}
