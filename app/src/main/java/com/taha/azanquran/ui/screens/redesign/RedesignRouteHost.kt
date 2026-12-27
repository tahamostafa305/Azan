package com.taha.azanquran.ui.screens.redesign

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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.taha.azanquran.ui.theme.RedesignColors
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.theme.ensureSingleSurahPrefix
import com.taha.azanquran.ui.viewmodel.PrayerDashboardViewModel
import com.taha.azanquran.ui.viewmodel.QuranViewModel
import com.taha.azanquran.ui.viewmodel.WorshipViewModel
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val DISPLAY_PRAYERS = listOf(
  PrayerName.FAJR,
  PrayerName.SUNRISE,
  PrayerName.DHUHR,
  PrayerName.ASR,
  PrayerName.MAGHRIB,
  PrayerName.ISHA,
)

private val ARABIC_WEEKDAYS = arrayOf(
  "",
  "الأحد",
  "الاثنين",
  "الثلاثاء",
  "الأربعاء",
  "الخميس",
  "الجمعة",
  "السبت",
)

private val ARABIC_MONTHS = arrayOf(
  "يناير",
  "فبراير",
  "مارس",
  "أبريل",
  "مايو",
  "يونيو",
  "يوليو",
  "أغسطس",
  "سبتمبر",
  "أكتوبر",
  "نوفمبر",
  "ديسمبر",
)

private fun prayerLabelAr(prayer: PrayerName): String = when (prayer) {
  PrayerName.FAJR -> "الفجر"
  PrayerName.SUNRISE -> "الشروق"
  PrayerName.DHUHR -> "الظهر"
  PrayerName.ASR -> "العصر"
  PrayerName.MAGHRIB -> "المغرب"
  PrayerName.ISHA -> "العشاء"
}

/** Formats 24h time in Arabic (e.g. `11:52 ص` / `2:43 م`), independent of device locale. */
internal fun formatTimeArabic12h(hour24: Int, minute: Int): String {
  val suffix = if (hour24 < 12) "ص" else "م"
  val hour12 = when {
    hour24 == 0 -> 12
    hour24 > 12 -> hour24 - 12
    else -> hour24
  }
  return String.format(Locale.US, "%d:%02d %s", hour12, minute.coerceIn(0, 59), suffix)
}

/** Formats `YYYY-MM-DD` dateKey in Arabic (e.g. `السبت 26 ديسمبر 2026`), independent of device locale. */
internal fun formatGregorianArabic(dateKey: String?, fallback: String): String {
  val parts = dateKey?.split("-")?.takeIf { it.size == 3 }
  val year = parts?.get(0)?.toIntOrNull()
  val validMonth = parts?.get(1)?.toIntOrNull()?.minus(1)?.takeIf { it in 0..11 }
  val day = parts?.get(2)?.toIntOrNull()
  return if (year != null && validMonth != null && day != null) {
    val cal = Calendar.getInstance().apply { set(year, validMonth, day, 12, 0, 0) }
    val dayName = ARABIC_WEEKDAYS.getOrNull(cal.get(Calendar.DAY_OF_WEEK)).orEmpty()
    "$dayName $day ${ARABIC_MONTHS[validMonth]} $year".trim()
  } else {
    fallback
  }
}

/** Formats coordinates with explicit N/S and E/W indicators (e.g. `31.2408 N, 32.2985 E`). */
internal fun formatQiblaCoordinates(lat: Double, lon: Double): String {
  val latDir = if (lat >= 0.0) "N" else "S"
  val lonDir = if (lon >= 0.0) "E" else "W"
  return String.format(Locale.US, "%.4f %s, %.4f %s", abs(lat), latDir, abs(lon), lonDir)
}

