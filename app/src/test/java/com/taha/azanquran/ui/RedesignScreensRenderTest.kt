package com.taha.azanquran.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.screens.redesign.RedesignAyahDisplay
import com.taha.azanquran.ui.screens.redesign.RedesignAthkarCategoryItem
import com.taha.azanquran.ui.screens.redesign.RedesignAthkarListScreen
import com.taha.azanquran.ui.screens.redesign.RedesignAthkarListUiState
import com.taha.azanquran.ui.screens.redesign.RedesignDhikrCounterScreen
import com.taha.azanquran.ui.screens.redesign.RedesignDhikrCounterUiState
import com.taha.azanquran.ui.screens.redesign.RedesignHomeActions
import com.taha.azanquran.ui.screens.redesign.RedesignHomeScreen
import com.taha.azanquran.ui.screens.redesign.RedesignHomeUiState
import com.taha.azanquran.ui.screens.redesign.RedesignMushafReaderScreen
import com.taha.azanquran.ui.screens.redesign.RedesignMushafReaderUiState
import com.taha.azanquran.ui.screens.redesign.RedesignPrayerSlot
import com.taha.azanquran.ui.screens.redesign.RedesignQiblaScreen
import com.taha.azanquran.ui.screens.redesign.RedesignQiblaUiState
import com.taha.azanquran.ui.screens.redesign.RedesignQuranListActions
import com.taha.azanquran.ui.screens.redesign.RedesignQuranListScreen
import com.taha.azanquran.ui.screens.redesign.RedesignQuranListUiState
import com.taha.azanquran.ui.screens.redesign.RedesignSettingsScreen
import com.taha.azanquran.ui.screens.redesign.RedesignSettingsUiState
import com.taha.azanquran.ui.screens.redesign.RedesignSurahItem
import com.taha.azanquran.ui.theme.formatArabicAyahCount
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class RedesignScreensRenderTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun formatArabicAyahCount_followsArabicPluralRules() {
    assertEquals("آية واحدة", formatArabicAyahCount(1))
    assertEquals("آيتان", formatArabicAyahCount(2))
    assertEquals("7 آيات", formatArabicAyahCount(7))
    assertEquals("10 آيات", formatArabicAyahCount(10))
    assertEquals("286 آية", formatArabicAyahCount(286))
  }

  @Test
  fun skyPeriod_mapsAllPrayerMoments() {
    assertEquals(SkyPeriod.FAJR, SkyPeriod.fromCurrentPrayer(PrayerName.FAJR))
    assertEquals(SkyPeriod.DHUHR, SkyPeriod.fromCurrentPrayer(PrayerName.SUNRISE))
    assertEquals(SkyPeriod.DHUHR, SkyPeriod.fromCurrentPrayer(PrayerName.DHUHR))
    assertEquals(SkyPeriod.ASR, SkyPeriod.fromCurrentPrayer(PrayerName.ASR))
    assertEquals(SkyPeriod.MAGHRIB, SkyPeriod.fromCurrentPrayer(PrayerName.MAGHRIB))
    assertEquals(SkyPeriod.ISHA, SkyPeriod.fromCurrentPrayer(PrayerName.ISHA))
    assertEquals(SkyPeriod.ISHA, SkyPeriod.fromCurrentPrayer(null))
  }

  @Test
  fun homeScreen_rendersAt360dpWithLargeFontScale() {
    val prayers = listOf(
      RedesignPrayerSlot(PrayerName.FAJR, "الفجر", "5:16", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.SUNRISE, "الشروق", "6:49", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.DHUHR, "الظهر", "11:55", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.ASR, "العصر", "2:43", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.MAGHRIB, "المغرب", "5:02", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.ISHA, "العشاء", "6:25", isPast = false, isNext = true),
    )
    composeRule.setContent {
      CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)) {
        RedesignHomeScreen(
          state = RedesignHomeUiState(
            cityName = "القاهرة",
            hijriDateText = "16 رجب 1448هـ",
            currentPrayer = PrayerName.MAGHRIB,
            nextPrayerLabel = "العشاء",
            nextPrayerTime = "6:25 م",
            nextPrayerDateLine = "الجمعة 25 ديسمبر",
            remainingText = "باقي ساعة و12 دقيقة",
            prevPrayerLabel = "المغرب",
            prevPrayerTime = "5:02",
            progressFraction = 0.13f,
            prayers = prayers,
          ),
          actions = RedesignHomeActions(
            onSelectDockTab = {},
            onOpenSettings = {},
            onOpenTools = {},
            onOpenLocation = {},
            onOpenPrayerRow = {},
          ),
        )
      }
    }
    composeRule.onNodeWithText("طه أذان").assertIsDisplayed()
    composeRule.onNodeWithText("الأذان القادم").assertIsDisplayed()
    composeRule.onNodeWithText("مواقيت اليوم").assertIsDisplayed()
  }

  @Test
  fun quranListAndReader_renderCleanly() {
    composeRule.setContent {
      RedesignQuranListScreen(
        state = RedesignQuranListUiState(
          cityName = "القاهرة",
          hijriDateText = "16 رجب 1448هـ",
          currentPrayer = PrayerName.MAGHRIB,
          searchQuery = "",
          activeTabIndex = 0,
          resumeSurahName = "سورة الملك",
          resumeJuz = 29,
          resumeAyah = 12,
          resumeProgress = 0.42f,
          surahs = listOf(
            RedesignSurahItem(1, "الفاتحة", isMakki = true, ayahCount = 7, startPage = 1, juz = 1),
            RedesignSurahItem(2, "البقرة", isMakki = false, ayahCount = 286, startPage = 2, juz = 1),
          ),
        ),
        actions = RedesignQuranListActions(
          onSearchQueryChange = {},
          onSelectTab = {},
          onResumeClick = {},
          onSelectSurah = {},
          onSelectDockTab = {},
          onOpenLocation = {},
        ),
      )
    }
    composeRule.onNodeWithText("المصحف").assertIsDisplayed()
    composeRule.onNodeWithText("متابعة القراءة").assertIsDisplayed()
    composeRule.onNodeWithText("سورة البقرة").assertIsDisplayed()
  }

  @Test
  fun mushafReader_rendersDoubleFrameAndAyahs() {
    composeRule.setContent {
      RedesignMushafReaderScreen(
        state = RedesignMushafReaderUiState(
          surahNameAr = "الملك",
          surahNumber = 67,
          isMakki = true,
          ayahCount = 30,
          juz = 29,
          pageNumber = 562,
          ayahs = listOf(
            RedesignAyahDisplay(1, "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ"),
          ),
        ),
        onBack = {},
        onSelectDockTab = {},
      )
    }
    composeRule.onNodeWithText("الجزء 29").assertIsDisplayed()
    composeRule.onNodeWithText("صفحة 562").assertIsDisplayed()
  }

  @Test
  fun qiblaScreen_rendersDynamicBearing() {
    composeRule.setContent {
      RedesignQiblaScreen(
        state = RedesignQiblaUiState(
          cityName = "القاهرة، مصر",
          hijriDateText = "16 رجب 1448هـ",
          currentPrayer = PrayerName.ISHA,
          qiblaBearingDeg = 136f,
          deviceAzimuthDeg = 0f,
          distanceKmFormatted = "1,287",
          isAligned = true,
          directionLabelAr = "جنوب شرق",
          coordinatesText = "30.0444 N, 31.2357 E",
        ),
        onRefreshLocation = {},
        onSelectDockTab = {},
      )
    }
    composeRule.onAllNodesWithText("القبلة").onFirst().assertIsDisplayed()
    composeRule.onNodeWithText("136°").assertIsDisplayed()
    composeRule.onNodeWithText("تحديث الموقع").assertIsDisplayed()
  }

  @Test
  fun athkarCounterAndSettings_renderCleanly() {
    composeRule.setContent {
      RedesignAthkarListScreen(
        state = RedesignAthkarListUiState(
          cityName = "القاهرة",
          hijriDateText = "16 رجب 1448هـ",
          currentPrayer = PrayerName.FAJR,
          activeTabIndex = 0,
          resumeTitle = "أذكار الصباح",
          resumeDone = 6,
          resumeTotal = 20,
          categories = listOf(
            RedesignAthkarCategoryItem("morning", "أذكار الصباح", "بعد الفجر إلى الضحى", Icons.Outlined.WbSunny),
          ),
        ),
        onSelectTab = {},
        onResumeClick = {},
        onCategoryClick = {},
        onSelectDockTab = {},
        onLocationClick = {},
      )
    }
    composeRule.onAllNodesWithText("الأذكار").onFirst().assertIsDisplayed()
    composeRule.onNodeWithText("ورد اليوم").assertIsDisplayed()
  }

  @Test
  fun dhikrCounter_rendersLtrCounterRatio() {
    composeRule.setContent {
      RedesignDhikrCounterScreen(
        state = RedesignDhikrCounterUiState(
          categoryTitle = "أذكار الصباح",
          currentIndex = 2,
          totalCount = 20,
          dhikrText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ وَالْحَمْدُ لِلَّهِ",
          sourceLabel = "من أذكار الصباح والمساء",
          repeatLabel = "تقال 3 مرات",
          doneRepeats = 1,
          targetRepeats = 3,
        ),
        onBack = {},
        onIncrement = {},
        onPrevious = {},
        onNext = {},
        onSelectDockTab = {},
      )
    }
    composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
    composeRule.onNodeWithText("اضغط للعدّ").assertIsDisplayed()
  }

  @Test
  fun settingsScreen_rendersDynamicVersionName() {
    composeRule.setContent {
      RedesignSettingsScreen(
        state = RedesignSettingsUiState(
          methodLabel = "الهيئة المصرية العامة للمساحة",
          hijriCalendarLabel = "رؤية الهلال",
          adjustmentLabel = "دقيقتان",
          azanEnabled = true,
          preReminderLabel = "10 دقائق",
          azanSoundLabel = "أذان القاهرة",
          skyBackgroundLabel = "تتغير مع الفترة",
          darkModeEnabled = true,
          numeralsLabel = "123",
          mushafFontSizeLabel = "كبير",
          morningAthkarLabel = "6:30 ص",
          eveningAthkarLabel = "5:30 م",
          versionName = BuildConfig.VERSION_NAME,
        ),
        onBack = {},
        onMethodClick = {},
        onHijriCalendarClick = {},
        onAdjustmentClick = {},
        onAzanToggle = {},
        onPreReminderClick = {},
        onAzanSoundClick = {},
        onSkyBackgroundClick = {},
        onDarkModeToggle = {},
        onNumeralsClick = {},
        onMushafFontSizeClick = {},
        onMorningAthkarClick = {},
        onEveningAthkarClick = {},
      )
    }
    composeRule.onNodeWithText("الإعدادات").assertIsDisplayed()
    composeRule.onNodeWithText("طه أذان • الإصدار ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
  }
}
