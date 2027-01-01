package com.taha.azanquran

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.firebase.analytics.analytics
import com.taha.azanquran.ai.configureAppCheck
import com.taha.azanquran.audio.QuranAudioPlayer
import com.taha.azanquran.audio.QuranOfflineAudioManager
import com.taha.azanquran.data.local.DailyDhikrRepository
import com.taha.azanquran.data.local.LocalWorshipRepository
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.OfflineScheduleRepository
import com.taha.azanquran.data.local.QuranRepository
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.TelemetryConsentPrefs
import com.taha.azanquran.data.local.UserProfileEntity
import com.taha.azanquran.diagnostics.AppCrashReporter
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.ui.components.AsmaUlHusnaBottomSheet
import com.taha.azanquran.ui.components.GreetingCardStudioBottomSheet
import com.taha.azanquran.ui.components.HajjUmrahGuideBottomSheet
import com.taha.azanquran.ui.components.MosqueDirectoryBottomSheet
import com.taha.azanquran.ui.components.PrayerVoicesStudioSheet
import com.taha.azanquran.ui.components.RamadanImsakiyahBottomSheet
import com.taha.azanquran.ui.components.ZakatCalculatorBottomSheet
import com.taha.azanquran.ui.screens.redesign.RedesignToolDestination
import com.taha.azanquran.widget.NoorAzanWidgetProvider
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.location.LocationService
import com.taha.azanquran.location.TravelLocationAutoUpdater
import com.taha.azanquran.navigation.DeepLinkRouter
import com.taha.azanquran.navigation.DeepLinkTarget
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.MissedPrayerCatchUpHelper
import com.taha.azanquran.notifications.MissedPrayerCatchUpWorker
import com.taha.azanquran.notifications.PrayerNotificationService
import com.taha.azanquran.ui.components.AboutAndPrivacyBottomSheet
import com.taha.azanquran.ui.components.HadithLibrarySheet
import com.taha.azanquran.ui.components.LanguageSelectorDialog
import com.taha.azanquran.ui.components.NearbyMosquesMapBottomSheet
import com.taha.azanquran.ui.components.OfflineStatusIndicator
import com.taha.azanquran.ui.components.OnboardingWizard
import com.taha.azanquran.ui.components.PermissionRationaleDialog
import com.taha.azanquran.ui.components.PermissionRationaleType
import com.taha.azanquran.ui.components.PersonalDuaSheet
import com.taha.azanquran.ui.components.QadaTrackerBottomSheet
import com.taha.azanquran.ui.components.QuranRadioSheet
import com.taha.azanquran.ui.components.FloatingNavItemData
import com.taha.azanquran.ui.components.TahaFloatingGlassNavBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.WuduPrayerGuideSheet
import com.taha.azanquran.ui.components.rememberIsDeviceOffline
import com.taha.azanquran.ui.screens.DailyDhikrScreen
import com.taha.azanquran.ui.screens.IslamicToolsHubScreen
import com.taha.azanquran.ui.screens.MonthlyPrayerCalendarScreen
import com.taha.azanquran.ui.screens.MuezzinSoundPacksScreen
import com.taha.azanquran.ui.screens.OfflineTravelerScreen
import com.taha.azanquran.ui.screens.OptimizationGuideScreen
import com.taha.azanquran.ui.screens.PrayersDashboardScreen
import com.taha.azanquran.ui.screens.QiblaCompassScreen
import com.taha.azanquran.ui.screens.QuranScreen
import com.taha.azanquran.ui.screens.SettingsScreen
import com.taha.azanquran.ui.screens.WorshipProfileScreen
import com.taha.azanquran.ui.screens.redesign.RedesignAthkarRoute
import com.taha.azanquran.ui.screens.redesign.RedesignHomeRoute
import com.taha.azanquran.ui.screens.redesign.RedesignPrayerTrackerScreen
import com.taha.azanquran.ui.screens.redesign.RedesignQiblaRoute
import com.taha.azanquran.ui.screens.redesign.RedesignQuranRoute
import com.taha.azanquran.ui.screens.redesign.RedesignToolsRoute
import com.taha.azanquran.ui.screens.redesign.UiModePreferences
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.theme.RedesignModalTheme
import com.taha.azanquran.ui.theme.dynamicColorFlow
import com.taha.azanquran.ui.theme.isDynamicColorEnabled
import com.taha.azanquran.ui.viewmodel.PrayerDashboardViewModel
import com.taha.azanquran.ui.viewmodel.QuranViewModel
import com.taha.azanquran.ui.viewmodel.UiState
import com.taha.azanquran.ui.viewmodel.WorshipViewModel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.taha.azanquran.update.GitHubAppUpdateController
import com.taha.azanquran.update.GitHubReleaseInfo
import com.taha.azanquran.update.PlayInAppUpdateController
import com.taha.azanquran.update.PlayUpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object Routes {
  const val PRAYERS = "prayers"
  const val QURAN = "quran"
  const val QIBLA = "qibla"
  const val TOOLS = "tools"
  const val TRAVEL = "travel"
  const val PROFILE = "profile"
  const val DHIKR = "dhikr"
  const val MONTHLY_CALENDAR = "monthly_calendar"
  const val OPTIMIZATION_GUIDE = "optimization_guide"
  const val SETTINGS = "settings"
  const val MUEZZIN_PACKS = "muezzin_packs"
}

