package com.taha.azanquran.data.local

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.ui.components.DailyDhikrSection
import com.taha.azanquran.ui.screens.DailyDhikrScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyDhikrRoomTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var db: NoorAzanDatabase
  private lateinit var dao: DailyDhikrDao
  private lateinit var repository: DailyDhikrRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = db.dailyDhikrDao()
    repository = DailyDhikrRepository(dao)
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun dailyDhikrRepository_seedsIncrementsAndResetsCountsInRoom() = runBlocking {
    val dateKey = "2026-11-15"
    repository.ensureDateSeeded(dateKey)

    val seeded = repository.observeDailyDhikr(dateKey).first()
    assertEquals(6, seeded.size)
    assertEquals(0, repository.observeDailyTotal(dateKey).first())

    val subhanallah = seeded.first { it.phraseKey == "subhanallah" }
    val alhamdulillah = seeded.first { it.phraseKey == "alhamdulillah" }

    repository.increment(subhanallah, 1).getOrThrow()
    repository.increment(subhanallah, 5).getOrThrow()
    repository.increment(alhamdulillah, 3).getOrThrow()

    val afterInc = repository.observeDailyDhikr(dateKey).first()
    assertEquals(6, afterInc.first { it.phraseKey == "subhanallah" }.count)
    assertEquals(3, afterInc.first { it.phraseKey == "alhamdulillah" }.count)
    assertEquals(9, repository.observeDailyTotal(dateKey).first())

    repository.reset(subhanallah).getOrThrow()
    assertEquals(0, repository.observeDailyDhikr(dateKey).first().first { it.phraseKey == "subhanallah" }.count)
    assertEquals(3, repository.observeDailyTotal(dateKey).first())
  }

  @Test
  fun dailyDhikrSection_clickIncrementButtons_updatesDisplayedCounts() {
    val dateKey = "2026-11-15"
    var items by mutableStateOf(DailyDhikrEntity.defaultEntriesForDate(dateKey).take(2))

    composeRule.setContent {
      NoorAzanTheme {
        DailyDhikrSection(
          items = items,
          todayTotal = items.sumOf { it.count },
          title = "Daily Dhikr Tracker",
          onIncrement = { entry, delta ->
            items = items.map { if (it.id == entry.id) it.copy(count = it.count + delta) else it }
          },
          onReset = { entry ->
            items = items.map { if (it.id == entry.id) it.copy(count = 0) else it }
          },
        )
      }
    }

    composeRule.onNodeWithTag("dhikr_count_subhanallah").assertTextEquals("0 / 33")
    composeRule.onNodeWithTag("daily_dhikr_total_badge").assertTextEquals("0")

    composeRule.onNodeWithTag("dhikr_inc_1_subhanallah").performClick()
    composeRule.onNodeWithTag("dhikr_inc_5_subhanallah").performClick()

    composeRule.onNodeWithTag("dhikr_count_subhanallah").assertTextEquals("6 / 33")
    composeRule.onNodeWithTag("daily_dhikr_total_badge").assertTextEquals("6")

    composeRule.onNodeWithTag("dhikr_reset_subhanallah").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("dhikr_count_subhanallah").assertTextEquals("0 / 33")
  }

  @Test
  fun dailyDhikrScreen_displaysListIncrementsAndResetsCounts() {
    val dateKey = "2026-11-15"
    runBlocking { repository.ensureDateSeeded(dateKey) }

    composeRule.setContent {
      val items by repository.observeDailyDhikr(dateKey).collectAsState(initial = emptyList())
      val total by repository.observeDailyTotal(dateKey).collectAsState(initial = 0)
      NoorAzanTheme {
        DailyDhikrScreen(
          dhikrItems = items,
          todayTotal = total,
          todayDateKey = dateKey,
          onIncrement = { entry, delta -> runBlocking { repository.increment(entry, delta) } },
          onReset = { entry -> runBlocking { repository.reset(entry) } },
        )
      }
    }

    fun scrollTo(tag: String) {
      composeRule.onNodeWithTag("daily_dhikr_screen_list")
        .performScrollToNode(hasTestTag(tag))
    }

    composeRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        scrollTo("dhikr_screen_count_subhanallah")
        composeRule.onNodeWithTag("dhikr_screen_count_subhanallah").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    scrollTo("dhikr_screen_total_count")
    composeRule.onNodeWithTag("dhikr_screen_total_count").assertTextEquals("0")
    composeRule.onNodeWithTag("dhikr_screen_completed_targets").assertTextContains("0 / 6", substring = true)

    scrollTo("dhikr_screen_count_subhanallah")
    composeRule.onNodeWithTag("dhikr_screen_count_subhanallah").assertTextEquals("0 / 33")
    composeRule.onNodeWithTag("dhikr_screen_inc1_subhanallah").performClick()
    composeRule.onNodeWithTag("dhikr_screen_inc5_subhanallah").performClick()

    scrollTo("dhikr_screen_inc33_alhamdulillah")
    composeRule.onNodeWithTag("dhikr_screen_inc33_alhamdulillah").performClick()

    composeRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        scrollTo("dhikr_screen_total_count")
        composeRule.onNodeWithTag("dhikr_screen_total_count").assertTextEquals("39")
        true
      }.getOrDefault(false)
    }

    composeRule.onNodeWithTag("dhikr_screen_completed_targets").assertTextContains("1 / 6", substring = true)
    scrollTo("dhikr_screen_count_subhanallah")
    composeRule.onNodeWithTag("dhikr_screen_count_subhanallah").assertTextEquals("6 / 33")
    scrollTo("dhikr_screen_count_alhamdulillah")
    composeRule.onNodeWithTag("dhikr_screen_count_alhamdulillah").assertTextEquals("33 / 33")

    scrollTo("dhikr_screen_reset_subhanallah")
    composeRule.onNodeWithTag("dhikr_screen_reset_subhanallah").performClick()
    composeRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
        scrollTo("dhikr_screen_total_count")
        composeRule.onNodeWithTag("dhikr_screen_total_count").assertTextEquals("33")
        true
      }.getOrDefault(false)
    }

    scrollTo("dhikr_screen_count_subhanallah")
    composeRule.onNodeWithTag("dhikr_screen_count_subhanallah").assertTextEquals("0 / 33")
  }
}
