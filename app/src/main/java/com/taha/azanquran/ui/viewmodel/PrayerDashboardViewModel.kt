package com.taha.azanquran.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taha.azanquran.data.local.CustomHijriEventEntity
import com.taha.azanquran.data.local.FastingDao
import com.taha.azanquran.data.local.FastingRepository
import com.taha.azanquran.data.local.IslamicToolsRepository
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.OfflineScheduleEntity
import com.taha.azanquran.data.local.OfflineScheduleRepository
import com.taha.azanquran.data.local.QadaProgressEntity
import com.taha.azanquran.data.local.SavedCityEntity
import com.taha.azanquran.data.local.SavedMosqueEntity
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog
import com.taha.azanquran.domain.dhikr.PeriodicReminderMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.HomeLayoutConfig
import com.taha.azanquran.domain.model.NightAndSunnahMilestones
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.domain.prayer.FastingDayStatus
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.IslamicCalendarEvents
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.domain.prayer.SunnahFastType
import com.taha.azanquran.domain.prayer.UpcomingIslamicEvent
import com.taha.azanquran.location.GeoMath
import com.taha.azanquran.location.LocationFetchResult
import com.taha.azanquran.location.LocationService
import com.taha.azanquran.location.MosqueFinderHelper
import com.taha.azanquran.location.NearbyMosquePin
import com.taha.azanquran.location.NearbyMosqueRepository
import com.taha.azanquran.location.NearbyPlaceCategory
import com.taha.azanquran.localization.FastingEventsCopy
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.IqamaReminderWorker
import com.taha.azanquran.notifications.MosqueQuietStatus
import com.taha.azanquran.notifications.MosqueQuietToggleResult
import com.taha.azanquran.notifications.OngoingCountdownNotificationHelper
import com.taha.azanquran.notifications.PrayerAlertStage
import com.taha.azanquran.notifications.PrayerNotificationService
import com.taha.azanquran.sensors.CompassReading
import com.taha.azanquran.sensors.QiblaCompassManager
import com.taha.azanquran.ui.components.NearbyMosquesMapState
import com.taha.azanquran.ui.components.localizedNearbySearchError
import com.taha.azanquran.update.PlayUpdateState
import com.taha.azanquran.widget.NoorAzanWidgetProvider
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class PrayerDashboardUiState(
  val settings: UserAppSettings = UserAppSettings(),
  val schedule: DailyPrayerSchedule? = null,
  val nextPrayer: PrayerTimeEntry? = null,
  val countdownText: String = "00:00:00",
  val statusMessage: String? = null,
  val isFetchingGps: Boolean = false,
  val gpsAccuracyMeters: Float? = null,
  val isHighAccuracyGps: Boolean = false,
  val currentGregorianDate: GregorianDate? = null,
  val currentHijriDate: HijriDate? = null,
  val todayFastingStatus: FastingDayStatus? = null,
  val upcomingSunnahFasts: List<FastingDayStatus> = emptyList(),
  val completedFastsCount: Int = 0,
  val upcomingIslamicEvents: List<UpcomingIslamicEvent> = emptyList(),
  val nightMilestones: NightAndSunnahMilestones? = null,
  val qadaProgress: QadaProgressEntity = QadaProgressEntity(),
  val savedMosques: List<SavedMosqueEntity> = emptyList(),
  val customHijriEvents: List<CustomHijriEventEntity> = emptyList(),
  val nearbyMosquesMap: NearbyMosquesMapState = NearbyMosquesMapState(),
  val mosqueQuietActive: Boolean = false,
  val mosqueQuietRemainingMinutes: Int = 0,
  val settingsLoaded: Boolean = false,
)

