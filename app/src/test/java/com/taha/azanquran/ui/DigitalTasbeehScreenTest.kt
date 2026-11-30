package com.taha.azanquran.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.ui.screens.DailyDhikrScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DigitalTasbeehScreenTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  @Config(qualifiers = "w360dp-h640dp")
  fun phoneTasbeehScreen_tapInterfacePhraseSwitchAndAudioToggle_workCleanly() {
    val dateKey = "2026-11-15"
    var items by mutableStateOf(DailyDhikrEntity.defaultEntriesForDate(dateKey))
    var audioEnabled by mutableStateOf(true)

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
          audioFeedbackEnabled = audioEnabled,
          onToggleAudioFeedback = { audioEnabled = it },
          language = AppLanguage.EN,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_single_column").assertIsDisplayed()
    composeRule.onNodeWithTag("tasbeeh_audio_toggle").assertIsOn()
    composeRule.onNodeWithTag("tasbeeh_active_count", useUnmergedTree = true).assertTextEquals("0")
    composeRule.onNodeWithTag("tasbeeh_active_arabic_phrase").assertTextContains("سُبْحَانَ اللَّهِ")

    // Tap the digital Tasbeeh ring twice
    composeRule.onNodeWithTag("tasbeeh_main_tap_area").performClick()
    composeRule.onNodeWithTag("tasbeeh_main_tap_area").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tasbeeh_active_count", useUnmergedTree = true).assertTextEquals("2")

    // Complete 33 cycle on active dhikr and verify Daily Goal Reached badge appears
    composeRule.onNodeWithTag("tasbeeh_active_inc33_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tasbeeh_active_count", useUnmergedTree = true).assertTextEquals("35")
    composeRule.onNodeWithTag("tasbeeh_active_goal_badge").assertIsDisplayed()

    // Toggle audio feedback off
    composeRule.onNodeWithTag("tasbeeh_audio_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertFalse(audioEnabled)
    composeRule.onNodeWithTag("tasbeeh_audio_toggle").assertIsOff()

    // Switch active phrase to Alhamdulillah
    composeRule.onNodeWithTag("tasbeeh_phrase_chip_alhamdulillah").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tasbeeh_active_arabic_phrase").assertTextContains("الْحَمْدُ لِلَّهِ")
    composeRule.onNodeWithTag("tasbeeh_active_count", useUnmergedTree = true).assertTextEquals("0")
    composeRule.onNodeWithTag("tasbeeh_main_tap_area").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tasbeeh_active_count", useUnmergedTree = true).assertTextEquals("1")

    // Reset active Alhamdulillah count back to 0
    composeRule.onNodeWithTag("tasbeeh_active_reset_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tasbeeh_active_count", useUnmergedTree = true).assertTextEquals("0")
  }

  @Test
  @Config(qualifiers = "w840dp-h600dp")
  fun tabletTasbeehScreen_rendersSideBySideCounterAndGoalsPanes() {
    val dateKey = "2026-11-15"
    var items by mutableStateOf(DailyDhikrEntity.defaultEntriesForDate(dateKey))
    var audioEnabled by mutableStateOf(false)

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
          audioFeedbackEnabled = audioEnabled,
          onToggleAudioFeedback = { audioEnabled = it },
          language = AppLanguage.AR,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("multi_pane_two_pane_row").assertIsDisplayed()
    composeRule.onNodeWithTag("tasbeeh_counter_pane").assertIsDisplayed()
    composeRule.onNodeWithTag("tasbeeh_goals_pane").assertIsDisplayed()

    composeRule.onNodeWithTag("tasbeeh_audio_toggle").assertIsOff().performClick()
    composeRule.waitForIdle()
    assertTrue(audioEnabled)

    // Tap left pane counter and verify right pane daily goal card + total update live
    composeRule.onNodeWithTag("tasbeeh_main_tap_area").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dhikr_screen_total_count").assertTextEquals("1")
    composeRule.onNodeWithTag("dhikr_screen_count_subhanallah").assertTextEquals("1 / 33")
  }

  @Test
  fun settingsRepository_persistsTasbeehAudioFeedbackToggle() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = SettingsRepository(context, db.prayerSettingsDao())
      repo.ensureDefaultsSeeded()

      val initial = repo.settingsFlow.first()
      assertTrue(initial.tasbeehAudioFeedbackEnabled)

      repo.setTasbeehAudioFeedbackEnabled(false)
      assertFalse(repo.settingsFlow.first().tasbeehAudioFeedbackEnabled)

      repo.setTasbeehAudioFeedbackEnabled(true)
      assertTrue(repo.settingsFlow.first().tasbeehAudioFeedbackEnabled)
    } finally {
      db.close()
    }
  }
}
