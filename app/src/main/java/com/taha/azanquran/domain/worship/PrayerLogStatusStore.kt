package com.taha.azanquran.domain.worship

import android.content.Context
import android.content.SharedPreferences
import com.taha.azanquran.domain.model.PrayerName

enum class PrayerLogStatus(
  val storageKey: String,
  val labelAr: String,
  val labelEn: String,
) {
  ON_TIME("on_time", "في وقتها", "On Time"),
  JAMA_AH("jama_ah", "في جماعة", "In Jama'ah"),
  LATE_QADA("late_qada", "قضاء", "Make-up");

  fun localizedLabel(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

  companion object {
    fun fromStorageKey(key: String?): PrayerLogStatus? =
      entries.firstOrNull { it.storageKey == key }
  }
}

/**
 * Zero-migration SharedPreferences store for per-date prayer quality status
 * ([PrayerLogStatus.ON_TIME], [PrayerLogStatus.JAMA_AH], [PrayerLogStatus.LATE_QADA]).
 */
object PrayerLogStatusStore {
  private const val PREFS_NAME = "taha_prayer_log_status"

  private fun prefs(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun prefKey(dateKey: String, prayer: PrayerName): String =
    "${dateKey.trim()}_${prayer.key}"

  fun setStatus(
    context: Context,
    dateKey: String,
    prayer: PrayerName,
    status: PrayerLogStatus,
  ) {
    val trimmed = dateKey.trim()
    if (trimmed.isEmpty()) return
    prefs(context).edit().putString(prefKey(trimmed, prayer), status.storageKey).apply()
  }

  fun getStatus(
    context: Context,
    dateKey: String,
    prayer: PrayerName,
  ): PrayerLogStatus? {
    val trimmed = dateKey.trim()
    if (trimmed.isEmpty()) return null
    val raw = prefs(context).getString(prefKey(trimmed, prayer), null)
    return PrayerLogStatus.fromStorageKey(raw)
  }

  fun clearStatus(
    context: Context,
    dateKey: String,
    prayer: PrayerName,
  ) {
    val trimmed = dateKey.trim()
    if (trimmed.isEmpty()) return
    prefs(context).edit().remove(prefKey(trimmed, prayer)).apply()
  }

  fun statusesForDate(
    context: Context,
    dateKey: String,
  ): Map<PrayerName, PrayerLogStatus> {
    val trimmed = dateKey.trim()
    if (trimmed.isEmpty()) return emptyMap()
    val sharedPrefs = prefs(context)
    return buildMap {
      for (prayer in PrayerName.entries) {
        val status = PrayerLogStatus.fromStorageKey(
          sharedPrefs.getString(prefKey(trimmed, prayer), null)
        )
        if (status != null) {
          put(prayer, status)
        }
      }
    }
  }
}