private data class NavTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
  private var pendingNavRoute by mutableStateOf<String?>(null)
  private var pendingAthkarPeriod by mutableStateOf<String?>(null)
  private var pendingHomeSection by mutableStateOf<String?>(null)
  private var pendingQuranTarget by mutableStateOf<Pair<Int, Int?>?>(null)
  private var pendingOpenKhatmah by mutableStateOf(false)
  private var playUpdateEvent by mutableStateOf<PlayUpdateState?>(null)
  private var availableGitHubRelease by mutableStateOf<GitHubReleaseInfo?>(null)
  private var pendingUnknownSourcesRelease: GitHubReleaseInfo? = null
  private var isAppReady by mutableStateOf(false)
  private lateinit var playUpdateController: PlayInAppUpdateController
  private lateinit var gitHubUpdateController: GitHubAppUpdateController

  private val playUpdateLauncher = registerForActivityResult(
    ActivityResultContracts.StartIntentSenderForResult()
  ) { result ->
    if (result.resultCode != RESULT_OK) {
      playUpdateEvent = PlayUpdateState.Idle
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    val splashScreen = installSplashScreen()
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)

    splashScreen.setKeepOnScreenCondition { !isAppReady }
    splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
      val splashView = splashScreenViewProvider.view
      val iconView = runCatching { splashScreenViewProvider.iconView }.getOrNull()

      val fadeOut = ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f).apply {
        duration = 260L
        interpolator = DecelerateInterpolator()
      }

      val animatorSet = AnimatorSet()
      if (iconView != null) {
        val scaleX = ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.08f).apply {
          duration = 260L
          interpolator = DecelerateInterpolator()
        }
        val scaleY = ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.08f).apply {
          duration = 260L
          interpolator = DecelerateInterpolator()
        }
        animatorSet.playTogether(fadeOut, scaleX, scaleY)
      } else {
        animatorSet.play(fadeOut)
      }

      animatorSet.doOnEnd { splashScreenViewProvider.remove() }
      runCatching { animatorSet.start() }
        .onFailure { splashScreenViewProvider.remove() }
    }

    enableEdgeToEdge()
    consumeNavigationIntent(intent)

    // Cold-startup acceleration: offload notification channel creation and WorkManager registration
    // to Dispatchers.IO so the first Compose frame renders immediately.
    // Crashlytics diagnostics are ONLY initialized if the user explicitly opted in.
    val appCtx = applicationContext
    lifecycleScope.launch(Dispatchers.IO) {
      AzanNotificationHelper.ensureChannels(appCtx)
      PrayerNotificationService.ensurePeriodicRescheduler(appCtx)
      MissedPrayerCatchUpWorker.ensureScheduled(appCtx)
      if (TelemetryConsentPrefs.isCrashlyticsEnabled(appCtx)) {
        AppCrashReporter.applyConsent(true)
        AppCrashReporter.initialize(
          context = appCtx,
          languageCode = java.util.Locale.getDefault().language,
        )
      }
    }

    playUpdateController = PlayInAppUpdateController(this) { status ->
      playUpdateEvent = status
    }
    gitHubUpdateController = GitHubAppUpdateController(this)

    setContent {
      AzanAppRoot(
        pendingNavRoute = pendingNavRoute,
        pendingAthkarPeriod = pendingAthkarPeriod,
        pendingHomeSection = pendingHomeSection,
        pendingQuranTarget = pendingQuranTarget,
        pendingOpenKhatmah = pendingOpenKhatmah,
        onConsumePendingNav = { pendingNavRoute = null },
        onConsumePendingAthkarPeriod = { pendingAthkarPeriod = null },
        onConsumePendingHomeSection = { pendingHomeSection = null },
        onConsumePendingQuranTarget = { pendingQuranTarget = null },
        onConsumePendingKhatmah = { pendingOpenKhatmah = false },
        playUpdateEvent = playUpdateEvent,
        onConsumePlayUpdateEvent = { playUpdateEvent = null },
        onCheckPlayUpdate = { onResult ->
          playUpdateController.checkForPlayUpdate(onResult)
        },
        onLaunchPlayUpdateFlow = { preferImmediate ->
          playUpdateController.startPlayUpdateFlow(playUpdateLauncher, preferImmediate)
        },
        onCompletePlayUpdate = {
          playUpdateController.completeFlexibleUpdate()
        },
        availableGitHubRelease = availableGitHubRelease,
        onDismissGitHubRelease = { availableGitHubRelease = null },
        onInstallGitHubRelease = { release ->
          val started = gitHubUpdateController.downloadAndInstall(release)
          availableGitHubRelease = null
          pendingUnknownSourcesRelease = if (!started) release else null
        },
        onCheckGitHubUpdate = { force ->
          lifecycleScope.launch {
            val release = gitHubUpdateController.checkForUpdate(force = force)
            if (release != null) {
              availableGitHubRelease = release
            }
          }
        },
        onInitialReady = { isAppReady = true },
      )
    }
  }

  override fun onResume() {
    super.onResume()
    if (::playUpdateController.isInitialized) {
      playUpdateController.resumeStalledUpdateIfNeeded(playUpdateLauncher)
    }
    val pendingRelease = pendingUnknownSourcesRelease
    if (pendingRelease != null &&
      ::gitHubUpdateController.isInitialized &&
      (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || packageManager.canRequestPackageInstalls())
    ) {
      pendingUnknownSourcesRelease = null
      gitHubUpdateController.downloadAndInstall(pendingRelease)
    }
    val appCtx = applicationContext
    lifecycleScope.launch(Dispatchers.IO) {
      val updatedByTravel = runCatching {
        TravelLocationAutoUpdater.checkAndUpdateIfTraveled(appCtx)
      }.getOrDefault(false)
      if (updatedByTravel) {
        lastResumeScheduleKey = null
        return@launch
      }
      runCatching {
        val repo = SettingsRepository(appCtx)
        val settings = repo.settingsFlow.first()
        runCatching {
          val activeCity = settings.activeCity
          if (com.taha.azanquran.location.needsCityRelocalization(activeCity.name, settings.language)) {
            val resolved = kotlinx.coroutines.withTimeoutOrNull(5_000L) {
              com.taha.azanquran.location.LocationService(appCtx)
                .reverseGeocode(activeCity.latitude, activeCity.longitude)
            }
            if (resolved != null && resolved.first != "Current Location" && resolved.first != activeCity.name) {
              repo.selectCity(
                city = activeCity.copy(
                  name = resolved.first,
                  country = resolved.second.ifBlank { activeCity.country },
                ),
                fromGps = settings.useGpsLocation,
              )
              com.taha.azanquran.widget.NoorAzanWidgetProvider.requestUpdate(appCtx)
            }
          }
        }
        runCatching { MissedPrayerCatchUpHelper.checkAndNotifyIfNeeded(appCtx, settings) }
        val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
          timeZone = java.util.TimeZone.getTimeZone(settings.activeCity.timeZoneId)
        }.format(java.util.Date())
        val fingerprint = buildScheduleFingerprint(todayKey, settings)
        if (fingerprint != lastResumeScheduleKey) {
          lastResumeScheduleKey = fingerprint
          PrayerNotificationService.scheduleFromStoredSettings(appCtx)
        }
      }
    }
  }

  private fun buildScheduleFingerprint(
    todayKey: String,
    settings: com.taha.azanquran.data.local.UserAppSettings,
  ): String {
    val scheduleHash = java.util.Objects.hash(
      settings.activeCity,
      settings.calculationMethod,
      settings.asrJuristic,
      settings.highLatitudeRule,
      settings.isSummerTimeActive,
      settings.manualOffsets,
      settings.hijriDayAdjustment,
      settings.use24Hour,
      settings.language,
      settings.prayerExemptionPauseEnabled,
      settings.reminderConfigs,
      settings.preReminder15mEnabled,
      settings.preReminderMinutes,
      settings.preReminderVolumePercent,
      settings.useFajrTathweebPreAlert,
      settings.iqamah15mEnabled,
      settings.iqamahDelayMinutes,
      settings.iqamahVolumePercent,
      settings.autoSilentDuringPrayer,
      settings.silentDurationMinutes,
      settings.fullScreenAzanEnabled,
      settings.customAzanUri,
      settings.fadeInAzanEnabled,
      settings.flipToSilenceEnabled,
      settings.smartFajrChallengeEnabled,
      settings.ongoingCountdownEnabled,
      settings.morningAthkarEnabled,
      settings.morningAthkarHour,
      settings.morningAthkarMinute,
      settings.eveningAthkarEnabled,
      settings.eveningAthkarHour,
      settings.eveningAthkarMinute,
      settings.dailyInspirationEnabled,
      settings.dailyInspirationHour,
      settings.dailyInspirationMinute,
      settings.fridayKahfReminderEnabled,
      settings.tahajjudReminderEnabled,
      settings.duhaReminderEnabled,
      settings.sunnahFastingReminderEnabled,
      settings.periodicReminderEnabled,
      settings.periodicReminderMode,
      settings.periodicReminderIntervalMinutes,
      settings.periodicReminderReciter,
      settings.periodicReminderStartMinutes,
      settings.periodicReminderEndMinutes,
      settings.periodicReminderSleepDndEnabled,
      settings.periodicReminderSleepStartMinutes,
      settings.periodicReminderSleepEndMinutes,
      settings.periodicReminderVolumePercent,
      settings.smartwatchMirrorEnabled,
      settings.smartwatchForceAllWatches,
      settings.prayerTrackerReminderEnabled,
      settings.prayerTrackerReminderMinutes,
    )
    return "$todayKey|$scheduleHash"
  }

  companion object {
    @Volatile
    private var lastResumeScheduleKey: String? = null
  }

  override fun onDestroy() {
    if (::playUpdateController.isInitialized) {
      playUpdateController.unregisterListener()
    }
    if (::gitHubUpdateController.isInitialized) {
      gitHubUpdateController.cleanup()
    }
    super.onDestroy()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    consumeNavigationIntent(intent)
  }

  private fun consumeNavigationIntent(intent: Intent?) {
    when (val deepLink = DeepLinkRouter.parse(intent?.data)) {
      DeepLinkTarget.PrayerHome -> {
        pendingNavRoute = Routes.PRAYERS
        return
      }
      DeepLinkTarget.Qibla -> {
        pendingNavRoute = Routes.QIBLA
        return
      }
      is DeepLinkTarget.Athkar -> {
        pendingNavRoute = Routes.DHIKR
        pendingAthkarPeriod = deepLink.period
        return
      }
      is DeepLinkTarget.QuranSurah -> {
        pendingNavRoute = Routes.QURAN
        pendingQuranTarget = if (deepLink.surahNumber in 1..114) {
          deepLink.surahNumber to deepLink.ayahNumber
        } else {
          null
        }
        pendingOpenKhatmah = false
        return
      }
      DeepLinkTarget.Khatmah -> {
        pendingNavRoute = Routes.QURAN
        pendingOpenKhatmah = true
        pendingQuranTarget = null
        return
      }
      DeepLinkTarget.Settings -> {
        pendingNavRoute = Routes.SETTINGS
        return
      }
      null -> Unit
    }

    val dest = intent?.getStringExtra(AzanNotificationHelper.EXTRA_NAV_DESTINATION)
    when (dest) {
      AzanNotificationHelper.NAV_DESTINATION_PRAYERS -> {
        pendingNavRoute = Routes.PRAYERS
        pendingHomeSection = intent.getStringExtra(AzanNotificationHelper.EXTRA_HOME_SECTION)
      }
      AzanNotificationHelper.NAV_DESTINATION_DHIKR -> {
        pendingNavRoute = Routes.DHIKR
        pendingAthkarPeriod = intent.getStringExtra(AzanNotificationHelper.EXTRA_ATHKAR_PERIOD)
      }
      AzanNotificationHelper.NAV_DESTINATION_PROFILE -> pendingNavRoute = Routes.PROFILE
      AzanNotificationHelper.NAV_DESTINATION_OPTIMIZATION_GUIDE -> pendingNavRoute = Routes.OPTIMIZATION_GUIDE
      "qibla" -> pendingNavRoute = Routes.QIBLA
      AzanNotificationHelper.NAV_DESTINATION_QURAN -> {
        pendingNavRoute = Routes.QURAN
        val targetSurah = intent.getIntExtra(AzanNotificationHelper.EXTRA_QURAN_SURAH, 0)
        if (targetSurah in 1..114) {
          pendingQuranTarget = targetSurah to 1
        }
      }
    }
  }
}

