package com.taha.azanquran.notifications

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.play.core.review.ReviewManagerFactory
import com.taha.azanquran.data.local.SettingsRepository
import kotlinx.coroutines.tasks.await

enum class ReviewMilestone {
  SEVEN_DAY_PRAYER_STREAK,
  SURAH_OR_JUZ_COMPLETED,
}

/**
 * Triggers the native Google Play In-App Review prompt strictly after a positive milestone
 * (7-day prayer streak or completing a Surah/Juz), throttled to at most once every 90 days
 * via DataStore, and silently no-oping on devices without Google Play Services / Play Store.
 */
object PlayInAppReviewManager {

  const val REVIEW_COOLDOWN_DAYS: Long = 90L
  const val REVIEW_COOLDOWN_MILLIS: Long = REVIEW_COOLDOWN_DAYS * 24L * 60L * 60L * 1000L
  const val MIN_STREAK_DAYS_FOR_REVIEW: Long = 7L
  private const val PLAY_STORE_PACKAGE = "com.android.vending"

  fun resolveMilestone(
    prayerStreakDays: Long,
    surahOrJuzCompleted: Boolean,
  ): ReviewMilestone? = when {
    surahOrJuzCompleted -> ReviewMilestone.SURAH_OR_JUZ_COMPLETED
    prayerStreakDays >= MIN_STREAK_DAYS_FOR_REVIEW -> ReviewMilestone.SEVEN_DAY_PRAYER_STREAK
    else -> null
  }

  fun shouldPromptForReview(
    milestone: ReviewMilestone?,
    lastPromptMillis: Long,
    nowMillis: Long,
  ): Boolean {
    if (milestone == null) return false
    if (nowMillis <= 0L) return false
    if (lastPromptMillis <= 0L) return true
    if (nowMillis < lastPromptMillis) return false
    return (nowMillis - lastPromptMillis) >= REVIEW_COOLDOWN_MILLIS
  }

  fun isPlayStoreAvailable(context: Context): Boolean {
    val gmsOk = runCatching {
      GoogleApiAvailability.getInstance()
        .isGooglePlayServicesAvailable(context.applicationContext) == ConnectionResult.SUCCESS
    }.getOrDefault(false)
    if (!gmsOk) return false

    return runCatching {
      val pm = context.applicationContext.packageManager
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(PLAY_STORE_PACKAGE, PackageManager.PackageInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(PLAY_STORE_PACKAGE, 0)
      }
      true
    }.getOrDefault(false)
  }

  suspend fun maybeRequestReview(
    activity: Activity,
    settingsRepository: SettingsRepository,
    milestone: ReviewMilestone?,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    if (activity.isFinishing || activity.isDestroyed) return false
    val lastPromptMillis = runCatching { settingsRepository.getLastReviewPromptMillis() }.getOrDefault(0L)
    if (!shouldPromptForReview(milestone, lastPromptMillis, nowMillis)) return false
    if (!isPlayStoreAvailable(activity)) return false

    // Persist timestamp prior to launching so concurrent milestone events cannot double-prompt.
    runCatching { settingsRepository.recordReviewPromptShown(nowMillis) }

    return runCatching {
      val reviewManager = ReviewManagerFactory.create(activity)
      val reviewInfo = reviewManager.requestReviewFlow().await()
      if (!activity.isFinishing && !activity.isDestroyed) {
        reviewManager.launchReviewFlow(activity, reviewInfo).await()
        true
      } else {
        false
      }
    }.getOrDefault(false)
  }
}
