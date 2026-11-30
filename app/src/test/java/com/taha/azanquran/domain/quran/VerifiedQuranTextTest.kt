package com.taha.azanquran.domain.quran

import com.taha.azanquran.data.local.DownloadedSurahAudioEntity
import com.taha.azanquran.data.local.KhatmahPlanEntity
import com.taha.azanquran.data.local.QuranAyahEntity
import com.taha.azanquran.data.local.QuranBookmarkEntity
import com.taha.azanquran.data.local.QuranDao
import com.taha.azanquran.data.local.QuranProgressEntity
import com.taha.azanquran.data.local.QuranRepository
import com.taha.azanquran.data.local.QuranSearchAyahEntity
import com.taha.azanquran.data.local.QuranSearchHistoryEntity
import com.taha.azanquran.data.local.QuranSurahEntity
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranReciter
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.w3c.dom.Element

class VerifiedQuranTextTest {

  private data class SourceSurah(
    val number: Int,
    val ayahs: List<SourceAyah>,
  )

  private data class SourceAyah(
    val numberInSurah: Int,
    val text: String,
    val bismillahAttr: String?,
  )

  private lateinit var officialSourceSurahs: Map<Int, SourceSurah>

  @Before
  fun setUp() {
    BundledQuranStore.clearCacheForTesting()
    officialSourceSurahs = loadOfficialTanzilXml()
  }

  private fun resolveRepoFile(relativeFromRoot: String): File {
    val candidates = listOf(
      File(relativeFromRoot),
      File("..", relativeFromRoot),
      File("app", relativeFromRoot),
    )
    return candidates.firstOrNull { it.exists() && it.isFile }
      ?: error("Could not locate $relativeFromRoot from working dir ${File(".").absolutePath}")
  }

  private fun loadOfficialTanzilXml(): Map<Int, SourceSurah> {
    val xmlFile = resolveRepoFile("docs/quran_source/tanzil_quran_uthmani_full.xml")
    val factory = DocumentBuilderFactory.newInstance()
    val doc = factory.newDocumentBuilder().parse(xmlFile)
    val suraNodes = doc.getElementsByTagName("sura")
    val map = LinkedHashMap<Int, SourceSurah>(114)
    for (i in 0 until suraNodes.length) {
      val suraEl = suraNodes.item(i) as Element
      val suraNum = suraEl.getAttribute("index").toInt()
      val ayaNodes = suraEl.getElementsByTagName("aya")
      val ayahs = ArrayList<SourceAyah>(ayaNodes.length)
      for (j in 0 until ayaNodes.length) {
        val ayaEl = ayaNodes.item(j) as Element
        val ayaNum = ayaEl.getAttribute("index").toInt()
        val text = ayaEl.getAttribute("text")
        val bismillah = if (ayaEl.hasAttribute("bismillah")) ayaEl.getAttribute("bismillah") else null
        ayahs.add(SourceAyah(ayaNum, text, bismillah))
      }
      map[suraNum] = SourceSurah(suraNum, ayahs)
    }
    return map
  }

