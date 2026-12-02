package com.taha.azanquran.domain.prayer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonalReminderEngineTest {

  @Test
  fun fridayProducesSurahAlKahfAndHourOfResponseReminder() {
    // 2026-12-04 is a Friday
    val friday = GregorianDate(2026, 12, 4)
    val reminders = SeasonalReminderEngine.evaluate(friday, hourOfDay = 10)
    assertTrue(reminders.any { it.category == SeasonalReminderCategory.FRIDAY_KAHF })
  }

  @Test
  fun ayyamAlBeedTriggeredOn13To15ExceptDhulHijjah13Tashreeq() {
    // 13 Ramadan 1447 -> White Day
    val ramadan13Greg = HijriDateConverter.hijriToGregorian(1447, 9, 13)
    val ramadan13Reminders = SeasonalReminderEngine.evaluate(ramadan13Greg, hourOfDay = 9)
    assertTrue(ramadan13Reminders.any { it.category == SeasonalReminderCategory.AYYAM_AL_BEED })

    // 13 Dhul-Hijjah 1447 (Tashreeq day) -> must NOT include Ayyam al-Beed
    val dhulHijjah13Greg = HijriDateConverter.hijriToGregorian(1447, 12, 13)
    val dhulHijjah13Reminders = SeasonalReminderEngine.evaluate(dhulHijjah13Greg, hourOfDay = 9)
    assertFalse(dhulHijjah13Reminders.any { it.category == SeasonalReminderCategory.AYYAM_AL_BEED })

    // 14 Dhul-Hijjah 1447 -> White Day allowed
    val dhulHijjah14Greg = HijriDateConverter.hijriToGregorian(1447, 12, 14)
    val dhulHijjah14Reminders = SeasonalReminderEngine.evaluate(dhulHijjah14Greg, hourOfDay = 9)
    assertTrue(dhulHijjah14Reminders.any { it.category == SeasonalReminderCategory.AYYAM_AL_BEED })
  }

  @Test
  fun dhulHijjahFirstTenDaysAndDayOfArafahAreDetected() {
    val dhulHijjah3Greg = HijriDateConverter.hijriToGregorian(1447, 12, 3)
    val day3Reminders = SeasonalReminderEngine.evaluate(dhulHijjah3Greg, hourOfDay = 9)
    assertTrue(day3Reminders.any { it.category == SeasonalReminderCategory.DHUL_HIJJAH })
    assertFalse(day3Reminders.any { it.category == SeasonalReminderCategory.ARAFAH })

    val arafahGreg = HijriDateConverter.hijriToGregorian(1447, 12, 9)
    val arafahReminders = SeasonalReminderEngine.evaluate(arafahGreg, hourOfDay = 9)
    assertTrue(arafahReminders.any { it.category == SeasonalReminderCategory.ARAFAH })
    assertTrue(arafahReminders.any { it.category == SeasonalReminderCategory.DHUL_HIJJAH })
  }

  @Test
  fun ashuraAndTasuaAreDetectedOn9And10Muharram() {
    val tasuaGreg = HijriDateConverter.hijriToGregorian(1448, 1, 9)
    val ashuraGreg = HijriDateConverter.hijriToGregorian(1448, 1, 10)
    val day11Greg = HijriDateConverter.hijriToGregorian(1448, 1, 11)

    assertTrue(SeasonalReminderEngine.evaluate(tasuaGreg, hourOfDay = 9).any { it.category == SeasonalReminderCategory.ASHURA })
    assertTrue(SeasonalReminderEngine.evaluate(ashuraGreg, hourOfDay = 9).any { it.category == SeasonalReminderCategory.ASHURA })
    assertFalse(SeasonalReminderEngine.evaluate(day11Greg, hourOfDay = 9).any { it.category == SeasonalReminderCategory.ASHURA })
  }

  @Test
  fun mondayAndThursdaySunnahFastingRemindersFireOnEveOrMorning() {
    // 2026-12-06 is Sunday, 2026-12-07 is Monday, 2026-12-09 is Wednesday, 2026-12-10 is Thursday
    val sunday = GregorianDate(2026, 12, 6)
    val monday = GregorianDate(2026, 12, 7)
    val wednesday = GregorianDate(2026, 12, 9)
    val thursday = GregorianDate(2026, 12, 10)

    assertTrue(SeasonalReminderEngine.evaluate(sunday, hourOfDay = 19).any { it.category == SeasonalReminderCategory.SUNNAH_FASTING })
    assertFalse(SeasonalReminderEngine.evaluate(sunday, hourOfDay = 10).any { it.category == SeasonalReminderCategory.SUNNAH_FASTING })
    assertTrue(SeasonalReminderEngine.evaluate(monday, hourOfDay = 8).any { it.category == SeasonalReminderCategory.SUNNAH_FASTING })
    assertTrue(SeasonalReminderEngine.evaluate(wednesday, hourOfDay = 18).any { it.category == SeasonalReminderCategory.SUNNAH_FASTING })
    assertTrue(SeasonalReminderEngine.evaluate(thursday, hourOfDay = 9).any { it.category == SeasonalReminderCategory.SUNNAH_FASTING })
  }
}
