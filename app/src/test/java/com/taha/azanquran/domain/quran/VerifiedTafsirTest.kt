package com.taha.azanquran.domain.quran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/**
 * Pure-JVM verification suite covering all Tafsir accuracy, attribution, offline/online,
 * mismatch-rejection, and legacy-cache-upgrade invariants.
 */
class VerifiedTafsirTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private fun validApiPayload(
    surah: Int,
    ayah: Int,
    editionId: String,
    text: String,
  ): String = TafsirJsonCodec.encodeObject(
    linkedMapOf(
      "code" to 200,
      "status" to "OK",
      "data" to linkedMapOf(
        "numberInSurah" to ayah,
        "text" to text,
        "edition" to linkedMapOf("identifier" to editionId),
        "surah" to linkedMapOf("number" to surah),
      ),
    )
  )

  private fun validLocalBundleJson(
    book: TafsirBook = TafsirBook.MUYASSAR,
    surah: Int = 1,
    ayah: Int = 1,
    text: String = "نص تجريبي موثّق للتفسير الأصلي للآية الأولى من سورة الفاتحة.",
    verified: Boolean = true,
  ): String = TafsirJsonCodec.encodeObject(
    linkedMapOf(
      "schemaVersion" to BundledTafsirStore.VERIFIED_BUNDLE_SCHEMA_VERSION,
      "verified" to verified,
      "editionId" to book.editionId,
      "sourceTitleAr" to book.titleAr,
      "sourceTitleEn" to book.titleEn,
      "provider" to "King Fahd Glorious Quran Printing Complex",
      "license" to "Verbatim non-altered distribution with attribution",
      "attributionAr" to book.attributionAr,
      "attributionEn" to book.attributionEn,
      "entries" to listOf(
        linkedMapOf(
          "surah" to surah,
          "ayah" to ayah,
          "editionId" to book.editionId,
          "text" to text,
        )
      ),
    )
  )

  // 1. Valid verified local text
  @Test
  fun validLocalBundle_returnsExactVerifiedTextOfflineWithoutNetwork() {
    val filesRoot = tempFolder.newFolder("files_local_valid")
    val expectedText = "نص موثق مطابق للآية 1:1 من المصدر المعتمد."
    val bundle = BundledTafsirStore.parseVerifiedBundle(
      json = validLocalBundleJson(book = TafsirBook.MUYASSAR, surah = 1, ayah = 1, text = expectedText),
      expectedBook = TafsirBook.MUYASSAR,
    )
    assertNotNull(bundle)

    var networkCalled = false
    val result = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 1,
      book = TafsirBook.MUYASSAR,
      allowNetwork = false,
      isOnline = { false },
      localBundleLookup = { b, s, a -> BundledTafsirStore.getVerifiedTafsirFromBundle(bundle, b, s, a) },
      networkFetch = { _, _, _ ->
        networkCalled = true
        RawTafsirHttpResponse(200, "")
      },
    )

    assertFalse(networkCalled)
    assertTrue(result is TafsirLoadResult.Success)
    val entry = (result as TafsirLoadResult.Success).entry
    assertEquals(1, entry.surahNumber)
    assertEquals(1, entry.ayahNumber)
    assertEquals(TafsirBook.MUYASSAR, entry.book)
    assertEquals(expectedText, entry.text)
    assertEquals(TafsirOrigin.VERIFIED_LOCAL_BUNDLE, entry.origin)
  }

  // 2. Missing data & never substituting another book or generating text
  @Test
  fun missingLocalEntryAndDifferentBook_neverSubstitutesOrGeneratesTafsir() {
    val filesRoot = tempFolder.newFolder("files_missing")
    val muyassarBundle = BundledTafsirStore.parseVerifiedBundle(
      json = validLocalBundleJson(book = TafsirBook.MUYASSAR, surah = 1, ayah = 1),
      expectedBook = TafsirBook.MUYASSAR,
    )
    assertNotNull(muyassarBundle)

    // Missing ayah (2:43) in local bundle while offline -> OfflineUnavailable, NEVER generated text
    val missingAyahResult = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 2,
      ayahNumber = 43,
      book = TafsirBook.MUYASSAR,
      allowNetwork = false,
      isOnline = { false },
      localBundleLookup = { b, s, a -> BundledTafsirStore.getVerifiedTafsirFromBundle(muyassarBundle, b, s, a) },
    )
    assertTrue(missingAyahResult is TafsirLoadResult.OfflineUnavailable)

    // Requesting Al-Jalalayn for 1:1 when only Al-Muyassar is bundled -> NEVER substitutes Al-Muyassar
    val differentBookResult = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 1,
      book = TafsirBook.JALALAYN,
      allowNetwork = false,
      isOnline = { false },
      localBundleLookup = { b, s, a -> BundledTafsirStore.getVerifiedTafsirFromBundle(muyassarBundle, b, s, a) },
    )
    assertTrue(differentBookResult is TafsirLoadResult.OfflineUnavailable)
    assertEquals(TafsirBook.JALALAYN, (differentBookResult as TafsirLoadResult.OfflineUnavailable).book)
  }

  // 3. Offline behavior: verified disk cache works offline; missing entry returns exact Arabic message state
  @Test
  fun offlineMode_servesVerifiedDiskCacheAndReturnsOfflineUnavailableWhenMissing() {
    val filesRoot = tempFolder.newFolder("files_offline")
    val verbatimText = "نص التفسير الميسر الأصلي المحفوظ بعد التحقق للآية 2:255."

    // First fetch online -> caches in verified v2 schema
    val onlineResult = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 2,
      ayahNumber = 255,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { book, s, a ->
        RawTafsirHttpResponse(200, validApiPayload(s, a, book.editionId, verbatimText))
      },
    )
    assertTrue(onlineResult is TafsirLoadResult.Success)
    assertEquals(TafsirOrigin.VERIFIED_ONLINE_API, (onlineResult as TafsirLoadResult.Success).entry.origin)

    // Now go offline: 2:255 MUST be served from VERIFIED_DISK_CACHE
    val offlineCached = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 2,
      ayahNumber = 255,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { false },
      networkFetch = { _, _, _ -> throw AssertionError("Network must not be called while offline") },
    )
    assertTrue(offlineCached is TafsirLoadResult.Success)
    val cachedEntry = (offlineCached as TafsirLoadResult.Success).entry
    assertEquals(TafsirOrigin.VERIFIED_DISK_CACHE, cachedEntry.origin)
    assertEquals(verbatimText, cachedEntry.text)

    // Uncached ayah while offline -> OfflineUnavailable + exact required Arabic message constant
    val offlineMissing = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 18,
      ayahNumber = 10,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { false },
    )
    assertTrue(offlineMissing is TafsirLoadResult.OfflineUnavailable)
    assertEquals(
      "التفسير غير متاح حاليًا دون اتصال بالإنترنت",
      OnlineTafsirRepository.OFFLINE_UNAVAILABLE_MESSAGE_AR,
    )
  }

  // 4. Network and HTTP load failure + clean retry recovery
  @Test
  fun loadFailure_returnsNetworkErrorWithoutFallbackAndRecoversOnRetry() {
    val filesRoot = tempFolder.newFolder("files_retry")

    val ioFailure = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 112,
      ayahNumber = 1,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { _, _, _ -> RawTafsirHttpResponse(0, null, IOException("Timeout")) },
    )
    assertTrue(ioFailure is TafsirLoadResult.NetworkError)
    assertEquals(TafsirErrorReason.NETWORK_FAILURE, (ioFailure as TafsirLoadResult.NetworkError).reason)

    val httpFailure = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 112,
      ayahNumber = 1,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { _, _, _ -> RawTafsirHttpResponse(503, "Service Unavailable") },
    )
    assertTrue(httpFailure is TafsirLoadResult.NetworkError)
    assertEquals(TafsirErrorReason.HTTP_ERROR, (httpFailure as TafsirLoadResult.NetworkError).reason)

    // Retry succeeds when API responds with verified matching payload
    val verifiedText = "نص التفسير الموثق لسورة الإخلاص الآية 1."
    val retrySuccess = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 112,
      ayahNumber = 1,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { book, s, a ->
        RawTafsirHttpResponse(200, validApiPayload(s, a, book.editionId, verifiedText))
      },
    )
    assertTrue(retrySuccess is TafsirLoadResult.Success)
    assertEquals(verifiedText, (retrySuccess as TafsirLoadResult.Success).entry.text)
  }

  // 5. Ayah, Surah, and Edition mismatch rejection (both API & disk cache)
  @Test
  fun mismatchInSurahAyahOrEdition_isStrictlyRejectedAndNeverCached() {
    val filesRoot = tempFolder.newFolder("files_mismatch")

    // Wrong ayah returned by API (2:256 instead of 2:255)
    val wrongAyah = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 2,
      ayahNumber = 255,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { _, _, _ ->
        RawTafsirHttpResponse(200, validApiPayload(2, 256, TafsirBook.MUYASSAR.editionId, "نص آية أخرى"))
      },
    )
    assertTrue(wrongAyah is TafsirLoadResult.NetworkError)
    assertEquals(
      TafsirErrorReason.INVALID_OR_MISMATCHED_RESPONSE,
      (wrongAyah as TafsirLoadResult.NetworkError).reason,
    )
    assertFalse(
      OnlineTafsirRepository.verifiedCacheFileFor(filesRoot, TafsirBook.MUYASSAR, 2, 255).exists()
    )

    // Wrong surah returned by API (3:1 instead of 2:1)
    val wrongSurah = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 2,
      ayahNumber = 1,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { _, _, _ ->
        RawTafsirHttpResponse(200, validApiPayload(3, 1, TafsirBook.MUYASSAR.editionId, "نص سورة أخرى"))
      },
    )
    assertTrue(wrongSurah is TafsirLoadResult.NetworkError)
    assertEquals(
      TafsirErrorReason.INVALID_OR_MISMATCHED_RESPONSE,
      (wrongSurah as TafsirLoadResult.NetworkError).reason,
    )

    // Wrong edition returned by API (ar.jalalayn instead of ar.muyassar)
    val wrongEdition = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 1,
      ayahNumber = 1,
      book = TafsirBook.MUYASSAR,
      allowNetwork = true,
      isOnline = { true },
      networkFetch = { _, _, _ ->
        RawTafsirHttpResponse(200, validApiPayload(1, 1, TafsirBook.JALALAYN.editionId, "نص الجلالين"))
      },
    )
    assertTrue(wrongEdition is TafsirLoadResult.NetworkError)
    assertEquals(
      TafsirErrorReason.INVALID_OR_MISMATCHED_RESPONSE,
      (wrongEdition as TafsirLoadResult.NetworkError).reason,
    )

    // Tampered disk cache with wrong ayah inside file is rejected & deleted
    val tamperedFile = OnlineTafsirRepository.verifiedCacheFileFor(filesRoot, TafsirBook.MUYASSAR, 1, 2)
    tamperedFile.parentFile?.mkdirs()
    tamperedFile.writeText(
      TafsirJsonCodec.encodeObject(
        linkedMapOf(
          "schemaVersion" to OnlineTafsirRepository.VERIFIED_CACHE_SCHEMA_VERSION,
          "surahNumber" to 1,
          "ayahNumber" to 3, // mismatch!
          "editionId" to TafsirBook.MUYASSAR.editionId,
          "provider" to OnlineTafsirRepository.PROVIDER_ALQURAN_CLOUD,
          "text" to "نص لا يطابق الآية المطلوبة",
        )
      ),
      Charsets.UTF_8,
    )
    assertNull(OnlineTafsirRepository.readVerifiedCache(filesRoot, TafsirBook.MUYASSAR, 1, 2))
    assertFalse("Tampered cache file must be deleted", tamperedFile.exists())
  }

  // 6. Legacy cache upgrade & protection against generated explanations under scholarly titles
  @Test
  fun legacyCacheUpgrade_purgesOldUnverifiedCachePreservesUserDataAndBlocksGeneratedText() {
    val filesRoot = tempFolder.newFolder("files_upgrade")

    // Simulate legacy unverified plain-text cache from old app version
    val legacyDir = File(filesRoot, "tafsir_cache/ar.muyassar").apply { mkdirs() }
    val legacyFile = File(legacyDir, "2_43.txt")
    val legacyGeneratedText =
      "الآية (43) من سورة البقرة: بيان فضل إقامة الصلاة وذكر الله وتسبيحه وتنزيهه عما لا يليق بجلاله. أطول سور القرآن."
    legacyFile.writeText(legacyGeneratedText, Charsets.UTF_8)

    // Simulate user data that MUST survive cache upgrade untouched
    val ayahNotesFile = File(filesRoot, "ayah_notes.json")
    ayahNotesFile.writeText("""{"2_255":"تدبر شخصي مهم"}""", Charsets.UTF_8)
    val personalDuasFile = File(filesRoot, "personal_duas.json")
    personalDuasFile.writeText("""[{"id":"1","text":"دعاء خاص"}]""", Charsets.UTF_8)
    val audioFile = File(filesRoot, "quran_audio/alafasy/1.mp3").apply { parentFile?.mkdirs() }
    audioFile.writeBytes(byteArrayOf(1, 2, 3, 4))

    // Resolve offline -> legacy cache must be purged, NOT returned, and user data preserved
    val result = OnlineTafsirRepository.resolveTafsir(
      filesRoot = filesRoot,
      surahNumber = 2,
      ayahNumber = 43,
      book = TafsirBook.MUYASSAR,
      allowNetwork = false,
      isOnline = { false },
    )
    assertTrue(result is TafsirLoadResult.OfflineUnavailable)
    assertFalse("Legacy unverified tafsir_cache must be removed", File(filesRoot, "tafsir_cache").exists())
    assertTrue("User Ayah notes must be preserved", ayahNotesFile.exists())
    assertEquals("""{"2_255":"تدبر شخصي مهم"}""", ayahNotesFile.readText(Charsets.UTF_8))
    assertTrue("User personal duas must be preserved", personalDuasFile.exists())
    assertTrue("User downloaded audio must be preserved", audioFile.exists())

    // Even if generated text is injected into a v2 cache file or unverified local bundle, it is strictly blocked
    val poisonedV2 = OnlineTafsirRepository.verifiedCacheFileFor(filesRoot, TafsirBook.MUYASSAR, 2, 43)
    poisonedV2.parentFile?.mkdirs()
    poisonedV2.writeText(
      TafsirJsonCodec.encodeObject(
        linkedMapOf(
          "schemaVersion" to OnlineTafsirRepository.VERIFIED_CACHE_SCHEMA_VERSION,
          "surahNumber" to 2,
          "ayahNumber" to 43,
          "editionId" to TafsirBook.MUYASSAR.editionId,
          "provider" to OnlineTafsirRepository.PROVIDER_ALQURAN_CLOUD,
          "text" to legacyGeneratedText,
        )
      ),
      Charsets.UTF_8,
    )
    assertNull(OnlineTafsirRepository.readVerifiedCache(filesRoot, TafsirBook.MUYASSAR, 2, 43))
    assertFalse("Poisoned generated v2 cache must be deleted", poisonedV2.exists())

    val generatedBundle = BundledTafsirStore.parseVerifiedBundle(
      json = validLocalBundleJson(book = TafsirBook.MUYASSAR, surah = 2, ayah = 43, text = legacyGeneratedText),
      expectedBook = TafsirBook.MUYASSAR,
    )
    assertNull("Bundle containing only generated text must be rejected", generatedBundle)

    val unverifiedBundle = BundledTafsirStore.parseVerifiedBundle(
      json = validLocalBundleJson(book = TafsirBook.MUYASSAR, surah = 1, ayah = 1, verified = false),
      expectedBook = TafsirBook.MUYASSAR,
    )
    assertNull("Unverified bundle (verified=false) must be rejected", unverifiedBundle)
  }
}
