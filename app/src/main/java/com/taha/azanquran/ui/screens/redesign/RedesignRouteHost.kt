package com.taha.azanquran.ui.screens.redesign

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.audio.TasbeehHapticIntensity
import com.taha.azanquran.audio.rememberTasbeehHapticEngine
import com.taha.azanquran.audio.rememberTasbeehSoundPlayer
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.HisnAlMuslimCatalog
import com.taha.azanquran.domain.dhikr.HisnCategory
import com.taha.azanquran.domain.dhikr.HisnSupplication
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.prayer.RamadanImsakiyahCalculator
import com.taha.azanquran.domain.prayer.SunnahFastType
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.notifications.DeviceCompatibilityHelper
import com.taha.azanquran.ui.components.AddCustomDhikrDialog
import com.taha.azanquran.ui.components.DailyInspirationCard
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RamadanDashboardHeaderCard
import com.taha.azanquran.ui.screens.BatteryRestrictionBannerCard
import com.taha.azanquran.ui.screens.ExactAlarmPermissionBannerCard
import com.taha.azanquran.ui.screens.FastingTrackerCard
import com.taha.azanquran.ui.screens.IslamicEventsCard
import com.taha.azanquran.ui.screens.MosqueQuietModeQuickCard
import com.taha.azanquran.ui.screens.NightMilestonesCard
import com.taha.azanquran.ui.screens.NotificationsDisabledBannerCard
import com.taha.azanquran.ui.screens.PermissionsBannerCard
import com.taha.azanquran.ui.screens.PrimaryMosqueIqamahCard
import com.taha.azanquran.ui.screens.TodayHijriCard
import com.taha.azanquran.ui.theme.RedesignModalTheme
import com.taha.azanquran.ui.theme.ensureSingleSurahPrefix
import com.taha.azanquran.ui.viewmodel.PrayerDashboardViewModel
import com.taha.azanquran.ui.viewmodel.QuranViewModel
import com.taha.azanquran.ui.viewmodel.WorshipViewModel
import com.taha.azanquran.domain.model.HomeCardId
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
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

/** Formats time respecting [use24Hour] and app language direction. */
internal fun formatLocalizedTime(hour24: Int, minute: Int, use24Hour: Boolean, isAr: Boolean): String = when {
  use24Hour -> String.format(Locale.US, "%02d:%02d", hour24.coerceIn(0, 23), minute.coerceIn(0, 59))
  isAr -> formatTimeArabic12h(hour24, minute)
  else -> {
    val suffix = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
      hour24 == 0 -> 12
      hour24 > 12 -> hour24 - 12
      else -> hour24
    }
    String.format(Locale.US, "%d:%02d %s", hour12, minute.coerceIn(0, 59), suffix)
  }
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

