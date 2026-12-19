package com.taha.azanquran

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.quran.MushafEdition
import com.taha.azanquran.domain.quran.MushafEditionPackManager
import com.taha.azanquran.domain.quran.MushafEditionPackManifestItem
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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V400MushafEditionPackTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    MushafEditionPackManager.resetTestHooks()
    context.getSharedPreferences("taha_mushaf_edition", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
    MushafEditionPackManager.packsRootDirectory(context.filesDir).deleteRecursively()
  }

  @After
  fun tearDown() {
    MushafEditionPackManager.resetTestHooks()
    context.getSharedPreferences("taha_mushaf_edition", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
    MushafEditionPackManager.packsRootDirectory(context.filesDir).deleteRecursively()
  }

  @Test
  fun mushafEditionEnum_containsExpectedMetadataAndBundledFlags() {
    assertEquals(4, MushafEdition.entries.size)

    assertTrue(MushafEdition.MADINA_HAFS.isBundled)
    assertEquals("madina_hafs", MushafEdition.MADINA_HAFS.id)
    assertTrue(MushafEdition.MADINA_HAFS.titleAr.isNotBlank())
    assertTrue(MushafEdition.MADINA_HAFS.titleEn.isNotBlank())
    assertTrue(MushafEdition.MADINA_HAFS.subtitleAr.isNotBlank())
    assertTrue(MushafEdition.MADINA_HAFS.subtitleEn.isNotBlank())

    listOf(
      MushafEdition.TAJWEED_COLORED to "tajweed_colored",
      MushafEdition.INDO_PAK to "indo_pak",
      MushafEdition.WARSH to "warsh",
    ).forEach { (edition, expectedId) ->
      assertFalse(edition.isBundled)
      assertEquals(expectedId, edition.id)
      assertEquals(MushafEditionPackManager.STATUS_UNAVAILABLE_AR, edition.subtitleAr)
      assertTrue(edition.titleAr.isNotBlank())
      assertTrue(edition.titleEn.isNotBlank())
    }

    assertEquals(MushafEdition.WARSH, MushafEdition.fromId("warsh"))
    assertEquals(MushafEdition.MADINA_HAFS, MushafEdition.fromId("unknown_edition"))
  }

  @Test
  fun parseManifestJson_parsesValidItemsAndSkipsInvalidOrMalformed() {
    val validSha = "b".repeat(64)
    val rawJson = """
      {
        "version": 1,
        "editions": [
          {
            "editionId": "tajweed_colored",
            "nameAr": "مصحف التجويد الملون",
            "nameEn": "Tajweed Colored Mushaf",
            "downloadUrl": "https://example.com/tajweed_colored_pack.zip",
            "sizeBytes": 1234567,
            "sha256": "$validSha",
            "pageCount": 604
          },
          {
            "editionId": "",
            "downloadUrl": "https://example.com/empty_id.zip",
            "sha256": "$validSha"
          },
          {
            "editionId": "indo_pak",
            "downloadUrl": "   ",
            "sha256": "$validSha"
          },
          {
            "editionId": "warsh",
            "downloadUrl": "https://example.com/warsh.zip",
            "sha256": ""
          }
        ]
      }
    """.trimIndent()

    val parsed = MushafEditionPackManager.parseManifestJson(rawJson)
    assertEquals(1, parsed.size)
    val item = parsed.first()
    assertEquals("tajweed_colored", item.editionId)
    assertEquals("مصحف التجويد الملون", item.nameAr)
    assertEquals("Tajweed Colored Mushaf", item.nameEn)
    assertEquals("https://example.com/tajweed_colored_pack.zip", item.downloadUrl)
    assertEquals(1234567L, item.sizeBytes)
    assertEquals(validSha, item.sha256)
    assertEquals(604, item.pageCount)

    assertTrue(MushafEditionPackManager.parseManifestJson("").isEmpty())
    assertTrue(MushafEditionPackManager.parseManifestJson("{not-valid-json").isEmpty())
  }

  @Test
  fun verifyFileSha256_acceptsMatchingHashAndRejectsMismatch() {
    val tempRoot = tempFolder.newFolder("sha_test")
    val sampleFile = File(tempRoot, "pack.zip")
    val bytes = "Authentic Mushaf Page Archive".toByteArray(Charsets.UTF_8)
    sampleFile.writeBytes(bytes)

    val expectedHex = sha256Hex(bytes)
    assertTrue(MushafEditionPackManager.verifyFileSha256(sampleFile, expectedHex))
    assertTrue(MushafEditionPackManager.verifyFileSha256(sampleFile, " ${expectedHex.uppercase(Locale.US)} "))
    assertFalse(MushafEditionPackManager.verifyFileSha256(sampleFile, "0".repeat(64)))
    assertFalse(MushafEditionPackManager.verifyFileSha256(sampleFile, ""))
    assertFalse(MushafEditionPackManager.verifyFileSha256(File(tempRoot, "missing.zip"), expectedHex))
  }

  @Test
  fun activeEditionPersistence_defaultsToMadinaAndPersistsInSharedPrefs() {
    assertEquals(MushafEdition.MADINA_HAFS, MushafEditionPackManager.getActiveEdition(context))
    assertEquals(MushafEdition.MADINA_HAFS, MushafEditionPackManager.resolveEffectiveEdition(context))

    MushafEditionPackManager.setActiveEdition(context, MushafEdition.WARSH)
    assertEquals(MushafEdition.WARSH, MushafEditionPackManager.getActiveEdition(context))
    assertEquals(
      MushafEdition.WARSH.id,
      context.getSharedPreferences("taha_mushaf_edition", Context.MODE_PRIVATE)
        .getString("active_edition_id", null),
    )
    // Without installed pack files, effective edition falls back to MADINA_HAFS gracefully.
    assertEquals(MushafEdition.MADINA_HAFS, MushafEditionPackManager.resolveEffectiveEdition(context))
  }

  @Test
  fun packLifecycle_installSizeAndDeleteInTempDirectory() {
    val filesRoot = tempFolder.newFolder("files_root")

    // Bundled edition is always installed and cannot be deleted.
    assertTrue(MushafEditionPackManager.isPackInstalled(filesRoot, MushafEdition.MADINA_HAFS))
    assertEquals(0L, MushafEditionPackManager.installedSizeBytes(filesRoot, MushafEdition.MADINA_HAFS))
    assertFalse(MushafEditionPackManager.deletePack(filesRoot, MushafEdition.MADINA_HAFS))

    // External edition starts uninstalled.
    assertFalse(MushafEditionPackManager.isPackInstalled(filesRoot, MushafEdition.INDO_PAK))
    assertEquals(0L, MushafEditionPackManager.installedSizeBytes(filesRoot, MushafEdition.INDO_PAK))

    // A lingering .tmp file does not count as an installed pack.
    val editionDir = MushafEditionPackManager.editionDir(filesRoot, MushafEdition.INDO_PAK).apply { mkdirs() }
    File(editionDir, "indo_pak_pack.zip.tmp").writeBytes(ByteArray(256) { 1 })
    assertFalse(MushafEditionPackManager.isPackInstalled(filesRoot, MushafEdition.INDO_PAK))
    assertEquals(0L, MushafEditionPackManager.installedSizeBytes(filesRoot, MushafEdition.INDO_PAK))

    // A verified pack file counts as installed and reports exact byte size.
    val packFile = File(editionDir, "indo_pak_pack.zip")
    packFile.writeBytes(ByteArray(2048) { 7 })
    assertTrue(MushafEditionPackManager.isPackInstalled(filesRoot, MushafEdition.INDO_PAK))
    assertEquals(2048L, MushafEditionPackManager.installedSizeBytes(filesRoot, MushafEdition.INDO_PAK))

    // Deleting the pack removes it cleanly.
    assertTrue(MushafEditionPackManager.deletePack(filesRoot, MushafEdition.INDO_PAK))
    assertFalse(MushafEditionPackManager.isPackInstalled(filesRoot, MushafEdition.INDO_PAK))
    assertEquals(0L, MushafEditionPackManager.installedSizeBytes(filesRoot, MushafEdition.INDO_PAK))
    assertFalse(editionDir.exists())
  }

  @Test
  fun fetchManifestAndDownloadPack_handlesOfflineSuccessAndShaMismatch() = runBlocking {
    val filesRoot = tempFolder.newFolder("download_root")

    MushafEditionPackManager.manifestTextFetcher = {
      throw IOException("Network unavailable")
    }
    assertTrue(MushafEditionPackManager.fetchManifest().isFailure)

    val payload = ByteArray(4096) { idx -> (idx % 199).toByte() }
    val validSha = sha256Hex(payload)
    val item = MushafEditionPackManifestItem(
      editionId = MushafEdition.TAJWEED_COLORED.id,
      nameAr = "مصحف التجويد الملون",
      nameEn = "Tajweed Colored Mushaf",
      downloadUrl = "https://example.com/tajweed_colored_pack.zip",
      sizeBytes = payload.size.toLong(),
      sha256 = validSha,
      pageCount = 604,
    )

    MushafEditionPackManager.downloadStreamOpener = {
      MushafEditionPackManager.DownloadStream(
        inputStream = ByteArrayInputStream(payload),
        contentLength = payload.size.toLong(),
      )
    }

    val progress = mutableListOf<Float>()
    val okResult = MushafEditionPackManager.downloadAndVerifyPack(filesRoot, item) { progress.add(it) }
    assertTrue(okResult.isSuccess)
    assertEquals(1f, progress.last())
    assertTrue(MushafEditionPackManager.isPackInstalled(filesRoot, MushafEdition.TAJWEED_COLORED))
    assertEquals(payload.size.toLong(), MushafEditionPackManager.installedSizeBytes(filesRoot, MushafEdition.TAJWEED_COLORED))

    // Reject SHA-256 mismatch and clean up .tmp without corrupting installed state.
    assertTrue(MushafEditionPackManager.deletePack(filesRoot, MushafEdition.TAJWEED_COLORED))
    val badItem = item.copy(sha256 = "f".repeat(64))
    val failResult = MushafEditionPackManager.downloadAndVerifyPack(filesRoot, badItem)
    assertTrue(failResult.isFailure)
    assertFalse(MushafEditionPackManager.isPackInstalled(filesRoot, MushafEdition.TAJWEED_COLORED))
    val editionDir = MushafEditionPackManager.editionDir(filesRoot, MushafEdition.TAJWEED_COLORED)
    assertFalse(File(editionDir, "tajweed_colored_pack.zip.tmp").exists())
  }

  private fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString(separator = "") { b -> String.format(Locale.US, "%02x", b) }
  }
}
