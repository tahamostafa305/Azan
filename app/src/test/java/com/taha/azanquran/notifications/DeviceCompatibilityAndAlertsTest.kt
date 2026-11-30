package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeviceCompatibilityAndAlertsTest {

  private lateinit var context: Context
  private lateinit var workManager: WorkManager

  @Before
  fun setup() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    context = app
    val config = Configuration.Builder()
      .setExecutor(SynchronousExecutor())
      .build()
    WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    workManager = WorkManager.getInstance(context)
  }

  @After
  fun teardown() {
    PrayerNotificationService.cancelAll(context)
  }

  @Test
  fun detectOemGroup_identifiesMajorManufacturers() {
    assertEquals(OemManufacturerGroup.XIAOMI, DeviceCompatibilityHelper.detectOemGroup("Xiaomi"))
    assertEquals(OemManufacturerGroup.XIAOMI, DeviceCompatibilityHelper.detectOemGroup("Redmi"))
    assertEquals(OemManufacturerGroup.SAMSUNG, DeviceCompatibilityHelper.detectOemGroup("samsung"))
    assertEquals(OemManufacturerGroup.HUAWEI_HONOR, DeviceCompatibilityHelper.detectOemGroup("HUAWEI"))
    assertEquals(OemManufacturerGroup.OPPO_REALME_ONEPLUS, DeviceCompatibilityHelper.detectOemGroup("OnePlus"))
    assertEquals(OemManufacturerGroup.VIVO, DeviceCompatibilityHelper.detectOemGroup("vivo"))
    assertEquals(OemManufacturerGroup.GENERIC, DeviceCompatibilityHelper.detectOemGroup("Google"))
  }

  @Test
  fun buildBatterySettingsCandidateIntents_containsSafeFallbackChain() {
    val intents = DeviceCompatibilityHelper.buildBatterySettingsCandidateIntents(context)
    assertEquals(3, intents.size)
    assertEquals(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, intents[0].action)
    assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intents[1].action)
    assertEquals(Settings.ACTION_SETTINGS, intents[2].action)
  }

  @Test
  fun buildOemPowerSettingsCandidateIntents_includesOemComponentsBeforeSystemFallback() {
    val xiaomiIntents = DeviceCompatibilityHelper.buildOemPowerSettingsCandidateIntents(
      context,
      OemManufacturerGroup.XIAOMI,
    )
    assertTrue(xiaomiIntents.size > 3)
    assertEquals("com.miui.securitycenter", xiaomiIntents.first().component?.packageName)
    assertEquals(Settings.ACTION_SETTINGS, xiaomiIntents.last().action)

    val samsungIntents = DeviceCompatibilityHelper.buildOemPowerSettingsCandidateIntents(
      context,
      OemManufacturerGroup.SAMSUNG,
    )
    assertEquals("com.samsung.android.lool", samsungIntents.first().component?.packageName)
  }

  @Test
  fun inspectBatteryDiagnostics_detectsPowerSaveModeAndBatteryOptimizationRestriction() {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val shadowPm = Shadows.shadowOf(pm)
    shadowPm.setIsPowerSaveMode(true)
    shadowPm.setIgnoringBatteryOptimizations(context.packageName, false)

    val restricted = DeviceCompatibilityHelper.inspectBatteryDiagnostics(
      context = context,
      manufacturer = "Xiaomi",
      model = "Redmi Note 13",
    )
    assertEquals(OemManufacturerGroup.XIAOMI, restricted.oemGroup)
    assertTrue(restricted.isPowerSaveModeActive)
    assertFalse(restricted.isIgnoringBatteryOptimizations)
    assertTrue(restricted.hasBatteryRestriction)
    assertTrue(restricted.hasAnyRestriction)

    shadowPm.setIsPowerSaveMode(false)
    shadowPm.setIgnoringBatteryOptimizations(context.packageName, true)
    val optimal = DeviceCompatibilityHelper.inspectBatteryDiagnostics(
      context = context,
      manufacturer = "Xiaomi",
      model = "Redmi Note 13",
    )
    assertFalse(optimal.isPowerSaveModeActive)
    assertTrue(optimal.isIgnoringBatteryOptimizations)
  }

  @Test
  fun scheduleAllPrayers_schedulesPre15mAndIqamah15mForFardOnly() {
    val cairo = OfflineCities.findById("cairo")
    val schedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 11,
      day = 15,
      latitude = cairo.latitude,
      longitude = cairo.longitude,
      timeZoneId = cairo.timeZoneId,
      cityName = cairo.name,
      country = cairo.country,
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
    )
    val beforeFajrMillis = schedule.entries.first().epochMillis - 2 * 60 * 60 * 1000L
    val configs = PrayerName.entries.associateWith { PrayerReminderConfig(it, enabled = true) }

    PrayerNotificationService.scheduleAllPrayers(
      context = context,
      schedule = schedule,
      configs = configs,
      nowMillis = beforeFajrMillis,
      preReminder15mEnabled = true,
      iqamah15mEnabled = true,
    )

    val dhuhrPre = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniquePreWorkName(PrayerName.DHUHR)).get()
    val dhuhrIqamah = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniqueIqamahWorkName(PrayerName.DHUHR)).get()
    val sunrisePre = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniquePreWorkName(PrayerName.SUNRISE)).get()
    val sunriseIqamah = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.uniqueIqamahWorkName(PrayerName.SUNRISE)).get()

    assertEquals(1, dhuhrPre.size)
    assertEquals(WorkInfo.State.ENQUEUED, dhuhrPre.first().state)
    assertEquals(1, dhuhrIqamah.size)
    assertEquals(WorkInfo.State.ENQUEUED, dhuhrIqamah.first().state)

    assertEquals(1, sunrisePre.size)
    assertTrue("Sunrise should NOT schedule post-prayer Iqamah", sunriseIqamah.isEmpty())
  }

  @Test
  fun arabicPreReminderAndIqamahWorkers_postExpectedArabicTextAndChannels() = runBlocking {
    SettingsRepository(context).setLanguage(AppLanguage.AR)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)

    val preWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.ASR.name,
          PrayerNotificationService.KEY_PRAYER_LABEL to "Asr",
          PrayerNotificationService.KEY_FORMATTED_TIME to "14:45",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.FULL_ADHAN.key,
          PrayerNotificationService.KEY_SOUND to AdhanSound.ALAFASY.key,
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.PRE_15_MIN.name,
          PrayerNotificationService.KEY_IS_TEST to true,
        )
      )
      .build()

    assertEquals(ListenableWorker.Result.success(), preWorker.doWork())

    val iqamahWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.DHUHR.name,
          PrayerNotificationService.KEY_PRAYER_LABEL to "Dhuhr",
          PrayerNotificationService.KEY_FORMATTED_TIME to "11:45",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.FULL_ADHAN.key,
          PrayerNotificationService.KEY_SOUND to AdhanSound.ALAFASY.key,
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.IQAMAH_15_MIN.name,
          PrayerNotificationService.KEY_IS_TEST to true,
        )
      )
      .build()

    assertEquals(ListenableWorker.Result.success(), iqamahWorker.doWork())

    val notifications = shadowNm.allNotifications
    assertEquals(2, notifications.size)

    val preNotif = notifications.first { it.channelId == AzanNotificationHelper.preReminderChannelId(PrayerName.ASR) }
    val preTitle = preNotif.extras.getString(Notification.EXTRA_TITLE).orEmpty()
    assertTrue("Expected Arabic pre-prayer title, got: $preTitle", preTitle.contains("اقتربت صلاة العصر"))

    val iqamahNotif = notifications.first { it.channelId == AzanNotificationHelper.iqamahChannelId() }
    val iqamahTitle = iqamahNotif.extras.getString(Notification.EXTRA_TITLE).orEmpty()
    val iqamahBody = iqamahNotif.extras.getString(Notification.EXTRA_TEXT).orEmpty()
    assertTrue("Expected Hayya 'ala as-Salah in title/body, got: $iqamahTitle / $iqamahBody",
      iqamahTitle.contains("حي على الصلاة") && iqamahBody.contains("حي على الفلاح"))
  }

  @Test
  fun arabicAppStrings_useTahaAndDynamicPrayerPreReminder() {
    val en = stringsFor(AppLanguage.EN)
    assertEquals("Taha Azan & Quran", en.appName)
    val ar = stringsFor(AppLanguage.AR)
    assertEquals("طه أذان وقرآن", ar.appName)
    assertEquals("اقتربت صلاة الظهر", ar.preReminderTitle(PrayerName.DHUHR))
    assertEquals("اقتربت صلاة العصر", ar.preReminderTitle(PrayerName.ASR))
    assertTrue(ar.iqamahTitle(PrayerName.MAGHRIB).contains("حي على الصلاة، حي على الفلاح"))
  }
}
