package com.taha.azanquran.enhancements

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.quran.BundledTafsirStore
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.TafsirBook
import com.taha.azanquran.notifications.AzanAlarmReceiver
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.PrayerNotificationService
import com.taha.azanquran.sensors.CompassReading
import com.taha.azanquran.ui.components.ArQiblaMath
import com.taha.azanquran.ui.components.CalculationAndSettingsDialog
import com.taha.azanquran.ui.components.FullScreenMushafScreen
import com.taha.azanquran.ui.screens.QiblaCompassScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdvancedEnhancementsTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var db: NoorAzanDatabase
  private lateinit var settingsRepo: SettingsRepository
  private lateinit var workManager: WorkManager

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val config = Configuration.Builder()
      .setExecutor(SynchronousExecutor())
      .build()
    WorkManagerTestInitHelper.initializeTestWorkManager(app, config)
    workManager = WorkManager.getInstance(app)
    db = Room.inMemoryDatabaseBuilder(app, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    settingsRepo = SettingsRepository(app, db.prayerSettingsDao())
  }

  @After
  fun teardown() {
    AzanAlarmReceiver.awaitPendingWorkForTests()
    PrayerNotificationService.cancelAll(app)
    db.close()
  }

  // ---------------------------------------------------------------------------
  // 1. Mushaf Reading Themes: persistence + UI switching
  // ---------------------------------------------------------------------------

  @Test
  fun mushafReadingTheme_persistsInSettingsRepository() = runBlocking {
    settingsRepo.setMushafReadingTheme(MushafReadingTheme.WARM_SEPIA)
    assertEquals(MushafReadingTheme.WARM_SEPIA, settingsRepo.settingsFlow.first().mushafReadingTheme)

    settingsRepo.setMushafReadingTheme(MushafReadingTheme.DARK_NIGHT)
    assertEquals(MushafReadingTheme.DARK_NIGHT, settingsRepo.settingsFlow.first().mushafReadingTheme)

    settingsRepo.setMushafReadingTheme(MushafReadingTheme.CLASSIC_CREAM)
    assertEquals(MushafReadingTheme.CLASSIC_CREAM, settingsRepo.settingsFlow.first().mushafReadingTheme)
  }

  @Test
  fun fullScreenMushaf_themeDropdownSwitchesAcrossAllThreeThemes() {
    var activeTheme by mutableStateOf(MushafReadingTheme.CLASSIC_CREAM)

    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = 1,
          surahs = QuranCatalog.allSurahsMeta,
          bookmarks = emptyList(),
          arabicFontSizeSp = 22f,
          isParchmentPaper = activeTheme != MushafReadingTheme.DARK_NIGHT,
          selectedReciter = QuranReciter.ALAFASY,
          playbackState = QuranPlaybackState(),
          readingTheme = activeTheme,
          onPageChanged = {},
          onSelectSurahForPage = {},
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = {},
          onTogglePaperTheme = {},
          onSelectReadingTheme = { activeTheme = it },
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = {},
        )
      }
    }

    composeRule.onNodeWithTag("mushaf_fs_overflow_button").performClick()
    composeRule.onNodeWithTag("mushaf_fs_overflow_menu").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_theme_warm_sepia").performClick()
    assertEquals(MushafReadingTheme.WARM_SEPIA, activeTheme)

    composeRule.onNodeWithTag("mushaf_fs_overflow_button").performClick()
    composeRule.onNodeWithTag("mushaf_theme_dark_night").performClick()
    assertEquals(MushafReadingTheme.DARK_NIGHT, activeTheme)
  }

  // ---------------------------------------------------------------------------
  // 2. Offline Brief Tafsir on Ayah Selection
  // ---------------------------------------------------------------------------

  @Test
  fun bundledTafsirStore_neverReturnsGeneratedOrUnverifiedExplanations() {
    assertEquals(null, BundledTafsirStore.getVerifiedTafsir(app, TafsirBook.MUYASSAR, 1, 1))
    assertEquals(null, BundledTafsirStore.getVerifiedTafsir(app, TafsirBook.MUYASSAR, 2, 43))
    assertTrue(
      BundledTafsirStore.isLegacyGeneratedTafsirText(
        "الآية (43) من سورة البقرة: بيان فضل إقامة الصلاة وذكر الله وتسبيحه وتنزيهه عما لا يليق بجلاله."
      )
    )
  }

  @Test
  @Config(qualifiers = "w412dp-h915dp")
  fun fullScreenMushaf_tappingAyahPillOpensTafsirSheetWithCopyAndBookmark() {
    var bookmarkedSurah = 0
    var bookmarkedAyah = 0

    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = 1,
          surahs = QuranCatalog.allSurahsMeta,
          bookmarks = emptyList(),
          arabicFontSizeSp = 22f,
          isParchmentPaper = true,
          selectedReciter = QuranReciter.ALAFASY,
          playbackState = QuranPlaybackState(),
          onPageChanged = {},
          onSelectSurahForPage = {},
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = {},
          onTogglePaperTheme = {},
          onToggleBookmarkForAyah = { meta, ayah, _ ->
            bookmarkedSurah = meta.number
            bookmarkedAyah = ayah.numberInSurah
          },
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = {},
        )
      }
    }

    composeRule.onNodeWithTag("mushaf_tafsir_pill_1_1").performScrollTo().performClick()
    composeRule.onNodeWithTag("mushaf_tafsir_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("tafsir_sheet_ayah_text").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("tafsir_copy_button").performScrollTo().performClick()
    val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
    assertTrue(clipText.contains("1:1"))

    composeRule.onNodeWithTag("tafsir_share_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("tafsir_bookmark_button").performScrollTo().performClick()
    assertEquals(1, bookmarkedSurah)
    assertEquals(1, bookmarkedAyah)
  }

  // ---------------------------------------------------------------------------
  // 3. Scheduled Morning & Evening Athkar Notifications
  // ---------------------------------------------------------------------------

  @Test
  fun athkarSettings_defaultsAndCustomTimesPersistAndScheduleWorkManager() = runBlocking {
    val initial = settingsRepo.settingsFlow.first()
    assertTrue(initial.morningAthkarEnabled)
    assertEquals(7, initial.morningAthkarHour)
    assertEquals(0, initial.morningAthkarMinute)
    assertTrue(initial.eveningAthkarEnabled)
    assertEquals(17, initial.eveningAthkarHour)
    assertEquals(0, initial.eveningAthkarMinute)

    settingsRepo.setMorningAthkarSettings(enabled = true, hour = 6, minute = 30)
    settingsRepo.setEveningAthkarSettings(enabled = false, hour = 18, minute = 15)

    val updated = settingsRepo.settingsFlow.first()
    assertTrue(updated.morningAthkarEnabled)
    assertEquals(6, updated.morningAthkarHour)
    assertEquals(30, updated.morningAthkarMinute)
    assertFalse(updated.eveningAthkarEnabled)
    assertEquals(18, updated.eveningAthkarHour)
    assertEquals(15, updated.eveningAthkarMinute)

    PrayerNotificationService.scheduleAthkarReminders(app, updated)
    val morningWork = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.UNIQUE_WORK_MORNING_ATHKAR).get()
    val eveningWork = workManager.getWorkInfosForUniqueWork(PrayerNotificationService.UNIQUE_WORK_EVENING_ATHKAR).get()

    assertEquals(1, morningWork.size)
    assertEquals(WorkInfo.State.ENQUEUED, morningWork.first().state)
    assertTrue(eveningWork.isEmpty() || eveningWork.first().state == WorkInfo.State.CANCELLED)
  }

  @Test
  fun nextDailyOccurrenceMillis_rollsToTomorrowWhenTimePassedToday() {
    val tz = TimeZone.getTimeZone("UTC")
    val calNow = Calendar.getInstance(tz).apply {
      set(2026, Calendar.NOVEMBER, 17, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val morningAt7 = PrayerNotificationService.nextDailyOccurrenceMillis(7, 0, tz, calNow.timeInMillis)
    val eveningAt17 = PrayerNotificationService.nextDailyOccurrenceMillis(17, 0, tz, calNow.timeInMillis)

    val morningCal = Calendar.getInstance(tz).apply { timeInMillis = morningAt7 }
    val eveningCal = Calendar.getInstance(tz).apply { timeInMillis = eveningAt17 }

    assertEquals(18, morningCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(7, morningCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(17, eveningCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(17, eveningCal.get(Calendar.HOUR_OF_DAY))
  }

  @Test
  fun athkarReceiver_postsNotificationRoutingToDhikrScreen() {
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)

    val intent = Intent(app, AzanAlarmReceiver::class.java).apply {
      action = AzanAlarmReceiver.ACTION_MORNING_ATHKAR_ALERT
      putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, AppLanguage.EN.code)
    }
    AzanAlarmReceiver().onReceive(app, intent)

    val posted = shadowNm.allNotifications.firstOrNull {
      it.channelId == AzanNotificationHelper.CHANNEL_ATHKAR
    }
    assertNotNull(posted)
    val pendingIntent = posted!!.contentIntent
    val shadowPending = Shadows.shadowOf(pendingIntent)
    assertEquals(
      AzanNotificationHelper.NAV_DESTINATION_DHIKR,
      shadowPending.savedIntent.getStringExtra(AzanNotificationHelper.EXTRA_NAV_DESTINATION),
    )
    assertEquals(
      "MORNING",
      shadowPending.savedIntent.getStringExtra(AzanNotificationHelper.EXTRA_ATHKAR_PERIOD),
    )
  }

  @Test
  fun settingsDialog_rendersAthkarTogglesAndOpensTimePicker() {
    var morningEnabled by mutableStateOf(true)
    var eveningEnabled by mutableStateOf(true)

    composeRule.setContent {
      NoorAzanTheme {
        CalculationAndSettingsDialog(
          selectedMethod = CalculationMethod.EGYPT,
          selectedAsr = AsrJuristic.STANDARD,
          selectedTheme = ThemeMode.SYSTEM,
          use24Hour = true,
          morningAthkarEnabled = morningEnabled,
          morningAthkarHour = 7,
          morningAthkarMinute = 0,
          eveningAthkarEnabled = eveningEnabled,
          eveningAthkarHour = 17,
          eveningAthkarMinute = 0,
          onMethodChange = {},
          onAsrChange = {},
          onThemeChange = {},
          onUse24HourChange = {},
          onMorningAthkarChange = { en, _, _ -> morningEnabled = en },
          onEveningAthkarChange = { en, _, _ -> eveningEnabled = en },
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("morning_athkar_switch").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("evening_athkar_switch").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("morning_athkar_time_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("athkar_time_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("athkar_time_picker_confirm").performClick()

    composeRule.onNodeWithTag("evening_athkar_switch").performScrollTo().performClick()
    assertFalse(eveningEnabled)
  }

  // ---------------------------------------------------------------------------
  // 4. AR / Camera Visual Qibla Mode
  // ---------------------------------------------------------------------------

  @Test
  fun arQiblaMath_normalizesSignedDeltaAcrossNorthWraparound() {
    assertEquals(10f, ArQiblaMath.signedAzimuthDelta(355f, 5.0), 0.01f)
    assertEquals(-10f, ArQiblaMath.signedAzimuthDelta(5f, 355.0), 0.01f)
    assertEquals(0f, ArQiblaMath.signedAzimuthDelta(135f, 135.0), 0.01f)
    assertTrue(ArQiblaMath.isAligned(deltaDegrees = 3.5f))
    assertFalse(ArQiblaMath.isAligned(deltaDegrees = -12f))
  }

  @Test
  @Config(qualifiers = "w360dp-h740dp")
  fun qiblaScreen_cameraDeniedShowsFallbackAndGrantedShowsArKaabaOverlay() {
    var camGranted by mutableStateOf(false)
    val defaultSettings = UserAppSettings()
    val qiblaExpected = PrayerTimesCalculator.qiblaBearing(
      defaultSettings.activeCity.latitude,
      defaultSettings.activeCity.longitude,
    )
    var compassAzimuth by mutableStateOf((qiblaExpected.toFloat() + 25f) % 360f)

    composeRule.setContent {
      NoorAzanTheme {
        QiblaCompassScreen(
          uiState = PrayerDashboardUiState(settings = defaultSettings),
          compass = CompassReading(azimuthDegrees = compassAzimuth, hasSensor = true),
          hasLocationPermission = true,
          onRequestLocation = {},
          onRefreshGps = {},
          hasCameraPermissionOverride = camGranted,
        )
      }
    }

    // Default 2D compass is shown
    composeRule.onNodeWithTag("qibla_compass_dial").assertIsDisplayed()

    // Toggle to Camera AR with denied permission -> shows smooth permission rationale + 2D fallback
    composeRule.onNodeWithTag("qibla_mode_ar_button").performClick()
    composeRule.onNodeWithTag("qibla_camera_permission_fallback").assertIsDisplayed()
    composeRule.onNodeWithTag("qibla_fallback_2d_button").performClick()
    composeRule.onNodeWithTag("qibla_compass_dial").assertIsDisplayed()

    // Grant camera permission -> AR HUD renders Kaaba indicator & turn hint when off-bearing
    camGranted = true
    composeRule.onNodeWithTag("qibla_mode_ar_button").performClick()
    composeRule.onNodeWithTag("ar_qibla_overlay_container").assertIsDisplayed()
    composeRule.onNodeWithTag("ar_qibla_kaaba_indicator").assertIsDisplayed()
    composeRule.onNodeWithTag("ar_qibla_turn_hint").assertIsDisplayed()

    // Align azimuth with Kaaba bearing -> aligned badge renders
    compassAzimuth = qiblaExpected.toFloat()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ar_qibla_aligned_badge").assertIsDisplayed()
  }
}
