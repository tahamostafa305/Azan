package com.taha.azanquran.location

import com.taha.azanquran.domain.model.AppLanguage
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class GeocodeLocaleOrderTest {

  @Test
  fun arabicAppWithUsSystem_prefersArabicFirstWithoutDuplicates() {
    val result = geocodeLocales(AppLanguage.AR, Locale.US)
    assertEquals(listOf("ar", "en"), result.map { it.language })
  }

  @Test
  fun englishAppWithArabicSystem_prefersEnglishFirstWithoutDuplicates() {
    val result = geocodeLocales(AppLanguage.EN, Locale.forLanguageTag("ar"))
    assertEquals(listOf("en", "ar"), result.map { it.language })
  }

  @Test
  fun arabicAppWithArabicSystem_deduplicatesArabicAndKeepsUsFallback() {
    val result = geocodeLocales(AppLanguage.AR, Locale.forLanguageTag("ar-EG"))
    assertEquals(listOf("ar", "en"), result.map { it.language })
  }
}
