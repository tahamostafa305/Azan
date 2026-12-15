package com.taha.azanquran.domain.quran

import com.taha.azanquran.domain.model.QuranReciter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranRecitersCdnTest {

  private val sampleAyahs = listOf(1, 262, 2932, 6236)
  private val cdnUrlRegex = Regex("""^https://cdn\.islamic\.network/quran/audio/(64|128|192)/ar\.[a-z]+/\d+\.mp3$""")

  @Test
  fun all18RecitersHaveNonBlankNamesAndUniqueEditionIds() {
    val reciters = QuranReciter.entries
    assertEquals("Expected 18 verified reciters", 18, reciters.size)

    val seenIds = mutableSetOf<String>()
    reciters.forEach { reciter ->
      assertTrue("${reciter.name} editionId must not be blank", reciter.editionId.isNotBlank())
      assertTrue("${reciter.name} displayName must not be blank", reciter.displayName.isNotBlank())
      assertTrue("${reciter.name} arabicName must not be blank", reciter.arabicName.isNotBlank())
      assertTrue("${reciter.name} styleLabel must not be blank", reciter.styleLabel.isNotBlank())
      assertTrue("Duplicate editionId: ${reciter.editionId}", seenIds.add(reciter.editionId))

      assertEquals(reciter.arabicName, reciter.localizedName(isArabic = true))
      assertEquals(reciter.displayName, reciter.localizedName(isArabic = false))
      assertEquals(reciter, QuranReciter.fromId(reciter.editionId))
    }
  }

  @Test
  fun all18RecitersGenerateValidCdnUrlsAcrossSampleAyahs() {
    QuranReciter.entries.forEach { reciter ->
      sampleAyahs.forEach { ayah ->
        val primaryUrl = QuranFallbackData.audioUrlFor(ayah, reciter)
        assertTrue("Invalid primary CDN URL for ${reciter.name}: $primaryUrl", cdnUrlRegex.matches(primaryUrl))
        assertEquals(
          "https://cdn.islamic.network/quran/audio/${reciter.primaryBitrate}/${reciter.editionId}/$ayah.mp3",
          primaryUrl,
        )

        val candidates = QuranFallbackData.candidateAudioUrlsFor(ayah, reciter)
        assertTrue("Expected at least 2 candidate URLs for ${reciter.name}", candidates.size >= 2)
        assertEquals("Primary URL must be first candidate", primaryUrl, candidates.first())
        assertEquals("Candidate URLs must be distinct", candidates.size, candidates.toSet().size)
        candidates.forEach { url ->
          assertTrue("Invalid candidate CDN URL for ${reciter.name}: $url", cdnUrlRegex.matches(url))
        }
      }
    }
  }

  @Test
  fun new8VerifiedRecitersUseLiveProbedPrimaryAndFallbackBitrates() {
    val expected = mapOf(
      QuranReciter.SUDAIS to Triple("ar.abdurrahmaansudais", 192, listOf(64)),
      QuranReciter.SHURAIM to Triple("ar.saoodshuraym", 64, listOf(128)),
      QuranReciter.AYYUB to Triple("ar.muhammadayyoub", 128, listOf(64)),
      QuranReciter.AYMAN_SUWAYD to Triple("ar.aymanswoaid", 64, listOf(128)),
      QuranReciter.BASFAR to Triple("ar.abdullahbasfar", 192, listOf(64)),
      QuranReciter.HANI_RIFAI to Triple("ar.hanirifai", 192, listOf(64)),
      QuranReciter.MINSHAWI_MUJAWWAD to Triple("ar.minshawimujawwad", 64, listOf(128)),
      QuranReciter.ABDUL_BASIT_MUJAWWAD to Triple("ar.abdulsamad", 64, listOf(128)),
    )

    assertEquals(8, expected.size)
    expected.forEach { (reciter, spec) ->
      val (editionId, primaryBr, fallbacks) = spec
      assertEquals(editionId, reciter.editionId)
      assertEquals(primaryBr, reciter.primaryBitrate)
      assertEquals(fallbacks, reciter.fallbackBitrates)
    }

    // Existing ABDUL_BASIT keeps 192 primary with 64, 128 fallbacks
    assertEquals(192, QuranReciter.ABDUL_BASIT.primaryBitrate)
    assertEquals(listOf(64, 128), QuranReciter.ABDUL_BASIT.fallbackBitrates)
  }
}
