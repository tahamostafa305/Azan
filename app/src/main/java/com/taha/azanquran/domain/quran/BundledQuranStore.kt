package com.taha.azanquran.domain.quran

import android.content.Context
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.MushafPageData
import com.taha.azanquran.domain.model.MushafSurahSection
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSurahContent
import com.taha.azanquran.domain.model.QuranSurahMeta
import java.io.File

/**
 * Offline bundled Quran store backed by verbatim Uthmani text from the Tanzil Project.
 *
 * Source: Tanzil Project — Quran Text (Uthmani, Version 1.1)
 * Copyright (C) 2007-2026 Tanzil Project
 * License: Creative Commons Attribution 3.0 (CC BY 3.0)
 * Source URL: https://tanzil.net
 *
 * Text integrity policy:
 * - Every Ayah in `assets/quran_uthmani.json` is transferred verbatim character-for-character
 *   from the official Tanzil XML download (`tanzil_quran_uthmani_full.xml`), with zero text
 *   mutation, normalization, or regex stripping at load time.
 * - Basmalah display policy is explicit and centralized in [shouldDisplayOpeningBasmalah]:
 *   1) Al-Fatihah (Surah 1): Ayah 1 IS the Basmalah; do NOT display a separate opening header.
 *   2) At-Tawbah (Surah 9): No opening Basmalah.
 *   3) Surahs 2..114 except 9: Ayah 1 in Tanzil XML contains no prepended Basmalah; UI displays
 *      [CANONICAL_BASMALAH_UTHMANI] once as the Surah opening header.
 *   4) An-Naml (Surah 27): Displays the opening Basmalah header AND preserves the internal
 *      Basmalah inside Ayah 27:30 verbatim.
 */
object BundledQuranStore {
  const val TOTAL_MUSHAF_PAGES = 604
  const val TOTAL_SURAHS = 114
  const val TOTAL_JUZ = 30
  const val TOTAL_AYAHS = 6236

  const val QURAN_SOURCE_NAME = "Tanzil Project"
  const val QURAN_SOURCE_EDITION = "Uthmani (v1.1)"
  const val QURAN_SOURCE_URL = "https://tanzil.net"
  const val QURAN_SOURCE_LICENSE = "Creative Commons Attribution 3.0 (CC BY 3.0)"
  const val QURAN_SOURCE_COPYRIGHT = "Copyright (C) 2007-2026 Tanzil Project"

  /**
   * Canonical Uthmani Basmalah string identical character-for-character to Tanzil Uthmani v1.1 (1:1).
   */
  const val CANONICAL_BASMALAH_UTHMANI = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

  private const val ASSET_FILENAME = "quran_uthmani.json"

  /**
   * Explicit Basmalah display rule for Mushaf & Surah list headers.
   * Returns true ONLY for Surahs 2..114 excluding Surah 9 (At-Tawbah).
   * Surah 1 (Al-Fatihah) already includes the Basmalah as Ayah 1.
   */
  fun shouldDisplayOpeningBasmalah(surahNumber: Int): Boolean =
    surahNumber in 2..TOTAL_SURAHS && surahNumber != 9

  private data class RawAyahRecord(
    val surahNumber: Int,
    val globalNumber: Int,
    val numberInSurah: Int,
    val arabicText: String,
    val juz: Int,
    val page: Int,
    val hizbQuarter: Int,
  )

  private data class ParsedQuranIndex(
    val surahMetaMap: Map<Int, QuranSurahMeta>,
    val surahAyahsMap: Map<Int, List<RawAyahRecord>>,
    val pageAyahsMap: Map<Int, List<RawAyahRecord>>,
    val surahStartPageMap: Map<Int, Int>,
  )

  @Volatile
  private var cachedIndex: ParsedQuranIndex? = null

  internal fun clearCacheForTesting() {
    synchronized(this) {
      cachedIndex = null
    }
  }

  private fun readAssetJson(context: Context?): String? {
    if (context != null) {
      runCatching {
        context.assets.open(ASSET_FILENAME).bufferedReader(Charsets.UTF_8).use { return it.readText() }
      }
    }
    val cl = BundledQuranStore::class.java.classLoader
    if (cl != null) {
      runCatching {
        cl.getResourceAsStream(ASSET_FILENAME)?.bufferedReader(Charsets.UTF_8)?.use { return it.readText() }
      }
    }
    val candidatePaths = listOf(
      "app/src/main/assets/$ASSET_FILENAME",
      "src/main/assets/$ASSET_FILENAME",
      "../app/src/main/assets/$ASSET_FILENAME",
    )
    for (path in candidatePaths) {
      val file = File(path)
      if (file.exists() && file.isFile) {
        return file.readText(Charsets.UTF_8)
      }
    }
    return null
  }

