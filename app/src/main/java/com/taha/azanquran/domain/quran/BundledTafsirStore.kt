package com.taha.azanquran.domain.quran

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

data class OfflineTafsirEntry(
  val surahNumber: Int,
  val ayahNumber: Int,
  val book: TafsirBook,
  val sourceTitleAr: String,
  val sourceTitleEn: String,
  val providerName: String,
  val license: String,
  val attributionAr: String,
  val attributionEn: String,
  val tafsirText: String,
)

data class VerifiedLocalTafsirBundle(
  val schemaVersion: Int,
  val book: TafsirBook,
  val sourceTitleAr: String,
  val sourceTitleEn: String,
  val providerName: String,
  val license: String,
  val attributionAr: String,
  val attributionEn: String,
  val entries: Map<String, OfflineTafsirEntry>,
)

/**
 * Verified local Tafsir bundle reader.
 *
 * All previously hardcoded paraphrased strings and keyword-generated explanations have been
 * permanently removed. This store ONLY returns Tafsir text when an explicitly verified,
 * source-attributed, schema-validated local bundle file is packaged in `assets/` and the
 * requested Surah, Ayah, and Edition match strictly.
 */
object BundledTafsirStore {

  const val VERIFIED_BUNDLE_SCHEMA_VERSION = 1

  private val loadedAssetBundles = ConcurrentHashMap<String, VerifiedLocalTafsirBundle?>()
  private val assetLoadAttempted = ConcurrentHashMap<String, Boolean>()

  /**
   * Detects legacy keyword-generated fallback strings from older app versions so they can
   * never be accepted from any cache or bundle and misattributed to a scholarly Tafsir.
   */
  private val legacyGeneratedSignatures = listOf(
    "توجيه رباني لأهل الإيمان بالثبات على طاعة الله والعمل الصالح، وبيان جزاء المؤمنين الصادقين.",
    "بيان فضل إقامة الصلاة وذكر الله وتسبيحه وتنزيهه عما لا يليق بجلاله.",
    "بشارة للمتقين بما أعده الله لهم من جنات النعيم والرضوان جزاء إحسانهم.",
    "تحذير من عاقبة الكفر والظلم والإعراض عن هدي الله، وتذكير بمآل المكذبين.",
    "تذكير بآيات الله الكونية الدالة على وحدانيته وعظيم قدرته وحكمته في الخلق والتدبير.",
    "عرض لجانب من قصص الأنبياء عليهم السلام لتثبيت فؤاد المؤمنين واستخلاص العبر في الصبر والدعوة.",
    "وصية بتقوى الله في السر والعلن ومراقبته تعالى والالتزام بأوامره واجتناب نواهيه.",
    "إبراز لسعة رحمة الله ومغفرته للتائبين المنيبين إليه.",
    "تذكير بأهوال يوم القيامة والبعث والحساب، حيث يوفّى كل إنسان جزاء ما قدم.",
    "بيان لهداية الله وإرشاده للعباد إلى الحق والاستقامة وفق مقاصد هذه السورة الكريمة.",
  )

  fun isLegacyGeneratedTafsirText(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return true
    if (legacyGeneratedSignatures.any { trimmed.contains(it) }) return true
    val generatedPrefix = Regex("^الآية \\(\\d+\\) من .+?: ")
    return generatedPrefix.containsMatchIn(trimmed)
  }

  fun isValidSurahAyah(surahNumber: Int, ayahNumber: Int): Boolean {
    val meta = QuranCatalog.surahByNumber(surahNumber) ?: return false
    return ayahNumber in 1..meta.ayahCount
  }

  fun verifiedAssetFileName(book: TafsirBook): String =
    "tafsir_verified_${book.editionId.replace('.', '_')}.json"

  /**
   * Returns a verified offline Tafsir entry ONLY if a schema-validated, provenance-verified
   * local asset bundle exists for [book] and contains an exact match for [surahNumber]:[ayahNumber].
   * Returns `null` when no verified local bundle is packaged or the Ayah is absent.
   */
  fun getVerifiedTafsir(
    context: Context,
    book: TafsirBook,
    surahNumber: Int,
    ayahNumber: Int,
  ): OfflineTafsirEntry? {
    if (!isValidSurahAyah(surahNumber, ayahNumber)) return null
    val bundle = loadVerifiedAssetBundle(context, book) ?: return null
    return getVerifiedTafsirFromBundle(bundle, book, surahNumber, ayahNumber)
  }

