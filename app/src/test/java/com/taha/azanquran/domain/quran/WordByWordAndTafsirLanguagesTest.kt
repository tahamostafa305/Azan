package com.taha.azanquran.domain.quran

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Pure-JVM unit tests for v3.6.0 Multi-Language Tafsir (FR/TR/ID/BN Al-Mukhtasar editions)
 * and Quran.com API v4 Word-by-Word parsing & offline caching.
 */
class WordByWordAndTafsirLanguagesTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  @Test
  fun availableLanguages_includesAllSevenVerifiedLanguagesAndMapsMukhtasarBooks() {
    val languages = OnlineTafsirRepository.availableLanguages()
    assertEquals(
      listOf(
        TafsirLanguage.AR,
        TafsirLanguage.EN,
        TafsirLanguage.UR,
        TafsirLanguage.FR,
        TafsirLanguage.TR,
        TafsirLanguage.ID,
        TafsirLanguage.BN,
      ),
      languages,
    )

    val frBooks = OnlineTafsirRepository.booksForLanguage(TafsirLanguage.FR)
    assertEquals(listOf(TafsirBook.FRENCH_MUKHTASAR), frBooks)
    assertEquals("french-mokhtasar", TafsirBook.FRENCH_MUKHTASAR.editionId)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, TafsirBook.FRENCH_MUKHTASAR.providerId)
    assertFalse(TafsirBook.FRENCH_MUKHTASAR.isRtl)

    val trBooks = OnlineTafsirRepository.booksForLanguage(TafsirLanguage.TR)
    assertEquals(listOf(TafsirBook.TURKISH_MUKHTASAR), trBooks)
    assertEquals("turkish-mokhtasar", TafsirBook.TURKISH_MUKHTASAR.editionId)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, TafsirBook.TURKISH_MUKHTASAR.providerId)
    assertFalse(TafsirBook.TURKISH_MUKHTASAR.isRtl)

    val idBooks = OnlineTafsirRepository.booksForLanguage(TafsirLanguage.ID)
    assertEquals(listOf(TafsirBook.INDONESIAN_MUKHTASAR), idBooks)
    assertEquals("indonesian-mokhtasar", TafsirBook.INDONESIAN_MUKHTASAR.editionId)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, TafsirBook.INDONESIAN_MUKHTASAR.providerId)
    assertFalse(TafsirBook.INDONESIAN_MUKHTASAR.isRtl)

    val bnBooks = OnlineTafsirRepository.booksForLanguage(TafsirLanguage.BN)
    assertEquals(listOf(TafsirBook.BENGALI_MUKHTASAR), bnBooks)
    assertEquals("bengali-mokhtasar", TafsirBook.BENGALI_MUKHTASAR.editionId)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, TafsirBook.BENGALI_MUKHTASAR.providerId)
    assertFalse(TafsirBook.BENGALI_MUKHTASAR.isRtl)
  }

  @Test
  fun parseAndValidateSpa5kResponse_parsesFrenchTurkishIndonesianAndBengaliMukhtasar() {
    val cases = listOf(
      TafsirBook.FRENCH_MUKHTASAR to "Au nom d'Allah, le Tout Miséricordieux, le Très Miséricordieux.",
      TafsirBook.TURKISH_MUKHTASAR to "Rahman ve Rahim olan Allah'ın adıyla.",
      TafsirBook.INDONESIAN_MUKHTASAR to "Dengan nama Allah Yang Maha Pengasih lagi Maha Penyayang.",
      TafsirBook.BENGALI_MUKHTASAR to "পরম করুণাময় অসীম দয়ালু আল্লাহর নামে শুরু করছি।",
    )

    cases.forEach { (book, sampleText) ->
      val rawJson = TafsirJsonCodec.encodeObject(
        linkedMapOf(
          "surah" to 1,
          "ayah" to 1,
          "text" to sampleText,
        )
      )
      val entry = OnlineTafsirRepository.parseAndValidateSpa5kResponse(
        rawJson = rawJson,
        expectedBook = book,
        expectedSurah = 1,
        expectedAyah = 1,
      )
      assertNotNull("Expected valid entry for ${book.name}", entry)
      assertEquals(book, entry!!.book)
      assertEquals(sampleText, entry.text)
      assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, entry.providerName)
      assertEquals(TafsirOrigin.VERIFIED_ONLINE_API, entry.origin)
    }
  }

  @Test
  fun wordByWordRepository_parsesQuranCom1_1FiltersEndMarkerCachesAndServesOffline() = runBlocking {
    val filesRoot = tempFolder.newFolder("wbw_cache_test")
    val sampleQuranComJson = """
      {
        "verse": {
          "id": 1,
          "verse_key": "1:1",
          "words": [
            {
              "position": 1,
              "char_type_name": "word",
              "text_uthmani": "بِسْمِ",
              "translation": { "text": "In (the) name" }
            },
            {
              "position": 2,
              "char_type_name": "word",
              "text_uthmani": "ٱللَّهِ",
              "translation": { "text": "(of) Allah" }
            },
            {
              "position": 3,
              "char_type_name": "word",
              "text_uthmani": "ٱلرَّحْمَـٰنِ",
              "translation": { "text": "the Most Gracious" }
            },
            {
              "position": 4,
              "char_type_name": "word",
              "text_uthmani": "ٱلرَّحِيمِ",
              "translation": { "text": "the Most Merciful" }
            },
            {
              "position": 5,
              "char_type_name": "end",
              "text_uthmani": "١",
              "translation": { "text": null }
            }
          ]
        }
      }
    """.trimIndent()

    // Pure parser check
    val parsed = QuranWordByWordRepository.parseWordsJson(sampleQuranComJson)
    assertEquals(4, parsed.size)
    assertEquals(WordByWordEntry(1, "بِسْمِ", "In (the) name"), parsed[0])
    assertEquals(WordByWordEntry(2, "ٱللَّهِ", "(of) Allah"), parsed[1])
    assertEquals(WordByWordEntry(3, "ٱلرَّحْمَـٰنِ", "the Most Gracious"), parsed[2])
    assertEquals(WordByWordEntry(4, "ٱلرَّحِيمِ", "the Most Merciful"), parsed[3])

    // Uncached + offline returns OfflineUnavailable
    assertFalse(QuranWordByWordRepository.isCachedOffline(filesRoot, 1, 1))
    val offlineBeforeCache = QuranWordByWordRepository.resolveWords(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 1,
      allowNetwork = false,
      isOnline = false,
      networkFetch = { _, _ -> throw AssertionError("Network must not be called offline") },
    )
    assertEquals(WordByWordLoadResult.OfflineUnavailable, offlineBeforeCache)

    // Online fetch caches verbatim to wbw_cache_v1/1_1.json
    val onlineResult = QuranWordByWordRepository.resolveWords(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 1,
      allowNetwork = true,
      isOnline = true,
      networkFetch = { _, _ -> sampleQuranComJson },
    )
    assertTrue(onlineResult is WordByWordLoadResult.Success)
    val onlineSuccess = onlineResult as WordByWordLoadResult.Success
    assertFalse(onlineSuccess.fromCache)
    assertEquals(4, onlineSuccess.words.size)

    val cacheFile = QuranWordByWordRepository.cacheFileFor(filesRoot, 1, 1)
    assertTrue("Expected cache file under wbw_cache_v1", cacheFile.exists())
    assertTrue(QuranWordByWordRepository.isCachedOffline(filesRoot, 1, 1))

    // Subsequent offline call serves from disk cache without network
    val offlineAfterCache = QuranWordByWordRepository.resolveWords(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 1,
      allowNetwork = false,
      isOnline = false,
      networkFetch = { _, _ -> throw AssertionError("Network must not be called when cached") },
    )
    assertTrue(offlineAfterCache is WordByWordLoadResult.Success)
    val cachedSuccess = offlineAfterCache as WordByWordLoadResult.Success
    assertTrue(cachedSuccess.fromCache)
    assertEquals(parsed, cachedSuccess.words)
  }
}