/** Maps common English city/district names to Arabic so Arabic UI stays consistent. */
internal fun localizeCityNameArabic(raw: String): String {
  val cleaned = raw.trim()
  if (cleaned.isEmpty()) return "القاهرة"
  val lower = cleaned.lowercase(Locale.US)
  return when {
    lower.contains("port said") -> "بورسعيد"
    lower.contains("el sharq") || lower.contains("el sharp") || lower.contains("al sharq") -> "بورسعيد"
    lower.contains("cairo") -> "القاهرة"
    lower.contains("giza") -> "الجيزة"
    lower.contains("alexandria") -> "الإسكندرية"
    lower.contains("mansoura") -> "المنصورة"
    lower.contains("tanta") -> "طنطا"
    lower.contains("ismailia") -> "الإسماعيلية"
    lower.contains("suez") -> "السويس"
    lower.contains("luxor") -> "الأقصر"
    lower.contains("aswan") -> "أسوان"
    lower.contains("makkah") || lower.contains("mecca") -> "مكة المكرمة"
    lower.contains("madinah") || lower.contains("medina") -> "المدينة المنورة"
    lower.contains("riyadh") -> "الرياض"
    lower.contains("jeddah") -> "جدة"
    lower.contains("dubai") -> "دبي"
    lower.contains("doha") -> "الدوحة"
    lower.contains("kuwait") -> "الكويت"
    lower.contains("amman") -> "عمّان"
    else -> cleaned
  }
}

private fun formatCountdownArabic(raw: String): String {
  val parts = raw.split(":")
  if (parts.size < 2) return raw
  val hours = parts[0].toIntOrNull() ?: 0
  val minutes = parts[1].toIntOrNull() ?: 0
  return when {
    hours > 0 && minutes > 0 -> "باقي $hours ساعة و$minutes دقيقة"
    hours > 0 -> "باقي $hours ساعة"
    minutes > 0 -> "باقي $minutes دقيقة"
    else -> "أقل من دقيقة"
  }
}

private fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
  val earthRadiusKm = 6371.0
  val dLat = Math.toRadians(lat2 - lat1)
  val dLon = Math.toRadians(lon2 - lon1)
  val a = sin(dLat / 2) * sin(dLat / 2) +
    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
    sin(dLon / 2) * sin(dLon / 2)
  val c = 2 * atan2(sqrt(a), sqrt(1 - a))
  return earthRadiusKm * c
}

private fun bearingToArabicDirection(deg: Double): String {
  val normalized = ((deg % 360.0) + 360.0) % 360.0
  return when {
    normalized < 22.5 || normalized >= 337.5 -> "شمال"
    normalized < 67.5 -> "شمال شرق"
    normalized < 112.5 -> "شرق"
    normalized < 157.5 -> "جنوب شرق"
    normalized < 202.5 -> "جنوب"
    normalized < 247.5 -> "جنوب غرب"
    normalized < 292.5 -> "غرب"
    else -> "شمال غرب"
  }
}