  private fun ensureLoaded(context: Context?): ParsedQuranIndex? {
    cachedIndex?.let { return it }
    synchronized(this) {
      cachedIndex?.let { return it }
      val rawJson = readAssetJson(context) ?: return null
      val rootArray = TafsirJsonCodec.parseArray(rawJson) ?: return null

      val surahMetaMap = LinkedHashMap<Int, QuranSurahMeta>(TOTAL_SURAHS)
      val surahAyahsMap = LinkedHashMap<Int, List<RawAyahRecord>>(TOTAL_SURAHS)
      val pageAyahsMap = HashMap<Int, MutableList<RawAyahRecord>>(TOTAL_MUSHAF_PAGES)
      val surahStartPageMap = HashMap<Int, Int>(TOTAL_SURAHS)

      for (item in rootArray) {
        @Suppress("UNCHECKED_CAST")
        val surahObj = item as? Map<String, Any?> ?: continue
        val surahNum = surahObj.intField("n") ?: continue
        val ayahsList = surahObj.listField("a") ?: continue
        val catalogMeta = QuranCatalog.surahByNumber(surahNum)
        val meta = catalogMeta ?: QuranSurahMeta(
          number = surahNum,
          arabicName = surahObj.stringField("ar").orEmpty(),
          englishName = surahObj.stringField("en").orEmpty(),
          englishTranslation = surahObj.stringField("tr").orEmpty(),
          revelationType = surahObj.stringField("rev") ?: "Meccan",
          ayahCount = ayahsList.size,
        )
        surahMetaMap[surahNum] = meta

        val surahRecords = ArrayList<RawAyahRecord>(ayahsList.size)
        for (rawTuple in ayahsList) {
          @Suppress("UNCHECKED_CAST")
          val tuple = rawTuple as? List<Any?> ?: continue
          if (tuple.size < 5) continue
          val globalNum = (tuple[0] as? Number)?.toInt() ?: continue
          val numInSurah = (tuple[1] as? Number)?.toInt() ?: continue
          // Verbatim Uthmani text from Tanzil XML — never strip, mutate, or normalize.
          val verbatimArabic = tuple[2] as? String ?: continue
          val juz = ((tuple[3] as? Number)?.toInt() ?: 1).coerceIn(1, TOTAL_JUZ)
          val page = ((tuple[4] as? Number)?.toInt() ?: 1).coerceIn(1, TOTAL_MUSHAF_PAGES)
          val hizbQuarter = ((tuple.getOrNull(5) as? Number)?.toInt() ?: 1).coerceIn(1, 240)

          val record = RawAyahRecord(
            surahNumber = surahNum,
            globalNumber = globalNum,
            numberInSurah = numInSurah,
            arabicText = verbatimArabic,
            juz = juz,
            page = page,
            hizbQuarter = hizbQuarter,
          )
          surahRecords.add(record)
          pageAyahsMap.getOrPut(page) { ArrayList() }.add(record)
          if (numInSurah == 1) {
            surahStartPageMap[surahNum] = page
          }
        }
        surahAyahsMap[surahNum] = surahRecords
      }

      val index = ParsedQuranIndex(
        surahMetaMap = surahMetaMap,
        surahAyahsMap = surahAyahsMap,
        pageAyahsMap = pageAyahsMap,
        surahStartPageMap = surahStartPageMap,
      )
      cachedIndex = index
      return index
    }
  }

  fun getAllSurahs(context: Context? = null): List<QuranSurahMeta> {
    val index = ensureLoaded(context)
    return index?.surahMetaMap?.values?.toList() ?: QuranCatalog.allSurahsMeta
  }

  fun getSurah(
    surahNumber: Int,
    reciter: QuranReciter = QuranReciter.ALAFASY,
    language: AppLanguage = AppLanguage.EN,
    context: Context? = null,
  ): QuranSurahContent? {
    val index = ensureLoaded(context) ?: return QuranFallbackData.offlineFallbackSurah(surahNumber, reciter)
    val meta = index.surahMetaMap[surahNumber] ?: QuranCatalog.surahByNumber(surahNumber) ?: return null
    val records = index.surahAyahsMap[surahNumber] ?: return QuranFallbackData.offlineFallbackSurah(surahNumber, reciter)
    val fallbackTranslations = QuranFallbackData.offlineFallbackSurah(surahNumber, reciter)
      ?.ayahs
      ?.associate { it.numberInSurah to it.translationText }
      .orEmpty()

    val ayahs = records.map { rec ->
      QuranAyah(
        globalNumber = rec.globalNumber,
        numberInSurah = rec.numberInSurah,
        arabicText = rec.arabicText,
        translationText = fallbackTranslations[rec.numberInSurah].orEmpty(),
        audioUrl = QuranFallbackData.audioUrlFor(rec.globalNumber, reciter),
        juz = rec.juz,
        page = rec.page,
        hizbQuarter = rec.hizbQuarter,
      )
    }
    return QuranSurahContent(
      meta = meta,
      ayahs = ayahs,
      reciter = reciter,
      translationEdition = QuranFallbackData.translationEditionFor(language),
      isOfflineCached = true,
    )
  }

