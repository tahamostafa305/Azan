package com.taha.azanquran.enhancements

import android.app.Application
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.Chronometer
import android.widget.TextView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.audio.QuranAudioPlayer
import com.taha.azanquran.data.local.IslamicToolsRepository
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SavedMosqueEntity
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.AsmaUlHusnaCatalog
import com.taha.azanquran.domain.dhikr.HajjUmrahCatalog
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.quran.TajweedHighlighter
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.notifications.AzanAlarmReceiver
import com.taha.azanquran.notifications.FullScreenAzanActivity
import com.taha.azanquran.notifications.GreetingCardTemplate
import com.taha.azanquran.notifications.IslamicGreetingCardHelper
import com.taha.azanquran.notifications.OngoingCountdownNotificationHelper
import com.taha.azanquran.ui.components.PrayerAlertCustomizationSheet
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.widget.CompactPrayerWidgetProvider
import com.taha.azanquran.widget.DailyAyahWidgetProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppCompetitorParityFeaturesTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var db: NoorAzanDatabase
  private lateinit var settingsRepo: SettingsRepository
  private lateinit var toolsRepo: IslamicToolsRepository

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(app, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    settingsRepo = SettingsRepository(app, db.prayerSettingsDao())
    toolsRepo = IslamicToolsRepository(db.islamicToolsDao())
  }

  @After
  fun teardown() {
    db.close()
  }

  // ---------------------------------------------------------------------------
  // 1. Per-Prayer Azan Volume Control + Persistence + UI Sheet
  // ---------------------------------------------------------------------------

  @Test
  fun prayerReminderConfig_clampsNormalizedVolumeAndPersistsPerPrayer() = runBlocking {
    settingsRepo.ensureDefaultsSeeded()

    assertEquals(0.0f, PrayerReminderConfig(PrayerName.FAJR, volumePercent = -20).normalizedVolume(), 0.001f)
    assertEquals(0.45f, PrayerReminderConfig(PrayerName.FAJR, volumePercent = 45).normalizedVolume(), 0.001f)
    assertEquals(1.0f, PrayerReminderConfig(PrayerName.FAJR, volumePercent = 150).normalizedVolume(), 0.001f)

    settingsRepo.updatePrayerReminder(
      PrayerReminderConfig(
        prayerName = PrayerName.FAJR,
        enabled = true,
        alertMode = AlertMode.FULL_ADHAN,
        sound = AdhanSound.FAJR_SPECIAL,
        volumePercent = 40,
      )
    )
    settingsRepo.updatePrayerReminder(
      PrayerReminderConfig(
        prayerName = PrayerName.DHUHR,
        enabled = true,
        alertMode = AlertMode.FULL_ADHAN,
        sound = AdhanSound.MAKKAH,
        volumePercent = 85,
      )
    )

    val loaded = settingsRepo.settingsFlow.first()
    assertEquals(40, loaded.reminderConfigs[PrayerName.FAJR]?.volumePercent)
    assertEquals(85, loaded.reminderConfigs[PrayerName.DHUHR]?.volumePercent)
    assertEquals(100, loaded.reminderConfigs[PrayerName.ASR]?.volumePercent)
  }

  @Test
  fun prayerAlertCustomizationSheet_selectsPresetVolumeAndSavesConfig() {
    var saved: PrayerReminderConfig? = null
    composeRule.setContent {
      NoorAzanTheme {
        androidx.compose.runtime.CompositionLocalProvider(
          LocalAppStrings provides stringsFor(AppLanguage.EN)
        ) {
          PrayerAlertCustomizationSheet(
            initialConfig = PrayerReminderConfig(
              prayerName = PrayerName.FAJR,
              enabled = true,
              alertMode = AlertMode.FULL_ADHAN,
              sound = AdhanSound.FAJR_SPECIAL,
              volumePercent = 100,
            ),
            onDismiss = {},
            onSave = { saved = it },
          )
        }
      }
    }

    composeRule.onNodeWithTag("prayer_volume_slider").assertExists()
    composeRule.onNodeWithTag("prayer_volume_value").assertTextContains("100%")
    composeRule.onNodeWithTag("prayer_volume_preset_50").performScrollTo().performClick()
    composeRule.onNodeWithTag("prayer_volume_value").assertTextContains("50%")
    composeRule.onNodeWithTag("save_alert_button").performScrollTo().performClick()

    assertNotNull(saved)
    assertEquals(50, saved?.volumePercent)
  }

  // ---------------------------------------------------------------------------
  // 2. High-Latitude Rules & Night Milestones
  // ---------------------------------------------------------------------------

  @Test
  fun prayerTimeCalculator_computesHighLatitudeOsloAndOrderedNightMilestones() {
    val oslo = TravelerCity(
      id = "oslo",
      name = "Oslo",
      country = "Norway",
      latitude = 59.9139,
      longitude = 10.7522,
      timeZoneId = "Europe/Oslo",
    )
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Oslo")).apply {
      set(2026, Calendar.JUNE, 21, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val schedules = HighLatitudeRuleOption.entries.map { rule ->
      PrayerTimesCalculator.calculateDailySchedule(
        settings = UserAppSettings(activeCity = oslo, highLatitudeRule = rule),
        targetDate = cal.time,
      )
    }

    schedules.forEach { schedule ->
      assertEquals(6, schedule.entries.size)
      val fajr = schedule.entries.first { it.prayer == PrayerName.FAJR }
      val sunrise = schedule.entries.first { it.prayer == PrayerName.SUNRISE }
      val maghrib = schedule.entries.first { it.prayer == PrayerName.MAGHRIB }
      assertTrue(fajr.epochMillis < sunrise.epochMillis)
      assertTrue(sunrise.epochMillis < maghrib.epochMillis)
    }

    val milestones = PrayerTimesCalculator.calculateNightMilestones(
      settings = UserAppSettings(activeCity = OfflineCities.findById("cairo")),
      targetDate = cal.time,
    )
    val cairoSchedule = PrayerTimesCalculator.calculateDailySchedule(
      settings = UserAppSettings(activeCity = OfflineCities.findById("cairo")),
      targetDate = cal.time,
    )
    val fajr = cairoSchedule.entries.first { it.prayer == PrayerName.FAJR }
    val sunrise = cairoSchedule.entries.first { it.prayer == PrayerName.SUNRISE }
    assertTrue(milestones.imsakMillis < fajr.epochMillis)
    assertTrue(milestones.duhaMillis > sunrise.epochMillis)
    assertTrue(milestones.midnightMillis < milestones.lastThirdMillis)
  }

  // ---------------------------------------------------------------------------
  // 3. Tajweed Highlighter, 99 Names Catalog & Hajj/Umrah Catalog
  // ---------------------------------------------------------------------------

  @Test
  fun tajweedHighlighterAndOfflineCatalogs_arePopulatedAndStyled() {
    val annotated = TajweedHighlighter.formatAnnotatedAyah(
      text = "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ ۝ قُلْ هُوَ اللَّهُ أَحَدٌ",
      defaultColor = Color.Black,
      isDarkSurface = false,
    )
    assertTrue(annotated.spanStyles.size > 1)

    assertEquals(99, AsmaUlHusnaCatalog.all.size)
    assertEquals(1, AsmaUlHusnaCatalog.all.first().number)
    assertEquals(99, AsmaUlHusnaCatalog.all.last().number)

    assertTrue(HajjUmrahCatalog.umrahSteps.size >= 4)
    assertTrue(HajjUmrahCatalog.hajjMilestones.size >= 4)
    assertTrue(HajjUmrahCatalog.TALBIYAH_ARABIC.contains("لَبَّيْكَ"))
  }

  // ---------------------------------------------------------------------------
  // 4. IslamicToolsRepository (Qada, Mosques, Custom Hijri Events)
  // ---------------------------------------------------------------------------

  @Test
  fun islamicToolsRepository_managesQadaMosquesAndCustomEvents() = runBlocking {
    toolsRepo.initializeQadaPlan(yearsMissed = 1, includeWitr = true, fastsMissed = 5)
    var qada = toolsRepo.qadaProgressFlow.first()
    assertEquals(354, qada.fajrRemaining)
    assertEquals(354, qada.witrRemaining)
    assertEquals(5, qada.fastsRemaining)

    toolsRepo.logFullDayQada()
    toolsRepo.adjustQadaPrayer(PrayerName.FAJR, -1)
    toolsRepo.adjustQadaFasts(-1)
    qada = toolsRepo.qadaProgressFlow.first()
    assertEquals(352, qada.fajrRemaining)
    assertEquals(353, qada.dhuhrRemaining)
    assertEquals(4, qada.fastsRemaining)
    assertEquals(8, qada.totalCompletedCount)

    // Decrementing past 0 remaining should only add what was actually remaining, not abs(delta)
    toolsRepo.adjustQadaFasts(-10)
    qada = toolsRepo.qadaProgressFlow.first()
    assertEquals(0, qada.fastsRemaining)
    assertEquals(12, qada.totalCompletedCount)

    val id1 = toolsRepo.saveMosque(SavedMosqueEntity(name = "Masjid Al-Noor", isPrimary = true))
    val id2 = toolsRepo.saveMosque(SavedMosqueEntity(name = "Masjid Quba", isPrimary = true))
    val mosques = toolsRepo.savedMosquesFlow.first()
    assertEquals(2, mosques.size)
    assertFalse(mosques.first { it.id == id1 }.isPrimary)
    assertTrue(mosques.first { it.id == id2 }.isPrimary)
    toolsRepo.deleteMosque(id1)
    assertEquals(1, toolsRepo.savedMosquesFlow.first().size)

    val evId = toolsRepo.addCustomHijriEvent("Family Quran Khatm", hijriMonth = 9, hijriDay = 27, notes = "After Taraweeh")
    assertEquals(1, toolsRepo.customEventsFlow.first().size)
    toolsRepo.deleteCustomHijriEvent(evId)
    assertTrue(toolsRepo.customEventsFlow.first().isEmpty())
  }

  // ---------------------------------------------------------------------------
  // 5. WorshipBackupManager JSON Roundtrip (incl. Prayer Volumes)
  // ---------------------------------------------------------------------------

  @Test
  fun worshipBackupManager_roundTripPreservesDataAndPrayerVolumes() = runBlocking {
    val dbDefault = NoorAzanDatabase.getInstance(app)
    val backupSettings = SettingsRepository(app)
    backupSettings.ensureDefaultsSeeded()
    backupSettings.updatePrayerVolume(PrayerName.FAJR, 35)
    backupSettings.updatePrayerVolume(PrayerName.ISHA, 70)
    backupSettings.setHighLatitudeRule(HighLatitudeRuleOption.SEVENTH_OF_THE_NIGHT)

    val json = com.taha.azanquran.data.local.WorshipBackupManager.exportToJsonString(app)
    assertTrue(json.contains("\"taha_azan_backup_v2\""))
    assertTrue(json.contains("\"FAJR\": 35"))

    // Mutate state, then restore from exported JSON
    backupSettings.updatePrayerVolume(PrayerName.FAJR, 100)
    backupSettings.setHighLatitudeRule(HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT)

    val result = com.taha.azanquran.data.local.WorshipBackupManager.importFromJsonString(app, json)
    assertTrue(result.isSuccess)
    val restored = backupSettings.settingsFlow.first()
    assertEquals(35, restored.reminderConfigs[PrayerName.FAJR]?.volumePercent)
    assertEquals(70, restored.reminderConfigs[PrayerName.ISHA]?.volumePercent)
    assertEquals(HighLatitudeRuleOption.SEVENTH_OF_THE_NIGHT, restored.highLatitudeRule)
    assertNotNull(dbDefault)
  }

  // ---------------------------------------------------------------------------
  // 6. QuranAudioPlayer Hifz Study Controls
  // ---------------------------------------------------------------------------

  @Test
  fun quranAudioPlayer_updatesHifzPlaybackSpeedRepeatLoopAndSleepTimer() {
    val player = QuranAudioPlayer()

    player.setPlaybackSpeed(1.25f)
    assertEquals(1.25f, player.state.value.playbackSpeed, 0.01f)

    player.setRepeatPerAyah(3)
    assertEquals(3, player.state.value.repeatPerAyah)

    player.setAyahLoopRange(7, 2)
    assertEquals(2, player.state.value.loopStartAyah)
    assertEquals(7, player.state.value.loopEndAyah)

    player.setSleepTimer(15)
    assertEquals(15, player.state.value.sleepTimerMinutes)
    assertNotNull(player.state.value.sleepTimerEndMillis)

    player.setSleepTimer(null)
    assertNull(player.state.value.sleepTimerMinutes)
    assertNull(player.state.value.sleepTimerEndMillis)

    player.stop()
  }

  // ---------------------------------------------------------------------------
  // 7. Notifications, Widgets, FullScreenAzanActivity & Greeting Card PNG
  // ---------------------------------------------------------------------------

  @Test
  fun ongoingNotificationWidgetsFullScreenAndGreetingCard_renderWithoutErrors() = runBlocking {
    Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

    val settings = UserAppSettings(
      ongoingCountdownEnabled = true,
      activeCity = OfflineCities.findById("cairo"),
    )
    OngoingCountdownNotificationHelper.updateOngoingNotification(app, settings)
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val active = Shadows.shadowOf(nm).getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID)
    assertNotNull(active)

    OngoingCountdownNotificationHelper.cancelOngoingNotification(app)
    assertNull(Shadows.shadowOf(nm).getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID))

    val widgetManager = AppWidgetManager.getInstance(app)
    val shadowWm = Shadows.shadowOf(widgetManager)

    settingsRepo.setLanguage(AppLanguage.EN)
    val compactId = shadowWm.createWidget(CompactPrayerWidgetProvider::class.java, R.layout.widget_compact_prayer)
    CompactPrayerWidgetProvider.updateWidgets(app, widgetManager, intArrayOf(compactId))
    val compactView = shadowWm.getViewFor(compactId)
    assertNotNull(compactView.findViewById<Chronometer>(R.id.compact_countdown))
    assertTrue(compactView.findViewById<TextView>(R.id.compact_brand_city).text.toString().contains("Taha"))

    val ayahId = shadowWm.createWidget(DailyAyahWidgetProvider::class.java, R.layout.widget_daily_ayah)
    DailyAyahWidgetProvider.updateWidgets(app, widgetManager, intArrayOf(ayahId))
    val ayahView = shadowWm.getViewFor(ayahId)
    assertTrue(ayahView.findViewById<TextView>(R.id.ayah_widget_arabic).text.toString().isNotBlank())

    val fsIntent = FullScreenAzanActivity.createIntent(
      context = app,
      prayerName = PrayerName.FAJR.name,
      formattedTime = "05:10 AM",
      cityName = "Cairo",
      soundKey = AdhanSound.FAJR_SPECIAL.key,
      languageCode = AppLanguage.EN.code,
      playAudio = false,
      volumePercent = 65,
    )
    assertEquals(65, fsIntent.getIntExtra(FullScreenAzanActivity.EXTRA_VOLUME_PERCENT, -1))
    val controller = Robolectric.buildActivity(FullScreenAzanActivity::class.java, fsIntent).setup()
    val activity = controller.get()
    assertNotNull(activity)
    activity.finish()
    controller.pause().stop().destroy()

    val receiver = AzanAlarmReceiver()
    val alarmIntent = android.content.Intent(app, AzanAlarmReceiver::class.java).apply {
      action = AzanAlarmReceiver.ACTION_PRAYER_ALERT
      putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, PrayerName.DHUHR.name)
      putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, "12:15 PM")
      putExtra(AzanAlarmReceiver.EXTRA_CITY_NAME, "Cairo")
      putExtra(AzanAlarmReceiver.EXTRA_VOLUME_PERCENT, 0)
    }
    receiver.onReceive(app, alarmIntent)
    AzanAlarmReceiver.awaitPendingWorkForTests()

    val cardFile = IslamicGreetingCardHelper.renderGreetingCardPng(
      context = app,
      template = GreetingCardTemplate.RAMADAN,
      customMessage = "Ramadan Kareem!",
      senderName = "Ahmad",
      useArabic = false,
    )
    assertTrue(cardFile.exists() && cardFile.length() > 1_000L)
  }

  @Test
  fun fullScreenAzan_autoDismissesAfterFiveMinutesAndUsesDistinctMosquesPerPrayer() {
    val app = ApplicationProvider.getApplicationContext<Context>()

    val fardPrayers = listOf(
      PrayerName.FAJR,
      PrayerName.DHUHR,
      PrayerName.ASR,
      PrayerName.MAGHRIB,
      PrayerName.ISHA,
    )
    val scenes = fardPrayers.map { FullScreenAzanActivity.mosqueSceneForPrayer(it) }
    assertEquals(5, scenes.map { it.drawableRes }.distinct().size)
    assertTrue(scenes.all { it.mosqueNameAr.isNotBlank() && it.mosqueNameEn.isNotBlank() })
    assertEquals(5L * 60L * 1000L, FullScreenAzanActivity.AUTO_DISMISS_TIMEOUT_MILLIS)

    val fsIntent = FullScreenAzanActivity.createIntent(
      context = app,
      prayerName = PrayerName.FAJR.name,
      formattedTime = "04:51 AM",
      cityName = "Al Zehour",
      soundKey = AdhanSound.FAJR_SPECIAL.key,
      languageCode = AppLanguage.AR.code,
      playAudio = false,
      volumePercent = 80,
      notificationId = 777,
    )
    val controller = Robolectric.buildActivity(FullScreenAzanActivity::class.java, fsIntent).setup()
    val activity = controller.get()
    assertFalse(activity.isFinishing)
    assertTrue(
      (activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
    )

    // Still active at 4 minutes 59 seconds
    org.robolectric.shadows.ShadowLooper.idleMainLooper(299, java.util.concurrent.TimeUnit.SECONDS)
    assertFalse(activity.isFinishing)

    // Automatically dismisses and releases FLAG_KEEP_SCREEN_ON at exactly 5 minutes
    org.robolectric.shadows.ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS)
    assertTrue(activity.isFinishing)
    assertEquals(
      0,
      activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
    )

    controller.pause().stop().destroy()
  }
}