@Suppress("LongParameterList")
@Composable
fun RedesignHomeRoute(
  prayerViewModel: PrayerDashboardViewModel,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onOpenSettings: () -> Unit,
  onOpenTools: () -> Unit,
  onOpenLocation: () -> Unit,
  onOpenPrayerRow: (PrayerName) -> Unit,
) {
  val uiState by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val schedule = uiState.schedule
  val entries = schedule?.entries.orEmpty()
  val now = System.currentTimeMillis()
  val nextEntry = uiState.nextPrayer ?: entries.firstOrNull { it.epochMillis > now }
  val nextIdx = if (nextEntry != null) entries.indexOfFirst { it.prayer == nextEntry.prayer } else -1
  val prevEntry = when {
    nextIdx > 0 -> entries[nextIdx - 1]
    entries.isNotEmpty() -> entries.last()
    else -> null
  }
  val currentPrayer = prevEntry?.prayer
  val progressFraction = if (prevEntry != null && nextEntry != null) {
    val span = (nextEntry.epochMillis - prevEntry.epochMillis).let {
      if (it > 0L) it.toFloat() else (24L * 3600L * 1000L).toFloat()
    }
    val elapsed = (now - prevEntry.epochMillis).coerceIn(0L, span.toLong()).toFloat()
    (elapsed / span).coerceIn(0f, 1f)
  } else {
    0f
  }

  val slots = DISPLAY_PRAYERS.map { prayer ->
    val entry = entries.firstOrNull { it.prayer == prayer }
    val isNext = nextEntry?.prayer == prayer
    val isPast = entry != null && !isNext && entry.epochMillis <= now
    RedesignPrayerSlot(
      prayer = prayer,
      labelAr = prayerLabelAr(prayer),
      formattedTime = entry?.let { formatTimeArabic12h(it.hour24, it.minute) } ?: "--:--",
      isPast = isPast,
      isNext = isNext,
    )
  }

  val rawCity = schedule?.cityName?.ifBlank { uiState.settings.activeCity.name }
    ?: uiState.settings.activeCity.name
  val dateAr = remember(schedule?.dateKey, schedule?.gregorianDate) {
    formatGregorianArabic(schedule?.dateKey, schedule?.gregorianDate.orEmpty())
  }

  RedesignHomeScreen(
    state = RedesignHomeUiState(
      cityName = localizeCityNameArabic(rawCity),
      hijriDateText = schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      nextPrayerLabel = nextEntry?.let { prayerLabelAr(it.prayer) } ?: "—",
      nextPrayerTime = nextEntry?.let { formatTimeArabic12h(it.hour24, it.minute) } ?: "--:--",
      nextPrayerDateLine = dateAr,
      remainingText = "",
      prevPrayerLabel = prevEntry?.let { prayerLabelAr(it.prayer) } ?: "—",
      prevPrayerTime = prevEntry?.let { formatTimeArabic12h(it.hour24, it.minute) } ?: "--:--",
      progressFraction = progressFraction,
      prayers = slots,
      prevEntryEpochMillis = prevEntry?.epochMillis ?: 0L,
      nextEntryEpochMillis = nextEntry?.epochMillis ?: 0L,
    ),
    actions = RedesignHomeActions(
      onSelectDockTab = onSelectDockTab,
      onOpenSettings = onOpenSettings,
      onOpenTools = onOpenTools,
      onOpenLocation = onOpenLocation,
      onOpenPrayerRow = onOpenPrayerRow,
    ),
    countdownFlow = prayerViewModel.countdownTextFlow,
    countdownFormatter = ::formatCountdownArabic,
  )
}

