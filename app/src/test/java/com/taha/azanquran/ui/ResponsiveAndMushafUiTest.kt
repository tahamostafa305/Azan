package com.taha.azanquran.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider

import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranFallbackData
import com.taha.azanquran.sensors.CompassReading
import com.taha.azanquran.ui.components.CalculationAndSettingsDialog
import com.taha.azanquran.ui.components.FullScreenMushafScreen
import com.taha.azanquran.ui.components.MultiPaneLayout
import com.taha.azanquran.ui.screens.MonthlyPrayerCalendarScreen
import com.taha.azanquran.ui.screens.OfflineTravelerScreen
import com.taha.azanquran.ui.screens.PrayersDashboardScreen
import com.taha.azanquran.ui.screens.QiblaCompassScreen
import com.taha.azanquran.ui.screens.QuranScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
import com.taha.azanquran.ui.viewmodel.QuranUiState
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResponsiveAndMushafUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  @Config(qualifiers = "w360dp-h640dp")
  fun multiPaneLayout_phoneWidth_rendersSingleColumn() {
    composeRule.setContent {
      NoorAzanTheme {
        MultiPaneLayout(
          primaryPane = { modifier ->
            Box(modifier = modifier.testTag("test_primary_pane")) {
              Text("Primary")
            }
          },
          secondaryPane = { modifier ->
            Box(modifier = modifier.testTag("test_secondary_pane")) {
              Text("Secondary")
            }
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_single_column").assertIsDisplayed()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertDoesNotExist()
    composeRule.onNodeWithTag("test_primary_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("test_secondary_pane").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun multiPaneLayout_tabletWidth_rendersTwoPaneSideBySide() {
    composeRule.setContent {
      NoorAzanTheme {
        MultiPaneLayout(
          primaryPane = { modifier ->
            Box(modifier = modifier.testTag("test_primary_pane")) {
              Text("Primary")
            }
          },
          secondaryPane = { modifier ->
            Box(modifier = modifier.testTag("test_secondary_pane")) {
              Text("Secondary")
            }
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertIsDisplayed()
    composeRule.onNodeWithTag("multi_pane_single_column").assertDoesNotExist()
    composeRule.onNodeWithTag("test_primary_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("test_secondary_pane").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun tabletDashboard_rendersTwoPaneAndSettingsIcon() {
    val schedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 11,
      day = 15,
      latitude = 30.0444,
      longitude = 31.2357,
      timeZoneId = "Africa/Cairo",
      cityName = "Cairo",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      language = AppLanguage.EN,
    )
    var settingsClicked = false
    val uiState = PrayerDashboardUiState(
      settings = UserAppSettings(),
      schedule = schedule,
      nextPrayer = schedule.entries.first { it.prayer == PrayerName.ASR },
      countdownText = "00:45:10",
      currentGregorianDate = GregorianDate(2026, 11, 15),
      currentHijriDate = HijriDate(1448, 6, 4),
    )

    composeRule.setContent {
      NoorAzanTheme {
        PrayersDashboardScreen(
          uiState = uiState,
          hasLocationPermission = true,
          hasNotificationPermission = true,
          onRequestLocation = {},
          onRequestNotification = {},
          onRefreshGps = {},
          onOpenQibla = {},
          onOpenOffline = {},
          onOpenSettings = { settingsClicked = true },
          onOpenLanguage = {},
          onQuickToggleTheme = {},
          onUpdateReminder = {},
          onApplySoundToAll = { _, _ -> },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_left_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_right_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_settings_button").assertIsDisplayed().performClick()
    assertTrue(settingsClicked)
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun tabletMonthlyCalendarAndQibla_renderTwoPaneLayouts() {
    composeRule.setContent {
      NoorAzanTheme {
        MonthlyPrayerCalendarScreen(
          settings = UserAppSettings(),
          todayDate = GregorianDate(2026, 11, 15),
          onBack = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertIsDisplayed()
    composeRule.onNodeWithTag("monthly_left_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("monthly_calendar_list").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun tabletQibla_rendersCompassAndDetailsSideBySide() {
    val schedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 11,
      day = 15,
      latitude = 30.0444,
      longitude = 31.2357,
      timeZoneId = "Africa/Cairo",
      cityName = "Cairo",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      language = AppLanguage.EN,
    )
    composeRule.setContent {
      NoorAzanTheme {
        QiblaCompassScreen(
          uiState = PrayerDashboardUiState(settings = UserAppSettings(), schedule = schedule),
          compass = CompassReading(azimuthDegrees = 136f, hasSensor = true, needsCalibration = false),
          hasLocationPermission = true,
          onRequestLocation = {},
          onRefreshGps = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertIsDisplayed()
    composeRule.onNodeWithTag("qibla_compass_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("qibla_details_pane").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun tabletOfflineTraveler_rendersCityControlsAndScheduleSideBySide() {
    composeRule.setContent {
      NoorAzanTheme {
        OfflineTravelerScreen(
          activeCity = OfflineCities.all.first(),
          savedCities = emptyList(),
          observeSchedules = { flowOf(emptyList()) },
          onSelectCity = {},
          onCache30Days = {},
          onRemoveCachedCity = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertIsDisplayed()
    composeRule.onNodeWithTag("offline_left_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("offline_right_pane").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun tabletQuranScreen_rendersDirectoryAndDetailSideBySide() {
    val surahOne = QuranFallbackData.offlineFallbackSurah(1, com.taha.azanquran.domain.model.QuranReciter.ALAFASY)!!
    composeRule.setContent {
      NoorAzanTheme {
        QuranScreen(
          uiState = QuranUiState(
            surahs = QuranCatalog.allSurahsMeta,
            filteredSurahs = QuranCatalog.allSurahsMeta,
            selectedSurah = surahOne,
            isMushafMode = true,
          ),
          onSearchChange = {},
          onOpenSurah = { _, _ -> },
          onCloseSurah = {},
          onClearTargetAyah = {},
          onSelectReciter = {},
          onToggleBookmark = {},
          onAdjustFontSize = {},
          onPlaySurahFromStart = {},
          onPlayAyahAt = {},
          onTogglePlayPause = {},
          onPlayNextAyah = {},
          onPlayPreviousAyah = {},
          onStopAudio = {},
          onClearAudioError = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertIsDisplayed()
    composeRule.onNodeWithTag("multi_pane_list_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("multi_pane_detail_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("quran_directory_list").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_page_1").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun tabletQuranScreen_withoutSelectedSurah_rendersEmptyDetailPrompt() {
    composeRule.setContent {
      NoorAzanTheme {
        QuranScreen(
          uiState = QuranUiState(
            surahs = QuranCatalog.allSurahsMeta,
            filteredSurahs = QuranCatalog.allSurahsMeta,
            selectedSurah = null,
          ),
          onSearchChange = {},
          onOpenSurah = { _, _ -> },
          onCloseSurah = {},
          onClearTargetAyah = {},
          onSelectReciter = {},
          onToggleBookmark = {},
          onAdjustFontSize = {},
          onPlaySurahFromStart = {},
          onPlayAyahAt = {},
          onTogglePlayPause = {},
          onPlayNextAyah = {},
          onPlayPreviousAyah = {},
          onStopAudio = {},
          onClearAudioError = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_list_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("multi_pane_detail_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("quran_empty_detail_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("quran_two_pane_continue_button").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w360dp-h640dp")
  fun phoneQuranScreen_withoutSelectedSurah_rendersSingleColumnDirectory() {
    composeRule.setContent {
      NoorAzanTheme {
        QuranScreen(
          uiState = QuranUiState(
            surahs = QuranCatalog.allSurahsMeta,
            filteredSurahs = QuranCatalog.allSurahsMeta,
            selectedSurah = null,
          ),
          onSearchChange = {},
          onOpenSurah = { _, _ -> },
          onCloseSurah = {},
          onClearTargetAyah = {},
          onSelectReciter = {},
          onToggleBookmark = {},
          onAdjustFontSize = {},
          onPlaySurahFromStart = {},
          onPlayAyahAt = {},
          onTogglePlayPause = {},
          onPlayNextAyah = {},
          onPlayPreviousAyah = {},
          onStopAudio = {},
          onClearAudioError = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_single_column").assertIsDisplayed()
    composeRule.onNodeWithTag("quran_directory_list").assertIsDisplayed()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertDoesNotExist()
  }

  @Test
  fun settingsDialog_displaysBatteryReliabilityAnd15mAlertToggles() {
    composeRule.setContent {
      NoorAzanTheme {
        CalculationAndSettingsDialog(
          selectedMethod = CalculationMethod.EGYPT,
          selectedAsr = AsrJuristic.STANDARD,
          selectedTheme = ThemeMode.SYSTEM,
          use24Hour = false,
          isSummerTimeActive = false,
          manualOffsets = emptyMap(),
          flipToSilenceEnabled = true,
          fadeInAzanEnabled = true,
          autoSilentDuringPrayer = false,
          silentDurationMinutes = 20,
          preReminder15mEnabled = true,
          iqamah15mEnabled = true,
          onMethodChange = {},
          onAsrChange = {},
          onThemeChange = {},
          onUse24HourChange = {},
          onSummerTimeChange = {},
          onManualOffsetChange = { _, _ -> },
          onKhushuChange = { _, _, _, _ -> },
          onPreReminder15mChange = {},
          onIqamah15mChange = {},
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("pre_reminder_15m_switch").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("iqamah_15m_switch").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("battery_reliability_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("open_battery_settings_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun quranDirectory_and_mushafReader_render114Surahs30JuzAndMushafPage() {
    assertEquals(114, QuranCatalog.allSurahsMeta.size)
    assertEquals(30, QuranCatalog.juzIndex.size)

    val surahOne = QuranFallbackData.offlineFallbackSurah(1, com.taha.azanquran.domain.model.QuranReciter.ALAFASY)!!
    composeRule.setContent {
      NoorAzanTheme {
        QuranScreen(
          uiState = QuranUiState(
            surahs = QuranCatalog.allSurahsMeta,
            filteredSurahs = QuranCatalog.allSurahsMeta,
            selectedSurah = surahOne,
            isMushafMode = true,
            isMushafParchmentPaper = true,
          ),
          onSearchChange = {},
          onOpenSurah = { _, _ -> },
          onCloseSurah = {},
          onClearTargetAyah = {},
          onSelectReciter = {},
          onToggleBookmark = {},
          onAdjustFontSize = {},
          onPlaySurahFromStart = {},
          onPlayAyahAt = {},
          onTogglePlayPause = {},
          onPlayNextAyah = {},
          onPlayPreviousAyah = {},
          onStopAudio = {},
          onClearAudioError = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mode_mushaf_chip").assertIsDisplayed()
    composeRule.onNodeWithTag("mode_ayah_list_chip").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_paper_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_page_1").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_reader_list").performScrollToNode(hasTestTag("mushaf_next_surah_button"))
    composeRule.onNodeWithTag("mushaf_next_surah_button").assertIsDisplayed()
  }

  @Test
  fun quranDirectory_renders114Surahs_fullScreenMushafButton_and_30JuzTab() {
    var activeTab = 0
    var fullScreenOpenedPage: Int? = null
    composeRule.setContent {
      NoorAzanTheme {
        QuranScreen(
          uiState = QuranUiState(
            surahs = QuranCatalog.allSurahsMeta,
            filteredSurahs = QuranCatalog.allSurahsMeta,
            directoryTab = 1,
            lastPageNumber = 293,
          ),
          onSearchChange = {},
          onOpenSurah = { _, _ -> },
          onCloseSurah = {},
          onClearTargetAyah = {},
          onSelectReciter = {},
          onToggleBookmark = {},
          onAdjustFontSize = {},
          onPlaySurahFromStart = {},
          onPlayAyahAt = {},
          onTogglePlayPause = {},
          onPlayNextAyah = {},
          onPlayPreviousAyah = {},
          onStopAudio = {},
          onClearAudioError = {},
          onSelectDirectoryTab = { activeTab = it },
          onOpenFullScreenMushaf = { fullScreenOpenedPage = it },
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("open_fullscreen_mushaf_button").assertIsDisplayed().performClick()
    assertEquals(293, fullScreenOpenedPage)
    composeRule.onNodeWithTag("quran_directory_list").performScrollToNode(hasTestTag("tab_surahs"))
    composeRule.onNodeWithTag("tab_surahs").assertIsDisplayed().performClick()
    assertEquals(0, activeTab)
    composeRule.onNodeWithTag("tab_juz").assertIsDisplayed()
    composeRule.onNodeWithTag("quran_directory_list").performScrollToNode(hasTestTag("juz_row_1"))
    composeRule.onNodeWithTag("juz_row_1").assertIsDisplayed()
  }

  @Test
  fun fullScreenMushafScreen_rendersAuthenticPage_togglesBars_andOpensIndexSheet() {
    var jumpedSurah: Int? = null
    var bookmarkedPage: Int? = null
    var closed = false

    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = 1,
          surahs = QuranCatalog.allSurahsMeta,
          bookmarks = emptyList(),
          arabicFontSizeSp = 28f,
          isParchmentPaper = true,
          selectedReciter = com.taha.azanquran.domain.model.QuranReciter.ALAFASY,
          playbackState = QuranPlaybackState(),
          onPageChanged = {},
          onSelectSurahForPage = { jumpedSurah = it },
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = { bookmarkedPage = it },
          onTogglePaperTheme = {},
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = { closed = true },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_mushaf_container").assertIsDisplayed()
    composeRule.waitUntil(timeoutMillis = 5_000L) {
      runCatching {
        composeRule.onNodeWithTag("mushaf_fs_page_1").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    composeRule.onNodeWithTag("mushaf_fs_page_1").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_page_header_1").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_surah_banner_1").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_top_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_bottom_bar").assertIsDisplayed()

    // Tap page to hide overlay controls
    composeRule.onNodeWithTag("mushaf_fs_page_1").performClick()
    composeRule.mainClock.advanceTimeBy(500)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_fs_top_bar").assertDoesNotExist()

    // Tap again to restore overlay controls
    composeRule.onNodeWithTag("mushaf_fs_page_1").performClick()
    composeRule.mainClock.advanceTimeBy(500)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_fs_top_bar").assertIsDisplayed()

    // Toggle page bookmark
    composeRule.onNodeWithTag("mushaf_fs_bookmark_button").performClick()
    assertEquals(1, bookmarkedPage)

    // Open Index Sheet via Overflow menu, search for Surah 114 (An-Naas), and select it
    composeRule.onNodeWithTag("mushaf_fs_overflow_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_fs_index_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_index_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_index_search").performTextInput("114")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_index_surah_114").assertIsDisplayed().performClick()
    assertEquals(114, jumpedSurah)

    // Open and close Voice Recitation Coach from overflow menu
    composeRule.onNodeWithTag("mushaf_fs_overflow_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_fs_voice_coach_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_voice_coach_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_overflow_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_fs_voice_coach_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_voice_coach_bar").assertDoesNotExist()

    composeRule.onNodeWithTag("mushaf_fs_close_button").performClick()
    assertTrue(closed)
  }

  @Test
  fun fullScreenMushafScreen_showsFirstTimeTafsirHint_dismissesAndTapDoesNotOpenTafsir() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences("taha_mushaf_hints", Context.MODE_PRIVATE)
    prefs.edit().clear().commit()

    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = 1,
          surahs = QuranCatalog.allSurahsMeta,
          bookmarks = emptyList(),
          arabicFontSizeSp = 28f,
          isParchmentPaper = true,
          selectedReciter = com.taha.azanquran.domain.model.QuranReciter.ALAFASY,
          playbackState = QuranPlaybackState(),
          onPageChanged = {},
          onSelectSurahForPage = {},
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = {},
          onTogglePaperTheme = {},
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.waitUntil(timeoutMillis = 5_000L) {
      runCatching {
        composeRule.onNodeWithTag("mushaf_fs_page_1").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }

    // First-time Tafsir long-press hint banner renders
    composeRule.onNodeWithTag("mushaf_tafsir_long_press_hint").assertIsDisplayed()

    // Regular tap on the Mushaf page must NOT open the Tafsir sheet
    composeRule.onNodeWithTag("mushaf_fs_page_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_tafsir_sheet").assertDoesNotExist()

    // Dismissing the hint hides it and persists the seen flag
    composeRule.onNodeWithTag("mushaf_tafsir_hint_dismiss").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_tafsir_long_press_hint").assertDoesNotExist()
    assertTrue(prefs.getBoolean("tafsir_long_press_hint_seen", false))
  }

  @Test
  @Config(qualifiers = "w360dp-h800dp-xhdpi")
  fun fullScreenMushafToolbar_at360dpPhoneWidth_meets48dpTargetsAndReadableTitle() {
    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = 1,
          surahs = QuranCatalog.allSurahsMeta,
          bookmarks = emptyList(),
          arabicFontSizeSp = 28f,
          isParchmentPaper = true,
          selectedReciter = com.taha.azanquran.domain.model.QuranReciter.ALAFASY,
          playbackState = QuranPlaybackState(),
          onPageChanged = {},
          onSelectSurahForPage = {},
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = {},
          onTogglePaperTheme = {},
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = {},
        )
      }
    }

    composeRule.waitForIdle()

    // All visible toolbar buttons must be >= 48dp x 48dp
    val visibleButtons = listOf(
      "mushaf_fs_close_button",
      "mushaf_wbw_mode_toggle",
      "mushaf_fs_bookmark_button",
      "mushaf_fs_overflow_button",
    )
    visibleButtons.forEach { tag ->
      val node = composeRule.onNodeWithTag(tag).assertIsDisplayed()
      val bounds = node.getUnclippedBoundsInRoot()
      assertTrue(
        "Expected $tag width >= 48.dp but was ${bounds.width}",
        bounds.width >= 48.dp,
      )
      assertTrue(
        "Expected $tag height >= 48.dp but was ${bounds.height}",
        bounds.height >= 48.dp,
      )
    }

    // Surah title must have comfortable width (>= 120dp) on a 360dp phone
    val titleBounds = composeRule.onNodeWithTag("mushaf_fs_surah_title")
      .assertIsDisplayed()
      .getUnclippedBoundsInRoot()
    assertTrue(
      "Expected surah title width >= 120.dp on 360dp phone, but was ${titleBounds.width}",
      titleBounds.width >= 120.dp,
    )

    // Moved actions are not cluttering the bar directly; tapping overflow reveals them
    composeRule.onNodeWithTag("mushaf_fs_overflow_menu").assertDoesNotExist()
    composeRule.onNodeWithTag("mushaf_fs_overflow_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_fs_overflow_menu").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_index_button").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_search_button").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_audio_manager_button").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_voice_coach_button").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_theme_classic_cream").assertIsDisplayed()
  }
}
