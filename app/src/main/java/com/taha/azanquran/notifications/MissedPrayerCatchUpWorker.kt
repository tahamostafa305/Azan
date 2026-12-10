package com.taha.azanquran.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.taha.azanquran.data.local.SettingsRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager catch-up worker that runs every 30 minutes (with a 10-minute flex window)
 * to detect today's enabled Fard prayers whose Adhan notification was missed and delegate to
 * [MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded] for at-most-once-per-day notification.
 */
class MissedPrayerCatchUpWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    runCatching {
      val settings = SettingsRepository(applicationContext).settingsFlow.first()
      val nowMillis = inputData.getLong(KEY_NOW_MILLIS, -1L).takeIf { it > 0L }
        ?: System.currentTimeMillis()
      MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
        context = applicationContext,
        settings = settings,
        nowMillis = nowMillis,
      )
    }
    return Result.success()
  }

  companion object {
    const val UNIQUE_WORK_NAME = "taha_missed_prayer_catchup_periodic"
    const val KEY_NOW_MILLIS = "key_now_millis"
    const val REPEAT_INTERVAL_MINUTES = 30L
    const val FLEX_INTERVAL_MINUTES = 10L

    fun ensureScheduled(context: Context) {
      runCatching {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val request = PeriodicWorkRequestBuilder<MissedPrayerCatchUpWorker>(
          REPEAT_INTERVAL_MINUTES,
          TimeUnit.MINUTES,
          FLEX_INTERVAL_MINUTES,
          TimeUnit.MINUTES,
        )
          .setInitialDelay(REPEAT_INTERVAL_MINUTES, TimeUnit.MINUTES)
          .addTag(PrayerNotificationService.TAG_PRAYER_NOTIFICATION)
          .build()
        workManager.enqueueUniquePeriodicWork(
          UNIQUE_WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          request,
        )
      }
    }
  }
}
