package com.taha.azanquran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.data.local.SavedMosqueEntity
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.HomeCardId
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.SunnahFastType
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.location.NearbyMosquePin
import com.taha.azanquran.location.NearbyPlaceCategory
import com.taha.azanquran.notifications.DeviceCompatibilityHelper
import com.taha.azanquran.ui.components.CustomHijriEventDialog
import com.taha.azanquran.ui.components.DailyInspirationCard
import com.taha.azanquran.ui.components.HijriConverterSheet
import com.taha.azanquran.ui.components.MosqueDirectoryBottomSheet
import com.taha.azanquran.ui.components.MultiPaneLayout
import com.taha.azanquran.ui.components.NearbyMosquesMapBottomSheet
import com.taha.azanquran.domain.prayer.RamadanImsakiyahCalculator
import com.taha.azanquran.ui.components.PrayerAlertCustomizationSheet
import com.taha.azanquran.ui.components.RamadanDashboardHeaderCard
import com.taha.azanquran.ui.components.RamadanImsakiyahBottomSheet
import com.taha.azanquran.ui.components.todayGregorianDateFallback
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun PrayersDashboardScreen(
  uiState: PrayerDashboardUiState,
  hasLocationPermission: Boolean,
  hasNotificationPermission: Boolean,
  onRequestLocation: () -> Unit,
  onRequestNotification: () -> Unit,
  onRefreshGps: () -> Unit,
  onOpenQibla: () -> Unit,
  onOpenOffline: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenLanguage: () -> Unit,
  onQuickToggleTheme: () -> Unit,
  onUpdateReminder: (PrayerReminderConfig) -> Unit,
  onApplySoundToAll: (AdhanSound, String) -> Unit,
  onTestPrayerAlert: (PrayerReminderConfig) -> Unit = {},
  onTestPreReminder: (PrayerReminderConfig) -> Unit = {},
  onTestIqamah: (PrayerReminderConfig) -> Unit = {},
  onOpenMonthlyCalendar: () -> Unit = {},
  onOpenOptimizationGuide: () -> Unit = {},
  onOpenTasbeeh: () -> Unit = {},
  onToggleTodayFasting: () -> Unit = {},
  onToggleFastingDay: (String, String, SunnahFastType) -> Unit = { _, _, _ -> },
  onFindNearbyMosques: () -> Unit = {},
  senderName: String = "",
  onSaveMosque: (SavedMosqueEntity) -> Unit = {},
  onDeleteMosque: (Long) -> Unit = {},
  onAddCustomEvent: (title: String, month: Int, day: Int, notes: String) -> Unit = { _, _, _, _ -> },
  onDeleteCustomEvent: (Long) -> Unit = {},
  onInitializeQadaPlan: (yearsMissed: Int, includeWitr: Boolean, fastsMissed: Int) -> Unit = { _, _, _ -> },
  onAdjustQadaPrayer: (PrayerName, Int) -> Unit = { _, _ -> },
  onAdjustQadaWitr: (Int) -> Unit = {},
  onAdjustFasts: (Int) -> Unit = {},
  onLogFullDayQada: () -> Unit = {},
  onNotifyStatus: (String) -> Unit = {},
  onSelectMapRadius: (Int) -> Unit = {},
  onRetryMapSearch: () -> Unit = {},
  onSaveDiscoveredMosque: (NearbyMosquePin) -> Unit = {},
  onOpenMosqueDirections: (NearbyMosquePin) -> Unit = {},
  onOpenExternalMosqueMap: () -> Unit = {},
  onDismissMapBanner: () -> Unit = {},
  onDismissNearbyMosquesMap: () -> Unit = {},
  onSelectMapCategory: (NearbyPlaceCategory) -> Unit = {},
  onFindNearbyHalal: () -> Unit = {},
  onOpenQuranRadio: () -> Unit = {},
  onOpenHadithLibrary: () -> Unit = {},
  onOpenPersonalDuas: () -> Unit = {},
  onOpenWuduPrayerGuide: () -> Unit = {},
  onToggleMosqueQuietMode: () -> Unit = {},
  onRefreshMosqueQuietStatus: () -> Unit = {},
  enableMapWebView: Boolean = true,
  renderNearbyMapSheetLocally: Boolean = true,
  countdownTextFlow: StateFlow<String>? = null,
  onToggleRamadanCheckin: (dateKey: String, checkinKey: String) -> Unit = { _, _ -> },
  todayLoggedPrayers: Set<PrayerName> = emptySet(),
  onTogglePrayerLogged: (PrayerName) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val schedule = uiState.schedule
  var editingPrayer by remember { mutableStateOf<PrayerName?>(null) }
  var showHijriConverter by remember { mutableStateOf(false) }
  var showMosqueDirectory by remember { mutableStateOf(false) }
  var showAddCustomEvent by remember { mutableStateOf(false) }
  var showRamadanImsakiyah by remember { mutableStateOf(false) }
  val ramadanStatus = remember(uiState.currentHijriDate, uiState.settings.ramadanPreviewModeEnabled) {
    uiState.currentHijriDate?.let { hijri ->
      RamadanImsakiyahCalculator.detectRamadanStatus(
        hijriDate = hijri,
        previewEnabled = uiState.settings.ramadanPreviewModeEnabled,
      )
    }
  }
  val homeLayout = remember(uiState.settings.homeLayoutConfig) {
    uiState.settings.homeLayoutConfig.normalized()
  }
  val visibleOptionalCards = remember(homeLayout) {
    homeLayout.visibleOrderedCards()
  }
  val primaryMosque = remember(uiState.savedMosques) {
    uiState.savedMosques.firstOrNull { it.isPrimary } ?: uiState.savedMosques.firstOrNull()
  }
  var batteryDiagnostics by remember {
    mutableStateOf(DeviceCompatibilityHelper.inspectBatteryDiagnostics(context))
  }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        batteryDiagnostics = DeviceCompatibilityHelper.inspectBatteryDiagnostics(context)
        onRefreshMosqueQuietStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  MultiPaneLayout(
    maxTwoPaneWidth = 1120.dp,
    primaryWeight = 0.48f,
    secondaryWeight = 0.52f,
    primaryPane = { paneModifier ->
      Column(
        modifier = paneModifier
          .verticalScroll(rememberScrollState())
          .testTag("dashboard_left_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        HeroCountdownCard(
          uiState = uiState,
          schedule = schedule,
          hasLocationPermission = hasLocationPermission,
          strings = strings,
          context = context,
          countdownTextFlow = countdownTextFlow,
          onRefreshGps = onRefreshGps,
          onRequestLocation = onRequestLocation,
          onQuickToggleTheme = onQuickToggleTheme,
          onOpenHijriConverter = { showHijriConverter = true },
          onOpenSettings = onOpenSettings,
          onCustomizeNextPrayer = {
            uiState.nextPrayer?.prayer?.let { editingPrayer = it }
          },
        )
        val notificationsBlocked = !hasNotificationPermission || !batteryDiagnostics.areNotificationsEnabled
        if (notificationsBlocked) {
          NotificationsDisabledBannerCard(
            language = uiState.settings.language,
            onOpenNotificationSettings = { DeviceCompatibilityHelper.openAppNotificationSettings(context) },
          )
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
          !batteryDiagnostics.canScheduleExactAlarms
        ) {
          ExactAlarmPermissionBannerCard(
            language = uiState.settings.language,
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
                  settings = uiState.settings,
                  onToggleCheckin = onToggleRamadanCheckin,
                  onOpenImsakiyah = { showRamadanImsakiyah = true },
                )
              }
            }
            HomeCardId.MOSQUE_QUIET_MODE -> {
              MosqueQuietModeQuickCard(
                isActive = uiState.mosqueQuietActive,
                remainingMinutes = uiState.mosqueQuietRemainingMinutes,
                language = uiState.settings.language,
                onToggle = onToggleMosqueQuietMode,
              )
            }
            HomeCardId.TODAY_HIJRI -> {
              TodayHijriCard(
                uiState = uiState,
                strings = strings,
                onOpenHijriConverter = { showHijriConverter = true },
              )
            }
            HomeCardId.DAILY_INSPIRATION -> {
              DailyInspirationCard(
                language = uiState.settings.language,
              )
            }
            HomeCardId.NIGHT_MILESTONES -> {
              uiState.nightMilestones?.let { milestones ->
                NightMilestonesCard(
                  milestones = milestones,
                  language = uiState.settings.language,
                )
              }
            }
            HomeCardId.PRIMARY_MOSQUE_IQAMAH -> {
              if (primaryMosque != null) {
                PrimaryMosqueIqamahCard(
                  mosque = primaryMosque,
                  language = uiState.settings.language,
                  onManage = { showMosqueDirectory = true },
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
                onOpenAddEvent = { showAddCustomEvent = true },
                onDeleteCustomEvent = onDeleteCustomEvent,
              )
            }
          }
        }
        Spacer(Modifier.height(12.dp))
      }
    },
    secondaryPane = { paneModifier ->
      val rightPaneListState = rememberLazyListState()
      LazyColumn(
        state = rightPaneListState,
        modifier = paneModifier.testTag("dashboard_right_pane"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (schedule != null) {
          item(key = "schedule_header", contentType = "section_header") {
            DailyScheduleSectionHeader(
              strings = strings,
              onOpenMonthlyCalendar = onOpenMonthlyCalendar,
            )
          }
          if (schedule.isPolarApproximation) {
            item(key = "polar_approx_notice_pane", contentType = "polar_notice") {
              PolarApproximationNoticeCard(
                language = uiState.settings.language,
                approximationLatitude = schedule.polarApproximationLatitude,
              )
            }
          }
          items(schedule.entries, key = { it.prayer.key }, contentType = { "prayer_row" }) { entry ->
            val isNext = uiState.nextPrayer?.prayer == entry.prayer
            val reminder = uiState.settings.reminderConfigs[entry.prayer] ?: PrayerReminderConfig(entry.prayer)
            PrayerRowCard(
              entry = entry,
              isNext = isNext,
              reminder = reminder,
              onClick = { editingPrayer = entry.prayer },
              isPrayerLogged = entry.prayer in todayLoggedPrayers,
              onTogglePrayerLogged = { onTogglePrayerLogged(entry.prayer) },
            )
          }
        }
      }
    },
    singleColumnContent = { singleModifier ->
      val singleColumnListState = rememberLazyListState()
      val scrollScope = rememberCoroutineScope()
      val showScrollToTop by remember(singleColumnListState) {
        derivedStateOf { singleColumnListState.firstVisibleItemIndex > 2 }
      }
      Box(modifier = singleModifier) {
        LazyColumn(
          state = singleColumnListState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_single_column_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        item(key = "hero_countdown", contentType = "hero") {
          HeroCountdownCard(
            uiState = uiState,
            schedule = schedule,
            hasLocationPermission = hasLocationPermission,
            strings = strings,
            context = context,
            countdownTextFlow = countdownTextFlow,
            onRefreshGps = onRefreshGps,
            onRequestLocation = onRequestLocation,
            onQuickToggleTheme = onQuickToggleTheme,
            onOpenHijriConverter = { showHijriConverter = true },
            onOpenSettings = onOpenSettings,
            onCustomizeNextPrayer = {
              uiState.nextPrayer?.prayer?.let { editingPrayer = it }
            },
          )
        }

        if (schedule != null) {
          if (schedule.isPolarApproximation) {
            item(key = "polar_approx_notice_single", contentType = "polar_notice") {
              PolarApproximationNoticeCard(
                language = uiState.settings.language,
                approximationLatitude = schedule.polarApproximationLatitude,
              )
            }
          }
          items(schedule.entries, key = { it.prayer.key }, contentType = { "prayer_row" }) { entry ->
            val isNext = uiState.nextPrayer?.prayer == entry.prayer
            val reminder = uiState.settings.reminderConfigs[entry.prayer] ?: PrayerReminderConfig(entry.prayer)
            PrayerRowCard(
              entry = entry,
              isNext = isNext,
              reminder = reminder,
              onClick = { editingPrayer = entry.prayer },
              isPrayerLogged = entry.prayer in todayLoggedPrayers,
              onTogglePrayerLogged = { onTogglePrayerLogged(entry.prayer) },
            )
          }
          item(key = "schedule_header", contentType = "section_header") {
            DailyScheduleSectionHeader(
              strings = strings,
              onOpenMonthlyCalendar = onOpenMonthlyCalendar,
            )
          }
        }

        val notificationsBlockedSingle = !hasNotificationPermission || !batteryDiagnostics.areNotificationsEnabled
        if (notificationsBlockedSingle) {
          item(key = "notifications_disabled_banner", contentType = "banner") {
            NotificationsDisabledBannerCard(
              language = uiState.settings.language,
              onOpenNotificationSettings = { DeviceCompatibilityHelper.openAppNotificationSettings(context) },
            )
          }
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
          !batteryDiagnostics.canScheduleExactAlarms
        ) {
          item(key = "exact_alarm_banner", contentType = "banner") {
            ExactAlarmPermissionBannerCard(
              language = uiState.settings.language,
              onOpenExactAlarmSettings = { DeviceCompatibilityHelper.openExactAlarmSettings(context) },
            )
          }
        }

        if (!hasLocationPermission) {
          item(key = "permissions_banner", contentType = "banner") {
            PermissionsBannerCard(
              hasLocationPermission = hasLocationPermission,
              hasNotificationPermission = hasNotificationPermission,
              strings = strings,
              onRequestLocation = onRequestLocation,
              onRequestNotification = onRequestNotification,
            )
          }
        }

        if (batteryDiagnostics.hasBatteryRestriction) {
          item(key = "battery_banner", contentType = "banner") {
            BatteryRestrictionBannerCard(
              uiState = uiState,
              onOpenOptimizationGuide = onOpenOptimizationGuide,
            )
          }
        }

        visibleOptionalCards.forEach { cardId ->
          when (cardId) {
            HomeCardId.RAMADAN_HEADER -> {
              if (ramadanStatus?.isRamadanActive == true) {
                item(key = "ramadan_header_card", contentType = "ramadan_card") {
                  RamadanDashboardHeaderCard(
                    ramadanStatus = ramadanStatus,
                    schedule = schedule,
                    settings = uiState.settings,
                    onToggleCheckin = onToggleRamadanCheckin,
                    onOpenImsakiyah = { showRamadanImsakiyah = true },
                  )
                }
              }
            }
            HomeCardId.MOSQUE_QUIET_MODE -> {
              item(key = "mosque_quiet_mode", contentType = "mosque_quiet_card") {
                MosqueQuietModeQuickCard(
                  isActive = uiState.mosqueQuietActive,
                  remainingMinutes = uiState.mosqueQuietRemainingMinutes,
                  language = uiState.settings.language,
                  onToggle = onToggleMosqueQuietMode,
                )
              }
            }
            HomeCardId.TODAY_HIJRI -> {
              item(key = "today_hijri", contentType = "hijri_card") {
                TodayHijriCard(
                  uiState = uiState,
                  strings = strings,
                  onOpenHijriConverter = { showHijriConverter = true },
                )
              }
            }
            HomeCardId.DAILY_INSPIRATION -> {
              item(key = "daily_inspiration", contentType = "inspiration") {
                DailyInspirationCard(
                  language = uiState.settings.language,
                )
              }
            }
            HomeCardId.NIGHT_MILESTONES -> {
              uiState.nightMilestones?.let { milestones ->
                item(key = "night_milestones", contentType = "milestones") {
                  NightMilestonesCard(
                    milestones = milestones,
                    language = uiState.settings.language,
                  )
                }
              }
            }
            HomeCardId.PRIMARY_MOSQUE_IQAMAH -> {
              if (primaryMosque != null) {
                item(key = "primary_mosque", contentType = "mosque_card") {
                  PrimaryMosqueIqamahCard(
                    mosque = primaryMosque,
                    language = uiState.settings.language,
                    onManage = { showMosqueDirectory = true },
                  )
                }
              }
            }
            HomeCardId.FASTING_TRACKER -> {
              item(key = "fasting_tracker", contentType = "fasting_card") {
                FastingTrackerCard(
                  uiState = uiState,
                  onToggleTodayFasting = onToggleTodayFasting,
                  onToggleFastingDay = onToggleFastingDay,
                )
              }
            }
            HomeCardId.ISLAMIC_EVENTS -> {
              item(key = "islamic_events", contentType = "events_card") {
                IslamicEventsCard(
                  uiState = uiState,
                  onOpenAddEvent = { showAddCustomEvent = true },
                  onDeleteCustomEvent = onDeleteCustomEvent,
                )
              }
            }
          }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
        }
        com.taha.azanquran.ui.components.TahaScrollToTopButton(
          visible = showScrollToTop,
          onClick = { scrollScope.launch { singleColumnListState.animateScrollToItem(0) } },
          contentDescription = strings.navPrayers,
          testTag = "dashboard_scroll_top_button",
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp),
        )
      }
    },
  )

  editingPrayer?.let { prayer ->
    val currentConfig = uiState.settings.reminderConfigs[prayer] ?: PrayerReminderConfig(prayer)
    PrayerAlertCustomizationSheet(
      initialConfig = currentConfig,
      onDismiss = { editingPrayer = null },
      onSave = { updated ->
        onUpdateReminder(updated)
        editingPrayer = null
      },
      onTestAlert = onTestPrayerAlert,
      onTestPreReminder = onTestPreReminder,
      onTestIqamah = onTestIqamah,
    )
  }

  if (showHijriConverter) {
    HijriConverterSheet(
      initialGregorianDate = uiState.currentGregorianDate ?: todayGregorianDateFallback(),
      language = uiState.settings.language,
      onDismiss = { showHijriConverter = false },
    )
  }

  if (showMosqueDirectory) {
    MosqueDirectoryBottomSheet(
      mosques = uiState.savedMosques,
      language = uiState.settings.language,
      onSaveMosque = onSaveMosque,
      onDeleteMosque = onDeleteMosque,
      onFindNearbyOnMap = {
        showMosqueDirectory = false
        onFindNearbyMosques()
      },
      onDismiss = { showMosqueDirectory = false },
    )
  }

  if (renderNearbyMapSheetLocally && uiState.nearbyMosquesMap.isOpen) {
    val savedNames = remember(uiState.savedMosques) {
      uiState.savedMosques.map { it.name }.toSet()
    }
    NearbyMosquesMapBottomSheet(
      mapState = uiState.nearbyMosquesMap,
      savedMosqueNames = savedNames,
      qiblaBearingDegrees = schedule?.qiblaBearingDegrees ?: 135.0,
      hasLocationPermission = hasLocationPermission,
      language = uiState.settings.language,
      onSelectRadius = onSelectMapRadius,
      onRetrySearch = onRetryMapSearch,
      onRefreshGps = onRefreshGps,
      onRequestLocationPermission = onRequestLocation,
      onSaveMosque = onSaveDiscoveredMosque,
      onOpenDirections = onOpenMosqueDirections,
      onOpenExternalMap = onOpenExternalMosqueMap,
      onDismissStatusBanner = onDismissMapBanner,
      onDismiss = onDismissNearbyMosquesMap,
      onSelectCategory = onSelectMapCategory,
      isMosqueQuietActive = uiState.mosqueQuietActive,
      mosqueQuietRemainingMinutes = uiState.mosqueQuietRemainingMinutes,
      onToggleMosqueQuietMode = onToggleMosqueQuietMode,
      enableWebView = enableMapWebView,
    )
  }

  if (showAddCustomEvent) {
    CustomHijriEventDialog(
      language = uiState.settings.language,
      onSave = onAddCustomEvent,
      onDismiss = { showAddCustomEvent = false },
    )
  }

  if (showRamadanImsakiyah) {
    RamadanImsakiyahBottomSheet(
      settings = uiState.settings,
      nightMilestones = uiState.nightMilestones,
      nextPrayer = uiState.nextPrayer,
      countdownText = uiState.countdownText,
      currentHijriDate = uiState.currentHijriDate,
      onDismiss = { showRamadanImsakiyah = false },
    )
  }
}