private fun formatCountdownLocalized(raw: String, isAr: Boolean): String {
  val parts = raw.split(":")
  if (parts.size < 2) return raw
  val hours = parts[0].toIntOrNull() ?: 0
  val minutes = parts[1].toIntOrNull() ?: 0
  return if (isAr) {
    when {
      hours > 0 && minutes > 0 -> "باقي $hours ساعة و$minutes دقيقة"
      hours > 0 -> "باقي $hours ساعة"
      minutes > 0 -> "باقي $minutes دقيقة"
      else -> "أقل من دقيقة"
    }
  } else {
    when {
      hours > 0 && minutes > 0 -> "In ${hours}h ${minutes}m"
      hours > 0 -> "In ${hours}h"
      minutes > 0 -> "In ${minutes}m"
      else -> "Less than 1m"
    }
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

private fun bearingToDirection(deg: Double, isAr: Boolean): String {
  val normalized = ((deg % 360.0) + 360.0) % 360.0
  return if (isAr) {
    when {
      normalized < 22.5 || normalized >= 337.5 -> "شمال"
      normalized < 67.5 -> "شمال شرق"
      normalized < 112.5 -> "شرق"
      normalized < 157.5 -> "جنوب شرق"
      normalized < 202.5 -> "جنوب"
      normalized < 247.5 -> "جنوب غرب"
      normalized < 292.5 -> "غرب"
      else -> "شمال غرب"
    }
  } else {
    when {
      normalized < 22.5 || normalized >= 337.5 -> "North"
      normalized < 67.5 -> "Northeast"
      normalized < 112.5 -> "East"
      normalized < 157.5 -> "Southeast"
      normalized < 202.5 -> "South"
      normalized < 247.5 -> "Southwest"
      normalized < 292.5 -> "West"
      else -> "Northwest"
    }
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
  hasLocationPermission: Boolean = true,
  hasNotificationPermission: Boolean = true,
  onRequestLocation: () -> Unit = onOpenLocation,
  onRequestNotification: () -> Unit = {},
  onOpenOptimizationGuide: () -> Unit = onOpenSettings,
  onToggleMosqueQuietMode: () -> Unit = {},
  onOpenHijriConverter: () -> Unit = {},
  onOpenImsakiyah: () -> Unit = {},
  onOpenMosqueDirectory: () -> Unit = {},
  onToggleTodayFasting: () -> Unit = {},
  onToggleFastingDay: (String, String, SunnahFastType) -> Unit = { _, _, _ -> },
  onOpenAddCustomEvent: () -> Unit = {},
  onDeleteCustomEvent: (Long) -> Unit = {},
  onToggleRamadanCheckin: (String, String) -> Unit = { _, _ -> },
  pendingHomeSection: String? = null,
  onConsumePendingHomeSection: () -> Unit = {},
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val strings = LocalAppStrings.current
  val uiState by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val settings = uiState.settings
  val isAr = settings.language.isRtl
  val use24h = settings.use24Hour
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

  var batteryDiagnostics by remember {
    mutableStateOf(DeviceCompatibilityHelper.inspectBatteryDiagnostics(context))
  }
  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        batteryDiagnostics = DeviceCompatibilityHelper.inspectBatteryDiagnostics(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val homeLayout = remember(settings.homeLayoutConfig) {
    settings.homeLayoutConfig.normalized()
  }
  val visibleOptionalCards = remember(homeLayout) {
    homeLayout.visibleOrderedCards()
  }
  val ramadanStatus = remember(uiState.currentHijriDate, settings.ramadanPreviewModeEnabled) {
    uiState.currentHijriDate?.let { hijri ->
      RamadanImsakiyahCalculator.detectRamadanStatus(
        hijriDate = hijri,
        previewEnabled = settings.ramadanPreviewModeEnabled,
      )
    }
  }
  val primaryMosque = remember(uiState.savedMosques) {
    uiState.savedMosques.firstOrNull { it.isPrimary } ?: uiState.savedMosques.firstOrNull()
  }

  val scrollState = rememberScrollState()
  LaunchedEffect(pendingHomeSection) {
    if (!pendingHomeSection.isNullOrBlank()) {
      // Scroll smoothly down into the optional cards area so inspiration/fasting/events cards are visible.
      scrollState.animateScrollTo(scrollState.maxValue.coerceAtLeast(1400))
      onConsumePendingHomeSection()
    }
  }

  val slots = DISPLAY_PRAYERS.map { prayer ->
    val entry = entries.firstOrNull { it.prayer == prayer }
    val isNext = nextEntry?.prayer == prayer
    val isPast = entry != null && !isNext && entry.epochMillis <= now
    RedesignPrayerSlot(
      prayer = prayer,
      labelAr = if (isAr) prayerLabelAr(prayer) else strings.prayerLabel(prayer),
      formattedTime = entry?.let { formatLocalizedTime(it.hour24, it.minute, use24h, isAr) } ?: "--:--",
      isPast = isPast,
      isNext = isNext,
    )
  }

  val rawCity = schedule?.cityName?.ifBlank { settings.activeCity.name } ?: settings.activeCity.name
  val displayCity = if (isAr) localizeCityNameArabic(rawCity) else rawCity
  val dateLine = remember(schedule?.dateKey, schedule?.gregorianDate, isAr) {
    if (isAr) formatGregorianArabic(schedule?.dateKey, schedule?.gregorianDate.orEmpty())
    else schedule?.gregorianDate.orEmpty()
  }

  val notificationsBlocked = !hasNotificationPermission || !batteryDiagnostics.areNotificationsEnabled
  val exactAlarmBlocked = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
    !batteryDiagnostics.canScheduleExactAlarms
  val showBanners = notificationsBlocked || exactAlarmBlocked || !hasLocationPermission ||
    batteryDiagnostics.hasBatteryRestriction

  val belowContent: (@Composable () -> Unit)? = if (showBanners || visibleOptionalCards.isNotEmpty()) {
    {
      RedesignModalTheme(enabled = true) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (notificationsBlocked) {
            NotificationsDisabledBannerCard(
              language = settings.language,
              onOpenNotificationSettings = { DeviceCompatibilityHelper.openAppNotificationSettings(context) },
            )
          }
          if (exactAlarmBlocked) {
            ExactAlarmPermissionBannerCard(
              language = settings.language,
              onOpenExactAlarmSettings = { DeviceCompatibilityHelper.openExactAlarmSettings(context) },
            )
          }
          if (!hasLocationPermission) {
            PermissionsBannerCard(
              hasLocationPermission = hasLocationPermission,
              hasNotificationPermission = hasNotificationPermission,
              strings = strings,
              onRequestLocation = onRequestLocation,
              onRequestNotification = onRequestNotification,
            )
          }
          if (batteryDiagnostics.hasBatteryRestriction) {
            BatteryRestrictionBannerCard(
              uiState = uiState,
              onOpenOptimizationGuide = onOpenOptimizationGuide,
            )
          }
          visibleOptionalCards.forEach { cardId ->
            when (cardId) {
              HomeCardId.RAMADAN_HEADER -> {
                if (ramadanStatus?.isRamadanActive == true) {
                  RamadanDashboardHeaderCard(
                    ramadanStatus = ramadanStatus,
                    schedule = schedule,
                    settings = settings,
                    onToggleCheckin = onToggleRamadanCheckin,
                    onOpenImsakiyah = onOpenImsakiyah,
                  )
                }
              }
              HomeCardId.MOSQUE_QUIET_MODE -> {
                MosqueQuietModeQuickCard(
                  isActive = uiState.mosqueQuietActive,
                  remainingMinutes = uiState.mosqueQuietRemainingMinutes,
                  language = settings.language,
                  onToggle = onToggleMosqueQuietMode,
                )
              }
              HomeCardId.TODAY_HIJRI -> {
                TodayHijriCard(
                  uiState = uiState,
                  strings = strings,
                  onOpenHijriConverter = onOpenHijriConverter,
                )
              }
              HomeCardId.DAILY_INSPIRATION -> {
                DailyInspirationCard(language = settings.language)
              }
              HomeCardId.NIGHT_MILESTONES -> {
                uiState.nightMilestones?.let { milestones ->
                  NightMilestonesCard(
                    milestones = milestones,
                    language = settings.language,
                  )
                }
              }
              HomeCardId.PRIMARY_MOSQUE_IQAMAH -> {
                if (primaryMosque != null) {
                  PrimaryMosqueIqamahCard(
                    mosque = primaryMosque,
                    language = settings.language,
                    onManage = onOpenMosqueDirectory,
                  )
                }
              }
              HomeCardId.FASTING_TRACKER -> {
                FastingTrackerCard(
                  uiState = uiState,
                  onToggleTodayFasting = onToggleTodayFasting,
                  onToggleFastingDay = onToggleFastingDay,
                )
              }
              HomeCardId.ISLAMIC_EVENTS -> {
                IslamicEventsCard(
                  uiState = uiState,
                  onOpenAddEvent = onOpenAddCustomEvent,
                  onDeleteCustomEvent = onDeleteCustomEvent,
                )
              }
            }
          }
        }
      }
    }
  } else {
    null
  }

  RedesignHomeScreen(
    state = RedesignHomeUiState(
      cityName = displayCity,
      hijriDateText = schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      nextPrayerLabel = nextEntry?.let { if (isAr) prayerLabelAr(it.prayer) else strings.prayerLabel(it.prayer) } ?: "—",
      nextPrayerTime = nextEntry?.let { formatLocalizedTime(it.hour24, it.minute, use24h, isAr) } ?: "--:--",
      nextPrayerDateLine = dateLine,
      remainingText = "",
      prevPrayerLabel = prevEntry?.let { if (isAr) prayerLabelAr(it.prayer) else strings.prayerLabel(it.prayer) } ?: "—",
      prevPrayerTime = prevEntry?.let { formatLocalizedTime(it.hour24, it.minute, use24h, isAr) } ?: "--:--",
      progressFraction = progressFraction,
      prayers = slots,
      prevEntryEpochMillis = prevEntry?.epochMillis ?: 0L,
      nextEntryEpochMillis = nextEntry?.epochMillis ?: 0L,
      isRtl = isAr,
      nextAzanEyebrow = if (isAr) "الأذان القادم" else "NEXT ADHAN",
      todayScheduleTitle = if (isAr) "مواقيت اليوم" else "Today's Prayers",
    ),
    actions = RedesignHomeActions(
      onSelectDockTab = onSelectDockTab,
      onOpenSettings = onOpenSettings,
      onOpenTools = onOpenTools,
      onOpenLocation = onOpenLocation,
      onOpenPrayerRow = onOpenPrayerRow,
    ),
    countdownFlow = prayerViewModel.countdownTextFlow,
    countdownFormatter = { raw -> formatCountdownLocalized(raw, isAr) },
    scrollState = scrollState,
    belowRailContent = belowContent,
  )
}

@Composable
fun RedesignQuranRoute(
  prayerViewModel: PrayerDashboardViewModel,
  quranViewModel: QuranViewModel,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onOpenLocation: () -> Unit,
  miniPlayerSlot: (@Composable () -> Unit)? = null,
) {
  val context = LocalContext.current
  val prayerUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val quranUi by quranViewModel.uiState.collectAsStateWithLifecycle()
  val isAr = prayerUi.settings.language.isRtl

  val baseSurahs = if (quranUi.searchQuery.isNotBlank()) quranUi.filteredSurahs else quranUi.surahs
  val resumeMeta = quranUi.surahs.firstOrNull { it.number == quranUi.lastSurahNumber }
  val resumeProgress = if (resumeMeta != null && resumeMeta.ayahCount > 0) {
    (quranUi.lastAyahNumber.toFloat() / resumeMeta.ayahCount.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }
  val currentPrayer = prayerUi.schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer
  val rawCity = prayerUi.schedule?.cityName ?: prayerUi.settings.activeCity.name

  val surahItems = remember(baseSurahs, context) {
    baseSurahs.map { meta ->
      val realStartPage = BundledQuranStore.getStartingPageForSurah(meta.number, context)
      RedesignSurahItem(
        number = meta.number,
        nameAr = meta.arabicName,
        nameEn = meta.englishName,
        isMakki = meta.revelationType.equals("Meccan", ignoreCase = true),
        ayahCount = meta.ayahCount,
        startPage = realStartPage,
        juz = ((realStartPage - 1) / 20 + 1).coerceIn(1, 30),
      )
    }
  }

  val resumeTitle = if (isAr) {
    ensureSingleSurahPrefix(resumeMeta?.arabicName ?: quranUi.lastSurahName)
  } else {
    resumeMeta?.englishName ?: quranUi.lastSurahName
  }

  RedesignQuranListScreen(
    state = RedesignQuranListUiState(
      cityName = if (isAr) localizeCityNameArabic(rawCity) else rawCity,
      hijriDateText = prayerUi.schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      searchQuery = quranUi.searchQuery,
      activeTabIndex = quranUi.directoryTab.coerceIn(0, 2),
      resumeSurahName = resumeTitle,
      resumeJuz = ((quranUi.lastPageNumber - 1) / 20 + 1).coerceIn(1, 30),
      resumeAyah = quranUi.lastAyahNumber,
      resumeProgress = resumeProgress,
      surahs = surahItems,
      isRtl = isAr,
      bookmarks = quranUi.bookmarks,
    ),
    actions = RedesignQuranListActions(
      onSearchQueryChange = { quranViewModel.updateSearchQuery(it) },
      onSelectTab = { quranViewModel.setDirectoryTab(it) },
      onResumeClick = {
        quranViewModel.openFullScreenMushafForSurah(
          surahNumber = quranUi.lastSurahNumber.coerceIn(1, 114),
          ayahNumber = quranUi.lastAyahNumber.coerceAtLeast(1),
        )
      },
      onSelectSurah = { surah ->
        quranViewModel.openFullScreenMushafForSurah(surah.number, 1)
      },
      onSelectJuz = { juz ->
        quranViewModel.openFullScreenMushafForJuz(juz)
      },
      onSelectBookmark = { bm ->
        quranViewModel.openMushafAtAyah(bm.surahNumber, bm.ayahNumber, bm.pageNumber)
      },
      onDeleteBookmark = { bm ->
        quranViewModel.removeBookmark(bm)
      },
      onOpenFullScreenMushaf = {
        quranViewModel.openFullScreenMushaf(quranUi.lastPageNumber.coerceIn(1, 604))
      },
      onOpenKhatmah = {
        quranViewModel.continueKhatmahWird()
      },
      onSelectDockTab = onSelectDockTab,
      onOpenLocation = onOpenLocation,
    ),
    miniPlayerSlot = miniPlayerSlot,
  )
}

@Composable
fun RedesignQiblaRoute(
  prayerViewModel: PrayerDashboardViewModel,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  hasLocationPermission: Boolean = true,
  onRequestLocation: () -> Unit = { prayerViewModel.refreshGpsLocation() },
) {
  val uiState by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val compassState = prayerViewModel.compassState.collectAsStateWithLifecycle()
  val isAr = uiState.settings.language.isRtl
  val schedule = uiState.schedule
  val lat = schedule?.latitude ?: uiState.settings.activeCity.latitude
  val lon = schedule?.longitude ?: uiState.settings.activeCity.longitude
  val qiblaBearing = (schedule?.qiblaBearingDegrees ?: 0.0).toFloat()
  val distKm = remember(lat, lon) { haversineDistanceKm(lat, lon, 21.4225, 39.8262) }
  val formattedDist = remember(distKm) {
    NumberFormat.getIntegerInstance(Locale.US).format(distKm.toInt())
  }
  val coordsFormatted = remember(lat, lon) { formatQiblaCoordinates(lat, lon) }
  val directionLabel = remember(qiblaBearing, isAr) {
    bearingToDirection(qiblaBearing.toDouble(), isAr)
  }
  val isAligned by remember(qiblaBearing) {
    derivedStateOf {
      val diff = abs((((qiblaBearing - compassState.value.azimuthDegrees) + 540f) % 360f) - 180f)
      diff <= 4f
    }
  }
  val currentPrayer = schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer
  val rawCity = schedule?.cityName?.ifBlank { uiState.settings.activeCity.name }
    ?: uiState.settings.activeCity.name

  RedesignQiblaScreen(
    state = RedesignQiblaUiState(
      cityName = if (isAr) localizeCityNameArabic(rawCity) else rawCity,
      hijriDateText = schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      qiblaBearingDeg = qiblaBearing,
      deviceAzimuthDeg = compassState.value.azimuthDegrees,
      distanceKmFormatted = formattedDist,
      isAligned = isAligned,
      directionLabelAr = directionLabel,
      coordinatesText = coordsFormatted,
      hasSensor = compassState.value.hasSensor,
      needsCalibration = compassState.value.needsCalibration,
      latitude = lat,
      longitude = lon,
      distanceKmInt = distKm.toInt(),
      language = uiState.settings.language,
    ),
    onRefreshLocation = {
      if (hasLocationPermission) prayerViewModel.refreshGpsLocation() else onRequestLocation()
    },
    onSelectDockTab = onSelectDockTab,
  )
}

private const val HISN_BOOKMARKS_PREFS = "taha_hisn_bookmarks"
private const val KEY_BOOKMARKED_IDS = "bookmarked_ids"

private fun resolveHisnItemsForCategory(categoryId: String): List<HisnSupplication> = when (categoryId.lowercase(Locale.ROOT)) {
  "morning" -> HisnAlMuslimCatalog.morningItems()
  "evening" -> HisnAlMuslimCatalog.eveningItems()
  "sleep" -> HisnAlMuslimCatalog.forCategory(HisnCategory.SLEEP_WAKING).filter { it.id == "sw_1" }
  "wakeup" -> HisnAlMuslimCatalog.forCategory(HisnCategory.SLEEP_WAKING).filter { it.id == "sw_2" }
  "after_prayer" -> HisnAlMuslimCatalog.forCategory(HisnCategory.AFTER_PRAYER)
  "ruqyah" -> HisnAlMuslimCatalog.forCategory(HisnCategory.RUQYAH_PROTECTION)
  "travel" -> HisnAlMuslimCatalog.forCategory(HisnCategory.TRAVEL)
  "adhan_food" -> HisnAlMuslimCatalog.forCategory(HisnCategory.ADHAN_FOOD)
  "anxiety_sorrow" -> HisnAlMuslimCatalog.forCategory(HisnCategory.ANXIETY_SORROW)
  "istikharah" -> HisnAlMuslimCatalog.forCategory(HisnCategory.ISTIKHARAH)
  "rain_wind" -> HisnAlMuslimCatalog.forCategory(HisnCategory.RAIN_WIND)
  "home_mosque" -> HisnAlMuslimCatalog.forCategory(HisnCategory.HOME_MOSQUE)
  else -> emptyList()
}

private fun findCategoryIdForSupplication(item: HisnSupplication): String = when {
  item.id == "sw_1" -> "sleep"
  item.id == "sw_2" -> "wakeup"
  item.category == HisnCategory.MORNING_EVENING && item.timeOfDay == com.taha.azanquran.domain.dhikr.HisnTimeOfDay.EVENING_ONLY -> "evening"
  item.category == HisnCategory.MORNING_EVENING -> "morning"
  else -> item.category.key
}

data class RedesignAthkarCallbacks(
  val onSelectDockTab: (RedesignDockTab) -> Unit,
  val onOpenLocation: () -> Unit,
  val onConsumeInitialAthkarPeriod: () -> Unit = {},
)

@Composable
fun RedesignAthkarRoute(
  prayerViewModel: PrayerDashboardViewModel,
  worshipViewModel: WorshipViewModel,
  initialStartInCounter: Boolean,
  callbacks: RedesignAthkarCallbacks,
  initialAthkarPeriod: String? = null,
) {
  val onSelectDockTab = callbacks.onSelectDockTab
  val onOpenLocation = callbacks.onOpenLocation
  val onConsumeInitialAthkarPeriod = callbacks.onConsumeInitialAthkarPeriod
  val context = LocalContext.current
  val view = LocalView.current
  val hapticEngine = rememberTasbeehHapticEngine()
  val soundPlayer = rememberTasbeehSoundPlayer()

  val prayerUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val settings: UserAppSettings = prayerUi.settings
  val language = settings.language
  val isAr = language.isRtl
  val items by worshipViewModel.dailyDhikrList.collectAsStateWithLifecycle()
  val totalDone by worshipViewModel.dailyDhikrTotal.collectAsStateWithLifecycle()
  val totalGoal by worshipViewModel.dailyDhikrGoal.collectAsStateWithLifecycle()

  val hisnDailyDateKey = remember {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
  }
  val hisnPrefs = remember(context) {
    context.applicationContext.getSharedPreferences("taha_hisn_daily_progress", Context.MODE_PRIVATE)
  }
  val bookmarkPrefs = remember(context) {
    context.applicationContext.getSharedPreferences(HISN_BOOKMARKS_PREFS, Context.MODE_PRIVATE)
  }
  val hisnTapProgress = remember(hisnDailyDateKey) {
    mutableStateMapOf<String, Int>().apply {
      val savedDate = hisnPrefs.getString("date_key", null)
      if (savedDate == hisnDailyDateKey) {
        hisnPrefs.all.forEach { (k, v) ->
          if (k.startsWith("count_") && v is Int) {
            put(k.removePrefix("count_"), v)
          }
        }
      }
    }
  }
  var bookmarkedIds by remember {
    mutableStateOf(bookmarkPrefs.getStringSet(KEY_BOOKMARKED_IDS, emptySet())?.toSet().orEmpty())
  }

  val persistHisnCount: (String, Int) -> Unit = { id, value ->
    hisnTapProgress[id] = value
    hisnPrefs.edit()
      .putString("date_key", hisnDailyDateKey)
      .putInt("count_$id", value)
      .apply()
  }
  val toggleBookmark: (String) -> Unit = { id ->
    val next = if (id in bookmarkedIds) bookmarkedIds - id else bookmarkedIds + id
    bookmarkedIds = next
    bookmarkPrefs.edit().putStringSet(KEY_BOOKMARKED_IDS, next).apply()
  }

  var activeTab by remember { mutableIntStateOf(if (initialStartInCounter) 1 else 0) }
  var activeCategoryId by remember { mutableStateOf<String?>(if (initialStartInCounter) "tasbeeh" else null) }
  var activeCategoryTitle by remember {
    mutableStateOf(if (initialStartInCounter) (if (isAr) "التسبيح" else "Tasbih") else "")
  }
  var currentIndex by remember { mutableIntStateOf(0) }
  var showAddCustomDialog by remember { mutableStateOf(false) }

  val categories = remember(isAr, language) {
    listOf(
      RedesignAthkarCategoryItem(
        "morning",
        if (isAr) "أذكار الصباح" else "Morning Athkar",
        if (isAr) "بعد الفجر إلى الضحى" else "After Fajr to Duha",
        Icons.Outlined.WbSunny,
      ),
      RedesignAthkarCategoryItem(
        "evening",
        if (isAr) "أذكار المساء" else "Evening Athkar",
        if (isAr) "بعد العصر إلى المغرب" else "After Asr to Maghrib",
        Icons.Outlined.WbTwilight,
      ),
      RedesignAthkarCategoryItem(
        "sleep",
        if (isAr) "أذكار النوم" else "Before Sleep",
        if (isAr) "قبل النوم" else "Supplications before sleep",
        Icons.Outlined.Bedtime,
      ),
      RedesignAthkarCategoryItem(
        "wakeup",
        if (isAr) "أذكار الاستيقاظ" else "Upon Waking",
        if (isAr) "بعد الاستيقاظ" else "Supplications upon waking",
        Icons.Outlined.NightsStay,
      ),
      RedesignAthkarCategoryItem(
        "after_prayer",
        if (isAr) "أذكار بعد الصلاة" else "After Prayer",
        if (isAr) "بعد كل صلاة مفروضة" else "After obligatory prayers",
        Icons.Outlined.DoneAll,
      ),
      RedesignAthkarCategoryItem(
        "ruqyah",
        if (isAr) "الرقية الشرعية" else "Ruqyah & Protection",
        if (isAr) "للرقية والشفاء" else "Prophetic healing & refuge",
        Icons.Outlined.Healing,
      ),
      RedesignAthkarCategoryItem(
        "travel",
        if (isAr) "أذكار السفر" else "Travel Duas",
        if (isAr) "عند السفر والخروج" else "Journeys & return",
        Icons.Outlined.FlightTakeoff,
      ),
      RedesignAthkarCategoryItem(
        "tasbeeh",
        if (isAr) "التسبيح" else "Tasbih",
        if (isAr) "عدّاد رقمي بالأهداف والاهتزاز" else "Digital counter with goals & haptics",
        Icons.Outlined.Adjust,
      ),
      RedesignAthkarCategoryItem(
        "adhan_food",
        HisnCategory.ADHAN_FOOD.label(language),
        if (isAr) "بعد الأذان وعند الطعام" else "Adhan & meals",
        Icons.Outlined.Restaurant,
      ),
      RedesignAthkarCategoryItem(
        "anxiety_sorrow",
        HisnCategory.ANXIETY_SORROW.label(language),
        if (isAr) "عند الكرب والهم" else "Relief & comfort",
        Icons.Outlined.SentimentDissatisfied,
      ),
      RedesignAthkarCategoryItem(
        "istikharah",
        HisnCategory.ISTIKHARAH.label(language),
        if (isAr) "صلاة الاستخارة وطلب الخير" else "Guidance supplication",
        Icons.Outlined.AutoAwesome,
      ),
      RedesignAthkarCategoryItem(
        "rain_wind",
        HisnCategory.RAIN_WIND.label(language),
        if (isAr) "عند المطر والريح والرعد" else "Rain, wind & thunder",
        Icons.Outlined.WaterDrop,
      ),
      RedesignAthkarCategoryItem(
        "home_mosque",
        HisnCategory.HOME_MOSQUE.label(language),
        if (isAr) "دخول المسجد والخروج من المنزل" else "Home & mosque",
        Icons.Outlined.Home,
      ),
    )
  }

  // Deep link / notification period jump (opens exact category directly!)
  LaunchedEffect(initialAthkarPeriod, categories) {
    val raw = initialAthkarPeriod?.trim()?.lowercase(Locale.ROOT) ?: return@LaunchedEffect
    val matched = categories.firstOrNull { it.id == raw }
    if (matched != null) {
      activeTab = 0
      activeCategoryId = matched.id
      activeCategoryTitle = matched.titleAr
      currentIndex = 0
    }
    onConsumeInitialAthkarPeriod()
  }

  val playTapFeedback: (Boolean) -> Unit = { isCompleted ->
    val intensity = TasbeehHapticIntensity.fromKey(settings.tasbeehHapticIntensity)
    if (settings.tasbeehHapticFeedbackEnabled) {
      if (isCompleted) {
        hapticEngine.performGoalCompleted(intensity = intensity, view = view)
      } else {
        hapticEngine.performCountTap(intensity = intensity, view = view)
      }
    }
    if (settings.tasbeehAudioFeedbackEnabled) {
      if (isCompleted) soundPlayer.playGoalCompletedChime() else soundPlayer.playTapClick()
    }
  }

  if (showAddCustomDialog) {
    RedesignModalTheme(enabled = true) {
      AddCustomDhikrDialog(
        language = language,
        onDismiss = { showAddCustomDialog = false },
        onAdd = { arabic, label, target ->
          worshipViewModel.addCustomDailyDhikr(arabic, label, target)
          showAddCustomDialog = false
        },
      )
    }
  }

  if (activeCategoryId != null) {
    BackHandler {
      activeCategoryId = null
      currentIndex = 0
    }

    val isTasbeeh = activeCategoryId == "tasbeeh"
    if (isTasbeeh) {
      val activeItem: DailyDhikrEntity? = items.getOrNull(currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
      if (activeItem != null) {
        RedesignDhikrCounterScreen(
          state = RedesignDhikrCounterUiState(
            categoryTitle = activeCategoryTitle.ifBlank { if (isAr) "التسبيح" else "Tasbih" },
            currentIndex = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
            totalCount = items.size,
            dhikrText = activeItem.arabicPhrase,
            sourceLabel = activeItem.transliteration.ifBlank { if (isAr) "من الأذكار اليومية" else "Daily Dhikr" },
            repeatLabel = if (isAr) "تقال ${activeItem.targetCount} مرة" else "Repeat ${activeItem.targetCount}x",
            doneRepeats = activeItem.count,
            targetRepeats = activeItem.targetCount,
            isRtl = isAr,
            audioEnabled = settings.tasbeehAudioFeedbackEnabled,
            hapticEnabled = settings.tasbeehHapticFeedbackEnabled,
            isTasbeehMode = true,
          ),
          onBack = {
            activeCategoryId = null
            currentIndex = 0
          },
          onIncrement = {
            val hitGoal = activeItem.count + 1 >= activeItem.targetCount
            playTapFeedback(hitGoal)
            worshipViewModel.incrementDailyDhikr(activeItem, 1)
          },
          onIncrementBy = { delta ->
            val hitGoal = activeItem.count + delta >= activeItem.targetCount
            playTapFeedback(hitGoal)
            worshipViewModel.incrementDailyDhikr(activeItem, delta)
          },
          onReset = { worshipViewModel.resetDailyDhikr(activeItem) },
          onToggleAudio = { prayerViewModel.setTasbeehAudioFeedbackEnabled(!settings.tasbeehAudioFeedbackEnabled) },
          onToggleHaptic = { prayerViewModel.setTasbeehHapticFeedbackEnabled(!settings.tasbeehHapticFeedbackEnabled) },
          onAddCustomDhikr = { showAddCustomDialog = true },
          onPrevious = { if (currentIndex > 0) currentIndex -= 1 },
          onNext = { if (currentIndex < items.lastIndex) currentIndex += 1 },
          onSelectDockTab = onSelectDockTab,
        )
        return
      }
    } else {
      val hisnItems = remember(activeCategoryId) { resolveHisnItemsForCategory(activeCategoryId.orEmpty()) }
      val safeIdx = currentIndex.coerceIn(0, (hisnItems.size - 1).coerceAtLeast(0))
      val activeHisn = hisnItems.getOrNull(safeIdx)
      if (activeHisn != null) {
        val done = hisnTapProgress[activeHisn.id] ?: 0
        val target = activeHisn.targetCountInt
        RedesignDhikrCounterScreen(
          state = RedesignDhikrCounterUiState(
            categoryTitle = activeCategoryTitle,
            currentIndex = safeIdx,
            totalCount = hisnItems.size,
            dhikrText = activeHisn.arabicText,
            sourceLabel = activeHisn.reference,
            repeatLabel = if (isAr) "تقال $target مرة" else "Repeat ${target}x",
            doneRepeats = done,
            targetRepeats = target,
            isRtl = isAr,
            isBookmarked = activeHisn.id in bookmarkedIds,
            audioEnabled = settings.tasbeehAudioFeedbackEnabled,
            hapticEnabled = settings.tasbeehHapticFeedbackEnabled,
            isTasbeehMode = false,
            subtitleTranslation = activeHisn.translationEn,
          ),
          onBack = {
            activeCategoryId = null
            currentIndex = 0
          },
          onIncrement = {
            val next = (done + 1).coerceAtMost(target)
            playTapFeedback(next >= target && done < target)
            persistHisnCount(activeHisn.id, next)
          },
          onReset = { persistHisnCount(activeHisn.id, 0) },
          onToggleBookmark = { toggleBookmark(activeHisn.id) },
          onToggleAudio = { prayerViewModel.setTasbeehAudioFeedbackEnabled(!settings.tasbeehAudioFeedbackEnabled) },
          onToggleHaptic = { prayerViewModel.setTasbeehHapticFeedbackEnabled(!settings.tasbeehHapticFeedbackEnabled) },
          onPrevious = { if (safeIdx > 0) currentIndex = safeIdx - 1 },
          onNext = { if (safeIdx < hisnItems.lastIndex) currentIndex = safeIdx + 1 },
          onSelectDockTab = onSelectDockTab,
        )
        return
      }
    }
  }

  val savedList = remember(bookmarkedIds, isAr) {
    HisnAlMuslimCatalog.supplications
      .filter { it.id in bookmarkedIds }
      .map { item ->
        RedesignSavedDhikrItem(
          id = item.id,
          title = if (isAr) item.titleAr else item.titleEn,
          reference = item.reference,
          categoryId = findCategoryIdForSupplication(item),
        )
      }
  }
  val currentPrayer = prayerUi.schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer
  val rawCity = prayerUi.schedule?.cityName ?: settings.activeCity.name

  RedesignAthkarListScreen(
    state = RedesignAthkarListUiState(
      cityName = if (isAr) localizeCityNameArabic(rawCity) else rawCity,
      hijriDateText = prayerUi.schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      activeTabIndex = activeTab,
      resumeTitle = items.firstOrNull()?.arabicPhrase?.take(22)
        ?: if (isAr) "أذكار الصباح" else "Morning Athkar",
      resumeDone = totalDone,
      resumeTotal = totalGoal.coerceAtLeast(1),
      categories = categories,
      savedItems = savedList,
      isRtl = isAr,
    ),
    onResumeClick = {
      activeCategoryId = "tasbeeh"
      activeCategoryTitle = if (isAr) "التسبيح" else "Tasbih"
      currentIndex = 0
    },
    onSelectTab = { index ->
      activeTab = index
      if (index == 1) {
        activeCategoryId = "tasbeeh"
        activeCategoryTitle = if (isAr) "التسبيح" else "Tasbih"
        currentIndex = 0
      }
    },
    onCategoryClick = { cat ->
      activeCategoryId = cat.id
      activeCategoryTitle = cat.titleAr
      currentIndex = 0
    },
    onSavedItemClick = { saved ->
      val catItems = resolveHisnItemsForCategory(saved.categoryId)
      val idx = catItems.indexOfFirst { it.id == saved.id }.coerceAtLeast(0)
      activeCategoryId = saved.categoryId
      activeCategoryTitle = categories.firstOrNull { it.id == saved.categoryId }?.titleAr
        ?: if (isAr) "الأذكار المحفوظة" else "Saved Athkar"
      currentIndex = idx
    },
    onSelectDockTab = onSelectDockTab,
    onLocationClick = onOpenLocation,
  )
}

@Composable
fun RedesignToolsRoute(
  prayerViewModel: PrayerDashboardViewModel,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onToolClick: (RedesignToolItem) -> Unit,
  onOpenLocation: () -> Unit,
) {
  val prayerUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val schedule = prayerUi.schedule
  val settings = prayerUi.settings
  val isAr = settings.language.isRtl
  val rawCity = schedule?.cityName?.ifBlank { settings.activeCity.name } ?: settings.activeCity.name
  val currentPrayer = schedule?.entries
    ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(RedesignToolCategory.ALL) }

  val themeLabel = when (settings.themeMode) {
    ThemeMode.SYSTEM -> if (isAr) "النظام" else "System"
    ThemeMode.DARK -> if (isAr) "داكن" else "Dark"
    ThemeMode.LIGHT -> if (isAr) "فاتح" else "Light"
  }
  val tools = remember(
    prayerUi.qadaProgress.totalPrayersRemaining,
    prayerUi.savedMosques.size,
    settings.calculationMethod,
    settings.language,
    themeLabel,
  ) {
    RedesignToolsCatalog.withDynamicBadges(
      tools = RedesignToolsCatalog.items,
      qadaRemaining = prayerUi.qadaProgress.totalPrayersRemaining,
      savedMosquesCount = prayerUi.savedMosques.size,
      methodBadge = settings.calculationMethod.shortLocalizedName(settings.language),
      languageBadge = settings.language.nativeName,
      themeBadge = themeLabel,
    )
  }

  RedesignToolsScreen(
    state = RedesignToolsUiState(
      cityName = if (isAr) localizeCityNameArabic(rawCity) else rawCity,
      hijriDateText = schedule?.hijriDate.orEmpty(),
      currentPrayer = currentPrayer,
      tools = tools,
      searchQuery = searchQuery,
      selectedCategory = selectedCategory,
      isArabic = isAr,
    ),
    onToolClick = onToolClick,
    onSelectDockTab = onSelectDockTab,
    onLocationClick = onOpenLocation,
    onSearchQueryChange = { searchQuery = it },
    onCategorySelected = { selectedCategory = it },
  )
}
