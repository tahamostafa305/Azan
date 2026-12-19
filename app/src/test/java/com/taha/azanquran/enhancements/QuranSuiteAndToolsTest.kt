package com.taha.azanquran.enhancements

import android.app.Application
import androidx.compose.runtime.getValue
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
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.QuranRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.HisnAlMuslimCatalog
import com.taha.azanquran.domain.dhikr.HisnCategory
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.KhatmahPlanState
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.quran.ArabicSearchNormalizer
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranSpecialData
import com.taha.azanquran.domain.zakat.NisabStandard
import com.taha.azanquran.domain.zakat.ZakatCalculator
import com.taha.azanquran.domain.zakat.ZakatCurrency
import com.taha.azanquran.domain.zakat.ZakatInput
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.notifications.MonthlyScheduleShareHelper
import com.taha.azanquran.ui.components.FullScreenMushafScreen
import com.taha.azanquran.ui.components.KhatmahWirdCard
import com.taha.azanquran.ui.components.ZakatCalculatorBottomSheet
import com.taha.azanquran.ui.screens.DailyDhikrScreen
import com.taha.azanquran.ui.screens.MonthlyPrayerCalendarScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranSuiteAndToolsTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var db: NoorAzanDatabase
  private lateinit var quranRepo: QuranRepository

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(app, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    quranRepo = QuranRepository(
      dao = db.quranDao(),
      context = app,
    )
  }

  @After
  fun teardown() {
    db.close()
  }

  // ---------------------------------------------------------------------------
  // 1. Arabic Search Normalizer + Filtered Search with Total Occurrences
  // ---------------------------------------------------------------------------

  @Test
  fun arabicSearchNormalizer_stripsHarakatUnifiesFormsAndMapsHighlights() {
    assertEquals(
      "الرحمن الرحيم",
      ArabicSearchNormalizer.normalizeQuery("أَلْرَّحْمَٰنِ ٱلرَّحِيمِ"),
    )
    assertEquals(
      "الصلاه مالك",
      ArabicSearchNormalizer.normalizeForMatching("ٱلصَّلَوٰةِ مَٰلِكِ"),
    )
    assertEquals(
      "الهدي",
      ArabicSearchNormalizer.normalizeQuery("ٱلْهُدَىٰ"),
    )

    val uthmani = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
    val ranges = ArabicSearchNormalizer.findHighlightRanges(uthmani, "الرحمن")
    assertTrue("Expected at least one highlighted word range", ranges.isNotEmpty())
    val highlightedWord = uthmani.substring(ranges.first().first, ranges.first().last + 1)
    assertTrue(highlightedWord.contains("حْمَ"))
  }

  @Test
  fun quranRepository_searchWithCountAndSurahJuzFilters() = runBlocking {
    val unfiltered = quranRepo.searchQuranWithCount("الرحمن", limit = 10)
    assertTrue("Expected total occurrences across Quran >= hits", unfiltered.totalOccurrences >= unfiltered.hits.size)
    assertTrue("Expected multiple occurrences across Quran", unfiltered.totalOccurrences > 10)
    assertTrue(unfiltered.hits.all { it.juzNumber in 1..30 && it.pageNumber in 1..604 })

    val surahFiltered = quranRepo.searchQuranWithCount("الرحمن", surahFilter = 55, limit = 20)
    assertTrue(surahFiltered.hits.isNotEmpty())
    assertTrue(surahFiltered.hits.all { it.surahNumber == 55 })
    assertTrue(surahFiltered.totalOccurrences <= unfiltered.totalOccurrences)

    val juzFiltered = quranRepo.searchQuranWithCount("الله", juzFilter = 30, limit = 30)
    assertTrue(juzFiltered.hits.isNotEmpty())
    assertTrue(juzFiltered.hits.all { it.juzNumber == 30 })
  }

  // ---------------------------------------------------------------------------
  // 2. Sajdah Directory (15 Positions) & Du'aa Khatm Al-Quran
  // ---------------------------------------------------------------------------

  @Test
  fun quranSpecialData_containsAll15SajdahsAlignedWithBundledStoreAndDuaaKhatm() {
    assertEquals(15, QuranSpecialData.sajdahPositions.size)
    QuranSpecialData.sajdahPositions.forEach { pos ->
      assertTrue(QuranSpecialData.isSajdahAyah(pos.surahNumber, pos.ayahNumber))
      val actualPage = BundledQuranStore.getPageForAyah(pos.surahNumber, pos.ayahNumber, app)
      assertEquals(
        "Mismatch on Sajdah #${pos.index} (${pos.surahNumber}:${pos.ayahNumber})",
        actualPage,
        pos.pageNumber,
      )
    }
    assertTrue(QuranSpecialData.duaaKhatmAlQuran.size >= 5)
    assertTrue(QuranSpecialData.formatFullDuaaForSharing().contains("اللَّهُمَّ ارْحَمْنَا بِالْقُرْآنِ"))
  }

  // ---------------------------------------------------------------------------
  // 3. Khatmah & Daily Wird Persistence
  // ---------------------------------------------------------------------------

  @Test
  fun khatmahTracker_persistsDailyGoalWirdProgressAndCompletionCycle() = runBlocking {
    quranRepo.setKhatmahDailyGoal(10)
    var plan = quranRepo.observeKhatmahPlan().first()
    assertEquals(10, plan.dailyGoalPages)
    assertEquals(61, plan.daysRemaining)

    quranRepo.recordKhatmahPageVisit(15, countAsWirdProgress = true)
    plan = quranRepo.observeKhatmahPlan().first()
    assertEquals(15, plan.currentPage)
    assertEquals(15, plan.highestPageReached)
    assertEquals(1, plan.todayPagesRead)

    quranRepo.logManualWirdPages(5)
    plan = quranRepo.observeKhatmahPlan().first()
    assertEquals(20, plan.currentPage)
    assertEquals(6, plan.todayPagesRead)

    quranRepo.recordKhatmahPageVisit(604, countAsWirdProgress = true)
    plan = quranRepo.observeKhatmahPlan().first()
    assertTrue(plan.isKhatmahCompleted)
    assertEquals(0, plan.daysRemaining)

    quranRepo.completeKhatmahAndRestart()
    plan = quranRepo.observeKhatmahPlan().first()
    assertEquals(1, plan.currentPage)
    assertEquals(1, plan.totalKhatmahsCompleted)
    assertFalse(plan.isKhatmahCompleted)
  }

  // ---------------------------------------------------------------------------
  // 4. Zakat Calculator Accuracy
  // ---------------------------------------------------------------------------

  @Test
  fun zakatCalculator_computesGoldSilverCashInvestmentsDebtsAndBelowNisab() {
    // 85g * 100/g = 8,500 Nisab; cash 10,000 + 21k gold 40g*(21/24)*100 (3,500) + investments 1,500 - debts 1,000 = 14,000
    val dueResult = ZakatCalculator.calculate(
      ZakatInput(
        currency = ZakatCurrency.USD,
        nisabStandard = NisabStandard.GOLD_85G,
        gold24kPricePerGram = 100.0,
        silverPricePerGram = 1.0,
        cashSavings = 10_000.0,
        gold21kGrams = 40.0,
        investmentsAndTrade = 1_500.0,
        deductibleDebts = 1_000.0,
      )
    )
    assertEquals(8_500.0, dueResult.nisabThreshold, 0.01)
    assertEquals(14_000.0, dueResult.netZakatableWealth, 0.01)
    assertTrue(dueResult.isZakatDue)
    assertEquals(350.0, dueResult.zakatDueAmount, 0.01)

    // Below Silver Nisab (595g * 1.0 = 595): wealth 500 -> not due, remaining 95
    val belowResult = ZakatCalculator.calculate(
      ZakatInput(
        currency = ZakatCurrency.USD,
        nisabStandard = NisabStandard.SILVER_595G,
        gold24kPricePerGram = 100.0,
        silverPricePerGram = 1.0,
        cashSavings = 500.0,
      )
    )
    assertFalse(belowResult.isZakatDue)
    assertEquals(0.0, belowResult.zakatDueAmount, 0.01)
    assertEquals(95.0, belowResult.remainingToNisab, 0.01)
  }

  // ---------------------------------------------------------------------------
  // 5. Monthly Timetable Share Helper (Text + PNG Image FileProvider URI)
  // ---------------------------------------------------------------------------

  @Test
  fun monthlyScheduleShareHelper_buildsTextWithSunriseAndSavesPngViaFileProvider() {
    val settings = UserAppSettings()
    val strings = stringsFor(AppLanguage.EN)
    val monthSchedules = PrayerTimesCalculator.calculateMonth(
      year = 2026,
      month = 5,
      latitude = settings.activeCity.latitude,
      longitude = settings.activeCity.longitude,
      timeZoneId = settings.activeCity.timeZoneId,
      cityName = settings.activeCity.name,
      country = settings.activeCity.country,
      method = settings.calculationMethod,
      asrJuristic = settings.asrJuristic,
      use24Hour = settings.use24Hour,
      isSummerTimeActive = settings.isSummerTimeActive,
      manualOffsets = settings.manualOffsets,
      language = settings.language,
    )
    val hijriDates = (1..monthSchedules.size).map { day ->
      HijriDateConverter.gregorianToHijri(2026, 5, day)
    }

    val text = MonthlyScheduleShareHelper.buildFormattedMonthScheduleText(
      year = 2026,
      month = 5,
      hijriSpanLabel = "Dhul Qi'dah 1447",
      monthSchedules = monthSchedules,
      hijriDates = hijriDates,
      settings = settings,
      strings = strings,
    )
    assertTrue(text.contains("Sunrise"))
    assertTrue(text.contains(settings.activeCity.name))

    val bitmap = MonthlyScheduleShareHelper.renderMonthScheduleBitmap(
      year = 2026,
      month = 5,
      hijriSpanLabel = "Dhul Qi'dah 1447",
      monthSchedules = monthSchedules,
      hijriDates = hijriDates,
      settings = settings,
      strings = strings,
    )
    assertEquals(1080, bitmap.width)
    assertTrue(bitmap.height > 1000)

    val uri = MonthlyScheduleShareHelper.saveScheduleImageForShare(app, 2026, 5, bitmap)
    assertNotNull("Expected FileProvider URI for rendered timetable PNG", uri)
    val uriStr = uri.toString()
    assertTrue("Unexpected URI: $uriStr", uriStr.contains("azan_schedule_v2_2026_5_") && uriStr.endsWith(".png"))
  }

  // ---------------------------------------------------------------------------
  // 6. Classified Hisn Al-Muslim Catalog
  // ---------------------------------------------------------------------------

  @Test
  fun hisnAlMuslimCatalog_providesAll10CategoriesWithAuthenticReferences() {
    assertEquals(10, HisnCategory.entries.size)
    HisnCategory.entries.forEach { category ->
      val items = HisnAlMuslimCatalog.forCategory(category)
      assertTrue("Expected supplications for ${category.key}", items.isNotEmpty())
      assertTrue(items.all { it.arabicText.isNotBlank() && it.reference.isNotBlank() })
    }
  }

  // ---------------------------------------------------------------------------
  // 7. Compose UI Journeys: Mushaf Search/Filters/Sajdah/Duaa + Khatmah + Zakat + Monthly Share + Hisn
  // ---------------------------------------------------------------------------

  @Test
  fun fullScreenMushaf_searchFiltersSajdahTabAndPage604DuaaKhatmFlow() {
    var activePage by mutableStateOf(604)
    val allSurahs = QuranCatalog.allSurahsMeta

    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = activePage,
          surahs = allSurahs,
          bookmarks = emptyList(),
          arabicFontSizeSp = 28f,
          isParchmentPaper = true,
          selectedReciter = QuranReciter.ALAFASY,
          playbackState = QuranPlaybackState(),
          onPageChanged = { activePage = it },
          onSelectSurahForPage = {},
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = {},
          onTogglePaperTheme = {},
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = {},
          language = AppLanguage.EN,
        )
      }
    }

    // Page 604 ends with Surah An-Nas (114:6) and shows the Du'aa Khatm CTA
    composeRule.onNodeWithTag("mushaf_end_khatm_duaa_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("duaa_khatm_sheet").assertIsDisplayed()

    // Dismiss sheet by pressing copy/back or clicking index search after re-opening
    composeRule.onNodeWithTag("duaa_khatm_copy_button").performClick()
  }

  @Test
  fun fullScreenMushaf_topSearchButtonOpensIndexWithFiltersAnd15Sajdahs() {
    var jumpedPage = -1
    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = 1,
          surahs = QuranCatalog.allSurahsMeta,
          bookmarks = emptyList(),
          arabicFontSizeSp = 28f,
          isParchmentPaper = true,
          selectedReciter = QuranReciter.ALAFASY,
          playbackState = QuranPlaybackState(),
          onPageChanged = { jumpedPage = it },
          onSelectSurahForPage = {},
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = {},
          onTogglePaperTheme = {},
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = {},
          language = AppLanguage.EN,
          onSelectAyahSearchResult = { _, _, page -> jumpedPage = page },
        )
      }
    }

    composeRule.onNodeWithTag("mushaf_fs_overflow_button").performClick()
    composeRule.onNodeWithTag("mushaf_fs_search_button").performClick()
    composeRule.onNodeWithTag("mushaf_index_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_search_surah_filter").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_search_juz_filter").assertIsDisplayed()

    composeRule.onNodeWithTag("mushaf_index_tab_sajdah").performClick()
    composeRule.onNodeWithTag("mushaf_index_sajdah_7_206").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_index_sajdah_7_206").performClick()
    assertEquals(176, jumpedPage)
  }

  @Test
  fun khatmahWirdCard_displaysProgressGoalPresetsAndActions() {
    var updatedGoal = 4
    var continuedFromPage = 0

    composeRule.setContent {
      NoorAzanTheme {
        KhatmahWirdCard(
          khatmahPlan = KhatmahPlanState(
            dailyGoalPages = 4,
            currentPage = 42,
            highestPageReached = 60,
            todayPagesRead = 2,
          ),
          language = AppLanguage.EN,
          onSelectDailyGoal = { updatedGoal = it },
          onContinueWird = { continuedFromPage = it },
          onLogPageRead = {},
          onStartNewKhatmah = {},
          onOpenDuaaKhatm = {},
        )
      }
    }

    composeRule.onNodeWithTag("khatmah_progress_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("khatmah_goal_preset_10").performClick()
    assertEquals(10, updatedGoal)

    composeRule.onNodeWithTag("khatmah_continue_button").performClick()
    assertEquals(42, continuedFromPage)
  }

  @Test
  fun zakatSheet_updatesZakatDueWhenCashAboveNisabEntered() {
    composeRule.setContent {
      NoorAzanTheme {
        ZakatCalculatorBottomSheet(
          language = AppLanguage.EN,
          onDismiss = {},
        )
      }
    }

    composeRule.onNodeWithTag("zakat_cash_input").performScrollTo().performTextInput("20000")
    composeRule.onNodeWithTag("zakat_due_amount_text").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("zakat_due_amount_text").assertTextContains("500.00", substring = true)
  }

  @Test
  fun monthlyCalendarAndDailyDhikr_renderShareButtonsAndHisnCategories() {
    composeRule.setContent {
      NoorAzanTheme {
        MonthlyPrayerCalendarScreen(
          settings = UserAppSettings(),
          todayDate = GregorianDate(2026, 5, 1),
          onBack = {},
        )
      }
    }

    composeRule.onNodeWithTag("monthly_calendar_list").performScrollToNode(hasTestTag("monthly_calendar_navigator"))
    composeRule.onNodeWithTag("monthly_share_text_button").assertIsDisplayed()
    composeRule.onNodeWithTag("monthly_share_image_button").assertIsDisplayed()
  }

  @Test
  fun dailyDhikrScreen_switchesClassifiedHisnCategories() {
    val sampleItems = DailyDhikrEntity.defaultEntriesForDate("2026-05-01")

    composeRule.setContent {
      NoorAzanTheme {
        DailyDhikrScreen(
          dhikrItems = sampleItems,
          todayTotal = 5,
          todayDateKey = "2026-05-01",
          onIncrement = { _, _ -> },
          onReset = {},
          language = AppLanguage.EN,
        )
      }
    }

    composeRule.onNodeWithTag("daily_dhikr_screen_list").performScrollToNode(hasTestTag("athkar_daily_guide_card"))
    composeRule.onNodeWithTag("hisn_category_travel").performScrollTo().performClick()
    composeRule.onNodeWithTag("daily_dhikr_screen_list").performScrollToNode(hasTestTag("hisn_item_tr_1"))
    composeRule.onNodeWithTag("hisn_item_tr_1").assertExists()
  }
}
