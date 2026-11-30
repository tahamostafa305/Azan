package com.taha.azanquran.wear

import com.taha.azanquran.wear.data.WearPrayerEntry
import com.taha.azanquran.wear.data.WearPrayerSnapshot
import com.taha.azanquran.wear.data.WearPrayerStore
import com.taha.azanquran.wear.data.WearScheduleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WearOfflineRolloverAndAzanExpiryTest {

  @Test
  fun resolveUpcomingPrayer_afterIshaOffline_projectsTomorrowsFajrAndAvoidsZeroMinutes() {
    val fajrToday = 1_735_707_600_000L // 05:00
    val oneHour = 3_600_000L
    val oneDay = 24L * oneHour

    val snapshot = WearPrayerSnapshot(
      nextPrayerName = "Isha",
      nextPrayerKey = "isha",
      nextPrayerTime = "8:00 PM",
      nextPrayerEpochMillis = fajrToday + 15L * oneHour,
      dailyPrayers = listOf(
        WearPrayerEntry("fajr", "Fajr", "5:00 AM", fajrToday, isFard = true),
        WearPrayerEntry("sunrise", "Sunrise", "6:30 AM", fajrToday + 90L * 60_000L, isFard = false),
        WearPrayerEntry("dhuhr", "Dhuhr", "12:15 PM", fajrToday + 7L * oneHour, isFard = true),
        WearPrayerEntry("asr", "Asr", "3:30 PM", fajrToday + 10L * oneHour, isFard = true),
        WearPrayerEntry("maghrib", "Maghrib", "6:15 PM", fajrToday + 13L * oneHour, isFard = true),
        WearPrayerEntry("isha", "Isha", "8:00 PM", fajrToday + 15L * oneHour, isFard = true),
      ),
    )

    // 2 hours after Isha (22:00), all of today's prayers have passed while watch is offline
    val nowPostIsha = fajrToday + 17L * oneHour
    val upcoming = snapshot.resolveUpcomingPrayer(nowMillis = nowPostIsha)

    assertNotNull(upcoming)
    assertEquals("fajr", upcoming!!.key)
    assertEquals("Fajr", upcoming.label)
    assertEquals(fajrToday + oneDay, upcoming.epochMillis)
    assertTrue("Projected Fajr must be in the future", upcoming.epochMillis > nowPostIsha)

    val remaining = WearScheduleParser.formatShortRemaining(upcoming.epochMillis, nowPostIsha, isArabic = false)
    assertNotEquals("0m", remaining)
    assertEquals("7h", remaining)

    val progress = snapshot.progressToward(upcoming, nowMillis = nowPostIsha)
    assertTrue("Progress after Isha should be strictly less than 1.0, got $progress", progress < 1f)
    assertTrue("Progress after Isha should be positive, got $progress", progress > 0f)
  }

  @Test
  fun resolveUpcomingPrayer_multiDayOffline_stillProjectsFutureFajr() {
    val fajrDay1 = 1_735_707_600_000L
    val oneHour = 3_600_000L
    val oneDay = 24L * oneHour
    val snapshot = WearPrayerSnapshot(
      dailyPrayers = listOf(
        WearPrayerEntry("fajr", "Fajr", "5:00 AM", fajrDay1, isFard = true),
        WearPrayerEntry("isha", "Isha", "8:00 PM", fajrDay1 + 15L * oneHour, isFard = true),
      ),
    )

    // 40 hours after Day 1 Fajr (evening of Day 2)
    val nowDay2Evening = fajrDay1 + 40L * oneHour
    val upcoming = snapshot.resolveUpcomingPrayer(nowMillis = nowDay2Evening)

    assertNotNull(upcoming)
    assertEquals(fajrDay1 + 2L * oneDay, upcoming!!.epochMillis)
    assertTrue(upcoming.epochMillis > nowDay2Evening)
    assertNotEquals("0m", WearScheduleParser.formatShortRemaining(upcoming.epochMillis, nowDay2Evening))
  }

  @Test
  fun azanAlertState_expiresAfterFiveMinutesStaleWindow() {
    val t0 = 1_735_700_000_000L
    val activeSnapshot = WearPrayerSnapshot(
      azanActive = true,
      azanPrayerName = "Maghrib",
      azanFormattedTime = "6:15 PM",
      azanUpdatedAtMillis = t0,
    )

    // Within 5-minute window: still active
    val withinWindow = t0 + (4L * 60L * 1000L)
    assertTrue(activeSnapshot.isAzanAlertActive(nowMillis = withinWindow))
    assertFalse(WearPrayerStore.isAzanAlertStale(isActive = true, azanUpdatedAtMillis = t0, nowMillis = withinWindow))
    assertTrue(activeSnapshot.expireStaleAzan(nowMillis = withinWindow).azanActive)

    // Past 5-minute window: automatically expires
    val pastWindow = t0 + WearPrayerStore.AZAN_ALERT_STALE_MILLIS + 1_000L
    assertFalse(activeSnapshot.isAzanAlertActive(nowMillis = pastWindow))
    assertTrue(WearPrayerStore.isAzanAlertStale(isActive = true, azanUpdatedAtMillis = t0, nowMillis = pastWindow))

    val expired = activeSnapshot.expireStaleAzan(nowMillis = pastWindow)
    assertFalse(expired.azanActive)
    assertEquals("", expired.azanPrayerName)
    assertEquals("", expired.azanFormattedTime)
    assertEquals(0L, expired.azanUpdatedAtMillis)
  }

  @Test
  fun azanAlertState_withMissingTimestamp_isTreatedAsStaleAndCleared() {
    val legacyStuckSnapshot = WearPrayerSnapshot(
      azanActive = true,
      azanPrayerName = "Fajr",
      azanFormattedTime = "5:00 AM",
      azanUpdatedAtMillis = 0L,
    )

    val now = 1_735_700_000_000L
    assertFalse(legacyStuckSnapshot.isAzanAlertActive(nowMillis = now))
    assertTrue(WearPrayerStore.isAzanAlertStale(isActive = true, azanUpdatedAtMillis = 0L, nowMillis = now))

    val cleared = legacyStuckSnapshot.expireStaleAzan(nowMillis = now)
    assertFalse(cleared.azanActive)
    assertEquals("", cleared.azanPrayerName)
  }
}
