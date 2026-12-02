package com.taha.azanquran.wear

import com.taha.azanquran.wear.data.WearPrayerEntry
import com.taha.azanquran.wear.data.WearPrayerSnapshot
import com.taha.azanquran.wear.tile.WearNextPrayerTileStateCalculator
import com.taha.azanquran.wear.tile.WearTileDeepLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WearNextPrayerTileStateTest {

  @Test
  fun computesUnsyncedFallbackStateWhenNoPrayerDataAvailable() {
    val state = WearNextPrayerTileStateCalculator.compute(
      snapshot = WearPrayerSnapshot(),
      nowMillis = 1_750_000_000_000L,
      tasbeehCount = 12,
      isArabic = false,
    )
    assertFalse(state.hasData)
    assertEquals("Taha Azan", state.cityName)
    assertEquals("Sync Phone", state.prayerName)
    assertEquals("--:--", state.prayerTime)
    assertEquals(0f, state.progressFraction, 0.0001f)
    assertEquals(0f, state.progressSweepDegrees, 0.0001f)
    assertEquals(12, state.tasbeehCount)
    assertEquals(0L, state.targetEpochMillis)
  }

  @Test
  fun computesUpcomingPrayerCountdownAndProgressArcFromSchedule() {
    val base = 1_750_000_000_000L
    val hour = 3_600_000L
    val snapshot = WearPrayerSnapshot(
      cityName = "Madinah",
      nextPrayerName = "Asr",
      nextPrayerKey = "ASR",
      nextPrayerTime = "3:30 PM",
      nextPrayerEpochMillis = base + 4 * hour,
      dailyPrayers = listOf(
        WearPrayerEntry(key = "DHUHR", label = "Dhuhr", formattedTime = "12:30 PM", epochMillis = base),
        WearPrayerEntry(key = "ASR", label = "Asr", formattedTime = "3:30 PM", epochMillis = base + 4 * hour),
      ),
    )

    // Midpoint between Dhuhr (base) and Asr (base + 4h) => progress = 0.5, sweep = 180°
    val state = WearNextPrayerTileStateCalculator.compute(
      snapshot = snapshot,
      nowMillis = base + 2 * hour,
      tasbeehCount = 33,
      isArabic = false,
    )
    assertTrue(state.hasData)
    assertEquals("Madinah", state.cityName)
    assertEquals("Asr", state.prayerName)
    assertEquals("3:30 PM", state.prayerTime)
    assertEquals("in 2h", state.countdownLabel)
    assertEquals(0.5f, state.progressFraction, 0.01f)
    assertEquals(180f, state.progressSweepDegrees, 1.5f)
    assertEquals(33, state.tasbeehCount)
    assertEquals(base + 4 * hour, state.targetEpochMillis)
  }

  @Test
  fun resolvesTileDeepLinkPageIndices() {
    assertEquals(0, WearTileDeepLinks.resolvePageIndex(null))
    assertEquals(0, WearTileDeepLinks.resolvePageIndex(WearTileDeepLinks.PAGE_NEXT))
    assertEquals(1, WearTileDeepLinks.resolvePageIndex(WearTileDeepLinks.PAGE_SCHEDULE))
    assertEquals(2, WearTileDeepLinks.resolvePageIndex(WearTileDeepLinks.PAGE_QIBLA))
    assertEquals(3, WearTileDeepLinks.resolvePageIndex(WearTileDeepLinks.PAGE_TASBEEH))
  }

  @Test
  fun treatsExpiredAzanActiveSnapshotAsNotRinging() {
    val azanStartedAt = 1_750_000_000_000L
    val snapshot = WearPrayerSnapshot(
      cityName = "Makkah",
      nextPrayerName = "Maghrib",
      nextPrayerKey = "MAGHRIB",
      nextPrayerTime = "6:45 PM",
      nextPrayerEpochMillis = azanStartedAt + 3_600_000L,
      azanActive = true,
      azanPrayerName = "Asr",
      azanFormattedTime = "3:30 PM",
      azanUpdatedAtMillis = azanStartedAt,
    )

    val freshState = WearNextPrayerTileStateCalculator.compute(
      snapshot = snapshot,
      nowMillis = azanStartedAt + (2L * 60_000L),
      isArabic = false,
    )
    assertTrue(freshState.isAzanActive)

    val expiredState = WearNextPrayerTileStateCalculator.compute(
      snapshot = snapshot,
      nowMillis = azanStartedAt + (5L * 60_000L) + 1_000L,
      isArabic = false,
    )
    assertFalse(expiredState.isAzanActive)
  }
}
