package com.taha.azanquran.domain.quran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Pure-JVM unit tests for Multi-Language Tafsir (Arabic, English, Urdu),
 * spa5k/tafsir_api parsing & validation, and offline v2 caching.
 */
class MultiLanguageTafsirTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  @Test
  fun availableLanguages_andBooksForLanguage_mapVerifiedEditionsCorrectly() {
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

    val arBooks = OnlineTafsirRepository.booksForLanguage(TafsirLanguage.AR)
    assertEquals(listOf(TafsirBook.MUYASSAR, TafsirBook.JALALAYN), arBooks)
    assertTrue(arBooks.all { it.providerId == OnlineTafsirRepository.PROVIDER_ALQURAN_CLOUD })

    val enBooks = OnlineTafsirRepository.booksForLanguage(TafsirLanguage.EN)
    assertEquals(listOf(TafsirBook.ENGLISH_IBN_KATHIR, TafsirBook.ENGLISH_SAHIH), enBooks)
    assertEquals("en-tafisr-ibn-kathir", TafsirBook.ENGLISH_IBN_KATHIR.editionId)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, TafsirBook.ENGLISH_IBN_KATHIR.providerId)
    assertEquals("en.sahih", TafsirBook.ENGLISH_SAHIH.editionId)
    assertEquals(OnlineTafsirRepository.PROVIDER_ALQURAN_CLOUD, TafsirBook.ENGLISH_SAHIH.providerId)

    val urBooks = OnlineTafsirRepository.booksForLanguage(TafsirLanguage.UR)
    assertEquals(listOf(TafsirBook.URDU_IBN_KATHIR), urBooks)
    assertEquals("ur-tafseer-ibn-e-kaseer", TafsirBook.URDU_IBN_KATHIR.editionId)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, TafsirBook.URDU_IBN_KATHIR.providerId)
    assertTrue(TafsirBook.URDU_IBN_KATHIR.isRtl)
  }

  @Test
  fun parseAndValidateSpa5kResponse_parsesEnglishAndUrduJsonAndRejectsInvalidPayloads() {
    val englishJson = TafsirJsonCodec.encodeObject(
      linkedMapOf(
        "ayah" to 1,
        "surah" to 1,
        "text" to "<p>In the Name of Allah, the Most Gracious, the Most Merciful.</p><br/>Al-Fatihah opens the Book of Allah.",
      )
    )
    val englishEntry = OnlineTafsirRepository.parseAndValidateSpa5kResponse(
      rawJson = englishJson,
      expectedBook = TafsirBook.ENGLISH_IBN_KATHIR,
      expectedSurah = 1,
      expectedAyah = 1,
    )
    assertNotNull(englishEntry)
    assertEquals(TafsirBook.ENGLISH_IBN_KATHIR, englishEntry!!.book)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, englishEntry.providerName)
    assertEquals(TafsirOrigin.VERIFIED_ONLINE_API, englishEntry.origin)
    assertFalse(englishEntry.text.contains("<p>"))
    assertTrue(englishEntry.text.contains("In the Name of Allah"))
    assertTrue(englishEntry.text.contains("Al-Fatihah opens the Book of Allah."))

    val urduJson = TafsirJsonCodec.encodeObject(
      linkedMapOf(
        "ayah" to 1,
        "surah" to 112,
        "text" to "کہہ دیجئے کہ وہ اللہ تعالیٰ ایک ہی ہے۔",
      )
    )
    val urduEntry = OnlineTafsirRepository.parseAndValidateSpa5kResponse(
      rawJson = urduJson,
      expectedBook = TafsirBook.URDU_IBN_KATHIR,
      expectedSurah = 112,
      expectedAyah = 1,
    )
    assertNotNull(urduEntry)
    assertEquals(TafsirBook.URDU_IBN_KATHIR, urduEntry!!.book)
    assertEquals("کہہ دیجئے کہ وہ اللہ تعالیٰ ایک ہی ہے۔", urduEntry.text)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, urduEntry.providerName)

    // Blank, HTML-only, missing text, malformed JSON, and mismatched coordinates are rejected
    assertNull(
      OnlineTafsirRepository.parseAndValidateSpa5kResponse(
        rawJson = """{"ayah":1,"surah":1,"text":""}""",
        expectedBook = TafsirBook.ENGLISH_IBN_KATHIR,
        expectedSurah = 1,
        expectedAyah = 1,
      )
    )
    assertNull(
      OnlineTafsirRepository.parseAndValidateSpa5kResponse(
        rawJson = """{"ayah":1,"surah":1,"text":"   \n  "}""",
        expectedBook = TafsirBook.URDU_IBN_KATHIR,
        expectedSurah = 1,
        expectedAyah = 1,
      )
    )
    assertNull(
      OnlineTafsirRepository.parseAndValidateSpa5kResponse(
        rawJson = """{"ayah":1,"surah":1,"text":"<p>  </p>"}""",
        expectedBook = TafsirBook.ENGLISH_IBN_KATHIR,
        expectedSurah = 1,
        expectedAyah = 1,
      )
    )
    assertNull(
      OnlineTafsirRepository.parseAndValidateSpa5kResponse(
        rawJson = """{"ayah":1,"surah":1}""",
        expectedBook = TafsirBook.ENGLISH_IBN_KATHIR,
        expectedSurah = 1,
        expectedAyah = 1,
      )
    )
    assertNull(
      OnlineTafsirRepository.parseAndValidateSpa5kResponse(
        rawJson = "not-json",
        expectedBook = TafsirBook.ENGLISH_IBN_KATHIR,
        expectedSurah = 1,
        expectedAyah = 1,
      )
    )
    assertNull(
      OnlineTafsirRepository.parseAndValidateSpa5kResponse(
        rawJson = """{"ayah":2,"surah":1,"text":"Wrong ayah"}""",
        expectedBook = TafsirBook.ENGLISH_IBN_KATHIR,
        expectedSurah = 1,
        expectedAyah = 1,
      )
    )
  }

  @Test
  fun resolveTafsir_withSpa5kProvider_cachesToV2AndServesOffline() {
    val filesRoot = tempFolder.newFolder("files_spa5k_cache")
    val expectedEnglishText = "Tafsir Ibn Kathir verified commentary for Surah Al-Fatihah 1:2."
    val spa5kJson = TafsirJsonCodec.encodeObject(
      linkedMapOf(
        "surah" to 1,
        "ayah" to 2,
        "text" to expectedEnglishText,
      )
    )

    assertFalse(
      OnlineTafsirRepository.isCachedOffline(filesRoot, TafsirBook.ENGLISH_IBN_KATHIR, 1, 2)
    )

    // Online fetch caches into tafsir_cache_v2/en-tafisr-ibn-kathir/1_2.json
    val onlineResult = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 2,
      book = TafsirBook.ENGLISH_IBN_KATHIR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { _, _, _ -> RawTafsirHttpResponse(200, spa5kJson) },
    )
    assertTrue(onlineResult is TafsirLoadResult.Success)
    val onlineEntry = (onlineResult as TafsirLoadResult.Success).entry
    assertEquals(TafsirOrigin.VERIFIED_ONLINE_API, onlineEntry.origin)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, onlineEntry.providerName)
    assertEquals(expectedEnglishText, onlineEntry.text)

    val cacheFile = OnlineTafsirRepository.verifiedCacheFileFor(
      filesRoot = filesRoot,
      book = TafsirBook.ENGLISH_IBN_KATHIR,
      surahNumber = 1,
      ayahNumber = 2,
    )
    assertTrue("Expected cache file under tafsir_cache_v2", cacheFile.exists())
    assertTrue(
      OnlineTafsirRepository.isCachedOffline(filesRoot, TafsirBook.ENGLISH_IBN_KATHIR, 1, 2)
    )

    // Subsequent offline call returns VERIFIED_DISK_CACHE without touching network
    val offlineResult = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 2,
      book = TafsirBook.ENGLISH_IBN_KATHIR,
      allowNetwork = false,
      isOnline = { false },
      networkFetch = { _, _, _ -> throw AssertionError("Network must not be called offline") },
    )
    assertTrue(offlineResult is TafsirLoadResult.Success)
    val offlineEntry = (offlineResult as TafsirLoadResult.Success).entry
    assertEquals(TafsirOrigin.VERIFIED_DISK_CACHE, offlineEntry.origin)
    assertEquals(OnlineTafsirRepository.PROVIDER_SPA5K_TAFSIR, offlineEntry.providerName)
    assertEquals(expectedEnglishText, offlineEntry.text)

    // Same verification for Urdu Ibn Kathir
    val expectedUrduText = "تمام تعریفیں اللہ تعالیٰ کے لیے ہیں جو تمام جہانوں کا پالنے والا ہے۔"
    val urduJson = TafsirJsonCodec.encodeObject(
      linkedMapOf(
        "surah" to 1,
        "ayah" to 2,
        "text" to expectedUrduText,
      )
    )
    val urduOnline = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 2,
      book = TafsirBook.URDU_IBN_KATHIR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { _, _, _ -> RawTafsirHttpResponse(200, urduJson) },
    )
    assertTrue(urduOnline is TafsirLoadResult.Success)
    assertTrue(OnlineTafsirRepository.isCachedOffline(filesRoot, TafsirBook.URDU_IBN_KATHIR, 1, 2))

    val urduOffline = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 2,
      book = TafsirBook.URDU_IBN_KATHIR,
      allowNetwork = false,
      isOnline = { false },
      networkFetch = { _, _, _ -> throw AssertionError("Network must not be called offline") },
    )
    assertTrue(urduOffline is TafsirLoadResult.Success)
    assertEquals(TafsirOrigin.VERIFIED_DISK_CACHE, (urduOffline as TafsirLoadResult.Success).entry.origin)
    assertEquals(expectedUrduText, urduOffline.entry.text)
  }
}
