package com.taha.azanquran.location

import com.taha.azanquran.domain.model.AppLanguage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CityRelocalizationTest {

  @Test
  fun needsCityRelocalization_matchesExpectedRules() {
    assertTrue(needsCityRelocalization("Al Zehour", AppLanguage.AR))
    assertFalse(needsCityRelocalization("الزهور", AppLanguage.AR))
    assertTrue(needsCityRelocalization("القاهرة", AppLanguage.EN))
    assertFalse(needsCityRelocalization("Cairo", AppLanguage.EN))
  }
}
