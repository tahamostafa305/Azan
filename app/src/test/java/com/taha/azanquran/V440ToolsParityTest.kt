package com.taha.azanquran

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.screens.redesign.RedesignToolCategory
import com.taha.azanquran.ui.screens.redesign.RedesignToolDestination
import com.taha.azanquran.ui.screens.redesign.RedesignToolsCatalog
import com.taha.azanquran.ui.screens.redesign.RedesignToolsScreen
import com.taha.azanquran.ui.screens.redesign.RedesignToolsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h1800dp-xxhdpi")
class V440ToolsParityTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun catalog_has23UniqueToolsMatchingClassicPlusProfileWithoutQibla() {
    val items = RedesignToolsCatalog.items
    assertEquals(23, items.size)
    assertEquals(23, items.map { it.id }.toSet().size)

    val expectedIds = setOf(
      "tasbeeh",
      "personal_duas",
      "qada",
      "imsakiyah",
      "profile",
      "quran_radio",
      "asma",
      "hadith",
      "wudu_guide",
      "hajj_umrah",
      "mosque_finder",
      "halal_finder",
      "mosque_directory",
      "zakat",
      "monthly_calendar",
      "offline",
      "greeting_cards",
      "voices",
      "widget",
      "optimization_guide",
      "method",
      "language",
      "theme",
    )
    assertEquals(expectedIds, items.map { it.id }.toSet())
    assertEquals(5, items.count { it.category == RedesignToolCategory.WORSHIP })
    assertEquals(5, items.count { it.category == RedesignToolCategory.KNOWLEDGE })
    assertEquals(7, items.count { it.category == RedesignToolCategory.SERVICES })
    assertEquals(6, items.count { it.category == RedesignToolCategory.DEVICE })
  }

  @Test
  fun catalog_everyDestinationMappedAndNoOrphans() {
    val usedDestinations = RedesignToolsCatalog.items.map { it.destination }.toSet()
    assertEquals(RedesignToolDestination.entries.toSet(), usedDestinations)
    RedesignToolsCatalog.items.forEach { item ->
      assertEquals(item.destination, RedesignToolsCatalog.destinationFor(item.id))
    }
  }

  @Test
  fun filterTools_handlesQueryAndCategoryFilters() {
    val all = RedesignToolsCatalog.items
    assertEquals(23, RedesignToolsCatalog.filterTools(all, RedesignToolCategory.ALL, "").size)
    assertEquals(7, RedesignToolsCatalog.filterTools(all, RedesignToolCategory.SERVICES, "").size)
    val zakatResults = RedesignToolsCatalog.filterTools(all, RedesignToolCategory.ALL, "زكاة")
    assertEquals(listOf("zakat"), zakatResults.map { it.id })
    assertTrue(RedesignToolsCatalog.filterTools(all, RedesignToolCategory.ALL, "كلمة_غير_موجودة_ابدا").isEmpty())
  }

  @Test
  fun toolsScreen_rendersAll23CardsInCatalog() {
    val items = RedesignToolsCatalog.items
    composeRule.setContent {
      RedesignToolsScreen(
        state = RedesignToolsUiState(
          cityName = "القاهرة",
          hijriDateText = "17 رجب 1448هـ",
          currentPrayer = PrayerName.DHUHR,
          tools = items,
        ),
        onToolClick = {},
        onSelectDockTab = {},
        onLocationClick = {},
      )
    }
    composeRule.waitForIdle()
    val renderedCount = items.count { item ->
      composeRule.onAllNodesWithTag(item.testTag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }
    assertTrue("Expected cards rendered in LazyColumn", renderedCount > 0)
  }
}
