package com.taha.azanquran.domain.quran

import com.taha.azanquran.data.local.HifzProgressEntity
import com.taha.azanquran.data.local.HifzSpacedRepetition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HifzVisualMapCalculatorTest {

  private val now = 1_700_000_000_000L
  private val futureReview = now + 7 * HifzSpacedRepetition.DAY_MILLIS
  private val pastDueReview = now - HifzSpacedRepetition.DAY_MILLIS

  private fun entry(
    surahNumber: Int,
    startAyah: Int,
    endAyah: Int,
    reviewStrength: Int = 0,
    nextReviewAt: Long = futureReview,
  ): HifzProgressEntity {
    val meta = QuranCatalog.surahByNumber(surahNumber)!!
    return HifzProgressEntity(
      id = HifzSpacedRepetition.rangeId(surahNumber, startAyah, endAyah),
      surahNumber = surahNumber,
      surahNameAr = meta.arabicName,
      surahNameEn = meta.englishName,
      startAyah = startAyah,
      endAyah = endAyah,
      reviewStrength = reviewStrength,
      reviewCount = reviewStrength,
      lastReviewedAt = now - HifzSpacedRepetition.DAY_MILLIS,
      nextReviewAt = nextReviewAt,
      createdAt = now - 2 * HifzSpacedRepetition.DAY_MILLIS,
    )
  }

  @Test
  fun compute_withEmptyEntries_returns114SurahsAnd30JuzAllNotStarted() {
    val summary = HifzVisualMapCalculator.compute(emptyList(), nowMillis = now)

    assertEquals(114, summary.surahCells.size)
    assertEquals(30, summary.juzCells.size)
    assertEquals(6236, summary.totalQuranAyahs)
    assertEquals(0, summary.totalMemorizedAyahs)
    assertEquals(0, summary.overallPercent)
    assertEquals(0, summary.masteredSurahsCount)
    assertEquals(0, summary.inProgressSurahsCount)
    assertEquals(0, summary.dueSurahsCount)
    assertTrue(summary.surahCells.all { it.status == SurahHifzStatus.NOT_STARTED })
    assertTrue(summary.juzCells.all { it.status == SurahHifzStatus.NOT_STARTED })
  }

  @Test
  fun compute_deduplicatesOverlappingRangesAndClampsBounds() {
    // Al-Faatiha has 7 ayahs: overlapping 1..5 and 3..12 (clamped to 7) -> 7 unique ayahs
    val entries = listOf(
      entry(surahNumber = 1, startAyah = 1, endAyah = 5, reviewStrength = 2),
      entry(surahNumber = 1, startAyah = 3, endAyah = 12, reviewStrength = 3),
    )

    val summary = HifzVisualMapCalculator.compute(entries, nowMillis = now)
    val fatiha = summary.surahCells.first { it.surahNumber == 1 }

    assertEquals(7, fatiha.memorizedAyahs)
    assertEquals(1.0f, fatiha.coverageFraction, 0.0001f)
    assertEquals(SurahHifzStatus.MASTERED, fatiha.status)
    assertEquals(7, summary.totalMemorizedAyahs)
    assertEquals(1, summary.masteredSurahsCount)
  }

  @Test
  fun compute_distinguishesMasteredDueInProgressAndNotStarted() {
    val entries = listOf(
      // Surah 112 (4 ayahs): full coverage, strength >= 2, not due -> MASTERED
      entry(surahNumber = 112, startAyah = 1, endAyah = 4, reviewStrength = 2, nextReviewAt = futureReview),
      // Surah 113 (5 ayahs): full coverage, strength >= 2, BUT due -> DUE_REVIEW
      entry(surahNumber = 113, startAyah = 1, endAyah = 5, reviewStrength = 3, nextReviewAt = pastDueReview),
      // Surah 114 (6 ayahs): full coverage, strength < 2, not due -> IN_PROGRESS
      entry(surahNumber = 114, startAyah = 1, endAyah = 6, reviewStrength = 1, nextReviewAt = futureReview),
      // Surah 67 (30 ayahs): partial coverage, strength >= 2, not due -> IN_PROGRESS
      entry(surahNumber = 67, startAyah = 1, endAyah = 15, reviewStrength = 4, nextReviewAt = futureReview),
    )

    val summary = HifzVisualMapCalculator.compute(entries, nowMillis = now)
    val s112 = summary.surahCells.first { it.surahNumber == 112 }
    val s113 = summary.surahCells.first { it.surahNumber == 113 }
    val s114 = summary.surahCells.first { it.surahNumber == 114 }
    val s67 = summary.surahCells.first { it.surahNumber == 67 }
    val s1 = summary.surahCells.first { it.surahNumber == 1 }

    assertEquals(SurahHifzStatus.MASTERED, s112.status)
    assertEquals(SurahHifzStatus.DUE_REVIEW, s113.status)
    assertEquals(SurahHifzStatus.IN_PROGRESS, s114.status)
    assertEquals(SurahHifzStatus.IN_PROGRESS, s67.status)
    assertEquals(SurahHifzStatus.NOT_STARTED, s1.status)

    assertEquals(0.5f, s67.coverageFraction, 0.0001f)
    assertEquals(1, summary.masteredSurahsCount)
    assertEquals(1, summary.dueSurahsCount)
    assertEquals(2, summary.inProgressSurahsCount)
    assertEquals(4 + 5 + 6 + 15, summary.totalMemorizedAyahs)

    // Juz 30 includes surahs 78..114; since surah 113 is DUE_REVIEW, Juz 30 should surface DUE_REVIEW
    val juz30 = summary.juzCells.last()
    assertEquals(30, juz30.juzNumber)
    assertEquals(SurahHifzStatus.DUE_REVIEW, juz30.status)
    assertEquals(3, juz30.memorizedSurahs)
  }

  @Test
  fun compute_calculatesOverallPercentAccuratelyForFullQuran() {
    val allEntries = QuranCatalog.allSurahsMeta.map { surah ->
      entry(
        surahNumber = surah.number,
        startAyah = 1,
        endAyah = surah.ayahCount,
        reviewStrength = 2,
        nextReviewAt = futureReview,
      )
    }

    val summary = HifzVisualMapCalculator.compute(allEntries, nowMillis = now)

    assertEquals(summary.totalQuranAyahs, summary.totalMemorizedAyahs)
    assertEquals(100, summary.overallPercent)
    assertEquals(114, summary.masteredSurahsCount)
    assertEquals(0, summary.inProgressSurahsCount)
    assertEquals(0, summary.dueSurahsCount)
    assertTrue(summary.juzCells.all { it.status == SurahHifzStatus.MASTERED })
  }
}
