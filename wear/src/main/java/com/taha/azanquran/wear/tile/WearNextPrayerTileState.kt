package com.taha.azanquran.wear.tile

import com.taha.azanquran.wear.data.WearPrayerSnapshot
import com.taha.azanquran.wear.data.WearScheduleParser

object WearTileDeepLinks {
  const val EXTRA_WEAR_PAGE = "extra_wear_page"
  const val PAGE_NEXT = "next"
  const val PAGE_SCHEDULE = "schedule"
  const val PAGE_QIBLA = "qibla"
  const val PAGE_TASBEEH = "tasbeeh"

  fun resolvePageIndex(pageKey: String?): Int = when (pageKey) {
    PAGE_SCHEDULE -> 1
    PAGE_QIBLA -> 2
    PAGE_TASBEEH -> 3
    else -> 0
  }
}

data class WearNextPrayerTileState(
  val hasData: Boolean,
  val cityName: String,
  val prayerName: String,
  val prayerTime: String,
  val countdownLabel: String,
  val progressFraction: Float,
  val progressSweepDegrees: Float,
  val tasbeehCount: Int,
  val isAzanActive: Boolean,
  val targetEpochMillis: Long = 0L,
)

object WearNextPrayerTileStateCalculator {

  fun compute(
    snapshot: WearPrayerSnapshot,
    nowMillis: Long,
    tasbeehCount: Int = 0,
    isArabic: Boolean = false,
  ): WearNextPrayerTileState {
    val safeCity = snapshot.cityName.ifBlank { if (isArabic) "طه أذان" else "Taha Azan" }
    val upcoming = if (snapshot.hasData) snapshot.resolveUpcomingPrayer(nowMillis) else null

    val isAzanActive = snapshot.isAzanAlertActive(nowMillis)
    if (!snapshot.hasData || upcoming == null) {
      return WearNextPrayerTileState(
        hasData = false,
        cityName = safeCity,
        prayerName = if (isArabic) "مزامنة الهاتف" else "Sync Phone",
        prayerTime = "--:--",
        countdownLabel = if (isArabic) "افتح التطبيق" else "Open app",
        progressFraction = 0f,
        progressSweepDegrees = 0f,
        tasbeehCount = tasbeehCount.coerceAtLeast(0),
        isAzanActive = isAzanActive,
        targetEpochMillis = 0L,
      )
    }

    val progress = snapshot.progressToward(upcoming, nowMillis).coerceIn(0f, 1f)
    val sweepDegrees = (progress * 360f).coerceIn(0f, 360f)
    val countdown = if (upcoming.epochMillis > nowMillis) {
      val short = WearScheduleParser.formatShortRemaining(
        targetEpochMillis = upcoming.epochMillis,
        nowMillis = nowMillis,
        isArabic = isArabic,
      )
      if (isArabic) "بعد $short" else "in $short"
    } else {
      if (isArabic) "الآن" else "Now"
    }

    return WearNextPrayerTileState(
      hasData = true,
      cityName = safeCity,
      prayerName = upcoming.label.ifBlank { upcoming.key },
      prayerTime = upcoming.formattedTime.ifBlank { "--:--" },
      countdownLabel = countdown,
      progressFraction = progress,
      progressSweepDegrees = sweepDegrees,
      tasbeehCount = tasbeehCount.coerceAtLeast(0),
      isAzanActive = isAzanActive,
      targetEpochMillis = upcoming.epochMillis,
    )
  }
}
