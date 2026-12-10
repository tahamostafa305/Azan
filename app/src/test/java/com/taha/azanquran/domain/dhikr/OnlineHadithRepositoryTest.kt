package com.taha.azanquran.domain.dhikr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnlineHadithRepositoryTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private val sampleRiyadJson = """
    {
      "metadata": {
        "id": 13,
        "length": 3,
        "arabic": { "title": "رياض الصالحين", "author": "الإمام يحيى بن شرف النووي" },
        "english": { "title": "Riyad as-Salihin", "author": "Imam Yahya ibn Sharaf al-Nawawi" }
      },
      "chapters": [
        { "id": 1, "arabic": "كتاب الأدب", "english": "The Book of Good Manners" },
        { "id": 2, "arabic": "كتاب الصبر", "english": "The Book of Patience" }
      ],
      "hadiths": [
        {
          "id": 41066,
          "idInBook": 1,
          "chapterId": 1,
          "arabic": "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
          "english": {
            "narrator": "Umar bin Al-Khattab (May Allah be pleased with him) reported:",
            "text": "The deeds are considered by the intentions, and a person will get the reward according to his intention."
          }
        },
        {
          "id": 41067,
          "idInBook": 25,
          "chapterId": 2,
          "arabic": "عَجَبًا لِأَمْرِ المُؤْمِنِ إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ",
          "english": {
            "narrator": "Suhaib (May Allah be pleased with him) reported:",
            "text": "How wonderful is the case of a believer; there is good for him in everything."
          }
        },
        {
          "id": 41068,
          "idInBook": 26,
          "chapterId": 2,
          "arabic": "   ",
          "english": {
            "narrator": "",
            "text": "Should be skipped because Arabic text is blank."
          }
        }
      ]
    }
  """.trimIndent()

  @Test
  fun parseAhmedBasetBookJson_parsesChaptersArabicEnglishAndSkipsBlankEntries() {
    val entries = OnlineHadithRepository.parseAhmedBasetBookJson(
      rawJson = sampleRiyadJson,
      collection = HadithCollection.RIYAD_AS_SALIHIN,
    )

    assertEquals(2, entries.size)

    val first = entries[0]
    assertEquals(41066, first.id)
    assertEquals(1, first.numberInBook)
    assertEquals("كتاب الأدب", first.chapterAr)
    assertEquals("The Book of Good Manners", first.chapterEn)
    assertTrue(first.arabicText.contains("الأَعْمَالُ"))
    assertEquals("Umar bin Al-Khattab (May Allah be pleased with him) reported:", first.narratorEn)
    assertTrue(first.englishText.contains("intentions"))
    assertEquals(HadithCollection.RIYAD_AS_SALIHIN.attributionAr, first.attributionAr)
    assertEquals(HadithCollection.RIYAD_AS_SALIHIN.attributionEn, first.attributionEn)

    val second = entries[1]
    assertEquals(41067, second.id)
    assertEquals(25, second.numberInBook)
    assertEquals("كتاب الصبر", second.chapterAr)
    assertEquals("The Book of Patience", second.chapterEn)
  }

  @Test
  fun offlineDiskCache_servesFromCacheWhenNetworkDisabled() {
    val filesRoot = tempFolder.newFolder("hadith_files")
    val expectedCacheFile = File(filesRoot, "hadith_cache_v1/riyad_assalihin.json")

    assertFalse(OnlineHadithRepository.isCachedOffline(filesRoot, HadithCollection.RIYAD_AS_SALIHIN))

    // Initial offline load before caching returns LoadError (never substitutes fake hadiths).
    val offlineBeforeCache = OnlineHadithRepository.loadCollectionFromFilesRoot(
      filesRoot = filesRoot,
      collection = HadithCollection.RIYAD_AS_SALIHIN,
      allowNetwork = false,
    )
    assertTrue(offlineBeforeCache is HadithLoadResult.LoadError)

    // Online fetch downloads and saves to hadith_cache_v1/riyad_assalihin.json.
    var fetchCount = 0
    val onlineResult = OnlineHadithRepository.loadCollectionFromFilesRoot(
      filesRoot = filesRoot,
      collection = HadithCollection.RIYAD_AS_SALIHIN,
      allowNetwork = true,
      networkFetcher = {
        fetchCount++
        sampleRiyadJson
      },
    )
    assertTrue(onlineResult is HadithLoadResult.Success)
    val onlineSuccess = onlineResult as HadithLoadResult.Success
    assertFalse(onlineSuccess.fromCache)
    assertEquals(2, onlineSuccess.items.size)
    assertEquals(1, fetchCount)
    assertTrue(expectedCacheFile.isFile)
    assertTrue(OnlineHadithRepository.isCachedOffline(filesRoot, HadithCollection.RIYAD_AS_SALIHIN))

    // Subsequent load with allowNetwork = false serves directly from cache with fromCache = true.
    val offlineAfterCache = OnlineHadithRepository.loadCollectionFromFilesRoot(
      filesRoot = filesRoot,
      collection = HadithCollection.RIYAD_AS_SALIHIN,
      allowNetwork = false,
      networkFetcher = { throw AssertionError("Network must not be called when cached") },
    )
    assertTrue(offlineAfterCache is HadithLoadResult.Success)
    val cachedSuccess = offlineAfterCache as HadithLoadResult.Success
    assertTrue(cachedSuccess.fromCache)
    assertEquals(2, cachedSuccess.items.size)
    assertEquals(41066, cachedSuccess.items.first().id)
  }

  @Test
  fun alAdhkar_returnsSourceUnavailableAndIsHiddenFromVisibleCollections() {
    val visible = OnlineHadithRepository.visibleCollections()
    assertEquals(
      listOf(HadithCollection.FORTY_NAWAWI, HadithCollection.RIYAD_AS_SALIHIN),
      visible,
    )
    assertFalse(HadithCollection.AL_ADHKAR in visible)

    val filesRoot = tempFolder.newFolder("adhkar_files")
    assertFalse(OnlineHadithRepository.isCachedOffline(filesRoot, HadithCollection.AL_ADHKAR))

    val result = OnlineHadithRepository.loadCollectionFromFilesRoot(
      filesRoot = filesRoot,
      collection = HadithCollection.AL_ADHKAR,
      allowNetwork = true,
      networkFetcher = { throw AssertionError("Network must not be called for unavailable source") },
    )
    assertEquals(HadithLoadResult.SourceUnavailable, result)
  }

  @Test
  fun searchEntries_matchesArabicIgnoringDiacriticsChaptersEnglishAndNumbers() {
    val entries = OnlineHadithRepository.parseAhmedBasetBookJson(
      rawJson = sampleRiyadJson,
      collection = HadithCollection.RIYAD_AS_SALIHIN,
    )

    // Arabic text without diacritics and normalized alef (انما الاعمال بالنيات)
    val byArabicNoTashkeel = OnlineHadithRepository.searchEntries(entries, "انما الاعمال بالنيات")
    assertEquals(1, byArabicNoTashkeel.size)
    assertEquals(1, byArabicNoTashkeel.first().numberInBook)

    // Arabic alef/ya normalization (نوى -> نوي)
    val byAlefMaqsura = OnlineHadithRepository.searchEntries(entries, "نوي")
    assertEquals(1, byAlefMaqsura.size)
    assertEquals(1, byAlefMaqsura.first().numberInBook)

    // Arabic chapter title
    val byChapterAr = OnlineHadithRepository.searchEntries(entries, "كتاب الصبر")
    assertEquals(1, byChapterAr.size)
    assertEquals(25, byChapterAr.first().numberInBook)

    // English chapter title (case-insensitive)
    val byChapterEn = OnlineHadithRepository.searchEntries(entries, "good manners")
    assertEquals(1, byChapterEn.size)
    assertEquals(1, byChapterEn.first().numberInBook)

    // English hadith text & narrator
    val byEnglishText = OnlineHadithRepository.searchEntries(entries, "wonderful is the case")
    assertEquals(1, byEnglishText.size)
    assertEquals(25, byEnglishText.first().numberInBook)

    val byNarrator = OnlineHadithRepository.searchEntries(entries, "Suhaib")
    assertEquals(1, byNarrator.size)
    assertEquals(25, byNarrator.first().numberInBook)

    // Exact hadith number in book
    val byNumber = OnlineHadithRepository.searchEntries(entries, "25")
    assertEquals(1, byNumber.size)
    assertEquals(41067, byNumber.first().id)

    // Blank query returns all entries
    assertEquals(entries.size, OnlineHadithRepository.searchEntries(entries, "   ").size)
  }

  @Test
  fun formatByteProgress_formatsDeterminateAndUnknownTotalCleanly() {
    val oneMb = 1_048_576L
    val twoPointTwoMb = 2_306_867L
    assertEquals(
      "45% (1.0 / 2.2 MB)",
      OnlineHadithRepository.formatByteProgress(oneMb, twoPointTwoMb),
    )
    assertEquals(
      "100% (2.2 / 2.2 MB)",
      OnlineHadithRepository.formatByteProgress(twoPointTwoMb, twoPointTwoMb),
    )

    val onePointOneMb = 1_153_434L
    assertEquals(
      "1.1 MB",
      OnlineHadithRepository.formatByteProgress(onePointOneMb, -1L),
    )
    assertEquals(
      "0.0 MB",
      OnlineHadithRepository.formatByteProgress(0L, 0L),
    )
  }

  @Test
  fun loadCollection_reportsProgressAndSucceedsOnRetryAfterNetworkFailure() {
    val filesRoot = tempFolder.newFolder("retry_hadith_files")
    var attempts = 0
    val progressUpdates = mutableListOf<Pair<Long, Long>>()

    val firstAttempt = OnlineHadithRepository.loadCollectionFromFilesRoot(
      filesRoot = filesRoot,
      collection = HadithCollection.RIYAD_AS_SALIHIN,
      allowNetwork = true,
      networkFetcher = {
        attempts++
        throw IOException("Simulated network timeout")
      },
      onProgress = { downloaded, total ->
        progressUpdates.add(downloaded to total)
      },
    )
    assertTrue(firstAttempt is HadithLoadResult.LoadError)
    assertEquals(1, attempts)
    assertFalse(OnlineHadithRepository.isCachedOffline(filesRoot, HadithCollection.RIYAD_AS_SALIHIN))

    val retryAttempt = OnlineHadithRepository.loadCollectionFromFilesRoot(
      filesRoot = filesRoot,
      collection = HadithCollection.RIYAD_AS_SALIHIN,
      allowNetwork = true,
      networkFetcher = {
        attempts++
        sampleRiyadJson
      },
      onProgress = { downloaded, total ->
        progressUpdates.add(downloaded to total)
      },
    )
    assertTrue(retryAttempt is HadithLoadResult.Success)
    val success = retryAttempt as HadithLoadResult.Success
    assertFalse(success.fromCache)
    assertEquals(2, success.items.size)
    assertEquals(2, attempts)
    assertTrue(progressUpdates.isNotEmpty())
    val (finalDownloaded, finalTotal) = progressUpdates.last()
    assertTrue(finalTotal > 0L)
    assertEquals(finalTotal, finalDownloaded)
    assertTrue(OnlineHadithRepository.isCachedOffline(filesRoot, HadithCollection.RIYAD_AS_SALIHIN))

    // Also verify chunked streaming emits throttled intermediate + final progress updates.
    val payload = ByteArray(100_000) { 'a'.code.toByte() }
    val streamProgress = mutableListOf<Pair<Long, Long>>()
    val readBytes = OnlineHadithRepository.readStreamWithProgress(
      input = ByteArrayInputStream(payload),
      totalBytes = payload.size.toLong(),
      onProgress = { downloaded, total -> streamProgress.add(downloaded to total) },
    )
    assertEquals(payload.size, readBytes.size)
    assertEquals(0L to payload.size.toLong(), streamProgress.first())
    assertEquals(payload.size.toLong() to payload.size.toLong(), streamProgress.last())
    assertTrue(streamProgress.size >= 3)
  }
}
