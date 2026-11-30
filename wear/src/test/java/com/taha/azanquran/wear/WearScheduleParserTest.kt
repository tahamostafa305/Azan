package com.taha.azanquran.wear

import com.taha.azanquran.wear.data.WearPrayerEntry
import com.taha.azanquran.wear.data.WearPrayerSnapshot
import com.taha.azanquran.wear.data.WearScheduleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WearScheduleParserTest {

  @Test
  fun resolveUpcomingPrayer_rollsOverAutomaticallyWhenWatchIsOffline() {
    val base = 1_735_689_600_000L
    val snapshot = WearPrayerSnapshot(
      nextPrayerName = "الفجر",
      nextPrayerKey = "fajr",
      nextPrayerTime = "5:10 AM",
      nextPrayerEpochMillis = base + 1_000L,
      dailyPrayers = listOf(
        WearPrayerEntry("fajr", "الفجر", "5:10 AM", base + 1_000L, isFard = true),
        WearPrayerEntry("sunrise", "الشروق", "6:40 AM", base + 5_000L, isFard = false),
        WearPrayerEntry("dhuhr", "الظهر", "12:05 PM", base + 10_000L, isFard = true),
        WearPrayerEntry("asr", "العصر", "3:15 PM", base + 20_000L, isFard = true),
      ),
    )

    // After Fajr and Sunrise have passed, watch should automatically advance to Dhuhr
    val upcoming = snapshot.resolveUpcomingPrayer(nowMillis = base + 6_000L)
    assertNotNull(upcoming)
    assertEquals("dhuhr", upcoming?.key)
    assertEquals("الظهر", upcoming?.label)
  }

  @Test
  fun formatLiveCountdown_formatsHoursMinutesSeconds() {
    val now = 1_700_000_000_000L
    val target = now + (2L * 3_600_000L) + (5L * 60_000L) + 9_000L
    assertEquals("02:05:09", WearScheduleParser.formatLiveCountdown(target, now))
    assertEquals("00:00:00", WearScheduleParser.formatLiveCountdown(now - 1_000L, now))
  }

  @Test
  fun progressToward_returnsBoundedFraction() {
    val base = 1_735_689_600_000L
    val fajr = WearPrayerEntry("fajr", "Fajr", "5:00 AM", base, isFard = true)
    val dhuhr = WearPrayerEntry("dhuhr", "Dhuhr", "12:00 PM", base + 400_000L, isFard = true)
    val snapshot = WearPrayerSnapshot(dailyPrayers = listOf(fajr, dhuhr))

    val halfway = snapshot.progressToward(dhuhr, nowMillis = base + 200_000L)
    assertTrue("Expected ~0.5 progress, got $halfway", halfway in 0.45f..0.55f)
  }
}
