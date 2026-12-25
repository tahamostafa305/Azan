package com.taha.azanquran.wear

import com.taha.azanquran.wear.data.WearSyncProtocol
import com.taha.azanquran.wear.ui.WearUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V410WearSyncParityTest {

  @Test
  fun protocolPathConstants_matchPhoneContract() {
    assertEquals("/taha/next_prayer", WearSyncProtocol.PATH_NEXT_PRAYER)
    assertEquals("/taha/daily_schedule", WearSyncProtocol.PATH_DAILY_SCHEDULE)
    assertEquals("/taha/azan_alert", WearSyncProtocol.PATH_AZAN_ALERT)
    assertEquals("/taha/silence_azan", WearSyncProtocol.PATH_SILENCE_AZAN)
    assertEquals("/taha/request_sync", WearSyncProtocol.PATH_REQUEST_SYNC)
    assertEquals("/taha/mark_prayer_done", WearSyncProtocol.PATH_MARK_PRAYER_DONE)
    assertEquals("/taha/tasbeeh_sync", WearSyncProtocol.PATH_TASBEEH_SYNC)
    assertEquals("taha_wear_app", WearSyncProtocol.CAPABILITY_WATCH_APP)
    assertEquals("taha_phone_app", WearSyncProtocol.CAPABILITY_PHONE_APP)
  }

  @Test
  fun protocolKeys_matchPhoneDataMapKeys() {
    assertEquals("prayer_name", WearSyncProtocol.KEY_PRAYER_NAME)
    assertEquals("prayer_key", WearSyncProtocol.KEY_PRAYER_KEY)
    assertEquals("formatted_time", WearSyncProtocol.KEY_FORMATTED_TIME)
    assertEquals("target_epoch_millis", WearSyncProtocol.KEY_TARGET_EPOCH_MILLIS)
    assertEquals("remaining_label", WearSyncProtocol.KEY_REMAINING_LABEL)
    assertEquals("city_name", WearSyncProtocol.KEY_CITY_NAME)
    assertEquals("hijri_date", WearSyncProtocol.KEY_HIJRI_DATE)
    assertEquals("qibla_bearing_deg", WearSyncProtocol.KEY_QIBLA_BEARING)
    assertEquals("schedule_json", WearSyncProtocol.KEY_SCHEDULE_JSON)
    assertEquals("updated_at_millis", WearSyncProtocol.KEY_UPDATED_AT)
    assertEquals("azan_active", WearSyncProtocol.KEY_AZAN_ACTIVE)
  }

  @Test
  fun buildMarkPrayerDonePayload_formatsPipeDelimitedUtf8ForAllFardKeys() {
    val validFardKeys = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    val dateKey = "2026-12-25"

    for (prayerKey in validFardKeys) {
      val payload = WearSyncProtocol.buildMarkPrayerDonePayload("  $prayerKey ", " $dateKey ")
      val decoded = payload.toString(Charsets.UTF_8)
      assertEquals("$prayerKey|$dateKey", decoded)

      val parts = decoded.split("|")
      assertEquals(2, parts.size)
      assertEquals(prayerKey, parts[0])
      assertEquals(dateKey, parts[1])
      assertTrue(DATE_KEY_REGEX.matches(parts[1]))
    }
  }

  @Test
  fun markPrayerDoneFormat_rejectsInvalidKeysAndMalformedDates() {
    val validFardKeys = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    assertFalse("sunrise" in validFardKeys)
    assertFalse("" in validFardKeys)

    assertTrue(DATE_KEY_REGEX.matches("2026-12-25"))
    assertFalse(DATE_KEY_REGEX.matches("2026/12/25"))
    assertFalse(DATE_KEY_REGEX.matches("25-12-2026"))
    assertFalse(DATE_KEY_REGEX.matches(""))
  }

  @Test
  fun buildTasbeehSyncPayload_encodesPositiveDeltaBoundsAndRejectsInvalidInParserContract() {
    val validDeltas = listOf(1, 33, 99, 1_000, 10_000)
    for (delta in validDeltas) {
      val encoded = WearSyncProtocol.buildTasbeehSyncPayload(delta)
      val parsed = encoded.toString(Charsets.UTF_8).trim().toIntOrNull()?.takeIf { it in 1..10_000 }
      assertEquals(delta, parsed)
    }

    val invalidPayloads = listOf("", "0", "-1", "10001", "abc")
    for (raw in invalidPayloads) {
      val parsed = raw.toByteArray(Charsets.UTF_8).toString(Charsets.UTF_8).trim().toIntOrNull()
        ?.takeIf { it in 1..10_000 }
      assertNull("Expected null for invalid tasbeeh payload '$raw'", parsed)
    }
  }

  @Test
  fun tasbeehPhrases_allHavePositiveCycleTargets() {
    assertTrue(WearUiState.TASBEEH_PHRASES.isNotEmpty())
    for (phrase in WearUiState.TASBEEH_PHRASES) {
      assertTrue(phrase.arabic.isNotBlank())
      assertTrue(phrase.english.isNotBlank())
      assertTrue(phrase.target > 0)
    }
  }

  private companion object {
    val DATE_KEY_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")
  }
}
