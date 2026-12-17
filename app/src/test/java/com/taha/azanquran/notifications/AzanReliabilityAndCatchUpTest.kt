package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.provider.Settings
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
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
class AzanReliabilityAndCatchUpTest {

  private lateinit var context: Context

  @Before
  fun setup() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    context = app
    AzanNotificationHelper.clearDedupStateForTests(context)
    MissedPrayerCatchUpHelper.clearStateForTests(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()
  }

  @After
  fun teardown() {
    AzanNotificationHelper.clearDedupStateForTests(context)
    MissedPrayerCatchUpHelper.clearStateForTests(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()
  }

  @Test
  fun detectOemGroup_recognizesAllSupportedBrands() {
    assertEquals(OemManufacturerGroup.XIAOMI, DeviceCompatibilityHelper.detectOemGroup("Xiaomi"))
    assertEquals(OemManufacturerGroup.XIAOMI, DeviceCompatibilityHelper.detectOemGroup("Redmi"))
    assertEquals(OemManufacturerGroup.XIAOMI, DeviceCompatibilityHelper.detectOemGroup("POCO"))
    assertEquals(OemManufacturerGroup.OPPO_REALME_ONEPLUS, DeviceCompatibilityHelper.detectOemGroup("Oppo"))
    assertEquals(OemManufacturerGroup.OPPO_REALME_ONEPLUS, DeviceCompatibilityHelper.detectOemGroup("realme"))
    assertEquals(OemManufacturerGroup.OPPO_REALME_ONEPLUS, DeviceCompatibilityHelper.detectOemGroup("OnePlus"))
    assertEquals(OemManufacturerGroup.VIVO, DeviceCompatibilityHelper.detectOemGroup("Vivo"))
    assertEquals(OemManufacturerGroup.VIVO, DeviceCompatibilityHelper.detectOemGroup("iQOO"))
    assertEquals(OemManufacturerGroup.SAMSUNG, DeviceCompatibilityHelper.detectOemGroup("Samsung"))
    assertEquals(OemManufacturerGroup.HUAWEI_HONOR, DeviceCompatibilityHelper.detectOemGroup("Huawei"))
    assertEquals(OemManufacturerGroup.HUAWEI_HONOR, DeviceCompatibilityHelper.detectOemGroup("Honor"))
    assertEquals(OemManufacturerGroup.GENERIC, DeviceCompatibilityHelper.detectOemGroup("Google"))
  }

  @Test
  fun oemAutostartSteps_returnsNonEmptyGuidanceForEveryGroupInArabicAndEnglish() {
    OemManufacturerGroup.entries.forEach { group ->
      val arSteps = DeviceCompatibilityHelper.oemAutostartSteps(group, isArabic = true)
      val enSteps = DeviceCompatibilityHelper.oemAutostartSteps(group, isArabic = false)
      assertTrue("Arabic steps empty for $group", arSteps.isNotEmpty())
      assertTrue("English steps empty for $group", enSteps.isNotEmpty())
      assertFalse(
        "Arabic steps should not claim guarantee for $group",
        arSteps.any { it.contains("مضمون") || it.contains("100%") },
      )
      assertFalse(
        "English steps should not claim guarantee for $group",
        enSteps.any { it.contains("guarantee", ignoreCase = true) || it.contains("100%") },
      )
    }
  }

  @Test
  fun buildNotificationSettingsCandidateIntents_containsAppNotificationSettingsAndAppInfoFallback() {
    val intents = DeviceCompatibilityHelper.buildNotificationSettingsCandidateIntents(context)
    assertTrue(intents.any { it.action == Settings.ACTION_APP_NOTIFICATION_SETTINGS })
    assertTrue(intents.any { it.action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS })
  }

  @Test
  fun catchUp_postsArabicSummaryNotificationForUnshownElapsedPrayers() {
    MissedPrayerCatchUpHelper.setFirstSeenMillisForTests(context, fixedDayMillis(0, 0))
    val settings = sampleCairoSettings(language = AppLanguage.AR)
    val schedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(fixedDayMillis(13, 0)))
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    // 25 minutes after Dhuhr: both Fajr and Dhuhr are >= 15 minutes past
    val nowMillis = dhuhrMillis + 25L * 60_000L

    val posted = MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    assertTrue("Expected catch-up notification to be posted", posted)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notifications = Shadows.shadowOf(nm).allNotifications
    assertEquals(1, notifications.size)
    val title = notifications.first().extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
    assertNotNull(title)
    assertTrue("Title should start with فاتك أذان: $title", title!!.startsWith("فاتك أذان "))
    assertTrue("Title should mention الفجر: $title", title.contains("الفجر"))
    assertTrue("Title should mention الظهر: $title", title.contains("الظهر"))
  }

  @Test
  fun catchUp_skipsPrayersAlreadyRecordedInDedupPrefs() {
    MissedPrayerCatchUpHelper.setFirstSeenMillisForTests(context, fixedDayMillis(0, 0))
    val settings = sampleCairoSettings(language = AppLanguage.AR)
    val schedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(fixedDayMillis(13, 0)))
    val fajrMillis = schedule.entries.first { it.prayer == PrayerName.FAJR }.epochMillis
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    val nowMillis = dhuhrMillis + 25L * 60_000L

