package com.taha.azanquran.domain.prayer

import java.util.Locale

enum class SunnahFastType(val key: String) {
  MONDAY("MONDAY"),
  THURSDAY("THURSDAY"),
  WHITE_DAYS("WHITE_DAYS"),
  ASHURA("ASHURA"),
  ARAFAH("ARAFAH"),
  VOLUNTARY("VOLUNTARY");

  companion object {
    fun fromKey(key: String?): SunnahFastType =
      entries.firstOrNull { it.key == key } ?: VOLUNTARY
  }
}

enum class IslamicEventCategory(
  val key: String,
  val hijriMonth: Int,
  val hijriDay: Int,
) {
  ISLAMIC_NEW_YEAR("islamic_new_year", 1, 1),
  ASHURA("ashura", 1, 10),
  MAWLID("mawlid", 3, 12),
  ISRA_MIRAJ("isra_miraj", 7, 27),
  MID_SHABAN("mid_shaban", 8, 15),
  RAMADAN_START("ramadan_start", 9, 1),
  LAYLAT_AL_QADR("laylat_al_qadr", 9, 27),
  EID_AL_FITR("eid_al_fitr", 10, 1),
  DAY_OF_ARAFAH("day_of_arafah", 12, 9),
  EID_AL_ADHA("eid_al_adha", 12, 10),
}

data class FastingDayStatus(
  val dateKey: String,
  val gregorianDate: GregorianDate,
  val hijriDate: HijriDate,
  val dayOfWeekIndex: Int, // 0 = Sun .. 6 = Sat
  val isMonday: Boolean,
  val isThursday: Boolean,
  val isWhiteDay: Boolean,
  val isAshura: Boolean,
  val isArafah: Boolean,
  val recommendedTypes: List<SunnahFastType>,
  val primaryType: SunnahFastType,
  val isFasted: Boolean = false,
  val loggedFastType: SunnahFastType? = null,
) {
  val hasSunnahRecommendation: Boolean
    get() = recommendedTypes.isNotEmpty()
}

data class UpcomingIslamicEvent(
  val id: String,
  val category: IslamicEventCategory,
  val hijriDate: HijriDate,
  val gregorianDate: GregorianDate,
  val daysUntil: Int,
)

object IslamicCalendarEvents {

  fun dateKey(greg: GregorianDate): String =
    String.format(Locale.US, "%04d-%02d-%02d", greg.year, greg.month, greg.day)

  fun inspectFastingDay(
    gregorianDate: GregorianDate,
    hijriDate: HijriDate = HijriDateConverter.gregorianToHijri(
      gregorianDate.year,
      gregorianDate.month,
      gregorianDate.day,
    ),
    fastedMap: Map<String, SunnahFastType> = emptyMap(),
  ): FastingDayStatus {
    val jdn = HijriDateConverter.gregorianToJdn(
      gregorianDate.year,
      gregorianDate.month,
      gregorianDate.day,
    )
    val dow = HijriDateConverter.dayOfWeekIndex(jdn)
    val isMonday = dow == 1
    val isThursday = dow == 4
    val isWhiteDay = hijriDate.day in 13..15
    val isAshura = hijriDate.month == 1 && hijriDate.day in 9..10
    val isArafah = hijriDate.month == 12 && hijriDate.day == 9

    val recommended = buildList {
      if (isArafah) add(SunnahFastType.ARAFAH)
      if (isAshura) add(SunnahFastType.ASHURA)
      if (isWhiteDay) add(SunnahFastType.WHITE_DAYS)
      if (isMonday) add(SunnahFastType.MONDAY)
      if (isThursday) add(SunnahFastType.THURSDAY)
    }

    val key = dateKey(gregorianDate)
    val loggedType = fastedMap[key]
    return FastingDayStatus(
      dateKey = key,
      gregorianDate = gregorianDate,
      hijriDate = hijriDate,
      dayOfWeekIndex = dow,
      isMonday = isMonday,
      isThursday = isThursday,
      isWhiteDay = isWhiteDay,
      isAshura = isAshura,
      isArafah = isArafah,
      recommendedTypes = recommended,
      primaryType = recommended.firstOrNull() ?: SunnahFastType.VOLUNTARY,
      isFasted = loggedType != null,
      loggedFastType = loggedType,
    )
  }

  /**
   * Returns the next upcoming Sunnah fasting days (Mondays, Thursdays, White Days 13-14-15 Hijri)
   * starting from [fromGregorian].
   */
  fun upcomingSunnahFasts(
    fromGregorian: GregorianDate,
    fastedMap: Map<String, SunnahFastType> = emptyMap(),
    limit: Int = 6,
    horizonDays: Int = 35,
    hijriDayAdjustment: Int = 0,
  ): List<FastingDayStatus> {
    val safeAdj = hijriDayAdjustment.coerceIn(-2, 2)
    val startJdn = HijriDateConverter.gregorianToJdn(
      fromGregorian.year,
      fromGregorian.month,
      fromGregorian.day,
    )
    val results = mutableListOf<FastingDayStatus>()
    for (offset in 0 until horizonDays) {
      val greg = HijriDateConverter.jdnToGregorian(startJdn + offset)
      val hijri = HijriDateConverter.jdnToHijri(startJdn + offset + safeAdj)
      val status = inspectFastingDay(greg, hijri, fastedMap)
      if (status.hasSunnahRecommendation) {
        results.add(status)
        if (results.size >= limit) break
      }
    }
    return results
  }

  /**
   * Returns upcoming Islamic events sorted chronologically from [fromGregorian].
   */
  fun upcomingIslamicEvents(
    fromGregorian: GregorianDate,
    limit: Int = 4,
    hijriDayAdjustment: Int = 0,
  ): List<UpcomingIslamicEvent> {
    val safeAdj = hijriDayAdjustment.coerceIn(-2, 2)
    val todayJdn = HijriDateConverter.gregorianToJdn(
      fromGregorian.year,
      fromGregorian.month,
      fromGregorian.day,
    )
    val currentHijri = HijriDateConverter.jdnToHijri(todayJdn + safeAdj)

    val events = IslamicEventCategory.entries.map { category ->
      val sameYearGregJdn = HijriDateConverter.hijriToJdn(
        currentHijri.year,
        category.hijriMonth,
        category.hijriDay,
      ) - safeAdj
      val targetHijriYear = if (sameYearGregJdn >= todayJdn) currentHijri.year else currentHijri.year + 1
      val targetGregJdn = HijriDateConverter.hijriToJdn(
        targetHijriYear,
        category.hijriMonth,
        category.hijriDay,
      ) - safeAdj
      val targetHijri = HijriDate(targetHijriYear, category.hijriMonth, category.hijriDay)
      val targetGreg = HijriDateConverter.jdnToGregorian(targetGregJdn)
      UpcomingIslamicEvent(
        id = "${category.key}_$targetHijriYear",
        category = category,
        hijriDate = targetHijri,
        gregorianDate = targetGreg,
        daysUntil = (targetGregJdn - todayJdn).coerceAtLeast(0),
      )
    }

    return events.sortedBy { it.daysUntil }.take(limit)
  }
}