  @Test
  fun all114SurahsAnd6236AyahsMatchOfficialTanzilXmlVerbatim() {
    assertEquals("Official Tanzil XML must contain 114 Surahs", 114, officialSourceSurahs.size)
    val totalSourceAyahs = officialSourceSurahs.values.sumOf { it.ayahs.size }
    assertEquals("Official Tanzil XML must contain 6,236 Ayahs", 6236, totalSourceAyahs)

    val allSurahs = BundledQuranStore.getAllSurahs()
    assertEquals(114, allSurahs.size)

    var expectedGlobal = 0
    var matchedAyahs = 0
    val mismatches = mutableListOf<String>()

    for (surahNum in 1..114) {
      val sourceSurah = officialSourceSurahs[surahNum]
      assertNotNull("Missing Surah $surahNum in source", sourceSurah)
      val bundledSurah = BundledQuranStore.getSurah(surahNum)
      assertNotNull("Missing Surah $surahNum in BundledQuranStore", bundledSurah)

      assertEquals(surahNum, bundledSurah!!.meta.number)
      assertEquals(
        "Ayah count mismatch in Surah $surahNum",
        sourceSurah!!.ayahs.size,
        bundledSurah.ayahs.size,
      )

      sourceSurah.ayahs.forEachIndexed { idx, srcAyah ->
        expectedGlobal += 1
        val actual = bundledSurah.ayahs[idx]
        assertEquals("Surah $surahNum ayah index order mismatch", idx + 1, actual.numberInSurah)
        assertEquals("Surah $surahNum source ayah number mismatch", srcAyah.numberInSurah, actual.numberInSurah)
        assertEquals("Global ayah number mismatch at $surahNum:${actual.numberInSurah}", expectedGlobal, actual.globalNumber)
        if (actual.arabicText == srcAyah.text) {
          matchedAyahs += 1
        } else {
          mismatches.add("$surahNum:${actual.numberInSurah}")
        }
      }
    }

    assertTrue("Expected 0 text mismatches against Tanzil XML, found ${mismatches.size}: ${mismatches.take(10)}", mismatches.isEmpty())
    assertEquals(6236, matchedAyahs)

    // Verify full search index export also matches 100% verbatim
    val indexRecords = BundledQuranStore.getAllAyahIndexRecords()
    assertEquals(6236, indexRecords.size)
    indexRecords.forEachIndexed { i, rec ->
      assertEquals(i + 1, rec.globalNumber)
      val src = officialSourceSurahs[rec.surahNumber]!!.ayahs[rec.numberInSurah - 1]
      assertEquals(
        "Index record mismatch at ${rec.surahNumber}:${rec.numberInSurah}",
        src.text,
        rec.arabicText,
      )
    }

    // Verify license file is bundled in assets/
    val licenseFile = resolveRepoFile("app/src/main/assets/quran_uthmani_license.txt")
    val licenseText = licenseFile.readText(Charsets.UTF_8)
    assertTrue(licenseText.contains("Tanzil Project"))
    assertTrue(licenseText.contains("Creative Commons Attribution 3.0"))
  }

  @Test
  fun auditRegressionCasesYusufAtTinAlQadrAndBasmalahDuplicationAreFixed() {
    // 1. Yusuf 12:39 and 12:41 must NOT have extra alif maqsurah (U+0649) in "يا صاحبي"
    val yusuf = BundledQuranStore.getSurah(12)!!
    val yusuf39 = yusuf.ayahs[38].arabicText
    val yusuf41 = yusuf.ayahs[40].arabicText
    assertEquals(officialSourceSurahs[12]!!.ayahs[38].text, yusuf39)
    assertEquals(officialSourceSurahs[12]!!.ayahs[40].text, yusuf41)
    assertTrue("12:39 must contain correct Uthmani يَٰصَٰحِبَىِ", yusuf39.startsWith("يَٰصَٰحِبَىِ"))
    assertTrue("12:41 must contain correct Uthmani يَٰصَٰحِبَىِ", yusuf41.startsWith("يَٰصَٰحِبَىِ"))
    assertFalse("12:39 must not contain corrupted extra ى", yusuf39.contains("يَٰصَىٰحِبَىِ"))
    assertFalse("12:41 must not contain corrupted extra ى", yusuf41.contains("يَٰصَىٰحِبَىِ"))

    // 2. At-Tin 95:1 and Al-Qadr 97:1 must NOT contain prepended Basmalah or extra shadda on ba (بِّسْمِ)
    val atTin1 = BundledQuranStore.getSurah(95)!!.ayahs[0].arabicText
    val alQadr1 = BundledQuranStore.getSurah(97)!!.ayahs[0].arabicText
    assertEquals("وَٱلتِّينِ وَٱلزَّيْتُونِ", atTin1)
    assertEquals("إِنَّآ أَنزَلْنَٰهُ فِى لَيْلَةِ ٱلْقَدْرِ", alQadr1)
    assertFalse(atTin1.contains("بِّسْمِ"))
    assertFalse(atTin1.contains("بِسْمِ"))
    assertFalse(alQadr1.contains("بِّسْمِ"))
    assertFalse(alQadr1.contains("بِسْمِ"))

    // 3. No Surah 2..114 Ayah 1 may start with a prepended Basmalah
    for (surahNum in 2..114) {
      val ayah1 = BundledQuranStore.getSurah(surahNum)!!.ayahs[0].arabicText
      assertFalse(
        "Surah $surahNum Ayah 1 must not prepend Basmalah: $ayah1",
        ayah1.startsWith("بِسْمِ") || ayah1.startsWith("بِّسْمِ"),
      )
    }
  }

