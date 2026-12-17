package com.taha.azanquran.domain.prayer

import android.app.NotificationManager
import android.content.Context
import android.util.Log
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
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.HomeCardId
import com.taha.azanquran.domain.model.HomeDisplayMode
import com.taha.azanquran.domain.model.HomeLayoutConfig
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.IqamaReminderWorker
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
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IqamaAndHomeCustomizationTest {

  private lateinit var context: Context
  private val utcTz: TimeZone = TimeZone.getTimeZone("UTC")

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    val config = Configuration.Builder()
      .setMinimumLoggingLevel(Log.DEBUG)
      .setExecutor(SynchronousExecutor())
      .build()
    WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    IqamaReminderWorker.clearStateForTests(context)
  }

  @After
  fun teardown() {
    WorkManager.getInstance(context).cancelAllWork().result.get()
    IqamaReminderWorker.clearStateForTests(context)
  }

  // ---------------------------------------------------------------------------
  // HomeLayoutConfig tests
  // ---------------------------------------------------------------------------

  @Test
  fun homeLayoutConfig_serializationRoundTrip_preservesModeOrderAndHidden() {
    val customOrder = listOf(
      HomeCardId.ISLAMIC_EVENTS,
      HomeCardId.TODAY_HIJRI,
      HomeCardId.DAILY_INSPIRATION,
      HomeCardId.FASTING_TRACKER,
      HomeCardId.RAMADAN_HEADER,
      HomeCardId.NIGHT_MILESTONES,
      HomeCardId.PRIMARY_MOSQUE_IQAMAH,
      HomeCardId.MOSQUE_QUIET_MODE,
    )
    val original = HomeLayoutConfig(
      mode = HomeDisplayMode.FULL,
      cardOrder = customOrder,
      hiddenCards = setOf(HomeCardId.FASTING_TRACKER, HomeCardId.MOSQUE_QUIET_MODE),
    )

    val raw = original.toStorageString()
    val restored = HomeLayoutConfig.fromStorageString(raw)

    assertEquals(original.mode, restored.mode)
    assertEquals(original.cardOrder, restored.cardOrder)
    assertEquals(original.hiddenCards, restored.hiddenCards)
  }

  @Test
  fun homeLayoutConfig_simpleMode_returnsEmptyOptionalCards() {
    val config = HomeLayoutConfig(
      mode = HomeDisplayMode.SIMPLE,
      cardOrder = HomeCardId.entries.toList(),
      hiddenCards = emptySet(),
    )
    assertTrue(config.visibleOrderedCards().isEmpty())
  }

  @Test
  fun homeLayoutConfig_fullModeAllHidden_leavesMandatoryCardsUntouched() {
    // HomeCardId intentionally never contains Prayer Times or Hero Countdown
    val allHidden = HomeLayoutConfig(
      mode = HomeDisplayMode.FULL,
      cardOrder = HomeCardId.entries.toList(),
      hiddenCards = HomeCardId.entries.toSet(),
    )
    assertTrue(allHidden.visibleOrderedCards().isEmpty())
    assertEquals(HomeCardId.entries.size, allHidden.normalized().cardOrder.size)
    assertFalse(HomeCardId.entries.any { it.storageKey.contains("prayer_times") })
    assertFalse(HomeCardId.entries.any { it.storageKey.contains("countdown") })
  }

  @Test
  fun homeLayoutConfig_moveCard_reordersWithoutDuplicates() {
    val initial = HomeLayoutConfig()
    val moved = initial.moveCard(fromIndex = 0, toIndex = 4)

    assertEquals(HomeCardId.entries.size, moved.cardOrder.size)
    assertEquals(HomeCardId.entries.size, moved.cardOrder.toSet().size)
    assertEquals(HomeCardId.RAMADAN_HEADER, moved.cardOrder[4])
    assertEquals(HomeCardId.MOSQUE_QUIET_MODE, moved.cardOrder[0])

    // Out-of-bounds move is a safe no-op
    assertEquals(moved.cardOrder, moved.moveCard(-1, 2).cardOrder)
    assertEquals(moved.cardOrder, moved.moveCard(0, 99).cardOrder)
  }

  // ---------------------------------------------------------------------------
  // IqamaPreferences & IqamaScheduleCalculator tests
  // ---------------------------------------------------------------------------

  @Test
  fun iqamaPreferences_defaultsAreAllOffAndNotifyDisabled() {
    val defaults = IqamaPreferences()
    assertFalse(defaults.notifyBefore5MinEnabled)
    assertFalse(defaults.hasAnyEnabled())
    IqamaPreferences.FIVE_PRAYERS.forEach { prayer ->
      assertEquals(IqamaMode.OFF, defaults.configFor(prayer).mode)
    }
  }

  @Test
  fun iqamaPreferences_serializationRoundTrip_preservesAllSettings() {
    val original = IqamaPreferences(
      notifyBefore5MinEnabled = true,
    )
      .withPrayerConfig(
        PrayerName.FAJR,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 20),
      )
      .withPrayerConfig(
        PrayerName.DHUHR,
        PrayerIqamaConfig(mode = IqamaMode.FIXED_TIME, fixedHour = 13, fixedMinute = 15),
      )
      .withPrayerConfig(
        PrayerName.MAGHRIB,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 10),
      )

    val restored = IqamaPreferences.fromStorageString(original.toStorageString())
    assertTrue(restored.notifyBefore5MinEnabled)
    assertTrue(restored.hasAnyEnabled())
    assertEquals(IqamaMode.AFTER_AZAN, restored.configFor(PrayerName.FAJR).mode)
    assertEquals(20, restored.configFor(PrayerName.FAJR).offsetMinutes)
    assertEquals(IqamaMode.FIXED_TIME, restored.configFor(PrayerName.DHUHR).mode)
    assertEquals(13, restored.configFor(PrayerName.DHUHR).fixedHour)
    assertEquals(15, restored.configFor(PrayerName.DHUHR).fixedMinute)
    assertEquals(IqamaMode.OFF, restored.configFor(PrayerName.ASR).mode)
    assertEquals(IqamaMode.AFTER_AZAN, restored.configFor(PrayerName.MAGHRIB).mode)
    assertEquals(10, restored.configFor(PrayerName.MAGHRIB).offsetMinutes)
    assertEquals(IqamaMode.OFF, restored.configFor(PrayerName.ISHA).mode)
  }

  @Test
  fun iqamaScheduleCalculator_computesOffAfterAzanFixedTimeAndNextUpcoming() {
    val schedule = sampleUtcSchedule()
    val fajrEntry = schedule.entries.first { it.prayer == PrayerName.FAJR }
    val dhuhrEntry = schedule.entries.first { it.prayer == PrayerName.DHUHR }

    // OFF -> null
    assertNull(
      IqamaScheduleCalculator.computeIqamaTimeMillis(
        entry = fajrEntry,
        config = PrayerIqamaConfig(mode = IqamaMode.OFF),
        timeZone = utcTz,
      ),
    )

    // AFTER_AZAN -> exact +N minutes
    val afterAzanMillis = IqamaScheduleCalculator.computeIqamaTimeMillis(
      entry = fajrEntry,
      config = PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 25),
      timeZone = utcTz,
    )
    assertEquals(fajrEntry.epochMillis + 25L * 60_000L, afterAzanMillis)

    // FIXED_TIME -> exact HH:mm on same local date
    val fixedMillis = IqamaScheduleCalculator.computeIqamaTimeMillis(
      entry = dhuhrEntry,
      config = PrayerIqamaConfig(mode = IqamaMode.FIXED_TIME, fixedHour = 13, fixedMinute = 30),
      timeZone = utcTz,
    )
    assertEquals(utcMillis(2026, Calendar.MAY, 10, 13, 30), fixedMillis)

    // Selecting next upcoming Iqama
    val prefs = IqamaPreferences()
      .withPrayerConfig(
        PrayerName.FAJR,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 20), // 04:50
      )
      .withPrayerConfig(
        PrayerName.DHUHR,
        PrayerIqamaConfig(mode = IqamaMode.FIXED_TIME, fixedHour = 13, fixedMinute = 30), // 13:30
      )
      .withPrayerConfig(
        PrayerName.ASR,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 15), // 16:00
      )

    // At 12:00 UTC -> Fajr Iqama passed, next is Dhuhr at 13:30
    val now12 = utcMillis(2026, Calendar.MAY, 10, 12, 0)
    val upcoming = IqamaScheduleCalculator.computeUpcomingIqama(schedule, prefs, now12, utcTz)
    assertNotNull(upcoming)
    assertEquals(PrayerName.DHUHR, upcoming!!.prayerName)
    assertEquals(utcMillis(2026, Calendar.MAY, 10, 13, 30), upcoming.iqamaTimeMillis)
    assertEquals(90L * 60_000L, upcoming.remainingMillis)

    // Formatting countdown
    assertEquals("01:30:00", IqamaScheduleCalculator.formatCountdown(upcoming.remainingMillis, false))
    assertEquals("1 س 30 د 0 ث", IqamaScheduleCalculator.formatCountdown(upcoming.remainingMillis, true))
  }

  // ---------------------------------------------------------------------------
  // IqamaReminderWorker.scheduleOrCancel tests
  // ---------------------------------------------------------------------------

  @Test
  fun iqamaReminderWorker_enqueuesUniqueWorkWhenEnabled_andCancelsWhenDisabled() {
    val schedule = sampleUtcSchedule()
    val nowMillis = utcMillis(2026, Calendar.MAY, 10, 12, 0)

    val enabledPrefs = IqamaPreferences(notifyBefore5MinEnabled = true)
      .withPrayerConfig(
        PrayerName.DHUHR,
        PrayerIqamaConfig(mode = IqamaMode.FIXED_TIME, fixedHour = 13, fixedMinute = 30),
      )

    IqamaReminderWorker.scheduleOrCancel(
      context = context,
      schedule = schedule,
      prefs = enabledPrefs,
      nowMillis = nowMillis,
      timeZone = utcTz,
    )

    val workManager = WorkManager.getInstance(context)
    val enqueued = workManager.getWorkInfosForUniqueWork(IqamaReminderWorker.UNIQUE_WORK_NAME).get()
    assertEquals(1, enqueued.size)
    assertEquals(WorkInfo.State.ENQUEUED, enqueued.first().state)
    // Next trigger should be 13:25 UTC -> 85 minutes after 12:00 UTC
    val expectedDelayMillis = 85L * 60_000L
    assertEquals(expectedDelayMillis, enqueued.first().initialDelayMillis)

    // Now disable reminder -> work must be cancelled
    val disabledPrefs = enabledPrefs.copy(notifyBefore5MinEnabled = false)
    IqamaReminderWorker.scheduleOrCancel(
      context = context,
      schedule = schedule,
      prefs = disabledPrefs,
      nowMillis = nowMillis,
      timeZone = utcTz,
    )

    val afterCancel = workManager.getWorkInfosForUniqueWork(IqamaReminderWorker.UNIQUE_WORK_NAME).get()
    assertTrue(
      "Expected unique work to be cancelled or empty, got: ${afterCancel.map { it.state }}",
      afterCancel.isEmpty() || afterCancel.all { it.state == WorkInfo.State.CANCELLED },
    )
  }

  @Test
  fun iqamaReminderChannel_isIndependentLowImportanceAndSilent() {
    val channelId = IqamaReminderWorker.ensurePreIqamaChannel(context, isArabic = true)
    assertEquals(IqamaReminderWorker.CHANNEL_PRE_IQAMA_SILENT, channelId)
    assertFalse(
      "Pre-Iqama channel must be independent from Azan/Iqamah channels",
      channelId == AzanNotificationHelper.iqamahChannelId(),
    )

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channel = nm.getNotificationChannel(channelId)
    assertNotNull(channel)
    assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
    assertNull("Pre-Iqama channel must have no sound", channel.sound)
    assertFalse("Pre-Iqama channel must not vibrate", channel.shouldVibrate())
  }

  @Test
  fun iqamaReminderWorker_chainsNextSameDayReminderWithoutDuplicates() = runBlocking {
    val schedule = sampleUtcSchedule()
    val now12 = utcMillis(2026, Calendar.MAY, 10, 12, 0)
    val prefs = IqamaPreferences(notifyBefore5MinEnabled = true)
      .withPrayerConfig(
        PrayerName.DHUHR,
        PrayerIqamaConfig(mode = IqamaMode.FIXED_TIME, fixedHour = 13, fixedMinute = 30), // trigger 13:25
      )
      .withPrayerConfig(
        PrayerName.ASR,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 15), // 16:00 -> trigger 15:55
      )
      .withPrayerConfig(
        PrayerName.MAGHRIB,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 10), // 18:50 -> trigger 18:45
      )

    // Initial schedule enqueues Dhuhr only (single unique work item)
    IqamaReminderWorker.scheduleOrCancel(context, schedule, prefs, now12, utcTz)
    val workManager = WorkManager.getInstance(context)
    val initialInfos = workManager.getWorkInfosForUniqueWork(IqamaReminderWorker.UNIQUE_WORK_NAME).get()
    assertEquals(1, initialInfos.size)
    assertTrue(initialInfos.first().tags.contains(IqamaReminderWorker.prayerTag(PrayerName.DHUHR)))

    // Simulate Dhuhr worker executing at 13:25 UTC -> must chain Asr (15:55 UTC) without duplicating Dhuhr
    val dhuhrIqama = utcMillis(2026, Calendar.MAY, 10, 13, 30)
    val dhuhrTrigger = dhuhrIqama - 5L * 60_000L
    val asrIqama = utcMillis(2026, Calendar.MAY, 10, 16, 0)
    val asrTrigger = asrIqama - 5L * 60_000L
    val maghribIqama = utcMillis(2026, Calendar.MAY, 10, 18, 50)
    val maghribTrigger = maghribIqama - 5L * 60_000L

    val remainingAfterDhuhr = IqamaReminderWorker.serializeTriggers(
      listOf(
        IqamaReminderWorker.ScheduledIqamaTrigger(PrayerName.ASR, asrIqama, asrTrigger),
        IqamaReminderWorker.ScheduledIqamaTrigger(PrayerName.MAGHRIB, maghribIqama, maghribTrigger),
      ),
    )
    val dhuhrWorker = TestListenableWorkerBuilder<IqamaReminderWorker>(context)
      .setInputData(
        workDataOf(
          IqamaReminderWorker.KEY_PRAYER_NAME to PrayerName.DHUHR.name,
          IqamaReminderWorker.KEY_IQAMA_TIME_MILLIS to dhuhrIqama,
          IqamaReminderWorker.KEY_PREFS_RAW to prefs.toStorageString(),
          IqamaReminderWorker.KEY_NOW_MILLIS to dhuhrTrigger,
          IqamaReminderWorker.KEY_REMAINING_TRIGGERS to remainingAfterDhuhr,
        ),
      )
      .build()
    dhuhrWorker.doWork()

    val afterDhuhr = workManager.getWorkInfosForUniqueWork(IqamaReminderWorker.UNIQUE_WORK_NAME).get()
      .filter { it.state == WorkInfo.State.ENQUEUED }
    assertEquals(1, afterDhuhr.size)
    assertTrue(afterDhuhr.first().tags.contains(IqamaReminderWorker.prayerTag(PrayerName.ASR)))
    assertEquals(asrTrigger - dhuhrTrigger, afterDhuhr.first().initialDelayMillis)

    // Simulate Maghrib (last prayer of day) executing -> seamlessly rolls over to tomorrow's Dhuhr
    val maghribWorker = TestListenableWorkerBuilder<IqamaReminderWorker>(context)
      .setInputData(
        workDataOf(
          IqamaReminderWorker.KEY_PRAYER_NAME to PrayerName.MAGHRIB.name,
          IqamaReminderWorker.KEY_IQAMA_TIME_MILLIS to maghribIqama,
          IqamaReminderWorker.KEY_PREFS_RAW to prefs.toStorageString(),
          IqamaReminderWorker.KEY_NOW_MILLIS to maghribTrigger,
          IqamaReminderWorker.KEY_REMAINING_TRIGGERS to "",
        ),
      )
      .build()
    maghribWorker.doWork()

    val afterMaghrib = workManager.getWorkInfosForUniqueWork(IqamaReminderWorker.UNIQUE_WORK_NAME).get()
      .filter { it.state == WorkInfo.State.ENQUEUED }
    assertEquals(
      "Expected tomorrow's first enabled Iqama reminder to be enqueued after last prayer of the day",
      1,
      afterMaghrib.size,
    )
    assertTrue(afterMaghrib.first().tags.contains(IqamaReminderWorker.prayerTag(PrayerName.DHUHR)))
    assertTrue(afterMaghrib.first().initialDelayMillis > 0L)
  }

  @Test
  fun backupRepository_exportsAndRestoresHomeLayoutAndIqama_andHandlesLegacyBackupsSafely() = runBlocking {
    val settingsRepo = SettingsRepository(context)
    val backupRepo = BackupRepository(context)

    val customLayout = HomeLayoutConfig(
      mode = HomeDisplayMode.SIMPLE,
      cardOrder = HomeCardId.entries.reversed(),
      hiddenCards = setOf(HomeCardId.FASTING_TRACKER, HomeCardId.ISLAMIC_EVENTS),
    )
    val customIqama = IqamaPreferences(notifyBefore5MinEnabled = true)
      .withPrayerConfig(
        PrayerName.FAJR,
        PrayerIqamaConfig(mode = IqamaMode.AFTER_AZAN, offsetMinutes = 25),
      )
      .withPrayerConfig(
        PrayerName.DHUHR,
        PrayerIqamaConfig(mode = IqamaMode.FIXED_TIME, fixedHour = 13, fixedMinute = 20),
      )

    settingsRepo.updateHomeLayoutConfig(customLayout)
    settingsRepo.updateIqamaPreferences(customIqama)

    val exportedJson = backupRepo.exportToJsonString()
    val exportedSettings = JSONObject(exportedJson).getJSONObject("settings")
    assertTrue(exportedSettings.has("homeLayoutConfig"))
    assertTrue(exportedSettings.has("iqamaPreferences"))

    // Reset settings to defaults, then restore exported backup
    settingsRepo.updateHomeLayoutConfig(HomeLayoutConfig())
    settingsRepo.updateIqamaPreferences(IqamaPreferences())
    assertEquals(HomeDisplayMode.FULL, settingsRepo.settingsFlow.first().homeLayoutConfig.mode)
    assertFalse(settingsRepo.settingsFlow.first().iqamaPreferences.notifyBefore5MinEnabled)

    val restoreResult = backupRepo.importFromJsonString(exportedJson)
    assertTrue("Restore must succeed: ${restoreResult.exceptionOrNull()}", restoreResult.isSuccess)

    val restored = settingsRepo.settingsFlow.first()
    assertEquals(customLayout.mode, restored.homeLayoutConfig.mode)
    assertEquals(customLayout.cardOrder, restored.homeLayoutConfig.cardOrder)
    assertEquals(customLayout.hiddenCards, restored.homeLayoutConfig.hiddenCards)
    assertEquals(customIqama.notifyBefore5MinEnabled, restored.iqamaPreferences.notifyBefore5MinEnabled)
    IqamaPreferences.FIVE_PRAYERS.forEach { prayer ->
      assertEquals(customIqama.configFor(prayer), restored.iqamaPreferences.configFor(prayer))
    }

    // Legacy backup JSON without homeLayoutConfig or iqamaPreferences must restore cleanly without crashing
    val legacyJson = JSONObject(exportedJson).apply {
      getJSONObject("settings").apply {
        remove("homeLayoutConfig")
        remove("iqamaPreferences")
      }
    }.toString()
    val legacyResult = backupRepo.importFromJsonString(legacyJson)
    assertTrue("Legacy backup restore must succeed: ${legacyResult.exceptionOrNull()}", legacyResult.isSuccess)
  }

  private fun sampleUtcSchedule(): DailyPrayerSchedule {
    val entries = listOf(
      PrayerTimeEntry(PrayerName.FAJR, 4, 30, utcMillis(2026, Calendar.MAY, 10, 4, 30), "04:30"),
      PrayerTimeEntry(PrayerName.SUNRISE, 6, 0, utcMillis(2026, Calendar.MAY, 10, 6, 0), "06:00"),
      PrayerTimeEntry(PrayerName.DHUHR, 12, 15, utcMillis(2026, Calendar.MAY, 10, 12, 15), "12:15"),
      PrayerTimeEntry(PrayerName.ASR, 15, 45, utcMillis(2026, Calendar.MAY, 10, 15, 45), "15:45"),
      PrayerTimeEntry(PrayerName.MAGHRIB, 18, 40, utcMillis(2026, Calendar.MAY, 10, 18, 40), "18:40"),
      PrayerTimeEntry(PrayerName.ISHA, 20, 5, utcMillis(2026, Calendar.MAY, 10, 20, 5), "20:05"),
    )
    return DailyPrayerSchedule(
      dateKey = "2026-05-10",
      hijriDate = "23 Dhul-Qi'dah 1447",
      gregorianDate = "2026-05-10",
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

  private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
    Calendar.getInstance(utcTz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