@Composable
fun AzanAppRoot(
  pendingNavRoute: String? = null,
  pendingAthkarPeriod: String? = null,
  pendingHomeSection: String? = null,
  pendingQuranTarget: Pair<Int, Int?>? = null,
  pendingOpenKhatmah: Boolean = false,
  onConsumePendingNav: () -> Unit = {},
  onConsumePendingAthkarPeriod: () -> Unit = {},
  onConsumePendingHomeSection: () -> Unit = {},
  onConsumePendingQuranTarget: () -> Unit = {},
  onConsumePendingKhatmah: () -> Unit = {},
  playUpdateEvent: PlayUpdateState? = null,
  onConsumePlayUpdateEvent: () -> Unit = {},
  onCheckPlayUpdate: (onResult: (Boolean, Int?, Boolean) -> Unit) -> Unit = { cb -> cb(false, null, false) },
  onLaunchPlayUpdateFlow: (preferImmediate: Boolean) -> Boolean = { false },
  onCompletePlayUpdate: () -> Unit = {},
  availableGitHubRelease: GitHubReleaseInfo? = null,
  onDismissGitHubRelease: () -> Unit = {},
  onInstallGitHubRelease: (GitHubReleaseInfo) -> Unit = {},
  onCheckGitHubUpdate: (force: Boolean) -> Unit = {},
  onInitialReady: () -> Unit = {},
) {
  val prayerViewModel: PrayerDashboardViewModel = viewModel(
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY])
        val db = NoorAzanDatabase.getInstance(app)
        PrayerDashboardViewModel(
          appContext = app,
          settingsRepository = SettingsRepository(app),
          offlineRepository = OfflineScheduleRepository(db.offlineScheduleDao()),
          locationService = LocationService(app),
        )
      }
    }
  )

  val settingsLoaded by prayerViewModel.settingsLoaded.collectAsStateWithLifecycle()
  LaunchedEffect(settingsLoaded) {
    if (settingsLoaded) {
      onInitialReady()
    }
  }
  LaunchedEffect(Unit) {
    delay(650L)
    onInitialReady()
  }

  LaunchedEffect(playUpdateEvent) {
    val event = playUpdateEvent ?: return@LaunchedEffect
    prayerViewModel.reportPlayUpdateState(event)
    onConsumePlayUpdateEvent()
  }

  val appSettings by prayerViewModel.settings.collectAsStateWithLifecycle()
  LaunchedEffect(settingsLoaded, appSettings.onboardingCompleted) {
    if (settingsLoaded && appSettings.onboardingCompleted) {
      onCheckGitHubUpdate(false)
    }
  }
  val rootContext = LocalContext.current.applicationContext
  LaunchedEffect(settingsLoaded, appSettings.analyticsEnabled, appSettings.crashlyticsEnabled, appSettings.language) {
    if (settingsLoaded) {
      TelemetryConsentPrefs.setAnalyticsEnabled(rootContext, appSettings.analyticsEnabled)
      runCatching {
        com.google.firebase.Firebase.analytics.setAnalyticsCollectionEnabled(appSettings.analyticsEnabled)
      }
      TelemetryConsentPrefs.setCrashlyticsEnabled(rootContext, appSettings.crashlyticsEnabled)
      AppCrashReporter.applyConsent(appSettings.crashlyticsEnabled)
      if (appSettings.crashlyticsEnabled) {
        AppCrashReporter.initialize(rootContext, appSettings.language.code)
      }
    }
  }
  val strings = remember(appSettings.language) { stringsFor(appSettings.language) }
  val layoutDirection = if (appSettings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  var showLanguageDialog by remember { mutableStateOf(false) }

  val dynamicColorEnabled by remember(rootContext) {
    dynamicColorFlow(rootContext)
  }.collectAsStateWithLifecycle(initialValue = isDynamicColorEnabled(rootContext))

  NoorAzanTheme(
    themeMode = appSettings.themeMode,
    themePalette = appSettings.themePalette,
    dynamicColor = dynamicColorEnabled,
  ) {
    CompositionLocalProvider(
      LocalAppStrings provides strings,
      LocalLayoutDirection provides layoutDirection,
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        AzanMainScaffold(
          prayerViewModel = prayerViewModel,
          appSettings = appSettings,
          onOpenLanguageDialog = { showLanguageDialog = true },
          pendingNavRoute = pendingNavRoute,
          pendingAthkarPeriod = pendingAthkarPeriod,
          pendingHomeSection = pendingHomeSection,
          pendingQuranTarget = pendingQuranTarget,
          pendingOpenKhatmah = pendingOpenKhatmah,
          onConsumePendingNav = onConsumePendingNav,
          onConsumePendingAthkarPeriod = onConsumePendingAthkarPeriod,
          onConsumePendingHomeSection = onConsumePendingHomeSection,
          onConsumePendingQuranTarget = onConsumePendingQuranTarget,
          onConsumePendingKhatmah = onConsumePendingKhatmah,
          onCheckPlayUpdate = onCheckPlayUpdate,
          onLaunchPlayUpdateFlow = onLaunchPlayUpdateFlow,
          onCompletePlayUpdate = onCompletePlayUpdate,
          onCheckGitHubUpdate = onCheckGitHubUpdate,
        )
      }

      val isNewUiForRootDialogs by UiModePreferences.observe(rootContext).collectAsStateWithLifecycle()
      if (showLanguageDialog) {
        RedesignModalTheme(enabled = isNewUiForRootDialogs) {
          LanguageSelectorDialog(
            selectedLanguage = appSettings.language,
            onSelect = { prayerViewModel.setLanguage(it) },
            onDismiss = { showLanguageDialog = false },
          )
        }
      }

      if (settingsLoaded && appSettings.onboardingCompleted) {
        availableGitHubRelease?.let { release ->
          RedesignModalTheme(enabled = isNewUiForRootDialogs) {
            com.taha.azanquran.ui.components.WhatsNewUpdateDialog(
              release = release,
              isRtl = appSettings.language.isRtl,
              onUpdateNow = { onInstallGitHubRelease(release) },
              onDismiss = onDismissGitHubRelease,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AzanMainScaffold(
  prayerViewModel: PrayerDashboardViewModel,
  appSettings: com.taha.azanquran.data.local.UserAppSettings,
  onOpenLanguageDialog: () -> Unit,
  pendingNavRoute: String? = null,
  pendingAthkarPeriod: String? = null,
  pendingHomeSection: String? = null,
  pendingQuranTarget: Pair<Int, Int?>? = null,
  pendingOpenKhatmah: Boolean = false,
  onConsumePendingNav: () -> Unit = {},
  onConsumePendingAthkarPeriod: () -> Unit = {},
  onConsumePendingHomeSection: () -> Unit = {},
  onConsumePendingQuranTarget: () -> Unit = {},
  onConsumePendingKhatmah: () -> Unit = {},
  onCheckPlayUpdate: (onResult: (Boolean, Int?, Boolean) -> Unit) -> Unit = { cb -> cb(false, null, false) },
  onLaunchPlayUpdateFlow: (preferImmediate: Boolean) -> Boolean = { false },
  onCompletePlayUpdate: () -> Unit = {},
  onCheckGitHubUpdate: (force: Boolean) -> Unit = {},
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val settingsLoaded by prayerViewModel.settingsLoaded.collectAsStateWithLifecycle()
  val playUpdateState by prayerViewModel.playUpdateState.collectAsStateWithLifecycle()

  val triggerPlayUpdateCheck: (Boolean) -> Unit = { silent ->
    if (!silent) {
      prayerViewModel.reportPlayUpdateState(PlayUpdateState.Checking)
    }
    onCheckPlayUpdate { playAvailable, playVersionCode, playMandatory ->
      prayerViewModel.recordPlayUpdateCheck(
        available = playAvailable,
        versionCode = playVersionCode,
        isMandatory = playMandatory,
        silentIfUpToDate = silent,
      )
    }
  }

  val startPlayUpdateAction: () -> Unit = {
    val current = playUpdateState as? PlayUpdateState.UpdateAvailable
    val launchedPlay = onLaunchPlayUpdateFlow(current?.isMandatory == true)
    if (!launchedPlay) {
      PlayInAppUpdateController.openPlayStoreListing(context)
    }
  }

  LaunchedEffect(settingsLoaded) {
    if (settingsLoaded) {
      triggerPlayUpdateCheck(true)
    }
  }

  val worshipViewModel: WorshipViewModel = viewModel(
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY])
        val db = NoorAzanDatabase.getInstance(app)
        WorshipViewModel(
          repository = LocalWorshipRepository(db.worshipDao()),
          initialMethod = appSettings.calculationMethod.key,
          dailyDhikrRepository = DailyDhikrRepository(db.dailyDhikrDao()),
          settingsRepository = SettingsRepository(app),
        )
      }
    }
  )

  val quranViewModel: QuranViewModel = viewModel(
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY])
        val db = NoorAzanDatabase.getInstance(app)
        val offlineAudioManager = QuranOfflineAudioManager(app, db.quranDao())
        QuranViewModel(
          repository = QuranRepository(db.quranDao(), app, db.hifzProgressDao()),
          audioPlayer = com.taha.azanquran.audio.QuranAudioPlayerHolder.get(
            context = app,
            localFileProvider = { reciter, globalNum -> offlineAudioManager.localAyahFile(reciter, globalNum) },
          ),
          settingsRepository = SettingsRepository(app),
          offlineAudioManager = offlineAudioManager,
          appContext = app,
        )
      }
    }
  )

  val currentDateKey by worshipViewModel.currentDateKey.collectAsStateWithLifecycle()

  LaunchedEffect(appSettings.language) {
    quranViewModel.setLanguage(appSettings.language)
  }

  val reviewProfileState by worshipViewModel.profileState.collectAsStateWithLifecycle()
  val prayerStreakDays = (reviewProfileState as? UiState.Success)?.data?.streakDays ?: 0L
  val surahOrJuzMilestones by quranViewModel.surahOrJuzMilestoneCount.collectAsStateWithLifecycle()
  LaunchedEffect(prayerStreakDays, surahOrJuzMilestones, appSettings.onboardingCompleted) {
    if (!appSettings.onboardingCompleted) return@LaunchedEffect
    val activity = context as? android.app.Activity ?: return@LaunchedEffect
    val milestone = com.taha.azanquran.notifications.PlayInAppReviewManager.resolveMilestone(
      prayerStreakDays = prayerStreakDays,
      surahOrJuzCompleted = surahOrJuzMilestones > 0,
    )
    if (milestone != null) {
      com.taha.azanquran.notifications.PlayInAppReviewManager.maybeRequestReview(
        activity = activity,
        settingsRepository = SettingsRepository(context.applicationContext),
        milestone = milestone,
      )
    }
  }

  val isFullScreenMushafOpen by quranViewModel.isFullScreenMushafOpen.collectAsStateWithLifecycle()

  var hasLocationPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
          PackageManager.PERMISSION_GRANTED
    )
  }
  var hasNotificationPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        worshipViewModel.refreshCurrentDate()
        hasLocationPermission =
          ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
              PackageManager.PERMISSION_GRANTED
        hasNotificationPermission =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
              PackageManager.PERMISSION_GRANTED
          } else {
            true
          }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val locationLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
    val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    hasLocationPermission = fineGranted || coarseGranted
    if (hasLocationPermission) prayerViewModel.refreshGpsLocation()
  }

  val requestLocationPermissions: () -> Unit = remember(locationLauncher) {
    {
      locationLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
        )
      )
    }
  }

  val notificationLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasNotificationPermission = granted
    if (granted) {
      lifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
        runCatching {
          PrayerNotificationService.scheduleFromStoredSettings(context.applicationContext)
        }
      }
    }
  }

  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
      val prefs = context.applicationContext.getSharedPreferences(
        "taha_startup_permission_prefs",
        android.content.Context.MODE_PRIVATE,
      )
      if (!prefs.getBoolean("post_notifications_auto_requested", false)) {
        prefs.edit().putBoolean("post_notifications_auto_requested", true).apply()
        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  LaunchedEffect(hasLocationPermission) {
    if (hasLocationPermission) {
      prayerViewModel.refreshGpsLocation()
    } else {
      prayerViewModel.alignUntouchedDefaultCityWithTimeZone()
    }
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(prayerViewModel) {
    prayerViewModel.statusMessageFlow.collect { msg ->
      if (msg != null) {
        snackbarHostState.showSnackbar(msg)
        prayerViewModel.clearStatusMessage()
      }
    }
  }
  LaunchedEffect(worshipViewModel) {
    worshipViewModel.actionError.collect { msg ->
      if (msg != null) {
        snackbarHostState.showSnackbar(msg)
        worshipViewModel.clearError()
      }
    }
  }

  var pendingRationale by remember { mutableStateOf<PermissionRationaleType?>(null) }

  val requestLocationWithRationale: () -> Unit = remember {
    { pendingRationale = PermissionRationaleType.LOCATION }
  }

  val requestNotificationWithRationale: () -> Unit = remember {
    {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pendingRationale = PermissionRationaleType.NOTIFICATIONS
      }
    }
  }

  var showAboutPrivacy by remember { mutableStateOf(false) }
  var showProfileQadaSheet by remember { mutableStateOf(false) }
  var showQuranRadioSheet by remember { mutableStateOf(false) }
  var showHadithLibrarySheet by remember { mutableStateOf(false) }
  var showPersonalDuaSheet by remember { mutableStateOf(false) }
  var showWuduPrayerGuideSheet by remember { mutableStateOf(false) }
  var showImsakiyahSheet by remember { mutableStateOf(false) }
  var showAsmaSheet by remember { mutableStateOf(false) }
  var showHajjUmrahSheet by remember { mutableStateOf(false) }
  var showMosqueDirectorySheet by remember { mutableStateOf(false) }
  var showVoicesStudioSheet by remember { mutableStateOf(false) }
  var showZakatSheet by remember { mutableStateOf(false) }
  var showGreetingStudioSheet by remember { mutableStateOf(false) }
  var editingPrayerAlert by remember { mutableStateOf<PrayerName?>(null) }
  var showHijriConverterSheet by remember { mutableStateOf(false) }

  val navController = rememberNavController()
  val navBackStack by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStack?.destination?.route ?: Routes.PRAYERS
  val useNewUi by UiModePreferences.observe(context).collectAsStateWithLifecycle()
  var redesignStartInTasbeeh by remember { mutableStateOf(false) }
  var showClassicSettingsInNewUi by remember { mutableStateOf(false) }
  val isRedesignActive = useNewUi && !showClassicSettingsInNewUi &&
    (currentRoute == Routes.PRAYERS || currentRoute == Routes.QURAN ||
      currentRoute == Routes.QIBLA || currentRoute == Routes.DHIKR ||
      currentRoute == Routes.TOOLS || currentRoute == Routes.SETTINGS ||
      currentRoute == Routes.PROFILE || currentRoute == Routes.MONTHLY_CALENDAR ||
      currentRoute == Routes.TRAVEL || currentRoute == Routes.OPTIMIZATION_GUIDE ||
      currentRoute == Routes.MUEZZIN_PACKS)
  val onSelectRedesignDockTab: (RedesignDockTab) -> Unit = { tab ->
    showClassicSettingsInNewUi = false
    when (tab) {
      RedesignDockTab.HOME -> navController.navigate(Routes.PRAYERS) {
        popUpTo(Routes.PRAYERS) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
      RedesignDockTab.QURAN -> navController.navigate(Routes.QURAN) {
        popUpTo(Routes.PRAYERS) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
      RedesignDockTab.QIBLA -> navController.navigate(Routes.QIBLA) {
        popUpTo(Routes.PRAYERS) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
      RedesignDockTab.ATHKAR -> {
        redesignStartInTasbeeh = false
        navController.navigate(Routes.DHIKR) {
          popUpTo(Routes.PRAYERS) { saveState = true }
          launchSingleTop = true
          restoreState = true
        }
      }
      RedesignDockTab.TOOLS -> navController.navigate(Routes.TOOLS) {
        popUpTo(Routes.PRAYERS) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }
  }

  LaunchedEffect(prayerViewModel, context) {
    prayerViewModel.pendingSchedulePdfShareFlow.collect { pdf ->
      if (pdf != null) {
        val launched = com.taha.azanquran.notifications.MonthlyScheduleShareHelper.launchPdfShareChooser(
          context = context,
          pdf = pdf,
        )
        prayerViewModel.consumePendingSchedulePdfShare()
        if (!launched) {
          val isAr = appSettings.language.isRtl
          prayerViewModel.notifyStatus(
            if (isAr) "تعذر فتح نافذة مشاركة ملف PDF" else "Unable to open PDF share sheet"
          )
        }
      }
    }
  }

  LaunchedEffect(
    pendingNavRoute,
    pendingQuranTarget,
    pendingOpenKhatmah,
    settingsLoaded,
    appSettings.onboardingCompleted,
  ) {
    if (!settingsLoaded || !appSettings.onboardingCompleted) return@LaunchedEffect
    if (pendingOpenKhatmah) {
      quranViewModel.continueKhatmahWird()
      onConsumePendingKhatmah()
    } else if (pendingQuranTarget != null) {
      val (surahNum, ayahNum) = pendingQuranTarget
      if (surahNum in 1..114) {
        if (useNewUi) {
          quranViewModel.openFullScreenMushafForSurah(surahNum, ayahNum ?: 1)
        } else {
          quranViewModel.openSurah(surahNum, ayahNum)
        }
      }
      onConsumePendingQuranTarget()
    }
    val targetRoute = pendingNavRoute ?: return@LaunchedEffect
    if (targetRoute == Routes.PRAYERS || targetRoute == Routes.QURAN || targetRoute == Routes.QIBLA ||
      targetRoute == Routes.DHIKR || targetRoute == Routes.TOOLS || targetRoute == Routes.PROFILE
    ) {
      navController.navigate(targetRoute) {
        popUpTo(Routes.PRAYERS) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    } else {
      navController.navigate(targetRoute) {
        launchSingleTop = true
      }
    }
    onConsumePendingNav()
  }

  val floatingBottomTabs = remember(strings) {
    listOf(
      FloatingNavItemData(Routes.PRAYERS, strings.navPrayers, Icons.Filled.Mosque, Icons.Outlined.Mosque),
      FloatingNavItemData(Routes.QURAN, strings.navQuran, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
      FloatingNavItemData(Routes.QIBLA, strings.navQibla, Icons.Filled.Explore, Icons.Outlined.Explore),
      FloatingNavItemData(Routes.TOOLS, strings.navTools, Icons.Filled.GridView, Icons.Outlined.GridView),
      FloatingNavItemData(Routes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person),
    )
  }

  val railTabs = remember(strings) {
    listOf(
      NavTab(Routes.PRAYERS, strings.navPrayers, Icons.Filled.Mosque, Icons.Outlined.Mosque),
      NavTab(Routes.QURAN, strings.navQuran, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
      NavTab(Routes.QIBLA, strings.navQibla, Icons.Filled.Explore, Icons.Outlined.Explore),
      NavTab(Routes.TOOLS, strings.navTools, Icons.Filled.GridView, Icons.Outlined.GridView),
      NavTab(Routes.MONTHLY_CALENDAR, strings.monthlyCalendarChip, Icons.Filled.DateRange, Icons.Outlined.DateRange),
      NavTab(Routes.TRAVEL, strings.navTravel, Icons.Filled.FlightTakeoff, Icons.Outlined.FlightTakeoff),
      NavTab(Routes.DHIKR, strings.navDhikr, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
      NavTab(Routes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person),
    )
  }

  val isFullScreenMushaf = currentRoute == Routes.QURAN && isFullScreenMushafOpen

  fun navigateTab(route: String) {
    navController.navigate(route) {
      popUpTo(Routes.PRAYERS) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val onSelectBottomTab = remember(navController) {
    { route: String -> navigateTab(route) }
  }

  if (settingsLoaded && !appSettings.onboardingCompleted) {
    val isFetchingGps by prayerViewModel.isFetchingGpsFlow.collectAsStateWithLifecycle()
    OnboardingWizard(
      settings = appSettings,
      isFetchingGps = isFetchingGps,
      onSelectLanguage = { prayerViewModel.setLanguage(it) },
      onSelectTheme = { prayerViewModel.setThemeMode(it) },
      onRequestGpsWithRationale = {
        if (hasLocationPermission) {
          prayerViewModel.refreshGpsLocation()
        } else {
          requestLocationWithRationale()
        }
      },
      onSelectCityWithAutoMethod = { prayerViewModel.selectCityWithRecommendedMethod(it) },
      onSelectCalculationMethod = { prayerViewModel.setCalculationMethod(it) },
      onRequestNotificationsWithRationale = requestNotificationWithRationale,
      onCompleteOnboarding = { prayerViewModel.setOnboardingCompleted(true) },
    )
  } else {
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp
    val paletteAccents = LocalTahaPaletteColors.current

    Scaffold(
      contentWindowInsets = if (isFullScreenMushaf || isRedesignActive) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useRail && !isFullScreenMushaf && !isRedesignActive) {
          TahaFloatingGlassNavBar(
            items = floatingBottomTabs,
            currentRoute = currentRoute,
            onSelectRoute = onSelectBottomTab,
          )
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .then(if (isFullScreenMushaf || isRedesignActive) Modifier else Modifier.padding(innerPadding))
      ) {
        if (useRail && !isFullScreenMushaf && !isRedesignActive) {
          val navRailItemColors = NavigationRailItemDefaults.colors(
            selectedIconColor = paletteAccents.goldAccent,
            selectedTextColor = paletteAccents.goldAccent,
            indicatorColor = paletteAccents.goldAccent.copy(alpha = 0.18f),
            unselectedIconColor = Color(0xFFA6BFB6),
            unselectedTextColor = Color(0xFFA6BFB6),
          )
          NavigationRail(
            containerColor = paletteAccents.navBarBg,
            contentColor = Color.White,
          ) {
            Column(
              modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
              railTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTab(tab.route) },
                  colors = navRailItemColors,
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label, maxLines = 1) },
                  modifier = Modifier.testTag("nav_rail_${tab.route}"),
                )
              }
              NavigationRailItem(
                selected = currentRoute == Routes.SETTINGS,
                onClick = {
                  navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
                colors = navRailItemColors,
                icon = {
                  Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = strings.settingsTitle,
                  )
                },
                label = { Text(strings.settingsTitle, maxLines = 1) },
                modifier = Modifier.testTag("nav_rail_settings"),
              )
            }
          }
        }

        val isDeviceOffline by rememberIsDeviceOffline()
        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
          if (!isFullScreenMushaf && (!isRedesignActive || isDeviceOffline)) {
            OfflineStatusIndicator(
              isOffline = isDeviceOffline,
              label = if (appSettings.language.isRtl) "تعمل في وضع الأوفلاين" else "Working in offline mode",
            )
          }
          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            val reducedMotion = com.taha.azanquran.ui.theme.rememberReducedMotionEnabled()
            val navMs = if (reducedMotion) 0 else com.taha.azanquran.ui.theme.MotionTokens.NAV_TRANSITION_MS
            NavHost(
              navController = navController,
              startDestination = Routes.PRAYERS,
              enterTransition = {
                if (reducedMotion) {
                  androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(0))
                } else {
                  androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(
                      navMs,
                      easing = com.taha.azanquran.ui.theme.MotionTokens.decelerate,
                    ),
                  ) + androidx.compose.animation.slideInHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(
                      navMs,
                      easing = com.taha.azanquran.ui.theme.MotionTokens.emphasized,
                    ),
                    initialOffsetX = { it / 20 },
                  )
                }
              },
              exitTransition = {
                if (reducedMotion) {
                  androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(0))
                } else {
                  androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(
                      navMs,
                      easing = com.taha.azanquran.ui.theme.MotionTokens.accelerate,
                    ),
                  ) + androidx.compose.animation.slideOutHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(
                      navMs,
                      easing = com.taha.azanquran.ui.theme.MotionTokens.accelerate,
                    ),
                    targetOffsetX = { -it / 20 },
                  )
                }
              },
              popEnterTransition = {
                if (reducedMotion) {
                  androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(0))
                } else {
                  androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(
                      navMs,
                      easing = com.taha.azanquran.ui.theme.MotionTokens.decelerate,
                    ),
                  ) + androidx.compose.animation.slideInHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(
                      navMs,
                      easing = com.taha.azanquran.ui.theme.MotionTokens.emphasized,
                    ),
                    initialOffsetX = { -it / 20 },
                  )
                }
              },
              popExitTransition = {
                if (reducedMotion) {
                  androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(0))
                } else {
                  androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(
                      navMs,
                      easing = com.taha.azanquran.ui.theme.MotionTokens.accelerate,
                    ),
                  ) + androidx.compose.animation.slideOutHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(
                      navMs,
                      easing = com.taha.azanquran.ui.theme.MotionTokens.accelerate,
                    ),
                    targetOffsetX = { it / 20 },
                  )
                }
              },
            ) {
            composable(Routes.PRAYERS) {
              if (useNewUi) {
                RedesignHomeRoute(
                  prayerViewModel = prayerViewModel,
                  onSelectDockTab = onSelectRedesignDockTab,
                  onOpenSettings = {
                    showClassicSettingsInNewUi = false
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                  },
                  onOpenTools = { navigateTab(Routes.TOOLS) },
                  onOpenLocation = {
                    if (hasLocationPermission) prayerViewModel.refreshGpsLocation() else requestLocationWithRationale()
                  },
                  onOpenPrayerRow = { prayer -> editingPrayerAlert = prayer },
                  hasLocationPermission = hasLocationPermission,
                  hasNotificationPermission = hasNotificationPermission,
                  onRequestLocation = requestLocationWithRationale,
                  onRequestNotification = requestNotificationWithRationale,
                  onOpenOptimizationGuide = {
                    navController.navigate(Routes.OPTIMIZATION_GUIDE) { launchSingleTop = true }
                  },
                  onToggleMosqueQuietMode = { prayerViewModel.toggleMosqueQuietMode() },
                  onOpenHijriConverter = { showHijriConverterSheet = true },
                  onOpenImsakiyah = { showImsakiyahSheet = true },
                  onOpenMosqueDirectory = { showMosqueDirectorySheet = true },
                  onToggleTodayFasting = { prayerViewModel.toggleTodayFasting() },
                  onToggleFastingDay = { dateKey, hijriLabel, fastType ->
                    prayerViewModel.toggleFastingDay(dateKey, hijriLabel, fastType)
                  },
                  onOpenAddCustomEvent = { navigateTab(Routes.MONTHLY_CALENDAR) },
                  onDeleteCustomEvent = { prayerViewModel.deleteCustomHijriEvent(it) },
                  onToggleRamadanCheckin = { dateKey, key ->
                    prayerViewModel.toggleRamadanDailyCheckin(dateKey, key)
                  },
                  pendingHomeSection = pendingHomeSection,
                  onConsumePendingHomeSection = onConsumePendingHomeSection,
                )
              } else {
              val dashboardUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
              val profileState by worshipViewModel.profileState.collectAsStateWithLifecycle()
              val logsState by worshipViewModel.logsState.collectAsStateWithLifecycle()
              val profileDisplayName = (profileState as? UiState.Success)?.data?.displayName ?: UserProfileEntity.DEFAULT_PROFILE_NAME
              val todayLoggedPrayers = remember(logsState, currentDateKey) {
                val todayLog = (logsState as? UiState.Success)?.data?.firstOrNull { it.dateKey == currentDateKey }
                buildSet {
                  if (todayLog?.fajrDone == true) add(PrayerName.FAJR)
                  if (todayLog?.dhuhrDone == true) add(PrayerName.DHUHR)
                  if (todayLog?.asrDone == true) add(PrayerName.ASR)
                  if (todayLog?.maghribDone == true) add(PrayerName.MAGHRIB)
                  if (todayLog?.ishaDone == true) add(PrayerName.ISHA)
                }
              }
              PrayersDashboardScreen(
                uiState = dashboardUi,
                hasLocationPermission = hasLocationPermission,
                hasNotificationPermission = hasNotificationPermission,
                onRequestLocation = requestLocationWithRationale,
                onRequestNotification = requestNotificationWithRationale,
                onRefreshGps = { prayerViewModel.refreshGpsLocation() },
                onOpenQibla = { navigateTab(Routes.QIBLA) },
                onOpenOffline = { navigateTab(Routes.TRAVEL) },
                onOpenSettings = {
                  navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
                onOpenLanguage = onOpenLanguageDialog,
                onQuickToggleTheme = {
                  val next = when (appSettings.themeMode) {
                    ThemeMode.SYSTEM -> ThemeMode.DARK
                    ThemeMode.DARK -> ThemeMode.LIGHT
                    ThemeMode.LIGHT -> ThemeMode.DARK
                  }
                  prayerViewModel.setThemeMode(next)
                },
                onUpdateReminder = { prayerViewModel.updateReminderConfig(it) },
                onApplySoundToAll = { sound, msg -> prayerViewModel.applySoundToAllPrayers(sound, msg) },
                onTestPrayerAlert = { prayerViewModel.testPrayerNotification(it) },
                onTestPreReminder = { prayerViewModel.testPrePrayerNotification(it) },
                onTestIqamah = { prayerViewModel.testIqamahNotification(it) },
                onOpenMonthlyCalendar = {
                  navController.navigate(Routes.MONTHLY_CALENDAR) {
                    launchSingleTop = true
                  }
                },
                onOpenOptimizationGuide = {
                  navController.navigate(Routes.OPTIMIZATION_GUIDE) {
                    launchSingleTop = true
                  }
                },
                onOpenTasbeeh = {
                  navController.navigate(Routes.DHIKR) {
                    launchSingleTop = true
                  }
                },
                onToggleTodayFasting = { prayerViewModel.toggleTodayFasting() },
                onToggleFastingDay = { dateKey, hijriLabel, fastType ->
                  prayerViewModel.toggleFastingDay(dateKey, hijriLabel, fastType)
                },
                onFindNearbyMosques = { prayerViewModel.openNearbyMosquesMap() },
                senderName = profileDisplayName,
                onSaveMosque = { prayerViewModel.saveMosque(it) },
                onDeleteMosque = { prayerViewModel.deleteMosque(it) },
                onAddCustomEvent = { title, month, day, notes ->
                  prayerViewModel.addCustomHijriEvent(title, month, day, notes)
                },
                onDeleteCustomEvent = { prayerViewModel.deleteCustomHijriEvent(it) },
                onInitializeQadaPlan = { years, includeWitr, fasts ->
                  prayerViewModel.initializeQadaPlan(years, includeWitr, fasts)
                },
                onAdjustQadaPrayer = { prayer, delta -> prayerViewModel.adjustQadaPrayer(prayer, delta) },
                onAdjustQadaWitr = { prayerViewModel.adjustQadaWitr(it) },
                onAdjustFasts = { prayerViewModel.adjustQadaFasts(it) },
                onLogFullDayQada = { prayerViewModel.logFullDayQada() },
                onNotifyStatus = { prayerViewModel.notifyStatus(it) },
                onSelectMapRadius = { prayerViewModel.selectNearbyMosquesRadius(it) },
                onRetryMapSearch = { prayerViewModel.refreshNearbyMosquesSearch() },
                onSaveDiscoveredMosque = { prayerViewModel.saveDiscoveredMosque(it) },
                onOpenMosqueDirections = { prayerViewModel.openMosqueDirections(it) },
                onOpenExternalMosqueMap = { prayerViewModel.openExternalMosqueMap() },
                onDismissMapBanner = { prayerViewModel.dismissNearbyMapBanner() },
                onDismissNearbyMosquesMap = { prayerViewModel.dismissNearbyMosquesMap() },
                onSelectMapCategory = { prayerViewModel.selectNearbyPlaceCategory(it) },
                onFindNearbyHalal = { prayerViewModel.openNearbyHalalMap() },
                onOpenQuranRadio = { showQuranRadioSheet = true },
                onOpenHadithLibrary = { showHadithLibrarySheet = true },
                onOpenPersonalDuas = { showPersonalDuaSheet = true },
                onOpenWuduPrayerGuide = { showWuduPrayerGuideSheet = true },
                onToggleMosqueQuietMode = { prayerViewModel.toggleMosqueQuietMode() },
                onRefreshMosqueQuietStatus = { prayerViewModel.refreshMosqueQuietStatus() },
                renderNearbyMapSheetLocally = false,
                countdownTextFlow = prayerViewModel.countdownTextFlow,
                onToggleRamadanCheckin = { dateKey, key ->
                  prayerViewModel.toggleRamadanDailyCheckin(dateKey, key)
                },
                todayLoggedPrayers = todayLoggedPrayers,
                onTogglePrayerLogged = { prayer -> worshipViewModel.togglePrayer(prayer) },
              )
              }
            }
            composable(Routes.QURAN) {
              val quranUi by quranViewModel.uiState.collectAsStateWithLifecycle()
              if (useNewUi && !quranUi.isFullScreenMushafOpen) {
                RedesignQuranRoute(
                  prayerViewModel = prayerViewModel,
                  quranViewModel = quranViewModel,
                  onSelectDockTab = onSelectRedesignDockTab,
                  onOpenLocation = {
                    if (hasLocationPermission) prayerViewModel.refreshGpsLocation() else requestLocationWithRationale()
                  },
                  miniPlayerSlot = if (quranUi.playbackState.surahNumber != null) {
                    {
                      RedesignModalTheme(enabled = true) {
                        com.taha.azanquran.ui.screens.QuranAudioMiniBar(
                          playback = quranUi.playbackState,
                          onTogglePlayPause = { quranViewModel.togglePlayPause() },
                          onPrevious = { quranViewModel.playPreviousAyah() },
                          onNext = { quranViewModel.playNextAyah() },
                          onStop = { quranViewModel.stopAudio() },
                          onOpenPlayingSurah = {
                            quranUi.playbackState.surahNumber?.let { sNum ->
                              quranViewModel.openFullScreenMushafForSurah(sNum, quranUi.playbackState.currentAyahNumber)
                            }
                          },
                        )
                      }
                    }
                  } else {
                    null
                  },
                )
              } else {
              QuranScreen(
                uiState = quranUi,
                onSearchChange = { quranViewModel.updateSearchQuery(it) },
                onOpenSurah = { surahNum, ayahNum -> quranViewModel.openSurah(surahNum, ayahNum) },
                onCloseSurah = { quranViewModel.closeSurah() },
                onClearTargetAyah = { quranViewModel.clearTargetAyah() },
                onSelectReciter = { quranViewModel.selectReciter(it) },
                onToggleBookmark = { quranViewModel.toggleBookmark(it) },
                onAdjustFontSize = { quranViewModel.adjustArabicFontSize(it) },
                onPlaySurahFromStart = { quranViewModel.playSurahFromStart() },
                onPlayAyahAt = { quranViewModel.playAyahAt(it) },
                onTogglePlayPause = { quranViewModel.togglePlayPause() },
                onPlayNextAyah = { quranViewModel.playNextAyah() },
                onPlayPreviousAyah = { quranViewModel.playPreviousAyah() },
                onStopAudio = { quranViewModel.stopAudio() },
                onClearAudioError = { quranViewModel.clearAudioError() },
                onOpenJuz = { quranViewModel.openJuz(it) },
                onSelectDirectoryTab = { quranViewModel.setDirectoryTab(it) },
                onSetMushafMode = { quranViewModel.setMushafMode(it) },
                onToggleMushafPaperTheme = { quranViewModel.toggleMushafPaperTheme() },
                onPreviousSurah = { quranViewModel.openPreviousSurah() },
                onNextSurah = { quranViewModel.openNextSurah() },
                onOpenFullScreenMushaf = { quranViewModel.openFullScreenMushaf(it) },
                onCloseFullScreenMushaf = { quranViewModel.closeFullScreenMushaf() },
                onJumpToMushafPage = { quranViewModel.jumpToMushafPage(it) },
                onOpenFullScreenSurah = { quranViewModel.openFullScreenMushafForSurah(it) },
                onOpenFullScreenJuz = { quranViewModel.openFullScreenMushafForJuz(it) },
                onToggleBookmarkForPage = { quranViewModel.toggleBookmarkForPage(it) },
                onPlayMushafPage = { quranViewModel.playMushafPage(it) },
                onSelectMushafReadingTheme = { quranViewModel.setMushafReadingTheme(it) },
                onToggleBookmarkForAyah = { surahMeta, ayah, pageNum ->
                  quranViewModel.toggleBookmarkForAyah(surahMeta, ayah, pageNum)
                },
                onWordSearchQueryChange = { quranViewModel.updateIndexSearchQuery(it) },
                onDownloadSurahAudio = { quranViewModel.downloadSurahAudioOffline(it) },
                onDeleteSurahAudio = { quranViewModel.deleteSurahAudioOffline(it) },
                onCancelAudioDownload = { quranViewModel.cancelAudioDownload() },
                onPlaySurahFromNumber = { quranViewModel.playSurahFromAyah(it) },
                onPlayMushafAyah = { surahMeta, ayahNumber ->
                  quranViewModel.playSurahFromAyah(surahMeta.number, surahMeta, ayahNumber)
                },
                language = appSettings.language,
                onSelectSearchSurahFilter = { quranViewModel.setIndexSearchSurahFilter(it) },
                onSelectSearchJuzFilter = { quranViewModel.setIndexSearchJuzFilter(it) },
                onClearSearchFilters = { quranViewModel.clearIndexSearchFilters() },
                onOpenMushafAtAyah = { s, a, p -> quranViewModel.openMushafAtAyah(s, a, p) },
                onSelectKhatmahDailyGoal = { quranViewModel.setKhatmahDailyGoal(it) },
                onContinueKhatmahWird = { quranViewModel.continueKhatmahWird() },
                onLogKhatmahPageRead = { quranViewModel.logKhatmahWirdIncrement(1) },
                onStartNewKhatmah = { quranViewModel.completeKhatmahCycle() },
                onToggleTajweed = { quranViewModel.setTajweedHighlightEnabled(it) },
                onSelectTranslationEdition = { quranViewModel.setQuranTranslationEdition(it) },
                onDownloadSurahTranslation = { quranViewModel.downloadSurahTranslation(it) },
                onSetPlaybackSpeed = { quranViewModel.setPlaybackSpeed(it) },
                onSetRepeatPerAyah = { quranViewModel.setRepeatPerAyah(it) },
                onSetAyahLoopRange = { startAyah, endAyah -> quranViewModel.setAyahLoopRange(startAyah, endAyah) },
                onSetSleepTimer = { quranViewModel.setSleepTimer(it) },
                onDeleteBookmark = { quranViewModel.removeBookmark(it) },
                onSaveSearchQuery = { quranViewModel.saveSearchHistoryQuery(it) },
                onDeleteSearchQuery = { quranViewModel.deleteSearchHistoryQuery(it) },
                onDownloadReciterPack = { quranViewModel.downloadReciterPack(it) },
                onSetHifzModeEnabled = { quranViewModel.setHifzModeEnabled(it) },
                onSetHifzMaskMode = { quranViewModel.setHifzMaskMode(it) },
                onSaveHifzRange = { sNum, ar, en, startA, endA ->
                  quranViewModel.saveHifzRange(sNum, ar, en, startA, endA)
                },
                onRecordHifzReview = { id, good -> quranViewModel.recordHifzReview(id, good) },
                onDeleteHifzEntry = { quranViewModel.deleteHifzEntry(it) },
                onOpenHifzReviewEntry = { quranViewModel.openHifzReviewEntry(it) },
              )
              }
            }
            composable(Routes.QIBLA) {
              if (useNewUi) {
                RedesignQiblaRoute(
                  prayerViewModel = prayerViewModel,
                  onSelectDockTab = onSelectRedesignDockTab,
                  hasLocationPermission = hasLocationPermission,
                  onRequestLocation = requestLocationWithRationale,
                )
              } else {
              val dashboardUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
              val compassReading by prayerViewModel.compassState.collectAsStateWithLifecycle()
              QiblaCompassScreen(
                uiState = dashboardUi,
                compass = compassReading,
                hasLocationPermission = hasLocationPermission,
                onRequestLocation = requestLocationWithRationale,
                onRefreshGps = { prayerViewModel.refreshGpsLocation() },
              )
              }
            }
            composable(Routes.TOOLS) {
              if (useNewUi) {
                RedesignToolsRoute(
                  prayerViewModel = prayerViewModel,
                  onSelectDockTab = onSelectRedesignDockTab,
                  onOpenLocation = { prayerViewModel.refreshGpsLocation() },
                  onToolClick = { item ->
                    when (item.destination) {
                      RedesignToolDestination.TASBEEH -> {
                        redesignStartInTasbeeh = true
                        navigateTab(Routes.DHIKR)
                      }
                      RedesignToolDestination.PERSONAL_DUAS -> showPersonalDuaSheet = true
                      RedesignToolDestination.QADA -> showProfileQadaSheet = true
                      RedesignToolDestination.IMSAKIYAH -> showImsakiyahSheet = true
                      RedesignToolDestination.PROFILE -> navigateTab(Routes.PROFILE)
                      RedesignToolDestination.QURAN_RADIO -> showQuranRadioSheet = true
                      RedesignToolDestination.ASMA -> showAsmaSheet = true
                      RedesignToolDestination.HADITH -> showHadithLibrarySheet = true
                      RedesignToolDestination.WUDU_GUIDE -> showWuduPrayerGuideSheet = true
                      RedesignToolDestination.HAJJ_UMRAH -> showHajjUmrahSheet = true
                      RedesignToolDestination.MOSQUE_FINDER -> prayerViewModel.openNearbyMosquesMap()
                      RedesignToolDestination.HALAL_FINDER -> prayerViewModel.openNearbyHalalMap()
                      RedesignToolDestination.MOSQUE_DIRECTORY -> showMosqueDirectorySheet = true
                      RedesignToolDestination.ZAKAT -> showZakatSheet = true
                      RedesignToolDestination.MONTHLY_CALENDAR -> {
                        navController.navigate(Routes.MONTHLY_CALENDAR) { launchSingleTop = true }
                      }
                      RedesignToolDestination.OFFLINE -> navigateTab(Routes.TRAVEL)
                      RedesignToolDestination.GREETING_CARDS -> showGreetingStudioSheet = true
                      RedesignToolDestination.VOICES -> showVoicesStudioSheet = true
                      RedesignToolDestination.WIDGET -> requestPinPrayerWidget(context)
                      RedesignToolDestination.OPTIMIZATION_GUIDE -> {
                        navController.navigate(Routes.OPTIMIZATION_GUIDE) { launchSingleTop = true }
                      }
                      RedesignToolDestination.METHOD -> {
                        showClassicSettingsInNewUi = false
                        navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                      }
                      RedesignToolDestination.LANGUAGE -> onOpenLanguageDialog()
                      RedesignToolDestination.THEME -> {
                        val next = when (appSettings.themeMode) {
                          ThemeMode.SYSTEM -> ThemeMode.DARK
                          ThemeMode.DARK -> ThemeMode.LIGHT
                          ThemeMode.LIGHT -> ThemeMode.DARK
                        }
                        prayerViewModel.setThemeMode(next)
                      }
                    }
                  },
                )
              } else {
              val dashboardUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
              val profileState by worshipViewModel.profileState.collectAsStateWithLifecycle()
              val profileDisplayName = (profileState as? UiState.Success)?.data?.displayName ?: UserProfileEntity.DEFAULT_PROFILE_NAME
              IslamicToolsHubScreen(
                uiState = dashboardUi,
                senderName = profileDisplayName,
                countdownTextFlow = prayerViewModel.countdownTextFlow,
                onOpenQibla = { navigateTab(Routes.QIBLA) },
                onOpenTasbeeh = {
                  navController.navigate(Routes.DHIKR) {
                    launchSingleTop = true
                  }
                },
                onOpenMonthlyCalendar = {
                  navController.navigate(Routes.MONTHLY_CALENDAR) {
                    launchSingleTop = true
                  }
                },
                onOpenOffline = { navigateTab(Routes.TRAVEL) },
                onOpenOptimizationGuide = {
                  navController.navigate(Routes.OPTIMIZATION_GUIDE) {
                    launchSingleTop = true
                  }
                },
                onOpenSettings = {
                  navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
                onOpenLanguage = onOpenLanguageDialog,
                onQuickToggleTheme = {
                  val next = when (appSettings.themeMode) {
                    ThemeMode.SYSTEM -> ThemeMode.DARK
                    ThemeMode.DARK -> ThemeMode.LIGHT
                    ThemeMode.LIGHT -> ThemeMode.DARK
                  }
                  prayerViewModel.setThemeMode(next)
                },
                onApplySoundToAll = { sound, msg -> prayerViewModel.applySoundToAllPrayers(sound, msg) },
                onFindNearbyMosques = { prayerViewModel.openNearbyMosquesMap() },
                onFindNearbyHalal = { prayerViewModel.openNearbyHalalMap() },
                onOpenQuranRadio = { showQuranRadioSheet = true },
                onOpenHadithLibrary = { showHadithLibrarySheet = true },
                onOpenPersonalDuas = { showPersonalDuaSheet = true },
                onOpenWuduPrayerGuide = { showWuduPrayerGuideSheet = true },
                onOpenQadaTracker = { showProfileQadaSheet = true },
                onSaveMosque = { prayerViewModel.saveMosque(it) },
                onDeleteMosque = { prayerViewModel.deleteMosque(it) },
                onNotifyStatus = { prayerViewModel.notifyStatus(it) },
              )
              }
            }
            composable(Routes.TRAVEL) {
              val savedCities by prayerViewModel.savedOfflineCities.collectAsStateWithLifecycle()
              OfflineTravelerScreen(
                activeCity = appSettings.activeCity,
                savedCities = savedCities,
                observeSchedules = { prayerViewModel.observeCachedSchedulesForCity(it) },
                onSelectCity = { prayerViewModel.selectTravelerCity(it) },
                onCache30Days = { prayerViewModel.cacheCity30Days(it) },
                onRemoveCachedCity = { prayerViewModel.removeCachedCity(it) },
                calculationMethod = appSettings.calculationMethod,
                asrJuristic = appSettings.asrJuristic,
              )
            }
            composable(Routes.PROFILE) {
              val profileState by worshipViewModel.profileState.collectAsStateWithLifecycle()
              val logsState by worshipViewModel.logsState.collectAsStateWithLifecycle()
              val prayerStreakSummary by worshipViewModel.prayerStreakSummary.collectAsStateWithLifecycle()
              val badges by worshipViewModel.badgesState.collectAsStateWithLifecycle()
              val tasbihCount by worshipViewModel.localTasbihSession.collectAsStateWithLifecycle()
              val dailyDhikrItems by worshipViewModel.dailyDhikrList.collectAsStateWithLifecycle()
              val dailyDhikrTotal by worshipViewModel.dailyDhikrTotal.collectAsStateWithLifecycle()
              val exemptionPauseEnabled by worshipViewModel.exemptionPauseEnabled.collectAsStateWithLifecycle()
              val qadaProgress by prayerViewModel.qadaProgressFlow.collectAsStateWithLifecycle()
              if (useNewUi) {
                val dashboardUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
                val profileName = (profileState as? UiState.Success)?.data?.displayName
                  ?: UserProfileEntity.DEFAULT_PROFILE_NAME
                val logs = (logsState as? UiState.Success)?.data.orEmpty()
                val currentPrayer = dashboardUi.schedule?.entries
                  ?.lastOrNull { it.epochMillis <= System.currentTimeMillis() }?.prayer
                val rawCity = dashboardUi.schedule?.cityName ?: appSettings.activeCity.name
                RedesignPrayerTrackerScreen(
                  cityName = if (appSettings.language.isRtl) {
                    com.taha.azanquran.ui.screens.redesign.localizeCityNameArabic(rawCity)
                  } else {
                    rawCity
                  },
                  hijriDateText = dashboardUi.schedule?.hijriDate.orEmpty(),
                  currentPrayer = currentPrayer,
                  todayDateKey = currentDateKey,
                  displayName = profileName,
                  logs = logs,
                  streakSummary = prayerStreakSummary,
                  eveningReminderEnabled = appSettings.prayerTrackerReminderEnabled,
                  eveningReminderMinutes = appSettings.prayerTrackerReminderMinutes,
                  exemptionPauseEnabled = exemptionPauseEnabled,
                  qadaRemainingCount = qadaProgress.totalPrayersRemaining,
                  language = appSettings.language,
                  use24Hour = appSettings.use24Hour,
                  onTogglePrayer = { worshipViewModel.togglePrayer(it) },
                  onToggleExemptionPause = { worshipViewModel.setExemptionPauseEnabled(it) },
                  onOpenQadaTracker = { showProfileQadaSheet = true },
                  onOpenSettings = {
                    showClassicSettingsInNewUi = false
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                  },
                  onOpenAboutAndPrivacy = { showAboutPrivacy = true },
                  onOpenLocation = {
                    if (hasLocationPermission) prayerViewModel.refreshGpsLocation() else requestLocationWithRationale()
                  },
                  onSelectDockTab = onSelectRedesignDockTab,
                  onStatusMessage = { prayerViewModel.notifyStatus(it) },
                )
              } else {
              WorshipProfileScreen(
                profileState = profileState,
                logsState = logsState,
                prayerStreakSummary = prayerStreakSummary,
                eveningReminderEnabled = appSettings.prayerTrackerReminderEnabled,
                eveningReminderMinutes = appSettings.prayerTrackerReminderMinutes,
                badges = badges,
                todayDateKey = currentDateKey,
                tasbihSessionCount = tasbihCount,
                dailyDhikrItems = dailyDhikrItems,
                dailyDhikrTotal = dailyDhikrTotal,
                onUpdateDisplayName = { worshipViewModel.updateDisplayName(it) },
                onTogglePrayer = { worshipViewModel.togglePrayer(it) },
                onIncrementTasbih = { worshipViewModel.incrementTasbih(it) },
                onResetTasbihSession = { worshipViewModel.resetLocalTasbihSession() },
                onIncrementDailyDhikr = { entry, delta -> worshipViewModel.incrementDailyDhikr(entry, delta) },
                onResetDailyDhikr = { entry -> worshipViewModel.resetDailyDhikr(entry) },
                onOpenDhikrScreen = {
                  navController.navigate(Routes.DHIKR) {
                    launchSingleTop = true
                  }
                },
                onAdjustQuran = { worshipViewModel.adjustQuranPages(it) },
                onAdjustSunnah = { worshipViewModel.adjustSunnah(it) },
                language = appSettings.language,
                exemptionPauseEnabled = exemptionPauseEnabled,
                onToggleExemptionPause = { worshipViewModel.setExemptionPauseEnabled(it) },
                qadaRemainingCount = qadaProgress.totalPrayersRemaining,
                onOpenQadaTracker = { showProfileQadaSheet = true },
                onOpenAboutAndPrivacy = { showAboutPrivacy = true },
                onOpenQuranRadio = { showQuranRadioSheet = true },
                onOpenHadithLibrary = { showHadithLibrarySheet = true },
                onOpenPersonalDuas = { showPersonalDuaSheet = true },
                onOpenWuduPrayerGuide = { showWuduPrayerGuideSheet = true },
                onOpenSettings = {
                  navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
                onStatusMessage = { prayerViewModel.notifyStatus(it) },
                onRecordQuranAyahsRead = { worshipViewModel.recordQuranReading(it) },
                onAddQadaFastDay = { prayerViewModel.adjustQadaFasts(1) },
              )
              }
            }
            composable(Routes.DHIKR) {
              if (useNewUi) {
                RedesignAthkarRoute(
                  prayerViewModel = prayerViewModel,
                  worshipViewModel = worshipViewModel,
                  initialStartInCounter = redesignStartInTasbeeh,
                  onSelectDockTab = onSelectRedesignDockTab,
                  onOpenLocation = {
                    if (hasLocationPermission) prayerViewModel.refreshGpsLocation() else requestLocationWithRationale()
                  },
                  initialAthkarPeriod = pendingAthkarPeriod,
                  onConsumeInitialAthkarPeriod = onConsumePendingAthkarPeriod,
                )
              } else {
              val dailyDhikrItems by worshipViewModel.dailyDhikrList.collectAsStateWithLifecycle()
              val dailyDhikrTotal by worshipViewModel.dailyDhikrTotal.collectAsStateWithLifecycle()
              val dailyDhikrGoal by worshipViewModel.dailyDhikrGoal.collectAsStateWithLifecycle()
              val dailyDhikrHistory by worshipViewModel.dailyDhikrHistory.collectAsStateWithLifecycle()
              DailyDhikrScreen(
                dhikrItems = dailyDhikrItems,
                todayTotal = dailyDhikrTotal,
                todayDateKey = currentDateKey,
                onIncrement = { entry, delta -> worshipViewModel.incrementDailyDhikr(entry, delta) },
                onReset = { entry -> worshipViewModel.resetDailyDhikr(entry) },
                onBack = { navController.popBackStack() },
                audioFeedbackEnabled = appSettings.tasbeehAudioFeedbackEnabled,
                onToggleAudioFeedback = { prayerViewModel.setTasbeehAudioFeedbackEnabled(it) },
                hapticFeedbackEnabled = appSettings.tasbeehHapticFeedbackEnabled,
                onToggleHapticFeedback = { prayerViewModel.setTasbeehHapticFeedbackEnabled(it) },
                hapticIntensity = appSettings.tasbeehHapticIntensity,
                onSelectHapticIntensity = { prayerViewModel.setTasbeehHapticIntensity(it) },
                language = appSettings.language,
                initialAthkarPeriod = pendingAthkarPeriod,
                onConsumeInitialAthkarPeriod = onConsumePendingAthkarPeriod,
                dailyDhikrGoal = dailyDhikrGoal,
                dhikrHistory = dailyDhikrHistory,
                onUpdateOverallGoal = { worshipViewModel.setDailyDhikrGoal(it) },
                onUpdatePhraseTarget = { entry, newTarget -> worshipViewModel.updateDailyDhikrTarget(entry, newTarget) },
                onAddCustomDhikr = { arabic, label, target -> worshipViewModel.addCustomDailyDhikr(arabic, label, target) },
              )
              }
            }
            composable(Routes.MONTHLY_CALENDAR) {
              val dashboardUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
              val logsState by worshipViewModel.logsState.collectAsStateWithLifecycle()
              val worshipLogs = remember(logsState) { (logsState as? UiState.Success)?.data.orEmpty() }
              MonthlyPrayerCalendarScreen(
                settings = appSettings,
                todayDate = dashboardUi.currentGregorianDate,
                worshipLogs = worshipLogs,
                onTogglePrayerForDate = { dateKey, prayer -> worshipViewModel.togglePrayerForDate(dateKey, prayer) },
                onMarkAllPrayersForDate = { dateKey -> worshipViewModel.markAllPrayersForDate(dateKey) },
                onBack = { navController.popBackStack() },
              )
            }
            composable(Routes.OPTIMIZATION_GUIDE) {
              OptimizationGuideScreen(
                language = appSettings.language,
                onBack = { navController.popBackStack() },
              )
            }
            composable(Routes.SETTINGS) {
              val isRedesignSettings = useNewUi && !showClassicSettingsInNewUi
              val dashboardUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
              SettingsScreen(
                settings = appSettings,
                onBack = {
                  if (showClassicSettingsInNewUi) {
                    showClassicSettingsInNewUi = false
                  } else {
                    navController.popBackStack()
                  }
                },
                onOpenLanguageDialog = onOpenLanguageDialog,
                onThemeChange = { prayerViewModel.setThemeMode(it) },
                onThemePaletteChange = { prayerViewModel.setThemePalette(it) },
                onUse24HourChange = { prayerViewModel.setUse24Hour(it) },
                onHijriDayAdjustmentChange = { prayerViewModel.setHijriDayAdjustment(it) },
                onMethodChange = { prayerViewModel.setCalculationMethod(it) },
                onAsrChange = { prayerViewModel.setAsrJuristic(it) },
                onHighLatitudeRuleChange = { prayerViewModel.setHighLatitudeRule(it) },
                onSummerTimeChange = { prayerViewModel.setSummerTimeActive(it) },
                onManualOffsetChange = { prayer, offset -> prayerViewModel.setManualPrayerOffset(prayer, offset) },
                onFullScreenAzanChange = { prayerViewModel.setFullScreenAzanEnabled(it) },
                onSmartFajrChallengeChange = { prayerViewModel.setSmartFajrChallengeEnabled(it) },
                onOngoingCountdownChange = { prayerViewModel.setOngoingCountdownEnabled(it) },
                onKhushuChange = { flip, fadeIn, autoSilent, duration ->
                  prayerViewModel.setKhushuSettings(flip, fadeIn, autoSilent, duration)
                },
                onPreReminder15mChange = { prayerViewModel.setPreReminder15mEnabled(it) },
                onIqamah15mChange = { prayerViewModel.setIqamah15mEnabled(it) },
                onPreReminderVolumeChange = { prayerViewModel.setPreReminderVolumePercent(it) },
                onIqamahVolumeChange = { prayerViewModel.setIqamahVolumePercent(it) },
                onUseFajrTathweebChange = { prayerViewModel.setUseFajrTathweebPreAlert(it) },
                onCustomAzanUriChange = { prayerViewModel.setCustomAzanUri(it) },
                onMorningAthkarChange = { enabled, hour, minute ->
                  prayerViewModel.setMorningAthkarReminder(enabled, hour, minute)
                },
                onEveningAthkarChange = { enabled, hour, minute ->
                  prayerViewModel.setEveningAthkarReminder(enabled, hour, minute)
                },
                onFridayKahfChange = { prayerViewModel.setFridayKahfReminderEnabled(it) },
                onTahajjudChange = { prayerViewModel.setTahajjudReminderEnabled(it) },
                onDuhaReminderChange = { prayerViewModel.setDuhaReminderEnabled(it) },
                onSunnahFastingReminderChange = { prayerViewModel.setSunnahFastingReminderEnabled(it) },
                onDailyInspirationChange = { prayerViewModel.setDailyInspirationReminder(it) },
                onPeriodicReminderEnabledChange = { prayerViewModel.setPeriodicReminderEnabled(it) },
                onPeriodicReminderModeChange = { prayerViewModel.setPeriodicReminderMode(it) },
                onPeriodicReminderIntervalChange = { prayerViewModel.setPeriodicReminderIntervalMinutes(it) },
                onPeriodicReminderReciterChange = { prayerViewModel.setPeriodicReminderReciter(it) },
                onTestPeriodicReminder = { prayerViewModel.testPeriodicSpiritualReminder() },
                onPeriodicReminderWindowChange = { start, end ->
                  prayerViewModel.setPeriodicReminderWindow(start, end)
                },
                onPeriodicReminderSleepDndChange = { enabled, start, end ->
                  prayerViewModel.setPeriodicReminderSleepDnd(enabled, start, end)
                },
                onPeriodicReminderVolumeChange = { prayerViewModel.setPeriodicReminderVolumePercent(it) },
                onOpenOptimizationGuide = {
                  navController.navigate(Routes.OPTIMIZATION_GUIDE) { launchSingleTop = true }
                },
                onOpenAboutAndPrivacy = { showAboutPrivacy = true },
                onNotifyStatus = { prayerViewModel.notifyStatus(it) },
                playUpdateState = playUpdateState,
                onCheckPlayUpdates = {
                  triggerPlayUpdateCheck(false)
                  onCheckGitHubUpdate(true)
                },
                onStartPlayUpdate = startPlayUpdateAction,
                onCompletePlayUpdate = onCompletePlayUpdate,
                onAutoTravelLocationSyncChange = { prayerViewModel.setAutoTravelLocationSyncEnabled(it) },
                onAnalyticsToggle = { prayerViewModel.toggleAnalytics(it) },
                onCrashlyticsToggle = { prayerViewModel.toggleCrashlytics(it) },
                onGenerateSchedule = { prayerViewModel.generateMonthlySchedulePdf() },
                onSyncWearOs = { prayerViewModel.syncCurrentPrayerToWearOs() },
                onSmartwatchMirrorChange = { prayerViewModel.setSmartwatchMirrorEnabled(it) },
                onSmartwatchForceAllChange = { prayerViewModel.setSmartwatchForceAllWatches(it) },
                onRamadanPreviewModeChange = { prayerViewModel.setRamadanPreviewModeEnabled(it) },
                onRamadanImsakOffsetChange = { prayerViewModel.setRamadanImsakOffsetMinutes(it) },
                onOpenMuezzinSoundPacks = {
                  navController.navigate(Routes.MUEZZIN_PACKS) { launchSingleTop = true }
                },
                onUpdateHomeLayoutConfig = { prayerViewModel.updateHomeLayoutConfig(it) },
                onUpdateIqamaPreferences = { prayerViewModel.updateIqamaPreferences(it) },
                primaryMosque = dashboardUi.savedMosques.firstOrNull { it.isPrimary } ?: dashboardUi.savedMosques.firstOrNull(),
                redesignTheme = isRedesignSettings,
                onOpenClassicSettings = if (isRedesignSettings) {
                  { showClassicSettingsInNewUi = true }
                } else {
                  null
                },
              )
            }
            composable(Routes.MUEZZIN_PACKS) {
              MuezzinSoundPacksScreen(
                language = appSettings.language,
                onBack = { navController.popBackStack() },
                onNotifyStatus = { prayerViewModel.notifyStatus(it) },
              )
            }
          }
          }
        }
      }
    }
  }
  }

  val toolsDashboardUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  val toolsProfileState by worshipViewModel.profileState.collectAsStateWithLifecycle()
  val toolsSenderName = (toolsProfileState as? UiState.Success)?.data?.displayName
    ?: UserProfileEntity.DEFAULT_PROFILE_NAME

  RedesignModalTheme(enabled = useNewUi) {
  editingPrayerAlert?.let { prayer ->
    val currentConfig = toolsDashboardUi.settings.reminderConfigs[prayer]
      ?: com.taha.azanquran.domain.model.PrayerReminderConfig(prayer)
    com.taha.azanquran.ui.components.PrayerAlertCustomizationSheet(
      initialConfig = currentConfig,
      onDismiss = { editingPrayerAlert = null },
      onSave = { updated ->
        prayerViewModel.updateReminderConfig(updated)
        editingPrayerAlert = null
      },
      onTestAlert = { prayerViewModel.testPrayerNotification(it) },
      onTestPreReminder = { prayerViewModel.testPrePrayerNotification(it) },
      onTestIqamah = { prayerViewModel.testIqamahNotification(it) },
    )
  }

  if (showHijriConverterSheet) {
    com.taha.azanquran.ui.components.HijriConverterSheet(
      initialGregorianDate = toolsDashboardUi.currentGregorianDate ?: java.util.Calendar.getInstance().let { cal ->
        com.taha.azanquran.domain.prayer.GregorianDate(
          year = cal.get(java.util.Calendar.YEAR),
          month = cal.get(java.util.Calendar.MONTH) + 1,
          day = cal.get(java.util.Calendar.DAY_OF_MONTH),
        )
      },
      language = appSettings.language,
      onDismiss = { showHijriConverterSheet = false },
    )
  }

  if (showQuranRadioSheet) {
    QuranRadioSheet(
      language = appSettings.language,
      onDismiss = { showQuranRadioSheet = false },
    )
  }

  if (showHadithLibrarySheet) {
    HadithLibrarySheet(
      language = appSettings.language,
      onDismiss = { showHadithLibrarySheet = false },
    )
  }

  if (showPersonalDuaSheet) {
    PersonalDuaSheet(
      language = appSettings.language,
      onDismiss = { showPersonalDuaSheet = false },
    )
  }

  if (showWuduPrayerGuideSheet) {
    WuduPrayerGuideSheet(
      language = appSettings.language,
      onDismiss = { showWuduPrayerGuideSheet = false },
    )
  }

  if (showAboutPrivacy) {
    AboutAndPrivacyBottomSheet(
      language = appSettings.language,
      onDismiss = { showAboutPrivacy = false },
    )
  }

  pendingRationale?.let { rationaleType ->
    PermissionRationaleDialog(
      type = rationaleType,
      language = appSettings.language,
      onConfirm = {
        pendingRationale = null
        when (rationaleType) {
          PermissionRationaleType.LOCATION -> requestLocationPermissions()
          PermissionRationaleType.NOTIFICATIONS -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          }
          PermissionRationaleType.CAMERA_AR -> Unit
        }
      },
      onDismiss = { pendingRationale = null },
    )
  }

  if (showProfileQadaSheet) {
    val qadaProgress by prayerViewModel.qadaProgressFlow.collectAsStateWithLifecycle()
    QadaTrackerBottomSheet(
      qadaProgress = qadaProgress,
      language = appSettings.language,
      onInitializePlan = { years, includeWitr, fasts ->
        prayerViewModel.initializeQadaPlan(years, includeWitr, fasts)
      },
      onAdjustPrayer = { prayer, delta -> prayerViewModel.adjustQadaPrayer(prayer, delta) },
      onAdjustWitr = { prayerViewModel.adjustQadaWitr(it) },
      onAdjustFasts = { prayerViewModel.adjustQadaFasts(it) },
      onLogFullDay = { prayerViewModel.logFullDayQada() },
      onDismiss = { showProfileQadaSheet = false },
    )
  }

  if (showVoicesStudioSheet) {
    val activeDefaultSound = toolsDashboardUi.settings.reminderConfigs[PrayerName.FAJR]?.sound
      ?: AdhanSound.NASSER_QATAMI
    PrayerVoicesStudioSheet(
      activeDefaultSound = activeDefaultSound,
      onApplyToAll = { sound ->
        prayerViewModel.applySoundToAllPrayers(sound, "${strings.voicesAppliedAll}: ${strings.soundLabel(sound)}")
        showVoicesStudioSheet = false
      },
      onDismiss = { showVoicesStudioSheet = false },
      onOpenSoundPacks = {
        navController.navigate(Routes.MUEZZIN_PACKS) { launchSingleTop = true }
      },
    )
  }

  if (showZakatSheet) {
    ZakatCalculatorBottomSheet(
      language = appSettings.language,
      onDismiss = { showZakatSheet = false },
    )
  }

  if (showAsmaSheet) {
    AsmaUlHusnaBottomSheet(
      language = appSettings.language,
      onDismiss = { showAsmaSheet = false },
    )
  }

  if (showImsakiyahSheet) {
    val liveCountdown = prayerViewModel.countdownTextFlow.collectAsStateWithLifecycle().value
    RamadanImsakiyahBottomSheet(
      settings = toolsDashboardUi.settings,
      nightMilestones = toolsDashboardUi.nightMilestones,
      nextPrayer = toolsDashboardUi.nextPrayer,
      countdownText = liveCountdown,
      currentHijriDate = toolsDashboardUi.currentHijriDate,
      onDismiss = { showImsakiyahSheet = false },
    )
  }

  if (showHajjUmrahSheet) {
    HajjUmrahGuideBottomSheet(
      language = appSettings.language,
      onDismiss = { showHajjUmrahSheet = false },
    )
  }

  if (showMosqueDirectorySheet) {
    MosqueDirectoryBottomSheet(
      mosques = toolsDashboardUi.savedMosques,
      language = appSettings.language,
      onSaveMosque = { prayerViewModel.saveMosque(it) },
      onDeleteMosque = { prayerViewModel.deleteMosque(it) },
      onFindNearbyOnMap = {
        showMosqueDirectorySheet = false
        prayerViewModel.openNearbyMosquesMap()
      },
      onDismiss = { showMosqueDirectorySheet = false },
    )
  }

  if (showGreetingStudioSheet) {
    GreetingCardStudioBottomSheet(
      language = appSettings.language,
      defaultSenderName = toolsSenderName,
      onCardShared = { prayerViewModel.notifyStatus(it) },
      onDismiss = { showGreetingStudioSheet = false },
    )
  }

  HoistedNearbyMosquesMapHost(
    prayerViewModel = prayerViewModel,
    hasLocationPermission = hasLocationPermission,
    onRequestLocationPermission = requestLocationWithRationale,
  )
  }
}

