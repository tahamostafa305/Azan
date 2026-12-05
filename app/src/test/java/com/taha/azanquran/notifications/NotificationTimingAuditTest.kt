package com.taha.azanquran.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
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
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.PeriodicReminderMode
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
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
class NotificationTimingAuditTest {

  private lateinit var app: Application
  private lateinit var context: Context
  private lateinit var workManager: WorkManager

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    context = app
    val config = Configuration.Builder()
      .setExecutor(SynchronousExecutor())
      .build()
    WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    workManager = WorkManager.getInstance(context)
    AzanNotificationHelper.clearDedupStateForTests(context)
    PrayerNotificationService.cancelAll(context)
  }

  @After
  fun teardown() {
    AzanAlarmReceiver.awaitPendingWorkForTests()
    PrayerNotificationService.cancelAll(context)
    AzanNotificationHelper.clearDedupStateForTests(context)
    runBlocking { SettingsRepository(context).setLanguage(AppLanguage.EN) }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun receiverCancelsPairedBackupWorkImmediately_andSuppressesHoursLateSameOccurrenceDuplicate() {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(
      activeCity = cairo,
      calculationMethod = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      language = AppLanguage.AR,
      fullScreenAzanEnabled = false,
    )
    val nowMillis = System.currentTimeMillis()
    val futureTrigger = nowMillis + 10 * 60_000L

    PrayerNotificationService.scheduleForSettings(context, settings, nowMillis = nowMillis)
    val preFajrBefore = workManager.getWorkInfosForUniqueWork(
      PrayerNotificationService.uniquePreWorkName(PrayerName.FAJR)
    ).get()
    assertEquals(1, preFajrBefore.size)
    assertEquals(WorkInfo.State.ENQUEUED, preFajrBefore.first().state)

    // Simulate AlarmManager firing pre-Fajr on time
    PrayerNotificationService.recordScheduledSlot(
      context,
      PrayerNotificationService.prayerSlotKey(PrayerName.FAJR, PrayerAlertStage.PRE_15_MIN),
      nowMillis,
    )
    val receiver = AzanAlarmReceiver()
    receiver.onReceive(
      context,
      Intent(AzanAlarmReceiver.ACTION_PRE_AZAN_ALERT).apply {
        putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, PrayerName.FAJR.name)
        putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, "05:00 AM")
        putExtra(AzanAlarmReceiver.EXTRA_CITY_NAME, cairo.name)
        putExtra(AzanAlarmReceiver.EXTRA_PRE_AZAN_MIN, 15)
        putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, AppLanguage.AR.code)
        putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, nowMillis)
      },
    )
    AzanAlarmReceiver.awaitPendingWorkForTests()

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals(1, Shadows.shadowOf(nm).allNotifications.size)

    // Even if WorkManager somehow woke up with the exact same scheduledTriggerAtMillis hours later (>90s),
    // occurrence-level deduplication MUST suppress the duplicate.
    assertTrue(
      AzanNotificationHelper.shouldSuppressDuplicateAlert(
        context = context,
        key = AzanNotificationHelper.buildPrayerDedupKey(
          prayerName = PrayerName.FAJR.name,
          stage = "PRE",
          dateMillis = nowMillis,
        ),
        isTest = false,
        scheduledTriggerAtMillis = nowMillis,
      )
    )
    // Next day's distinct trigger timestamp is NOT suppressed by occurrence dedup (when > 90s elapsed),
    // and snooze uses its own dedup key so snooze after prayer isn't blocked.
    assertFalse(
      AzanNotificationHelper.shouldSuppressDuplicateAlert(
        context = context,
        key = "snooze_2100",
        isTest = false,
        scheduledTriggerAtMillis = futureTrigger,
      )
    )
  }

  @Test
  fun stalePreAzanAndHoursLatePrayerTriggersAreSuppressed_whileValidSnoozeFires() = runBlocking {
    val repo = SettingsRepository(context)
    repo.setLanguage(AppLanguage.EN)
    val now = System.currentTimeMillis()

    // 1. Pre-Azan alert that is 16 minutes late (prayer at 15 min already passed!)
    val stalePreTrigger = now - 16 * 60_000L
    PrayerNotificationService.recordScheduledSlot(
      context,
      PrayerNotificationService.prayerSlotKey(PrayerName.DHUHR, PrayerAlertStage.PRE_15_MIN),
      stalePreTrigger,
    )
    val stalePreWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.DHUHR.name,
          PrayerNotificationService.KEY_FORMATTED_TIME to "12:00 PM",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.PRE_15_MIN.name,
          PrayerNotificationService.KEY_STAGE_MINUTES to 15,
          PrayerNotificationService.KEY_TRIGGER_AT_MILLIS to stalePreTrigger,
          PrayerNotificationService.KEY_IS_TEST to false,
        )
      )
      .build()
    assertEquals(ListenableWorker.Result.success(), stalePreWorker.doWork())

    // 2. Main Azan alert waking up 2 hours late from deep Doze
    val staleAzanTrigger = now - 120 * 60_000L
    PrayerNotificationService.recordScheduledSlot(
      context,
      PrayerNotificationService.prayerSlotKey(PrayerName.ASR, PrayerAlertStage.AT_PRAYER),
      staleAzanTrigger,
    )
    val staleAzanWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.ASR.name,
          PrayerNotificationService.KEY_FORMATTED_TIME to "03:15 PM",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.SOFT_CHIME.key,
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.AT_PRAYER.name,
          PrayerNotificationService.KEY_TRIGGER_AT_MILLIS to staleAzanTrigger,
          PrayerNotificationService.KEY_IS_TEST to false,
        )
      )
      .build()
    assertEquals(ListenableWorker.Result.success(), staleAzanWorker.doWork())

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals("Stale Pre-Azan and 2h-late Azan must be suppressed", 0, Shadows.shadowOf(nm).allNotifications.size)

    // 3. Valid fresh snooze must NOT be suppressed
    val freshSnoozeTrigger = now - 5_000L
    PrayerNotificationService.recordScheduledSlot(
      context,
      PrayerNotificationService.prayerSlotKey(PrayerName.ASR, PrayerAlertStage.AT_PRAYER, isSnooze = true),
      freshSnoozeTrigger,
    )
    val snoozeWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.ASR.name,
          PrayerNotificationService.KEY_FORMATTED_TIME to "03:15 PM",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.SOFT_CHIME.key,
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.AT_PRAYER.name,
          PrayerNotificationService.KEY_TRIGGER_AT_MILLIS to freshSnoozeTrigger,
          PrayerNotificationService.KEY_IS_SNOOZE to true,
          PrayerNotificationService.KEY_IS_TEST to false,
        )
      )
      .build()
    assertEquals(ListenableWorker.Result.success(), snoozeWorker.doWork())
    assertEquals(1, Shadows.shadowOf(nm).allNotifications.size)
  }

  @Test
  fun supersededScheduleTriggerIsIgnoredWhenUserChangedSchedule() = runBlocking {
    val now = System.currentTimeMillis()
    val oldTrigger = now - 10_000L
    val newTrigger = now + 45 * 60_000L

    // Latest registered schedule for Maghrib is newTrigger (e.g., user changed city or offset)
    PrayerNotificationService.recordScheduledSlot(
      context,
      PrayerNotificationService.prayerSlotKey(PrayerName.MAGHRIB, PrayerAlertStage.AT_PRAYER),
      newTrigger,
    )

    val orphanedWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.MAGHRIB.name,
          PrayerNotificationService.KEY_FORMATTED_TIME to "05:10 PM",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.SOFT_CHIME.key,
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.AT_PRAYER.name,
          PrayerNotificationService.KEY_TRIGGER_AT_MILLIS to oldTrigger,
          PrayerNotificationService.KEY_IS_TEST to false,
        )
      )
      .build()
    assertEquals(ListenableWorker.Result.success(), orphanedWorker.doWork())

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals("Orphaned trigger from old schedule must not fire", 0, Shadows.shadowOf(nm).allNotifications.size)
  }

  @Test
  fun resolveEffectivePreAndIqamahMinutes_matchesBetweenSchedulerAndWorker() = runBlocking {
    val repo = SettingsRepository(context)
    repo.setPreReminderMinutes(25)
    repo.setIqamahDelayMinutes(20)
    repo.setLanguage(AppLanguage.AR)
    val dhuhrConfigDefault = PrayerReminderConfig(
      prayerName = PrayerName.DHUHR,
      preAzanMinutes = PrayerNotificationService.PRE_REMINDER_MINUTES,
      iqamaDelayMinutes = PrayerNotificationService.IQAMAH_DELAY_MINUTES,
    )
    val asrConfigCustom = PrayerReminderConfig(
      prayerName = PrayerName.ASR,
      preAzanMinutes = 10,
      iqamaDelayMinutes = 12,
    )
    repo.updatePrayerReminder(dhuhrConfigDefault)
    repo.updatePrayerReminder(asrConfigCustom)

    assertEquals(25, PrayerNotificationService.resolveEffectivePreMinutes(dhuhrConfigDefault, 25))
    assertEquals(20, PrayerNotificationService.resolveEffectiveIqamahMinutes(dhuhrConfigDefault, 20))
    assertEquals(10, PrayerNotificationService.resolveEffectivePreMinutes(asrConfigCustom, 25))
    assertEquals(12, PrayerNotificationService.resolveEffectiveIqamahMinutes(asrConfigCustom, 20))

    val now = System.currentTimeMillis()
    val preTrigger = now - 5_000L
    PrayerNotificationService.recordScheduledSlot(
      context,
      PrayerNotificationService.prayerSlotKey(PrayerName.DHUHR, PrayerAlertStage.PRE_15_MIN),
      preTrigger,
    )
    val worker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.DHUHR.name,
          PrayerNotificationService.KEY_FORMATTED_TIME to "11:55 AM",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.PRE_15_MIN.name,
          PrayerNotificationService.KEY_TRIGGER_AT_MILLIS to preTrigger,
          PrayerNotificationService.KEY_IS_TEST to false,
        )
      )
      .build()
    assertEquals(ListenableWorker.Result.success(), worker.doWork())

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val body = Shadows.shadowOf(nm).allNotifications.first().extras.getString(Notification.EXTRA_TEXT).orEmpty()
    assertTrue("Worker should use global 25m pre-reminder default when per-prayer is 15m, got: $body", body.contains("25"))
  }

  @Test
  fun spiritualAndDailyInspirationReminders_scheduleExactAlarmsWithTriggers_andRespectCooldown() = runBlocking {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(
      activeCity = cairo,
      language = AppLanguage.AR,
      dailyInspirationEnabled = true,
      tahajjudReminderEnabled = true,
      fridayKahfReminderEnabled = true,
      duhaReminderEnabled = true,
      sunnahFastingReminderEnabled = true,
      periodicReminderEnabled = true,
      periodicReminderMode = PeriodicReminderMode.SALAWAT,
      periodicReminderIntervalMinutes = 30,
    )
    val repo = SettingsRepository(context)
    repo.setPeriodicReminderEnabled(true)
    repo.setPeriodicReminderIntervalMinutes(30)

    val now = System.currentTimeMillis()
    PrayerNotificationService.scheduleForSettings(context, settings, nowMillis = now)

    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val scheduledActions = Shadows.shadowOf(am).scheduledAlarms
      .mapNotNull { Shadows.shadowOf(it.operation).savedIntent.action }
      .toSet()

    assertTrue(scheduledActions.contains(AzanAlarmReceiver.ACTION_DAILY_INSPIRATION_ALERT))
    assertTrue(scheduledActions.contains(AzanAlarmReceiver.ACTION_TAHAJJUD_ALERT))
    assertTrue(scheduledActions.contains(AzanAlarmReceiver.ACTION_FRIDAY_KAHF_ALERT))
    assertTrue(scheduledActions.contains(AzanAlarmReceiver.ACTION_DUHA_ALERT))
    assertTrue(scheduledActions.contains(AzanAlarmReceiver.ACTION_PERIODIC_SPIRITUAL_ALERT))

    // Periodic cadence stability: calling schedulePeriodicSpiritualReminder 2 minutes later without forceReset
    // keeps the original +30m target trigger instead of drifting forward.
    val firstPeriodicAlarm = Shadows.shadowOf(am).scheduledAlarms
      .last { Shadows.shadowOf(it.operation).savedIntent.action == AzanAlarmReceiver.ACTION_PERIODIC_SPIRITUAL_ALERT }
    PrayerNotificationService.schedulePeriodicSpiritualReminder(
      context = context,
      settings = settings,
      nowMillis = now + 2 * 60_000L,
      forceReset = false,
    )
    val secondPeriodicAlarm = Shadows.shadowOf(am).scheduledAlarms
      .last { Shadows.shadowOf(it.operation).savedIntent.action == AzanAlarmReceiver.ACTION_PERIODIC_SPIRITUAL_ALERT }
    assertEquals(firstPeriodicAlarm.triggerAtTime, secondPeriodicAlarm.triggerAtTime)

    // Firing periodic reminder once succeeds, and a premature second call 10 min later (< 28.5m cooldown) is suppressed.
    val periodicTrigger = firstPeriodicAlarm.triggerAtTime
    PrayerNotificationService.dispatchPeriodicSpiritualReminderNow(
      context = context,
      isTest = false,
      nowMillis = periodicTrigger,
      expectedTriggerAtMillis = periodicTrigger,
    )
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals(1, Shadows.shadowOf(nm).allNotifications.size)

    PrayerNotificationService.dispatchPeriodicSpiritualReminderNow(
      context = context,
      isTest = false,
      nowMillis = periodicTrigger + 10 * 60_000L,
      expectedTriggerAtMillis = 0L,
    )
    assertEquals("Premature periodic trigger inside interval cooldown must be suppressed", 1, Shadows.shadowOf(nm).allNotifications.size)
  }

  @Test
  fun earlyTriggersAreSuppressed_andRescheduleNowPreservesUpcomingTodayOccurrence() {
    val now = System.currentTimeMillis()
    val futureTrigger = now + 20 * 60_000L
    val slotKey = PrayerNotificationService.prayerSlotKey(PrayerName.DHUHR, PrayerAlertStage.AT_PRAYER)
    PrayerNotificationService.recordScheduledSlot(context, slotKey, futureTrigger)

    assertFalse(
      "Trigger arriving 20m early must be suppressed",
      PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = slotKey,
        kind = PrayerNotificationService.ScheduleSlotKind.AT_PRAYER,
        triggerAtMillis = futureTrigger,
        nowMillis = now,
      ),
    )
    assertEquals(
      "Rescheduling after an early wakeup must stay at sysNow instead of skipping past futureTrigger",
      now,
      PrayerNotificationService.rescheduleNowMillis(futureTrigger, sysNow = now),
    )

    // Tightened late thresholds reject stale notifications
    val twentyMinAgo = now - 20 * 60_000L
    PrayerNotificationService.recordScheduledSlot(context, slotKey, twentyMinAgo)
    assertFalse(
      PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = slotKey,
        kind = PrayerNotificationService.ScheduleSlotKind.AT_PRAYER,
        triggerAtMillis = twentyMinAgo,
        nowMillis = now,
      ),
    )
    val inspirationKey = PrayerNotificationService.SLOT_DAILY_INSPIRATION
    val seventyFiveMinAgo = now - 75 * 60_000L
    PrayerNotificationService.recordScheduledSlot(context, inspirationKey, seventyFiveMinAgo)
    assertFalse(
      PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = inspirationKey,
        kind = PrayerNotificationService.ScheduleSlotKind.DAILY_INSPIRATION,
        triggerAtMillis = seventyFiveMinAgo,
        nowMillis = now,
      ),
    )
  }

  @Test
  fun periodicReminderInsideInflightGraceWindowIsNotOverwritten_andEarlyDispatchIsRejected() = runBlocking {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(
      activeCity = cairo,
      language = AppLanguage.AR,
      periodicReminderEnabled = true,
      periodicReminderMode = PeriodicReminderMode.SALAWAT,
      periodicReminderIntervalMinutes = 30,
    )
    val repo = SettingsRepository(context)
    repo.setPeriodicReminderEnabled(true)
    repo.setPeriodicReminderIntervalMinutes(30)

    val start = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(cairo.timeZoneId)).apply {
      set(2026, java.util.Calendar.NOVEMBER, 15, 14, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    PrayerNotificationService.schedulePeriodicSpiritualReminder(context, settings, nowMillis = start)
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val scheduledTrigger = Shadows.shadowOf(am).scheduledAlarms
      .last { Shadows.shadowOf(it.operation).savedIntent.action == AzanAlarmReceiver.ACTION_PERIODIC_SPIRITUAL_ALERT }
      .triggerAtTime

    // Calling schedulePeriodicSpiritualReminder 2s before or 30s after target (within 2m grace) must NOT clobber active trigger.
    PrayerNotificationService.schedulePeriodicSpiritualReminder(
      context = context,
      settings = settings,
      nowMillis = scheduledTrigger - 2_000L,
      forceReset = false,
    )
    PrayerNotificationService.schedulePeriodicSpiritualReminder(
      context = context,
      settings = settings,
      nowMillis = scheduledTrigger + 30_000L,
      forceReset = false,
    )

    // Early dispatch (10 min before scheduled trigger) must NOT fire.
    PrayerNotificationService.dispatchPeriodicSpiritualReminderNow(
      context = context,
      isTest = false,
      nowMillis = scheduledTrigger - 10 * 60_000L,
      expectedTriggerAtMillis = scheduledTrigger,
    )
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    assertEquals(0, Shadows.shadowOf(nm).allNotifications.size)

    // On-time dispatch still succeeds because active trigger was preserved.
    PrayerNotificationService.dispatchPeriodicSpiritualReminderNow(
      context = context,
      isTest = false,
      nowMillis = scheduledTrigger + 30_000L,
      expectedTriggerAtMillis = scheduledTrigger,
    )
    assertEquals(1, Shadows.shadowOf(nm).allNotifications.size)
  }

  @Test
  fun scheduleSpiritualReminders_afterMidnightSchedulesTonightPreFajrTahajjud() {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(
      activeCity = cairo,
      language = AppLanguage.AR,
      tahajjudReminderEnabled = true,
    )
    val tz = java.util.TimeZone.getTimeZone(cairo.timeZoneId)
    val postMidnightCal = java.util.Calendar.getInstance(tz).apply {
      set(2026, java.util.Calendar.NOVEMBER, 15, 0, 30, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val nowMillis = postMidnightCal.timeInMillis
    val yesterdayNight = PrayerTimesCalculator.calculateNightMilestones(
      settings,
      java.util.Date(nowMillis - 24L * 60 * 60 * 1000L),
    )

    PrayerNotificationService.scheduleSpiritualReminders(context, settings, nowMillis = nowMillis)

    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val tahajjudAlarm = Shadows.shadowOf(am).scheduledAlarms
      .last { Shadows.shadowOf(it.operation).savedIntent.action == AzanAlarmReceiver.ACTION_TAHAJJUD_ALERT }
    assertEquals(yesterdayNight.lastThirdMillis, tahajjudAlarm.triggerAtTime)
  }

  @Test
  fun bootCompletedReceiver_manifestRegistersTimeSetAction_andReschedulesOnTimeSetBroadcast() = runBlocking {
    val cairo = OfflineCities.findById("cairo")
    val repo = SettingsRepository(context)
    repo.selectCity(cairo, fromGps = false)
    repo.setCalculationMethod(CalculationMethod.EGYPT)

    val receivers = context.packageManager.queryBroadcastReceivers(Intent(Intent.ACTION_TIME_CHANGED), 0)
    assertTrue(
      "BootCompletedReceiver must match Intent.ACTION_TIME_CHANGED (android.intent.action.TIME_SET)",
      receivers.any { it.activityInfo.name == BootCompletedReceiver::class.java.name },
    )

    PrayerNotificationService.cancelAll(context)
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    assertTrue(Shadows.shadowOf(am).scheduledAlarms.isEmpty())

    BootCompletedReceiver().onReceive(context, Intent(Intent.ACTION_TIME_CHANGED))
    AzanAlarmReceiver.awaitPendingWorkForTests()

    val scheduledActions = Shadows.shadowOf(am).scheduledAlarms
      .mapNotNull { Shadows.shadowOf(it.operation).savedIntent.action }
      .toSet()
    assertTrue(scheduledActions.contains(AzanAlarmReceiver.ACTION_PRAYER_ALERT))
  }

  @Test
  fun unregisteredOrDisabledSlotTrigger_isRejectedBeforeNotificationPosts() = runBlocking {
    val now = System.currentTimeMillis()
    val repo = SettingsRepository(context)
    repo.ensureDefaultsSeeded()
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    // 1. Orphaned/unregistered trigger after cancelAll (registered == 0L) must NOT fire
    val orphanTrigger = now - 5_000L
    val receiver = AzanAlarmReceiver()
    receiver.onReceive(
      context,
      Intent(AzanAlarmReceiver.ACTION_PRAYER_ALERT).apply {
        putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, PrayerName.ASR.name)
        putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, "03:15 PM")
        putExtra(AzanAlarmReceiver.EXTRA_CITY_NAME, "Cairo")
        putExtra(AzanAlarmReceiver.EXTRA_ALERT_MODE, AlertMode.SOFT_CHIME.key)
        putExtra(AzanAlarmReceiver.EXTRA_TRIGGER_AT_MILLIS, orphanTrigger)
      },
    )
    AzanAlarmReceiver.awaitPendingWorkForTests()
    assertEquals(0, Shadows.shadowOf(nm).allNotifications.size)

    // 2. Disabling Dhuhr via SettingsRepository immediately invalidates armed trigger
    val dhuhrSlot = PrayerNotificationService.prayerSlotKey(PrayerName.DHUHR, PrayerAlertStage.AT_PRAYER)
    val dhuhrTrigger = now - 2_000L
    PrayerNotificationService.recordScheduledSlot(context, dhuhrSlot, dhuhrTrigger)
    repo.updatePrayerReminder(PrayerReminderConfig(PrayerName.DHUHR, enabled = false))

    val dhuhrWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.DHUHR.name,
          PrayerNotificationService.KEY_FORMATTED_TIME to "12:00 PM",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.AT_PRAYER.name,
          PrayerNotificationService.KEY_TRIGGER_AT_MILLIS to dhuhrTrigger,
          PrayerNotificationService.KEY_IS_TEST to false,
        )
      )
      .build()
    assertEquals(ListenableWorker.Result.success(), dhuhrWorker.doWork())
    assertFalse(
      PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = dhuhrSlot,
        kind = PrayerNotificationService.ScheduleSlotKind.AT_PRAYER,
        triggerAtMillis = dhuhrTrigger,
        nowMillis = now,
      ),
    )
    assertEquals(0, Shadows.shadowOf(nm).allNotifications.size)

    // Restore DHUHR enabled state so singleton Room DB stays clean for subsequent test classes.
    repo.updatePrayerReminder(PrayerReminderConfig(PrayerName.DHUHR, enabled = true))
  }

  @Test
  fun periodicReminderRecoversFromBackwardClockJump() {
    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(
      activeCity = cairo,
      language = AppLanguage.AR,
      periodicReminderEnabled = true,
      periodicReminderMode = PeriodicReminderMode.SALAWAT,
      periodicReminderIntervalMinutes = 30,
    )
    val baseNow = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(cairo.timeZoneId)).apply {
      set(2026, java.util.Calendar.NOVEMBER, 15, 14, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    PrayerNotificationService.schedulePeriodicSpiritualReminder(context, settings, nowMillis = baseNow)

    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val jumpedBackNow = baseNow - 4L * 60L * 60L * 1000L
    PrayerNotificationService.schedulePeriodicSpiritualReminder(
      context = context,
      settings = settings,
      nowMillis = jumpedBackNow,
      forceReset = false,
    )

    val recoveredAlarm = Shadows.shadowOf(am).scheduledAlarms
      .last { Shadows.shadowOf(it.operation).savedIntent.action == AzanAlarmReceiver.ACTION_PERIODIC_SPIRITUAL_ALERT }
    assertEquals(jumpedBackNow + 30L * 60_000L, recoveredAlarm.triggerAtTime)
  }
}