@Composable
fun RedesignQuranRoute(
  prayerViewModel: PrayerDashboardViewModel,
  quranViewModel: QuranViewModel,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onOpenLocation: () -> Unit,
) {
  val context = LocalContext.current
  val prayerUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val quranUi by quranViewModel.uiState.collectAsStateWithLifecycle()
  val selected = quranUi.selectedSurah

  if (selected != null) {
    val firstPage = selected.ayahs.firstOrNull()?.page
      ?: BundledQuranStore.getStartingPageForSurah(selected.meta.number, context)
    val firstJuz = selected.ayahs.firstOrNull()?.juz ?: 1
    val ayahDisplays = remember(selected.meta.number, selected.ayahs.size) {
      selected.ayahs.map { RedesignAyahDisplay(it.numberInSurah, it.arabicText) }
    }
    RedesignMushafReaderScreen(
      state = RedesignMushafReaderUiState(
        surahNameAr = selected.meta.arabicName,
        surahNumber = selected.meta.number,
        isMakki = selected.meta.revelationType.equals("Meccan", ignoreCase = true),
        ayahCount = selected.meta.ayahCount,
        juz = firstJuz,
        pageNumber = firstPage,
        ayahs = ayahDisplays,
      ),
      onBack = { quranViewModel.closeSurah() },
      onSelectDockTab = onSelectDockTab,
    )
    return
  }

  if (quranUi.isLoadingSurah) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(RedesignColors.backgroundBrush),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(
        color = RedesignColors.goldBase,
      )
    }
    return
  }

  val baseSurahs = if (quranUi.searchQuery.isNotBlank()) quranUi.filteredSurahs else quranUi.surahs
  val displayed = when (quranUi.directoryTab) {
    2 -> baseSurahs.filter { meta -> quranUi.bookmarks.any { it.surahNumber == meta.number } }
    else -> baseSurahs
  }

  val resumeMeta = quranUi.surahs.firstOrNull { it.number == quranUi.lastSurahNumber }
  val resumeProgress = if (resumeMeta != null && resumeMeta.ayahCount > 0) {
    (quranUi.lastAyahNumber.toFloat() / resumeMeta.ayahCount.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }
  val currentPrayer = prayerUi.schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer
  val rawCity = prayerUi.schedule?.cityName ?: prayerUi.settings.activeCity.name

  val surahItems = remember(displayed, quranUi.bookmarks, context) {
    displayed.map { meta ->
      val realStartPage = BundledQuranStore.getStartingPageForSurah(meta.number, context)
      RedesignSurahItem(
        number = meta.number,
        nameAr = meta.arabicName,
        isMakki = meta.revelationType.equals("Meccan", ignoreCase = true),
        ayahCount = meta.ayahCount,
        startPage = realStartPage,
        juz = ((realStartPage - 1) / 20 + 1).coerceIn(1, 30),
      )
    }
  }

  RedesignQuranListScreen(
    state = RedesignQuranListUiState(
      cityName = localizeCityNameArabic(rawCity),
      hijriDateText = prayerUi.schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      searchQuery = quranUi.searchQuery,
      activeTabIndex = quranUi.directoryTab.coerceIn(0, 2),
      resumeSurahName = ensureSingleSurahPrefix(resumeMeta?.arabicName ?: quranUi.lastSurahName),
      resumeJuz = ((quranUi.lastPageNumber - 1) / 20 + 1).coerceIn(1, 30),
      resumeAyah = quranUi.lastAyahNumber,
      resumeProgress = resumeProgress,
      surahs = surahItems,
    ),
    actions = RedesignQuranListActions(
      onSearchQueryChange = { quranViewModel.updateSearchQuery(it) },
      onSelectTab = { quranViewModel.setDirectoryTab(it) },
      onResumeClick = { quranViewModel.openSurah(quranUi.lastSurahNumber, quranUi.lastAyahNumber) },
      onSelectSurah = { quranViewModel.openSurah(it.number, null) },
      onSelectDockTab = onSelectDockTab,
      onOpenLocation = onOpenLocation,
    ),
  )
}

@Composable
fun RedesignQiblaRoute(
  prayerViewModel: PrayerDashboardViewModel,
  onSelectDockTab: (RedesignDockTab) -> Unit,
) {
  val uiState by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val compassState = prayerViewModel.compassState.collectAsStateWithLifecycle()
  val schedule = uiState.schedule
  val lat = schedule?.latitude ?: uiState.settings.activeCity.latitude
  val lon = schedule?.longitude ?: uiState.settings.activeCity.longitude
  val qiblaBearing = (schedule?.qiblaBearingDegrees ?: 0.0).toFloat()
  val distKm = remember(lat, lon) { haversineDistanceKm(lat, lon, 21.4225, 39.8262) }
  val formattedDist = remember(distKm) {
    NumberFormat.getIntegerInstance(Locale.US).format(distKm.toInt())
  }
  val coordsFormatted = remember(lat, lon) { formatQiblaCoordinates(lat, lon) }
  val directionAr = remember(qiblaBearing) { bearingToArabicDirection(qiblaBearing.toDouble()) }
  val isAligned by remember(qiblaBearing) {
    derivedStateOf {
      val diff = abs((((qiblaBearing - compassState.value.azimuthDegrees) + 540f) % 360f) - 180f)
      diff <= 8f
    }
  }
  val currentPrayer = schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer
  val rawCity = schedule?.cityName?.ifBlank { uiState.settings.activeCity.name }
    ?: uiState.settings.activeCity.name

  RedesignQiblaScreen(
    state = RedesignQiblaUiState(
      cityName = localizeCityNameArabic(rawCity),
      hijriDateText = schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      qiblaBearingDeg = qiblaBearing,
      deviceAzimuthDeg = compassState.value.azimuthDegrees,
      distanceKmFormatted = formattedDist,
      isAligned = isAligned,
      directionLabelAr = directionAr,
      coordinatesText = coordsFormatted,
    ),
    onRefreshLocation = { prayerViewModel.refreshGpsLocation() },
    onSelectDockTab = onSelectDockTab,
  )
}