  fun getMushafPage(
    pageNumber: Int,
    reciter: QuranReciter = QuranReciter.ALAFASY,
    context: Context? = null,
  ): MushafPageData? {
    val clampedPage = pageNumber.coerceIn(1, TOTAL_MUSHAF_PAGES)
    val index = ensureLoaded(context) ?: return null
    val records = index.pageAyahsMap[clampedPage] ?: return null
    if (records.isEmpty()) return null

    val groupedBySurah = LinkedHashMap<Int, MutableList<RawAyahRecord>>()
    for (rec in records) {
      groupedBySurah.getOrPut(rec.surahNumber) { ArrayList() }.add(rec)
    }

    val sections = groupedBySurah.entries.mapNotNull { (surahNum, list) ->
      val meta = index.surahMetaMap[surahNum] ?: QuranCatalog.surahByNumber(surahNum) ?: return@mapNotNull null
      val ayahs = list.map { rec ->
        QuranAyah(
          globalNumber = rec.globalNumber,
          numberInSurah = rec.numberInSurah,
          arabicText = rec.arabicText,
          translationText = "",
          audioUrl = QuranFallbackData.audioUrlFor(rec.globalNumber, reciter),
          juz = rec.juz,
          page = rec.page,
          hizbQuarter = rec.hizbQuarter,
        )
      }
      MushafSurahSection(
        meta = meta,
        ayahs = ayahs,
        startsOnThisPage = ayahs.firstOrNull()?.numberInSurah == 1,
      )
    }
    if (sections.isEmpty()) return null

    val first = records.first()
    return MushafPageData(
      pageNumber = clampedPage,
      juzNumber = first.juz,
      hizbQuarter = first.hizbQuarter,
      primarySurah = sections.first().meta,
      sections = sections,
    )
  }

  fun getStartingPageForSurah(surahNumber: Int, context: Context? = null): Int {
    val index = ensureLoaded(context)
    return index?.surahStartPageMap?.get(surahNumber)
      ?: QuranCatalog.juzIndex.firstOrNull { it.startSurah == surahNumber }?.startPage
      ?: 1
  }

  fun getPageForAyah(surahNumber: Int, ayahNumber: Int, context: Context? = null): Int {
    val index = ensureLoaded(context)
    val record = index?.surahAyahsMap?.get(surahNumber)?.firstOrNull { it.numberInSurah == ayahNumber }
    return record?.page ?: getStartingPageForSurah(surahNumber, context)
  }

  fun getSurahAtPage(pageNumber: Int, context: Context? = null): QuranSurahMeta? {
    val page = getMushafPage(pageNumber, context = context)
    return page?.primarySurah
  }

  data class BundledAyahIndexRecord(
    val globalNumber: Int,
    val surahNumber: Int,
    val numberInSurah: Int,
    val juz: Int,
    val page: Int,
    val surahArabicName: String,
    val surahEnglishName: String,
    val arabicText: String,
  )

  fun getAllAyahIndexRecords(context: Context? = null): List<BundledAyahIndexRecord> {
    val index = ensureLoaded(context) ?: return emptyList()
    val result = ArrayList<BundledAyahIndexRecord>(TOTAL_AYAHS)
    for (surahNum in 1..TOTAL_SURAHS) {
      val meta = index.surahMetaMap[surahNum] ?: QuranCatalog.surahByNumber(surahNum) ?: continue
      val records = index.surahAyahsMap[surahNum] ?: continue
      for (rec in records) {
        result.add(
          BundledAyahIndexRecord(
            globalNumber = rec.globalNumber,
            surahNumber = rec.surahNumber,
            numberInSurah = rec.numberInSurah,
            juz = rec.juz,
            page = rec.page,
            surahArabicName = meta.arabicName,
            surahEnglishName = meta.englishName,
            arabicText = rec.arabicText,
          )
        )
      }
    }
    return result
  }
}