  @Test
  fun basmalahDisplayPolicyHandlesFatihahTawbahNamlAndAllOtherSurahsCorrectly() {
    // Al-Fatihah (1): Ayah 1 IS the canonical Basmalah; no separate opening header
    val fatihah1 = BundledQuranStore.getSurah(1)!!.ayahs[0].arabicText
    assertEquals(BundledQuranStore.CANONICAL_BASMALAH_UTHMANI, fatihah1)
    assertFalse(BundledQuranStore.shouldDisplayOpeningBasmalah(1))

    // At-Tawbah (9): no opening Basmalah
    assertFalse(BundledQuranStore.shouldDisplayOpeningBasmalah(9))
    val tawbah1 = BundledQuranStore.getSurah(9)!!.ayahs[0].arabicText
    assertTrue(tawbah1.startsWith("بَرَآءَةٌ"))

    // An-Naml (27): displays opening Basmalah header AND preserves internal Basmalah in 27:30 verbatim
    assertTrue(BundledQuranStore.shouldDisplayOpeningBasmalah(27))
    val naml30 = BundledQuranStore.getSurah(27)!!.ayahs[29].arabicText
    assertEquals("إِنَّهُۥ مِن سُلَيْمَٰنَ وَإِنَّهُۥ بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", naml30)
    assertTrue(naml30.contains(BundledQuranStore.CANONICAL_BASMALAH_UTHMANI))

    // All other Surahs 2..114 except 9 display opening Basmalah once
    for (surahNum in 2..114) {
      if (surahNum == 9) {
        assertFalse(BundledQuranStore.shouldDisplayOpeningBasmalah(surahNum))
      } else {
        assertTrue(BundledQuranStore.shouldDisplayOpeningBasmalah(surahNum))
      }
    }
    assertFalse(BundledQuranStore.shouldDisplayOpeningBasmalah(0))
    assertFalse(BundledQuranStore.shouldDisplayOpeningBasmalah(115))
  }

  @Test
  fun quranFallbackDataMatchesOfficialTanzilXmlVerbatim() {
    val fallbackSurahNumbers = listOf(1, 103, 105, 106, 108, 109, 110, 111, 112, 113, 114)
    var checkedAyahs = 0
    for (surahNum in 1..114) {
      val fallback = QuranFallbackData.offlineFallbackSurah(surahNum, QuranReciter.ALAFASY)
      if (surahNum !in fallbackSurahNumbers) {
        assertEquals("Unexpected fallback surah $surahNum", null, fallback)
        continue
      }
      assertNotNull("Fallback surah $surahNum must exist", fallback)
      val bundled = BundledQuranStore.getSurah(surahNum)!!
      val bundledByAyah = bundled.ayahs.associateBy { it.numberInSurah }
      val sourceByAyah = officialSourceSurahs[surahNum]!!.ayahs.associateBy { it.numberInSurah }

      for (ayah in fallback!!.ayahs) {
        checkedAyahs += 1
        val expectedSource = sourceByAyah[ayah.numberInSurah]!!
        val expectedBundled = bundledByAyah[ayah.numberInSurah]!!
        assertEquals(
          "Fallback text mismatch at $surahNum:${ayah.numberInSurah}",
          expectedSource.text,
          ayah.arabicText,
        )
        assertEquals(expectedBundled.globalNumber, ayah.globalNumber)
        assertEquals(expectedBundled.juz, ayah.juz)
        assertEquals(expectedBundled.page, ayah.page)
      }
    }
    assertEquals(51, checkedAyahs)
  }

