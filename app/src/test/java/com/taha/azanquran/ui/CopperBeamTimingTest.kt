package com.taha.azanquran.ui

import com.taha.azanquran.ui.components.CardMotionMode
import com.taha.azanquran.ui.components.CopperBeamDefaults
import com.taha.azanquran.ui.components.nextCopperBeamTickDelayMillis
import com.taha.azanquran.ui.components.resolveCopperBeamState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CopperBeamTimingTest {
  private val nextAzan = 1_700_000_000_000L

  @Test
  fun beforeAzanMode_idleOutsideFifteenMinutes() {
    val state = resolveCopperBeamState(
      nowMillis = nextAzan - 20L * 60L * 1_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.BEFORE_AZAN_ONLY,
      reducedMotion = false,
    )
    assertFalse(state.isOrbitActive)
    assertTrue(state.pulseEnabled)
    assertEquals(CopperBeamDefaults.NORMAL_ORBIT_MS, state.orbitDurationMillis)
  }

  @Test
  fun beforeAzanMode_activeAt3SecondsBetween15And5Minutes() {
    val state = resolveCopperBeamState(
      nowMillis = nextAzan - 10L * 60L * 1_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.BEFORE_AZAN_ONLY,
      reducedMotion = false,
    )
    assertTrue(state.isOrbitActive)
    assertEquals(CopperBeamDefaults.NORMAL_ORBIT_MS, state.orbitDurationMillis)
  }

  @Test
  fun beforeAzanMode_acceleratesTo1_5SecondsInLast5Minutes() {
    val state = resolveCopperBeamState(
      nowMillis = nextAzan - 3L * 60L * 1_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.BEFORE_AZAN_ONLY,
      reducedMotion = false,
    )
    assertTrue(state.isOrbitActive)
    assertEquals(CopperBeamDefaults.FAST_ORBIT_MS, state.orbitDurationMillis)
  }

  @Test
  fun beforeAzanMode_returnsIdleAfterAzan() {
    val state = resolveCopperBeamState(
      nowMillis = nextAzan + 5_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.BEFORE_AZAN_ONLY,
      reducedMotion = false,
    )
    assertFalse(state.isOrbitActive)
    assertTrue(state.pulseEnabled)
  }

  @Test
  fun alwaysMode_orbitsEvenOutsideWindowAndRespectsReducedMotion() {
    val active = resolveCopperBeamState(
      nowMillis = nextAzan - 60L * 60L * 1_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.ALWAYS,
      reducedMotion = false,
    )
    assertTrue(active.isOrbitActive)

    val stopped = resolveCopperBeamState(
      nowMillis = nextAzan - 2L * 60L * 1_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.ALWAYS,
      reducedMotion = true,
    )
    assertFalse(stopped.isOrbitActive)
    assertFalse(stopped.pulseEnabled)
  }

  @Test
  fun offMode_disablesOrbitAndPulse() {
    val state = resolveCopperBeamState(
      nowMillis = nextAzan - 2L * 60L * 1_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.OFF,
      reducedMotion = false,
    )
    assertFalse(state.isOrbitActive)
    assertFalse(state.pulseEnabled)
  }

  @Test
  fun nextTickDelay_jumpsDirectlyToWindowBoundaries() {
    val outside = nextCopperBeamTickDelayMillis(
      nowMillis = nextAzan - 25L * 60L * 1_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.BEFORE_AZAN_ONLY,
    )
    assertEquals(10L * 60L * 1_000L, outside)

    val midWindow = nextCopperBeamTickDelayMillis(
      nowMillis = nextAzan - 9L * 60L * 1_000L,
      nextAzanMillis = nextAzan,
      mode = CardMotionMode.BEFORE_AZAN_ONLY,
    )
    assertEquals(4L * 60L * 1_000L, midWindow)
  }
}
