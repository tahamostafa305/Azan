package com.taha.azanquran

import com.taha.azanquran.audio.QuranAudioPlayer
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.data.local.HifzMaskMode
import com.taha.azanquran.data.local.HifzSpacedRepetition
import com.taha.azanquran.domain.model.KhatmahSmartPlanner
import kotlinx.coroutines.Dispatchers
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

  @Test
  fun playbackStateAndAudioPlayerSupportRepeatPauseAndRangeRepeatCount() {
    val defaultState = QuranPlaybackState()
    assertEquals(0, defaultState.repeatPauseSeconds)
    assertEquals(0, defaultState.rangeRepeatCount)
    assertEquals(1, defaultState.currentRangeIteration)

    val player = QuranAudioPlayer(mainDispatcher = Dispatchers.Unconfined)
    try {
      player.setRepeatPauseSeconds(4)
      assertEquals(4, player.state.value.repeatPauseSeconds)

      player.setRepeatPauseSeconds(99) // invalid falls back to 0
      assertEquals(0, player.state.value.repeatPauseSeconds)

      player.setRangeRepeatCount(5)
      assertEquals(5, player.state.value.rangeRepeatCount)
      assertEquals(1, player.state.value.currentRangeIteration)

      player.setRangeRepeatCount(7) // invalid falls back to 0 (infinite)
      assertEquals(0, player.state.value.rangeRepeatCount)

      assertFalse(QuranAudioPlayer.shouldStopRangeLoop(rangeRepeatCount = 0, currentRangeIteration = 100))
      assertFalse(QuranAudioPlayer.shouldStopRangeLoop(rangeRepeatCount = 3, currentRangeIteration = 2))
      assertTrue(QuranAudioPlayer.shouldStopRangeLoop(rangeRepeatCount = 3, currentRangeIteration = 3))
    } finally {
      player.release()
    }
  }

  @Test
  fun khatmahSmartPlannerCalculatesAndRedistributesDailyPages() {
    assertEquals(listOf(15, 30, 60), KhatmahSmartPlanner.presetTargetDays)
    assertEquals(21, KhatmahSmartPlanner.recommendedDailyPages(remainingPages = 604, targetDays = 30))
    assertEquals(20, KhatmahSmartPlanner.recommendedDailyPages(remainingPages = 600, targetDays = 30))
    assertEquals(41, KhatmahSmartPlanner.recommendedDailyPages(remainingPages = 604, targetDays = 15))
    assertEquals(11, KhatmahSmartPlanner.recommendedDailyPages(remainingPages = 604, targetDays = 60))
    assertEquals(1, KhatmahSmartPlanner.recommendedDailyPages(remainingPages = 0, targetDays = 30))
    assertEquals(604, KhatmahSmartPlanner.recommendedDailyPages(remainingPages = 999, targetDays = 1))

    // Missed days redistribution: 400 pages left out of 30-day plan with 10 days elapsed -> 20 days left -> 20 pages/day
    assertEquals(
      20,
      KhatmahSmartPlanner.redistributeAfterMissedDays(
        remainingPages = 400,
        totalTargetDays = 30,
        elapsedDays = 10,
      ),
    )
    // Clamped to at least 1 remaining day if elapsed >= totalTargetDays
    assertEquals(
      120,
      KhatmahSmartPlanner.redistributeAfterMissedDays(
        remainingPages = 120,
        totalTargetDays = 30,
        elapsedDays = 35,
      ),
    )
  }
}
