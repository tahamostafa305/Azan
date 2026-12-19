package com.taha.azanquran

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.domain.prayer.IqamaMode
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.PrayerIqamaConfig
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.notifications.CountdownPhase
import com.taha.azanquran.notifications.IqamaReminderWorker
import com.taha.azanquran.notifications.OngoingCountdownNotificationHelper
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
import java.util.Date
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V400LiveUpdateAdhanIqamaTest {

  private lateinit var app: Application
  private lateinit var context: Context
  private lateinit var notificationManager: NotificationManager

  private val makkahCity = TravelerCity(
    id = "makkah",
    name = "Makkah",
    country = "Saudi Arabia",
    latitude = 21.4225,
    longitude = 39.8262,
    timeZoneId = "Asia/Riyadh",
  )

  private val baseSettings = UserAppSettings(
    language = AppLanguage.EN,
    calculationMethod = CalculationMethod.MAKKAH,
    ongoingCountdownEnabled = true,
    activeCity = makkahCity,
  )

  private val dayAnchorMillis: Long = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
    set(2026, Calendar.NOVEMBER, 14, 10, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    context = app
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    OngoingCountdownNotificationHelper.cancelOngoingNotification(context)
    IqamaReminderWorker.clearStateForTests(context)
  }

  @After
  fun tearDown() {
    OngoingCountdownNotificationHelper.cancelOngoingNotification(context)
    IqamaReminderWorker.clearStateForTests(context)
  }

  @Test
  fun resolveActiveCountdownTarget_returnsIqamaBetweenAdhanAndIqama_whenEnabled() {
    val schedule = PrayerTimesCalculator.calculateDailySchedule(baseSettings, Date(dayAnchorMillis))
    val dhuhr = schedule.entries.first { it.prayer == PrayerName.DHUHR }
    val iqamaPrefs = IqamaPreferences().withPrayerConfig(
      PrayerName.DHUHR,
      PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 15),
    )

    // Exactly at Adhan and 5 minutes after Adhan -> IQAMA phase targeting Dhuhr + 15m
    val atAdhanTarget = OngoingCountdownNotificationHelper.resolveActiveCountdownTarget(
      context = context,
      settings = baseSettings,
      nowMillis = dhuhr.epochMillis,
      iqamaPreferences = iqamaPrefs,
    )
    assertEquals(CountdownPhase.IQAMA, atAdhanTarget.phase)
    assertEquals(PrayerName.DHUHR, atAdhanTarget.prayerEntry.prayer)
    assertEquals(dhuhr.epochMillis + 15 * 60_000L, atAdhanTarget.targetMillis)

    val duringWindowTarget = OngoingCountdownNotificationHelper.resolveActiveCountdownTarget(
      context = context,
      settings = baseSettings,
      nowMillis = dhuhr.epochMillis + 5 * 60_000L,
      iqamaPreferences = iqamaPrefs,
    )
    assertEquals(CountdownPhase.IQAMA, duringWindowTarget.phase)
    assertEquals(PrayerName.DHUHR, duringWindowTarget.prayerEntry.prayer)
    assertEquals(dhuhr.epochMillis + 15 * 60_000L, duringWindowTarget.targetMillis)

    // Also verifies loading from stored preferences when iqamaPreferences arg is null
    IqamaReminderWorker.saveStoredPrefsRaw(context, iqamaPrefs.toStorageString())
    val storedTarget = OngoingCountdownNotificationHelper.resolveActiveCountdownTarget(
      context = context,
      settings = baseSettings,
      nowMillis = dhuhr.epochMillis + 8 * 60_000L,
      iqamaPreferences = null,
    )
    assertEquals(CountdownPhase.IQAMA, storedTarget.phase)
    assertEquals(PrayerName.DHUHR, storedTarget.prayerEntry.prayer)
    assertEquals(dhuhr.epochMillis + 15 * 60_000L, storedTarget.targetMillis)
  }

  @Test
  fun resolveActiveCountdownTarget_returnsAdhan_whenIqamaDisabledOrAfterIqamaPassed() {
    val schedule = PrayerTimesCalculator.calculateDailySchedule(baseSettings, Date(dayAnchorMillis))
    val dhuhr = schedule.entries.first { it.prayer == PrayerName.DHUHR }
    val asr = schedule.entries.first { it.prayer == PrayerName.ASR }

    // 1. Iqama disabled during window -> ADHAN for Asr
    val disabledTarget = OngoingCountdownNotificationHelper.resolveActiveCountdownTarget(
      context = context,
      settings = baseSettings,
      nowMillis = dhuhr.epochMillis + 5 * 60_000L,
      iqamaPreferences = IqamaPreferences(),
    )
    assertEquals(CountdownPhase.ADHAN, disabledTarget.phase)
    assertEquals(PrayerName.ASR, disabledTarget.prayerEntry.prayer)
    assertEquals(asr.epochMillis, disabledTarget.targetMillis)

    // 2. Iqama enabled, at or after Iqama time -> transitions back to ADHAN for Asr
    val iqamaPrefs = IqamaPreferences().withPrayerConfig(
      PrayerName.DHUHR,
      PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 15),
    )
    val atIqamaTarget = OngoingCountdownNotificationHelper.resolveActiveCountdownTarget(
      context = context,
      settings = baseSettings,
      nowMillis = dhuhr.epochMillis + 15 * 60_000L,
      iqamaPreferences = iqamaPrefs,
    )
    assertEquals(CountdownPhase.ADHAN, atIqamaTarget.phase)
    assertEquals(PrayerName.ASR, atIqamaTarget.prayerEntry.prayer)
    assertEquals(asr.epochMillis, atIqamaTarget.targetMillis)

    val afterIqamaTarget = OngoingCountdownNotificationHelper.resolveActiveCountdownTarget(
      context = context,
      settings = baseSettings,
      nowMillis = dhuhr.epochMillis + 20 * 60_000L,
      iqamaPreferences = iqamaPrefs,
    )
    assertEquals(CountdownPhase.ADHAN, afterIqamaTarget.phase)
    assertEquals(PrayerName.ASR, afterIqamaTarget.prayerEntry.prayer)
    assertEquals(asr.epochMillis, afterIqamaTarget.targetMillis)
  }

  @Test
  fun formatShortCriticalCountdown_formatsAdhanAndIqamaInArabicAndEnglish() {
    assertEquals(
      "الظهر 10د",
      OngoingCountdownNotificationHelper.formatShortCriticalCountdown(
        prayerLabel = "الظهر",
        remainingMillis = 10 * 60_000L,
        language = AppLanguage.AR,
        phase = CountdownPhase.ADHAN,
      ),
    )
    assertEquals(
      "Dhuhr 10m",
      OngoingCountdownNotificationHelper.formatShortCriticalCountdown(
        prayerLabel = "Dhuhr",
        remainingMillis = 10 * 60_000L,
        language = AppLanguage.EN,
        phase = CountdownPhase.ADHAN,
      ),
    )
    assertEquals(
      "إقامة الظهر 12د",
      OngoingCountdownNotificationHelper.formatShortCriticalCountdown(
        prayerLabel = "الظهر",
        remainingMillis = 12 * 60_000L,
        language = AppLanguage.AR,
        phase = CountdownPhase.IQAMA,
      ),
    )
    assertEquals(
      "إقامة الظهر الآن",
      OngoingCountdownNotificationHelper.formatShortCriticalCountdown(
        prayerLabel = "الظهر",
        remainingMillis = 30_000L,
        language = AppLanguage.AR,
        phase = CountdownPhase.IQAMA,
      ),
    )
    assertEquals(
      "Dhuhr Iqama 12m",
      OngoingCountdownNotificationHelper.formatShortCriticalCountdown(
        prayerLabel = "Dhuhr",
        remainingMillis = 12 * 60_000L,
        language = AppLanguage.EN,
        phase = CountdownPhase.IQAMA,
      ),
    )
  }

  @Test
  fun updateOngoingNotification_postsIqamaTitleChronometerAndShortCriticalText_thenTransitionsToNextAdhan() {
    val iqamaPrefs = IqamaPreferences().withPrayerConfig(
      PrayerName.DHUHR,
      PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 15),
    )
    val arabicSettings = baseSettings.copy(
      language = AppLanguage.AR,
      iqamaPreferences = iqamaPrefs,
    )
    val schedule = PrayerTimesCalculator.calculateDailySchedule(arabicSettings, Date(dayAnchorMillis))
    val dhuhr = schedule.entries.first { it.prayer == PrayerName.DHUHR }
    val asr = schedule.entries.first { it.prayer == PrayerName.ASR }
    val expectedIqamaMillis = dhuhr.epochMillis + 15 * 60_000L
    val duringIqamaNow = dhuhr.epochMillis + 5 * 60_000L

    OngoingCountdownNotificationHelper.updateOngoingNotification(
      context = context,
      settings = arabicSettings,
      nowMillis = duringIqamaNow,
    )

    val iqamaNotification = Shadows.shadowOf(notificationManager)
      .getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID)
    assertNotNull(iqamaNotification)
    assertEquals(
      OngoingCountdownNotificationHelper.CHANNEL_ONGOING_COUNTDOWN,
      iqamaNotification.channelId,
    )
    assertTrue((iqamaNotification.flags and Notification.FLAG_ONGOING_EVENT) != 0)
    assertTrue(iqamaNotification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
    assertTrue(iqamaNotification.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
    assertEquals(expectedIqamaMillis, iqamaNotification.`when`)

    val iqamaTitle = iqamaNotification.extras.getString(Notification.EXTRA_TITLE).orEmpty()
    assertTrue("Expected Arabic Iqama title, got: $iqamaTitle", iqamaTitle.contains("إقامة الظهر"))
    assertFalse("Arabic title must not mix AM/PM: $iqamaTitle", iqamaTitle.contains("AM") || iqamaTitle.contains("PM"))
    assertTrue("Arabic title should use Arabic meridiem: $iqamaTitle", iqamaTitle.contains("م") || iqamaTitle.contains("ص"))
    assertEquals("إقامة الظهر 10د", iqamaNotification.shortCriticalText?.toString())

    // After Iqama passes, seamlessly switch back to next Adhan (Asr)
    OngoingCountdownNotificationHelper.updateOngoingNotification(
      context = context,
      settings = arabicSettings,
      nowMillis = expectedIqamaMillis + 60_000L,
    )

    val nextAdhanNotification = Shadows.shadowOf(notificationManager)
      .getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID)
    assertNotNull(nextAdhanNotification)
    assertEquals(asr.epochMillis, nextAdhanNotification.`when`)
    val nextTitle = nextAdhanNotification.extras.getString(Notification.EXTRA_TITLE).orEmpty()
    assertTrue("Expected Asr Adhan title, got: $nextTitle", nextTitle.contains("العصر"))
    assertFalse("Did not expect Iqama prefix after Iqama passed: $nextTitle", nextTitle.contains("إقامة"))
    assertTrue(
      "Expected Asr shortCriticalText, got: ${nextAdhanNotification.shortCriticalText}",
      nextAdhanNotification.shortCriticalText?.toString()?.startsWith("العصر") == true,
    )
  }
}
