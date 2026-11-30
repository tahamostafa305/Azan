package com.taha.azanquran.domain

import com.taha.azanquran.domain.quran.MadinaAyahBoundsRepository
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MadinaAyahBoundsRepositoryTest {

  private fun locateAssetsDir(): File {
    val candidates = listOf(
      File("app/src/main/assets"),
      File("src/main/assets"),
    )
    return candidates.firstOrNull { it.isDirectory }
      ?: error("Could not locate app/src/main/assets directory from ${File(".").absolutePath}")
  }

  private fun locateMadinaPagesDir(): File {
    val candidates = listOf(
      File("mushaf_pages_pack/src/main/assets/madina_pages"),
      File("../mushaf_pages_pack/src/main/assets/madina_pages"),
      File("app/src/main/assets/madina_pages"),
      File("src/main/assets/madina_pages"),
    )
    return candidates.firstOrNull { it.isDirectory }
      ?: error("Could not locate madina_pages asset directory from ${File(".").absolutePath}")
  }

  @Test
  fun all604MadinaMushafPagesAreBundledOffline() {
    val pagesDir = locateMadinaPagesDir()
    assertTrue("madina_pages asset directory must exist", pagesDir.isDirectory)
    val missing = (1..604).filter { page ->
      val webpFile = File(pagesDir, String.format("page_%03d.webp", page))
      val pngFile = File(pagesDir, String.format("page_%03d.png", page))
      val validWebp = webpFile.isFile && webpFile.length() >= 4096L
      val validPng = pngFile.isFile && pngFile.length() >= 4096L
      !validWebp && !validPng
    }
    assertTrue("All 604 Madina Mushaf pages must be bundled offline; missing: $missing", missing.isEmpty())
  }

  @Test
  fun bundledAyahBoundsCoversAll604PagesAndSupportsExactHitTesting() {
    val boundsFile = File(locateAssetsDir(), MadinaAyahBoundsRepository.ASSET_PATH)
    assertTrue("madina_ayah_bounds.bin must exist", boundsFile.isFile)

    val parsed = MadinaAyahBoundsRepository.parseBinaryBounds(boundsFile.readBytes())
    assertEquals(1024f, parsed.refWidth, 0.01f)
    assertEquals(1656f, parsed.refHeight, 0.01f)
    assertEquals(604, parsed.byPage.size)

    val distinctAyahs = parsed.byPage.values
      .flatten()
      .map { it.surahNumber to it.ayahNumber }
      .toSet()
    assertEquals(6236, distinctAyahs.size)

    // Verify Page 3 (Al-Baqarah Ayahs 6..16) has exact bounding boxes and hit-tests cleanly
    val page3 = parsed.byPage[3].orEmpty()
    assertTrue("Page 3 should contain Ayah 2:6 bounds", page3.any { it.surahNumber == 2 && it.ayahNumber == 6 })
    assertTrue("Page 3 should contain Ayah 2:7 bounds", page3.any { it.surahNumber == 2 && it.ayahNumber == 7 })

    val ayah6FirstLine = page3.first { it.surahNumber == 2 && it.ayahNumber == 6 }
    val centerNormX = ((ayah6FirstLine.minX + ayah6FirstLine.maxX) * 0.5f) / parsed.refWidth
    val centerNormY = ((ayah6FirstLine.minY + ayah6FirstLine.maxY) * 0.5f) / parsed.refHeight
    val hit = MadinaAyahBoundsRepository.findAyahAtNormalizedPoint(
      pageRects = page3,
      normX = centerNormX,
      normY = centerNormY,
      refWidth = parsed.refWidth,
      refHeight = parsed.refHeight,
    )
    assertNotNull(hit)
    assertEquals(2 to 6, hit)
  }

  @Test
  fun arabicJuzOrdinalNamesCoverAll30Juz() {
    assertEquals("الجُزْءُ الأَوَّلُ", MadinaAyahBoundsRepository.arabicJuzOrdinalName(1))
    assertEquals("الجُزْءُ الثَّلاثُونَ", MadinaAyahBoundsRepository.arabicJuzOrdinalName(30))
    for (juz in 1..30) {
      val name = MadinaAyahBoundsRepository.arabicJuzOrdinalName(juz)
      assertTrue("Expected Arabic Juz title for Juz $juz", name.startsWith("الجُزْءُ"))
    }
  }
}