@Composable
fun RedesignAthkarRoute(
  prayerViewModel: PrayerDashboardViewModel,
  worshipViewModel: WorshipViewModel,
  initialStartInCounter: Boolean,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onOpenLocation: () -> Unit,
) {
  val prayerUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val items by worshipViewModel.dailyDhikrList.collectAsStateWithLifecycle()
  val totalDone by worshipViewModel.dailyDhikrTotal.collectAsStateWithLifecycle()
  val totalGoal by worshipViewModel.dailyDhikrGoal.collectAsStateWithLifecycle()

  var activeTab by remember { mutableIntStateOf(if (initialStartInCounter) 1 else 0) }
  var activeCategory by remember { mutableStateOf<String?>(if (initialStartInCounter) "التسبيح" else null) }
  var currentIndex by remember { mutableIntStateOf(0) }

  val categories = remember {
    listOf(
      RedesignAthkarCategoryItem("morning", "أذكار الصباح", "بعد الفجر إلى الضحى", Icons.Outlined.WbSunny),
      RedesignAthkarCategoryItem("evening", "أذكار المساء", "بعد العصر إلى المغرب", Icons.Outlined.WbTwilight),
      RedesignAthkarCategoryItem("sleep", "أذكار النوم", "قبل النوم", Icons.Outlined.Bedtime),
      RedesignAthkarCategoryItem("wakeup", "أذكار الاستيقاظ", "بعد الاستيقاظ", Icons.Outlined.NightsStay),
      RedesignAthkarCategoryItem("after_prayer", "أذكار بعد الصلاة", "بعد كل صلاة مفروضة", Icons.Outlined.DoneAll),
      RedesignAthkarCategoryItem("ruqyah", "الرقية الشرعية", "للرقية والشفاء", Icons.Outlined.Healing),
      RedesignAthkarCategoryItem("travel", "أذكار السفر", "عند السفر والخروج", Icons.Outlined.FlightTakeoff),
      RedesignAthkarCategoryItem("tasbeeh", "التسبيح", "عدّاد رقمي", Icons.Outlined.Adjust),
    )
  }

  val activeItem: DailyDhikrEntity? = items.getOrNull(currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)))

  if (activeCategory != null && activeItem != null) {
    RedesignDhikrCounterScreen(
      state = RedesignDhikrCounterUiState(
        categoryTitle = activeCategory.orEmpty(),
        currentIndex = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
        totalCount = items.size,
        dhikrText = activeItem.arabicPhrase,
        sourceLabel = activeItem.transliteration.ifBlank { "من الأذكار اليومية" },
        repeatLabel = "تقال ${activeItem.targetCount} مرة",
        doneRepeats = activeItem.count,
        targetRepeats = activeItem.targetCount,
      ),
      onBack = { activeCategory = null },
      onIncrement = { worshipViewModel.incrementDailyDhikr(activeItem, 1) },
      onPrevious = {
        if (currentIndex > 0) currentIndex -= 1
      },
      onNext = {
        if (currentIndex < items.lastIndex) currentIndex += 1
      },
      onSelectDockTab = onSelectDockTab,
    )
    return
  }

  val currentPrayer = prayerUi.schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer
  val rawCity = prayerUi.schedule?.cityName ?: prayerUi.settings.activeCity.name

  RedesignAthkarListScreen(
    state = RedesignAthkarListUiState(
      cityName = localizeCityNameArabic(rawCity),
      hijriDateText = prayerUi.schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      activeTabIndex = activeTab,
      resumeTitle = activeItem?.arabicPhrase?.take(22) ?: "أذكار الصباح",
      resumeDone = totalDone,
      resumeTotal = totalGoal.coerceAtLeast(1),
      categories = categories,
    ),
    onResumeClick = {
      activeCategory = "ورد اليوم"
    },
    onSelectTab = { index ->
      activeTab = index
      if (index == 1) {
        activeCategory = "التسبيح"
      }
    },
    onCategoryClick = { cat ->
      activeCategory = cat.titleAr
    },
    onSelectDockTab = onSelectDockTab,
    onLocationClick = onOpenLocation,
  )
}

