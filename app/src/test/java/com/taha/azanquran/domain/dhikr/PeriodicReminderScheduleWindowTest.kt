package com.taha.azanquran.domain.dhikr

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PeriodicReminderScheduleWindowTest {

  @Test
  fun formatMinutesOfDay_formatsHoursAndMinutesCleanly() {
    assertEquals("08:00", PeriodicReminderScheduleWindow.formatMinutesOfDay(8 * 60, isArabic = false))
    assertEquals("22:00", PeriodicReminderScheduleWindow.formatMinutesOfDay(22 * 60, isArabic = true))
    assertEquals("00:05", PeriodicReminderScheduleWindow.formatMinutesOfDay(5, isArabic = false))
    assertEquals("23:59", PeriodicReminderScheduleWindow.formatMinutesOfDay(23 * 60 + 59, isArabic = true))
  }

  @Test
  fun isMinuteInRange_normalDaytimeWindow() {
    val start = 8 * 60 // 08:00
    val end = 22 * 60  // 22:00

    assertFalse(PeriodicReminderScheduleWindow.isMinuteInRange(7 * 60 + 59, start, end))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(8 * 60, start, end))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(14 * 60 + 30, start, end))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(21 * 60 + 59, start, end))
    assertFalse(PeriodicReminderScheduleWindow.isMinuteInRange(22 * 60, start, end))
    assertFalse(PeriodicReminderScheduleWindow.isMinuteInRange(0, start, end))
  }

  @Test
  fun isMinuteInRange_midnightCrossingWindow() {
    val start = 22 * 60 // 22:00
    val end = 6 * 60    // 06:00

    assertFalse(PeriodicReminderScheduleWindow.isMinuteInRange(21 * 60 + 59, start, end))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(22 * 60, start, end))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(23 * 60 + 59, start, end))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(0, start, end))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(5 * 60 + 59, start, end))
    assertFalse(PeriodicReminderScheduleWindow.isMinuteInRange(6 * 60, start, end))
    assertFalse(PeriodicReminderScheduleWindow.isMinuteInRange(12 * 60, start, end))
  }

  @Test
  fun isMinuteInRange_equalStartAndEndTreatedAs24Hours() {
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(0, 8 * 60, 8 * 60))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(15 * 60, 8 * 60, 8 * 60))
    assertTrue(PeriodicReminderScheduleWindow.isMinuteInRange(23 * 60 + 59, 0, 0))
  }

  @Test
  fun isAllowedAt_respectsSleepDndIncludingMidnightCrossing() {
    // 24h active window, sleep DND from 23:00 to 06:00
    assertFalse(
      PeriodicReminderScheduleWindow.isAllowedAt(
        minuteOfDay = 23 * 60 + 30,
        activeStartMinute = 0,
        activeEndMinute = 0,
        sleepDndEnabled = true,
        sleepStartMinute = 23 * 60,
        sleepEndMinute = 6 * 60,
      )
    )
    assertFalse(
      PeriodicReminderScheduleWindow.isAllowedAt(
        minuteOfDay = 3 * 60,
        activeStartMinute = 0,
        activeEndMinute = 0,
        sleepDndEnabled = true,
        sleepStartMinute = 23 * 60,
        sleepEndMinute = 6 * 60,
      )
    )
    assertTrue(
      PeriodicReminderScheduleWindow.isAllowedAt(
        minuteOfDay = 6 * 60,
        activeStartMinute = 0,
        activeEndMinute = 0,
        sleepDndEnabled = true,
        sleepStartMinute = 23 * 60,
        sleepEndMinute = 6 * 60,
      )
    )
    // When sleep DND is disabled, 03:00 is allowed
    assertTrue(
      PeriodicReminderScheduleWindow.isAllowedAt(
        minuteOfDay = 3 * 60,
        activeStartMinute = 0,
        activeEndMinute = 0,
        sleepDndEnabled = false,
        sleepStartMinute = 23 * 60,
        sleepEndMinute = 6 * 60,
      )
    )
  }

  @Test
  fun nextAllowedEpochMillis_returnsCandidateWhenAlreadyAllowed() {
    val tz = TimeZone.getTimeZone("UTC")
    val candidate = Calendar.getInstance(tz).apply {
      set(2026, Calendar.JUNE, 10, 14, 15, 27)
      set(Calendar.MILLISECOND, 500)
    }.timeInMillis

    val result = PeriodicReminderScheduleWindow.nextAllowedEpochMillis(
      candidateMillis = candidate,
      timeZone = tz,
      activeStartMinute = 8 * 60,
      activeEndMinute = 22 * 60,
      sleepDndEnabled = true,
      sleepStartMinute = 23 * 60,
      sleepEndMinute = 6 * 60,
    )

    assertEquals(candidate, result)
  }

  @Test
  fun nextAllowedEpochMillis_advancesAcrossMidnightToNextActiveStart() {
    val tz = TimeZone.getTimeZone("UTC")
    val candidate = Calendar.getInstance(tz).apply {
      set(2026, Calendar.JUNE, 10, 22, 30, 45)
      set(Calendar.MILLISECOND, 123)
    }.timeInMillis

    val expected = Calendar.getInstance(tz).apply {
      set(2026, Calendar.JUNE, 11, 8, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val result = PeriodicReminderScheduleWindow.nextAllowedEpochMillis(
      candidateMillis = candidate,
      timeZone = tz,
      activeStartMinute = 8 * 60,
      activeEndMinute = 22 * 60,
      sleepDndEnabled = false,
      sleepStartMinute = 23 * 60,
      sleepEndMinute = 6 * 60,
    )

    assertEquals(expected, result)
  }

  @Test
  fun nextAllowedEpochMillis_advancesAcrossMidnightPastSleepDnd() {
    val tz = TimeZone.getTimeZone("UTC")
    val candidate = Calendar.getInstance(tz).apply {
      set(2026, Calendar.JUNE, 10, 23, 15, 10)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val expected = Calendar.getInstance(tz).apply {
      set(2026, Calendar.JUNE, 11, 6, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val result = PeriodicReminderScheduleWindow.nextAllowedEpochMillis(
      candidateMillis = candidate,
      timeZone = tz,
      activeStartMinute = 0,
      activeEndMinute = 0,
      sleepDndEnabled = true,
      sleepStartMinute = 23 * 60,
      sleepEndMinute = 6 * 60,
    )

    assertEquals(expected, result)
  }

  @Test
  fun nextAllowedEpochMillis_fallsBackWhenSleepCoversEntireActiveWindow() {
    val tz = TimeZone.getTimeZone("UTC")
    val candidate = Calendar.getInstance(tz).apply {
      set(2026, Calendar.JUNE, 10, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val result = PeriodicReminderScheduleWindow.nextAllowedEpochMillis(
      candidateMillis = candidate,
      timeZone = tz,
      activeStartMinute = 8 * 60,
      activeEndMinute = 18 * 60,
      sleepDndEnabled = true,
      sleepStartMinute = 0,
      sleepEndMinute = 0, // 24h sleep DND blocks everything
    )

    assertEquals(candidate + 60L * 60_000L, result)
  }
}
