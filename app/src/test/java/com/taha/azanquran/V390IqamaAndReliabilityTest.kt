package com.taha.azanquran

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.IqamaMode
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.PrayerIqamaConfig
import com.taha.azanquran.domain.prayer.fromPrimaryMosque
import com.taha.azanquran.domain.prayer.parseMosqueIqamaToConfig
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.AzanPlaybackForegroundService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V390IqamaAndReliabilityTest {

  private lateinit var app: Application
  private lateinit var context: Context

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    context = app
    AzanNotificationHelper.clearDedupStateForTests(context)
    AutoSilentDndManager.setStartAtIqamaEnabled(context, false)
  }

  @After
  fun teardown() {
    AzanNotificationHelper.clearDedupStateForTests(context)
    AutoSilentDndManager.setStartAtIqamaEnabled(context, false)
  }

  @Test
  fun buildPrayerDedupKey_producesDifferentDateKeysAcrossUtcVsCairoNearMidnight() {
    val utcTz = TimeZone.getTimeZone("UTC")
    val cairoTz = TimeZone.getTimeZone("Africa/Cairo")

    // 2026-12-19 22:30:00 UTC == 2026-12-20 00:30:00 Africa/Cairo (UTC+2)
    val nearMidnightUtcMillis = Calendar.getInstance(utcTz).apply {
      set(2026, Calendar.DECEMBER, 19, 22, 30, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val utcKey = AzanNotificationHelper.buildPrayerDedupKey(
      prayerName = PrayerName.FAJR.name,
      stage = "AT_PRAYER",
      dateMillis = nearMidnightUtcMillis,
      timeZone = utcTz,
    )
    val cairoKey = AzanNotificationHelper.buildPrayerDedupKey(
      prayerName = PrayerName.FAJR.name,
      stage = "AT_PRAYER",
      dateMillis = nearMidnightUtcMillis,
      timeZone = cairoTz,
    )

    assertNotEquals(utcKey, cairoKey)
    assertEquals("fajr_AT_PRAYER_2026-12-19", utcKey)
    assertEquals("fajr_AT_PRAYER_2026-12-20", cairoKey)
  }

  @Test
  fun parseMosqueIqamaToConfig_andFromPrimaryMosque_handleOffsetsFixedTimesAndInvalidValues() {
    val plus20m = parseMosqueIqamaToConfig("+20m")
    assertEquals(IqamaMode.AFTER_AZAN, plus20m.mode)
    assertEquals(20, plus20m.offsetMinutes)

    val plus15 = parseMosqueIqamaToConfig("+15")
    assertEquals(IqamaMode.AFTER_AZAN, plus15.mode)
    assertEquals(15, plus15.offsetMinutes)

    val plain15 = parseMosqueIqamaToConfig("15")
    assertEquals(IqamaMode.AFTER_AZAN, plain15.mode)
    assertEquals(15, plain15.offsetMinutes)

    val fixedFajr = parseMosqueIqamaToConfig("05:30")
    assertEquals(IqamaMode.FIXED_TIME, fixedFajr.mode)
    assertEquals(5, fixedFajr.fixedHour)
    assertEquals(30, fixedFajr.fixedMinute)

    val fixedDhuhr = parseMosqueIqamaToConfig("13:15")
    assertEquals(IqamaMode.FIXED_TIME, fixedDhuhr.mode)
    assertEquals(13, fixedDhuhr.fixedHour)
    assertEquals(15, fixedDhuhr.fixedMinute)

    val invalidInputs = listOf(null, "", "   ", "invalid", "25:99", "12:60", "-5", "0", "300")
    invalidInputs.forEach { raw ->
      assertEquals(
        "Expected OFF for input '$raw'",
        IqamaMode.OFF,
        parseMosqueIqamaToConfig(raw).mode,
      )
    }

    val prefs = fromPrimaryMosque(
      fajr = "+20m",
      dhuhr = "13:15",
      asr = "15",
      maghrib = "",
      isha = "not_a_time",
      notifyBefore5MinEnabled = true,
    )
    assertTrue(prefs.notifyBefore5MinEnabled)
    assertEquals(IqamaMode.AFTER_AZAN, prefs.configFor(PrayerName.FAJR).mode)
    assertEquals(20, prefs.configFor(PrayerName.FAJR).offsetMinutes)
    assertEquals(IqamaMode.FIXED_TIME, prefs.configFor(PrayerName.DHUHR).mode)
    assertEquals("13:15", prefs.configFor(PrayerName.DHUHR).formattedFixedTime())
    assertEquals(IqamaMode.AFTER_AZAN, prefs.configFor(PrayerName.ASR).mode)
    assertEquals(15, prefs.configFor(PrayerName.ASR).offsetMinutes)
    assertEquals(IqamaMode.OFF, prefs.configFor(PrayerName.MAGHRIB).mode)
    assertEquals(IqamaMode.OFF, prefs.configFor(PrayerName.ISHA).mode)

    val viaCompanion = IqamaPreferences.fromPrimaryMosque(
      fajr = "05:30",
      dhuhr = "+15",
      asr = null,
      maghrib = "+5m",
      isha = "20:00",
    )
    assertFalse(viaCompanion.notifyBefore5MinEnabled)
    assertEquals("05:30", viaCompanion.configFor(PrayerName.FAJR).formattedFixedTime())
    assertEquals(15, viaCompanion.configFor(PrayerName.DHUHR).offsetMinutes)
    assertEquals(IqamaMode.OFF, viaCompanion.configFor(PrayerName.ASR).mode)
    assertEquals(5, viaCompanion.configFor(PrayerName.MAGHRIB).offsetMinutes)
    assertEquals("20:00", viaCompanion.configFor(PrayerName.ISHA).formattedFixedTime())
  }

  @Test
  fun computeAutoSilentStartMillis_respectsStartAtIqamaFlagAndIqamaMode() {
    val utcTz = TimeZone.getTimeZone("UTC")
    val fajrAzanMillis = Calendar.getInstance(utcTz).apply {
      set(2026, Calendar.DECEMBER, 19, 5, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val afterAzanCfg = PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 20)
    assertEquals(
      fajrAzanMillis,
      AutoSilentDndManager.computeAutoSilentStartMillis(
        prayerEpochMillis = fajrAzanMillis,
        iqamaConfig = afterAzanCfg,
        startAtIqama = false,
        timeZone = utcTz,
      ),
    )
    assertEquals(
      fajrAzanMillis + 20L * 60_000L,
      AutoSilentDndManager.computeAutoSilentStartMillis(
        prayerEpochMillis = fajrAzanMillis,
        iqamaConfig = afterAzanCfg,
        startAtIqama = true,
        timeZone = utcTz,
      ),
    )

    val fixedCfg = PrayerIqamaConfig(mode = IqamaMode.FIXED_TIME, fixedHour = 5, fixedMinute = 35)
    val expectedFixedMillis = Calendar.getInstance(utcTz).apply {
      set(2026, Calendar.DECEMBER, 19, 5, 35, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    assertEquals(
      expectedFixedMillis,
      AutoSilentDndManager.computeAutoSilentStartMillis(
        prayerEpochMillis = fajrAzanMillis,
        iqamaConfig = fixedCfg,
        startAtIqama = true,
        timeZone = utcTz,
      ),
    )

    assertEquals(
      fajrAzanMillis,
      AutoSilentDndManager.computeAutoSilentStartMillis(
        prayerEpochMillis = fajrAzanMillis,
        iqamaConfig = PrayerIqamaConfig(mode = IqamaMode.OFF),
        startAtIqama = true,
        timeZone = utcTz,
      ),
    )
    assertEquals(
      fajrAzanMillis,
      AutoSilentDndManager.computeAutoSilentStartMillis(
        prayerEpochMillis = fajrAzanMillis,
        iqamaConfig = null,
        startAtIqama = true,
        timeZone = utcTz,
      ),
    )

    assertFalse(AutoSilentDndManager.isStartAtIqamaEnabled(context))
    AutoSilentDndManager.setStartAtIqamaEnabled(context, true)
    assertTrue(AutoSilentDndManager.isStartAtIqamaEnabled(context))
  }

  @Test
  fun showPrayerNotification_startsForegroundServiceForFullAdhanEvenWithNonZeroOffset() {
    AzanNotificationHelper.showPrayerNotification(
      context = context,
      prayerName = "Fajr",
      formattedTime = "05:05 AM",
      cityName = "Cairo",
      mode = AlertMode.FULL_ADHAN,
      sound = AdhanSound.ALAFASY,
      offsetMinutes = 5,
      language = AppLanguage.EN,
      volumePercent = 80,
      prayerEnum = PrayerName.FAJR,
      isTest = false,
      scheduledTriggerAtMillis = System.currentTimeMillis(),
    )

    val startedServices = generateSequence { Shadows.shadowOf(app).nextStartedService }.toList()
    val startedAzanService = startedServices.firstOrNull {
      it.component?.className == AzanPlaybackForegroundService::class.java.name
    }
    assertEquals(
      AzanPlaybackForegroundService::class.java.name,
      startedAzanService?.component?.className,
    )
    assertEquals(AzanPlaybackForegroundService.ACTION_START_AZAN, startedAzanService?.action)
  }
}
