package com.taha.azanquran.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetResponsiveSizingTest {

  @Test
  fun compact4x2_hidesPrayerGridAndRadioRow_andExpandsRing() {
    val spec = WidgetResponsiveSizing.computeSpec(widthDp = 250f, heightDp = 141f)
    assertFalse(spec.showPrayerGrid)
    assertFalse(spec.showRadioRow)
    assertTrue("Expected compact ring >= 105dp, got ${spec.ringDiameterDp}", spec.ringDiameterDp >= 105f)
  }

  @Test
  fun medium4x3_showsSinglePrayerRowWithoutRadio_withBiggerRing() {
    val s4x2 = WidgetResponsiveSizing.computeSpec(widthDp = 250f, heightDp = 141f)
    val s4x3 = WidgetResponsiveSizing.computeSpec(widthDp = 250f, heightDp = 220f)
    assertTrue(s4x3.showPrayerGrid)
    assertFalse(s4x3.showRadioRow)
    assertTrue("Expected 4x3 ring > 4x2 ring", s4x3.ringDiameterDp > s4x2.ringDiameterDp)
  }

  @Test
  fun largerSizes_scaleRingTypographyAndIconsMonotonically() {
    val s4x2 = WidgetResponsiveSizing.computeSpec(250f, 141f)
    val s4x3 = WidgetResponsiveSizing.computeSpec(250f, 220f)
    val s4x4 = WidgetResponsiveSizing.computeSpec(250f, 300f)
    val s5x5 = WidgetResponsiveSizing.computeSpec(320f, 380f)

    assertFalse(s4x2.showPrayerGrid)
    assertTrue(s4x3.showPrayerGrid)
    assertTrue(s4x4.showRadioRow)
    assertTrue(s4x4.radioPlayIconDp >= 20f)
    assertTrue(s4x4.radioNextIconDp >= 20f)
    assertTrue(s4x4.radioLeadIconDp >= 20f)

    assertTrue(s4x4.ringDiameterDp > s4x3.ringDiameterDp)
    assertTrue(s5x5.ringDiameterDp > s4x4.ringDiameterDp)

    assertTrue(s4x4.nextPrayerNameSp > s4x3.nextPrayerNameSp)
    assertTrue(s5x5.nextPrayerNameSp > s4x4.nextPrayerNameSp)
    assertTrue(s4x4.countdownSp > s4x3.countdownSp)
    assertTrue(s5x5.countdownSp > s4x4.countdownSp)

    assertTrue(s4x4.railTimeSp > s4x3.railTimeSp)
    assertTrue(s5x5.railTimeSp > s4x4.railTimeSp)

    assertTrue(s5x5.radioPlayIconDp >= s4x4.radioPlayIconDp)
    assertEquals(4, WidgetResponsiveSizing.RESPONSIVE_SIZES.size)
  }
}
