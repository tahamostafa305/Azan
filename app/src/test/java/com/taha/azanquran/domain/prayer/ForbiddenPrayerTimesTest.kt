package com.taha.azanquran.domain.prayer

import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.ForbiddenPrayerPeriod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.TravelerCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ForbiddenPrayerTimesTest {

  private val makkahSettings = UserAppSettings(
    calculationMethod = CalculationMethod.MAKKAH,
    asrJuristic = AsrJuristic.STANDARD,
    use24Hour = true,
    activeCity = TravelerCity(
      id = "makkah",
      name = "Makkah",
      country = "Saudi Arabia",
      latitude = 21.4225,
      longitude = 39.8262,
      timeZoneId = "Asia/Riyadh",
    ),
  )

  private fun targetDate() = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
    set(2026, Calendar.NOVEMBER, 14, 12, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }.time

  @Test
  fun calculateNightMilestones_producesThreeOrderedForbiddenWindowsWithExactDurations() {
    val date = targetDate()
    val schedule = PrayerTimesCalculator.calculateDailySchedule(makkahSettings, date)
    val milestones = PrayerTimesCalculator.calculateNightMilestones(makkahSettings, date)

    val sunrise = schedule.entries.first { it.prayer == PrayerName.SUNRISE }
    val dhuhr = schedule.entries.first { it.prayer == PrayerName.DHUHR }
    val maghrib = schedule.entries.first { it.prayer == PrayerName.MAGHRIB }

    val windows = milestones.forbiddenWindows
    assertEquals("Expected 3 forbidden Nafl prayer windows", 3, windows.size)
    assertEquals(
      listOf(
        ForbiddenPrayerPeriod.AFTER_SUNRISE,
        ForbiddenPrayerPeriod.SOLAR_ZENITH,
        ForbiddenPrayerPeriod.BEFORE_SUNSET,
      ),
      windows.map { it.period },
    )

    // 1. After Sunrise: sunrise -> sunrise + 15 min (until Duha)
    val afterSunrise = windows[0]
    assertEquals(sunrise.epochMillis, afterSunrise.startMillis)
    assertEquals(15L * 60_000L, afterSunrise.endMillis - afterSunrise.startMillis)
    assertEquals(milestones.duhaMillis, afterSunrise.endMillis)

    // 2. Solar Zenith: dhuhr - 10 min -> dhuhr
    val solarZenith = windows[1]
    assertEquals(dhuhr.epochMillis, solarZenith.endMillis)
    assertEquals(10L * 60_000L, solarZenith.endMillis - solarZenith.startMillis)

    // 3. Before Sunset: maghrib - 15 min -> maghrib
    val beforeSunset = windows[2]
    assertEquals(maghrib.epochMillis, beforeSunset.endMillis)
    assertEquals(15L * 60_000L, beforeSunset.endMillis - beforeSunset.startMillis)

    // Strictly ordered and non-overlapping across the day
    assertTrue(afterSunrise.endMillis < solarZenith.startMillis)
    assertTrue(solarZenith.endMillis < beforeSunset.startMillis)

    // Formatted labels are populated
    windows.forEach { window ->
      assertTrue(window.startFormatted.isNotBlank())
      assertTrue(window.endFormatted.isNotBlank())
    }
  }

  @Test
  fun activeForbiddenWindow_matchesHalfOpenIntervalBoundaries() {
    val milestones = PrayerTimesCalculator.calculateNightMilestones(makkahSettings, targetDate())
    val windows = milestones.forbiddenWindows
    assertEquals(3, windows.size)

    for (window in windows) {
      assertNull(
        "1ms before ${window.period} should not be active",
        milestones.activeForbiddenWindow(window.startMillis - 1L),
      )
      assertEquals(
        "Exact start of ${window.period} should be active",
        window,
        milestones.activeForbiddenWindow(window.startMillis),
      )
      assertEquals(
        "Midpoint of ${window.period} should be active",
        window,
        milestones.activeForbiddenWindow((window.startMillis + window.endMillis) / 2L),
      )
      assertNull(
        "Exact end of ${window.period} should be excluded",
        milestones.activeForbiddenWindow(window.endMillis),
      )
    }
  }
}
