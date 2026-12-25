package com.taha.azanquran

import com.taha.azanquran.ui.components.MushafHifzOverlayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V410MushafHifzOverlayTest {

  @Test
  fun ayahKey_formatsSurahAndAyahConsistently() {
    val state = MushafHifzOverlayState()
    assertEquals("2:255", MushafHifzOverlayState.ayahKey(2, 255))
    assertEquals("2:255", state.ayahKey(2, 255))
    assertEquals("114:6", state.ayahKey(114, 6))
  }

  @Test
  fun disabledState_neverMasksAnyAyahRegardlessOfRevealedKeys() {
    val defaultState = MushafHifzOverlayState()
    assertFalse(defaultState.enabled)
    assertTrue(defaultState.revealedAyahKeys.isEmpty())
    assertFalse(defaultState.isAyahMasked(1, 1))
    assertFalse(defaultState.isAyahMasked(2, 255))

    val disabledWithReveals = MushafHifzOverlayState(
      enabled = false,
      revealedAyahKeys = setOf("1:1"),
    )
    assertFalse(disabledWithReveals.isAyahMasked(1, 1))
    assertFalse(disabledWithReveals.isAyahMasked(1, 2))
  }

  @Test
  fun enabledState_masksUnrevealedAyahsAndRevealsListedKeys() {
    val state = MushafHifzOverlayState(
      enabled = true,
      revealedAyahKeys = setOf(MushafHifzOverlayState.ayahKey(2, 6)),
    )
    assertFalse(state.isAyahMasked(2, 6))
    assertTrue(state.isAyahMasked(2, 7))
    assertTrue(state.isAyahMasked(2, 8))
  }

  @Test
  fun toggleReveal_togglesSingleAyahWithoutMutatingOriginalOrOtherKeys() {
    val initial = MushafHifzOverlayState(enabled = true)
    assertTrue(initial.isAyahMasked(2, 6))
    assertTrue(initial.isAyahMasked(2, 7))

    val revealed = initial.toggleReveal(2, 6)
    assertTrue(initial.isAyahMasked(2, 6)) // original remains immutable
    assertFalse(revealed.isAyahMasked(2, 6))
    assertTrue(revealed.isAyahMasked(2, 7))

    val revealedTwo = revealed.toggleReveal(2, 7)
    assertFalse(revealedTwo.isAyahMasked(2, 6))
    assertFalse(revealedTwo.isAyahMasked(2, 7))

    val remaskedFirst = revealedTwo.toggleReveal(2, 6)
    assertTrue(remaskedFirst.isAyahMasked(2, 6))
    assertFalse(remaskedFirst.isAyahMasked(2, 7))
  }

  @Test
  fun revealAll_and_hideAll_updateAllTargetedKeysCleanly() {
    val initial = MushafHifzOverlayState(
      enabled = true,
      revealedAyahKeys = setOf("1:1"),
    )
    val pageKeys = listOf("2:1", "2:2", "2:3")

    val allRevealed = initial.revealAll(pageKeys)
    assertTrue(allRevealed.enabled)
    assertFalse(allRevealed.isAyahMasked(1, 1))
    assertFalse(allRevealed.isAyahMasked(2, 1))
    assertFalse(allRevealed.isAyahMasked(2, 2))
    assertFalse(allRevealed.isAyahMasked(2, 3))
    assertTrue(allRevealed.isAyahMasked(2, 4))

    val allHidden = allRevealed.hideAll()
    assertTrue(allHidden.enabled)
    assertTrue(allHidden.revealedAyahKeys.isEmpty())
    assertTrue(allHidden.isAyahMasked(1, 1))
    assertTrue(allHidden.isAyahMasked(2, 1))
    assertTrue(allHidden.isAyahMasked(2, 2))
    assertTrue(allHidden.isAyahMasked(2, 3))
  }
}
