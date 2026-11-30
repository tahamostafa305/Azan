package com.taha.azanquran.data.local

import android.content.Context
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.DownloadedSurahAudioInfo
import com.taha.azanquran.domain.model.KhatmahPlanState
import com.taha.azanquran.domain.model.MushafPageData
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSearchResponse
import com.taha.azanquran.domain.model.QuranSurahContent
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.model.QuranTranslationEdition
import com.taha.azanquran.domain.model.QuranWordSearchHit
import com.taha.azanquran.domain.quran.ArabicSearchNormalizer
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranFallbackData
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

class QuranRepository(
  private val dao: QuranDao,
  private val context: Context? = null,
  private val hifzDao: HifzProgressDao? = null,
) {

  companion object {
    const val VERIFIED_QURAN_TEXT_VERSION = 2
    private const val INTEGRITY_PREFS_NAME = "quran_text_integrity_prefs"
    private const val KEY_TEXT_VERSION = "verified_uthmani_text_version"
  }

  private val searchIndexMutex = Mutex()
  private val migrationMutex = Mutex()
  @Volatile
  private var searchIndexVerified = false
  @Volatile
  private var textMigrationChecked = false

  /**
   * One-time migration on app upgrade that purges legacy Room caches of unverified Quran text
   * (`quran_ayahs` and `quran_search_index`) so old corrupted Arabic text can never resurface
   * offline. Never modifies user bookmarks, reading progress, Khatmah plans, or audio downloads.
   */
  suspend fun ensureVerifiedQuranTextMigrated(forcePurgeForTesting: Boolean = false): Boolean =
    withContext(Dispatchers.IO) {
      if (!forcePurgeForTesting && textMigrationChecked) return@withContext false
      migrationMutex.withLock {
        if (!forcePurgeForTesting && textMigrationChecked) return@withLock false
        val prefs = context?.getSharedPreferences(INTEGRITY_PREFS_NAME, Context.MODE_PRIVATE)
        val storedVersion = prefs?.getInt(KEY_TEXT_VERSION, 0) ?: 0
        val needsPurge = forcePurgeForTesting || (prefs != null && storedVersion < VERIFIED_QURAN_TEXT_VERSION)
        if (needsPurge) {
          dao.clearCachedAyahs()
          dao.clearSearchIndex()
          searchIndexVerified = false
          prefs?.edit()?.putInt(KEY_TEXT_VERSION, VERIFIED_QURAN_TEXT_VERSION)?.apply()
        }
        textMigrationChecked = true
        needsPurge
      }
    }

  fun observeSurahs(): Flow<List<QuranSurahMeta>> =
    dao.observeSurahs().map { entities ->
      if (entities.size < QuranCatalog.allSurahsMeta.size) {
        BundledQuranStore.getAllSurahs(context)
      } else {
        entities.map {
          QuranSurahMeta(
            number = it.number,
            arabicName = it.arabicName,
            englishName = it.englishName,
            englishTranslation = it.englishTranslation,
            revelationType = it.revelationType,
            ayahCount = it.ayahCount,
          )
        }
      }
    }.flowOn(Dispatchers.IO)

  // Complete 114-Surah, 30-Juz, 604-page Mushaf is bundled completely offline.
  fun observeCachedSurahCount(): Flow<Int> = flowOf(BundledQuranStore.TOTAL_SURAHS)

  fun observeBookmarks(): Flow<List<QuranBookmark>> =
    dao.observeBookmarks().map { list ->
      list.map {
        QuranBookmark(
          surahNumber = it.surahNumber,
          ayahNumber = it.ayahNumber,
          surahName = it.surahName,
          arabicSnippet = it.arabicSnippet,
          savedAtMillis = it.savedAtMillis,
          pageNumber = it.pageNumber,
        )
      }
    }

  fun observeProgress(): Flow<QuranProgressEntity> =
    dao.observeProgress().map { it ?: QuranProgressEntity() }

  fun observeDownloadedSurahs(reciter: QuranReciter): Flow<List<DownloadedSurahAudioInfo>> =
    dao.observeDownloadedAudioForReciter(reciter.editionId).map { list ->
      list.map {
        DownloadedSurahAudioInfo(
          reciterId = it.reciterId,
          surahNumber = it.surahNumber,
          totalAyahs = it.totalAyahs,
          downloadedAyahs = it.downloadedAyahs,
          totalBytes = it.totalBytes,
          isComplete = it.isComplete,
        )
      }
    }

  fun observeSearchHistory(): Flow<List<String>> =
    dao.observeSearchHistory().map { list -> list.map { it.query } }

  suspend fun saveSearchQuery(rawQuery: String) {
    val clean = rawQuery.trim()
    if (clean.length < 2) return
    dao.insertSearchQuery(
      QuranSearchHistoryEntity(
        query = clean,
        timestamp = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteSearchQuery(query: String) {
    dao.deleteSearchQuery(query)
  }

  suspend fun ensureSearchIndexPopulated(): Int = withContext(Dispatchers.IO) {
    ensureVerifiedQuranTextMigrated()
    if (searchIndexVerified) {
      val count = dao.countSearchIndex()
      if (count > 0) return@withContext count
    }
    searchIndexMutex.withLock {
      val existing = dao.countSearchIndex()
      if (existing >= 6000) {
        searchIndexVerified = true
        return@withLock existing
      }
      val records = BundledQuranStore.getAllAyahIndexRecords(context)
      if (records.isEmpty()) return@withLock 0

      val entities = records.map { rec ->
        QuranSearchAyahEntity(
          globalNumber = rec.globalNumber,
          surahNumber = rec.surahNumber,
          numberInSurah = rec.numberInSurah,
          juz = rec.juz,
          page = rec.page,
          surahArabicName = rec.surahArabicName,
          surahEnglishName = rec.surahEnglishName,
          arabicText = rec.arabicText,
          normalizedText = ArabicSearchNormalizer.buildIndexedText(
            rawArabic = rec.arabicText,
            surahArabicName = rec.surahArabicName,
            surahEnglishName = rec.surahEnglishName,
            surahNumber = rec.surahNumber,
            ayahNumber = rec.numberInSurah,
          ),
        )
      }

      // Chunk inserts cleanly so SQLite variable limits are never exceeded
      entities.chunked(500).forEach { chunk ->
        dao.upsertSearchIndex(chunk)
      }
      searchIndexVerified = true
      entities.size
    }
  }

  suspend fun searchQuranWords(
    rawQuery: String,
    limit: Int = 50,
    surahFilter: Int? = null,
    juzFilter: Int? = null,
  ): List<QuranWordSearchHit> =
    searchQuranWithCount(
      rawQuery = rawQuery,
      surahFilter = surahFilter,
      juzFilter = juzFilter,
      limit = limit,
    ).hits

  suspend fun searchQuranWithCount(
    rawQuery: String,
    surahFilter: Int? = null,
    juzFilter: Int? = null,
    limit: Int = 60,
  ): QuranSearchResponse =
    withContext(Dispatchers.IO) {
      val trimmed = rawQuery.trim()
      val normalized = ArabicSearchNormalizer.normalizeQuery(trimmed)
      val surahArg = surahFilter?.takeIf { it in 1..114 } ?: 0
      val juzArg = juzFilter?.takeIf { it in 1..30 } ?: 0

      if (normalized.length < 2 && !trimmed.contains(':')) {
        return@withContext QuranSearchResponse()
      }

      val indexedCount = ensureSearchIndexPopulated()
      if (indexedCount == 0) return@withContext QuranSearchResponse()

      val ftsQuery = ArabicSearchNormalizer.buildFtsMatchQuery(normalized)
      val ftsMatches = if (ftsQuery.isNotEmpty() && !trimmed.contains(':')) {
        runCatching {
          dao.searchAyahsFts(
            ftsQuery = ftsQuery,
            limit = limit,
            surahFilter = surahArg,
            juzFilter = juzArg,
          )
        }.getOrDefault(emptyList())
      } else {
        emptyList()
      }

      val ftsTotalCount = if (ftsQuery.isNotEmpty() && !trimmed.contains(':')) {
        runCatching {
          dao.countAyahsFts(
            ftsQuery = ftsQuery,
            surahFilter = surahArg,
            juzFilter = juzArg,
          )
        }.getOrDefault(ftsMatches.size)
      } else {
        0
      }

      val substringMatches = if (ftsMatches.size < limit) {
        runCatching {
          dao.searchAyahsSubstring(
            normalizedQuery = normalized,
            limit = limit,
            surahFilter = surahArg,
            juzFilter = juzArg,
          )
        }.getOrDefault(emptyList())
      } else {
        emptyList()
      }

      val subTotalCount = if (ftsTotalCount == 0 || substringMatches.isNotEmpty()) {
        runCatching {
          dao.countAyahsSubstring(
            normalizedQuery = normalized,
            surahFilter = surahArg,
            juzFilter = juzArg,
          )
        }.getOrDefault(substringMatches.size)
      } else {
        0
      }

      val combined = (ftsMatches + substringMatches)
        .distinctBy { it.globalNumber }
        .take(limit)

      val totalCount = maxOf(ftsTotalCount, subTotalCount, combined.size)

      QuranSearchResponse(
        totalOccurrences = totalCount,
        hits = combined.map {
          QuranWordSearchHit(
            globalNumber = it.globalNumber,
            surahNumber = it.surahNumber,
            numberInSurah = it.numberInSurah,
            surahArabicName = it.surahArabicName,
            surahEnglishName = it.surahEnglishName,
            pageNumber = it.page,
            juzNumber = it.juz,
            arabicText = it.arabicText,
          )
        },
      )
    }

  suspend fun syncSurahDirectory(): Result<Unit> {
    val allMeta = BundledQuranStore.getAllSurahs(context)
    dao.upsertSurahs(
      allMeta.map {
        QuranSurahEntity(
          number = it.number,
          arabicName = it.arabicName,
          englishName = it.englishName,
          englishTranslation = it.englishTranslation,
          revelationType = it.revelationType,
          ayahCount = it.ayahCount,
        )
      }
    )
    return Result.success(Unit)
  }

  suspend fun loadSurah(
    surahNumber: Int,
    metaHint: QuranSurahMeta?,
    language: AppLanguage,
    reciter: QuranReciter,
    translationEdition: QuranTranslationEdition? = null,
  ): Result<QuranSurahContent> {
    ensureVerifiedQuranTextMigrated()
    val resolvedMeta = metaHint ?: QuranCatalog.surahByNumber(surahNumber)
    val editionId = translationEdition?.editionId ?: QuranFallbackData.translationEditionFor(language)
    val fileCachedTranslations = readCachedSurahTranslationMap(surahNumber, editionId)

    // Preserve any previously cached translation strings from Room without ever trusting
    // legacy cached Arabic text over the verified bundled Tanzil Uthmani source.
    val roomCachedTranslations = if (fileCachedTranslations.isEmpty()) {
      runCatching {
        dao.getCachedAyahs(surahNumber, editionId, reciter.editionId)
          .filter { it.translationText.isNotBlank() }
          .associate { it.numberInSurah to it.translationText }
      }.getOrDefault(emptyMap())
    } else {
      emptyMap()
    }

    val bundled = BundledQuranStore.getSurah(
      surahNumber = surahNumber,
      reciter = reciter,
      language = language,
      context = context,
    )
    if (bundled != null) {
      val mergedAyahs = if (fileCachedTranslations.isNotEmpty() || roomCachedTranslations.isNotEmpty()) {
        bundled.ayahs.map { ayah ->
          val tr = fileCachedTranslations[ayah.numberInSurah] ?: roomCachedTranslations[ayah.numberInSurah]
          if (tr != null) ayah.copy(translationText = tr) else ayah
        }
      } else {
        bundled.ayahs
      }
      val resolved = bundled.copy(
        meta = resolvedMeta ?: bundled.meta,
        ayahs = mergedAyahs,
        translationEdition = editionId,
      )
      return Result.success(resolved)
    }

    val fallback = QuranFallbackData.offlineFallbackSurah(surahNumber, reciter)
    return if (fallback != null) {
      Result.success(fallback)
    } else {
      Result.failure(IllegalArgumentException("Surah $surahNumber not found in offline store"))
    }
  }

  fun hasCachedTranslation(surahNumber: Int, edition: QuranTranslationEdition): Boolean {
    val file = translationCacheFile(surahNumber, edition.editionId) ?: return false
    return file.exists() && file.length() > 16L
  }

  suspend fun fetchAndCacheSurahTranslation(
    surahNumber: Int,
    edition: QuranTranslationEdition,
  ): Result<Map<Int, String>> = withContext(Dispatchers.IO) {
    val existing = readCachedSurahTranslationMap(surahNumber, edition.editionId)
    if (existing.isNotEmpty()) return@withContext Result.success(existing)

    runCatching {
      val url = URL("https://api.alquran.cloud/v1/surah/$surahNumber/${edition.editionId}")
      val conn = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 15_000
        requestMethod = "GET"
      }
      try {
        val code = conn.responseCode
        require(code in 200..299) { "HTTP $code fetching translation" }
        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val dataObj = JSONObject(body).getJSONObject("data")
        val ayahsArr = dataObj.getJSONArray("ayahs")
        val mapJson = JSONObject()
        val resultMap = LinkedHashMap<Int, String>(ayahsArr.length())
        for (i in 0 until ayahsArr.length()) {
          val item = ayahsArr.getJSONObject(i)
          val numInSurah = item.getInt("numberInSurah")
          val text = item.getString("text")
          resultMap[numInSurah] = text
          mapJson.put(numInSurah.toString(), text)
        }
        translationCacheFile(surahNumber, edition.editionId)?.let { file ->
          file.parentFile?.mkdirs()
          file.writeText(mapJson.toString(), Charsets.UTF_8)
        }
        resultMap.toMap()
      } finally {
        conn.disconnect()
      }
    }
  }

  private fun translationCacheFile(surahNumber: Int, editionId: String): File? {
    val ctx = context ?: return null
    val safeEdition = editionId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    return File(File(ctx.filesDir, "quran_translations/$safeEdition"), "surah_$surahNumber.json")
  }

  private fun readCachedSurahTranslationMap(surahNumber: Int, editionId: String): Map<Int, String> {
    val file = translationCacheFile(surahNumber, editionId) ?: return emptyMap()
    if (!file.exists() || file.length() == 0L) return emptyMap()
    return runCatching {
      val obj = JSONObject(file.readText(Charsets.UTF_8))
      val result = LinkedHashMap<Int, String>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val num = k.toIntOrNull() ?: continue
        result[num] = obj.optString(k, "")
      }
      result.toMap()
    }.getOrDefault(emptyMap())
  }

  fun loadMushafPage(
    pageNumber: Int,
    reciter: QuranReciter = QuranReciter.ALAFASY,
  ): MushafPageData? = BundledQuranStore.getMushafPage(
    pageNumber = pageNumber,
    reciter = reciter,
    context = context,
  )

  fun getPageForAyah(surahNumber: Int, ayahNumber: Int = 1): Int =
    BundledQuranStore.getPageForAyah(surahNumber, ayahNumber, context)

  fun getStartingPageForSurah(surahNumber: Int): Int =
    BundledQuranStore.getStartingPageForSurah(surahNumber, context)

  suspend fun toggleBookmark(
    surahNumber: Int,
    ayahNumber: Int,
    surahName: String,
    arabicText: String,
    pageNumber: Int = getPageForAyah(surahNumber, ayahNumber),
  ): Boolean {
    val key = "${surahNumber}_${ayahNumber}"
    val existing = dao.getBookmark(key)
    return if (existing != null) {
      dao.deleteBookmark(key)
      false
    } else {
      dao.upsertBookmark(
        QuranBookmarkEntity(
          key = key,
          surahNumber = surahNumber,
          ayahNumber = ayahNumber,
          surahName = surahName,
          arabicSnippet = arabicText.take(80),
          pageNumber = pageNumber,
        )
      )
      true
    }
  }

  suspend fun deleteBookmark(surahNumber: Int, ayahNumber: Int) {
    dao.deleteBookmark("${surahNumber}_${ayahNumber}")
  }

  suspend fun updateProgress(
    surahNumber: Int,
    ayahNumber: Int,
    surahName: String,
    pageNumber: Int = getPageForAyah(surahNumber, ayahNumber),
  ) {
    val cur = dao.getProgressOnce() ?: QuranProgressEntity()
    dao.upsertProgress(
      cur.copy(
        lastSurahNumber = surahNumber,
        lastAyahNumber = ayahNumber,
        lastSurahName = surahName,
        lastPageNumber = pageNumber.coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES),
      )
    )
  }

  suspend fun setPreferredReciter(reciter: QuranReciter) {
    val cur = dao.getProgressOnce() ?: QuranProgressEntity()
    dao.upsertProgress(cur.copy(preferredReciterId = reciter.editionId))
  }

  suspend fun adjustArabicFontSize(deltaSp: Float) {
    val cur = dao.getProgressOnce() ?: QuranProgressEntity()
    val next = (cur.arabicFontSizeSp + deltaSp).coerceIn(20f, 38f)
    dao.upsertProgress(cur.copy(arabicFontSizeSp = next))
  }

  fun observeKhatmahPlan(): Flow<KhatmahPlanState> =
    dao.observeKhatmahPlan().map { entity ->
      val todayKey = todayDateKey()
      if (entity == null) {
        KhatmahPlanState(lastReadDateKey = todayKey)
      } else {
        val effectiveTodayRead = if (entity.lastReadDateKey == todayKey) entity.todayPagesRead else 0
        KhatmahPlanState(
          dailyGoalPages = entity.dailyGoalPages.coerceIn(1, 100),
          currentPage = entity.currentPage.coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES),
          highestPageReached = entity.highestPageReached.coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES),
          todayPagesRead = effectiveTodayRead.coerceAtLeast(0),
          lastReadDateKey = todayKey,
          totalKhatmahsCompleted = entity.totalKhatmahsCompleted.coerceAtLeast(0),
        )
      }
    }

  suspend fun setKhatmahDailyGoal(pagesPerDay: Int) {
    val cur = dao.getKhatmahPlanOnce() ?: KhatmahPlanEntity(lastReadDateKey = todayDateKey())
    dao.upsertKhatmahPlan(
      cur.copy(
        dailyGoalPages = pagesPerDay.coerceIn(1, 100),
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun recordKhatmahPageVisit(pageNumber: Int, countAsWirdProgress: Boolean = true) {
    val clamped = pageNumber.coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
    val todayKey = todayDateKey()
    val cur = dao.getKhatmahPlanOnce() ?: KhatmahPlanEntity(lastReadDateKey = todayKey)
    val sameDay = cur.lastReadDateKey == todayKey
    val currentTodayPages = if (sameDay) cur.todayPagesRead else 0
    val advancedForward = clamped > cur.currentPage
    val nextTodayPages = if (countAsWirdProgress && (advancedForward || clamped > cur.highestPageReached)) {
      currentTodayPages + 1
    } else {
      currentTodayPages
    }
    dao.upsertKhatmahPlan(
      cur.copy(
        currentPage = clamped,
        highestPageReached = maxOf(cur.highestPageReached, clamped),
        todayPagesRead = nextTodayPages,
        lastReadDateKey = todayKey,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun logManualWirdPages(pagesDelta: Int = 1) {
    val todayKey = todayDateKey()
    val cur = dao.getKhatmahPlanOnce() ?: KhatmahPlanEntity(lastReadDateKey = todayKey)
    val sameDay = cur.lastReadDateKey == todayKey
    val currentTodayPages = if (sameDay) cur.todayPagesRead else 0
    val nextPage = (cur.currentPage + pagesDelta).coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
    dao.upsertKhatmahPlan(
      cur.copy(
        currentPage = nextPage,
        highestPageReached = maxOf(cur.highestPageReached, nextPage),
        todayPagesRead = (currentTodayPages + pagesDelta).coerceAtLeast(0),
        lastReadDateKey = todayKey,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun completeKhatmahAndRestart() {
    val todayKey = todayDateKey()
    val cur = dao.getKhatmahPlanOnce() ?: KhatmahPlanEntity(lastReadDateKey = todayKey)
    val sameDay = cur.lastReadDateKey == todayKey
    dao.upsertKhatmahPlan(
      cur.copy(
        currentPage = 1,
        highestPageReached = 1,
        todayPagesRead = if (sameDay) cur.todayPagesRead else 0,
        lastReadDateKey = todayKey,
        totalKhatmahsCompleted = cur.totalKhatmahsCompleted + 1,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  private fun todayDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  // ── Hifz Memorization & Spaced Repetition ───────────────────────────────

  fun observeHifzProgress(): Flow<List<HifzProgressEntity>> =
    hifzDao?.observeAll() ?: flowOf(emptyList())

  suspend fun saveHifzRange(
    surahNumber: Int,
    surahNameAr: String,
    surahNameEn: String,
    startAyah: Int,
    endAyah: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): HifzProgressEntity {
    val safeStart = minOf(startAyah, endAyah).coerceAtLeast(1)
    val safeEnd = maxOf(startAyah, endAyah).coerceAtLeast(safeStart)
    val id = HifzSpacedRepetition.rangeId(surahNumber, safeStart, safeEnd)
    val existing = hifzDao?.getById(id)
    val entity = existing?.copy(
      surahNameAr = surahNameAr,
      surahNameEn = surahNameEn,
    ) ?: HifzSpacedRepetition.createInitialEntry(
      surahNumber = surahNumber,
      surahNameAr = surahNameAr,
      surahNameEn = surahNameEn,
      startAyah = safeStart,
      endAyah = safeEnd,
      nowMillis = nowMillis,
    )
    hifzDao?.upsert(entity)
    return entity
  }

  suspend fun recordHifzReview(
    entryId: String,
    rememberedWell: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ): HifzProgressEntity? {
    val daoRef = hifzDao ?: return null
    val existing = daoRef.getById(entryId) ?: return null
    val updated = HifzSpacedRepetition.applyReview(
      entry = existing,
      rememberedWell = rememberedWell,
      nowMillis = nowMillis,
    )
    daoRef.upsert(updated)
    return updated
  }

  suspend fun deleteHifzEntry(entryId: String) {
    hifzDao?.deleteById(entryId)
  }
}
