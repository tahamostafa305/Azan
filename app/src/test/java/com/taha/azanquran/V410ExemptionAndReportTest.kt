package com.taha.azanquran

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.tools.ZakatHawlReminderStore
import com.taha.azanquran.domain.worship.ExemptionQadaHelper
import com.taha.azanquran.ui.share.WorshipReportShareHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V410ExemptionAndReportTest {

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    app.getSharedPreferences(ExemptionQadaHelper.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
    app.getSharedPreferences(ZakatHawlReminderStore.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @After
  fun teardown() {
    app.getSharedPreferences(ExemptionQadaHelper.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
    app.getSharedPreferences(ZakatHawlReminderStore.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @Test
  fun recordRamadanQadaDateIfEligible_onlyRecordsActiveRamadanUniqueDates() {
    val (addedRamadan, setAfterFirst) = ExemptionQadaHelper.recordRamadanQadaDateIfEligible(
      dateKey = "2026-03-05",
      hijriMonth = 9,
      isExemptionActive = true,
      alreadyCountedDates = emptySet(),
    )
    assertTrue(addedRamadan)
    assertEquals(setOf("2026-03-05"), setAfterFirst)

    // Duplicate date should not be recorded again
    val (addedDuplicate, setAfterDuplicate) = ExemptionQadaHelper.recordRamadanQadaDateIfEligible(
      dateKey = "2026-03-05",
      hijriMonth = 9,
      isExemptionActive = true,
      alreadyCountedDates = setAfterFirst,
    )
    assertFalse(addedDuplicate)
    assertEquals(setOf("2026-03-05"), setAfterDuplicate)

    // Non-Ramadan month should not be recorded
    val (addedNonRamadan, _) = ExemptionQadaHelper.recordRamadanQadaDateIfEligible(
      dateKey = "2026-04-05",
      hijriMonth = 10,
      isExemptionActive = true,
      alreadyCountedDates = setAfterFirst,
    )
    assertFalse(addedNonRamadan)

    // Inactive exemption should not be recorded
    val (addedInactive, _) = ExemptionQadaHelper.recordRamadanQadaDateIfEligible(
      dateKey = "2026-03-06",
      hijriMonth = 9,
      isExemptionActive = false,
      alreadyCountedDates = setAfterFirst,
    )
    assertFalse(addedInactive)
  }

  @Test
  fun computeAutoRamadanQadaDays_countsUniqueRamadanDatesOnly() {
    val excusedDates = setOf(
      "2026-03-01",
      " 2026-03-01 ",
      "2026-03-02",
      "2026-04-01",
      "2026-05-01",
    )
    val count = ExemptionQadaHelper.computeAutoRamadanQadaDays(excusedDates) { key ->
      when {
        key.startsWith("2026-03-") -> 9
        key.startsWith("2026-04-") -> 10
        else -> 11
      }
    }
    assertEquals(2, count)
  }

  @Test
  fun exemptionQadaHelper_persistsMuteToggleAndSyncedRamadanDates() {
    assertFalse(ExemptionQadaHelper.isMuteAzanDuringExemptionEnabled(app))
    ExemptionQadaHelper.setMuteAzanDuringExemptionEnabled(app, true)
    assertTrue(ExemptionQadaHelper.isMuteAzanDuringExemptionEnabled(app))

    ExemptionQadaHelper.setMuteAzanDuringExemptionEnabled(app, false)
    assertFalse(ExemptionQadaHelper.isMuteAzanDuringExemptionEnabled(app))

    assertTrue(
      ExemptionQadaHelper.syncRamadanQadaForDate(
        context = app,
        dateKey = "2026-03-10",
        hijriMonth = 9,
        isExemptionActive = true,
      )
    )
    assertFalse(
      ExemptionQadaHelper.syncRamadanQadaForDate(
        context = app,
        dateKey = "2026-03-10",
        hijriMonth = 9,
        isExemptionActive = true,
      )
    )
    assertEquals(setOf("2026-03-10"), ExemptionQadaHelper.getCountedRamadanQadaDates(app))
  }

  @Test
  fun zakatHawlReminderStore_computesProgressAndPersistsSettings() {
    assertFalse(ZakatHawlReminderStore.isHawlReminderEnabled(app))
    assertNull(ZakatHawlReminderStore.getHawlStartEpochMillis(app))

    val startMillis = 1_700_000_000_000L
    val dayMillis = 86_400_000L

    ZakatHawlReminderStore.setHawlReminderEnabled(app, true)
    ZakatHawlReminderStore.setHawlStartEpochMillis(app, startMillis)
    assertTrue(ZakatHawlReminderStore.isHawlReminderEnabled(app))
    assertEquals(startMillis, ZakatHawlReminderStore.getHawlStartEpochMillis(app))

    val midProgress = ZakatHawlReminderStore.computeHawlProgress(
      startMillis = startMillis,
      nowMillis = startMillis + 100L * dayMillis,
    )
    assertEquals(100, midProgress.daysElapsed)
    assertEquals(254, midProgress.daysRemaining)
    assertFalse(midProgress.isDue)
    assertEquals(354, midProgress.lunarYearDays)

    val dueProgress = ZakatHawlReminderStore.computeHawlProgress(
      startMillis = startMillis,
      nowMillis = startMillis + 354L * dayMillis,
    )
    assertEquals(354, dueProgress.daysElapsed)
    assertEquals(0, dueProgress.daysRemaining)
    assertTrue(dueProgress.isDue)
    assertEquals(354, dueProgress.lunarYearDays)

    val futureStartProgress = ZakatHawlReminderStore.computeHawlProgress(
      startMillis = startMillis + 10L * dayMillis,
      nowMillis = startMillis,
    )
    assertEquals(0, futureStartProgress.daysElapsed)
    assertEquals(354, futureStartProgress.daysRemaining)
    assertFalse(futureStartProgress.isDue)
  }

  @Test
  fun worshipReportShareHelper_buildsBrandedArabicAndEnglishReportsAndBitmap() {
    val arText = WorshipReportShareHelper.buildWorshipReportText(
      periodLabel = "آخر 7 أيام",
      prayersLogged = 32,
      currentStreak = 6,
      onTimeCount = 20,
      jamaahCount = 10,
      qadaCount = 2,
      dhikrTotal = 450,
      quranPages = 14,
      isArabic = true,
    )
    assertTrue(arText.contains("طه أذان"))
    assertTrue(arText.contains("آخر 7 أيام"))
    assertTrue(arText.contains("32"))
    assertTrue(arText.contains("6"))
    assertTrue(arText.contains("20"))
    assertTrue(arText.contains("10"))
    assertTrue(arText.contains("2"))
    assertTrue(arText.contains("450"))
    assertTrue(arText.contains("14"))

    val enText = WorshipReportShareHelper.buildWorshipReportText(
      periodLabel = "Last 7 Days",
      prayersLogged = 35,
      currentStreak = 7,
      onTimeCount = 25,
      jamaahCount = 8,
      qadaCount = 2,
      dhikrTotal = 600,
      quranPages = 21,
      isArabic = false,
    )
    assertTrue(enText.contains("Taha Azan"))
    assertTrue(enText.contains("Last 7 Days"))
    assertTrue(enText.contains("35"))
    assertTrue(enText.contains("7"))
    assertTrue(enText.contains("25"))
    assertTrue(enText.contains("8"))
    assertTrue(enText.contains("2"))
    assertTrue(enText.contains("600"))
    assertTrue(enText.contains("21"))

    val bitmap = WorshipReportShareHelper.renderWorshipReportBitmap(
      periodLabel = "Last 7 Days",
      prayersLogged = 35,
      currentStreak = 7,
      onTimeCount = 25,
      jamaahCount = 8,
      qadaCount = 2,
      dhikrTotal = 600,
      quranPages = 21,
      isArabic = false,
      displayName = "Taha",
    )
    try {
      assertEquals(WorshipReportShareHelper.CARD_WIDTH_PX, bitmap.width)
      assertEquals(WorshipReportShareHelper.CARD_HEIGHT_PX, bitmap.height)
    } finally {
      bitmap.recycle()
    }
  }
}
