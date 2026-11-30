package com.taha.azanquran.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.DailyDhikrRepository
import com.taha.azanquran.data.local.DhikrDailyHistoryRow
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.ui.components.DhikrProgressCalculator
import com.taha.azanquran.ui.components.MonthlyConsistencyCalculator
import com.taha.azanquran.ui.screens.DailyDhikrScreen
import com.taha.azanquran.ui.screens.MonthlyPrayerCalendarScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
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
class CalendarConsistencyAndTasbeehGoalsTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun monthlyConsistencyCalculator_computesCurrentHistoricalAndFutureMonthsAccurately() {
    val today = GregorianDate(2026, 11, 10)
    val logs = listOf(
      WorshipLog(dateKey = "2026-11-01", fajrDone = true, dhuhrDone = true, asrDone = true, maghribDone = true, ishaDone = true),
      WorshipLog(dateKey = "2026-11-02", fajrDone = true, dhuhrDone = true, asrDone = true, maghribDone = true, ishaDone = true),
      WorshipLog(dateKey = "2026-11-03", fajrDone = true, dhuhrDone = false, asrDone = true, maghribDone = true, ishaDone = false),
      WorshipLog(dateKey = "2026-11-05", fajrDone = true, dhuhrDone = true, asrDone = true, maghribDone = true, ishaDone = true),
      // Historical month October log
      WorshipLog(dateKey = "2026-10-15", fajrDone = true, dhuhrDone = true, asrDone = true, maghribDone = true, ishaDone = true),
    )

    // Current month (10 elapsed days => 50 possible prayers; 5+5+3+5 = 18 completed => 36%)
    val current = MonthlyConsistencyCalculator.compute(
      year = 2026,
      month = 11,
      daysInMonth = 30,
      todayDate = today,
      logs = logs,
    )
    assertFalse(current.isFutureMonth)
    assertEquals(10, current.elapsedDays)
    assertEquals(18, current.totalPrayersCompleted)
    assertEquals(50, current.totalPossiblePrayers)
    assertEquals(36, current.consistencyPercent)
    assertEquals(3, current.perfectDaysCount)
    assertEquals(3, current.bestStreakInMonth)
    assertEquals(4, current.prayerCounts[PrayerName.FAJR])
    assertEquals(3, current.prayerCounts[PrayerName.DHUHR])

    // Historical month October (31 full days => 155 possible prayers; 5 completed)
    val past = MonthlyConsistencyCalculator.compute(
      year = 2026,
      month = 10,
      daysInMonth = 31,
      todayDate = today,
      logs = logs,
    )
    assertFalse(past.isFutureMonth)
    assertEquals(31, past.elapsedDays)
    assertEquals(5, past.totalPrayersCompleted)
    assertEquals(155, past.totalPossiblePrayers)
    assertEquals(1, past.perfectDaysCount)