  @Test
  fun mushafPagesJuzSajdahAndCoordinateLinkageRemainIntactAcrossAll604Pages() {
    val seenGlobals = HashSet<Int>(6236)
    var maxJuzSeen = 0

    for (pageNum in 1..BundledQuranStore.TOTAL_MUSHAF_PAGES) {
      val page = BundledQuranStore.getMushafPage(pageNum)
      assertNotNull("Mushaf page $pageNum must load", page)
      assertEquals(pageNum, page!!.pageNumber)
      assertTrue(page.juzNumber in 1..30)
      assertTrue("Juz progression broke on page $pageNum", page.juzNumber >= maxJuzSeen)
      maxJuzSeen = page.juzNumber

      for (section in page.sections) {
        val startsWithAyah1 = section.ayahs.first().numberInSurah == 1
        assertEquals(startsWithAyah1, section.startsOnThisPage)
        for (ayah in section.ayahs) {
          assertTrue("Duplicate global ayah ${ayah.globalNumber}", seenGlobals.add(ayah.globalNumber))
          assertEquals(pageNum, ayah.page)
          val src = officialSourceSurahs[section.meta.number]!!.ayahs[ayah.numberInSurah - 1]
          assertEquals(src.text, ayah.arabicText)
        }
      }
    }
    assertEquals(6236, seenGlobals.size)
    assertEquals(30, maxJuzSeen)

    // Verify Surah start page & specific Ayah page lookup consistency
    for (surahNum in 1..114) {
      val startPage = BundledQuranStore.getStartingPageForSurah(surahNum)
      assertTrue(startPage in 1..604)
      assertEquals(startPage, BundledQuranStore.getPageForAyah(surahNum, 1))
      val page = BundledQuranStore.getMushafPage(startPage)!!
      val section = page.sections.firstOrNull { it.meta.number == surahNum }
      assertNotNull("Surah $surahNum not found on its start page $startPage", section)
      assertTrue(section!!.startsOnThisPage)
    }

    // Verify all 15 Sajdah positions align with page, juz, and U+06E9 mark in Tanzil text
    assertEquals(15, QuranSpecialData.sajdahPositions.size)
    for (sajdah in QuranSpecialData.sajdahPositions) {
      val ayah = BundledQuranStore.getSurah(sajdah.surahNumber)!!.ayahs[sajdah.ayahNumber - 1]
      assertEquals(sajdah.pageNumber, ayah.page)
      assertEquals(sajdah.juzNumber, ayah.juz)
      assertTrue(
        "Sajdah ayah ${sajdah.surahNumber}:${sajdah.ayahNumber} must contain Sajdah mark ۩",
        ayah.arabicText.contains('\u06E9'),
      )
    }
  }

