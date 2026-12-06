package com.taha.azanquran.domain.ramadan

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.zakat.ZakatAlFitrCalculator
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.RamadanReminderHelper
import com.taha.azanquran.ui.share.DailyImsakiyahShareHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class RamadanPackTest {

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    AutoSilentDndManager.restorePreviousRingerMode(app)
    app.getSharedPreferences(RamadanReminderHelper.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()
  }

  @After
  fun teardown() {
    RamadanReminderHelper.cancelRamadanReminders(app)
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()
  }

  @Test
  fun zakatAlFitrCalculator_computesTotal_clampsNegatives_andIncludesEidNote() {
    val result = ZakatAlFitrCalculator.calculate(peopleCount = 4, amountPerPerson = 35.5)
    assertEquals(4, result.peopleCount)
    assertEquals(35.5, result.amountPerPerson, 0.0001)
    assertEquals(142.0, result.totalAmount, 0.0001)
    assertEquals("تجب زكاة الفطر قبل صلاة العيد.", result.eidPrayerNoteAr)
    assertEquals("Zakat al-Fitr must be paid before the Eid prayer.", result.eidPrayerNoteEn)

    val clamped = ZakatAlFitrCalculator.calculate(peopleCount = -3, amountPerPerson = -50.0)
    assertEquals(0, clamped.peopleCount)
    assertEquals(0.0, clamped.amountPerPerson, 0.0001)
    assertEquals(0.0, clamped.totalAmount, 0.0001)
  }

  @Test
  fun musaharati_firesWhenEnabled_andSuppressesDuringSleepDnd() {
    val tz = TimeZone.getTimeZone("Africa/Cairo")
    val at0330 = Calendar.getInstance(tz).apply {
      set(2026, Calendar.MARCH, 10, 3, 30, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val enabledSettings = UserAppSettings(
      language = AppLanguage.AR,
      ramadanMusaharatiEnabled = true,
      ramadanMusaharatiMinutesBeforeFajr = 45,
      periodicReminderSleepDndEnabled = false,
    )
    val fired = RamadanReminderHelper.onMusaharatiFired(
      context = app,
      settings = enabledSettings,
      nowMillis = at0330,
    )
    assertTrue("Expected Musaharati notification to fire when enabled and outside Sleep DND", fired)

    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertNotNull(
      Shadows.shadowOf(nm).getNotification(RamadanReminderHelper.NOTIFICATION_ID_MUSAHARATI)
    )
    nm.cancelAll()

    // Now suppress during Sleep DND (23:00 - 06:00 covers 03:30)
    val dndSettings = enabledSettings.copy(
      periodicReminderSleepDndEnabled = true,
      periodicReminderSleepStartMinutes = 23 * 60,
      periodicReminderSleepEndMinutes = 6 * 60,
    )
    val suppressed = RamadanReminderHelper.onMusaharatiFired(
      context = app,
      settings = dndSettings,
      nowMillis = at0330,
    )
    assertFalse("Expected Musaharati to be suppressed during Sleep DND", suppressed)
    assertTrue(Shadows.shadowOf(nm).allNotifications.isEmpty())
  }

  @Test
  fun laylatAlQadr_defaultsOff_firesOncePerOddNight_andDeduplicatesRepeats() {
    val defaultSettings = UserAppSettings()
    assertFalse("Laylat al-Qadr alerts must default OFF", defaultSettings.ramadanLaylatAlQadrEnabled)

    val tz = TimeZone.getTimeZone(defaultSettings.activeCity.timeZoneId)
    val nowMillis = Calendar.getInstance(tz).apply {
      set(2026, Calendar.MARCH, 10, 18, 15, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    // Disabled by default -> must not fire
    assertFalse(
      RamadanReminderHelper.onLaylatAlQadrFired(
        context = app,
        settings = defaultSettings,
        oddNight = 21,
        nowMillis = nowMillis,
      )
    )

    val enabledSettings = defaultSettings.copy(
      language = AppLanguage.EN,
      ramadanLaylatAlQadrEnabled = true,
    )

    // Non-odd night rejected
    assertFalse(
      RamadanReminderHelper.onLaylatAlQadrFired(
        context = app,
        settings = enabledSettings,
        oddNight = 22,
        nowMillis = nowMillis,
      )
    )

    // Each odd night (21, 23, 25, 27, 29) fires exactly once and deduplicates on repeat
    for (oddNight in listOf(21, 23, 25, 27, 29)) {
      val firstFire = RamadanReminderHelper.onLaylatAlQadrFired(
        context = app,
        settings = enabledSettings,
        oddNight = oddNight,
        nowMillis = nowMillis,
      )
      assertTrue("Expected odd night $oddNight to fire on first trigger", firstFire)

      val duplicateFire = RamadanReminderHelper.onLaylatAlQadrFired(
        context = app,
        settings = enabledSettings,
        oddNight = oddNight,
        nowMillis = nowMillis,
      )
      assertFalse("Expected odd night $oddNight to deduplicate on repeat trigger", duplicateFire)
    }
  }

  @Test
  fun dailyImsakiyahShareHelper_rendersValid1080x1080Bitmap() {
    val bitmap = DailyImsakiyahShareHelper.renderDailyImsakiyahBitmap(
      cityName = "Port Said",
      hijriDateText = "15 رمضان 1448 هـ",
      gregorianDateText = "23 Feb 2027",
      imsakTime = "04:48 AM",
      fajrTime = "04:58 AM",
      iftarTime = "05:49 PM",
      isRtl = true,
    )
    try {
      assertEquals(1080, bitmap.width)
      assertEquals(1080, bitmap.height)
      assertFalse(bitmap.isRecycled)
    } finally {
      bitmap.recycle()
    }
  }
}