    // Future month December
    val future = MonthlyConsistencyCalculator.compute(
      year = 2026,
      month = 12,
      daysInMonth = 31,
      todayDate = today,
      logs = logs,
    )
    assertTrue(future.isFutureMonth)
    assertEquals(0, future.elapsedDays)
    assertEquals(0, future.consistencyPercent)
  }

  @Test
  fun monthlyPrayerCalendar_displaysConsistencyCardAndAllowsInteractivePrayerLogging() {
    val today = GregorianDate(2026, 11, 5)
    var logs by mutableStateOf(
      listOf(
        WorshipLog(dateKey = "2026-11-01", fajrDone = true, dhuhrDone = true, asrDone = true, maghribDone = true, ishaDone = true),
      )
    )
    val settings = UserAppSettings(
      language = AppLanguage.EN,
      calculationMethod = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
    )

    composeRule.setContent {
      NoorAzanTheme {
        MonthlyPrayerCalendarScreen(
          settings = settings,
          todayDate = today,
          worshipLogs = logs,
          onTogglePrayerForDate = { dateKey, prayer ->
            val current = logs.firstOrNull { it.dateKey == dateKey } ?: WorshipLog(dateKey = dateKey)
            val updated = when (prayer) {
              PrayerName.FAJR -> current.copy(fajrDone = !current.fajrDone)
              PrayerName.DHUHR -> current.copy(dhuhrDone = !current.dhuhrDone)
              PrayerName.ASR -> current.copy(asrDone = !current.asrDone)
              PrayerName.MAGHRIB -> current.copy(maghribDone = !current.maghribDone)
              PrayerName.ISHA -> current.copy(ishaDone = !current.ishaDone)
              PrayerName.SUNRISE -> current
            }
            logs = logs.filterNot { it.dateKey == dateKey } + updated
          },
          onMarkAllPrayersForDate = { dateKey ->
            val current = logs.firstOrNull { it.dateKey == dateKey } ?: WorshipLog(dateKey = dateKey)
            val updated = current.copy(
              fajrDone = true,
              dhuhrDone = true,
              asrDone = true,
              maghribDone = true,
              ishaDone = true,
            )
            logs = logs.filterNot { it.dateKey == dateKey } + updated
          },
          onBack = {},
        )
      }
    }

    composeRule.waitForIdle()
    // 5 elapsed days => 25 possible prayers; 5 logged => 20%
    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_consistency_card"))
    composeRule.onNodeWithTag("monthly_consistency_percent").assertTextContains("20%")
    composeRule.onNodeWithTag("monthly_consistency_logged").assertTextContains("5/25")
    composeRule.onNodeWithTag("monthly_consistency_perfect").assertTextContains("1")

    // Select day 2 (historical) and mark all 5/5 prayers
    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_calendar_grid"))
    composeRule.onNodeWithTag("calendar_day_2").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_selected_day_card"))
    composeRule.onNodeWithTag("calendar_mark_all_prayers_button").performClick()
    composeRule.waitForIdle()

    // Now 10/25 = 40%, 2 perfect days, 2d streak
    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_consistency_card"))
    composeRule.onNodeWithTag("monthly_consistency_percent").assertTextContains("40%")
    composeRule.onNodeWithTag("monthly_consistency_logged").assertTextContains("10/25")
    composeRule.onNodeWithTag("monthly_consistency_perfect").assertTextContains("2")
    composeRule.onNodeWithTag("monthly_consistency_streak").assertTextContains("2d")

    // Navigate to next month (December 2026 - future) and verify future preview indicator
    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_calendar_navigator"))
    composeRule.onNodeWithTag("monthly_next_month").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("monthly_calendar_list")
      .performScrollToNode(hasTestTag("monthly_consistency_card"))
    composeRule.onNodeWithTag("monthly_consistency_percent").assertTextContains("—")
  }

  @Test
  fun dhikrProgressCalculator_computesRangeMetricsAndGoalStreakCorrectly() {
    val history = listOf(
      DhikrDailyHistoryRow("2026-11-12", totalCount = 120, totalTarget = 100, completedGoals = 5, totalGoals = 5),
      DhikrDailyHistoryRow("2026-11-13", totalCount = 150, totalTarget = 100, completedGoals = 5, totalGoals = 5),
      DhikrDailyHistoryRow("2026-11-14", totalCount = 100, totalTarget = 100, completedGoals = 5, totalGoals = 5),
      DhikrDailyHistoryRow("2026-11-15", totalCount = 40, totalTarget = 100, completedGoals = 1, totalGoals = 5),
    )

    // Today has live total 110 (beats 100 goal) => 4 consecutive goal days
    val summary7 = DhikrProgressCalculator.compute(
      historyRows = history,
      todayDateKey = "2026-11-15",
      todayTotal = 110,
      dailyGoal = 100,
      rangeDays = 7,
    )
    assertEquals(7, summary7.points.size)
    assertEquals(480, summary7.periodTotal)
    assertEquals(120, summary7.dailyAverage)
    assertEquals(4, summary7.goalMetDays)
    assertEquals(4, summary7.currentGoalStreak)

    // If today is still at 40 (< 100), streak preserves yesterday's 3-day active streak
    val summaryInProgress = DhikrProgressCalculator.compute(
      historyRows = history,
      todayDateKey = "2026-11-15",
      todayTotal = 40,
      dailyGoal = 100,
      rangeDays = 30,
    )
    assertEquals(30, summaryInProgress.points.size)
    assertEquals(3, summaryInProgress.goalMetDays)
    assertEquals(3, summaryInProgress.currentGoalStreak)
  }

  @Test
  fun dailyDhikrRepositoryAndSettings_persistCustomTargetsCustomPhrasesAndDailyHistory() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dhikrRepo = DailyDhikrRepository(db.dailyDhikrDao())
      val settingsRepo = SettingsRepository(context, db.prayerSettingsDao())
      settingsRepo.ensureDefaultsSeeded()

      // Persist overall daily Dhikr goal
      settingsRepo.setDailyDhikrGoal(500)
      assertEquals(500, settingsRepo.settingsFlow.first().dailyDhikrGoal)

      // Seed two dates and increment counts
      dhikrRepo.ensureDateSeeded("2026-11-14")
      dhikrRepo.ensureDateSeeded("2026-11-15")
      val day1Items = dhikrRepo.observeDailyDhikr("2026-11-14").first()
      val day2Items = dhikrRepo.observeDailyDhikr("2026-11-15").first()

      dhikrRepo.increment(day1Items.first(), 100)
      dhikrRepo.increment(day2Items.first(), 66)

      // Update per-phrase target count
      dhikrRepo.updateTarget(day2Items.first(), 99)
      val updatedDay2 = dhikrRepo.observeDailyDhikr("2026-11-15").first()
      assertEquals(99, updatedDay2.first { it.id == day2Items.first().id }.targetCount)

      // Add custom Dhikr phrase with custom goal
      dhikrRepo.addCustomDhikr(
        dateKey = "2026-11-15",
        arabicPhrase = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        transliteration = "Hawqala",
        targetCount = 100,
      )
      val withCustom = dhikrRepo.observeDailyDhikr("2026-11-15").first()
      assertTrue(withCustom.any { it.transliteration == "Hawqala" && it.targetCount == 100 })

      // Verify multi-day history aggregation
      val history = dhikrRepo.observeDailyHistory(30).first()
      assertEquals(100, history.first { it.dateKey == "2026-11-14" }.totalCount)
      assertEquals(66, history.first { it.dateKey == "2026-11-15" }.totalCount)
    } finally {
      db.close()
    }
  }

  @Test
  @Config(qualifiers = "w360dp-h640dp")
  fun dailyDhikrScreen_displaysProgressOverTimeCardTogglesRangeAndExposesGoalActions() {
    val dateKey = "2026-11-15"
    var items by mutableStateOf(DailyDhikrEntity.defaultEntriesForDate(dateKey))
    val overallGoal by mutableIntStateOf(300)
    val history = listOf(
      DhikrDailyHistoryRow("2026-11-13", totalCount = 320, totalTarget = 266, completedGoals = 5, totalGoals = 5),
      DhikrDailyHistoryRow("2026-11-14", totalCount = 280, totalTarget = 266, completedGoals = 5, totalGoals = 5),
    )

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
          language = AppLanguage.EN,
          dailyDhikrGoal = overallGoal,
          dhikrHistory = history,
          onUpdateOverallGoal = {},
          onUpdatePhraseTarget = { _, _ -> },
          onAddCustomDhikr = { _, _, _ -> },
        )
      }
    }

    composeRule.waitForIdle()

    // 1. Verify custom daily goal is shown alongside edit button
    composeRule.onNodeWithTag("daily_dhikr_screen_list")
      .performScrollToNode(hasTestTag("dhikr_edit_overall_goal_button"))
    composeRule.onNodeWithTag("dhikr_screen_daily_goal").assertTextContains("300", substring = true)
    composeRule.onNodeWithTag("dhikr_edit_overall_goal_button").assertIsDisplayed()

    // 2. Verify Progress Over Time card and switch between 7-Day and 30-Day history views
    composeRule.onNodeWithTag("daily_dhikr_screen_list")
      .performScrollToNode(hasTestTag("tasbeeh_progress_history_card"))
    composeRule.onNodeWithTag("tasbeeh_progress_history_card").assertIsDisplayed()
    composeRule.onNodeWithTag("dhikr_history_period_total").assertTextContains("600", substring = true)
    composeRule.onNodeWithTag("dhikr_history_range_30").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dhikr_history_goals_met").assertTextContains("/30", substring = true)

    // 3. Verify per-phrase edit goal button and add custom dhikr button are displayed
    composeRule.onNodeWithTag("daily_dhikr_screen_list")
      .performScrollToNode(hasTestTag("dhikr_add_custom_button"))
    composeRule.onNodeWithTag("dhikr_add_custom_button").assertIsDisplayed()
    composeRule.onNodeWithTag("daily_dhikr_screen_list")
      .performScrollToNode(hasTestTag("dhikr_edit_target_subhanallah"))
    composeRule.onNodeWithTag("dhikr_edit_target_subhanallah").assertIsDisplayed()
  }

  @Test
  fun editDhikrGoalDialog_selectsPresetAndSavesNewGoal() {
    var savedGoal = 0
    var dismissed = false
    composeRule.setContent {
      NoorAzanTheme {
        com.taha.azanquran.ui.components.EditDhikrGoalDialog(
          title = "Set Daily Dhikr Goal",
          currentGoal = 266,
          presets = listOf(100, 266, 300, 500, 1000),
          language = AppLanguage.EN,
          onSave = { savedGoal = it },
          onDismiss = { dismissed = true },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dhikr_goal_preset_300").performClick()
    composeRule.onNodeWithTag("dhikr_goal_save_button").performClick()
    composeRule.waitForIdle()
    assertEquals(300, savedGoal)
    assertTrue(dismissed)
  }

  @Test
  fun addCustomDhikrDialog_createsCustomPhraseWithTarget() {
    var savedArabic = ""
    var savedLabel = ""
    var savedTarget = 0
    composeRule.setContent {
      NoorAzanTheme {
        com.taha.azanquran.ui.components.AddCustomDhikrDialog(
          language = AppLanguage.EN,
          onAdd = { ar, lbl, target ->
            savedArabic = ar
            savedLabel = lbl
            savedTarget = target
          },
          onDismiss = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("custom_dhikr_phrase_input").performTextInput("حَسْبُنَا اللَّهُ")
    composeRule.onNodeWithTag("custom_dhikr_label_input").performTextInput("Hasbunallah")
    composeRule.onNodeWithTag("custom_dhikr_target_100").performClick()
    composeRule.onNodeWithTag("custom_dhikr_save_button").performClick()
    composeRule.waitForIdle()
    assertEquals("حَسْبُنَا اللَّهُ", savedArabic)
    assertEquals("Hasbunallah", savedLabel)
    assertEquals(100, savedTarget)
  }
}