@Composable
private fun HoistedNearbyMosquesMapHost(
  prayerViewModel: PrayerDashboardViewModel,
  hasLocationPermission: Boolean,
  onRequestLocationPermission: () -> Unit,
) {
  val dashboardUi by prayerViewModel.uiState.collectAsStateWithLifecycle()
  if (dashboardUi.nearbyMosquesMap.isOpen) {
    val savedNames = remember(dashboardUi.savedMosques) {
      dashboardUi.savedMosques.map { it.name }.toSet()
    }
    NearbyMosquesMapBottomSheet(
      mapState = dashboardUi.nearbyMosquesMap,
      savedMosqueNames = savedNames,
      qiblaBearingDegrees = dashboardUi.schedule?.qiblaBearingDegrees ?: 135.0,
      hasLocationPermission = hasLocationPermission,
      language = dashboardUi.settings.language,
      onSelectRadius = { prayerViewModel.selectNearbyMosquesRadius(it) },
      onRetrySearch = { prayerViewModel.refreshNearbyMosquesSearch() },
      onRefreshGps = { prayerViewModel.refreshGpsLocation() },
      onRequestLocationPermission = onRequestLocationPermission,
      onSaveMosque = { prayerViewModel.saveDiscoveredMosque(it) },
      onOpenDirections = { prayerViewModel.openMosqueDirections(it) },
      onOpenExternalMap = { prayerViewModel.openExternalMosqueMap() },
      onDismissStatusBanner = { prayerViewModel.dismissNearbyMapBanner() },
      onDismiss = { prayerViewModel.dismissNearbyMosquesMap() },
      onSelectCategory = { prayerViewModel.selectNearbyPlaceCategory(it) },
      isMosqueQuietActive = dashboardUi.mosqueQuietActive,
      mosqueQuietRemainingMinutes = dashboardUi.mosqueQuietRemainingMinutes,
      onToggleMosqueQuietMode = { prayerViewModel.toggleMosqueQuietMode() },
    )
  }
}

private fun requestPinPrayerWidget(context: android.content.Context) {
  val manager = android.appwidget.AppWidgetManager.getInstance(context)
  val provider = android.content.ComponentName(context, NoorAzanWidgetProvider::class.java)
  if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
    manager.isRequestPinAppWidgetSupported
  ) {
    manager.requestPinAppWidget(provider, null, null)
    NoorAzanWidgetProvider.requestUpdate(context)
  } else {
    android.widget.Toast.makeText(
      context,
      context.getString(R.string.widget_description),
      android.widget.Toast.LENGTH_LONG,
    ).show()
  }
}