@Suppress("LongParameterList")
@Composable
fun RedesignSettingsRoute(
  settings: UserAppSettings,
  useNewUi: Boolean,
  onToggleNewUi: (Boolean) -> Unit,
  onBack: () -> Unit,
  onToggleDarkMode: (Boolean) -> Unit,
  onToggleAzan: (Boolean) -> Unit,
  onOpenClassicSettings: () -> Unit,
) {
  RedesignSettingsScreen(
    state = RedesignSettingsUiState(
      methodLabel = settings.calculationMethod.displayName,
      hijriCalendarLabel = if (settings.hijriDayAdjustment == 0) "رؤية الهلال" else "تعديل ${settings.hijriDayAdjustment}",
      adjustmentLabel = if (settings.hijriDayAdjustment == 0) "تلقائي" else "${settings.hijriDayAdjustment} يوم",
      azanEnabled = settings.fullScreenAzanEnabled,
      preReminderLabel = if (settings.preReminder15mEnabled) "${settings.preReminderMinutes} دقائق" else "إيقاف",
      azanSoundLabel = settings.customAzanUri?.substringAfterLast('/') ?: "الأذان الافتراضي",
      skyBackgroundLabel = "تتغير مع الفترة",
      darkModeEnabled = settings.themeMode != ThemeMode.LIGHT,
      numeralsLabel = "123",
      mushafFontSizeLabel = "افتراضي",
      morningAthkarLabel = formatTimeArabic12h(settings.morningAthkarHour, settings.morningAthkarMinute),
      eveningAthkarLabel = formatTimeArabic12h(settings.eveningAthkarHour, settings.eveningAthkarMinute),
      versionName = BuildConfig.VERSION_NAME,
    ),
    useNewUi = useNewUi,
    onUseNewUiToggle = onToggleNewUi,
    onBack = onBack,
    onMethodClick = onOpenClassicSettings,
    onHijriCalendarClick = onOpenClassicSettings,
    onAdjustmentClick = onOpenClassicSettings,
    onAzanToggle = onToggleAzan,
    onPreReminderClick = onOpenClassicSettings,
    onAzanSoundClick = onOpenClassicSettings,
    onSkyBackgroundClick = onOpenClassicSettings,
    onDarkModeToggle = onToggleDarkMode,
    onNumeralsClick = onOpenClassicSettings,
    onMushafFontSizeClick = onOpenClassicSettings,
    onMorningAthkarClick = onOpenClassicSettings,
    onEveningAthkarClick = onOpenClassicSettings,
  )
}

@Composable
fun RedesignToolsRoute(
  prayerViewModel: PrayerDashboardViewModel,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onOpenTool: (String) -> Unit,
  onOpenLocation: () -> Unit,
) {
  val prayerUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val schedule = prayerUi.schedule
  val rawCity = schedule?.cityName?.ifBlank { prayerUi.settings.activeCity.name }
    ?: prayerUi.settings.activeCity.name
  val currentPrayer = schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer

  val tools = remember {
    listOf(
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
    )
  }

  RedesignToolsScreen(
    state = RedesignToolsUiState(
      cityName = localizeCityNameArabic(rawCity),
      hijriDateText = schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      tools = tools,
    ),
    onToolClick = { item -> onOpenTool(item.id) },
    onSelectDockTab = onSelectDockTab,
    onLocationClick = onOpenLocation,
  )
}