  @Test
  fun legacyRoomCacheIsPurgedAndNeverOverridesVerifiedTextWhilePreservingUserData() {
    runBlocking {
    val fakeDao = InMemoryQuranDao()

    // Seed legacy corrupted Room cache rows (old buggy text)
    fakeDao.upsertAyahs(
      listOf(
        QuranAyahEntity(
          key = "12_39_en.sahih_ar.alafasy",
          surahNumber = 12,
          globalNumber = 1635,
          numberInSurah = 39,
          arabicText = "يَٰصَىٰحِبَىِ ٱلسِّجْنِ CORRUPTED_LEGACY_TEXT",
          translationText = "Cached English translation preserved",
          audioUrl = "https://example.invalid/1635.mp3",
          juz = 12,
          page = 240,
          hizbQuarter = 96,
          translationEdition = "en.sahih",
          reciterId = QuranReciter.ALAFASY.editionId,
        ),
        QuranAyahEntity(
          key = "95_1_en.sahih_ar.alafasy",
          surahNumber = 95,
          globalNumber = 6099,
          numberInSurah = 1,
          arabicText = "بِّسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ وَٱلتِّينِ وَٱلزَّيْتُونِ",
          translationText = "By the fig and the olive",
          audioUrl = "https://example.invalid/6099.mp3",
          juz = 30,
          page = 597,
          hizbQuarter = 239,
          translationEdition = "en.sahih",
          reciterId = QuranReciter.ALAFASY.editionId,
        ),
      )
    )
    fakeDao.upsertSearchIndex(
      listOf(
        QuranSearchAyahEntity(
          globalNumber = 1635,
          surahNumber = 12,
          numberInSurah = 39,
          juz = 12,
          page = 240,
          surahArabicName = "سُورَةُ يُوسُفَ",
          surahEnglishName = "Yusuf",
          arabicText = "يَٰصَىٰحِبَىِ CORRUPTED_SEARCH_ROW",
          normalizedText = "يا صاحبي",
        )
      )
    )

    // Seed real user data that MUST survive cache purge completely intact
    val bookmark = QuranBookmarkEntity(
      key = "12_39",
      surahNumber = 12,
      ayahNumber = 39,
      surahName = "Yusuf",
      arabicSnippet = "Saved user bookmark",
      savedAtMillis = 1_700_000_000_000L,
      pageNumber = 240,
    )
    val progress = QuranProgressEntity(
      id = "default",
      lastSurahNumber = 18,
      lastAyahNumber = 10,
      lastSurahName = "Al-Kahf",
      lastPageNumber = 294,
      preferredReciterId = QuranReciter.ALAFASY.editionId,
      arabicFontSizeSp = 30f,
    )
    val khatmah = KhatmahPlanEntity(
      id = "default",
      dailyGoalPages = 10,
      currentPage = 294,
      highestPageReached = 310,
      todayPagesRead = 4,
      lastReadDateKey = "2026-11-23",
      totalKhatmahsCompleted = 2,
    )
    val downloadedAudio = DownloadedSurahAudioEntity(
      key = "ar.alafasy_18",
      reciterId = QuranReciter.ALAFASY.editionId,
      surahNumber = 18,
      totalAyahs = 110,
      downloadedAyahs = 110,
      totalBytes = 12_345_678L,
      isComplete = true,
    )
    fakeDao.upsertBookmark(bookmark)
    fakeDao.upsertProgress(progress)
    fakeDao.upsertKhatmahPlan(khatmah)
    fakeDao.upsertDownloadedSurahAudio(downloadedAudio)

    val repo = QuranRepository(dao = fakeDao, context = null)

    // Even before forced purge, loadSurah MUST return verified Tanzil Arabic text (never stale Room Arabic)
    // while gracefully retaining cached English translation for that Ayah.
    val yusufLoaded = repo.loadSurah(12, null, AppLanguage.EN, QuranReciter.ALAFASY).getOrThrow()
    val loaded1239 = yusufLoaded.ayahs[38]
    assertEquals(officialSourceSurahs[12]!!.ayahs[38].text, loaded1239.arabicText)
    assertEquals("Cached English translation preserved", loaded1239.translationText)

    val tinLoaded = repo.loadSurah(95, null, AppLanguage.EN, QuranReciter.ALAFASY).getOrThrow()
    assertEquals("وَٱلتِّينِ وَٱلزَّيْتُونِ", tinLoaded.ayahs[0].arabicText)

    // Execute upgrade cache purge + search index rebuild
    val purged = repo.ensureVerifiedQuranTextMigrated(forcePurgeForTesting = true)
    assertTrue(purged)
    assertTrue("Legacy quran_ayahs must be purged", fakeDao.ayahsTable.isEmpty())

    val indexedCount = repo.ensureSearchIndexPopulated()
    assertEquals(6236, indexedCount)
    val indexed1239 = fakeDao.searchIndexTable[1635]!!
    assertEquals(officialSourceSurahs[12]!!.ayahs[38].text, indexed1239.arabicText)
    assertFalse(indexed1239.arabicText.contains("CORRUPTED"))

    // Verify all user data tables survived untouched
    assertEquals(bookmark, fakeDao.getBookmark("12_39"))
    assertEquals(progress, fakeDao.getProgressOnce())
    assertEquals(khatmah, fakeDao.getKhatmahPlanOnce())
    assertEquals(1, fakeDao.downloadedAudioTable.size)
    assertEquals(downloadedAudio, fakeDao.downloadedAudioTable["ar.alafasy_18"])
    }
  }

