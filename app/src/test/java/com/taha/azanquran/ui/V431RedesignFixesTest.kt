package com.taha.azanquran.ui

import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.ui.screens.redesign.formatGregorianArabic
import com.taha.azanquran.ui.screens.redesign.formatQiblaCoordinates
import com.taha.azanquran.ui.screens.redesign.formatTimeArabic12h
import com.taha.azanquran.ui.screens.redesign.localizeCityNameArabic
import com.taha.azanquran.ui.theme.ensureSingleSurahPrefix
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V431RedesignFixesTest {

  @Test
  fun formatTimeArabic12h_alwaysUsesArabicAmPm() {
    assertEquals("12:00 ص", formatTimeArabic12h(0, 0))
    assertEquals("11:52 ص", formatTimeArabic12h(11, 52))
    assertEquals("12:15 م", formatTimeArabic12h(12, 15))
    assertEquals("2:43 م", formatTimeArabic12h(14, 43))
  }

  @Test
  fun formatGregorianArabic_ignoresDeviceLocale() {
    assertEquals("السبت 26 ديسمبر 2026", formatGregorianArabic("2026-12-26", "fallback"))
    assertEquals("fallback", formatGregorianArabic(null, "fallback"))
  }

  @Test
  fun formatQiblaCoordinates_includesCardinalDirections() {
    assertEquals("31.2408 N, 32.2985 E", formatQiblaCoordinates(31.2408, 32.2985))
    assertEquals("33.8688 S, 151.2093 E", formatQiblaCoordinates(-33.8688, 151.2093))
  }

  @Test
  fun localizeCityNameArabic_translatesKnownEnglishNames() {
    assertEquals("بورسعيد", localizeCityNameArabic("Port Said"))
    assertEquals("بورسعيد", localizeCityNameArabic("El Sharp"))
    assertEquals("القاهرة", localizeCityNameArabic("Cairo"))
  }

  @Test
  fun ensureSingleSurahPrefix_avoidsDuplicateWord() {
    assertEquals("سورة البقرة", ensureSingleSurahPrefix("البقرة"))
    assertEquals("سورة البقرة", ensureSingleSurahPrefix("سورة البقرة"))
    assertEquals("سُورَةُ البَقَرَةِ", ensureSingleSurahPrefix("سُورَةُ البَقَرَةِ"))
  }

  @Test
  fun bundledQuranStore_returnsExactMadinaStartPages() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    assertEquals(1, BundledQuranStore.getStartingPageForSurah(1, context))
    assertEquals(2, BundledQuranStore.getStartingPageForSurah(2, context))
    assertEquals(50, BundledQuranStore.getStartingPageForSurah(3, context))
    assertEquals(77, BundledQuranStore.getStartingPageForSurah(4, context))
    assertEquals(106, BundledQuranStore.getStartingPageForSurah(5, context))
    assertEquals(128, BundledQuranStore.getStartingPageForSurah(6, context))
    assertEquals(151, BundledQuranStore.getStartingPageForSurah(7, context))
    assertEquals(177, BundledQuranStore.getStartingPageForSurah(8, context))
  }
}
