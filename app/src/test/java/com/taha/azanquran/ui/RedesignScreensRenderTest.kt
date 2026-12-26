package com.taha.azanquran.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.screens.redesign.RedesignAthkarCategoryItem
import com.taha.azanquran.ui.screens.redesign.RedesignAthkarListScreen
import com.taha.azanquran.ui.screens.redesign.RedesignAthkarListUiState
import com.taha.azanquran.ui.screens.redesign.RedesignAyahDisplay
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
import com.taha.azanquran.ui.screens.redesign.RedesignToolItem
import com.taha.azanquran.ui.screens.redesign.RedesignToolsScreen
import com.taha.azanquran.ui.screens.redesign.RedesignToolsUiState
import com.taha.azanquran.ui.theme.formatArabicAyahCount
import java.io.File
import java.io.FileOutputStream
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
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class RedesignScreensRenderTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun screenshotsDir(): File {
    val userDir = File(System.getProperty("user.dir") ?: ".")
    val projectRoot = if (userDir.name == "app") userDir.parentFile ?: userDir else userDir
    return File(projectRoot, "screenshots").apply { mkdirs() }
  }

  private fun renderAndSavePng(
    fileName: String,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
  ) {
    var capturedView: View? = null
    composeRule.setContent {
      val baseDensity = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale = fontScale),
      ) {
        capturedView = LocalView.current
        content()
      }
    }
    composeRule.waitForIdle()
    val view = capturedView ?: error("No root view captured for $fileName")
    val widthPx = if (view.width > 0) view.width else 1080
    val heightPx = if (view.height > 0) view.height else 2340
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    view.draw(canvas)
    val outFile = File(screenshotsDir(), fileName)
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    bitmap.recycle()
    assertTrue("Screenshot was not saved or empty: ${outFile.absolutePath}", outFile.exists() && outFile.length() > 1000L)
  }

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
  fun homeScreen_rendersAndSavesPng() {
    val prayers = listOf(
      RedesignPrayerSlot(PrayerName.FAJR, "الفجر", "5:16 ص", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.SUNRISE, "الشروق", "6:49 ص", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.DHUHR, "الظهر", "11:55 ص", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.ASR, "العصر", "2:43 م", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.MAGHRIB, "المغرب", "5:02 م", isPast = true, isNext = false),
      RedesignPrayerSlot(PrayerName.ISHA, "العشاء", "6:25 م", isPast = false, isNext = true),
    )
    renderAndSavePng("01_home.png", fontScale = 1.0f) {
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
    composeRule.onNodeWithText("طه أذان").assertIsDisplayed()
    composeRule.onNodeWithText("الأذان القادم").assertIsDisplayed()
    composeRule.onNodeWithText("مواقيت اليوم").assertIsDisplayed()
  }

  @Test
  fun quranList_rendersAndSavesPng() {
    renderAndSavePng("02_quran_list.png") {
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
            RedesignSurahItem(3, "آل عمران", isMakki = false, ayahCount = 200, startPage = 50, juz = 3),
            RedesignSurahItem(18, "الكهف", isMakki = true, ayahCount = 110, startPage = 293, juz = 15),
            RedesignSurahItem(36, "يس", isMakki = true, ayahCount = 83, startPage = 440, juz = 22),
            RedesignSurahItem(67, "الملك", isMakki = true, ayahCount = 30, startPage = 562, juz = 29),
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
  fun mushafReader_rendersAndSavesPng() {
    renderAndSavePng("03_mushaf_reader.png") {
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
            RedesignAyahDisplay(2, "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا وَهُوَ الْعَزِيزُ الْغَفُورُ"),
            RedesignAyahDisplay(
              3,
              "الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ " +
                "مِن تَفَاوُتٍ فَارْجِعِ الْبَصَرَ هَلْ تَرَىٰ مِن فُطُورٍ",
            ),
            RedesignAyahDisplay(4, "ثُمَّ ارْجِعِ الْبَصَرَ كَرَّتَيْنِ يَنقَلِبْ إِلَيْكَ الْبَصَرُ خَاسِئًا وَهُوَ حَسِيرٌ"),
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
  fun qiblaScreen_rendersAndSavesPng() {
    renderAndSavePng("04_qibla.png") {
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
  fun athkarList_rendersAndSavesPng() {
    renderAndSavePng("05_athkar_list.png") {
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
            RedesignAthkarCategoryItem("evening", "أذكار المساء", "بعد العصر إلى المغرب", Icons.Outlined.WbTwilight),
            RedesignAthkarCategoryItem("sleep", "أذكار النوم", "قبل النوم", Icons.Outlined.Bedtime),
            RedesignAthkarCategoryItem("wakeup", "أذكار الاستيقاظ", "بعد الاستيقاظ", Icons.Outlined.NightsStay),
            RedesignAthkarCategoryItem("after_prayer", "أذكار بعد الصلاة", "بعد كل صلاة مفروضة", Icons.Outlined.DoneAll),
            RedesignAthkarCategoryItem("ruqyah", "الرقية الشرعية", "للرقية والشفاء", Icons.Outlined.Healing),
            RedesignAthkarCategoryItem("travel", "أذكار السفر", "عند السفر والخروج", Icons.Outlined.FlightTakeoff),
            RedesignAthkarCategoryItem("tasbeeh", "التسبيح", "عدّاد رقمي", Icons.Outlined.Adjust),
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
  fun dhikrCounter_rendersAndSavesPng() {
    renderAndSavePng("06_dhikr_counter.png") {
      RedesignDhikrCounterScreen(
        state = RedesignDhikrCounterUiState(
          categoryTitle = "أذكار الصباح",
          currentIndex = 2,
          totalCount = 20,
          dhikrText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ وَالْحَمْدُ لِلَّهِ لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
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
  fun settingsScreen_rendersAndSavesPng() {
    renderAndSavePng("07_settings.png") {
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
        useNewUi = true,
        onUseNewUiToggle = {},
      )
    }
    composeRule.onNodeWithText("الإعدادات").assertIsDisplayed()
    composeRule.onNodeWithText("الواجهة الجديدة (أوقفها للقديمة)").assertIsDisplayed()
    composeRule.onNodeWithText("طه أذان • الإصدار ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
  }

  @Test
  fun toolsScreen_rendersAndSavesPng() {
    renderAndSavePng("08_tools.png") {
      RedesignToolsScreen(
        state = RedesignToolsUiState(
          cityName = "بورسعيد",
          hijriDateText = "16 رجب 1448هـ",
          currentPrayer = PrayerName.DHUHR,
          tools = listOf(
            RedesignToolItem("tasbeeh", "المسبحة", "عدّاد التسبيح والأذكار", Icons.Outlined.Adjust),
            RedesignToolItem("calendar", "التقويم", "المواقيت الهجرية والشهرية", Icons.Outlined.DateRange),
            RedesignToolItem("mosques", "المساجد القريبة", "أقرب المساجد على الخريطة", Icons.Outlined.Mosque),
            RedesignToolItem("radio", "إذاعة القرآن", "بث مباشر على مدار اليوم", Icons.Outlined.Radio),
            RedesignToolItem("hadith", "مكتبة الحديث", "رياض الصالحين والأذكار", Icons.Outlined.MenuBook),
            RedesignToolItem("duas", "الأدعية الشخصية", "احفظ أدعيتك اليومية", Icons.Outlined.AutoAwesome),
            RedesignToolItem("wudu", "دليل الوضوء", "خطوات الوضوء والصلاة", Icons.Outlined.DoneAll),
            RedesignToolItem("profile", "ملف العبادة", "المتابعة والقضاء والزكاة", Icons.Outlined.Person),
            RedesignToolItem("travel", "وضع السفر", "مواقيت أوفلاين للمسافر", Icons.Outlined.FlightTakeoff),
            RedesignToolItem("sounds", "أصوات المؤذنين", "تنزيل حزم أذان إضافية", Icons.Outlined.GraphicEq),
            RedesignToolItem("settings", "الإعدادات", "المواقيت والأذان والمظهر", Icons.Outlined.Settings),
          ),
        ),
        onToolClick = {},
        onSelectDockTab = {},
        onLocationClick = {},
      )
    }
    composeRule.onAllNodesWithText("الأدوات").onFirst().assertIsDisplayed()
    composeRule.onNodeWithText("المسبحة").assertIsDisplayed()
  }
}