class PrayerDashboardViewModel(
  private val appContext: Context,
  private val settingsRepository: SettingsRepository,
  private val offlineRepository: OfflineScheduleRepository,
  private val locationService: LocationService = LocationService(appContext),
  private val fastingDao: FastingDao = NoorAzanDatabase.getInstance(appContext).fastingDao(),
  private val islamicToolsRepository: IslamicToolsRepository = IslamicToolsRepository(
    NoorAzanDatabase.getInstance(appContext).islamicToolsDao()
  ),
  private val nearbyMosqueRepository: NearbyMosqueRepository = NearbyMosqueRepository(appContext = appContext),
) : ViewModel() {

  private val compassManager = QiblaCompassManager(appContext)
  private val fastingRepository = FastingRepository(fastingDao)
  private val _playUpdateState = MutableStateFlow<PlayUpdateState>(PlayUpdateState.Idle)
  val playUpdateState: StateFlow<PlayUpdateState> = _playUpdateState.asStateFlow()
  private val _playUpdateBannerDismissed = MutableStateFlow(false)
  val playUpdateBannerDismissed: StateFlow<Boolean> = _playUpdateBannerDismissed.asStateFlow()
  @Volatile private var cachedMilestoneKey: String = ""
  @Volatile private var cachedMilestones: NightAndSunnahMilestones? = null
  private var nearbySearchJob: Job? = null

  private val _isFetchingGps = MutableStateFlow(false)
  private val _statusMessage = MutableStateFlow<String?>(null)
  private val _gpsAccuracyMeters = MutableStateFlow<Float?>(null)
  private val _isHighAccuracyGps = MutableStateFlow(false)
  private val _nearbyMosquesMap = MutableStateFlow(NearbyMosquesMapState())
  private val _mosqueQuietStatus = MutableStateFlow(com.taha.azanquran.notifications.MosqueQuietStatus())
  private val _settingsLoaded = MutableStateFlow(false)
  private val _pendingSchedulePdfShare = MutableStateFlow<com.taha.azanquran.notifications.MonthlyScheduleShareHelper.GeneratedSchedulePdf?>(null)

  private val initJob: Job = viewModelScope.launch(Dispatchers.IO) {
    _mosqueQuietStatus.value = AutoSilentDndManager.getMosqueQuietStatus(appContext)
    settingsRepository.ensureDefaultsSeeded()
    com.taha.azanquran.domain.quran.OnlineTafsirRepository.purgeLegacyUnverifiedCacheIfNeeded(appContext)
    PrayerNotificationService.scheduleFromStoredSettings(appContext)
  }

  @androidx.annotation.VisibleForTesting
  internal fun awaitInitForTests() {
    kotlinx.coroutines.runBlocking {
      kotlinx.coroutines.withTimeoutOrNull(5_000L) {
        initJob.join()
      }
    }
  }

  val isFetchingGpsFlow: StateFlow<Boolean> = _isFetchingGps.asStateFlow()
  val statusMessageFlow: StateFlow<String?> = _statusMessage.asStateFlow()
  val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()
  val pendingSchedulePdfShareFlow: StateFlow<com.taha.azanquran.notifications.MonthlyScheduleShareHelper.GeneratedSchedulePdf?> =
    _pendingSchedulePdfShare.asStateFlow()

  val qadaProgressFlow: StateFlow<QadaProgressEntity> = islamicToolsRepository.qadaProgressFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), QadaProgressEntity())

  val settings: StateFlow<UserAppSettings> = settingsRepository.settingsFlow
    .onEach { _settingsLoaded.value = true }
    .stateIn(viewModelScope, SharingStarted.Eagerly, UserAppSettings())

  private fun latestSettings(): UserAppSettings =
    if (uiState.value.schedule != null) uiState.value.settings else settings.value

  @OptIn(ExperimentalCoroutinesApi::class)
  val compassState: StateFlow<CompassReading> = settingsRepository.settingsFlow
    .map { it.activeCity.latitude to it.activeCity.longitude }
    .distinctUntilChanged()
    .flatMapLatest { (lat, lng) -> compassManager.observeCompass(latitude = lat, longitude = lng) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CompassReading())

  val savedOfflineCities: StateFlow<List<SavedCityEntity>> = offlineRepository.observeSavedCities()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val toolsFlow = combine(
    islamicToolsRepository.qadaProgressFlow,
    islamicToolsRepository.savedMosquesFlow,
    islamicToolsRepository.customEventsFlow,
    _nearbyMosquesMap,
  ) { qada, mosques, events, mapState ->
    ToolsBundle(qada, mosques, events, mapState)
  }

  private val auxMetaFlow = combine(
    _gpsAccuracyMeters,
    _isHighAccuracyGps,
    toolsFlow,
    _mosqueQuietStatus,
  ) { acc, high, tools, quietStatus ->
    AuxMetaState(
      accuracyMeters = acc,
      highAccuracy = high,
      qada = tools.qada,
      mosques = tools.mosques,
      customEvents = tools.events,
      nearbyMosquesMap = tools.mapState,
      mosqueQuietStatus = quietStatus,
    )
  }

  private fun formatCountdown(remainingMillis: Long): String {
    val totalSec = remainingMillis.coerceAtLeast(0L) / 1000L
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
  }

  private fun computeScheduleSnapshot(
    currentSettings: UserAppSettings,
    fastingLogs: List<com.taha.azanquran.data.local.FastingLogEntity>,
    nowMillis: Long,
  ): ComputedScheduleSnapshot {
    val tz = TimeZone.getTimeZone(currentSettings.activeCity.timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val currentGreg = GregorianDate(year = year, month = month, day = day)
    val hijriAdj = currentSettings.hijriDayAdjustment.coerceIn(-2, 2)
    val currentHijri = HijriDateConverter.gregorianToHijri(year, month, day, dayAdjustment = hijriAdj)
    val (schedule, nextEntry) = PrayerTimesCalculator.findNextFardPrayer(
      settings = currentSettings,
      nowMillis = nowMillis,
    )
    val remainingMillis = (nextEntry.epochMillis - nowMillis).coerceAtLeast(0L)

    val fastedMap = fastingLogs
      .filter { it.completed }
      .associate { it.dateKey to SunnahFastType.fromKey(it.fastType) }
    val todayFasting = IslamicCalendarEvents.inspectFastingDay(
      gregorianDate = currentGreg,
      hijriDate = currentHijri,
      fastedMap = fastedMap,
    )
    val upcomingFasts = IslamicCalendarEvents.upcomingSunnahFasts(
      fromGregorian = currentGreg,
      fastedMap = fastedMap,
      limit = 6,
      hijriDayAdjustment = hijriAdj,
    )
    val upcomingEvents = IslamicCalendarEvents.upcomingIslamicEvents(
      fromGregorian = currentGreg,
      limit = 4,
      hijriDayAdjustment = hijriAdj,
    )

    val milestoneKey = "${year}-${month}-${day}_${currentSettings.activeCity.id}_${currentSettings.calculationMethod.key}_${currentSettings.asrJuristic.key}_${currentSettings.highLatitudeRule.key}_${currentSettings.isSummerTimeActive}_${currentSettings.use24Hour}"
    val milestones = if (cachedMilestoneKey == milestoneKey && cachedMilestones != null) {
      cachedMilestones
    } else {
      runCatching { PrayerTimesCalculator.calculateNightMilestones(currentSettings, Date(nowMillis)) }
        .getOrNull()
        ?.also {
          cachedMilestoneKey = milestoneKey
          cachedMilestones = it
        }
    }

    return ComputedScheduleSnapshot(
      settings = currentSettings,
      schedule = schedule,
      nextPrayer = nextEntry,
      initialCountdownText = formatCountdown(remainingMillis),
      currentGregorianDate = currentGreg,
      currentHijriDate = currentHijri,
      todayFastingStatus = todayFasting,
      upcomingSunnahFasts = upcomingFasts,
      completedFastsCount = fastedMap.size,
      upcomingIslamicEvents = upcomingEvents,
      nightMilestones = milestones,
    )
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private val computedScheduleFlow: Flow<ComputedScheduleSnapshot> = combine(
    settingsRepository.settingsFlow,
    fastingRepository.observeFastingLogs(),
  ) { currentSettings, fastingLogs ->
    currentSettings to fastingLogs
  }.flatMapLatest { (currentSettings, fastingLogs) ->
    flow {
      while (true) {
        val nowMillis = System.currentTimeMillis()
        val snapshot = computeScheduleSnapshot(currentSettings, fastingLogs, nowMillis)
        emit(snapshot)
        val nextBoundary = snapshot.nextPrayer.epochMillis
        val waitMs = (nextBoundary - nowMillis + 250L).coerceIn(1_000L, 5 * 60_000L)
        delay(waitMs)
      }
    }
  }.distinctUntilChanged { old, new ->
    old.settings == new.settings &&
      old.schedule == new.schedule &&
      old.nextPrayer == new.nextPrayer &&
      old.currentGregorianDate == new.currentGregorianDate &&
      old.currentHijriDate == new.currentHijriDate &&
      old.todayFastingStatus == new.todayFastingStatus &&
      old.upcomingSunnahFasts == new.upcomingSunnahFasts &&
      old.completedFastsCount == new.completedFastsCount &&
      old.upcomingIslamicEvents == new.upcomingIslamicEvents &&
      old.nightMilestones == new.nightMilestones
  }.onEach { snapshot ->
    val tz = TimeZone.getTimeZone(snapshot.settings.activeCity.timeZoneId)
    IqamaReminderWorker.scheduleOrCancel(
      context = appContext,
      schedule = snapshot.schedule,
      prefs = snapshot.settings.iqamaPreferences,
      timeZone = tz,
      isSummerTimeActive = snapshot.settings.isSummerTimeActive,
    )
  }.flowOn(Dispatchers.Default)

  val uiState: StateFlow<PrayerDashboardUiState> = combine(
    computedScheduleFlow,
    _isFetchingGps,
    _statusMessage,
    auxMetaFlow,
  ) { snapshot, fetchingGps, msg, auxMeta ->
    PrayerDashboardUiState(
      settings = snapshot.settings,
      schedule = snapshot.schedule,
      nextPrayer = snapshot.nextPrayer,
      countdownText = snapshot.initialCountdownText,
      statusMessage = msg,
      isFetchingGps = fetchingGps,
      gpsAccuracyMeters = auxMeta.accuracyMeters,
      isHighAccuracyGps = auxMeta.highAccuracy,
      currentGregorianDate = snapshot.currentGregorianDate,
      currentHijriDate = snapshot.currentHijriDate,
      todayFastingStatus = snapshot.todayFastingStatus,
      upcomingSunnahFasts = snapshot.upcomingSunnahFasts,
      completedFastsCount = snapshot.completedFastsCount,
      upcomingIslamicEvents = snapshot.upcomingIslamicEvents,
      nightMilestones = snapshot.nightMilestones,
      qadaProgress = auxMeta.qada,
      savedMosques = auxMeta.mosques,
      customHijriEvents = auxMeta.customEvents,
      nearbyMosquesMap = auxMeta.nearbyMosquesMap,
      mosqueQuietActive = auxMeta.mosqueQuietStatus.isActive,
      mosqueQuietRemainingMinutes = auxMeta.mosqueQuietStatus.remainingMinutes,
      settingsLoaded = true,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = PrayerDashboardUiState(),
  )

  @OptIn(ExperimentalCoroutinesApi::class)
  val countdownTextFlow: StateFlow<String> = uiState
    .map { it.nextPrayer?.epochMillis }
    .distinctUntilChanged()
    .flatMapLatest { targetEpoch ->
      flow {
        if (targetEpoch == null) {
          emit("00:00:00")
          return@flow
        }
        while (true) {
          emit(formatCountdown(targetEpoch - System.currentTimeMillis()))
          delay(1000L)
        }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "00:00:00")

  private data class ComputedScheduleSnapshot(
    val settings: UserAppSettings,
    val schedule: DailyPrayerSchedule,
    val nextPrayer: PrayerTimeEntry,
    val initialCountdownText: String,
    val currentGregorianDate: GregorianDate,
    val currentHijriDate: HijriDate,
    val todayFastingStatus: FastingDayStatus,
    val upcomingSunnahFasts: List<FastingDayStatus>,
    val completedFastsCount: Int,
    val upcomingIslamicEvents: List<UpcomingIslamicEvent>,
    val nightMilestones: NightAndSunnahMilestones?,
  )

  private data class ToolsBundle(
    val qada: QadaProgressEntity,
    val mosques: List<SavedMosqueEntity>,
    val events: List<CustomHijriEventEntity>,
    val mapState: NearbyMosquesMapState,
  )

  private data class AuxMetaState(
    val accuracyMeters: Float?,
    val highAccuracy: Boolean,
    val qada: QadaProgressEntity,
    val mosques: List<SavedMosqueEntity>,
    val customEvents: List<CustomHijriEventEntity>,
    val nearbyMosquesMap: NearbyMosquesMapState,
    val mosqueQuietStatus: MosqueQuietStatus,
  )

  fun observeCachedSchedulesForCity(cityId: String): Flow<List<OfflineScheduleEntity>> {
    val cur = latestSettings()
    return offlineRepository.observeCachedSchedules(
      cityId = cityId,
      method = cur.calculationMethod,
      asrJuristic = cur.asrJuristic,
    )
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsRepository.setThemeMode(mode) }
  }

  fun setThemePalette(palette: com.taha.azanquran.domain.model.ThemePalette) {
    viewModelScope.launch { settingsRepository.setThemePalette(palette) }
  }

  fun updateHomeLayoutConfig(config: HomeLayoutConfig) {
    viewModelScope.launch {
      settingsRepository.updateHomeLayoutConfig(config)
    }
  }

  fun updateIqamaPreferences(prefs: IqamaPreferences) {
    viewModelScope.launch {
      settingsRepository.updateIqamaPreferences(prefs)
      val curSchedule = uiState.value.schedule
      val currentSettings = latestSettings()
      val tz = TimeZone.getTimeZone(currentSettings.activeCity.timeZoneId)
      IqamaReminderWorker.scheduleOrCancel(
        context = appContext,
        schedule = curSchedule,
        prefs = prefs,
        timeZone = tz,
        isSummerTimeActive = currentSettings.isSummerTimeActive,
      )
    }
  }

  fun setRamadanPreviewModeEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setRamadanPreviewModeEnabled(enabled) }
  }

  fun setRamadanImsakOffsetMinutes(minutes: Int) {
    viewModelScope.launch { settingsRepository.setRamadanImsakOffsetMinutes(minutes) }
  }

  fun toggleRamadanDailyCheckin(dateKey: String, checkinKey: String) {
    viewModelScope.launch { settingsRepository.toggleRamadanDailyCheckin(dateKey, checkinKey) }
  }

  fun reportPlayUpdateState(state: PlayUpdateState) {
    _playUpdateState.value = state
    if (state is PlayUpdateState.UpdateAvailable || state is PlayUpdateState.ReadyToInstall) {
      _playUpdateBannerDismissed.value = false
    }
  }

  fun dismissPlayUpdateBanner() {
    _playUpdateBannerDismissed.value = true
  }

  fun recordPlayUpdateCheck(
    available: Boolean,
    versionCode: Int?,
    isMandatory: Boolean,
    silentIfUpToDate: Boolean,
  ) {
    if (available && versionCode != null) {
      _playUpdateBannerDismissed.value = false
      _playUpdateState.value = PlayUpdateState.UpdateAvailable(
        availableVersionCode = versionCode,
        isMandatory = isMandatory,
      )
    } else if (!silentIfUpToDate) {
      _playUpdateState.value = PlayUpdateState.UpToDate
    }
  }

  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch {
      settingsRepository.setLanguage(lang)
      rescheduleToday()
    }
  }

  fun setCalculationMethod(method: CalculationMethod) {
    viewModelScope.launch {
      settingsRepository.setCalculationMethod(method)
      rescheduleToday()
    }
  }

  fun setAsrJuristic(juristic: AsrJuristic) {
    viewModelScope.launch {
      settingsRepository.setAsrJuristic(juristic)
      rescheduleToday()
    }
  }

  fun setHighLatitudeRule(rule: HighLatitudeRuleOption) {
    viewModelScope.launch {
      settingsRepository.setHighLatitudeRule(rule)
      rescheduleToday()
    }
  }

  fun setOngoingCountdownEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setOngoingCountdownEnabled(enabled)
      if (!enabled) {
        OngoingCountdownNotificationHelper.cancelOngoingNotification(appContext)
      }
      rescheduleToday()
    }
  }

  fun setAnalyticsEnabled(enabled: Boolean) {
    toggleAnalytics(enabled)
  }

  fun toggleAnalytics(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.toggleAnalytics(enabled)
    }
  }

  fun setCrashlyticsEnabled(enabled: Boolean) {
    toggleCrashlytics(enabled)
  }

  fun toggleCrashlytics(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.toggleCrashlytics(enabled)
    }
  }

  fun setFullScreenAzanEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setFullScreenAzanEnabled(enabled)
      rescheduleToday()
    }
  }

  fun setSmartFajrChallengeEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setSmartFajrChallengeEnabled(enabled)
      rescheduleToday()
    }
  }

  fun refreshMosqueQuietStatus() {
    _mosqueQuietStatus.value = AutoSilentDndManager.getMosqueQuietStatus(appContext)
  }

  fun toggleMosqueQuietMode() {
    val result = AutoSilentDndManager.toggleMosqueQuietMode(
      context = appContext,
      durationMinutes = 30,
    )
    refreshMosqueQuietStatus()
    val isAr = latestSettings().language == AppLanguage.AR || latestSettings().language == AppLanguage.UR
    _statusMessage.value = when (result) {
      MosqueQuietToggleResult.ACTIVATED_DND_SILENT ->
        if (isAr) "تم تفعيل وضع المسجد الصامت لمدة 30 دقيقة (صامت)"
        else "Mosque Quiet Mode active for 30 min (Silent)"
      MosqueQuietToggleResult.ACTIVATED_VIBRATE ->
        if (isAr) "تم تفعيل وضع المسجد الصامت لمدة 30 دقيقة (اهتزاز)"
        else "Mosque Quiet Mode active for 30 min (Vibrate)"
      MosqueQuietToggleResult.RESTORED_NORMAL ->
        if (isAr) "تم إيقاف وضع المسجد الصامت وإعادة الصوت"
        else "Mosque Quiet Mode ended; sound restored"
      MosqueQuietToggleResult.PERMISSION_REQUIRED -> {
        AutoSilentDndManager.openDndPolicySettings(appContext)
        if (isAr) "يرجى منح صلاحية عدم الإزعاج لوضع المسجد الصامت"
        else "Please grant Do Not Disturb access for Mosque Quiet Mode"
      }
      MosqueQuietToggleResult.UNAVAILABLE ->
        if (isAr) "تعذر ضبط وضع الصوت على هذا الجهاز"
        else "Audio control unavailable on this device"
    }
  }

  fun setFridayKahfReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setFridayKahfReminderEnabled(enabled)
      rescheduleToday()
    }
  }

  fun setTahajjudReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setTahajjudReminderEnabled(enabled)
      rescheduleToday()
    }
  }

  fun setDuhaReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setDuhaReminderEnabled(enabled)
      rescheduleToday()
    }
  }

  fun setSunnahFastingReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setSunnahFastingReminderEnabled(enabled)
      rescheduleToday()
    }
  }

  fun setCustomAzanUri(uri: String?) {
    viewModelScope.launch {
      settingsRepository.setCustomAzanUri(uri)
      rescheduleToday()
    }
  }

  fun setPrayerExemptionPauseEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setPrayerExemptionPauseEnabled(enabled)
    }
  }

  fun setOnboardingCompleted(completed: Boolean) {
    viewModelScope.launch {
      settingsRepository.setOnboardingCompleted(completed)
    }
  }

  fun setHijriDayAdjustment(days: Int) {
    viewModelScope.launch {
      settingsRepository.setHijriDayAdjustment(days)
      rescheduleToday()
    }
  }

  fun setDailyInspirationReminder(enabled: Boolean, hour: Int = 8, minute: Int = 30) {
    viewModelScope.launch {
      settingsRepository.setDailyInspirationReminder(enabled, hour, minute)
      rescheduleToday()
    }
  }

  fun setPeriodicReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setPeriodicReminderEnabled(enabled)
      val cur = settingsRepository.settingsFlow.first()
      PrayerNotificationService.schedulePeriodicSpiritualReminder(appContext, cur)
      val isAr = cur.language == AppLanguage.AR || cur.language == AppLanguage.UR
      _statusMessage.value = if (enabled) {
        val intervalText = PeriodicReminderCatalog.formatIntervalLabel(cur.periodicReminderIntervalMinutes, cur.language)
        if (isAr) "تم تفعيل التذكير الدوري ($intervalText)" else "Periodic reminder enabled ($intervalText)"
      } else {
        if (isAr) "تم إيقاف التذكير الدوري" else "Periodic reminder disabled"
      }
    }
  }

  fun setPeriodicReminderMode(mode: PeriodicReminderMode) {
    viewModelScope.launch {
      settingsRepository.setPeriodicReminderMode(mode)
      val cur = settingsRepository.settingsFlow.first()
      PrayerNotificationService.schedulePeriodicSpiritualReminder(appContext, cur)
    }
  }

  fun setPeriodicReminderIntervalMinutes(minutes: Int) {
    viewModelScope.launch {
      settingsRepository.setPeriodicReminderIntervalMinutes(minutes)
      val cur = settingsRepository.settingsFlow.first()
      PrayerNotificationService.schedulePeriodicSpiritualReminder(appContext, cur)
      val intervalText = PeriodicReminderCatalog.formatIntervalLabel(cur.periodicReminderIntervalMinutes, cur.language)
      val isAr = cur.language == AppLanguage.AR || cur.language == AppLanguage.UR
      _statusMessage.value = if (isAr) "سيظهر التذكير $intervalText" else "Reminder scheduled: $intervalText"
    }
  }

  fun setPeriodicReminderReciter(reciter: QuranReciter) {
    viewModelScope.launch {
      settingsRepository.setPeriodicReminderReciter(reciter)
    }
  }

  fun setPeriodicReminderWindow(startMinutes: Int, endMinutes: Int) {
    viewModelScope.launch {
      settingsRepository.setPeriodicReminderWindow(startMinutes, endMinutes)
      val updated = settingsRepository.settingsFlow.first()
      PrayerNotificationService.schedulePeriodicSpiritualReminder(appContext, updated, forceReset = true)
    }
  }

  fun setPeriodicReminderSleepDnd(enabled: Boolean, startMinutes: Int, endMinutes: Int) {
    viewModelScope.launch {
      settingsRepository.setPeriodicReminderSleepDnd(enabled, startMinutes, endMinutes)
      val updated = settingsRepository.settingsFlow.first()
      PrayerNotificationService.schedulePeriodicSpiritualReminder(appContext, updated, forceReset = true)
    }
  }

  fun setPeriodicReminderVolumePercent(volumePercent: Int) {
    viewModelScope.launch {
      settingsRepository.setPeriodicReminderVolumePercent(volumePercent)
      val updated = settingsRepository.settingsFlow.first()
      PrayerNotificationService.schedulePeriodicSpiritualReminder(appContext, updated, forceReset = true)
    }
  }

  fun testPeriodicSpiritualReminder() {
    viewModelScope.launch(Dispatchers.IO) {
      PrayerNotificationService.dispatchPeriodicSpiritualReminderNow(
        context = appContext,
        isTest = true,
      )
      val cur = latestSettings()
      val isAr = cur.language == AppLanguage.AR || cur.language == AppLanguage.UR
      _statusMessage.value = if (isAr) {
        "تم إرسال تجربة التذكير الصوتي"
      } else {
        "Test voice reminder sent"
      }
    }
  }

  fun selectCityWithRecommendedMethod(city: TravelerCity) {
    viewModelScope.launch {
      settingsRepository.selectCity(city, fromGps = false)
      val recommended = CalculationMethod.recommendedForCountry(city.country)
      settingsRepository.setCalculationMethod(recommended)
      rescheduleToday()
      val lang = latestSettings().language
      _statusMessage.value = "${city.name} • ${recommended.localizedName(lang)}"
    }
  }

  /**
   * If the app is still on the untouched Egypt default ("Port Said") while the user's device
   * timezone is in another region (e.g. `Asia/Riyadh` in Saudi Arabia), align the default city
   * and recommended calculation method to the device's timezone region immediately so prayer
   * times are sensible even before GPS finishes locking.
   */
  fun alignUntouchedDefaultCityWithTimeZone() {
    viewModelScope.launch {
      val cur = latestSettings()
      if (cur.activeCity.id != "port_said" || !cur.useGpsLocation) return@launch
      val tzId = java.util.TimeZone.getDefault().id
      if (tzId == "Africa/Cairo") return@launch
      val tzCity = OfflineCities.nearestCityForTimeZone(tzId) ?: return@launch
      if (tzCity.id == "port_said") return@launch
      settingsRepository.selectCity(tzCity, fromGps = true)
      val recommended = CalculationMethod.recommendedForCountry(tzCity.country)
      settingsRepository.setCalculationMethod(recommended)
      rescheduleToday()
    }
  }

  fun initializeQadaPlan(yearsMissed: Int, includeWitr: Boolean, fastsMissed: Int) {
    viewModelScope.launch {
      islamicToolsRepository.initializeQadaPlan(yearsMissed, includeWitr, fastsMissed)
    }
  }

  fun adjustQadaPrayer(prayer: PrayerName, delta: Int) {
    viewModelScope.launch { islamicToolsRepository.adjustQadaPrayer(prayer, delta) }
  }

  fun adjustQadaWitr(delta: Int) {
    viewModelScope.launch { islamicToolsRepository.adjustQadaWitr(delta) }
  }

  fun adjustQadaFasts(delta: Int) {
    viewModelScope.launch { islamicToolsRepository.adjustQadaFasts(delta) }
  }

  fun logFullDayQada() {
    viewModelScope.launch { islamicToolsRepository.logFullDayQada() }
  }

  fun saveMosque(mosque: SavedMosqueEntity) {
    viewModelScope.launch { islamicToolsRepository.saveMosque(mosque) }
  }

  fun deleteMosque(id: Long) {
    viewModelScope.launch { islamicToolsRepository.deleteMosque(id) }
  }

  fun addCustomHijriEvent(title: String, month: Int, day: Int, notes: String) {
    viewModelScope.launch { islamicToolsRepository.addCustomHijriEvent(title, month, day, notes) }
  }

  fun deleteCustomHijriEvent(id: Long) {
    viewModelScope.launch { islamicToolsRepository.deleteCustomHijriEvent(id) }
  }

  fun notifyStatus(message: String) {
    _statusMessage.value = message
  }

  fun setUse24Hour(use24: Boolean) {
    viewModelScope.launch {
      settingsRepository.setUse24Hour(use24)
      rescheduleToday()
    }
  }

  fun setSummerTimeActive(active: Boolean) {
    viewModelScope.launch {
      settingsRepository.setSummerTimeActive(active)
      rescheduleToday()
    }
  }

  fun setAutoTravelLocationSyncEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setAutoTravelLocationSyncEnabled(enabled)
    }
  }

  fun setManualPrayerOffset(prayer: PrayerName, offsetMinutes: Int) {
    viewModelScope.launch {
      settingsRepository.updateManualOffset(prayer, offsetMinutes)
      rescheduleToday()
    }
  }

  fun setKhushuSettings(
    flipToSilenceEnabled: Boolean,
    fadeInAzanEnabled: Boolean,
    autoSilentDuringPrayer: Boolean,
    silentDurationMinutes: Int,
  ) {
    viewModelScope.launch {
      settingsRepository.updateKhushuSettings(
        flipToSilenceEnabled = flipToSilenceEnabled,
        fadeInAzanEnabled = fadeInAzanEnabled,
        autoSilentDuringPrayer = autoSilentDuringPrayer,
        silentDurationMinutes = silentDurationMinutes,
      )
      rescheduleToday()
    }
  }

  fun setPreReminder15mEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setPreReminder15mEnabled(enabled)
      rescheduleToday()
    }
  }

  fun setPreReminderMinutes(minutes: Int) {
    viewModelScope.launch {
      settingsRepository.setPreReminderMinutes(minutes)
      rescheduleToday()
    }
  }

  fun setPreReminderVolumePercent(percent: Int) {
    viewModelScope.launch {
      settingsRepository.setPreReminderVolumePercent(percent)
      rescheduleToday()
    }
  }

  fun setUseFajrTathweebPreAlert(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setUseFajrTathweebPreAlert(enabled)
      rescheduleToday()
    }
  }

  fun setIqamah15mEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setIqamah15mEnabled(enabled)
      rescheduleToday()
    }
  }

  fun setSmartwatchMirrorEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setSmartwatchMirrorEnabled(enabled)
      rescheduleToday()
    }
  }

  fun setSmartwatchForceAllWatches(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setSmartwatchForceAllWatches(enabled)
      rescheduleToday()
    }
  }

  fun setIqamahDelayMinutes(minutes: Int) {
    viewModelScope.launch {
      settingsRepository.setIqamahDelayMinutes(minutes)
      rescheduleToday()
    }
  }

  fun setIqamahVolumePercent(percent: Int) {
    viewModelScope.launch {
      settingsRepository.setIqamahVolumePercent(percent)
      rescheduleToday()
    }
  }

  fun toggleTodayFasting() {
    val today = uiState.value.todayFastingStatus
    val greg = today?.gregorianDate ?: run {
      val tz = TimeZone.getTimeZone(settings.value.activeCity.timeZoneId)
      val cal = Calendar.getInstance(tz)
      GregorianDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }
    val hijri = today?.hijriDate ?: HijriDateConverter.gregorianToHijri(
      greg.year,
      greg.month,
      greg.day,
      dayAdjustment = settings.value.hijriDayAdjustment,
    )
    val dateKey = today?.dateKey ?: IslamicCalendarEvents.dateKey(greg)
    val fastType = today?.primaryType ?: IslamicCalendarEvents.inspectFastingDay(greg, hijri).primaryType
    val hijriLabel = HijriDateConverter.formatHijriDate(hijri, settings.value.language, includeWeekday = false)
    toggleFastingDay(dateKey = dateKey, hijriDateLabel = hijriLabel, fastType = fastType)
  }

  fun toggleFastingDay(
    dateKey: String,
    hijriDateLabel: String,
    fastType: SunnahFastType,
  ) {
    viewModelScope.launch {
      fastingRepository.toggleFastingDay(
        dateKey = dateKey,
        hijriDateLabel = hijriDateLabel,
        fastType = fastType,
      )
    }
  }

  fun findNearbyMosques() {
    openNearbyMosquesMap()
  }

  fun openNearbyMosquesMap(
    radiusMeters: Int? = null,
    category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
  ) {
    val cur = latestSettings()
    val city = cur.activeCity
    val targetRadius = radiusMeters ?: _nearbyMosquesMap.value.radiusMeters
    val categoryChanged = _nearbyMosquesMap.value.category != category
    _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(
      isOpen = true,
      centerLatitude = city.latitude,
      centerLongitude = city.longitude,
      cityName = city.name,
      radiusMeters = targetRadius,
      category = category,
      mosques = if (categoryChanged) emptyList() else _nearbyMosquesMap.value.mosques,
      errorMessage = null,
      externalLaunchMessage = null,
    )
    fetchNearbyMosquesWithLatestSettings(
      radiusMeters = targetRadius,
      category = category,
      forceRefresh = false,
    )
  }

  fun openNearbyHalalMap(radiusMeters: Int? = null) {
    openNearbyMosquesMap(radiusMeters = radiusMeters, category = NearbyPlaceCategory.HALAL_FOOD)
  }

  fun selectNearbyPlaceCategory(category: NearbyPlaceCategory) {
    if (_nearbyMosquesMap.value.category == category && _nearbyMosquesMap.value.mosques.isNotEmpty()) return
    val radius = _nearbyMosquesMap.value.radiusMeters
    _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(
      category = category,
      mosques = emptyList(),
      errorMessage = null,
      externalLaunchMessage = null,
    )
    fetchNearbyMosquesWithLatestSettings(
      radiusMeters = radius,
      category = category,
      forceRefresh = false,
    )
  }

  fun dismissNearbyMosquesMap() {
    nearbySearchJob?.cancel()
    _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(
      isOpen = false,
      isLoading = false,
      externalLaunchMessage = null,
    )
  }

  fun selectNearbyMosquesRadius(radiusMeters: Int) {
    val category = _nearbyMosquesMap.value.category
    _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(
      radiusMeters = radiusMeters,
      errorMessage = null,
      externalLaunchMessage = null,
    )
    fetchNearbyMosquesWithLatestSettings(
      radiusMeters = radiusMeters,
      category = category,
      forceRefresh = false,
    )
  }

  fun refreshNearbyMosquesSearch() {
    val radius = _nearbyMosquesMap.value.radiusMeters
    val category = _nearbyMosquesMap.value.category
    fetchNearbyMosquesWithLatestSettings(
      radiusMeters = radius,
      category = category,
      forceRefresh = true,
    )
  }

  fun dismissNearbyMapBanner() {
    _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(
      errorMessage = null,
      externalLaunchMessage = null,
    )
  }

  fun openExternalMosqueMap() {
    val cur = latestSettings()
    val mapState = _nearbyMosquesMap.value
    val lat = if (mapState.isOpen) mapState.centerLatitude else cur.activeCity.latitude
    val lng = if (mapState.isOpen) mapState.centerLongitude else cur.activeCity.longitude
    val cityName = if (mapState.isOpen && mapState.cityName.isNotBlank()) mapState.cityName else cur.activeCity.name
    val launched = MosqueFinderHelper.openNearbyMosques(
      context = appContext,
      latitude = lat,
      longitude = lng,
      cityName = cityName,
    )
    if (!launched) {
      val unavailableMsg = FastingEventsCopy.forLanguage(cur.language).nearbyMosquesUnavailable
      if (_nearbyMosquesMap.value.isOpen) {
        _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(externalLaunchMessage = unavailableMsg)
      } else {
        _statusMessage.value = unavailableMsg
      }
    }
  }

  fun openMosqueDirections(pin: NearbyMosquePin) {
    val cur = latestSettings()
    val launched = MosqueFinderHelper.openMosqueDirections(
      context = appContext,
      latitude = pin.latitude,
      longitude = pin.longitude,
      mosqueName = pin.name,
    )
    if (!launched) {
      val unavailableMsg = FastingEventsCopy.forLanguage(cur.language).nearbyMosquesUnavailable
      if (_nearbyMosquesMap.value.isOpen) {
        _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(externalLaunchMessage = unavailableMsg)
      } else {
        _statusMessage.value = unavailableMsg
      }
    }
  }

  fun saveDiscoveredMosque(pin: NearbyMosquePin) {
    viewModelScope.launch {
      val existing = uiState.value.savedMosques.firstOrNull { it.name.equals(pin.name, ignoreCase = true) }
      if (existing != null) {
        islamicToolsRepository.deleteMosque(existing.id)
      } else {
        val neighborhood = pin.address.ifBlank { latestSettings().activeCity.name }
        islamicToolsRepository.saveMosque(
          SavedMosqueEntity(
            name = pin.name,
            neighborhood = neighborhood,
            isPrimary = uiState.value.savedMosques.isEmpty(),
            latitude = pin.latitude,
            longitude = pin.longitude,
          )
        )
      }
    }
  }

  private fun fetchNearbyMosquesWithLatestSettings(
    radiusMeters: Int,
    category: NearbyPlaceCategory = _nearbyMosquesMap.value.category,
    forceRefresh: Boolean,
  ) {
    nearbySearchJob?.cancel()
    nearbySearchJob = viewModelScope.launch {
      val cur = runCatching { settingsRepository.settingsFlow.first() }.getOrDefault(latestSettings())
      val city = cur.activeCity
      performNearbyMosquesSearch(
        latitude = city.latitude,
        longitude = city.longitude,
        cityName = city.name,
        radiusMeters = radiusMeters,
        category = category,
        language = cur.language,
        forceRefresh = forceRefresh,
      )
    }
  }

  private fun fetchNearbyMosques(
    latitude: Double,
    longitude: Double,
    cityName: String,
    radiusMeters: Int,
    category: NearbyPlaceCategory = _nearbyMosquesMap.value.category,
    language: AppLanguage,
    forceRefresh: Boolean,
  ) {
    nearbySearchJob?.cancel()
    nearbySearchJob = viewModelScope.launch {
      performNearbyMosquesSearch(
        latitude = latitude,
        longitude = longitude,
        cityName = cityName,
        radiusMeters = radiusMeters,
        category = category,
        language = language,
        forceRefresh = forceRefresh,
      )
    }
  }

  private suspend fun performNearbyMosquesSearch(
    latitude: Double,
    longitude: Double,
    cityName: String,
    radiusMeters: Int,
    category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
    language: AppLanguage,
    forceRefresh: Boolean,
  ) {
    val prev = _nearbyMosquesMap.value
    val movedFar = GeoMath.distanceMetersBetween(
      prev.centerLatitude,
      prev.centerLongitude,
      latitude,
      longitude,
    ) > 2_000.0
    _nearbyMosquesMap.value = prev.copy(
      isLoading = true,
      centerLatitude = latitude,
      centerLongitude = longitude,
      cityName = cityName,
      radiusMeters = radiusMeters,
      category = category,
      mosques = if (movedFar || prev.category != category) emptyList() else prev.mosques,
      errorMessage = null,
    )
    val preferArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val result = nearbyMosqueRepository.searchNearbyMosques(
      latitude = latitude,
      longitude = longitude,
      radiusMeters = radiusMeters,
      preferArabicNames = preferArabic,
      forceRefresh = forceRefresh,
      category = category,
    )
    _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(
      isLoading = false,
      centerLatitude = result.centerLatitude,
      centerLongitude = result.centerLongitude,
      cityName = cityName,
      radiusMeters = result.radiusMeters,
      category = category,
      mosques = if (result.mosques.isNotEmpty() || result.isFromNetwork) result.mosques else _nearbyMosquesMap.value.mosques,
      isFromNetwork = result.isFromNetwork,
      errorMessage = if (!result.isFromNetwork && result.errorMessage != null) {
        localizedNearbySearchError(language)
      } else {
        null
      },
    )
  }

  fun setTasbeehAudioFeedbackEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setTasbeehAudioFeedbackEnabled(enabled)
    }
  }

  fun setTasbeehHapticFeedbackEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setTasbeehHapticFeedbackEnabled(enabled)
    }
  }

  fun setTasbeehHapticIntensity(intensity: String) {
    viewModelScope.launch {
      settingsRepository.setTasbeehHapticIntensity(intensity)
    }
  }

  fun setMorningAthkarReminder(enabled: Boolean, hour: Int, minute: Int) {
    viewModelScope.launch {
      settingsRepository.setMorningAthkarSettings(enabled, hour, minute)
      rescheduleToday()
    }
  }

  fun setEveningAthkarReminder(enabled: Boolean, hour: Int, minute: Int) {
    viewModelScope.launch {
      settingsRepository.setEveningAthkarSettings(enabled, hour, minute)
      rescheduleToday()
    }
  }

  fun updateReminderConfig(config: PrayerReminderConfig) {
    viewModelScope.launch {
      settingsRepository.updatePrayerReminder(config)
      rescheduleToday()
    }
  }

  fun testPrayerNotification(config: PrayerReminderConfig) {
    viewModelScope.launch {
      settingsRepository.updatePrayerReminder(config)
      val cur = settings.value
      val entry = uiState.value.schedule?.entries?.firstOrNull { it.prayer == config.prayerName }
      val formattedTime = entry?.formattedTime ?: "--:--"
      PrayerNotificationService.triggerImmediateTestAlert(
        context = appContext,
        prayer = config.prayerName,
        formattedTime = formattedTime,
        cityName = cur.activeCity.name,
        config = config,
        stage = com.taha.azanquran.notifications.PrayerAlertStage.AT_PRAYER,
      )
      rescheduleToday()
      val strings = stringsFor(cur.language)
      _statusMessage.value = "${strings.prayerLabel(config.prayerName)} • ${strings.soundLabel(config.sound)}"
    }
  }

  fun testPrePrayerNotification(config: PrayerReminderConfig) {
    viewModelScope.launch {
      val cur = settings.value
      val entry = uiState.value.schedule?.entries?.firstOrNull { it.prayer == config.prayerName }
      val formattedTime = entry?.formattedTime ?: "--:--"
      val preMins = if (config.preAzanMinutes != 15) config.preAzanMinutes else cur.preReminderMinutes
      PrayerNotificationService.triggerImmediateTestAlert(
        context = appContext,
        prayer = config.prayerName,
        formattedTime = formattedTime,
        cityName = cur.activeCity.name,
        config = config,
        stage = PrayerAlertStage.PRE_15_MIN,
        stageMinutes = preMins,
        preReminderVolumePercent = cur.preReminderVolumePercent,
        iqamahVolumePercent = cur.iqamahVolumePercent,
        useFajrTathweebPreAlert = cur.useFajrTathweebPreAlert,
      )
      val strings = stringsFor(cur.language)
      _statusMessage.value = strings.preReminderTitle(config.prayerName)
    }
  }

  fun testIqamahNotification(config: PrayerReminderConfig) {
    viewModelScope.launch {
      val cur = settings.value
      val entry = uiState.value.schedule?.entries?.firstOrNull { it.prayer == config.prayerName }
      val formattedTime = entry?.formattedTime ?: "--:--"
      val iqamahMins = if (config.iqamaDelayMinutes != 15) config.iqamaDelayMinutes else cur.iqamahDelayMinutes
      PrayerNotificationService.triggerImmediateTestAlert(
        context = appContext,
        prayer = config.prayerName,
        formattedTime = formattedTime,
        cityName = cur.activeCity.name,
        config = config,
        stage = PrayerAlertStage.IQAMAH_15_MIN,
        stageMinutes = iqamahMins,
        preReminderVolumePercent = cur.preReminderVolumePercent,
        iqamahVolumePercent = cur.iqamahVolumePercent,
        useFajrTathweebPreAlert = cur.useFajrTathweebPreAlert,
      )
      val strings = stringsFor(cur.language)
      _statusMessage.value = strings.iqamahTitle(config.prayerName)
    }
  }

  fun applySoundToAllPrayers(sound: com.taha.azanquran.domain.model.AdhanSound, confirmationMessage: String) {
    viewModelScope.launch {
      val currentConfigs = settings.value.reminderConfigs
      PrayerName.entries.forEach { prayer ->
        val existing = currentConfigs[prayer] ?: PrayerReminderConfig(prayer)
        settingsRepository.updatePrayerReminder(existing.copy(sound = sound))
      }
      rescheduleToday()
      _statusMessage.value = confirmationMessage
    }
  }

  fun selectTravelerCity(city: TravelerCity) {
    viewModelScope.launch {
      settingsRepository.selectCity(city, fromGps = false)
      rescheduleToday()
      _statusMessage.value = "${city.name}, ${city.country}"
    }
  }

  fun cacheCity30Days(city: TravelerCity) {
    viewModelScope.launch {
      val cur = settings.value
      offlineRepository.cacheThirtyDaySchedule(
        city = city,
        method = cur.calculationMethod,
        asrJuristic = cur.asrJuristic,
        use24Hour = cur.use24Hour,
      )
      _statusMessage.value = "${city.name} (30d offline)"
    }
  }

  fun removeCachedCity(cityId: String) {
    viewModelScope.launch { offlineRepository.removeSavedCity(cityId) }
  }

  fun refreshGpsLocation() {
    if (_isFetchingGps.value) return
    viewModelScope.launch {
      _isFetchingGps.value = true
      try {
        when (val result = locationService.fetchCurrentCoordinates()) {
          is LocationFetchResult.Success -> {
            val prevSettings = latestSettings()
            val coords = result.coordinates
            val fallbackName = OfflineCities.nearestCity(coords.latitude, coords.longitude)
            val cityName = if (coords.cityName == "Current Location" || coords.cityName.isBlank()) {
              fallbackName.name
            } else {
              coords.cityName
            }
            val country = coords.country.ifBlank { fallbackName.country }
            _gpsAccuracyMeters.value = coords.accuracyMeters
            _isHighAccuracyGps.value = coords.isHighAccuracy
            settingsRepository.updateGpsCoordinates(coords.latitude, coords.longitude, cityName, country)
            // Automatically switch to the country's official calculation method when crossing borders
            // (e.g., default Egypt -> Saudi Arabia automatically selects Umm al-Qura).
            if (!prevSettings.activeCity.country.equals(country, ignoreCase = true)) {
              val recommended = CalculationMethod.recommendedForCountry(country)
              settingsRepository.setCalculationMethod(recommended)
            }
            rescheduleToday()
            val latLngText = String.format(Locale.US, "%.4f, %.4f", coords.latitude, coords.longitude)
            _statusMessage.value = "$cityName, $country ($latLngText)"
            if (_nearbyMosquesMap.value.isOpen) {
              fetchNearbyMosques(
                latitude = coords.latitude,
                longitude = coords.longitude,
                cityName = cityName,
                radiusMeters = _nearbyMosquesMap.value.radiusMeters,
                language = latestSettings().language,
                forceRefresh = false,
              )
            }
          }
          LocationFetchResult.PermissionDenied -> {
            val cur = latestSettings()
            val tzFallback = applyTimeZoneFallbackIfUntouchedDefault(cur)
            val effectiveCity = tzFallback ?: cur.activeCity
            val msg = if (cur.language == AppLanguage.AR || cur.language == AppLanguage.UR) {
              "مطلوب إذن الموقع لتحديث GPS؛ يتم استخدام ${effectiveCity.name}"
            } else {
              "Location permission required; using ${effectiveCity.name}"
            }
            _statusMessage.value = msg
            if (_nearbyMosquesMap.value.isOpen) {
              _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(externalLaunchMessage = msg)
            }
          }
          LocationFetchResult.LocationDisabled -> {
            val cur = latestSettings()
            val tzFallback = applyTimeZoneFallbackIfUntouchedDefault(cur)
            val msg = if (cur.language == AppLanguage.AR || cur.language == AppLanguage.UR) {
              if (tzFallback != null) {
                "تم الضبط حسب المنطقة الزمنية (${tzFallback.name})؛ فعّل GPS لتحديد موقعك الدقيق"
              } else {
                "يرجى تفعيل خدمة الموقع (GPS) على الجهاز لتحديد الموقع والمساجد القريبة بدقة"
              }
            } else {
              if (tzFallback != null) {
                "Set to ${tzFallback.name} from time zone; turn on GPS for exact location"
              } else {
                "Turn on device location for GPS prayer times"
              }
            }
            _statusMessage.value = msg
            if (_nearbyMosquesMap.value.isOpen) {
              _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(externalLaunchMessage = msg)
            }
          }
          is LocationFetchResult.Unavailable -> {
            val cur = latestSettings()
            val tzFallback = applyTimeZoneFallbackIfUntouchedDefault(cur)
            val effectiveCity = tzFallback ?: cur.activeCity
            val msg = if (cur.language == AppLanguage.AR || cur.language == AppLanguage.UR) {
              "تعذر التقاط إشارة GPS حالياً؛ يتم استخدام ${effectiveCity.name}"
            } else {
              "GPS unavailable; using ${effectiveCity.name}"
            }
            _statusMessage.value = msg
            if (_nearbyMosquesMap.value.isOpen) {
              _nearbyMosquesMap.value = _nearbyMosquesMap.value.copy(externalLaunchMessage = msg)
            }
          }
        }
      } finally {
        _isFetchingGps.value = false
      }
    }
  }

  private suspend fun applyTimeZoneFallbackIfUntouchedDefault(cur: UserAppSettings): TravelerCity? {
    if (cur.activeCity.id != "port_said" || !cur.useGpsLocation) return null
    val tzId = java.util.TimeZone.getDefault().id
    if (tzId == "Africa/Cairo") return null
    val tzCity = OfflineCities.nearestCityForTimeZone(tzId) ?: return null
    if (tzCity.id == "port_said") return null
    settingsRepository.selectCity(tzCity, fromGps = true)
    settingsRepository.setCalculationMethod(CalculationMethod.recommendedForCountry(tzCity.country))
    rescheduleToday()
    return tzCity
  }

  fun generateMonthlySchedulePdf() {
    viewModelScope.launch(Dispatchers.IO) {
      val cur = latestSettings()
      val strings = stringsFor(cur.language)
      val generated = com.taha.azanquran.notifications.MonthlyScheduleShareHelper
        .generateCurrentMonthSchedulePdf(
          context = appContext,
          settings = cur,
          strings = strings,
        )
      if (generated != null) {
        _pendingSchedulePdfShare.value = generated
        _statusMessage.value = if (cur.language == AppLanguage.AR || cur.language == AppLanguage.UR) {
          "تم إنشاء جدول مواقيت الشهر بصيغة PDF بنجاح"
        } else {
          "Monthly prayer schedule PDF generated"
        }
      } else {
        _statusMessage.value = if (cur.language == AppLanguage.AR || cur.language == AppLanguage.UR) {
          "تعذر إنشاء ملف PDF لجدول المواقيت"
        } else {
          "Failed to generate monthly schedule PDF"
        }
      }
    }
  }

  fun consumePendingSchedulePdfShare() {
    _pendingSchedulePdfShare.value = null
  }

  fun syncCurrentPrayerToWearOs() {
    viewModelScope.launch(Dispatchers.IO) {
      val state = uiState.value
      val next = state.nextPrayer ?: return@launch
      val cur = latestSettings()
      val strings = stringsFor(cur.language)
      val isAr = cur.language == AppLanguage.AR || cur.language == AppLanguage.UR
      val prayerName = strings.prayerLabel(next.prayer)
      val remaining = com.taha.azanquran.wear.WearOsSyncManager.formatRemainingDuration(
        targetEpochMillis = next.epochMillis,
        isArabic = isAr,
      )
      val syncResult = com.taha.azanquran.wear.SmartwatchBridgeManager.syncAllConnectedSmartwatches(
        context = appContext,
        settings = cur,
        pushWatchCard = true,
      )
      _statusMessage.value = when (syncResult) {
        is com.taha.azanquran.wear.UniversalWatchSyncResult.NotificationPermissionMissing -> {
          if (isAr) "يرجى السماح بالإشعارات لتصل المواقيت إلى ساعتك الذكية"
          else "Allow notifications so your smartwatch can receive prayer sync"
        }
        is com.taha.azanquran.wear.UniversalWatchSyncResult.SyncedAll -> {
          val watchLabel = syncResult.environment.primarySummaryLabel(cur.language)
          when {
            syncResult.wearStatus is com.taha.azanquran.wear.WearOsSyncStatus.SyncedToWatch -> {
              if (isAr) "تمت مزامنة مواقيت اليوم وصلاة $prayerName ($remaining) مع $watchLabel"
              else "Synced today's schedule & $prayerName ($remaining) to $watchLabel"
            }
            syncResult.notificationBridged -> {
              if (isAr) "تم إرسال بطاقة المواقيت لصلاة $prayerName ($remaining) إلى ساعتك ($watchLabel)"
              else "Sent prayer schedule card for $prayerName ($remaining) to your smartwatch ($watchLabel)"
            }
            else -> {
              if (isAr) "تم تجهيز مواقيت الصلاة للمزامنة مع ساعتك فور الاتصال"
              else "Prayer schedule queued for automatic smartwatch sync"
            }
          }
        }
      }
    }
  }

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  private suspend fun rescheduleToday() {
    // scheduleFromStoredSettings also triggers full Wear OS daily schedule sync.
    PrayerNotificationService.scheduleFromStoredSettings(appContext)
    NoorAzanWidgetProvider.requestUpdate(appContext)
  }
}