@Composable
private fun PolarApproximationNoticeCard(
  language: AppLanguage,
  approximationLatitude: Double?,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val latLabel = approximationLatitude?.let {
    String.format(java.util.Locale.US, "%.1f°", kotlin.math.abs(it))
  }
  val title = if (isAr) {
    "تقدير لمناطق خطوط العرض القطبية"
  } else {
    "Polar Region Estimation Notice"
  }
  val body = if (isAr) {
    val refPart = if (latLabel != null) " (استرشاداً بأقرب خط عرض صالح $latLabel على نفس خط الطول)" else ""
    "لا يحدث شروق أو غروب طبيعي في هذا الموقع اليوم، لذا تُعرض مواقيت تقديرية$refPart ولا تُعد فتوى مستقلة؛ يُنصح بمراجعة المسجد أو الجهة الشرعية المحلية."
  } else {
    val refPart = if (latLabel != null) " using the nearest valid latitude ($latLabel) on your longitude" else ""
    "No natural sunrise/sunset occurs at this latitude on this date. Displayed times are an estimate$refPart and not an independent religious ruling; please consult your local mosque or scholarly authority."
  }
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("polar_approximation_notice_card"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Outlined.Info,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
          .padding(top = 2.dp)
          .size(18.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
        )
      }
    }
  }
}
