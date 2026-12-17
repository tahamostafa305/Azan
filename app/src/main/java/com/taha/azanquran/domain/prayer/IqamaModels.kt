package com.taha.azanquran.domain.prayer

import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerTimeEntry
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.SimpleTimeZone
import java.util.TimeZone

enum class IqamaMode(val storageKey: String) {
  OFF("off"),
  AFTER_AZAN("after_azan"),
  FIXED_TIME("fixed_time");

  companion object {
    fun fromStorageKey(key: String?): IqamaMode =
      entries.firstOrNull { it.storageKey.equals(key?.trim(), ignoreCase = true) } ?: OFF
  }
}

data class PrayerIqamaConfig(
  val mode: IqamaMode = IqamaMode.OFF,
  val offsetMinutes: Int = 15,
  val fixedHour: Int = 12,
  val fixedMinute: Int = 0,
) {
  fun sanitized(): PrayerIqamaConfig = copy(
    offsetMinutes = offsetMinutes.coerceIn(1, 180),
    fixedHour = fixedHour.coerceIn(0, 23),
    fixedMinute = fixedMinute.coerceIn(0, 59),
  )

  fun formattedFixedTime(): String =
    String.format(Locale.US, "%02d:%02d", fixedHour.coerceIn(0, 23), fixedMinute.coerceIn(0, 59))
}

data class IqamaPreferences(
  val perPrayer: Map<PrayerName, PrayerIqamaConfig> = emptyMap(),
  val notifyBefore5MinEnabled: Boolean = false,
) {
  fun configFor(prayer: PrayerName): PrayerIqamaConfig =
    (perPrayer[prayer] ?: PrayerIqamaConfig()).sanitized()

  fun hasAnyEnabled(): Boolean =
    FIVE_PRAYERS.any { configFor(it).mode != IqamaMode.OFF }

  fun withPrayerConfig(prayer: PrayerName, config: PrayerIqamaConfig): IqamaPreferences {
    if (prayer !in FIVE_PRAYERS) return this
    val updated = perPrayer.toMutableMap()
    updated[prayer] = config.sanitized()
    return copy(perPrayer = updated.toMap())
  }

  fun toStorageString(): String {
    val entriesPart = FIVE_PRAYERS.joinToString(";") { prayer ->
      val cfg = configFor(prayer)
      "${prayer.name}:${cfg.mode.storageKey}:${cfg.offsetMinutes}:${cfg.fixedHour}:${cfg.fixedMinute}"
    }
    return "$STORAGE_VERSION|notify5=$notifyBefore5MinEnabled|prayers=$entriesPart"
  }

  companion object {
    private const val STORAGE_VERSION = "v1"

    val FIVE_PRAYERS: List<PrayerName> = listOf(
      PrayerName.FAJR,
      PrayerName.DHUHR,
      PrayerName.ASR,
      PrayerName.MAGHRIB,
      PrayerName.ISHA,
    )

    fun fromStorageString(raw: String?): IqamaPreferences {
      if (raw.isNullOrBlank()) return IqamaPreferences()
      return runCatching {
        var notify5 = false
        val map = LinkedHashMap<PrayerName, PrayerIqamaConfig>()

        for (token in raw.split("|")) {
          when {
            token.startsWith("notify5=") -> {
              notify5 = token.removePrefix("notify5=").trim().equals("true", ignoreCase = true)
            }
            token.startsWith("prayers=") -> {
              val value = token.removePrefix("prayers=")
              if (value.isNotBlank()) {
                for (item in value.split(";")) {
                  val parts = item.split(":")
                  if (parts.size >= 5) {
                    val prayer = FIVE_PRAYERS.firstOrNull {
                      it.name.equals(parts[0].trim(), ignoreCase = true)
                    } ?: continue
                    val mode = IqamaMode.fromStorageKey(parts[1])
                    val offset = parts[2].trim().toIntOrNull() ?: 15
                    val hour = parts[3].trim().toIntOrNull() ?: 12
                    val minute = parts[4].trim().toIntOrNull() ?: 0
                    map[prayer] = PrayerIqamaConfig(
                      mode = mode,
                      offsetMinutes = offset,
                      fixedHour = hour,
                      fixedMinute = minute,
                    ).sanitized()
                  }
                }
              }
            }
          }
        }
        IqamaPreferences(
          perPrayer = map.toMap(),
          notifyBefore5MinEnabled = notify5,
        )
      }.getOrElse { IqamaPreferences() }
    }
  }
}

