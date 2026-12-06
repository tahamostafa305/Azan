package com.taha.azanquran.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MuezzinSoundPackManagerTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    MuezzinSoundPackManager.resetTestHooks()
    MuezzinSoundPackManager.setManifestUrl(context, null)
    MuezzinSoundPackManager.listDownloadedPacks(context).forEach {
      MuezzinSoundPackManager.deletePack(context, it.id)
    }
    MuezzinSoundPackManager.packsDirectory(context).deleteRecursively()
  }

  @After
  fun tearDown() {
    MuezzinSoundPackManager.resetTestHooks()
    MuezzinSoundPackManager.setManifestUrl(context, null)
    MuezzinSoundPackManager.packsDirectory(context).deleteRecursively()
  }

  @Test
  fun parseManifestJson_parsesValidEntriesAndRejectsInvalidOnes() {
    val validSha = "a".repeat(64)
    val json = """
      {
        "version": 2,
        "packs": [
          {
            "id": "makkah",
            "nameAr": "أذان الحرم المكي",
            "nameEn": "Makkah Azan",
            "muezzinNameAr": "مؤذن الحرم",
            "muezzinNameEn": "Haram Muezzin",
            "fileUrl": "https://example.com/azan_makkah.mp3",
            "sizeBytes": 492824,
            "sha256": "$validSha",
            "isShortClip": false,
            "bundledRawResName": "azan_makkah"
          },
          {
            "id": "",
            "nameAr": "بدون معرف",
            "fileUrl": "https://example.com/no_id.mp3",
            "sizeBytes": 1024,
            "sha256": "$validSha"
          },
          {
            "id": "missing_url",
            "nameAr": "بدون رابط",
            "fileUrl": "   ",
            "sizeBytes": 1024,
            "sha256": "$validSha"
          },
          {
            "id": "missing_sha",
            "nameAr": "بدون بصمة",
            "fileUrl": "https://example.com/no_sha.mp3",
            "sizeBytes": 1024,
            "sha256": ""
          }
        ]
      }
    """.trimIndent()

    val manifest = MuezzinSoundPackManager.parseManifestJson(json)
    assertEquals(2, manifest.version)
    assertEquals(1, manifest.packs.size)
    val entry = manifest.packs.first()
    assertEquals("makkah", entry.id)
    assertEquals("أذان الحرم المكي", entry.nameAr)
    assertEquals("Makkah Azan", entry.nameEn)
    assertEquals(492824L, entry.sizeBytes)
    assertEquals("azan_makkah", entry.bundledRawResName)
    assertFalse(entry.isShortClip)
  }

  @Test
  fun verifyFileSha256_passesMatchingHashAndRejectsMismatch() {
    val dir = MuezzinSoundPackManager.packsDirectory(context).apply { mkdirs() }
    val sampleFile = File(dir, "sample.mp3")
    val payload = "Taha Azan verified audio payload".toByteArray(Charsets.UTF_8)
    sampleFile.writeBytes(payload)

    val expectedHex = sha256Hex(payload)
    assertEquals(expectedHex, MuezzinSoundPackManager.computeSha256Hex(sampleFile))
    assertTrue(MuezzinSoundPackManager.verifyFileSha256(sampleFile, expectedHex))
    assertTrue(MuezzinSoundPackManager.verifyFileSha256(sampleFile, "  ${expectedHex.uppercase(Locale.US)}  "))
    assertFalse(MuezzinSoundPackManager.verifyFileSha256(sampleFile, "0".repeat(64)))
    assertFalse(MuezzinSoundPackManager.verifyFileSha256(File(dir, "missing.mp3"), expectedHex))
  }

  @Test
  fun downloadAndVerifyPack_savesListsAndDeletesPackInAppPrivateStorage() = runBlocking {
    val payload = ByteArray(16 * 1024) { index -> (index % 251).toByte() }
    val expectedSha = sha256Hex(payload)
    val entry = MuezzinSoundPackEntry(
      id = "nasser_qatami",
      nameAr = "أذان الشيخ ناصر القطامي",
      nameEn = "Sheikh Nasser Al-Qatami Azan",
      muezzinNameAr = "الشيخ ناصر القطامي",
      muezzinNameEn = "Sheikh Nasser Al-Qatami",
      fileUrl = "https://example.com/azan_nasser_qatami.mp3",
      sizeBytes = payload.size.toLong(),
      sha256 = expectedSha,
      isShortClip = false,
    )

    MuezzinSoundPackManager.downloadStreamOpener = {
      MuezzinSoundPackManager.DownloadStream(
        inputStream = ByteArrayInputStream(payload),
        contentLength = payload.size.toLong(),
      )
    }

    val progressValues = mutableListOf<Float>()
    val result = MuezzinSoundPackManager.downloadAndVerifyPack(context, entry) { pct ->
      progressValues.add(pct)
    }

    assertTrue("Expected download success", result.isSuccess)
    val downloaded = result.getOrThrow()
    val savedFile = File(downloaded.filePath)
    assertTrue("Downloaded file must exist", savedFile.exists())
    assertEquals(MuezzinSoundPackManager.packsDirectory(context).absolutePath, savedFile.parentFile?.absolutePath)
    assertEquals("nasser_qatami.mp3", savedFile.name)
    assertEquals(payload.size.toLong(), downloaded.sizeBytes)
    assertEquals(expectedSha, downloaded.sha256)
    assertTrue("Progress should reach 1.0", progressValues.lastOrNull() == 1f)
    assertTrue(MuezzinSoundPackManager.fileUriFor(downloaded).startsWith("file://"))

    val listed = MuezzinSoundPackManager.listDownloadedPacks(context)
    assertEquals(1, listed.size)
    assertEquals("nasser_qatami", listed.first().id)

    assertTrue(MuezzinSoundPackManager.deletePack(context, "nasser_qatami"))
    assertFalse("File must be deleted from disk", savedFile.exists())
    assertTrue("Metadata list must be empty after delete", MuezzinSoundPackManager.listDownloadedPacks(context).isEmpty())
  }

  @Test
  fun downloadAndVerifyPack_refusesAndDeletesCorruptDownload() = runBlocking {
    val corruptPayload = "corrupted bytes from tampered download".toByteArray(Charsets.UTF_8)
    val expectedSha = sha256Hex("authentic azan recording".toByteArray(Charsets.UTF_8))
    val entry = MuezzinSoundPackEntry(
      id = "tampered_pack",
      nameAr = "ملف تالف",
      nameEn = "Tampered Pack",
      muezzinNameAr = "مؤذن",
      muezzinNameEn = "Muezzin",
      fileUrl = "https://example.com/tampered.mp3",
      sizeBytes = corruptPayload.size.toLong(),
      sha256 = expectedSha,
    )

    MuezzinSoundPackManager.downloadStreamOpener = {
      MuezzinSoundPackManager.DownloadStream(
        inputStream = ByteArrayInputStream(corruptPayload),
        contentLength = corruptPayload.size.toLong(),
      )
    }

    val result = MuezzinSoundPackManager.downloadAndVerifyPack(context, entry)
    assertTrue("Corrupt download must fail SHA-256 verification", result.isFailure)

    val packsDir = MuezzinSoundPackManager.packsDirectory(context)
    assertFalse(File(packsDir, "tampered_pack.mp3.tmp").exists())
    assertFalse(File(packsDir, "tampered_pack.mp3").exists())
    assertTrue(MuezzinSoundPackManager.listDownloadedPacks(context).isEmpty())
  }

  @Test
  fun fetchManifest_returnsFailureCleanlyWhenOffline() = runBlocking {
    MuezzinSoundPackManager.manifestTextFetcher = {
      throw IOException("Device is offline")
    }
    val result = MuezzinSoundPackManager.fetchManifest(context)
    assertTrue(result.isFailure)
  }

  @Test
  fun manifestUrl_defaultsAndPersistsCustomOverride() {
    assertEquals(
      MuezzinSoundPackManager.DEFAULT_MANIFEST_URL,
      MuezzinSoundPackManager.getManifestUrl(context),
    )
    MuezzinSoundPackManager.setManifestUrl(context, "https://mirror.example.com/manifest.json")
    assertEquals(
      "https://mirror.example.com/manifest.json",
      MuezzinSoundPackManager.getManifestUrl(context),
    )
    MuezzinSoundPackManager.setManifestUrl(context, null)
    assertEquals(
      MuezzinSoundPackManager.DEFAULT_MANIFEST_URL,
      MuezzinSoundPackManager.getManifestUrl(context),
    )
  }

  private fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString(separator = "") { b -> String.format(Locale.US, "%02x", b) }
  }
}
