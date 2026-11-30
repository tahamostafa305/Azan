package com.taha.azanquran.wear

import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WearOsSyncManagerTest {

  @Test
  fun formatRemainingDuration_formatsArabicAndEnglishAccurately() {
    val now = 1_700_000_000_000L
    assertEquals(
      "متبقي 2 س 15 د",
      WearOsSyncManager.formatRemainingDuration(now + (135L * 60_000L), nowMillis = now, isArabic = true),
    )
    assertEquals(
      "2h 15m left",
      WearOsSyncManager.formatRemainingDuration(now + (135L * 60_000L), nowMillis = now, isArabic = false),
    )
    assertEquals(
      "متبقي 1 س",
      WearOsSyncManager.formatRemainingDuration(now + (60L * 60_000L), nowMillis = now, isArabic = true),
    )
    assertEquals(
      "0m left",
      WearOsSyncManager.formatRemainingDuration(now - 5_000L, nowMillis = now, isArabic = false),
    )
  }

  @Test
  fun buildDailySchedulePayloadJson_containsAllPrayersAndFitsWearDataItemLimit() {
    val settings = UserAppSettings(language = AppLanguage.AR)
    val now = 1_735_689_600_000L // 2025-01-01T00:00:00Z
    val (schedule, nextEntry) = PrayerTimesCalculator.findNextFardPrayer(settings, now)
    val strings = stringsFor(settings.language)

    val json = WearOsSyncManager.buildDailySchedulePayloadJson(
      schedule = schedule,
      nextEntry = nextEntry,
      strings = strings,
      updatedAtMillis = now,
    )

    assertTrue("Payload must contain prayers array", json.contains("\"prayers\":["))
    assertTrue("Payload must contain next prayer object", json.contains("\"next\":{"))
    assertTrue("Payload must include Qibla bearing", json.contains("\"qiblaDeg\":"))
    for (entry in schedule.entries) {
      assertTrue("Missing prayer key ${entry.prayer.key}", json.contains("\"key\":\"${entry.prayer.key}\""))
    }
    val byteSize = json.toByteArray(Charsets.UTF_8).size
    assertTrue("Wear OS DataItem payload must stay well under 100 KB (was $byteSize bytes)", byteSize < 4_096)
  }
}