data class UpcomingIqamaInfo(
  val prayerName: PrayerName,
  val iqamaTimeMillis: Long,
  val remainingMillis: Long,
)

internal fun effectiveDisplayTimeZone(
  baseTz: TimeZone,
  isSummerTimeActive: Boolean,
  epochMillis: Long,
): TimeZone {
  if (!isSummerTimeActive || baseTz.inDaylightTime(Date(epochMillis))) return baseTz
  val shiftedOffset = baseTz.getOffset(epochMillis) + 3_600_000
  return SimpleTimeZone(shiftedOffset, baseTz.id)
}

object IqamaScheduleCalculator {

  fun computeIqamaTimeMillis(
    entry: PrayerTimeEntry,
    config: PrayerIqamaConfig,
    timeZone: TimeZone = TimeZone.getDefault(),
    isSummerTimeActive: Boolean = false,
  ): Long? {
    val safe = config.sanitized()
    return when (safe.mode) {
      IqamaMode.OFF -> null
      IqamaMode.AFTER_AZAN -> entry.epochMillis + safe.offsetMinutes * 60_000L
      IqamaMode.FIXED_TIME -> {
        val displayTz = effectiveDisplayTimeZone(timeZone, isSummerTimeActive, entry.epochMillis)
        val cal = Calendar.getInstance(displayTz).apply {
          timeInMillis = entry.epochMillis
          set(Calendar.HOUR_OF_DAY, safe.fixedHour)
          set(Calendar.MINUTE, safe.fixedMinute)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        cal.timeInMillis
      }
    }
  }

  fun computeUpcomingIqama(
    schedule: DailyPrayerSchedule,
    prefs: IqamaPreferences,
    nowMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
    isSummerTimeActive: Boolean = false,
    tomorrowSchedule: DailyPrayerSchedule? = null,
  ): UpcomingIqamaInfo? {
    if (!prefs.hasAnyEnabled()) return null
    return findSoonestInSchedule(schedule, prefs, nowMillis, timeZone, isSummerTimeActive)
      ?: tomorrowSchedule?.let {
        findSoonestInSchedule(it, prefs, nowMillis, timeZone, isSummerTimeActive)
      }
  }

  private fun findSoonestInSchedule(
    schedule: DailyPrayerSchedule,
    prefs: IqamaPreferences,
    nowMillis: Long,
    timeZone: TimeZone,
    isSummerTimeActive: Boolean,
  ): UpcomingIqamaInfo? {
    val entryByPrayer = schedule.entries.associateBy { it.prayer }
    var soonest: UpcomingIqamaInfo? = null

    for (prayer in IqamaPreferences.FIVE_PRAYERS) {
      val entry = entryByPrayer[prayer] ?: continue
      val config = prefs.configFor(prayer)
      val iqamaMillis = computeIqamaTimeMillis(
        entry = entry,
        config = config,
        timeZone = timeZone,
        isSummerTimeActive = isSummerTimeActive,
      ) ?: continue
      if (iqamaMillis <= nowMillis) continue

      val candidate = UpcomingIqamaInfo(
        prayerName = prayer,
        iqamaTimeMillis = iqamaMillis,
        remainingMillis = iqamaMillis - nowMillis,
      )
      if (soonest == null || candidate.iqamaTimeMillis < soonest.iqamaTimeMillis) {
        soonest = candidate
      }
    }
    return soonest
  }

  fun formatCountdown(remainingMillis: Long, isArabic: Boolean): String {
    val totalSeconds = (remainingMillis.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (isArabic) {
      if (hours > 0L) {
        "$hours س $minutes د $seconds ث"
      } else {
        "$minutes د $seconds ث"
      }
    } else {
      String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }
  }
}
