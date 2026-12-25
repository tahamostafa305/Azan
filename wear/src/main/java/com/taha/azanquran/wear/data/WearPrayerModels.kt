package com.taha.azanquran.wear.data

import org.json.JSONObject

/**
 * Shared Wearable Data Layer contract mirroring `:app`'s [com.taha.azanquran.wear.WearOsSyncManager].
 */
object WearSyncProtocol {
  const val PATH_NEXT_PRAYER = "/taha/next_prayer"
  const val PATH_DAILY_SCHEDULE = "/taha/daily_schedule"
  const val PATH_AZAN_ALERT = "/taha/azan_alert"
  const val PATH_SILENCE_AZAN = "/taha/silence_azan"
  const val PATH_REQUEST_SYNC = "/taha/request_sync"
  const val PATH_MARK_PRAYER_DONE = "/taha/mark_prayer_done"
  const val PATH_TASBEEH_SYNC = "/taha/tasbeeh_sync"
  const val CAPABILITY_WATCH_APP = "taha_wear_app"
  const val CAPABILITY_PHONE_APP = "taha_phone_app"

  const val KEY_PRAYER_NAME = "prayer_name"
  const val KEY_PRAYER_KEY = "prayer_key"
  const val KEY_FORMATTED_TIME = "formatted_time"
  const val KEY_TARGET_EPOCH_MILLIS = "target_epoch_millis"
  const val KEY_REMAINING_LABEL = "remaining_label"
  const val KEY_CITY_NAME = "city_name"
  const val KEY_HIJRI_DATE = "hijri_date"
  const val KEY_QIBLA_BEARING = "qibla_bearing_deg"
  const val KEY_SCHEDULE_JSON = "schedule_json"
  const val KEY_UPDATED_AT = "updated_at_millis"
  const val KEY_AZAN_ACTIVE = "azan_active"

  fun buildMarkPrayerDonePayload(prayerKey: String, dateKey: String): ByteArray =
    "${prayerKey.trim()}|${dateKey.trim()}".toByteArray(Charsets.UTF_8)

  fun buildTasbeehSyncPayload(delta: Int): ByteArray =
    delta.toString().toByteArray(Charsets.UTF_8)
}

data class WearPrayerEntry(
  val key: String,
  val label: String,
  val formattedTime: String,
  val epochMillis: Long,
  val isFard: Boolean = true,
)

data class WearPrayerSnapshot(
  val nextPrayerName: String = "",
  val nextPrayerKey: String = "",
  val nextPrayerTime: String = "",
  val nextPrayerEpochMillis: Long = 0L,
  val cityName: String = "",
  val hijriDate: String = "",
  val qiblaBearingDegrees: Double = 136.0,
  val dailyPrayers: List<WearPrayerEntry> = emptyList(),
  val azanActive: Boolean = false,
  val azanPrayerName: String = "",
  val azanFormattedTime: String = "",
  val updatedAtMillis: Long = 0L,
  val azanUpdatedAtMillis: Long = 0L,
) {
  val hasData: Boolean
    get() = nextPrayerName.isNotBlank() || dailyPrayers.isNotEmpty()

  /**
   * Returns true only when [azanActive] is set and its timestamp is within [AZAN_ALERT_STALE_MILLIS].
   */
  fun isAzanAlertActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (!azanActive) return false
    if (azanUpdatedAtMillis <= 0L) return false
    return (nowMillis - azanUpdatedAtMillis) <= AZAN_ALERT_STALE_MILLIS
  }

  /**
   * Clears [azanActive] when the alert timestamp has exceeded [AZAN_ALERT_STALE_MILLIS]
   * so a missed `isActive = false` signal from the phone cannot leave the watch stuck ringing.
   */
  fun expireStaleAzan(nowMillis: Long = System.currentTimeMillis()): WearPrayerSnapshot {
    return if (azanActive && !isAzanAlertActive(nowMillis)) {
      copy(
        azanActive = false,
        azanPrayerName = "",
        azanFormattedTime = "",
        azanUpdatedAtMillis = 0L,
      )
    } else {
      this
    }
  }

  /**
   * Resolves the currently upcoming prayer dynamically from [dailyPrayers] so the watch
   * automatically rolls over to the next prayer even when temporarily disconnected from the phone.
   */
  fun resolveUpcomingPrayer(nowMillis: Long = System.currentTimeMillis()): WearPrayerEntry? {
    val upcomingFromSchedule = dailyPrayers
      .filter { it.isFard && it.epochMillis > nowMillis }
      .minByOrNull { it.epochMillis }
    if (upcomingFromSchedule != null) return upcomingFromSchedule

    if (nextPrayerName.isNotBlank() && nextPrayerEpochMillis > nowMillis) {
      return WearPrayerEntry(
        key = nextPrayerKey.ifBlank { nextPrayerName },
        label = nextPrayerName,
        formattedTime = nextPrayerTime,
        epochMillis = nextPrayerEpochMillis,
        isFard = true,
      )
    }

    val firstFard = dailyPrayers.firstOrNull { it.isFard }
    if (firstFard != null) {
      val projectedEpoch = projectFutureEpoch(firstFard.epochMillis, nowMillis)
      return firstFard.copy(epochMillis = projectedEpoch)
    }

    return if (nextPrayerName.isNotBlank()) {
      WearPrayerEntry(
        key = nextPrayerKey.ifBlank { nextPrayerName },
        label = nextPrayerName,
        formattedTime = nextPrayerTime,
        epochMillis = projectFutureEpoch(nextPrayerEpochMillis, nowMillis),
        isFard = true,
      )
    } else {
      null
    }
  }

  private fun projectFutureEpoch(epochMillis: Long, nowMillis: Long): Long {
    if (epochMillis <= 0L || epochMillis > nowMillis) return epochMillis
    val daysElapsed = ((nowMillis - epochMillis) / ONE_DAY_MILLIS) + 1L
    return epochMillis + (daysElapsed * ONE_DAY_MILLIS)
  }

  /**
   * Computes elapsed progress [0f..1f] between the previous prayer and [upcoming] for the circular watch ring.
   */
  fun progressToward(upcoming: WearPrayerEntry, nowMillis: Long = System.currentTimeMillis()): Float {
    if (upcoming.epochMillis <= nowMillis) return 1f
    val previousEpoch = dailyPrayers
      .filter { it.isFard && it.epochMillis < upcoming.epochMillis && it.epochMillis <= nowMillis }
      .maxOfOrNull { it.epochMillis }
      ?: (upcoming.epochMillis - DEFAULT_WINDOW_MILLIS)
    val span = (upcoming.epochMillis - previousEpoch).coerceAtLeast(60_000L)
    val elapsed = (nowMillis - previousEpoch).coerceIn(0L, span)
    return (elapsed.toFloat() / span.toFloat()).coerceIn(0.04f, 1f)
  }

  companion object {
    private const val DEFAULT_WINDOW_MILLIS = 4L * 60L * 60L * 1000L
    internal const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L
    internal const val AZAN_ALERT_STALE_MILLIS = 5L * 60L * 1000L
  }
}

