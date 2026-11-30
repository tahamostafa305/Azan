package com.taha.azanquran.domain.prayer

import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimesCalculatorTest {

  @Test
  fun calculateDay_makkah_producesOrderedPrayerTimes() {
    val schedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 11,
      day = 14,
      latitude = 21.4225,
      longitude = 39.8262,
      timeZoneId = "Asia/Riyadh",
      cityName = "Makkah",
      country = "Saudi Arabia",
      method = CalculationMethod.MAKKAH,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
    )

    assertEquals("2026-11-14", schedule.dateKey)
    assertEquals(6, schedule.entries.size)
    val epochs = schedule.entries.map { it.epochMillis }
    for (i in 0 until epochs.lastIndex) {
      assertTrue(
        "Expected ${schedule.entries[i].prayer} < ${schedule.entries[i + 1].prayer}",
        epochs[i] < epochs[i + 1],
      )
    }

    val maghrib = schedule.entries.first { it.prayer == PrayerName.MAGHRIB }
    val isha = schedule.entries.first { it.prayer == PrayerName.ISHA }
    // Umm al-Qura sets Isha 90 minutes after Maghrib
    assertEquals(90L * 60_000L, isha.epochMillis - maghrib.epochMillis)
  }

  @Test
  fun calculateDay_asrHanafiLaterThanStandard() {
    val standard = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 6,
      day = 15,
      latitude = 51.5074,
      longitude = -0.1278,
      timeZoneId = "Europe/London",
      cityName = "London",
      country = "UK",
      method = CalculationMethod.MWL,
      asrJuristic = AsrJuristic.STANDARD,
    )
    val hanafi = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 6,
      day = 15,
      latitude = 51.5074,
      longitude = -0.1278,
      timeZoneId = "Europe/London",
      cityName = "London",
      country = "UK",
      method = CalculationMethod.MWL,
      asrJuristic = AsrJuristic.HANAFI,
    )

    val stdAsr = standard.entries.first { it.prayer == PrayerName.ASR }.epochMillis
    val hanAsr = hanafi.entries.first { it.prayer == PrayerName.ASR }.epochMillis
    assertTrue("Hanafi Asr should be later than Standard Asr", hanAsr > stdAsr)
  }

  @Test
  fun qiblaBearing_londonAndNewYork_areAccurate() {
    val londonQibla = PrayerTimesCalculator.qiblaBearing(51.5074, -0.1278)
    assertEquals(119.0, londonQibla, 2.0)

    val nyQibla = PrayerTimesCalculator.qiblaBearing(40.7128, -74.0060)
    assertEquals(58.5, nyQibla, 2.0)

    val londonDistanceKm = PrayerTimesCalculator.distanceToKaabaKm(51.5074, -0.1278)
    assertTrue("London to Makkah should be ~4750 km", londonDistanceKm in 4500..5000)
  }

  @Test
  fun toHijriDateString_returnsNonEmptyFormattedDate() {
    val hijri = PrayerTimesCalculator.toHijriDateString(2026, 11, 14)
    assertTrue("Expected AH suffix in $hijri", hijri.endsWith("AH"))
  }
}
