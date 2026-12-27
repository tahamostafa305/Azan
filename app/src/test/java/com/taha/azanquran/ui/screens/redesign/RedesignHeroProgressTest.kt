package com.taha.azanquran.ui.screens.redesign

import org.junit.Assert.assertEquals
import org.junit.Test

class RedesignHeroProgressTest {

  @Test
  fun heroProgressFraction_handlesMidpointBoundsAndInvalidSpan() {
    assertEquals(0.5f, heroProgressFraction(nowMillis = 1_500L, prevMillis = 1_000L, nextMillis = 2_000L), 0.0001f)
    assertEquals(0f, heroProgressFraction(nowMillis = 500L, prevMillis = 1_000L, nextMillis = 2_000L), 0.0001f)
    assertEquals(1f, heroProgressFraction(nowMillis = 2_500L, prevMillis = 1_000L, nextMillis = 2_000L), 0.0001f)
    assertEquals(0f, heroProgressFraction(nowMillis = 1_000L, prevMillis = 1_000L, nextMillis = 1_000L), 0.0001f)
    assertEquals(0f, heroProgressFraction(nowMillis = 1_000L, prevMillis = 2_000L, nextMillis = 1_000L), 0.0001f)
  }
}
