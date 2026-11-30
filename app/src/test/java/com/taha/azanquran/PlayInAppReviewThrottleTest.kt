package com.taha.azanquran

import com.taha.azanquran.notifications.PlayInAppReviewManager
import com.taha.azanquran.notifications.ReviewMilestone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayInAppReviewThrottleTest {

  private val dayMillis = 24L * 60L * 60L * 1000L
  private val baseTime = 1_750_000_000_000L

  @Test
  fun resolvesPositiveMilestonesOnly() {
    assertNull(
      PlayInAppReviewManager.resolveMilestone(
        prayerStreakDays = 6L,
        surahOrJuzCompleted = false,
      )
    )
    assertEquals(
      ReviewMilestone.SEVEN_DAY_PRAYER_STREAK,
      PlayInAppReviewManager.resolveMilestone(
        prayerStreakDays = 7L,
        surahOrJuzCompleted = false,
      )
    )
    assertEquals(
      ReviewMilestone.SURAH_OR_JUZ_COMPLETED,
      PlayInAppReviewManager.resolveMilestone(
        prayerStreakDays = 0L,
        surahOrJuzCompleted = true,
      )
    )
  }

  @Test
  fun enforcesStrict90DayCooldownAndMilestoneRequirement() {
    // Null milestone never prompts
    assertFalse(
      PlayInAppReviewManager.shouldPromptForReview(
        milestone = null,
        lastPromptMillis = 0L,
        nowMillis = baseTime,
      )
    )

    // First-ever positive milestone is eligible
    assertTrue(
      PlayInAppReviewManager.shouldPromptForReview(
        milestone = ReviewMilestone.SEVEN_DAY_PRAYER_STREAK,
        lastPromptMillis = 0L,
        nowMillis = baseTime,
      )
    )

    // Blocked throughout the 90-day cooldown window
    assertFalse(
      PlayInAppReviewManager.shouldPromptForReview(
        milestone = ReviewMilestone.SURAH_OR_JUZ_COMPLETED,
        lastPromptMillis = baseTime,
        nowMillis = baseTime + 89 * dayMillis,
      )
    )
    assertFalse(
      PlayInAppReviewManager.shouldPromptForReview(
        milestone = ReviewMilestone.SURAH_OR_JUZ_COMPLETED,
        lastPromptMillis = baseTime,
        nowMillis = baseTime + PlayInAppReviewManager.REVIEW_COOLDOWN_MILLIS - 1L,
      )
    )

    // Clock rollback does not bypass cooldown
    assertFalse(
      PlayInAppReviewManager.shouldPromptForReview(
        milestone = ReviewMilestone.SEVEN_DAY_PRAYER_STREAK,
        lastPromptMillis = baseTime,
        nowMillis = baseTime - dayMillis,
      )
    )

    // Eligible again at exactly 90 days
    assertTrue(
      PlayInAppReviewManager.shouldPromptForReview(
        milestone = ReviewMilestone.SURAH_OR_JUZ_COMPLETED,
        lastPromptMillis = baseTime,
        nowMillis = baseTime + PlayInAppReviewManager.REVIEW_COOLDOWN_MILLIS,
      )
    )
  }
}