    // Mark Fajr as already shown in taha_notification_dedup_prefs
    val fajrKey = AzanNotificationHelper.buildPrayerDedupKey(
      prayerName = PrayerName.FAJR.name,
      stage = PrayerAlertStage.AT_PRAYER.name,
      dateMillis = fajrMillis,
    )
    context.applicationContext
      .getSharedPreferences("taha_notification_dedup_prefs", Context.MODE_PRIVATE)
      .edit {
        putLong(fajrKey, fajrMillis)
      }

    val missed = MissedPrayerCatchUpHelper.findMissedEnabledPrayers(context, settings, nowMillis)
    assertEquals(listOf(PrayerName.DHUHR), missed)

    val posted = MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(context, settings, nowMillis)
    assertTrue(posted)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val title = Shadows.shadowOf(nm).allNotifications.first().extras
      .getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    assertFalse("Should not include already-shown Fajr: $title", title.contains("الفجر"))
    assertTrue("Should include missed Dhuhr: $title", title.contains("الظهر"))
  }

  @Test
  fun catchUp_firesAtMostOncePerDay() {
    MissedPrayerCatchUpHelper.setFirstSeenMillisForTests(context, fixedDayMillis(0, 0))
    val settings = sampleCairoSettings(language = AppLanguage.AR)
    val schedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(fixedDayMillis(13, 0)))
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    val asrMillis = schedule.entries.first { it.prayer == PrayerName.ASR }.epochMillis

    val firstPosted = MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
      context = context,
      settings = settings,
      nowMillis = dhuhrMillis + 25L * 60_000L,
    )
    val secondPostedSameDay = MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
      context = context,
      settings = settings,
      nowMillis = asrMillis + 25L * 60_000L,
    )

    assertTrue("First catch-up of the day should fire", firstPosted)
    assertFalse("Second catch-up on the same day must be suppressed", secondPostedSameDay)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals(1, Shadows.shadowOf(nm).allNotifications.size)
  }

  @Test
  fun catchUp_suppressesDuringSleepDndWindow() {
    // Sleep DND from 12:00 to 16:00 (covers 25 minutes after Dhuhr in Cairo)
    val settings = sampleCairoSettings(
      language = AppLanguage.AR,
      sleepDndEnabled = true,
      sleepStartMinutes = 12 * 60,
      sleepEndMinutes = 16 * 60,
    )
    val schedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(fixedDayMillis(13, 0)))
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    val nowMillis = dhuhrMillis + 25L * 60_000L

    val posted = MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    assertFalse("Catch-up notification must be suppressed during Sleep DND", posted)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals(0, Shadows.shadowOf(nm).allNotifications.size)
  }

  @Test
  fun catchUp_ignoresSilentOrDisabledPrayers() {
    val configs = PrayerName.entries.associateWith { prayer ->
      when (prayer) {
        PrayerName.FAJR -> PrayerReminderConfig(prayer, enabled = false, alertMode = AlertMode.FULL_ADHAN)
        PrayerName.DHUHR -> PrayerReminderConfig(prayer, enabled = true, alertMode = AlertMode.SILENT)
        else -> PrayerReminderConfig(prayer, enabled = true, alertMode = AlertMode.FULL_ADHAN)
      }
    }
    val settings = sampleCairoSettings(language = AppLanguage.EN, reminderConfigs = configs)
    val schedule = PrayerTimesCalculator.calculateDailySchedule(settings, Date(fixedDayMillis(13, 0)))
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    val nowMillis = dhuhrMillis + 25L * 60_000L

    val missed = MissedPrayerCatchUpHelper.findMissedEnabledPrayers(context, settings, nowMillis)
    assertTrue("Disabled and SILENT prayers should be ignored, got: $missed", missed.isEmpty())
    assertFalse(MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(context, settings, nowMillis))
  }

  private fun sampleCairoSettings(
    language: AppLanguage,
    sleepDndEnabled: Boolean = false,
    sleepStartMinutes: Int = 23 * 60,
    sleepEndMinutes: Int = 6 * 60,
    reminderConfigs: Map<PrayerName, PrayerReminderConfig> = PrayerName.entries.associateWith {
      PrayerReminderConfig(it, enabled = true, alertMode = AlertMode.FULL_ADHAN)
    },
  ): UserAppSettings {
    val cairo = OfflineCities.findById("cairo")
    return UserAppSettings(
      activeCity = cairo,
      language = language,
      calculationMethod = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      reminderConfigs = reminderConfigs,
      periodicReminderSleepDndEnabled = sleepDndEnabled,
      periodicReminderSleepStartMinutes = sleepStartMinutes,
      periodicReminderSleepEndMinutes = sleepEndMinutes,
      onboardingCompleted = true,
    )
  }

  private fun fixedDayMillis(hour: Int, minute: Int): Long {
    val tz = TimeZone.getTimeZone("Africa/Cairo")
    return Calendar.getInstance(tz).apply {
      set(2026, Calendar.NOVEMBER, 15, hour, minute, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
}