  fun getVerifiedTafsirFromBundle(
    bundle: VerifiedLocalTafsirBundle?,
    book: TafsirBook,
    surahNumber: Int,
    ayahNumber: Int,
  ): OfflineTafsirEntry? {
    if (bundle == null) return null
    if (bundle.book != book) return null
    if (!isValidSurahAyah(surahNumber, ayahNumber)) return null
    val entry = bundle.entries["${surahNumber}_$ayahNumber"] ?: return null
    if (entry.surahNumber != surahNumber || entry.ayahNumber != ayahNumber || entry.book != book) {
      return null
    }
    if (entry.tafsirText.isBlank() || isLegacyGeneratedTafsirText(entry.tafsirText)) {
      return null
    }
    return entry
  }

  /**
   * Parses and validates a local JSON Tafsir bundle.
   * Rejects the entire bundle if metadata is incomplete, `verified != true`, `schemaVersion != 1`,
   * or `editionId` does not match [expectedBook]. Individual entries with mismatched Surah/Ayah
   * numbers, out-of-range coordinates, blank text, or legacy generated signatures are rejected.
   */
  fun parseVerifiedBundle(
    json: String,
    expectedBook: TafsirBook,
  ): VerifiedLocalTafsirBundle? {
    val root = TafsirJsonCodec.parseObject(json) ?: return null
    if (root.intField("schemaVersion") != VERIFIED_BUNDLE_SCHEMA_VERSION) return null
    if (root.booleanField("verified") != true) return null
    val editionId = root.stringField("editionId")?.trim() ?: return null
    if (editionId != expectedBook.editionId) return null

    val sourceTitleAr = root.stringField("sourceTitleAr")?.trim().orEmpty()
    val sourceTitleEn = root.stringField("sourceTitleEn")?.trim().orEmpty()
    val providerName = root.stringField("provider")?.trim().orEmpty()
    val license = root.stringField("license")?.trim().orEmpty()
    val attributionAr = root.stringField("attributionAr")?.trim().orEmpty().ifBlank { expectedBook.attributionAr }
    val attributionEn = root.stringField("attributionEn")?.trim().orEmpty().ifBlank { expectedBook.attributionEn }

    if (sourceTitleAr.isBlank() || sourceTitleEn.isBlank() || providerName.isBlank() || license.isBlank()) {
      return null
    }

    val rawEntries = root.listField("entries") ?: return null
    val validated = LinkedHashMap<String, OfflineTafsirEntry>()
    for (item in rawEntries) {
      @Suppress("UNCHECKED_CAST")
      val obj = item as? Map<String, Any?> ?: continue
      val surah = obj.intField("surah") ?: continue
      val ayah = obj.intField("ayah") ?: continue
      val entryEdition = obj.stringField("editionId")?.trim()
      if (entryEdition != null && entryEdition != expectedBook.editionId) continue
      if (!isValidSurahAyah(surah, ayah)) continue
      val text = obj.stringField("text")?.trim().orEmpty()
      if (text.isBlank() || isLegacyGeneratedTafsirText(text)) continue

      validated["${surah}_$ayah"] = OfflineTafsirEntry(
        surahNumber = surah,
        ayahNumber = ayah,
        book = expectedBook,
        sourceTitleAr = sourceTitleAr,
        sourceTitleEn = sourceTitleEn,
        providerName = providerName,
        license = license,
        attributionAr = attributionAr,
        attributionEn = attributionEn,
        tafsirText = text,
      )
    }

    if (validated.isEmpty()) return null
    return VerifiedLocalTafsirBundle(
      schemaVersion = VERIFIED_BUNDLE_SCHEMA_VERSION,
      book = expectedBook,
      sourceTitleAr = sourceTitleAr,
      sourceTitleEn = sourceTitleEn,
      providerName = providerName,
      license = license,
      attributionAr = attributionAr,
      attributionEn = attributionEn,
      entries = validated,
    )
  }

  private fun loadVerifiedAssetBundle(
    context: Context,
    book: TafsirBook,
  ): VerifiedLocalTafsirBundle? {
    val fileName = verifiedAssetFileName(book)
    if (assetLoadAttempted[fileName] == true) {
      return loadedAssetBundles[fileName]
    }
    val parsed = runCatching {
      context.applicationContext.assets.open(fileName).bufferedReader(Charsets.UTF_8).use {
        it.readText()
      }
    }.getOrNull()?.let { raw ->
      parseVerifiedBundle(raw, book)
    }
    assetLoadAttempted[fileName] = true
    if (parsed != null) {
      loadedAssetBundles[fileName] = parsed
    }
    return parsed
  }

  internal fun clearAssetCacheForTesting() {
    loadedAssetBundles.clear()
    assetLoadAttempted.clear()
  }
}
