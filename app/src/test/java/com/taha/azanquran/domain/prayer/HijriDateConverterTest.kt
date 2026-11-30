package com.taha.azanquran.domain.prayer

import com.taha.azanquran.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HijriDateConverterTest {

  @Test
  fun gregorianAndHijri_roundTripIsExactAcrossYears() {
    val startJdn = HijriDateConverter.gregorianToJdn(2020, 1, 1)
    val endJdn = HijriDateConverter.gregorianToJdn(2030, 12, 31)

    for (jdn in startJdn..endJdn) {
      val greg = HijriDateConverter.jdnToGregorian(jdn)
      val hijri = HijriDateConverter.gregorianToHijri(greg.year, greg.month, greg.day)
      val backToGreg = HijriDateConverter.hijriToGregorian(hijri.year, hijri.month, hijri.day)
      assertEquals("Failed Gregorian round-trip for JDN $jdn ($greg -> $hijri)", greg, backToGreg)

      val backToHijri = HijriDateConverter.gregorianToHijri(backToGreg.year, backToGreg.month, backToGreg.day)
      assertEquals("Failed Hijri round-trip for JDN $jdn", hijri, backToHijri)
    }
  }

  @Test
  fun nov15_2026_convertsToExpectedJumadaAlThani1448() {
    val result = HijriDateConverter.convertFromGregorian(2026, 11, 15)
    assertEquals(HijriDate(year = 1448, month = 6, day = 4), result.hijri)
    assertEquals(0, result.dayOfWeekIndex) // Sunday

    val enFormatted = HijriDateConverter.formatHijriDate(result.hijri, AppLanguage.EN, includeWeekday = true)
    assertEquals("Sunday, 4 Jumada al-Thani 1448 AH", enFormatted)

    val arFormatted = HijriDateConverter.formatHijriDate(result.hijri, AppLanguage.AR, includeWeekday = false)
    assertEquals("4 جمادى الآخرة 1448 هـ", arFormatted)
  }

  @Test
  fun lunarAdjustment_shiftsConvertedDatesSymmetrically() {
    val plusOne = HijriDateConverter.gregorianToHijri(2026, 11, 15, dayAdjustment = 1)
    assertEquals(HijriDate(1448, 6, 5), plusOne)

    val minusOne = HijriDateConverter.gregorianToHijri(2026, 11, 15, dayAdjustment = -1)
    assertEquals(HijriDate(1448, 6, 3), minusOne)

    val roundTrip = HijriDateConverter.hijriToGregorian(1448, 6, 5, dayAdjustment = 1)
    assertEquals(GregorianDate(2026, 11, 15), roundTrip)
  }

  @Test
  fun hijriLeapYear_gives30DaysInDhuAlHijjah() {
    assertTrue(HijriDateConverter.isHijriLeapYear(1447))
    assertEquals(30, HijriDateConverter.daysInHijriMonth(1447, 12))

    assertFalse(HijriDateConverter.isHijriLeapYear(1448))
    assertEquals(29, HijriDateConverter.daysInHijriMonth(1448, 12))
  }
}
