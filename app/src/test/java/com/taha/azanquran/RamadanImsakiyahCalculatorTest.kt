package com.taha.azanquran

import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.prayer.RamadanCountdownTarget
import com.taha.azanquran.domain.prayer.RamadanImsakiyahCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RamadanImsakiyahCalculatorTest {

  @Test
  fun detectsRamadanAutomaticallyAndRespectsPreviewToggle() {
    val ramadanHijri = HijriDate(year = 1447, month = 9, day = 12)
    val detected = RamadanImsakiyahCalculator.detectRamadanStatus(ramadanHijri, previewEnabled = false)
    assertTrue(detected.isRamadanActive)
    assertTrue(detected.isAutoDetectedRamadan)
    assertFalse(detected.isPreviewMode)
    assertEquals(12, detected.ramadanDay)
    assertEquals(1447, detected.hijriYear)

    val shawwalHijri = HijriDate(year = 1447, month = 10, day = 5)
    val off = RamadanImsakiyahCalculator.detectRamadanStatus(shawwalHijri, previewEnabled = false)
    assertFalse(off.isRamadanActive)
    assertFalse(off.isAutoDetectedRamadan)
    assertEquals(1448, off.hijriYear) // targets next Ramadan

    val preview = RamadanImsakiyahCalculator.detectRamadanStatus(shawwalHijri, previewEnabled = true)
    assertTrue(preview.isRamadanActive)
    assertFalse(preview.isAutoDetectedRamadan)
    assertTrue(preview.isPreviewMode)
    assertEquals(1448, preview.hijriYear)
  }

  @Test
  fun computesImsakAndIftarCountdownsAccuratelyAcrossDayPhases() {
    val schedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 3,
      day = 5,
      latitude = 21.4225,
      longitude = 39.8262,
      timeZoneId = "Asia/Riyadh",
      cityName = "Makkah",
      country = "Saudi Arabia",
      method = CalculationMethod.MAKKAH,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
      isSummerTimeActive = false,
      manualOffsets = emptyMap(),
      language = AppLanguage.EN,
    )
    val fajrMillis = schedule.entries.first { it.prayer == PrayerName.FAJR }.epochMillis
    val maghribMillis = schedule.entries.first { it.prayer == PrayerName.MAGHRIB }.epochMillis
    val expectedImsak = fajrMillis - 10 * 60_000L
    assertEquals(expectedImsak, RamadanImsakiyahCalculator.computeImsakEpochMillis(fajrMillis, 10))

    // Phase 1: 30 minutes before Imsak -> counts down to Imsak/Suhoor
    val beforeImsak = RamadanImsakiyahCalculator.computeLiveCountdown(
      schedule = schedule,
      nowMillis = expectedImsak - 30 * 60_000L,
      imsakOffsetMinutes = 10,
      timeZoneId = "Asia/Riyadh",
      use24Hour = true,
    )
    assertNotNull(beforeImsak)
    assertEquals(RamadanCountdownTarget.IMSAK_SUHOOR, beforeImsak!!.target)
    assertEquals("00:30:00", beforeImsak.formattedCountdown)

    // Phase 2: 2 hours before Maghrib -> counts down to Iftar
    val beforeIftar = RamadanImsakiyahCalculator.computeLiveCountdown(
      schedule = schedule,
      nowMillis = maghribMillis - 2 * 3_600_000L,
      imsakOffsetMinutes = 10,
      timeZoneId = "Asia/Riyadh",
      use24Hour = true,
    )
    assertNotNull(beforeIftar)
    assertEquals(RamadanCountdownTarget.IFTAR, beforeIftar!!.target)
    assertEquals("02:00:00", beforeIftar.formattedCountdown)

    // Phase 3: After Maghrib -> counts down to next day's Imsak/Suhoor
    val afterMaghrib = RamadanImsakiyahCalculator.computeLiveCountdown(
      schedule = schedule,
      nowMillis = maghribMillis + 15 * 60_000L,
      imsakOffsetMinutes = 10,
      timeZoneId = "Asia/Riyadh",
      use24Hour = true,
    )
    assertNotNull(afterMaghrib)
    assertEquals(RamadanCountdownTarget.IMSAK_SUHOOR, afterMaghrib!!.target)
    assertTrue(afterMaghrib.targetEpochMillis > maghribMillis)
  }

  @Test
  fun buildsComplete30DayRamadanImsakiyahTable() {
    val rows = RamadanImsakiyahCalculator.build30DayImsakiyah(
      ramadanHijriYear = 1447,
      latitude = 30.0444,
      longitude = 31.2357,
      timeZoneId = "Africa/Cairo",
      cityName = "Cairo",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
      isSummerTimeActive = false,
      manualOffsets = emptyMap(),
      language = AppLanguage.EN,
      imsakOffsetMinutes = 10,
    )

    assertEquals(30, rows.size)
    assertEquals(1, rows.first().ramadanDay)
    assertEquals(30, rows.last().ramadanDay)
    for (i in 1 until rows.size) {
      assertTrue(
        "Imsak timestamps must progress monotonically day by day",
        rows[i].imsakEpochMillis > rows[i - 1].imsakEpochMillis,
      )
    }
    assertTrue(rows.all { it.imsakFormatted.isNotBlank() && it.fajrFormatted.isNotBlank() && it.maghribFormatted.isNotBlank() })
  }
}
