package com.taha.azanquran.ui.screens.redesign

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.viewmodel.PrayerDashboardViewModel
import com.taha.azanquran.ui.viewmodel.QuranViewModel
import com.taha.azanquran.ui.viewmodel.WorshipViewModel
import java.text.NumberFormat
import java.util.Locale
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

private fun prayerLabelAr(prayer: PrayerName): String = when (prayer) {
  PrayerName.FAJR -> "الفجر"
  PrayerName.SUNRISE -> "الشروق"
  PrayerName.DHUHR -> "الظهر"
  PrayerName.ASR -> "العصر"
  PrayerName.MAGHRIB -> "المغرب"
  PrayerName.ISHA -> "العشاء"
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
  val countdown by prayerViewModel.countdownTextFlow.collectAsStateWithLifecycle()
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
      formattedTime = entry?.formattedTime ?: "--:--",
      isPast = isPast,
      isNext = isNext,
    )
  }

  RedesignHomeScreen(
    state = RedesignHomeUiState(
      cityName = schedule?.cityName?.ifBlank { uiState.settings.activeCity.name } ?: uiState.settings.activeCity.name,
      hijriDateText = schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      nextPrayerLabel = nextEntry?.let { prayerLabelAr(it.prayer) } ?: "—",
      nextPrayerTime = nextEntry?.formattedTime ?: "--:--",
      nextPrayerDateLine = schedule?.gregorianDate.orEmpty(),
      remainingText = formatCountdownArabic(countdown),
      prevPrayerLabel = prevEntry?.let { prayerLabelAr(it.prayer) } ?: "—",
      prevPrayerTime = prevEntry?.formattedTime ?: "--:--",
      progressFraction = progressFraction,
      prayers = slots,
    ),
    actions = RedesignHomeActions(
      onSelectDockTab = onSelectDockTab,
      onOpenSettings = onOpenSettings,
      onOpenTools = onOpenTools,
      onOpenLocation = onOpenLocation,
      onOpenPrayerRow = onOpenPrayerRow,
    ),
  )
}

@Composable
fun RedesignQuranRoute(
  prayerViewModel: PrayerDashboardViewModel,
  quranViewModel: QuranViewModel,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onOpenLocation: () -> Unit,
) {
  val prayerUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val quranUi by quranViewModel.uiState.collectAsStateWithLifecycle()
  val selected = quranUi.selectedSurah

  if (selected != null) {
    val firstPage = selected.ayahs.firstOrNull()?.page ?: quranUi.lastPageNumber
    val firstJuz = selected.ayahs.firstOrNull()?.juz ?: 1
    RedesignMushafReaderScreen(
      state = RedesignMushafReaderUiState(
        surahNameAr = selected.meta.arabicName,
        surahNumber = selected.meta.number,
        isMakki = selected.meta.revelationType.equals("Meccan", ignoreCase = true),
        ayahCount = selected.meta.ayahCount,
        juz = firstJuz,
        pageNumber = firstPage,
        ayahs = selected.ayahs.map { RedesignAyahDisplay(it.numberInSurah, it.arabicText) },
      ),
      onBack = { quranViewModel.closeSurah() },
      onSelectDockTab = onSelectDockTab,
    )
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

  RedesignQuranListScreen(
    state = RedesignQuranListUiState(
      cityName = prayerUi.schedule?.cityName ?: prayerUi.settings.activeCity.name,
      hijriDateText = prayerUi.schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      searchQuery = quranUi.searchQuery,
      activeTabIndex = quranUi.directoryTab.coerceIn(0, 2),
      resumeSurahName = resumeMeta?.arabicName?.let { "سورة $it" } ?: quranUi.lastSurahName,
      resumeJuz = ((quranUi.lastPageNumber - 1) / 20 + 1).coerceIn(1, 30),
      resumeAyah = quranUi.lastAyahNumber,
      resumeProgress = resumeProgress,
      surahs = displayed.map { meta ->
        RedesignSurahItem(
          number = meta.number,
          nameAr = meta.arabicName,
          isMakki = meta.revelationType.equals("Meccan", ignoreCase = true),
          ayahCount = meta.ayahCount,
          startPage = quranUi.bookmarks.firstOrNull { it.surahNumber == meta.number }?.pageNumber
            ?: ((meta.number - 1) * 5 + 1).coerceAtMost(604),
          juz = ((meta.number - 1) * 30 / 114 + 1).coerceIn(1, 30),
        )
      },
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
  val compass by prayerViewModel.compassState.collectAsStateWithLifecycle()
  val schedule = uiState.schedule
  val lat = schedule?.latitude ?: uiState.settings.activeCity.latitude
  val lon = schedule?.longitude ?: uiState.settings.activeCity.longitude
  val qiblaBearing = (schedule?.qiblaBearingDegrees ?: 0.0).toFloat()
  val distKm = haversineDistanceKm(lat, lon, 21.4225, 39.8262)
  val formattedDist = remember(distKm) {
    NumberFormat.getIntegerInstance(Locale.US).format(distKm.toInt())
  }
  val diff = kotlin.math.abs((((qiblaBearing - compass.azimuthDegrees) + 540f) % 360f) - 180f)
  val currentPrayer = schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer

  RedesignQiblaScreen(
    state = RedesignQiblaUiState(
      cityName = schedule?.cityName?.ifBlank { uiState.settings.activeCity.name } ?: uiState.settings.activeCity.name,
      hijriDateText = schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      qiblaBearingDeg = qiblaBearing,
      deviceAzimuthDeg = compass.azimuthDegrees,
      distanceKmFormatted = formattedDist,
      isAligned = diff <= 8f,
      directionLabelAr = bearingToArabicDirection(qiblaBearing.toDouble()),
      coordinatesText = String.format(Locale.US, "%.4f, %.4f", lat, lon),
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

  RedesignAthkarListScreen(
    state = RedesignAthkarListUiState(
      cityName = prayerUi.schedule?.cityName ?: prayerUi.settings.activeCity.name,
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
      morningAthkarLabel = String.format(Locale.US, "%02d:%02d ص", settings.morningAthkarHour, settings.morningAthkarMinute),
      eveningAthkarLabel = String.format(Locale.US, "%02d:%02d م", settings.eveningAthkarHour, settings.eveningAthkarMinute),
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