  private class InMemoryQuranDao : QuranDao {
    val surahsTable = LinkedHashMap<Int, QuranSurahEntity>()
    val ayahsTable = LinkedHashMap<String, QuranAyahEntity>()
    val bookmarksTable = LinkedHashMap<String, QuranBookmarkEntity>()
    val searchIndexTable = LinkedHashMap<Int, QuranSearchAyahEntity>()
    val downloadedAudioTable = LinkedHashMap<String, DownloadedSurahAudioEntity>()
    var progressRow: QuranProgressEntity? = null
    var khatmahRow: KhatmahPlanEntity? = null

    private val surahsFlow = MutableStateFlow<List<QuranSurahEntity>>(emptyList())
    private val bookmarksFlow = MutableStateFlow<List<QuranBookmarkEntity>>(emptyList())
    private val progressFlow = MutableStateFlow<QuranProgressEntity?>(null)
    private val audioFlow = MutableStateFlow<List<DownloadedSurahAudioEntity>>(emptyList())
    private val khatmahFlow = MutableStateFlow<KhatmahPlanEntity?>(null)

    override fun observeSurahs(): Flow<List<QuranSurahEntity>> = surahsFlow

    override suspend fun upsertSurahs(surahs: List<QuranSurahEntity>) {
      surahs.forEach { surahsTable[it.number] = it }
      surahsFlow.value = surahsTable.values.sortedBy { it.number }
    }

    override suspend fun getCachedAyahs(
      surahNumber: Int,
      translationEdition: String,
      reciterId: String,
    ): List<QuranAyahEntity> =
      ayahsTable.values
        .filter {
          it.surahNumber == surahNumber &&
            it.translationEdition == translationEdition &&
            it.reciterId == reciterId
        }
        .sortedBy { it.numberInSurah }

    override suspend fun getAnyCachedAyahsForSurah(surahNumber: Int): List<QuranAyahEntity> =
      ayahsTable.values.filter { it.surahNumber == surahNumber }.sortedBy { it.numberInSurah }

    override fun observeCachedSurahCount(): Flow<Int> =
      surahsFlow.map { ayahsTable.values.map { a -> a.surahNumber }.distinct().size }

    override suspend fun upsertAyahs(ayahs: List<QuranAyahEntity>) {
      ayahs.forEach { ayahsTable[it.key] = it }
    }

    override suspend fun clearCachedAyahs() {
      ayahsTable.clear()
    }

    override fun observeBookmarks(): Flow<List<QuranBookmarkEntity>> = bookmarksFlow

    override suspend fun getBookmark(key: String): QuranBookmarkEntity? = bookmarksTable[key]

    override suspend fun upsertBookmark(bookmark: QuranBookmarkEntity) {
      bookmarksTable[bookmark.key] = bookmark
      bookmarksFlow.value = bookmarksTable.values.sortedByDescending { it.savedAtMillis }
    }

