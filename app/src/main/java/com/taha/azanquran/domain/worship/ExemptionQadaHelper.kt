package com.taha.azanquran.domain.worship

import android.content.Context
import android.content.SharedPreferences
import com.taha.azanquran.domain.prayer.HijriDateConverter

/**
 * Helper for Women's Exemption Mode v2:
 * - Persists the optional "Mute Azan during exemption" preference.
 * - Tracks counted Ramadan Qada fast dates without duplicates.
 * - Computes auto Ramadan Qada days from excused date keys.
 */
object ExemptionQadaHelper {

  const val PREFS_NAME = "taha_exemption_prefs"
  const val RAMADAN_HIJRI_MONTH = 9

  private const val KEY_MUTE_AZAN_DURING_EXEMPTION = "mute_azan_during_exemption"
  private const val KEY_COUNTED_RAMADAN_QADA_DATES = "counted_ramadan_qada_dates"

  private fun prefs(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun isMuteAzanDuringExemptionEnabled(context: Context): Boolean =
    prefs(context).getBoolean(KEY_MUTE_AZAN_DURING_EXEMPTION, false)

  fun setMuteAzanDuringExemptionEnabled(context: Context, enabled: Boolean) {
    prefs(context).edit().putBoolean(KEY_MUTE_AZAN_DURING_EXEMPTION, enabled).apply()
  }

  fun getCountedRamadanQadaDates(context: Context): Set<String> =
    prefs(context)
      .getStringSet(KEY_COUNTED_RAMADAN_QADA_DATES, emptySet())
      ?.map { it.trim() }
      ?.filter { it.isNotEmpty() }
      ?.toSet()
      ?: emptySet()

  /**
   * Pure testable helper: records [dateKey] only when [isExemptionActive] is true,
   * [hijriMonth] is Ramadan (9), and [dateKey] is not already in [alreadyCountedDates].
   */
  fun recordRamadanQadaDateIfEligible(
    dateKey: String,
    hijriMonth: Int,
    isExemptionActive: Boolean,
    alreadyCountedDates: Set<String>,
  ): Pair<Boolean, Set<String>> {
    val normalized = dateKey.trim()
    if (normalized.isEmpty()) return false to alreadyCountedDates
    if (!isExemptionActive || hijriMonth != RAMADAN_HIJRI_MONTH) {
      return false to alreadyCountedDates
    }
    if (normalized in alreadyCountedDates) {
      return false to alreadyCountedDates
    }
    return true to (alreadyCountedDates + normalized)
  }

  /**
   * Counts unique dates in [excusedDateKeys] whose resolved Hijri month is Ramadan (9).
   */
  fun computeAutoRamadanQadaDays(
    excusedDateKeys: Set<String>,
    hijriMonthResolver: (String) -> Int,
  ): Int =
    excusedDateKeys
      .asSequence()
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinct()
      .count { dateKey -> hijriMonthResolver(dateKey) == RAMADAN_HIJRI_MONTH }

  fun syncRamadanQadaForDate(
    context: Context,
    dateKey: String,
    hijriMonth: Int,
    isExemptionActive: Boolean,
  ): Boolean {
    val existing = getCountedRamadanQadaDates(context)
    val (recorded, updated) = recordRamadanQadaDateIfEligible(
      dateKey = dateKey,
      hijriMonth = hijriMonth,
      isExemptionActive = isExemptionActive,
      alreadyCountedDates = existing,
    )
    if (recorded) {
      prefs(context)
        .edit()
        .putStringSet(KEY_COUNTED_RAMADAN_QADA_DATES, updated.toSet())
        .apply()
    }
    return recorded
  }

  fun resolveHijriMonthFromDateKey(
    dateKey: String,
    dayAdjustment: Int = 0,
  ): Int {
    val parts = dateKey.trim().split("-")
    if (parts.size != 3) return 0
    val year = parts[0].toIntOrNull() ?: return 0
    val month = parts[1].toIntOrNull() ?: return 0
    val day = parts[2].toIntOrNull() ?: return 0
    return runCatching {
      HijriDateConverter.gregorianToHijri(year, month, day, dayAdjustment).month
    }.getOrDefault(0)
  }
}
