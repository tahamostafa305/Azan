package com.taha.azanquran

import com.taha.azanquran.domain.quran.MadinaMushafAssetPackHelper
import com.taha.azanquran.domain.quran.MadinaMushafPageCache
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MadinaMushafPageCacheTest {

  @Test
  fun formatsAssetPathsAndRemoteUrlsWithThreeDigitPadding() {
    assertEquals("madina_pages/page_001.webp", MadinaMushafPageCache.assetPathWebp(1))
    assertEquals("madina_pages/page_001.png", MadinaMushafPageCache.assetPathPng(1))
    assertEquals("madina_pages/page_604.png", MadinaMushafPageCache.assetPathPng(604))
    assertEquals(
      "https://android.quran.com/data/width_1260/page007.png",
      MadinaMushafPageCache.remoteUrlHighRes(7),
    )
    assertEquals(
      "https://android.quran.com/data/width_1024/page604.png",
      MadinaMushafPageCache.remoteUrlStandardRes(604),
    )
  }

  @Test
  fun validatesPageNumberBounds() {
    assertFalse(MadinaMushafPageCache.isValidPageNumber(0))
    assertTrue(MadinaMushafPageCache.isValidPageNumber(1))
    assertTrue(MadinaMushafPageCache.isValidPageNumber(302))
    assertTrue(MadinaMushafPageCache.isValidPageNumber(604))
    assertFalse(MadinaMushafPageCache.isValidPageNumber(605))
  }

  @Test
  fun assetPackHelperPrefersWebpOverPngAndRejectsTruncatedFiles() {
    val tempDir = Files.createTempDirectory("mushaf_pack_test").toFile()
    try {
      val validBytes = ByteArray(5000) { 1 }
      val tinyBytes = ByteArray(100) { 1 }

      val p1Webp = File(tempDir, "page_001.webp").apply { writeBytes(validBytes) }
      File(tempDir, "page_001.png").writeBytes(validBytes)
      val p2Png = File(tempDir, "page_002.png").apply { writeBytes(validBytes) }
      File(tempDir, "page_003.webp").writeBytes(tinyBytes)

      assertEquals(p1Webp.name, MadinaMushafAssetPackHelper.resolvePageFileInDir(tempDir, 1)?.name)
      assertEquals(p2Png.name, MadinaMushafAssetPackHelper.resolvePageFileInDir(tempDir, 2)?.name)
      assertNull(MadinaMushafAssetPackHelper.resolvePageFileInDir(tempDir, 3))
      assertNull(MadinaMushafAssetPackHelper.resolvePageFileInDir(tempDir, 0))
      assertNotNull(MadinaMushafAssetPackHelper.resolvePageFileInDir(tempDir, 2))
    } finally {
      tempDir.deleteRecursively()
    }
  }
}
