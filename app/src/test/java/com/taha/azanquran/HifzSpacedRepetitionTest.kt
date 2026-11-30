package com.taha.azanquran

import com.taha.azanquran.data.local.HifzMaskMode
import com.taha.azanquran.data.local.HifzSpacedRepetition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HifzSpacedRepetitionTest {

  private val baseTime = 1_700_000_000_000L

  @Test
  fun spacedRepetitionIntervalsFollow1_3_7_14_30Schedule() {
    assertEquals(listOf(1, 3, 7, 14, 30), HifzSpacedRepetition.INTERVAL_DAYS)

    var entry = HifzSpacedRepetition.createInitialEntry(
      surahNumber = 67,
      surahNameAr = "الملك",
      surahNameEn = "Al-Mulk",
      startAyah = 1,
      endAyah = 10,
      nowMillis = baseTime,
    )
    assertEquals("67_1_10", entry.id)
    assertEquals(0, entry.reviewStrength)
    assertEquals(baseTime + 1 * HifzSpacedRepetition.DAY_MILLIS, entry.nextReviewAt)

    // Review 1 (remembered) -> strength 1 (3 days)
    val t1 = baseTime + HifzSpacedRepetition.DAY_MILLIS
    entry = HifzSpacedRepetition.applyReview(entry, rememberedWell = true, nowMillis = t1)
    assertEquals(1, entry.reviewStrength)
    assertEquals(1, entry.reviewCount)
    assertEquals(t1 + 3 * HifzSpacedRepetition.DAY_MILLIS, entry.nextReviewAt)

    // Review 2 -> strength 2 (7 days)
    val t2 = t1 + 3 * HifzSpacedRepetition.DAY_MILLIS
    entry = HifzSpacedRepetition.applyReview(entry, rememberedWell = true, nowMillis = t2)
    assertEquals(2, entry.reviewStrength)
    assertEquals(t2 + 7 * HifzSpacedRepetition.DAY_MILLIS, entry.nextReviewAt)

    // Review 3 -> strength 3 (14 days)
    val t3 = t2 + 7 * HifzSpacedRepetition.DAY_MILLIS
    entry = HifzSpacedRepetition.applyReview(entry, rememberedWell = true, nowMillis = t3)
    assertEquals(3, entry.reviewStrength)
    assertEquals(t3 + 14 * HifzSpacedRepetition.DAY_MILLIS, entry.nextReviewAt)

    // Review 4 -> strength 4 (30 days)
    val t4 = t3 + 14 * HifzSpacedRepetition.DAY_MILLIS
    entry = HifzSpacedRepetition.applyReview(entry, rememberedWell = true, nowMillis = t4)
    assertEquals(4, entry.reviewStrength)
    assertEquals(t4 + 30 * HifzSpacedRepetition.DAY_MILLIS, entry.nextReviewAt)

    // Review 5 -> capped at strength 4 (30 days)
    val t5 = t4 + 30 * HifzSpacedRepetition.DAY_MILLIS
    entry = HifzSpacedRepetition.applyReview(entry, rememberedWell = true, nowMillis = t5)
    assertEquals(4, entry.reviewStrength)
    assertEquals(5, entry.reviewCount)
    assertEquals(t5 + 30 * HifzSpacedRepetition.DAY_MILLIS, entry.nextReviewAt)
  }

  @Test
  fun failedReviewResetsStrengthToOneDay() {
    val initial = HifzSpacedRepetition.createInitialEntry(
      surahNumber = 1,
      surahNameAr = "الفاتحة",
      surahNameEn = "Al-Faatiha",
      startAyah = 7,
      endAyah = 1, // reversed bounds should normalize
      nowMillis = baseTime,
    )
    assertEquals(1, initial.startAyah)
    assertEquals(7, initial.endAyah)

    val strong = initial.copy(reviewStrength = 3, reviewCount = 3)
    val tFail = baseTime + 10 * HifzSpacedRepetition.DAY_MILLIS
    val reset = HifzSpacedRepetition.applyReview(strong, rememberedWell = false, nowMillis = tFail)

    assertEquals(0, reset.reviewStrength)
    assertEquals(4, reset.reviewCount)
    assertEquals(tFail + 1 * HifzSpacedRepetition.DAY_MILLIS, reset.nextReviewAt)
  }

  @Test
  fun isDueMatchesNextReviewTimestampBoundary() {
    val entry = HifzSpacedRepetition.createInitialEntry(
      surahNumber = 112,
      surahNameAr = "الإخلاص",
      surahNameEn = "Al-Ikhlaas",
      startAyah = 1,
      endAyah = 4,
      nowMillis = baseTime,
    )
    assertFalse(HifzSpacedRepetition.isDue(entry, entry.nextReviewAt - 1L))
    assertTrue(HifzSpacedRepetition.isDue(entry, entry.nextReviewAt))
    assertTrue(HifzSpacedRepetition.isDue(entry, entry.nextReviewAt + 5_000L))
  }

  @Test
  fun tokenizeForSelfTestSupportsFullAyahAndProgressiveWords() {
    val ayah = "قُلْ هُوَ اللَّهُ أَحَدٌ"

    val fullHidden = HifzSpacedRepetition.tokenizeForSelfTest(
      arabicText = ayah,
      maskMode = HifzMaskMode.FULL_AYAH,
      revealedIndices = emptySet(),
      isFullAyahRevealed = false,
    )
    assertEquals(4, fullHidden.size)
    assertTrue(fullHidden.all { !it.isRevealed })

    val progressive = HifzSpacedRepetition.tokenizeForSelfTest(
      arabicText = ayah,
      maskMode = HifzMaskMode.PROGRESSIVE_WORDS,
      revealedIndices = setOf(1),
      isFullAyahRevealed = false,
    )
    assertTrue(progressive[0].isRevealed) // prompt anchor
    assertTrue(progressive[1].isRevealed) // tapped
    assertFalse(progressive[2].isRevealed)
    assertFalse(progressive[3].isRevealed)

    val revealedAll = HifzSpacedRepetition.tokenizeForSelfTest(
      arabicText = ayah,
      maskMode = HifzMaskMode.PROGRESSIVE_WORDS,
      revealedIndices = emptySet(),
      isFullAyahRevealed = true,
    )
    assertTrue(revealedAll.all { it.isRevealed })
  }
}
