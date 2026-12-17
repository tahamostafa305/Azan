package com.taha.azanquran.domain.worship

import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.prayer.HijriDateConverter

data class PrayerStreakSummary(
  val currentStreakDays: Int = 0,
  val bestStreakDays: Int = 0,
  val todayCompletedCount: Int = 0,
  val todayTotalCount: Int = 5,
)

/**
 * Zero-migration prayer streak calculator over stored [WorshipLog] rows.
 * A day counts toward the streak only when all 5 fard prayers are logged
 * (`log.completedFardCount() == 5`).
 */
object PrayerStreakCalculator {

  const val DAILY_FARD_TOTAL: Int = 5

  fun compute(
    logs: List<WorshipLog>,
    todayDateKey: String,
    excusedDateKeys: Set<String> = emptySet(),
  ): PrayerStreakSummary {
    val todayCompletedCount = logs
      .firstOrNull { it.dateKey.trim() == todayDateKey.trim() }
      ?.completedFardCount()
      ?.coerceIn(0, DAILY_FARD_TOTAL)
      ?: 0

    val fullDayJdns = logs.mapNotNull { log ->
      if (log.completedFardCount() == DAILY_FARD_TOTAL) {
        parseDateKeyToJdn(log.dateKey)
      } else {
        null
      }
    }.toHashSet()

    val excusedJdns = excusedDateKeys.mapNotNull(::parseDateKeyToJdn).toHashSet()

    if (fullDayJdns.isEmpty()) {
      return PrayerStreakSummary(
        currentStreakDays = 0,
        bestStreakDays = 0,
        todayCompletedCount = todayCompletedCount,
        todayTotalCount = DAILY_FARD_TOTAL,
      )
    }

    val todayJdn = parseDateKeyToJdn(todayDateKey)
    val currentStreak = if (todayJdn == null) {
      0
    } else {
      var cursor = when {
        todayJdn in fullDayJdns || todayJdn in excusedJdns -> todayJdn
        (todayJdn - 1) in fullDayJdns || (todayJdn - 1) in excusedJdns -> todayJdn - 1
        else -> null
      }
      var streak = 0
      while (cursor != null && (cursor in fullDayJdns || cursor in excusedJdns)) {
        if (cursor in fullDayJdns) {
          streak++
        }
        cursor--
      }
      streak
    }

    val sortedJdns = fullDayJdns.sorted()
    var bestStreak = 0
    var activeRun = 0
    var prevJdn: Int? = null
    for (jdn in sortedJdns) {
      val bridgedByExcused = prevJdn != null && ((prevJdn + 1) until jdn).all { it in excusedJdns }
      if (bridgedByExcused) {
        activeRun++
      } else {
        activeRun = 1
      }
      if (activeRun > bestStreak) {
        bestStreak = activeRun
      }
      prevJdn = jdn
    }

    return PrayerStreakSummary(
      currentStreakDays = currentStreak,
      bestStreakDays = bestStreak,
      todayCompletedCount = todayCompletedCount,
      todayTotalCount = DAILY_FARD_TOTAL,
    )
  }

  internal fun parseDateKeyToJdn(dateKey: String): Int? {
    val parts = dateKey.trim().split("-")
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    if (month !in 1..12 || day !in 1..31) return null
    return HijriDateConverter.gregorianToJdn(year, month, day)
  }
}
