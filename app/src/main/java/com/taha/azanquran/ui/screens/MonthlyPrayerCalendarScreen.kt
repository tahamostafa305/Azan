package com.taha.azanquran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.notifications.MonthlyScheduleShareHelper
import com.taha.azanquran.ui.components.MonthlyConsistencyCalculator
import com.taha.azanquran.ui.components.MonthlyConsistencyCopy
import com.taha.azanquran.ui.components.MonthlyWorshipConsistencyCard
import com.taha.azanquran.ui.components.MultiPaneLayout
import com.taha.azanquran.ui.components.todayGregorianDateFallback

@Composable
fun MonthlyPrayerCalendarScreen(
  settings: UserAppSettings,
  todayDate: GregorianDate? = null,
  worshipLogs: List<WorshipLog> = emptyList(),
  onTogglePrayerForDate: ((String, PrayerName) -> Unit)? = null,
  onMarkAllPrayersForDate: ((String) -> Unit)? = null,
  onBack: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val plusCopy = remember(settings.language) { QuranPlusCopy.forLanguage(settings.language) }
  val context = LocalContext.current
  val effectiveToday = todayDate ?: remember { todayGregorianDateFallback() }

  var selectedYear by remember(effectiveToday) { mutableIntStateOf(effectiveToday.year) }
  var selectedMonth by remember(effectiveToday) { mutableIntStateOf(effectiveToday.month) }
  var selectedDay by remember(effectiveToday) { mutableIntStateOf(effectiveToday.day) }
  var focusedTrendPrayer by remember { mutableStateOf(PrayerName.FAJR) }

  val actionScope = rememberCoroutineScope()
  val scheduleKey = remember(
    selectedYear,
    selectedMonth,
    settings.activeCity,
    settings.calculationMethod,
    settings.asrJuristic,
    settings.highLatitudeRule,
    settings.use24Hour,
    settings.isSummerTimeActive,
    settings.manualOffsets,
    settings.language,
    settings.hijriDayAdjustment,
  ) {
    listOf(
      selectedYear,
      selectedMonth,
      settings.activeCity,
      settings.calculationMethod,
      settings.asrJuristic,
      settings.highLatitudeRule,
      settings.use24Hour,
      settings.isSummerTimeActive,
      settings.manualOffsets,
      settings.language,
      settings.hijriDayAdjustment,
    )
  }

  val monthSchedules by produceState<List<DailyPrayerSchedule>>(
    initialValue = emptyList(),
    key1 = scheduleKey,
  ) {
    value = withContext(Dispatchers.Default) {
      PrayerTimesCalculator.calculateMonth(
        year = selectedYear,
        month = selectedMonth,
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
        hijriDayAdjustment = settings.hijriDayAdjustment,
        highLatitudeRule = settings.highLatitudeRule,
      )
    }
  }

  val daysInMonth = remember(selectedYear, selectedMonth) {
    HijriDateConverter.daysInGregorianMonth(selectedYear, selectedMonth)
  }
  val safeSelectedDay = selectedDay.coerceIn(1, daysInMonth)
  val selectedSchedule = monthSchedules.getOrNull(safeSelectedDay - 1)
  val consistencyMetrics = remember(selectedYear, selectedMonth, daysInMonth, effectiveToday, worshipLogs) {
    MonthlyConsistencyCalculator.compute(
      year = selectedYear,
      month = selectedMonth,
      daysInMonth = daysInMonth,
      todayDate = effectiveToday,
      logs = worshipLogs,
    )
  }
  val selectedDayLog = consistencyMetrics.logByDay[safeSelectedDay]
  val selectedDateKey = MonthlyConsistencyCalculator.formatDateKey(selectedYear, selectedMonth, safeSelectedDay)
  val isSelectedDayFuture = MonthlyConsistencyCalculator.isFutureDate(
    selectedYear,
    selectedMonth,
    safeSelectedDay,
    effectiveToday,
  )

  val firstDayOffset = remember(selectedYear, selectedMonth) {
    HijriDateConverter.dayOfWeekIndex(HijriDateConverter.gregorianToJdn(selectedYear, selectedMonth, 1))
  }

  val hijriDates = remember(selectedYear, selectedMonth, daysInMonth, settings.hijriDayAdjustment) {
    (1..daysInMonth).map { day ->
      HijriDateConverter.gregorianToHijri(
        year = selectedYear,
        month = selectedMonth,
        day = day,
        dayAdjustment = settings.hijriDayAdjustment,
      )
    }
  }
  val firstHijri = hijriDates.first()
  val lastHijri = hijriDates.last()
  val hijriSpanLabel = remember(firstHijri, lastHijri, settings.language) {
    val startMonth = HijriDateConverter.hijriMonthName(firstHijri.month, settings.language)
    val endMonth = HijriDateConverter.hijriMonthName(lastHijri.month, settings.language)
    if (firstHijri.month == lastHijri.month) {
      "$startMonth ${firstHijri.year}"
    } else if (firstHijri.year == lastHijri.year) {
      "$startMonth – $endMonth ${firstHijri.year}"
    } else {
      "$startMonth ${firstHijri.year} – $endMonth ${lastHijri.year}"
    }
  }

  fun shiftMonth(delta: Int) {
    val totalMonths = selectedYear * 12 + (selectedMonth - 1) + delta
    val nextYear = (totalMonths / 12).coerceIn(1900, 2200)
    val nextMonth = (totalMonths % 12) + 1
    selectedYear = nextYear
    selectedMonth = nextMonth
    val maxDays = HijriDateConverter.daysInGregorianMonth(nextYear, nextMonth)
    selectedDay = if (nextYear == effectiveToday.year && nextMonth == effectiveToday.month) {
      effectiveToday.day
    } else {
      selectedDay.coerceIn(1, maxDays)
    }
  }

  fun jumpToToday() {
    selectedYear = effectiveToday.year
    selectedMonth = effectiveToday.month
    selectedDay = effectiveToday.day
  }

  fun shareMonthText() {
    if (monthSchedules.isEmpty()) return
    val text = MonthlyScheduleShareHelper.buildFormattedMonthScheduleText(
      year = selectedYear,
      month = selectedMonth,
      hijriSpanLabel = hijriSpanLabel,
      monthSchedules = monthSchedules,
      hijriDates = hijriDates,
      settings = settings,
      strings = strings,
    )
    val title = "${HijriDateConverter.gregorianMonthName(selectedMonth, settings.language)} $selectedYear"
    MonthlyScheduleShareHelper.shareMonthScheduleAsText(context, title, text)
  }

  fun shareMonthImage() {
    val schedulesSnapshot = monthSchedules
    if (schedulesSnapshot.isEmpty()) return
    val yearSnapshot = selectedYear
    val monthSnapshot = selectedMonth
    val hijriSpanSnapshot = hijriSpanLabel
    val hijriDatesSnapshot = hijriDates
    val title = "${HijriDateConverter.gregorianMonthName(monthSnapshot, settings.language)} $yearSnapshot"
    actionScope.launch {
      val uri = withContext(Dispatchers.IO) {
        MonthlyScheduleShareHelper.generateMonthScheduleImageUri(
          context = context,
          year = yearSnapshot,
          month = monthSnapshot,
          hijriSpanLabel = hijriSpanSnapshot,
          monthSchedules = schedulesSnapshot,
          hijriDates = hijriDatesSnapshot,
          settings = settings,
          strings = strings,
        )
      }
      if (uri != null) {
        MonthlyScheduleShareHelper.launchImageShareChooser(context, title, uri)
      }
    }
  }

  MultiPaneLayout(
    maxTwoPaneWidth = 1120.dp,
    primaryWeight = 0.46f,
    secondaryWeight = 0.54f,
    header = {
      MonthlyHeaderBar(
        settings = settings,
        strings = strings,
        showTodayChip = selectedYear != effectiveToday.year ||
          selectedMonth != effectiveToday.month ||
          safeSelectedDay != effectiveToday.day,
        onBack = onBack,
        onJumpToToday = ::jumpToToday,
      )
    },
    primaryPane = { paneModifier ->
      Column(
        modifier = paneModifier
          .verticalScroll(rememberScrollState())
          .testTag("monthly_left_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        MonthSwitcherCard(
          selectedYear = selectedYear,
          selectedMonth = selectedMonth,
          hijriSpanLabel = hijriSpanLabel,
          settings = settings,
          strings = strings,
          onShiftMonth = ::shiftMonth,
          shareTextLabel = plusCopy.shareScheduleTextLabel,
          shareImageLabel = plusCopy.shareScheduleImageLabel,
          onShareText = ::shareMonthText,
          onShareImage = ::shareMonthImage,
        )
        MonthlyWorshipConsistencyCard(
          metrics = consistencyMetrics,
          language = settings.language,
          strings = strings,
        )
        MonthlyCalendarGridCard(
          selectedYear = selectedYear,
          selectedMonth = selectedMonth,
          safeSelectedDay = safeSelectedDay,
          daysInMonth = daysInMonth,
          firstDayOffset = firstDayOffset,
          effectiveToday = effectiveToday,
          hijriDates = hijriDates,
          logByDay = consistencyMetrics.logByDay,
          settings = settings,
          onSelectDay = { selectedDay = it },
        )
        selectedSchedule?.let { schedule ->
          SelectedDayDetailCard(
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            safeSelectedDay = safeSelectedDay,
            firstDayOffset = firstDayOffset,
            effectiveToday = effectiveToday,
            hijriDates = hijriDates,
            selectedSchedule = schedule,
            selectedDayLog = selectedDayLog,
            isFutureDay = isSelectedDayFuture,
            settings = settings,
            strings = strings,
            onTogglePrayer = onTogglePrayerForDate?.let { toggle -> { prayer -> toggle(selectedDateKey, prayer) } },
            onMarkAllPrayers = onMarkAllPrayersForDate?.let { markAll -> { markAll(selectedDateKey) } },
          )
        }
        Spacer(Modifier.height(12.dp))
      }
    },
    secondaryPane = { paneModifier ->
      val timetableListState = rememberLazyListState()
      LazyColumn(
        state = timetableListState,
        modifier = paneModifier.testTag("monthly_calendar_list"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (selectedSchedule != null && monthSchedules.isNotEmpty()) {
          item(key = "monthly_trend", contentType = "trend_card") {
            MonthlyTrendCard(
              monthSchedules = monthSchedules,
              selectedSchedule = selectedSchedule,
              focusedTrendPrayer = focusedTrendPrayer,
              safeSelectedDay = safeSelectedDay,
              daysInMonth = daysInMonth,
              strings = strings,
              onSelectTrendPrayer = { focusedTrendPrayer = it },
            )
          }
        }
        item(key = "monthly_timetable_header", contentType = "timetable_header") {
          MonthlyTimetableHeader(strings = strings, sunriseShortLabel = plusCopy.tableSummarySunriseLabel)
        }
        itemsIndexed(
          items = monthSchedules,
          key = { _, item -> item.dateKey },
          contentType = { _, _ -> "timetable_day_row" },
        ) { index, daySchedule ->
          MonthlyTimetableDayRow(
            index = index,
            daySchedule = daySchedule,
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            safeSelectedDay = safeSelectedDay,
            effectiveToday = effectiveToday,
            firstDayOffset = firstDayOffset,
            hijriDates = hijriDates,
            dayCompletedPrayers = consistencyMetrics.logByDay[index + 1]?.completedFardCount() ?: 0,
            focusedTrendPrayer = focusedTrendPrayer,
            settings = settings,
            onSelectDay = { selectedDay = it },
          )
        }
      }
    },
    singleColumnContent = { singleModifier ->
      val singleListState = rememberLazyListState()
      val scrollScope = rememberCoroutineScope()
      val showScrollToTop by remember(singleListState) {
        derivedStateOf { singleListState.firstVisibleItemIndex > 3 }
      }
      Box(modifier = singleModifier) {
        LazyColumn(
          state = singleListState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("monthly_calendar_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        item(key = "monthly_header", contentType = "header") {
          MonthlyHeaderBar(
            settings = settings,
            strings = strings,
            showTodayChip = selectedYear != effectiveToday.year ||
              selectedMonth != effectiveToday.month ||
              safeSelectedDay != effectiveToday.day,
            onBack = onBack,
            onJumpToToday = ::jumpToToday,
          )
        }
        item(key = "month_switcher", contentType = "switcher") {
          MonthSwitcherCard(
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            hijriSpanLabel = hijriSpanLabel,
            settings = settings,
            strings = strings,
            onShiftMonth = ::shiftMonth,
            shareTextLabel = plusCopy.shareScheduleTextLabel,
            shareImageLabel = plusCopy.shareScheduleImageLabel,
            onShareText = ::shareMonthText,
            onShareImage = ::shareMonthImage,
          )
        }
        item(key = "monthly_consistency", contentType = "consistency") {
          MonthlyWorshipConsistencyCard(
            metrics = consistencyMetrics,
            language = settings.language,
            strings = strings,
          )
        }
        item(key = "monthly_calendar_grid", contentType = "calendar_grid") {
          MonthlyCalendarGridCard(
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            safeSelectedDay = safeSelectedDay,
            daysInMonth = daysInMonth,
            firstDayOffset = firstDayOffset,
            effectiveToday = effectiveToday,
            hijriDates = hijriDates,
            logByDay = consistencyMetrics.logByDay,
            settings = settings,
            onSelectDay = { selectedDay = it },
          )
        }
        if (selectedSchedule != null) {
          item(key = "selected_day_detail", contentType = "day_detail") {
            SelectedDayDetailCard(
              selectedYear = selectedYear,
              selectedMonth = selectedMonth,
              safeSelectedDay = safeSelectedDay,
              firstDayOffset = firstDayOffset,
              effectiveToday = effectiveToday,
              hijriDates = hijriDates,
              selectedSchedule = selectedSchedule,
              selectedDayLog = selectedDayLog,
              isFutureDay = isSelectedDayFuture,
              settings = settings,
              strings = strings,
              onTogglePrayer = onTogglePrayerForDate?.let { toggle -> { prayer -> toggle(selectedDateKey, prayer) } },
              onMarkAllPrayers = onMarkAllPrayersForDate?.let { markAll -> { markAll(selectedDateKey) } },
            )
          }
          if (monthSchedules.isNotEmpty()) {
            item(key = "monthly_trend", contentType = "trend_card") {
              MonthlyTrendCard(
                monthSchedules = monthSchedules,
                selectedSchedule = selectedSchedule,
                focusedTrendPrayer = focusedTrendPrayer,
                safeSelectedDay = safeSelectedDay,
                daysInMonth = daysInMonth,
                strings = strings,
                onSelectTrendPrayer = { focusedTrendPrayer = it },
              )
            }
          }
        }
        item(key = "monthly_timetable_header", contentType = "timetable_header") {
          MonthlyTimetableHeader(strings = strings, sunriseShortLabel = plusCopy.tableSummarySunriseLabel)
        }
        itemsIndexed(
          items = monthSchedules,
          key = { _, item -> item.dateKey },
          contentType = { _, _ -> "timetable_day_row" },
        ) { index, daySchedule ->
          MonthlyTimetableDayRow(
            index = index,
            daySchedule = daySchedule,
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            safeSelectedDay = safeSelectedDay,
            effectiveToday = effectiveToday,
            firstDayOffset = firstDayOffset,
            hijriDates = hijriDates,
            dayCompletedPrayers = consistencyMetrics.logByDay[index + 1]?.completedFardCount() ?: 0,
            focusedTrendPrayer = focusedTrendPrayer,
            settings = settings,
            onSelectDay = { selectedDay = it },
          )
        }
        item(key = "monthly_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
        }
        com.taha.azanquran.ui.components.TahaScrollToTopButton(
          visible = showScrollToTop,
          onClick = { scrollScope.launch { singleListState.animateScrollToItem(0) } },
          contentDescription = strings.monthlyCalendarTitle,
          testTag = "monthly_scroll_top_button",
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp),
        )
      }
    },
  )
}

@Composable
private fun MonthlyHeaderBar(
  settings: UserAppSettings,
  strings: AppStrings,
  showTodayChip: Boolean,
  onBack: () -> Unit,
  onJumpToToday: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("monthly_calendar_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = strings.navPrayers,
        )
      }
      Spacer(Modifier.width(4.dp))
      Column {
        Text(
          text = strings.monthlyCalendarTitle,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "${settings.activeCity.name}, ${settings.activeCity.country} • ${settings.calculationMethod.localizedName(settings.language)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (showTodayChip) {
      AssistChip(
        onClick = onJumpToToday,
        leadingIcon = {
          Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        label = { Text(strings.todayLabel) },
        modifier = Modifier.testTag("monthly_today_chip"),
      )
    }
  }
}

@Composable
private fun MonthSwitcherCard(
  selectedYear: Int,
  selectedMonth: Int,
  hijriSpanLabel: String,
  settings: UserAppSettings,
  strings: AppStrings,
  onShiftMonth: (Int) -> Unit,
  shareTextLabel: String = "Share Text",
  shareImageLabel: String = "Share Image Card",
  onShareText: () -> Unit = {},
  onShareImage: () -> Unit = {},
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("monthly_calendar_navigator"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = { onShiftMonth(-1) },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("monthly_prev_month"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = strings.monthLabel,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "${HijriDateConverter.gregorianMonthName(selectedMonth, settings.language)} $selectedYear",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.testTag("monthly_header_label"),
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = hijriSpanLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
          )
        }

        IconButton(
          onClick = { onShiftMonth(1) },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("monthly_next_month"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = strings.monthLabel,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onShareText,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("monthly_share_text_button"),
        ) {
          Icon(Icons.Default.Share, contentDescription = shareTextLabel, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(shareTextLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = onShareImage,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("monthly_share_image_button"),
        ) {
          Icon(Icons.Default.Image, contentDescription = shareImageLabel, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(shareImageLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

@Composable
private fun MonthlyCalendarGridCard(
  selectedYear: Int,
  selectedMonth: Int,
  safeSelectedDay: Int,
  daysInMonth: Int,
  firstDayOffset: Int,
  effectiveToday: GregorianDate,
  hijriDates: List<HijriDate>,
  logByDay: Map<Int, WorshipLog>,
  settings: UserAppSettings,
  onSelectDay: (Int) -> Unit,
) {
  val consistencyCopy = remember(settings.language) { MonthlyConsistencyCopy.forLanguage(settings.language) }
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("monthly_calendar_grid"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth()) {
        (0..6).forEach { weekdayIdx ->
          val shortName = HijriDateConverter.dayOfWeekName(weekdayIdx, settings.language).take(3)
          Text(
            text = shortName,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (weekdayIdx == 5) {
              MaterialTheme.colorScheme.secondary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      val totalCells = firstDayOffset + daysInMonth
      val rows = (totalCells + 6) / 7
      for (row in 0 until rows) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          for (col in 0..6) {
            val cellIndex = row * 7 + col
            val dayNumber = cellIndex - firstDayOffset + 1
            if (dayNumber in 1..daysInMonth) {
              val isSelected = dayNumber == safeSelectedDay
              val isToday = selectedYear == effectiveToday.year &&
                selectedMonth == effectiveToday.month &&
                dayNumber == effectiveToday.day
              val isFriday = col == 5
              val hijriDay = hijriDates[dayNumber - 1].day
              val completedCount = logByDay[dayNumber]?.completedFardCount() ?: 0
              val isFuture = MonthlyConsistencyCalculator.isFutureDate(
                selectedYear,
                selectedMonth,
                dayNumber,
                effectiveToday,
              )

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                  isSelected -> MaterialTheme.colorScheme.primaryContainer
                  isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                  completedCount == 5 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                  else -> MaterialTheme.colorScheme.surface
                },
                border = when {
                  isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                  isToday -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                  else -> null
                },
                modifier = Modifier
                  .weight(1f)
                  .height(56.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSelectDay(dayNumber) }
                  .testTag("calendar_day_$dayNumber"),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 3.dp, horizontal = 2.dp),
                  verticalArrangement = Arrangement.Center,
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = dayNumber.toString(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                      fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = when {
                      isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                      isFriday -> MaterialTheme.colorScheme.secondary
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                  )
                  Text(
                    text = hijriDay.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isSelected) {
                      MaterialTheme.colorScheme.secondary
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                  )
                  Spacer(Modifier.height(2.dp))
                  if (!isFuture) {
                    val dotColor = when {
                      completedCount == 5 -> MaterialTheme.colorScheme.secondary
                      completedCount >= 1 -> MaterialTheme.colorScheme.primary
                      else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    }
                    Box(
                      modifier = Modifier
                        .size(width = if (completedCount == 5) 14.dp else 6.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                    )
                  }
                }
              }
            } else {
              Spacer(modifier = Modifier.weight(1f).height(56.dp))
            }
          }
        }
      }

      // Consistency dot legend
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CalendarLegendDot(
          color = MaterialTheme.colorScheme.secondary,
          label = consistencyCopy.legendPerfect,
          wide = true,
        )
        CalendarLegendDot(
          color = MaterialTheme.colorScheme.primary,
          label = consistencyCopy.legendPartial,
          wide = false,
        )
        CalendarLegendDot(
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
          label = consistencyCopy.legendNone,
          wide = false,
        )
      }
    }
  }
}

@Composable
private fun CalendarLegendDot(
  color: androidx.compose.ui.graphics.Color,
  label: String,
  wide: Boolean,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(width = if (wide) 14.dp else 6.dp, height = 5.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SelectedDayDetailCard(
  selectedYear: Int,
  selectedMonth: Int,
  safeSelectedDay: Int,
  firstDayOffset: Int,
  effectiveToday: GregorianDate,
  hijriDates: List<HijriDate>,
  selectedSchedule: DailyPrayerSchedule,
  selectedDayLog: WorshipLog?,
  isFutureDay: Boolean,
  settings: UserAppSettings,
  strings: AppStrings,
  onTogglePrayer: ((PrayerName) -> Unit)?,
  onMarkAllPrayers: (() -> Unit)?,
) {
  val consistencyCopy = remember(settings.language) { MonthlyConsistencyCopy.forLanguage(settings.language) }
  val selectedGreg = GregorianDate(selectedYear, selectedMonth, safeSelectedDay)
  val selectedHijri = hijriDates[safeSelectedDay - 1]
  val weekdayIdx = (firstDayOffset + safeSelectedDay - 1) % 7
  val isToday = selectedYear == effectiveToday.year &&
    selectedMonth == effectiveToday.month &&
    safeSelectedDay == effectiveToday.day
  val isFriday = weekdayIdx == 5
  val completedCount = selectedDayLog?.completedFardCount() ?: 0
  val canTrack = !isFutureDay && onTogglePrayer != null

  fun isPrayerDone(prayer: PrayerName): Boolean = when (prayer) {
    PrayerName.FAJR -> selectedDayLog?.fajrDone == true
    PrayerName.DHUHR -> selectedDayLog?.dhuhrDone == true
    PrayerName.ASR -> selectedDayLog?.asrDone == true
    PrayerName.MAGHRIB -> selectedDayLog?.maghribDone == true
    PrayerName.ISHA -> selectedDayLog?.ishaDone == true
    PrayerName.SUNRISE -> false
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("monthly_selected_day_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = HijriDateConverter.formatGregorianDate(selectedGreg, settings.language, includeWeekday = true),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("monthly_selected_gregorian"),
          )
          Text(
            text = HijriDateConverter.formatHijriDate(selectedHijri, settings.language, includeWeekday = false),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.testTag("monthly_selected_hijri"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (isToday) {
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = strings.todayLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          if (isFriday) {
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = strings.jumuahLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      if (canTrack) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = consistencyCopy.tapToTrackHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          if (onMarkAllPrayers != null) {
            Spacer(Modifier.width(8.dp))
            AssistChip(
              onClick = onMarkAllPrayers,
              leadingIcon = {
                Icon(
                  imageVector = if (completedCount == 5) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                  contentDescription = null,
                  tint = if (completedCount == 5) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = {
                Text(
                  text = if (completedCount == 5) consistencyCopy.allPrayedLabel else consistencyCopy.markAllPrayedLabel,
                  style = MaterialTheme.typography.labelSmall,
                )
              },
              modifier = Modifier.testTag("calendar_mark_all_prayers_button"),
            )
          }
        }
      } else if (isFutureDay) {
        Text(
          text = consistencyCopy.upcomingReadOnlyNote,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider()

      val firstRow = selectedSchedule.entries.take(3)
      val secondRow = selectedSchedule.entries.drop(3)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        firstRow.forEach { entry ->
          val trackable = canTrack && entry.prayer.isFard
          SelectedDayPrayerChip(
            label = strings.prayerLabel(entry.prayer),
            time = formatArabicCalendarTime(entry.formattedTime, strings.prayerLabel(PrayerName.FAJR) == "الفجر"),
            isFard = entry.prayer.isFard,
            isCompleted = isPrayerDone(entry.prayer),
            onClick = if (trackable) ({ onTogglePrayer?.invoke(entry.prayer) }) else null,
            modifier = Modifier
              .weight(1f)
              .testTag("calendar_toggle_prayer_${entry.prayer.key.lowercase()}"),
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        secondRow.forEach { entry ->
          val trackable = canTrack && entry.prayer.isFard
          SelectedDayPrayerChip(
            label = strings.prayerLabel(entry.prayer),
            time = formatArabicCalendarTime(entry.formattedTime, strings.prayerLabel(PrayerName.FAJR) == "الفجر"),
            isFard = entry.prayer.isFard,
            isCompleted = isPrayerDone(entry.prayer),
            onClick = if (trackable) ({ onTogglePrayer?.invoke(entry.prayer) }) else null,
            modifier = Modifier
              .weight(1f)
              .testTag("calendar_toggle_prayer_${entry.prayer.key.lowercase()}"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyTrendCard(
  monthSchedules: List<DailyPrayerSchedule>,
  selectedSchedule: DailyPrayerSchedule,
  focusedTrendPrayer: PrayerName,
  safeSelectedDay: Int,
  daysInMonth: Int,
  strings: AppStrings,
  onSelectTrendPrayer: (PrayerName) -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("monthly_trend_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.CalendarMonth,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = strings.monthlyTrendTitle,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PrayerName.entries.forEach { prayer ->
          FilterChip(
            selected = focusedTrendPrayer == prayer,
            onClick = { onSelectTrendPrayer(prayer) },
            label = { Text(strings.prayerLabel(prayer)) },
            modifier = Modifier.testTag("trend_prayer_chip_${prayer.key.lowercase()}"),
          )
        }
      }

      val minutesPoints = remember(monthSchedules, focusedTrendPrayer) {
        monthSchedules.map { day ->
          val e = day.entries.first { it.prayer == focusedTrendPrayer }
          e.hour24 * 60 + e.minute
        }
      }
      val firstEntry = monthSchedules.first().entries.first { it.prayer == focusedTrendPrayer }
      val lastEntry = monthSchedules.last().entries.first { it.prayer == focusedTrendPrayer }
      val selectedEntry = selectedSchedule.entries.first { it.prayer == focusedTrendPrayer }

      val lineColor = MaterialTheme.colorScheme.primary
      val dotColor = MaterialTheme.colorScheme.secondary
      val gridColor = MaterialTheme.colorScheme.outlineVariant

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(92.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 10.dp, vertical = 12.dp),
      ) {
        if (minutesPoints.size >= 2) {
          val minVal = minutesPoints.minOrNull() ?: 0
          val maxVal = minutesPoints.maxOrNull() ?: 1
          val span = (maxVal - minVal).coerceAtLeast(1)

          drawLine(
            color = gridColor,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
          )

          val points = minutesPoints.mapIndexed { idx, value ->
            val x = (idx.toFloat() / (minutesPoints.size - 1).toFloat()) * size.width
            val normY = (value - minVal).toFloat() / span.toFloat()
            val y = size.height - (normY * size.height)
            Offset(x, y)
          }

          val linePath = Path().apply {
            points.forEachIndexed { idx, pt ->
              if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
          }
          val areaPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
          }
          drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
              colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
            ),
          )
          drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )

          val selPt = points[(safeSelectedDay - 1).coerceIn(points.indices)]
          drawLine(
            color = dotColor.copy(alpha = 0.45f),
            start = Offset(selPt.x, 0f),
            end = Offset(selPt.x, size.height),
            strokeWidth = 1.5.dp.toPx(),
          )
          drawCircle(
            color = dotColor,
            radius = 5.dp.toPx(),
            center = selPt,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "1: ${formatArabicCalendarTime(firstEntry.formattedTime, strings.prayerLabel(PrayerName.FAJR) == "الفجر")}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "${strings.dayLabel} $safeSelectedDay: ${formatArabicCalendarTime(selectedEntry.formattedTime, strings.prayerLabel(PrayerName.FAJR) == "الفجر")}",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.secondary,
        )
        Text(
          text = "$daysInMonth: ${formatArabicCalendarTime(lastEntry.formattedTime, strings.prayerLabel(PrayerName.FAJR) == "الفجر")}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun MonthlyTimetableHeader(
  strings: AppStrings,
  sunriseShortLabel: String = strings.prayerSunrise,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = strings.fullMonthTableTitle,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.dayLabel,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
          modifier = Modifier.weight(1.1f),
        )
        listOf(
          strings.prayerFajr,
          sunriseShortLabel,
          strings.prayerDhuhr,
          strings.prayerAsr,
          strings.prayerMaghrib,
          strings.prayerIsha,
        ).forEach { header ->
          Text(
            text = header,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun MonthlyTimetableDayRow(
  index: Int,
  daySchedule: DailyPrayerSchedule,
  selectedYear: Int,
  selectedMonth: Int,
  safeSelectedDay: Int,
  effectiveToday: GregorianDate,
  firstDayOffset: Int,
  hijriDates: List<HijriDate>,
  dayCompletedPrayers: Int,
  focusedTrendPrayer: PrayerName,
  settings: UserAppSettings,
  onSelectDay: (Int) -> Unit,
) {
  val dayNumber = index + 1
  val isSelected = dayNumber == safeSelectedDay
  val isToday = selectedYear == effectiveToday.year &&
    selectedMonth == effectiveToday.month &&
    dayNumber == effectiveToday.day
  val weekdayIdx = (firstDayOffset + index) % 7
  val isFriday = weekdayIdx == 5
  val hijriDay = hijriDates[index].day
  val byPrayer = daySchedule.entries.associateBy { it.prayer }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = when {
      isSelected -> MaterialTheme.colorScheme.primaryContainer
      isFriday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
      else -> MaterialTheme.colorScheme.surfaceContainer
    },
    border = when {
      isSelected -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary)
      isToday -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
      else -> null
    },
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(14.dp))
      .clickable { onSelectDay(dayNumber) }
      .testTag("monthly_row_$dayNumber"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1.1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(20.dp)
              .clip(CircleShape)
              .background(
                if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
              ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = dayNumber.toString(),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
              color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
          }
          Spacer(Modifier.width(3.dp))
          Text(
            text = HijriDateConverter.dayOfWeekName(weekdayIdx, settings.language).take(3),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (isFriday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Text(
            text = "$hijriDay ${HijriDateConverter.hijriMonthName(hijriDates[index].month, settings.language).take(4)}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (dayCompletedPrayers > 0) {
            Text(
              text = "$dayCompletedPrayers/5",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
              color = if (dayCompletedPrayers == 5) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      listOf(
        PrayerName.FAJR,
        PrayerName.SUNRISE,
        PrayerName.DHUHR,
        PrayerName.ASR,
        PrayerName.MAGHRIB,
        PrayerName.ISHA,
      ).forEach { prayer ->
        val timeText = byPrayer[prayer]?.formattedTime?.replace(" AM", "")?.replace(" PM", "") ?: "--"
        Text(
          text = timeText,
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = if (isSelected || focusedTrendPrayer == prayer) FontWeight.Bold else FontWeight.Normal,
          ),
          color = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          textAlign = TextAlign.Center,
          maxLines = 1,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun SelectedDayPrayerChip(
  label: String,
  time: String,
  isFard: Boolean = true,
  isCompleted: Boolean = false,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isCompleted) {
      MaterialTheme.colorScheme.secondaryContainer
    } else {
      MaterialTheme.colorScheme.surface
    },
    border = if (isCompleted) {
      BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary)
    } else if (onClick != null) {
      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    } else {
      null
    },
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        if (isFard && onClick != null) {
          Icon(
            imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = label,
            tint = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp),
          )
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = if (isCompleted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = time,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = if (isCompleted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
        maxLines = 1,
      )
    }
  }
}

private fun formatArabicCalendarTime(formatted: String, isArabic: Boolean): String {
  if (!isArabic) return formatted
  return formatted
    .replace(" AM", " ص")
    .replace(" PM", " م")
    .replace("AM", "ص")
    .replace("PM", "م")
}