object WearScheduleParser {
  fun parseScheduleJson(
    rawJson: String,
    existing: WearPrayerSnapshot = WearPrayerSnapshot(),
  ): WearPrayerSnapshot? {
    if (rawJson.isBlank()) return null
    return runCatching {
      val root = JSONObject(rawJson)
      val city = root.optString("city", existing.cityName)
      val hijri = root.optString("hijri", existing.hijriDate)
      val qibla = root.optDouble("qiblaDeg", existing.qiblaBearingDegrees)
      val updatedAt = root.optLong("updatedAt", System.currentTimeMillis())

      val nextObj = root.optJSONObject("next")
      val nextKey = nextObj?.optString("key", existing.nextPrayerKey) ?: existing.nextPrayerKey
      val nextLabel = nextObj?.optString("label", existing.nextPrayerName) ?: existing.nextPrayerName
      val nextTime = nextObj?.optString("time", existing.nextPrayerTime) ?: existing.nextPrayerTime
      val nextEpoch = nextObj?.optLong("epochMillis", existing.nextPrayerEpochMillis)
        ?: existing.nextPrayerEpochMillis

      val prayersList = mutableListOf<WearPrayerEntry>()
      val arr = root.optJSONArray("prayers")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val item = arr.optJSONObject(i) ?: continue
          prayersList += WearPrayerEntry(
            key = item.optString("key"),
            label = item.optString("label"),
            formattedTime = item.optString("time"),
            epochMillis = item.optLong("epochMillis", 0L),
            isFard = item.optBoolean("fard", true),
          )
        }
      }

      existing.copy(
        nextPrayerName = nextLabel,
        nextPrayerKey = nextKey,
        nextPrayerTime = nextTime,
        nextPrayerEpochMillis = nextEpoch,
        cityName = city,
        hijriDate = hijri,
        qiblaBearingDegrees = if (qibla.isFinite()) qibla else existing.qiblaBearingDegrees,
        dailyPrayers = if (prayersList.isNotEmpty()) prayersList else existing.dailyPrayers,
        updatedAtMillis = updatedAt,
      )
    }.getOrNull()
  }

  fun formatLiveCountdown(targetEpochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val totalSeconds = ((targetEpochMillis - nowMillis).coerceAtLeast(0L)) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
  }

  fun formatShortRemaining(
    targetEpochMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    isArabic: Boolean = false,
  ): String {
    val diffMinutes = ((targetEpochMillis - nowMillis).coerceAtLeast(0L) + 59_999L) / 60_000L
    val hours = diffMinutes / 60L
    val mins = diffMinutes % 60L
    return if (isArabic) {
      when {
        hours > 0L && mins > 0L -> "$hours س $mins د"
        hours > 0L -> "$hours س"
        else -> "$mins د"
      }
    } else {
      when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m"
        hours > 0L -> "${hours}h"
        else -> "${mins}m"
      }
    }
  }

  fun formatQuickPrayedLabel(isArabic: Boolean, prayerName: String): String =
    com.taha.azanquran.wear.data.formatQuickPrayedLabel(isArabic = isArabic, prayerName = prayerName)
}

fun formatQuickPrayedLabel(isArabic: Boolean, prayerName: String): String {
  val trimmed = prayerName.trim()
  return if (isArabic) {
    if (trimmed.isEmpty()) "تمت الصلاة ✓" else "تمت صلاة $trimmed ✓"
  } else {
    if (trimmed.isEmpty()) "Prayed ✓" else "$trimmed Prayed ✓"
  }
}