    override suspend fun deleteBookmark(key: String) {
      bookmarksTable.remove(key)
      bookmarksFlow.value = bookmarksTable.values.sortedByDescending { it.savedAtMillis }
    }

    override fun observeProgress(): Flow<QuranProgressEntity?> = progressFlow

    override suspend fun getProgressOnce(): QuranProgressEntity? = progressRow

    override suspend fun upsertProgress(progress: QuranProgressEntity) {
      progressRow = progress
      progressFlow.value = progress
    }

    override suspend fun countSearchIndex(): Int = searchIndexTable.size

    override suspend fun upsertSearchIndex(items: List<QuranSearchAyahEntity>) {
      items.forEach { searchIndexTable[it.globalNumber] = it }
    }

    override suspend fun clearSearchIndex() {
      searchIndexTable.clear()
    }

    override suspend fun searchAyahsFts(
      ftsQuery: String,
      limit: Int,
      surahFilter: Int,
      juzFilter: Int,
    ): List<QuranSearchAyahEntity> = emptyList()

    override suspend fun countAyahsFts(
      ftsQuery: String,
      surahFilter: Int,
      juzFilter: Int,
    ): Int = 0

    override suspend fun searchAyahsSubstring(
      normalizedQuery: String,
      limit: Int,
      surahFilter: Int,
      juzFilter: Int,
    ): List<QuranSearchAyahEntity> =
      searchIndexTable.values
        .filter {
          it.normalizedText.contains(normalizedQuery) &&
            (surahFilter <= 0 || it.surahNumber == surahFilter) &&
            (juzFilter <= 0 || it.juz == juzFilter)
        }
        .sortedBy { it.globalNumber }
        .take(limit)

    override suspend fun countAyahsSubstring(
      normalizedQuery: String,
      surahFilter: Int,
      juzFilter: Int,
    ): Int = searchAyahsSubstring(normalizedQuery, Int.MAX_VALUE, surahFilter, juzFilter).size

    override fun observeDownloadedAudioForReciter(reciterId: String): Flow<List<DownloadedSurahAudioEntity>> =
      audioFlow.map { list -> list.filter { it.reciterId == reciterId }.sortedBy { it.surahNumber } }

    override fun observeAllDownloadedAudio(): Flow<List<DownloadedSurahAudioEntity>> = audioFlow

    override suspend fun upsertDownloadedSurahAudio(item: DownloadedSurahAudioEntity) {
      downloadedAudioTable[item.key] = item
      audioFlow.value = downloadedAudioTable.values.sortedByDescending { it.updatedAtMillis }
    }

    override suspend fun deleteDownloadedSurahAudio(key: String) {
      downloadedAudioTable.remove(key)
      audioFlow.value = downloadedAudioTable.values.sortedByDescending { it.updatedAtMillis }
    }

    override fun observeKhatmahPlan(): Flow<KhatmahPlanEntity?> = khatmahFlow

    override suspend fun getKhatmahPlanOnce(): KhatmahPlanEntity? = khatmahRow

    override suspend fun upsertKhatmahPlan(plan: KhatmahPlanEntity) {
      khatmahRow = plan
      khatmahFlow.value = plan
    }

    private val searchHistoryTable = LinkedHashMap<String, QuranSearchHistoryEntity>()
    private val searchHistoryFlow = MutableStateFlow<List<QuranSearchHistoryEntity>>(emptyList())

    override fun observeSearchHistory(): Flow<List<QuranSearchHistoryEntity>> = searchHistoryFlow

    override suspend fun insertSearchQuery(query: QuranSearchHistoryEntity) {
      searchHistoryTable[query.query] = query
      searchHistoryFlow.value = searchHistoryTable.values.sortedByDescending { it.timestamp }.take(15)
    }

    override suspend fun deleteSearchQuery(query: String) {
      searchHistoryTable.remove(query)
      searchHistoryFlow.value = searchHistoryTable.values.sortedByDescending { it.timestamp }.take(15)
    }
  }
}
