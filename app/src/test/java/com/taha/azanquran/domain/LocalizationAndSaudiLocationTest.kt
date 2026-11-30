package com.taha.azanquran.domain

import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.prayer.OfflineCities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationAndSaudiLocationTest {

  @Test
  fun allCalculationMethodsHaveArabicLocalization() {
    val arabicCharRegex = Regex("[\\u0600-\\u06FF]")
    for (method in CalculationMethod.entries) {
      val arName = method.localizedName(AppLanguage.AR)
      val arShort = method.shortLocalizedName(AppLanguage.AR)
      assertTrue("Expected Arabic text for $method but got '$arName'", arabicCharRegex.containsMatchIn(arName))
      assertTrue("Expected Arabic short text for $method but got '$arShort'", arabicCharRegex.containsMatchIn(arShort))
      assertNotEquals("Arabic label should differ from English displayName for $method", method.displayName, arName)
    }
  }

  @Test
  fun recommendedForCountryMatchesEnglishAndArabicCountryNames() {
    assertEquals(CalculationMethod.MAKKAH, CalculationMethod.recommendedForCountry("Saudi Arabia"))
    assertEquals(CalculationMethod.MAKKAH, CalculationMethod.recommendedForCountry("المملكة العربية السعودية"))
    assertEquals(CalculationMethod.MAKKAH, CalculationMethod.recommendedForCountry("السعودية"))
    assertEquals(CalculationMethod.EGYPT, CalculationMethod.recommendedForCountry("Egypt"))
    assertEquals(CalculationMethod.EGYPT, CalculationMethod.recommendedForCountry("مصر"))
    assertEquals(CalculationMethod.GULF, CalculationMethod.recommendedForCountry("الإمارات العربية المتحدة"))
    assertEquals(CalculationMethod.GULF, CalculationMethod.recommendedForCountry("قطر"))
  }

  @Test
  fun offlineCitiesDetectsSaudiCitiesAndRiyadhTimeZone() {
    val tzCity = OfflineCities.nearestCityForTimeZone("Asia/Riyadh")
    assertNotNull(tzCity)
    assertEquals("Riyadh", tzCity?.name)
    assertEquals("Saudi Arabia", tzCity?.country)

    val jeddah = OfflineCities.nearestCity(21.4858, 39.1925)
    assertEquals("Jeddah", jeddah.name)
    assertEquals("Saudi Arabia", jeddah.country)

    val dammam = OfflineCities.nearestCity(26.4207, 50.0888)
    assertEquals("Dammam", dammam.name)
    assertEquals("Saudi Arabia", dammam.country)

    val tabuk = OfflineCities.nearestCity(28.3838, 36.5550)
    assertEquals("Tabuk", tabuk.name)
    assertEquals("Saudi Arabia", tabuk.country)
  }
}
