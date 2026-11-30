package com.taha.azanquran.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.audio.TasbeehHapticEngine
import com.taha.azanquran.audio.TasbeehHapticIntensity
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.QuranRepository
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSurahContent
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.ui.components.CurrentReadingPosition
import com.taha.azanquran.ui.components.QuranBookmarksModalSheet
import com.taha.azanquran.ui.components.SurahDirectoryContent
import com.taha.azanquran.ui.screens.DailyDhikrScreen
import com.taha.azanquran.ui.screens.QuranScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.viewmodel.QuranUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranBookmarksAndTasbeehHapticsTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun quranRepository_savesObservesAndDeletesBookmarksInRoom() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = QuranRepository(db.quranDao(), context)

      val added1 = repo.toggleBookmark(
        surahNumber = 2,
        ayahNumber = 255,
        surahName = "Al-Baqarah",
        arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
        pageNumber = 42,
      )
      val added2 = repo.toggleBookmark(
        surahNumber = 18,
        ayahNumber = 10,
        surahName = "Al-Kahf",
        arabicText = "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً",
        pageNumber = 294,
      )
      assertTrue(added1)
      assertTrue(added2)

      val saved = repo.observeBookmarks().first()
      assertEquals(2, saved.size)
      assertTrue(saved.any { it.surahNumber == 2 && it.ayahNumber == 255 && it.pageNumber == 42 })
      assertTrue(saved.any { it.surahNumber == 18 && it.ayahNumber == 10 && it.pageNumber == 294 })

      repo.deleteBookmark(18, 10)
      val remaining = repo.observeBookmarks().first()
      assertEquals(1, remaining.size)
      assertEquals(2, remaining.first().surahNumber)
      assertEquals(255, remaining.first().ayahNumber)
    } finally {
      db.close()
    }
  }

  @Test
  fun quranDirectory_bookmarksTabDisplaysSavedLocationsJumpsAndDeletes() {
    var directoryTab by mutableIntStateOf(0)
    var bookmarks by mutableStateOf(
      listOf(
        QuranBookmark(
          surahNumber = 2,
          ayahNumber = 255,
          surahName = "Al-Baqarah",
          arabicSnippet = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
          savedAtMillis = 1_700_000_000_000L,
          pageNumber = 42,
        ),
        QuranBookmark(
          surahNumber = 18,
          ayahNumber = 10,
          surahName = "Al-Kahf",
          arabicSnippet = "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً",
          savedAtMillis = 1_700_000_100_000L,
          pageNumber = 294,
        ),
      )
    )
    var openedTarget: Pair<Int, Int?>? = null

    composeRule.setContent {
      NoorAzanTheme {
        SurahDirectoryContent(
          uiState = QuranUiState(
            surahs = QuranCatalog.allSurahsMeta,
            filteredSurahs = QuranCatalog.allSurahsMeta,
            bookmarks = bookmarks,
            directoryTab = directoryTab,
          ),
          onSearchChange = {},
          onOpenSurah = { surah, ayah -> openedTarget = surah to ayah },
          onOpenJuz = {},
          onSelectReciter = {},
          onSelectDirectoryTab = { directoryTab = it },
          language = AppLanguage.EN,
          onDeleteBookmark = { bm ->
            bookmarks = bookmarks.filterNot { it.surahNumber == bm.surahNumber && it.ayahNumber == bm.ayahNumber }
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quran_directory_list")
      .performScrollToNode(hasTestTag("tab_bookmarks"))
    composeRule.onNodeWithTag("tab_bookmarks").performClick()
    composeRule.waitForIdle()

    // Both saved bookmark cards render in the Bookmarks tab
    composeRule.onNodeWithTag("quran_directory_list")
      .performScrollToNode(hasTestTag("saved_bookmark_item_2_255"))
    composeRule.onNodeWithTag("saved_bookmark_item_2_255").assertIsDisplayed().performClick()
    assertEquals(2 to 255, openedTarget)

    // Delete both bookmarks and confirm empty state appears
    composeRule.onNodeWithTag("quran_directory_list")
      .performScrollToNode(hasTestTag("delete_bookmark_18_10"))
    composeRule.onNodeWithTag("delete_bookmark_18_10").performClick()
    composeRule.waitForIdle()
    assertEquals(1, bookmarks.size)

    composeRule.onNodeWithTag("quran_directory_list")
      .performScrollToNode(hasTestTag("delete_bookmark_2_255"))
    composeRule.onNodeWithTag("delete_bookmark_2_255").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quran_directory_list")
      .performScrollToNode(hasTestTag("quran_bookmarks_empty_state"))
    composeRule.onNodeWithTag("quran_bookmarks_empty_state").assertIsDisplayed()
  }

  @Test
  fun quranSurahReader_savesCurrentPositionAndBookmarksSheetJumpsToSavedLocation() {
    val fatihahMeta = requireNotNull(QuranCatalog.surahByNumber(1))
    val sampleSurah = QuranSurahContent(
      meta = fatihahMeta,
      ayahs = listOf(
        QuranAyah(1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "In the name of Allah", "", 1, 1),
        QuranAyah(2, 2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "All praise is due to Allah", "", 1, 1),
      ),
      reciter = QuranReciter.ALAFASY,
      translationEdition = "en.sahih",
      isOfflineCached = true,
    )
    var toggledAyah: QuranAyah? = null

    composeRule.setContent {
      NoorAzanTheme {
        QuranScreen(
          uiState = QuranUiState(
            surahs = QuranCatalog.allSurahsMeta,
            filteredSurahs = QuranCatalog.allSurahsMeta,
            selectedSurah = sampleSurah,
            isMushafMode = false,
            bookmarks = listOf(
              QuranBookmark(
                surahNumber = 36,
                ayahNumber = 1,
                surahName = "Ya-Sin",
                arabicSnippet = "يس",
                savedAtMillis = 1_700_000_200_000L,
                pageNumber = 440,
              )
            ),
          ),
          onSearchChange = {},
          onOpenSurah = { _, _ -> },
          onCloseSurah = {},
          onClearTargetAyah = {},
          onSelectReciter = {},
          onToggleBookmark = { toggledAyah = it },
          onAdjustFontSize = {},
          onPlaySurahFromStart = {},
          onPlayAyahAt = {},
          onTogglePlayPause = {},
          onPlayNextAyah = {},
          onPlayPreviousAyah = {},
          onStopAudio = {},
          onClearAudioError = {},
          language = AppLanguage.EN,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("surah_save_position_bookmark").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertEquals(1, toggledAyah?.numberInSurah)
    composeRule.onNodeWithTag("surah_open_bookmarks_sheet").assertIsDisplayed()
  }

  @Test
  fun quranBookmarksModalSheet_savesCurrentPositionSelectsAndDeletesBookmark() {
    var savedCurrent = false
    var selectedBookmark: QuranBookmark? = null
    var deletedBookmark: QuranBookmark? = null
    val savedList = listOf(
      QuranBookmark(
        surahNumber = 2,
        ayahNumber = 255,
        surahName = "Al-Baqarah",
        arabicSnippet = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ",
        savedAtMillis = 1_700_000_300_000L,
        pageNumber = 42,
      )
    )

    composeRule.setContent {
      NoorAzanTheme {
        QuranBookmarksModalSheet(
          bookmarks = savedList,
          currentPosition = CurrentReadingPosition(
            surahNumber = 67,
            surahEnglishName = "Al-Mulk",
            surahArabicName = "الملك",
            ayahNumber = 1,
            pageNumber = 562,
            arabicSnippet = "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ",
            isBookmarked = false,
          ),
          language = AppLanguage.EN,
          onSaveCurrentPosition = { savedCurrent = true },
          onSelectBookmark = { selectedBookmark = it },
          onDeleteBookmark = { deletedBookmark = it },
          onDismiss = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("quran_bookmarks_sheet_count").assertTextContains("1")
    composeRule.onNodeWithTag("bookmarks_sheet_save_current_btn").performClick()
    assertTrue(savedCurrent)

    composeRule.onNodeWithTag("delete_bookmark_2_255").performClick()
    assertEquals(255, deletedBookmark?.ayahNumber)

    composeRule.onNodeWithTag("saved_bookmark_item_2_255").performClick()
    assertEquals(2, selectedBookmark?.surahNumber)
    assertEquals(255, selectedBookmark?.ayahNumber)
  }

  @Test
  fun settingsRepositoryAndHapticEngine_persistHapticPreferencesAndTriggerSafely() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = SettingsRepository(context, db.prayerSettingsDao())
      repo.ensureDefaultsSeeded()

      val initial = repo.settingsFlow.first()
      assertTrue(initial.tasbeehHapticFeedbackEnabled)
      assertEquals("MEDIUM", initial.tasbeehHapticIntensity)

      repo.setTasbeehHapticFeedbackEnabled(false)
      repo.setTasbeehHapticIntensity("STRONG")
      val updated = repo.settingsFlow.first()
      assertFalse(updated.tasbeehHapticFeedbackEnabled)
      assertEquals("STRONG", updated.tasbeehHapticIntensity)

      // Invalid intensity falls back to MEDIUM
      repo.setTasbeehHapticIntensity("INVALID")
      assertEquals("MEDIUM", repo.settingsFlow.first().tasbeehHapticIntensity)

      // Exercise all haptic engine patterns across intensities safely
      val engine = TasbeehHapticEngine(context)
      TasbeehHapticIntensity.entries.forEach { level ->
        engine.performCountTap(level)
        engine.performCycleMilestone(level)
        engine.performGoalCompleted(level)
      }
      engine.performResetTick()
    } finally {
      db.close()
    }
  }

  @Test
  @Config(qualifiers = "w360dp-h640dp")
  fun dailyDhikrScreen_togglesHapticFeedbackAndSelectsIntensityOnCount() {
    val dateKey = "2026-11-15"
    var items by mutableStateOf(DailyDhikrEntity.defaultEntriesForDate(dateKey))
    var hapticEnabled by mutableStateOf(true)
    var hapticIntensity by mutableStateOf("MEDIUM")

    composeRule.setContent {
      NoorAzanTheme {
        DailyDhikrScreen(
          dhikrItems = items,
          todayTotal = items.sumOf { it.count },
          todayDateKey = dateKey,
          onIncrement = { entry, delta ->
            items = items.map { if (it.id == entry.id) it.copy(count = it.count + delta) else it }
          },
          onReset = { entry ->
            items = items.map { if (it.id == entry.id) it.copy(count = 0) else it }
          },
          hapticFeedbackEnabled = hapticEnabled,
          onToggleHapticFeedback = { hapticEnabled = it },
          hapticIntensity = hapticIntensity,
          onSelectHapticIntensity = { hapticIntensity = it },
          language = AppLanguage.EN,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tasbeeh_haptic_toggle").assertIsOn()
    composeRule.onNodeWithTag("tasbeeh_haptic_intensity_strong").performClick()
    composeRule.waitForIdle()
    assertEquals("STRONG", hapticIntensity)

    // Tap counter button with strong haptic enabled
    composeRule.onNodeWithTag("daily_dhikr_screen_list")
      .performScrollToNode(hasTestTag("tasbeeh_main_tap_area"))
    composeRule.onNodeWithTag("tasbeeh_main_tap_area").performClick()
    composeRule.waitForIdle()
    assertEquals(1, items.first().count)

    // Toggle haptic feedback off
    composeRule.onNodeWithTag("daily_dhikr_screen_list")
      .performScrollToNode(hasTestTag("tasbeeh_haptic_toggle"))
    composeRule.onNodeWithTag("tasbeeh_haptic_toggle").performClick()
    composeRule.waitForIdle()
    assertFalse(hapticEnabled)
    composeRule.onNodeWithTag("tasbeeh_haptic_toggle").assertIsOff()
  }
}
