package com.taha.azanquran

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.taha.azanquran.data.local.BackupRepository
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.prayer.IqamaMode
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.IqamaScheduleCalculator
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerIqamaConfig
import com.taha.azanquran.domain.prayer.PrayerTimeDisplayFormatter
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.prayer.RamadanImsakiyahCalculator
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.IqamaReminderWorker
import com.taha.azanquran.notifications.MissedPrayerCatchUpHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V380ReliabilityAndBackupTest {

  private lateinit var app: Application
  private lateinit var context: Context
  private val utcTz: TimeZone = TimeZone.getTimeZone("UTC")

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    context = app
    val config = Configuration.Builder()
      .setMinimumLoggingLevel(Log.DEBUG)
      .setExecutor(SynchronousExecutor())
      .build()
    WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    IqamaReminderWorker.clearStateForTests(context)
    MissedPrayerCatchUpHelper.clearStateForTests(context)
    AzanNotificationHelper.clearDedupStateForTests(context)
    (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
  }

  @After
  fun teardown() {
    WorkManager.getInstance(context).cancelAllWork().result.get()
    IqamaReminderWorker.clearStateForTests(context)
    MissedPrayerCatchUpHelper.clearStateForTests(context)
    AzanNotificationHelper.clearDedupStateForTests(context)
    (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
  }

  @Test
  fun prayerTimeDisplayFormatter_replacesAmPmOnlyForArabic() {
    assertEquals("5:10 ص", PrayerTimeDisplayFormatter.format("5:10 AM", AppLanguage.AR))
    assertEquals("12:05 م", PrayerTimeDisplayFormatter.format("12:05 PM", AppLanguage.AR))
    assertEquals("17:30", PrayerTimeDisplayFormatter.format("17:30", AppLanguage.AR))

    // Urdu, English, and all other languages must remain unchanged
    assertEquals("5:10 AM", PrayerTimeDisplayFormatter.format("5:10 AM", AppLanguage.UR))
    assertEquals("12:05 PM", PrayerTimeDisplayFormatter.format("12:05 PM", AppLanguage.UR))
    assertEquals("5:10 AM", PrayerTimeDisplayFormatter.format("5:10 AM", AppLanguage.EN))
    assertEquals("12:05 PM", PrayerTimeDisplayFormatter.format("12:05 PM", AppLanguage.EN))
    assertEquals("5:10 AM", PrayerTimeDisplayFormatter.format("5:10 AM", AppLanguage.TR))
    assertEquals("12:05 PM", PrayerTimeDisplayFormatter.format("12:05 PM", AppLanguage.FR))
  }

  @Test
  fun iqamaScheduleCalculator_rollsOverToTomorrowAndRespectsManualSummerTime() {
    val today = utcScheduleForDay(2026, Calendar.MAY, 10)
    val tomorrow = utcScheduleForDay(2026, Calendar.MAY, 11)
    val prefs = IqamaPreferences()
      .withPrayerConfig(
        PrayerName.FAJR,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 20), // 04:50
      )
      .withPrayerConfig(
        PrayerName.ISHA,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 15), // 20:20
      )

    // At 21:00 UTC today's Isha Iqama has passed -> rolls over to tomorrow's Fajr Iqama
    val now21 = calendarMillis(utcTz, 2026, Calendar.MAY, 10, 21, 0)
    val upcoming = IqamaScheduleCalculator.computeUpcomingIqama(
      schedule = today,
      prefs = prefs,
      nowMillis = now21,
      timeZone = utcTz,
      tomorrowSchedule = tomorrow,
    )
    assertNotNull(upcoming)
    assertEquals(PrayerName.FAJR, upcoming!!.prayerName)
    assertEquals(calendarMillis(utcTz, 2026, Calendar.MAY, 11, 4, 50), upcoming.iqamaTimeMillis)

    // Manual Summer Time in a non-DST winter date in Africa/Cairo (UTC+2 -> UTC+3)
    val cairoTz = TimeZone.getTimeZone("Africa/Cairo")
    val winterDhuhr = PrayerTimeEntry(
      prayer = PrayerName.DHUHR,
      hour24 = 13,
      minute = 5,
      epochMillis = calendarMillis(cairoTz, 2026, Calendar.JANUARY, 15, 12, 5),
      formattedTime = "1:05 PM",
    )
    val fixedCfg = PrayerIqamaConfig(mode = IqamaMode.FIXED_TIME, fixedHour = 13, fixedMinute = 30)
    val standardMillis = IqamaScheduleCalculator.computeIqamaTimeMillis(
      entry = winterDhuhr,
      config = fixedCfg,
      timeZone = cairoTz,
      isSummerTimeActive = false,
    )
    val summerMillis = IqamaScheduleCalculator.computeIqamaTimeMillis(
      entry = winterDhuhr,
      config = fixedCfg,
      timeZone = cairoTz,
      isSummerTimeActive = true,
    )
    assertNotNull(standardMillis)
    assertNotNull(summerMillis)
    assertEquals(3_600_000L, standardMillis!! - summerMillis!!)
  }

  @Test
  fun iqamaReminderWorker_scheduleOrCancelAndDoWorkRollOverAcrossMidnight_andRescheduleOnBoot() = runBlocking {
    val today = utcScheduleForDay(2026, Calendar.MAY, 10)
    val tomorrow = utcScheduleForDay(2026, Calendar.MAY, 11)
    val prefs = IqamaPreferences(notifyBefore5MinEnabled = true)
      .withPrayerConfig(
        PrayerName.FAJR,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 20), // 04:50 -> trigger 04:45
      )
      .withPrayerConfig(
        PrayerName.ISHA,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 15), // 20:20 -> trigger 20:15
      )

    val now21 = calendarMillis(utcTz, 2026, Calendar.MAY, 10, 21, 0)
    IqamaReminderWorker.scheduleOrCancel(
      context = context,
      schedule = today,
      prefs = prefs,
      nowMillis = now21,
      timeZone = utcTz,
      tomorrowSchedule = tomorrow,
    )

    val workManager = WorkManager.getInstance(context)
    val enqueuedAfterEvening = workManager.getWorkInfosForUniqueWork(IqamaReminderWorker.UNIQUE_WORK_NAME).get()
      .filter { it.state == WorkInfo.State.ENQUEUED }
    assertEquals(1, enqueuedAfterEvening.size)
    assertTrue(enqueuedAfterEvening.first().tags.contains(IqamaReminderWorker.prayerTag(PrayerName.FAJR)))
    val expectedDelay = calendarMillis(utcTz, 2026, Calendar.MAY, 11, 4, 45) - now21
    assertEquals(expectedDelay, enqueuedAfterEvening.first().initialDelayMillis)

    // Verify doWork() after Isha with empty remainingTriggers chains tomorrow's Fajr
    val settingsRepo = SettingsRepository(context)
    settingsRepo.updateIqamaPreferences(prefs)
    val ishaIqama = calendarMillis(utcTz, 2026, Calendar.MAY, 10, 20, 20)
    val ishaTrigger = ishaIqama - 5L * 60_000L
    val ishaWorker = TestListenableWorkerBuilder<IqamaReminderWorker>(context)
      .setInputData(
        workDataOf(
          IqamaReminderWorker.KEY_PRAYER_NAME to PrayerName.ISHA.name,
          IqamaReminderWorker.KEY_IQAMA_TIME_MILLIS to ishaIqama,
          IqamaReminderWorker.KEY_PREFS_RAW to prefs.toStorageString(),
          IqamaReminderWorker.KEY_NOW_MILLIS to ishaTrigger,
          IqamaReminderWorker.KEY_REMAINING_TRIGGERS to "",
        ),
      )
      .build()
    ishaWorker.doWork()

    val afterIsha = workManager.getWorkInfosForUniqueWork(IqamaReminderWorker.UNIQUE_WORK_NAME).get()
      .filter { it.state == WorkInfo.State.ENQUEUED }
    assertEquals(1, afterIsha.size)
    assertTrue(afterIsha.first().tags.contains(IqamaReminderWorker.prayerTag(PrayerName.FAJR)))

    // Verify rescheduleFromStoredSettings works cleanly (used on boot/time change)
    workManager.cancelAllWork().result.get()
    IqamaReminderWorker.rescheduleFromStoredSettings(context)
    val afterBootReschedule = workManager.getWorkInfosForUniqueWork(IqamaReminderWorker.UNIQUE_WORK_NAME).get()
      .filter { it.state == WorkInfo.State.ENQUEUED }
    assertEquals(1, afterBootReschedule.size)
  }

  @Test
  fun ramadanImsakiyahCalculator_manualSummerTimeShiftsImsakConsistentlyWithFajr() {
    val cairoTzId = "Africa/Cairo"
    val winterSchedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 1,
      day = 15,
      latitude = 30.0444,
      longitude = 31.2357,
      timeZoneId = cairoTzId,
      cityName = "Cairo",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
      isSummerTimeActive = true,
      manualOffsets = emptyMap(),
      language = AppLanguage.EN,
    )
    val fajr = winterSchedule.entries.first { it.prayer == PrayerName.FAJR }
    val imsakMillis = RamadanImsakiyahCalculator.computeImsakEpochMillis(fajr.epochMillis, 10)
    val imsakFormatted = RamadanImsakiyahCalculator.formatClockTime(
      epochMillis = imsakMillis,
      timeZoneId = cairoTzId,
      use24Hour = true,
      isSummerTimeActive = true,
    )

    // Parse HH:mm from both and verify exact 10-minute difference (not 1h10m!)
    val fmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = utcTz }
    val fajrMin = fmt.parse(fajr.formattedTime)!!.time / 60_000L
    val imsakMin = fmt.parse(imsakFormatted)!!.time / 60_000L
    assertEquals(10L, fajrMin - imsakMin)

    val countdown = RamadanImsakiyahCalculator.computeLiveCountdown(
      schedule = winterSchedule,
      nowMillis = imsakMillis - 15 * 60_000L,
      imsakOffsetMinutes = 10,
      timeZoneId = cairoTzId,
      use24Hour = true,
      isSummerTimeActive = true,
    )
    assertNotNull(countdown)
    assertEquals(imsakFormatted, countdown!!.imsakFormatted)
    assertEquals(fajr.formattedTime, countdown.fajrFormatted)
  }

  @Test
  fun missedPrayerCatchUpHelper_skipsOnboardingIncompleteExemptionPauseAndPreInstallPrayers() {
    val cairo = OfflineCities.findById("cairo")
    val cairoTz = TimeZone.getTimeZone("Africa/Cairo")
    val allEnabledConfigs = PrayerName.entries.associateWith {
      PrayerReminderConfig(it, enabled = true, alertMode = AlertMode.FULL_ADHAN)
    }
    val baseSettings = UserAppSettings(
      activeCity = cairo,
      language = AppLanguage.EN,
      calculationMethod = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      reminderConfigs = allEnabledConfigs,
      onboardingCompleted = true,
      prayerExemptionPauseEnabled = false,
    )

    val dayNoon = calendarMillis(cairoTz, 2026, Calendar.NOVEMBER, 15, 13, 0)
    val schedule = PrayerTimesCalculator.calculateDailySchedule(baseSettings, Date(dayNoon))
    val fajrMillis = schedule.entries.first { it.prayer == PrayerName.FAJR }.epochMillis
    val dhuhrMillis = schedule.entries.first { it.prayer == PrayerName.DHUHR }.epochMillis
    val nowAfterDhuhr = dhuhrMillis + 25L * 60_000L

    // 1. Onboarding incomplete -> skipped
    assertFalse(
      MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
        context = context,
        settings = baseSettings.copy(onboardingCompleted = false),
        nowMillis = nowAfterDhuhr,
      ),
    )

    // 2. Prayer exemption pause active -> skipped
    assertFalse(
      MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
        context = context,
        settings = baseSettings.copy(prayerExemptionPauseEnabled = true),
        nowMillis = nowAfterDhuhr,
      ),
    )

    // 3. First open at nowAfterDhuhr (no prior app_first_seen_millis) -> pre-install prayers NOT flagged
    assertFalse(
      MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
        context = context,
        settings = baseSettings,
        nowMillis = nowAfterDhuhr,
      ),
    )

    // 4. Existing user whose app_first_seen_millis was between Fajr and Dhuhr -> ONLY Dhuhr flagged
    MissedPrayerCatchUpHelper.clearStateForTests(context)
    context.applicationContext
      .getSharedPreferences(MissedPrayerCatchUpHelper.PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putLong(MissedPrayerCatchUpHelper.KEY_APP_FIRST_SEEN_MILLIS, fajrMillis + 60_000L)
      }

    val posted = MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(
      context = context,
      settings = baseSettings,
      nowMillis = nowAfterDhuhr,
    )
    assertTrue("Expected Dhuhr catch-up to post after first seen time", posted)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notifications = Shadows.shadowOf(nm).allNotifications
    assertEquals(1, notifications.size)
    val title = notifications.first().extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    assertFalse("Pre-install Fajr must not be flagged: $title", title.contains("Fajr"))
    assertTrue("Post-install Dhuhr must be flagged: $title", title.contains("Dhuhr"))
  }

  @Test
  fun backupRepository_sanitizesMuezzinPackFileUris_andRoundTripsNewSettings() = runBlocking {
    val packsDir = File(context.filesDir, "muezzin_packs").apply { mkdirs() }
    val validPackFile = File(packsDir, "alafasy_test.mp3").apply { writeText("audio") }
    val missingPackFile = File(packsDir, "missing_test.mp3").apply { delete() }
    val outsideFile = File(context.filesDir, "outside_secret.mp3").apply { writeText("secret") }

    try {
      val validUri = Uri.fromFile(validPackFile).toString()
      assertEquals(validUri, BackupRepository.sanitizeCustomSoundUri(validUri, context))
      assertNull(BackupRepository.sanitizeCustomSoundUri(Uri.fromFile(missingPackFile).toString(), context))
      assertNull(BackupRepository.sanitizeCustomSoundUri(Uri.fromFile(outsideFile).toString(), context))
      assertNull(
        BackupRepository.sanitizeCustomSoundUri(
          "file://${packsDir.absolutePath.replace('\\', '/')}/../outside_secret.mp3",
          context,
        ),
      )
      assertNull(BackupRepository.sanitizeCustomSoundUri("file:///etc/passwd", context))
    } finally {
      validPackFile.delete()
      outsideFile.delete()
    }

    val settingsRepo = SettingsRepository(context)
    val backupRepo = BackupRepository(context)

    settingsRepo.setPeriodicReminderEnabled(false)
    settingsRepo.setPeriodicReminderIntervalMinutes(60)
    settingsRepo.setPeriodicReminderWindow(startMinutes = 480, endMinutes = 1260)
    settingsRepo.setPeriodicReminderSleepDnd(enabled = true, startMinutes = 1380, endMinutes = 360)
    settingsRepo.setPeriodicReminderVolumePercent(55)
    settingsRepo.setPrayerTrackerReminder(enabled = false, minutesOfDay = 1230)
    settingsRepo.setRamadanPreviewModeEnabled(true)
    settingsRepo.setRamadanMusaharati(enabled = true, minutesBeforeFajr = 45)
    settingsRepo.setRamadanLaylatAlQadrEnabled(true)

    val exportedJson = backupRepo.exportToJsonString()
    val exportedSettings = JSONObject(exportedJson).getJSONObject("settings")
    assertFalse(exportedSettings.getBoolean("periodicReminderEnabled"))
    assertEquals(60, exportedSettings.getInt("periodicReminderIntervalMinutes"))
    assertEquals(480, exportedSettings.getInt("periodicReminderStartMinute"))
    assertEquals(1260, exportedSettings.getInt("periodicReminderEndMinute"))
    assertTrue(exportedSettings.getBoolean("periodicReminderSleepDndEnabled"))
    assertEquals(55, exportedSettings.getInt("periodicReminderVolumePercent"))
    assertFalse(exportedSettings.getBoolean("prayerTrackerReminderEnabled"))
    assertEquals(1230, exportedSettings.getInt("prayerTrackerReminderMinutes"))
    assertTrue(exportedSettings.getBoolean("ramadanPreviewModeEnabled"))
    assertTrue(exportedSettings.getBoolean("ramadanMusaharatiEnabled"))
    assertTrue(exportedSettings.getBoolean("ramadanLaylatAlQadrEnabled"))

    // Reset all 11 settings before restoring
    settingsRepo.setPeriodicReminderEnabled(true)
    settingsRepo.setPeriodicReminderIntervalMinutes(15)
    settingsRepo.setPeriodicReminderWindow(startMinutes = 360, endMinutes = 1320)
    settingsRepo.setPeriodicReminderSleepDnd(enabled = false, startMinutes = 1380, endMinutes = 360)
    settingsRepo.setPeriodicReminderVolumePercent(100)
    settingsRepo.setPrayerTrackerReminder(enabled = true, minutesOfDay = 21 * 60)
    settingsRepo.setRamadanPreviewModeEnabled(false)
    settingsRepo.setRamadanMusaharati(enabled = false, minutesBeforeFajr = 45)
    settingsRepo.setRamadanLaylatAlQadrEnabled(false)

    val restoreResult = backupRepo.importFromJsonString(exportedJson)
    assertTrue("Restore must succeed: ${restoreResult.exceptionOrNull()}", restoreResult.isSuccess)

    val restored = settingsRepo.settingsFlow.first()
    assertFalse(restored.periodicReminderEnabled)
    assertEquals(60, restored.periodicReminderIntervalMinutes)
    assertEquals(480, restored.periodicReminderStartMinutes)
    assertEquals(1260, restored.periodicReminderEndMinutes)
    assertTrue(restored.periodicReminderSleepDndEnabled)
    assertEquals(55, restored.periodicReminderVolumePercent)
    assertFalse(restored.prayerTrackerReminderEnabled)
    assertEquals(1230, restored.prayerTrackerReminderMinutes)
    assertTrue(restored.ramadanPreviewModeEnabled)
    assertTrue(restored.ramadanMusaharatiEnabled)
    assertTrue(restored.ramadanLaylatAlQadrEnabled)
  }

  private fun utcScheduleForDay(year: Int, month: Int, day: Int): DailyPrayerSchedule {
    val entries = listOf(
      PrayerTimeEntry(PrayerName.FAJR, 4, 30, calendarMillis(utcTz, year, month, day, 4, 30), "04:30"),
      PrayerTimeEntry(PrayerName.SUNRISE, 6, 0, calendarMillis(utcTz, year, month, day, 6, 0), "06:00"),
      PrayerTimeEntry(PrayerName.DHUHR, 12, 15, calendarMillis(utcTz, year, month, day, 12, 15), "12:15"),
      PrayerTimeEntry(PrayerName.ASR, 15, 45, calendarMillis(utcTz, year, month, day, 15, 45), "15:45"),
      PrayerTimeEntry(PrayerName.MAGHRIB, 18, 40, calendarMillis(utcTz, year, month, day, 18, 40), "18:40"),
      PrayerTimeEntry(PrayerName.ISHA, 20, 5, calendarMillis(utcTz, year, month, day, 20, 5), "20:05"),
    )
    return DailyPrayerSchedule(
      dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day),
      hijriDate = "23 Dhul-Qi'dah 1447",
      gregorianDate = "$year-${month + 1}-$day",
      cityName = "Cairo",
      country = "Egypt",
      latitude = 30.0444,
      longitude = 31.2357,
      method = CalculationMethod.EGYPT,
      entries = entries,
      qiblaBearingDegrees = 136.0,
      distanceToMakkahKm = 1285,
    )
  }

  private fun calendarMillis(
    tz: TimeZone,
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
  ): Long = Calendar.getInstance(tz).apply {
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, month)
    set(Calendar.DAY_OF_MONTH, day)
    set(Calendar.HOUR_OF_DAY, hour)
    set(Calendar.MINUTE, minute)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}
