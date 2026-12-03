package com.taha.azanquran.wear

import androidx.wear.watchface.complications.data.ComplicationType
import com.taha.azanquran.wear.complication.NextPrayerComplicationService
import com.taha.azanquran.wear.data.WearPrayerEntry
import com.taha.azanquran.wear.data.WearPrayerSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NextPrayerComplicationTest {

  @Test
  fun previewDataSupportsShortLongAndRangedValueAndRejectsUnsupportedTypes() {
    val shortSpec = NextPrayerComplicationService.buildPreviewSpec(
      type = ComplicationType.SHORT_TEXT,
      previewPrayer = "Asr",
      previewShortTime = "3:42",
      previewLongText = "Asr • 3:42 PM",
      contentDescription = "Displays the next prayer name and time",
    )
    assertNotNull(shortSpec)
    assertEquals(ComplicationType.SHORT_TEXT, shortSpec!!.type)
    assertEquals("3:42", shortSpec.text)
    assertEquals("Asr", shortSpec.title)
    assertNull(shortSpec.rangedValue)

    val longSpec = NextPrayerComplicationService.buildPreviewSpec(
      type = ComplicationType.LONG_TEXT,
      previewPrayer = "Asr",
      previewShortTime = "3:42",
      previewLongText = "Asr • 3:42 PM",
      contentDescription = "Displays the next prayer name and time",
    )
    assertNotNull(longSpec)
    assertEquals(ComplicationType.LONG_TEXT, longSpec!!.type)
    assertEquals("Asr • 3:42 PM", longSpec.text)
    assertNull(longSpec.rangedValue)

    val rangedSpec = NextPrayerComplicationService.buildPreviewSpec(
      type = ComplicationType.RANGED_VALUE,
      previewPrayer = "Asr",
      previewShortTime = "3:42",
      previewLongText = "Asr • 3:42 PM",
      contentDescription = "Displays the next prayer name and time",
    )
    assertNotNull(rangedSpec)
    assertEquals(ComplicationType.RANGED_VALUE, rangedSpec!!.type)
    assertEquals("3:42", rangedSpec.text)
    assertEquals("Asr", rangedSpec.title)
    assertEquals(0f, rangedSpec.rangedMin, 0.0001f)
    assertEquals(1f, rangedSpec.rangedMax, 0.0001f)
    assertNotNull(rangedSpec.rangedValue)
    assertTrue(rangedSpec.rangedValue!! in 0f..1f)

    val unsupported = NextPrayerComplicationService.buildPreviewSpec(
      type = ComplicationType.PHOTO_IMAGE,
      previewPrayer = "Asr",
      previewShortTime = "3:42",
      previewLongText = "Asr • 3:42 PM",
      contentDescription = "Displays the next prayer name and time",
    )
    assertNull(unsupported)
  }

  @Test
  fun rangedValueAndLongTextUseLiveCountdownWhenUpcomingIsInFutureAndNotRinging() {
    val base = 1_750_000_000_000L
    val hour = 3_600_000L
    val snapshot = WearPrayerSnapshot(
      cityName = "Cairo",
      nextPrayerName = "Fajr",
      nextPrayerKey = "FAJR",
      nextPrayerTime = "4:35 AM",
      nextPrayerEpochMillis = base + 4 * hour,
      dailyPrayers = listOf(
        WearPrayerEntry(key = "ISHA", label = "Isha", formattedTime = "8:35 PM", epochMillis = base),
        WearPrayerEntry(key = "FAJR", label = "Fajr", formattedTime = "4:35 AM", epochMillis = base + 4 * hour),
      ),
    )
    val nowMillis = base + 2 * hour

    val rangedSpec = NextPrayerComplicationService.buildRequestSpec(
      type = ComplicationType.RANGED_VALUE,
      snapshot = snapshot,
      nowMillis = nowMillis,
      fallbackAppName = "Taha Azan",
      azanRingingLabel = "Azan is ringing",
    )
    assertNotNull(rangedSpec)
    assertEquals("Fajr", rangedSpec!!.title)
    assertEquals(base + 4 * hour, rangedSpec.countdownTargetEpochMillis)
    assertEquals(0.5f, rangedSpec.rangedValue!!, 0.01f)
    assertEquals(0f, rangedSpec.rangedMin, 0.0001f)
    assertEquals(1f, rangedSpec.rangedMax, 0.0001f)

    val longSpec = NextPrayerComplicationService.buildRequestSpec(
      type = ComplicationType.LONG_TEXT,
      snapshot = snapshot,
      nowMillis = nowMillis,
      fallbackAppName = "Taha Azan",
      azanRingingLabel = "Azan is ringing",
    )
    assertNotNull(longSpec)
    assertEquals("Fajr • 4:35 AM", longSpec!!.title)
    assertEquals(base + 4 * hour, longSpec.countdownTargetEpochMillis)
  }

  @Test
  fun fallsBackToPlainTextWhenUnsyncedOrAzanRinging() {
    val nowMillis = 1_750_000_000_000L

    val unsyncedRanged = NextPrayerComplicationService.buildRequestSpec(
      type = ComplicationType.RANGED_VALUE,
      snapshot = WearPrayerSnapshot(),
      nowMillis = nowMillis,
      fallbackAppName = "Taha Azan",
      azanRingingLabel = "Azan is ringing",
    )
    assertNotNull(unsyncedRanged)
    assertEquals("Taha Azan", unsyncedRanged!!.title)
    assertEquals("--:--", unsyncedRanged.text)
    assertNull(unsyncedRanged.countdownTargetEpochMillis)
    assertEquals(0f, unsyncedRanged.rangedValue!!, 0.0001f)

    val ringingSnapshot = WearPrayerSnapshot(
      cityName = "Makkah",
      nextPrayerName = "Maghrib",
      nextPrayerKey = "MAGHRIB",
      nextPrayerTime = "6:45 PM",
      nextPrayerEpochMillis = nowMillis + 3_600_000L,
      azanActive = true,
      azanPrayerName = "العصر",
      azanFormattedTime = "3:30 م",
      azanUpdatedAtMillis = nowMillis - 30_000L,
    )
    val ringingRanged = NextPrayerComplicationService.buildRequestSpec(
      type = ComplicationType.RANGED_VALUE,
      snapshot = ringingSnapshot,
      nowMillis = nowMillis,
      fallbackAppName = "طه أذان",
      azanRingingLabel = "الأذان يرفع الآن",
    )
    assertNotNull(ringingRanged)
    assertEquals("العصر", ringingRanged!!.title)
    assertEquals("3:30 م", ringingRanged.text)
    assertNull(ringingRanged.countdownTargetEpochMillis)

    val ringingLong = NextPrayerComplicationService.buildRequestSpec(
      type = ComplicationType.LONG_TEXT,
      snapshot = ringingSnapshot,
      nowMillis = nowMillis,
      fallbackAppName = "طه أذان",
      azanRingingLabel = "الأذان يرفع الآن",
    )
    assertNotNull(ringingLong)
    assertEquals("الأذان يرفع الآن", ringingLong!!.title)
    assertEquals("العصر • 3:30 م", ringingLong.text)
    assertNull(ringingLong.countdownTargetEpochMillis)
  }

  @Test
  fun progressClampingStaysWithinZeroToOneBounds() {
    val base = 1_750_000_000_000L
    val hour = 3_600_000L
    val upcoming = WearPrayerEntry(
      key = "MAGHRIB",
      label = "Maghrib",
      formattedTime = "6:30 PM",
      epochMillis = base + 3 * hour,
    )
    val snapshot = WearPrayerSnapshot(
      dailyPrayers = listOf(
        WearPrayerEntry(key = "ASR", label = "Asr", formattedTime = "3:30 PM", epochMillis = base),
        upcoming,
      ),
    )

    // Null upcoming => 0f
    assertEquals(0f, NextPrayerComplicationService.computeClampedProgress(snapshot, null, base), 0.0001f)

    // Before previous prayer => clamped within [0f, 1f]
    val beforePrev = NextPrayerComplicationService.computeClampedProgress(snapshot, upcoming, base - hour)
    assertTrue("Expected progress in [0f, 1f], got $beforePrev", beforePrev in 0f..1f)

    // Midpoint => ~0.5f
    val midpoint = NextPrayerComplicationService.computeClampedProgress(snapshot, upcoming, base + (3 * hour) / 2)
    assertEquals(0.5f, midpoint, 0.01f)

    // At or past upcoming prayer => 1f
    val pastTarget = NextPrayerComplicationService.computeClampedProgress(snapshot, upcoming, base + 5 * hour)
    assertEquals(1f, pastTarget, 0.0001f)
  }
}
