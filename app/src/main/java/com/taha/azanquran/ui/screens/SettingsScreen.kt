package com.taha.azanquran.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.ui.components.RedesignCircleBackButton
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignFonts
import com.taha.azanquran.ui.theme.RedesignType
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.data.local.BackupRepository
import com.taha.azanquran.data.local.SavedMosqueEntity
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.PeriodicReminderMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.HomeCardId
import com.taha.azanquran.domain.model.HomeDisplayMode
import com.taha.azanquran.domain.model.HomeLayoutConfig
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.domain.prayer.IqamaMode
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.fromPrimaryMosque
import com.taha.azanquran.domain.quran.MadinaMushafAssetPackHelper
import com.taha.azanquran.domain.quran.MadinaMushafPageCache
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.DeviceCompatibilityHelper
import com.taha.azanquran.notifications.FloatingAthkarService
import com.taha.azanquran.notifications.MonthlyScheduleShareHelper
import com.taha.azanquran.ui.components.AppUpdatesSettingsCard
import com.taha.azanquran.ui.components.AzanSelfCheckCard
import com.taha.azanquran.ui.components.HomeCustomizationBottomSheet
import com.taha.azanquran.ui.components.IqamaSettingsBottomSheet
import com.taha.azanquran.ui.components.OfflineMadinaMushafSettingsCard
import com.taha.azanquran.ui.components.PeriodicReminderSettingsCard
import com.taha.azanquran.ui.components.SmartwatchBridgeSheet
import com.taha.azanquran.ui.theme.colorSchemeFor
import com.taha.azanquran.ui.theme.isDynamicColorEnabled
import com.taha.azanquran.ui.theme.paletteAccentsFor
import com.taha.azanquran.ui.theme.setDynamicColorEnabled
import com.taha.azanquran.update.PlayUpdateState
import com.taha.azanquran.widget.BigNextPrayerWidget4x2Provider
import com.taha.azanquran.widget.BigNextPrayerWidget4x4Provider
import com.taha.azanquran.widget.WidgetStyleHelper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Suppress("LongParameterList")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: UserAppSettings,
  onBack: () -> Unit,
  onOpenLanguageDialog: () -> Unit,
  onThemeChange: (ThemeMode) -> Unit,
  onThemePaletteChange: (ThemePalette) -> Unit = {},
  onUse24HourChange: (Boolean) -> Unit,
  onHijriDayAdjustmentChange: (Int) -> Unit,
  onMethodChange: (CalculationMethod) -> Unit,
  onAsrChange: (AsrJuristic) -> Unit,
  onHighLatitudeRuleChange: (HighLatitudeRuleOption) -> Unit,
  onSummerTimeChange: (Boolean) -> Unit,
  onManualOffsetChange: (PrayerName, Int) -> Unit,
  onFullScreenAzanChange: (Boolean) -> Unit,
  onSmartFajrChallengeChange: (Boolean) -> Unit = {},
  onOngoingCountdownChange: (Boolean) -> Unit,
  onKhushuChange: (flip: Boolean, fadeIn: Boolean, autoSilent: Boolean, silentDurationMin: Int) -> Unit,
  onPreReminder15mChange: (Boolean) -> Unit,
  onIqamah15mChange: (Boolean) -> Unit,
  onPreReminderVolumeChange: (Int) -> Unit = {},
  onIqamahVolumeChange: (Int) -> Unit = {},
  onUseFajrTathweebChange: (Boolean) -> Unit = {},
  onCustomAzanUriChange: (String?) -> Unit,
  onMorningAthkarChange: (Boolean, Int, Int) -> Unit,
  onEveningAthkarChange: (Boolean, Int, Int) -> Unit,
  onFridayKahfChange: (Boolean) -> Unit,
  onTahajjudChange: (Boolean) -> Unit,
  onDuhaReminderChange: (Boolean) -> Unit,
  onSunnahFastingReminderChange: (Boolean) -> Unit,
  onDailyInspirationChange: (Boolean) -> Unit,
  onPeriodicReminderEnabledChange: (Boolean) -> Unit,
  onPeriodicReminderModeChange: (PeriodicReminderMode) -> Unit,
  onPeriodicReminderIntervalChange: (Int) -> Unit,
  onPeriodicReminderReciterChange: (QuranReciter) -> Unit,
  onTestPeriodicReminder: () -> Unit,
  onPeriodicReminderWindowChange: (Int, Int) -> Unit = { _, _ -> },
  onPeriodicReminderSleepDndChange: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
  onPeriodicReminderVolumeChange: (Int) -> Unit = {},
  onOpenOptimizationGuide: () -> Unit,
  onOpenAboutAndPrivacy: () -> Unit,
  onNotifyStatus: (String) -> Unit,
  playUpdateState: PlayUpdateState = PlayUpdateState.Idle,
  onCheckPlayUpdates: () -> Unit = {},
  onStartPlayUpdate: () -> Unit = {},
  onCompletePlayUpdate: () -> Unit = {},
  onAutoTravelLocationSyncChange: (Boolean) -> Unit = {},
  onAnalyticsToggle: (Boolean) -> Unit = {},
  onCrashlyticsToggle: (Boolean) -> Unit = {},
  onGenerateSchedule: (() -> Unit)? = null,
  onSyncWearOs: (() -> Unit)? = null,
  onSmartwatchMirrorChange: (Boolean) -> Unit = {},
  onSmartwatchForceAllChange: (Boolean) -> Unit = {},
  onRamadanPreviewModeChange: (Boolean) -> Unit = {},
  onRamadanImsakOffsetChange: (Int) -> Unit = {},
  onOpenMuezzinSoundPacks: () -> Unit = {},
  onUpdateHomeLayoutConfig: (HomeLayoutConfig) -> Unit = {},
  onUpdateIqamaPreferences: (IqamaPreferences) -> Unit = {},
  primaryMosque: SavedMosqueEntity? = null,
  redesignTheme: Boolean = false,
  onOpenClassicSettings: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val strings = LocalAppStrings.current
  val scope = rememberCoroutineScope()
  val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
  var showHomeCustomizationSheet by remember { mutableStateOf(false) }
  var showIqamaSettingsSheet by remember { mutableStateOf(false) }

  val checkNotificationsReady: () -> Boolean = {
    val runtimeOk = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
      androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.POST_NOTIFICATIONS,
      ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
    runtimeOk && DeviceCompatibilityHelper.areNotificationsEnabled(context)
  }

  var batteryDiagnostics by remember {
    mutableStateOf(
      DeviceCompatibilityHelper.inspectBatteryDiagnostics(context).copy(
        areNotificationsEnabled = checkNotificationsReady(),
      ),
    )
  }
  val isBatteryUnrestricted = batteryDiagnostics.isIgnoringBatteryOptimizations
  val canExactAlarms = batteryDiagnostics.canScheduleExactAlarms
  val areNotificationsEnabled = batteryDiagnostics.areNotificationsEnabled
  val canFullScreenIntent = batteryDiagnostics.canUseFullScreenIntent

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        batteryDiagnostics = DeviceCompatibilityHelper.inspectBatteryDiagnostics(context).copy(
          areNotificationsEnabled = checkNotificationsReady(),
        )
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val customAudioLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      onCustomAzanUriChange(uri.toString())
      onNotifyStatus(if (isAr) "تم اختيار ملف الأذان المخصص بنجاح" else "Custom Azan audio selected")
    }
  }

  val exportBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json")
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        val result = BackupRepository(context).exportToJsonUri(uri)
        onNotifyStatus(
          if (result.isSuccess) {
            if (isAr) "تم تصدير النسخة الاحتياطية بنجاح" else "Backup exported successfully"
          } else {
            if (isAr) "تعذر تصدير النسخة الاحتياطية" else "Failed to export backup"
          }
        )
      }
    }
  }

  val importBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        val result = BackupRepository(context).importFromUri(uri)
        onNotifyStatus(
          if (result.isSuccess) {
            if (isAr) "تم استعادة البيانات بنجاح" else "Backup restored successfully"
          } else {
            if (isAr) "ملف النسخة الاحتياطية غير صالح" else "Invalid backup file"
          }
        )
      }
    }
  }

  val listState = rememberLazyListState()
  val isScrolled by remember(listState) {
    derivedStateOf { listState.canScrollBackward }
  }
  val showScrollToTop by remember(listState) {
    derivedStateOf { listState.firstVisibleItemIndex > 1 }
  }

  SettingsThemeContainer(redesignTheme = redesignTheme) {
  Scaffold(
    modifier = Modifier
      .fillMaxSize()
      .then(if (redesignTheme) Modifier.background(RedesignColors.backgroundBrush) else Modifier)
      .testTag("settings_full_screen"),
    containerColor = if (redesignTheme) Color.Transparent else MaterialTheme.colorScheme.background,
    topBar = {
      if (redesignTheme) {
        RedesignSettingsHeaderBar(
          title = strings.settingsTitle,
          subtitle = if (isAr) "اضبط المواقيت والأذان والمظهر" else "Configure prayers, azan and appearance",
          showDivider = isScrolled,
          onBack = onBack,
        )
      } else {
        Column {
          TopAppBar(
            title = {
              Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              )
            },
            navigationIcon = {
              IconButton(
                onClick = onBack,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("settings_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = if (isAr) "رجوع" else "Back",
                )
              }
            },
          )
          if (isScrolled) {
            HorizontalDivider(
              thickness = 0.8.dp,
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .then(if (redesignTheme) Modifier.navigationBarsPadding() else Modifier),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        state = listState,
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
          .testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && !canExactAlarms) {
          item(key = "settings_exact_alarm_banner", contentType = "banner") {
            ExactAlarmPermissionBannerCard(
              language = settings.language,
              onOpenExactAlarmSettings = { DeviceCompatibilityHelper.openExactAlarmSettings(context) },
            )
          }
        }

        // 1. Appearance, Language & Hijri Calendar
        item(key = "sec_appearance", contentType = "settings_section") {
          SettingsSectionCard(
            title = if (isAr) "المظهر واللغة والتقويم الهجري" else "Appearance, Language & Hijri",
            icon = Icons.Default.Palette,
          ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              ThemeMode.entries.forEach { mode ->
                FilterChip(
                  selected = settings.themeMode == mode,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onThemeChange(mode)
                  },
                  label = {
                    Text(
                      when (mode) {
                        ThemeMode.SYSTEM -> strings.systemTheme
                        ThemeMode.LIGHT -> strings.lightMode
                        ThemeMode.DARK -> strings.darkMode
                      }
                    )
                  },
                  modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}"),
                )
              }
            }

            Spacer(Modifier.height(4.dp))
            Text(
              text = if (isAr) {
                "لوحة ألوان التطبيق (${ThemePalette.entries.size} ثيمات)"
              } else {
                "Color Theme Palette (${ThemePalette.entries.size} Themes)"
              },
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            val isSystemDark = isSystemInDarkTheme()
            val isDarkPreview = when (settings.themeMode) {
              ThemeMode.DARK -> true
              ThemeMode.LIGHT -> false
              ThemeMode.SYSTEM -> isSystemDark
            }
            Column(
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_palette_picker"),
            ) {
              ThemePalette.entries.chunked(2).forEach { rowPalettes ->
                Row(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                ) {
                  rowPalettes.forEach { palette ->
                    ThemePalettePreviewCard(
                      palette = palette,
                      isSelected = settings.themePalette == palette,
                      isDarkPreview = isDarkPreview,
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onThemePaletteChange(palette)
                      },
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }

            Spacer(Modifier.height(4.dp))
            Text(
              text = if (isAr) "لون خلفية الويدجت على الشاشة الرئيسية" else "Home Widget Background Color",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            var selectedWidgetColor by remember { mutableStateOf(WidgetStyleHelper.getSavedWidgetColor(context)) }
            val widgetColorOptions: List<Pair<String, Int?>> = remember(isAr) {
              listOf(
                (if (isAr) "الافتراضي" else "Default") to null,
                (if (isAr) "أسود ليلي" else "OLED Black") to Color.Black.toArgb(),
                (if (isAr) "كحلي ملكي" else "Royal Navy") to Color(0xFF0F172A).toArgb(),
                (if (isAr) "زمردي داكن" else "Deep Emerald") to Color(0xFF064E3B).toArgb(),
                (if (isAr) "بني تراثي" else "Heritage Umber") to Color(0xFF292018).toArgb(),
                (if (isAr) "بنفسجي شروقي" else "Twilight Plum") to Color(0xFF2E1065).toArgb(),
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_widget_color_picker"),
            ) {
              widgetColorOptions.forEachIndexed { idx, (label, argb) ->
                val isSelected = selectedWidgetColor == argb
                val previewSwatch = if (argb != null) Color(argb) else Color(0xFF0B3B2E)
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    selectedWidgetColor = argb
                    WidgetStyleHelper.setWidgetColor(context, argb)
                    onNotifyStatus(
                      if (isAr) "تم تحديث لون خلفية الويدجت: $label" else "Widget background updated: $label"
                    )
                  },
                  leadingIcon = {
                    Box(
                      modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(previewSwatch)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag("settings_widget_color_$idx"),
                )
              }
            }

            Spacer(Modifier.height(4.dp))
            var dynamicColorEnabled by remember { mutableStateOf(isDynamicColorEnabled(context)) }
            val baseMaterialYouSubtitle = if (isAr) {
              "مشاركة ألوان خلفية الجهاز مع التطبيق والودجتس (Android 12+)"
            } else {
              "Match app & widgets to wallpaper colors (Android 12+)"
            }
            val materialYouSubtitle = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
              if (isAr) {
                "$baseMaterialYouSubtitle • يتطلب أندرويد 12 أو أحدث"
              } else {
                "$baseMaterialYouSubtitle • Requires Android 12 or higher"
              }
            } else {
              baseMaterialYouSubtitle
            }
            SettingsSwitchRow(
              title = if (isAr) {
                "ألوان النظام الديناميكية (Material You)"
              } else {
                "Dynamic System Colors (Material You)"
              },
              subtitle = materialYouSubtitle,
              checked = dynamicColorEnabled,
              onCheckedChange = { enabled ->
                dynamicColorEnabled = enabled
                setDynamicColorEnabled(context, enabled)
                runCatching { BigNextPrayerWidget4x2Provider.updateAllWidgets(context) }
                runCatching { BigNextPrayerWidget4x4Provider.updateAllWidgets(context) }
                onNotifyStatus(
                  if (isAr) {
                    if (enabled) {
                      "تم تفعيل ألوان النظام الديناميكية (Material You)"
                    } else {
                      "تم إيقاف ألوان النظام الديناميكية"
                    }
                  } else {
                    if (enabled) {
                      "Dynamic system colors (Material You) enabled"
                    } else {
                      "Dynamic system colors disabled"
                    }
                  },
                )
              },
              testTag = "settings_material_you_toggle",
            )

            OutlinedButton(
              onClick = onOpenLanguageDialog,
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_language_button"),
            ) {
              Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("${strings.languageLabel}: ${settings.language.nativeName}")
            }

            val homeConfig = remember(settings.homeLayoutConfig) { settings.homeLayoutConfig.normalized() }
            val homeModeSummary = remember(homeConfig, isAr) {
              val visibleCount = homeConfig.visibleOrderedCards().size
              val totalCount = HomeCardId.entries.size
              if (homeConfig.mode == HomeDisplayMode.SIMPLE) {
                if (isAr) "مبسّط • مواقيت الصلاة فقط" else "Simple • Prayer times only"
              } else {
                if (isAr) "كامل • $visibleCount / $totalCount بطاقات" else "Full • $visibleCount / $totalCount cards"
              }
            }
            Surface(
              onClick = { showHomeCustomizationSheet = true },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_home_customization_button"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Tune,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isAr) "تخصيص الشاشة الرئيسية" else "Customize Home Screen",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = homeModeSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            SettingsSwitchRow(
              title = if (isAr) "نظام 24 ساعة" else "24-Hour Time Format",
              checked = settings.use24Hour,
              onCheckedChange = onUse24HourChange,
              testTag = "settings_24h_switch",
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (isAr) "تعديل التاريخ الهجري (أيام)" else "Hijri Date Offset (days)",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { onHijriDayAdjustmentChange((settings.hijriDayAdjustment - 1).coerceAtLeast(-2)) },
                  modifier = Modifier.testTag("settings_hijri_dec"),
                ) {
                  Icon(Icons.Default.Remove, contentDescription = "Decrease Hijri offset")
                }
                Text(
                  text = "${if (settings.hijriDayAdjustment > 0) "+" else ""}${settings.hijriDayAdjustment}",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                IconButton(
                  onClick = { onHijriDayAdjustmentChange((settings.hijriDayAdjustment + 1).coerceAtMost(2)) },
                  modifier = Modifier.testTag("settings_hijri_inc"),
                ) {
                  Icon(Icons.Default.Add, contentDescription = "Increase Hijri offset")
                }
              }
            }
          }
        }

        // 1b. New / Classic UI toggle (ui-redesign-v1)
        item(key = "sec_ui_mode", contentType = "settings_section") {
          val useNewUi by com.taha.azanquran.ui.screens.redesign.UiModePreferences
            .observe(context)
            .collectAsStateWithLifecycle()
          SettingsSectionCard(
            icon = Icons.Default.Palette,
            title = if (isAr) "الواجهة الجديدة / القديمة" else "New / Classic UI",
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                  text = if (isAr) "تفعيل الواجهة الجديدة" else "Enable New UI",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = if (isAr) {
                    "يمكنك العودة للواجهة القديمة في أي وقت"
                  } else {
                    "You can switch back to the classic UI anytime"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = useNewUi,
                onCheckedChange = {
                  com.taha.azanquran.ui.screens.redesign.UiModePreferences.setUseNewUi(context, it)
                },
                modifier = Modifier.testTag("settings_new_ui_toggle"),
              )
            }
          }
        }

        // 2. Prayer Times Calculation
        item(key = "sec_calculation", contentType = "settings_section") {
          SettingsSectionCard(
            title = if (isAr) "حساب مواقيت الصلاة" else "Prayer Times Calculation",
            icon = Icons.Default.Tune,
          ) {
            Text(
              text = strings.calculationMethod,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              CalculationMethod.entries.forEach { method ->
                FilterChip(
                  selected = settings.calculationMethod == method,
                  onClick = { onMethodChange(method) },
                  label = { Text(method.localizedName(settings.language)) },
                  modifier = Modifier.testTag("settings_method_${method.key.lowercase()}"),
                )
              }
            }

            HorizontalDivider()
            Text(
              text = if (isAr) "المذهب الفقهي لصلاة العصر" else "Asr Juristic Method",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              AsrJuristic.entries.forEach { asr ->
                FilterChip(
                  selected = settings.asrJuristic == asr,
                  onClick = { onAsrChange(asr) },
                  label = {
                    Text(
                      text = when (asr) {
                        AsrJuristic.STANDARD -> if (isAr) "الجمهور (الشافعي/المالكي/الحنبلي)" else "Standard (Shafi'i / Maliki / Hanbali)"
                        AsrJuristic.HANAFI -> if (isAr) "الحنفي" else "Hanafi"
                      },
                      maxLines = 1,
                    )
                  },
                )
              }
            }

            Text(
              text = if (isAr) "قاعدة خطوط العرض العالية" else "High-Latitude Rule",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              HighLatitudeRuleOption.entries.forEach { rule ->
                FilterChip(
                  selected = settings.highLatitudeRule == rule,
                  onClick = { onHighLatitudeRuleChange(rule) },
                  label = {
                    Text(
                      when (rule) {
                        HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT -> if (isAr) "منتصف الليل" else "Middle of the Night"
                        HighLatitudeRuleOption.SEVENTH_OF_THE_NIGHT -> if (isAr) "سُبع الليل" else "Seventh of the Night"
                        HighLatitudeRuleOption.TWILIGHT_ANGLE -> if (isAr) "زاوية الشفق" else "Twilight Angle"
                      }
                    )
                  },
                )
              }
            }

            SettingsSwitchRow(
              title = strings.summerTimeLabel,
              checked = settings.isSummerTimeActive,
              onCheckedChange = onSummerTimeChange,
              testTag = "settings_dst_switch",
            )

            SettingsSwitchRow(
              title = if (isAr) "تحديث المدينة تلقائياً أثناء السفر" else "Auto-Update City When Traveling",
              subtitle = if (isAr) {
                "يستخدم الموقع المخزّن بالنظام دون إيقاظ GPS لتوفير البطارية وتعديل المواقيت عند الانتقال ≥ 25 كم"
              } else {
                "Zero-battery passive location check refreshes prayer times & regional method when moving ≥ 25 km"
              },
              checked = settings.autoTravelLocationSyncEnabled,
              onCheckedChange = onAutoTravelLocationSyncChange,
              testTag = "settings_auto_travel_sync_switch",
            )

            HorizontalDivider()
            Text(
              text = if (isAr) "تعديل الدقائق يدوياً لكل صلاة" else "Manual Prayer Time Adjustments (min)",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            PrayerName.entries.filter { it.isFard }.forEach { prayer ->
              val currentOffset = settings.manualOffsets[prayer] ?: 0
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(strings.prayerLabel(prayer), style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(onClick = { onManualOffsetChange(prayer, (currentOffset - 1).coerceAtLeast(-30)) }) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease ${prayer.key}")
                  }
                  Text(
                    text = "${if (currentOffset > 0) "+" else ""}$currentOffset",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  )
                  IconButton(onClick = { onManualOffsetChange(prayer, (currentOffset + 1).coerceAtMost(30)) }) {
                    Icon(Icons.Default.Add, contentDescription = "Increase ${prayer.key}")
                  }
                }
              }
            }
          }
        }

        // 3. Azan, Khushu & Custom Audio
        item(key = "sec_azan_khushu", contentType = "settings_section") {
          SettingsSectionCard(
            title = if (isAr) "الأذان والخشوع والصوت المخصص" else "Azan, Khushu & Custom Audio",
            icon = Icons.Default.NotificationsActive,
          ) {
            SettingsSwitchRow(
              title = if (isAr) "شاشة الأذان الكاملة عند وقت الصلاة" else "Full-Screen Azan Alert",
              subtitle = if (isAr) "تغلق تلقائياً بعد 5 دقائق لحماية البطارية" else "Auto-dismisses after 5 minutes to protect battery",
              checked = settings.fullScreenAzanEnabled,
              onCheckedChange = onFullScreenAzanChange,
              testTag = "settings_fullscreen_azan_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تحدي الاستيقاظ لصلاة الفجر" else "Smart Fajr Awakening Challenge",
              subtitle = if (isAr) {
                "يتطلب حل مسألة حسابية بسيطة أو قراءة ذكر الاستيقاظ قبل إيقاف أذان الفجر"
              } else {
                "Requires solving a quick math puzzle or reading wake-up dhikr before stopping Fajr Azan"
              },
              checked = settings.smartFajrChallengeEnabled,
              onCheckedChange = onSmartFajrChallengeChange,
              testTag = "settings_smart_fajr_challenge_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "إشعار العدّ التنازلي المستمر للصلاة القادمة" else "Persistent Next-Prayer Countdown",
              checked = settings.ongoingCountdownEnabled,
              onCheckedChange = onOngoingCountdownChange,
              testTag = "settings_ongoing_countdown_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "اقلب الهاتف لكتم الأذان فوراً" else "Flip Phone Face-Down to Silence Azan",
              subtitle = if (isAr) "يعمل بحساس الحركة أثناء شاشة الأذان" else "Uses live accelerometer during full-screen Azan",
              checked = settings.flipToSilenceEnabled,
              onCheckedChange = { flip ->
                onKhushuChange(flip, settings.fadeInAzanEnabled, settings.autoSilentDuringPrayer, settings.silentDurationMinutes)
              },
              testTag = "settings_flip_silence_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "رفع صوت الأذان تدريجياً (Fade-In)" else "Gradual Azan Volume Fade-In",
              checked = settings.fadeInAzanEnabled,
              onCheckedChange = { fade ->
                onKhushuChange(settings.flipToSilenceEnabled, fade, settings.autoSilentDuringPrayer, settings.silentDurationMinutes)
              },
              testTag = "settings_fade_in_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "صامت تلقائي أثناء الصلاة (${settings.silentDurationMinutes} د)" else "Auto-Silent During Prayer (${settings.silentDurationMinutes}m)",
              checked = settings.autoSilentDuringPrayer,
              onCheckedChange = { autoSilent ->
                if (autoSilent && !AutoSilentDndManager.hasNotificationPolicyAccess(context)) {
                  AutoSilentDndManager.openDndPolicySettings(context)
                }
                onKhushuChange(settings.flipToSilenceEnabled, settings.fadeInAzanEnabled, autoSilent, settings.silentDurationMinutes)
              },
              testTag = "settings_auto_silent_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تنبيه قبل الأذان (${settings.preReminderMinutes} د)" else "Pre-Azan Alert (${settings.preReminderMinutes}m)",
              checked = settings.preReminder15mEnabled,
              onCheckedChange = onPreReminder15mChange,
              testTag = "settings_pre_reminder_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تنبيه الإقامة (حي على الصلاة)" else "Iqamah Alert",
              checked = settings.iqamah15mEnabled,
              onCheckedChange = onIqamah15mChange,
              testTag = "settings_iqamah_switch",
            )
            val configuredIqamaCount = remember(settings.iqamaPreferences) {
              IqamaPreferences.FIVE_PRAYERS.count {
                settings.iqamaPreferences.configFor(it).mode != IqamaMode.OFF
              }
            }
            val iqamaSummaryText = remember(configuredIqamaCount, isAr) {
              if (configuredIqamaCount == 0) {
                if (isAr) "غير مفعّلة" else "Off"
              } else {
                if (isAr) "$configuredIqamaCount / 5 صلوات مفعّلة" else "$configuredIqamaCount / 5 prayers configured"
              }
            }
            Surface(
              onClick = { showIqamaSettingsSheet = true },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_iqama_times_button"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Schedule,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isAr) "مواقيت الإقامة" else "Iqama Times",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = iqamaSummaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            com.taha.azanquran.ui.components.ReminderVolumeControlsCard(
              language = settings.language,
              preReminderVolumePercent = settings.preReminderVolumePercent,
              iqamahVolumePercent = settings.iqamahVolumePercent,
              useFajrTathweebPreAlert = settings.useFajrTathweebPreAlert,
              onPreReminderVolumeChange = onPreReminderVolumeChange,
              onIqamahVolumeChange = onIqamahVolumeChange,
              onUseFajrTathweebChange = onUseFajrTathweebChange,
            )

            HorizontalDivider()
            OutlinedButton(
              onClick = onOpenMuezzinSoundPacks,
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_muezzin_packs_button"),
            ) {
              Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(if (isAr) "أصوات المؤذنين" else "Muezzin Sound Packs")
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilledTonalButton(
                onClick = { customAudioLauncher.launch(arrayOf("audio/*")) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("settings_pick_custom_azan_button"),
              ) {
                Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (settings.customAzanUri != null) {
                    if (isAr) "تغيير صوت الأذان المخصص" else "Change Custom Azan MP3"
                  } else {
                    if (isAr) "اختيار ملف أذان مخصص (MP3)" else "Pick Custom Azan MP3"
                  },
                )
              }
              if (settings.customAzanUri != null) {
                IconButton(
                  onClick = {
                    onCustomAzanUriChange(null)
                    onNotifyStatus(if (isAr) "تمت إزالة صوت الأذان المخصص" else "Custom Azan cleared")
                  },
                  modifier = Modifier.testTag("settings_clear_custom_azan_button"),
                ) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Clear custom Azan")
                }
              }
            }
            HorizontalDivider()
            com.taha.azanquran.ui.components.LockScreenAzanTestCard(
              language = settings.language,
              settings = settings,
            )
          }
        }

        // 3b. Azan Diagnostics («تشخيص الأذان»)
        item(key = "sec_azan_diagnostics", contentType = "settings_section") {
          AzanDiagnosticsSectionCard(
            settings = settings,
            strings = strings,
            isAr = isAr,
            canExactAlarms = canExactAlarms,
            areNotificationsEnabled = areNotificationsEnabled,
            isBatteryUnrestricted = isBatteryUnrestricted,
            onOpenBatterySettings = { DeviceCompatibilityHelper.openBatteryOptimizationSettings(context) },
            onOpenExactAlarmSettings = { DeviceCompatibilityHelper.openExactAlarmSettings(context) },
            onOpenNotificationSettings = { DeviceCompatibilityHelper.openAppNotificationSettings(context) },
          )
        }

        // 4. Athkar, Periodic Voice Reminders & Sunnah Seasons
        item(key = "sec_reminders", contentType = "settings_section") {
          SettingsSectionCard(
            title = if (isAr) "الأذكار والسنن والتذكير الصوتي" else "Athkar, Sunnah & Voice Reminders",
            icon = Icons.Default.NotificationsActive,
          ) {
            PeriodicReminderSettingsCard(
              language = settings.language,
              enabled = settings.periodicReminderEnabled,
              mode = settings.periodicReminderMode,
              intervalMinutes = settings.periodicReminderIntervalMinutes,
              reciter = settings.periodicReminderReciter,
              onEnabledChange = onPeriodicReminderEnabledChange,
              onModeChange = onPeriodicReminderModeChange,
              onIntervalMinutesChange = onPeriodicReminderIntervalChange,
              onReciterChange = onPeriodicReminderReciterChange,
              onTestNow = onTestPeriodicReminder,
              activeStartMinutes = settings.periodicReminderStartMinutes,
              activeEndMinutes = settings.periodicReminderEndMinutes,
              sleepDndEnabled = settings.periodicReminderSleepDndEnabled,
              sleepStartMinutes = settings.periodicReminderSleepStartMinutes,
              sleepEndMinutes = settings.periodicReminderSleepEndMinutes,
              volumePercent = settings.periodicReminderVolumePercent,
              onSelectActiveWindow = onPeriodicReminderWindowChange,
              onUpdateSleepDnd = onPeriodicReminderSleepDndChange,
              onVolumeChange = onPeriodicReminderVolumeChange,
            )

            SettingsSwitchRow(
              title = if (isAr) "تذكير أذكار الصباح (${settings.morningAthkarHour}:${settings.morningAthkarMinute.toString().padStart(2, '0')})" else "Morning Athkar Reminder",
              checked = settings.morningAthkarEnabled,
              onCheckedChange = { onMorningAthkarChange(it, settings.morningAthkarHour, settings.morningAthkarMinute) },
              testTag = "settings_morning_athkar_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تذكير أذكار المساء (${settings.eveningAthkarHour}:${settings.eveningAthkarMinute.toString().padStart(2, '0')})" else "Evening Athkar Reminder",
              checked = settings.eveningAthkarEnabled,
              onCheckedChange = { onEveningAthkarChange(it, settings.eveningAthkarHour, settings.eveningAthkarMinute) },
              testTag = "settings_evening_athkar_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تذكير سورة الكهف يوم الجمعة" else "Friday Surah Al-Kahf Reminder",
              checked = settings.fridayKahfReminderEnabled,
              onCheckedChange = onFridayKahfChange,
              testTag = "settings_kahf_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تذكير الثلث الأخير والتهجد" else "Last Third & Tahajjud Reminder",
              checked = settings.tahajjudReminderEnabled,
              onCheckedChange = onTahajjudChange,
              testTag = "settings_tahajjud_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تذكير صلاة الضحى (بعد الشروق بـ 25 دقيقة)" else "Duha Prayer Reminder (25m after Sunrise)",
              checked = settings.duhaReminderEnabled,
              onCheckedChange = onDuhaReminderChange,
              testTag = "settings_duha_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تذكير ليلة صيام السنة (الإثنين والخميس والأيام البيض وعرفة وعاشوراء)" else "Sunnah Fasting Eve Reminder (Mon/Thu, White Days, Arafah, Ashura)",
              checked = settings.sunnahFastingReminderEnabled,
              onCheckedChange = onSunnahFastingReminderChange,
              testTag = "settings_sunnah_fasting_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "آية وحديث اليوم (تذكير صباحي)" else "Daily Inspiration Reminder",
              checked = settings.dailyInspirationEnabled,
              onCheckedChange = onDailyInspirationChange,
              testTag = "settings_daily_inspiration_switch",
            )
            HorizontalDivider()
            SettingsSwitchRow(
              title = if (isAr) "معاينة وضع رمضان والإمساكية" else "Ramadan Mode Preview",
              subtitle = if (isAr) {
                "يفعّل بطاقة رمضان تلقائياً في الشهر التاسع الهجري، أو شغّله هنا للمعاينة"
              } else {
                "Activates automatically during Hijri month 9, or enable here to preview anytime"
              },
              checked = settings.ramadanPreviewModeEnabled,
              onCheckedChange = onRamadanPreviewModeChange,
              testTag = "settings_ramadan_preview_switch",
            )
            Text(
              text = if (isAr) {
                "هامش الإمساك قبل الفجر (${settings.ramadanImsakOffsetMinutes} د)"
              } else {
                "Imsak offset before Fajr (${settings.ramadanImsakOffsetMinutes} min)"
              },
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              listOf(5, 10, 15, 20).forEach { mins ->
                FilterChip(
                  selected = settings.ramadanImsakOffsetMinutes == mins,
                  onClick = { onRamadanImsakOffsetChange(mins) },
                  label = { Text(if (isAr) "$mins د" else "${mins}m") },
                  modifier = Modifier.testTag("settings_imsak_offset_${mins}_chip"),
                )
              }
            }
          }
        }

        // 4b. Offline Madina Mushaf Pages
        item(key = "sec_offline_mushaf", contentType = "settings_section") {
          OfflineMadinaMushafSettingsCard(isAr = isAr)
        }

        // 5. App Updates (Google Play or GitHub OTA)
        item(key = "sec_play_updates", contentType = "settings_section") {
          AppUpdatesSettingsCard(
            isAr = isAr,
            playUpdateState = playUpdateState,
            onCheckPlayUpdates = onCheckPlayUpdates,
            onStartPlayUpdate = onStartPlayUpdate,
            onCompletePlayUpdate = onCompletePlayUpdate,
          )
        }

        // 6. Reliability, Backup & Support
        item(key = "sec_reliability_backup", contentType = "settings_section") {
          SettingsSectionCard(
            title = if (isAr) "الموثوقية، النسخ الاحتياطي والدعم" else "Reliability, Backup & Support",
            icon = Icons.Default.Shield,
          ) {
            AzanSelfCheckCard(
              diagnostics = batteryDiagnostics,
              isRtl = isAr,
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.BatteryChargingFull,
                contentDescription = null,
                tint = if (isBatteryUnrestricted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
              )
              Text(
                text = if (isBatteryUnrestricted) strings.batteryUnrestrictedLabel else strings.batteryOptimizedLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isBatteryUnrestricted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { DeviceCompatibilityHelper.openBatteryOptimizationSettings(context) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize(),
              ) {
                Text(if (isAr) "إعدادات البطارية" else "Battery", maxLines = 1)
              }
              Button(
                onClick = onOpenOptimizationGuide,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("settings_open_optimization_guide"),
              ) {
                Text(if (isAr) "دليل دقة الأذان" else "Azan Guide", maxLines = 1)
              }
            }

            if (!canExactAlarms) {
              OutlinedButton(
                onClick = { DeviceCompatibilityHelper.openExactAlarmSettings(context) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(if (isAr) "السماح بالمنبهات الدقيقة" else "Allow Exact Alarms")
              }
            }
            if (!canFullScreenIntent) {
              OutlinedButton(
                onClick = { DeviceCompatibilityHelper.openFullScreenIntentSettings(context) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(if (isAr) "السماح بشاشة الأذان الكاملة" else "Allow Full-Screen Azan")
              }
            }

            HorizontalDivider()
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = { exportBackupLauncher.launch("taha_azan_backup.json") },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("settings_export_backup_button"),
              ) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isAr) "تصدير نسخة" else "Export JSON", maxLines = 1)
              }
              OutlinedButton(
                onClick = { importBackupLauncher.launch(arrayOf("application/zip", "application/json", "*/*")) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("settings_import_backup_button"),
              ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isAr) "استعادة نسخة" else "Restore", maxLines = 1)
              }
            }

            FilledTonalButton(
              onClick = {
                scope.launch {
                  val repo = BackupRepository(context)
                  val path = repo.createBackup()
                  if (path != null) {
                    onNotifyStatus(
                      if (isAr) "تم إنشاء نسخة احتياطية مضغوطة (ZIP) بنجاح" else "ZIP backup created successfully"
                    )
                    repo.shareBackupZip(
                      file = File(path),
                      chooserTitle = if (isAr) "مشاركة النسخة الاحتياطية" else "Share Backup Archive",
                    )
                  } else {
                    onNotifyStatus(
                      if (isAr) "تعذر إنشاء النسخة الاحتياطية المضغوطة" else "Failed to create ZIP backup"
                    )
                  }
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_create_zip_backup_button"),
            ) {
              Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isAr) "نسخة احتياطية مضغوطة (ZIP)" else "Create Compressed Backup (ZIP)", maxLines = 1)
            }

            OutlinedButton(
              onClick = onOpenAboutAndPrivacy,
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_about_privacy_screen_button"),
            ) {
              Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isAr) "الخصوصية والتطبيق" else "Privacy & About", maxLines = 1)
            }

            OutlinedButton(
              onClick = {
                com.taha.azanquran.ui.components.PlayComplianceActions.contactSupport(context, isAr)
              },
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_contact_support_button"),
            ) {
              Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isAr) {
                  "الدعم الفني • ${com.taha.azanquran.ui.components.PlayComplianceActions.SUPPORT_EMAIL}"
                } else {
                  "Support • ${com.taha.azanquran.ui.components.PlayComplianceActions.SUPPORT_EMAIL}"
                },
                maxLines = 1,
              )
            }
          }
        }

        // 7. Additional Features (Analytics Opt-in & Monthly Prayer Schedule PDF Export)
        item(key = "sec_additional_features", contentType = "settings_section") {
          SettingsSectionCard(
            title = if (isAr) "ميزات إضافية" else "Additional Features",
            icon = Icons.Default.Add,
          ) {
            var floatingAthkarActive by remember { mutableStateOf(FloatingAthkarService.isRunning) }
            var hasOverlayPermission by remember {
              mutableStateOf(FloatingAthkarService.canDrawOverlays(context))
            }
            var showOverlayOptInDialog by remember { mutableStateOf(false) }
            val overlayLifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(overlayLifecycleOwner, context) {
              val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                  hasOverlayPermission = FloatingAthkarService.canDrawOverlays(context)
                  floatingAthkarActive = FloatingAthkarService.isRunning
                }
              }
              overlayLifecycleOwner.lifecycle.addObserver(observer)
              onDispose { overlayLifecycleOwner.lifecycle.removeObserver(observer) }
            }

            if (showOverlayOptInDialog) {
              AlertDialog(
                onDismissRequest = { showOverlayOptInDialog = false },
                title = {
                  Text(
                    if (isAr) "الأذكار العائمة (ميزة اختيارية)" else "Floating Athkar (Optional)",
                  )
                },
                text = {
                  Text(
                    if (isAr) {
                      "هذه الميزة اختيارية بالكامل. لإظهار نافذة الذكر الصغيرة فوق التطبيقات الأخرى، يلزم منح صلاحية «الظهور فوق التطبيقات» من إعدادات النظام."
                    } else {
                      "This feature is completely optional. To display a compact Dhikr card over other apps, please grant the Display Over Other Apps permission in system settings."
                    },
                  )
                },
                confirmButton = {
                  Button(
                    onClick = {
                      showOverlayOptInDialog = false
                      FloatingAthkarService.openOverlayPermissionSettings(context)
                      onNotifyStatus(
                        if (isAr) {
                          "يرجى منح إذن الظهور فوق التطبيقات ثم إعادة التفعيل"
                        } else {
                          "Please grant Overlay permission, then enable again"
                        }
                      )
                    },
                    modifier = Modifier.testTag("settings_overlay_confirm_button"),
                  ) {
                    Text(if (isAr) "فتح الإعدادات" else "Open Settings")
                  }
                },
                dismissButton = {
                  TextButton(
                    onClick = { showOverlayOptInDialog = false },
                    modifier = Modifier.testTag("settings_overlay_cancel_button"),
                  ) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                  }
                },
              )
            }

            SettingsSwitchRow(
              title = if (isAr) "الأذكار العائمة فوق التطبيقات (اختياري)" else "Floating Athkar Bubble (Optional)",
              subtitle = if (isAr) {
                if (hasOverlayPermission) {
                  "إظهار نافذة ذكر صغيرة قابلة للتحريك والإغلاق فوق الشاشة"
                } else {
                  "اختياري: لا يُطلب إذن الظهور فوق التطبيقات إلا عند التفعيل اليدوي"
                }
              } else {
                if (hasOverlayPermission) {
                  "Show a compact, draggable & dismissible Dhikr card on screen"
                } else {
                  "Optional: Overlay permission is only requested if you manually enable this"
                }
              },
              checked = floatingAthkarActive,
              onCheckedChange = { enabled ->
                if (enabled) {
                  if (FloatingAthkarService.canDrawOverlays(context)) {
                    val started = FloatingAthkarService.start(context)
                    floatingAthkarActive = started
                    onNotifyStatus(
                      if (started) {
                        if (isAr) "تم تفعيل الأذكار العائمة" else "Floating Athkar enabled"
                      } else {
                        if (isAr) "تعذر تشغيل الأذكار العائمة" else "Could not start Floating Athkar"
                      }
                    )
                  } else {
                    floatingAthkarActive = false
                    showOverlayOptInDialog = true
                  }
                } else {
                  FloatingAthkarService.stop(context)
                  floatingAthkarActive = false
                  onNotifyStatus(
                    if (isAr) "تم إيقاف الأذكار العائمة" else "Floating Athkar disabled"
                  )
                }
              },
              testTag = "settings_floating_athkar_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تحليلات الاستخدام المجهولة (اختياري)" else "Anonymous Usage Analytics (Optional)",
              subtitle = if (isAr) {
                "معطّلة افتراضياً • إرسال إحصاءات استخدام مجمّعة ومجهولة الهوية بدون بيانات شخصية"
              } else {
                "Off by default • Share aggregated, anonymous usage metrics without personal data"
              },
              checked = settings.analyticsEnabled,
              onCheckedChange = onAnalyticsToggle,
              testTag = "settings_analytics_switch",
            )
            SettingsSwitchRow(
              title = if (isAr) "تقارير الأعطال التقنية (اختياري)" else "Anonymous Crash Reports (Optional)",
              subtitle = if (isAr) {
                "معطّلة افتراضياً • إرسال تقارير أعطال تقنية بدون أي نصوص أو بيانات شخصية"
              } else {
                "Off by default • Send technical crash reports without personal data or user text"
              },
              checked = settings.crashlyticsEnabled,
              onCheckedChange = onCrashlyticsToggle,
              testTag = "settings_crashlytics_switch",
            )
            Button(
              onClick = {
                if (onGenerateSchedule != null) {
                  onGenerateSchedule()
                } else {
                  scope.launch {
                    val appContext = context.applicationContext
                    val generated = withContext(Dispatchers.IO) {
                      MonthlyScheduleShareHelper.generateCurrentMonthSchedulePdf(
                        context = appContext,
                        settings = settings,
                        strings = strings,
                      )
                    }
                    val shared = if (generated != null) {
                      MonthlyScheduleShareHelper.launchPdfShareChooser(
                        context = context,
                        pdf = generated,
                      )
                    } else {
                      false
                    }
                    onNotifyStatus(
                      if (shared) {
                        if (isAr) "تم تجهيز جدول مواقيت الشهر بصيغة PDF" else "Monthly prayer schedule PDF ready"
                      } else {
                        if (isAr) "تعذر إنشاء ملف PDF لجدول المواقيت" else "Failed to export monthly schedule PDF"
                      }
                    )
                  }
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_export_monthly_pdf_button"),
            ) {
              Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(if (isAr) "تصدير جدول مواقيت الشهر (PDF)" else "Export Monthly Prayer Schedule (PDF)")
            }
            var showSmartwatchBridgeSheet by remember { mutableStateOf(false) }
            if (onSyncWearOs != null) {
              OutlinedButton(
                onClick = { showSmartwatchBridgeSheet = true },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("settings_sync_wear_os_button"),
              ) {
                Icon(Icons.Default.Watch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  if (isAr) "الساعات الذكية و Wear OS (أي ساعة متصلة)" else "Smartwatch & Wear OS (Any Paired Watch)"
                )
              }
            }
            if (showSmartwatchBridgeSheet) {
              SmartwatchBridgeSheet(
                settings = settings,
                onMirrorToggle = onSmartwatchMirrorChange,
                onForceAllToggle = onSmartwatchForceAllChange,
                onSyncAllResult = { msg -> onNotifyStatus(msg) },
                onDismiss = { showSmartwatchBridgeSheet = false },
              )
            }
          }
        }

        if (onOpenClassicSettings != null) {
          item(key = "settings_classic_fallback", contentType = "footer") {
            ClassicSettingsFallbackFooter(
              isAr = isAr,
              onOpenClassicSettings = onOpenClassicSettings,
            )
          }
        }

        item(key = "settings_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(20.dp)) }
      }
      com.taha.azanquran.ui.components.TahaScrollToTopButton(
        visible = showScrollToTop,
        onClick = { scope.launch { listState.animateScrollToItem(0) } },
        contentDescription = strings.settingsTitle,
        testTag = "settings_scroll_top_button",
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp),
      )
    }
  }
  }

  if (showHomeCustomizationSheet) {
    HomeCustomizationBottomSheet(
      config = settings.homeLayoutConfig,
      isArabic = isAr,
      onConfigChange = onUpdateHomeLayoutConfig,
      onDismiss = { showHomeCustomizationSheet = false },
    )
  }

  if (showIqamaSettingsSheet) {
    IqamaSettingsBottomSheet(
      prefs = settings.iqamaPreferences,
      isArabic = isAr,
      onPrefsChange = onUpdateIqamaPreferences,
      onDismiss = { showIqamaSettingsSheet = false },
      primaryMosqueName = primaryMosque?.name,
      onImportFromPrimaryMosque = primaryMosque?.let { mosque ->
        {
          onUpdateIqamaPreferences(
            fromPrimaryMosque(
              fajr = mosque.fajrIqamah,
              dhuhr = mosque.dhuhrIqamah,
              asr = mosque.asrIqamah,
              maghrib = mosque.maghribIqamah,
              isha = mosque.ishaIqamah,
              notifyBefore5MinEnabled = settings.iqamaPreferences.notifyBefore5MinEnabled,
            ),
          )
        }
      },
    )
  }
}

@Composable
private fun ThemePalettePreviewCard(
  palette: ThemePalette,
  isSelected: Boolean,
  isDarkPreview: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isAr = LocalLayoutDirection.current == LayoutDirection.Rtl
  val previewScheme = remember(palette, isDarkPreview) { colorSchemeFor(palette, isDarkPreview) }
  val accents = remember(palette) { paletteAccentsFor(palette) }
  val activeOutlineColor by animateColorAsState(
    targetValue = if (isSelected) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    },
    animationSpec = tween(durationMillis = 220),
    label = "paletteBorder_${palette.name}",
  )
  val cardContainerColor by animateColorAsState(
    targetValue = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    },
    animationSpec = tween(durationMillis = 220),
    label = "paletteContainer_${palette.name}",
  )
  val borderWidth by animateDpAsState(
    targetValue = if (isSelected) 2.dp else 1.dp,
    animationSpec = tween(durationMillis = 200),
    label = "paletteBorderWidth_${palette.name}",
  )
  val heroStops = remember(accents, previewScheme) {
    val stops = if (accents.heroGradient.size >= 2) {
      accents.heroGradient
    } else {
      listOf(previewScheme.primary, previewScheme.secondary)
    }
    if (stops.size > 3) stops.take(3) else stops
  }
  val heroIsLight = remember(heroStops) { heroStops.first().luminance() > 0.5f }
  val heroTextColor = if (heroIsLight) previewScheme.onSurface else Color(0xFFFAF7F2)
  val heroAccentColor = if (heroIsLight) previewScheme.primary else accents.goldAccent

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = cardContainerColor,
    border = BorderStroke(borderWidth, activeOutlineColor),
    modifier = modifier
      .fillMaxHeight()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .minimumInteractiveComponentSize()
      .testTag("settings_palette_${palette.name.lowercase()}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(previewScheme.background)
          .border(
            width = 0.75.dp,
            color = previewScheme.outlineVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
          )
          .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.horizontalGradient(heroStops))
            .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isAr) "الفجر" else "Fajr",
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.SemiBold,
              fontSize = 10.sp,
            ),
            color = heroTextColor,
            maxLines = 1,
          )
          Text(
            text = "04:52",
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              fontFeatureSettings = "tnum",
            ),
            color = heroAccentColor,
            maxLines = 1,
          )
        }

        Surface(
          shape = RoundedCornerShape(7.dp),
          color = previewScheme.surface,
          border = BorderStroke(0.5.dp, previewScheme.outlineVariant.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 7.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              listOf(
                previewScheme.primary,
                accents.previewSecondary,
                accents.previewAccent,
              ).forEach { dotColor ->
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
                )
              }
            }
            Box(
              modifier = Modifier
                .width(24.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(previewScheme.onSurface.copy(alpha = 0.25f)),
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = if (isAr) palette.titleAr else palette.titleEn,
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
              fontSize = 12.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (isAr) palette.subtitleAr else palette.subtitleEn,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Box(
          modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(
              if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
            )
            .border(
              width = 1.5.dp,
              color = if (isSelected) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.outlineVariant
              },
              shape = CircleShape,
            ),
          contentAlignment = Alignment.Center,
        ) {
          if (isSelected) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = if (isAr) "مختار" else "Selected",
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(12.dp),
            )
          }
        }
      }
    }
  }
}

private val LocalIsRedesignSettings = compositionLocalOf { false }

@Composable
private fun SettingsThemeContainer(
  redesignTheme: Boolean,
  content: @Composable () -> Unit,
) {
  if (!redesignTheme) {
    CompositionLocalProvider(LocalIsRedesignSettings provides false, content = content)
    return
  }
  val redesignColorScheme = remember {
    darkColorScheme(
      primary = RedesignColors.goldBase,
      onPrimary = RedesignColors.bgDeep,
      primaryContainer = Color(0x2EC9A265),
      onPrimaryContainer = RedesignColors.goldBright,
      secondary = RedesignColors.goldSoft,
      onSecondary = RedesignColors.bgDeep,
      secondaryContainer = Color(0x1EC9A265),
      onSecondaryContainer = RedesignColors.goldText,
      tertiary = RedesignColors.goldDim,
      onTertiary = RedesignColors.bgDeep,
      background = RedesignColors.bgBase,
      onBackground = RedesignColors.textPrimary,
      surface = RedesignColors.bgMid,
      onSurface = RedesignColors.textSecondary,
      surfaceVariant = Color(0xFF121722),
      onSurfaceVariant = RedesignColors.textMuted,
      surfaceContainerLowest = RedesignColors.bgDeep,
      surfaceContainerLow = Color(0xFF090C14),
      surfaceContainer = Color(0xFF0D111A),
      surfaceContainerHigh = Color(0xFF121722),
      surfaceContainerHighest = Color(0xFF171D2B),
      outline = Color(0x29FFFFFF),
      outlineVariant = RedesignColors.borderHairline,
    )
  }
  val baseTypography = MaterialTheme.typography
  val redesignTypography = remember(baseTypography) {
    baseTypography.copy(
      titleLarge = baseTypography.titleLarge.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Bold,
        color = RedesignColors.textPrimary,
      ),
      titleMedium = baseTypography.titleMedium.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Bold,
        color = RedesignColors.goldSoft,
      ),
      titleSmall = baseTypography.titleSmall.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Medium,
        color = RedesignColors.textSecondary,
      ),
      bodyLarge = baseTypography.bodyLarge.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Normal,
        color = RedesignColors.textPrimary,
      ),
      bodyMedium = baseTypography.bodyMedium.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Normal,
        color = RedesignColors.textSecondary,
      ),
      bodySmall = baseTypography.bodySmall.copy(fontFamily = RedesignFonts.Tajawal, color = RedesignColors.textMuted),
      labelLarge = baseTypography.labelLarge.copy(fontFamily = RedesignFonts.Tajawal),
      labelMedium = baseTypography.labelMedium.copy(fontFamily = RedesignFonts.Tajawal),
      labelSmall = baseTypography.labelSmall.copy(fontFamily = RedesignFonts.Tajawal),
    )
  }
  val redesignShapes = remember {
    Shapes(
      extraSmall = RoundedCornerShape(6.dp),
      small = RoundedCornerShape(RedesignDimens.cardRadius),
      medium = RoundedCornerShape(RedesignDimens.cardRadius),
      large = RoundedCornerShape(RedesignDimens.cardRadius),
      extraLarge = RoundedCornerShape(12.dp),
    )
  }
  CompositionLocalProvider(LocalIsRedesignSettings provides true) {
    MaterialTheme(
      colorScheme = redesignColorScheme,
      typography = redesignTypography,
      shapes = redesignShapes,
      content = content,
    )
  }
}

@Composable
private fun RedesignSettingsHeaderBar(
  title: String,
  subtitle: String,
  showDivider: Boolean,
  onBack: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = RedesignDimens.screenPadHorizontal, vertical = RedesignDimens.sp10),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RedesignCircleBackButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button"))
      Spacer(Modifier.width(RedesignDimens.sp10))
      Text(text = title, style = RedesignType.h1, maxLines = 1)
    }
    Spacer(Modifier.height(RedesignDimens.sp2))
    Text(text = subtitle, style = RedesignType.h1Subtitle, maxLines = 1)
    if (showDivider) {
      Spacer(Modifier.height(RedesignDimens.sp6))
      HorizontalDivider(thickness = RedesignDimens.hairline, color = RedesignColors.borderHairline)
    }
  }
}

@Composable
private fun ClassicSettingsFallbackFooter(
  isAr: Boolean,
  onOpenClassicSettings: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    OutlinedButton(
      onClick = onOpenClassicSettings,
      shape = RoundedCornerShape(RedesignDimens.cardRadius),
      border = BorderStroke(RedesignDimens.hairline, RedesignColors.goldBase.copy(alpha = 0.5f)),
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .testTag("settings_open_classic_button"),
    ) {
      Text(
        text = if (isAr) "الإعدادات الكاملة (الواجهة القديمة)" else "Full Settings (Classic UI)",
        style = RedesignType.settingsRowTitle.copy(color = RedesignColors.goldSoft),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Text(
      text = if (isAr) {
        "طه أذان • الإصدار ${BuildConfig.VERSION_NAME}"
      } else {
        "Taha Azan • v${BuildConfig.VERSION_NAME}"
      },
      style = RedesignType.versionFooter,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  icon: ImageVector,
  content: @Composable () -> Unit,
) {
  val isRedesign = LocalIsRedesignSettings.current
  val cardShape = if (isRedesign) RoundedCornerShape(RedesignDimens.cardRadius) else RoundedCornerShape(20.dp)
  val cardColor = if (isRedesign) RedesignColors.surfaceCard else MaterialTheme.colorScheme.surfaceContainer
  val cardBorder = if (isRedesign) {
    BorderStroke(RedesignDimens.hairline, RedesignColors.borderHairline)
  } else {
    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
  }
  val titleColor = if (isRedesign) RedesignColors.goldSoft else MaterialTheme.colorScheme.primary
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = cardShape,
    colors = CardDefaults.cardColors(containerColor = cardColor),
    border = cardBorder,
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
        Icon(icon, contentDescription = null, tint = titleColor, modifier = Modifier.size(20.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = titleColor,
        )
      }
      content()
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
  subtitle: String? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
      if (!subtitle.isNullOrBlank()) {
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun AzanDiagnosticsSectionCard(
  settings: UserAppSettings,
  strings: com.taha.azanquran.localization.AppStrings,
  isAr: Boolean,
  canExactAlarms: Boolean,
  areNotificationsEnabled: Boolean,
  isBatteryUnrestricted: Boolean,
  onOpenBatterySettings: () -> Unit,
  onOpenExactAlarmSettings: () -> Unit,
  onOpenNotificationSettings: () -> Unit,
) {
  val fardPrayers = remember { PrayerName.entries.filter { it.isFard } }
  val nextTriggers = remember(settings) {
    val nowMillis = System.currentTimeMillis()
    val tz = java.util.TimeZone.getTimeZone(settings.activeCity.timeZoneId)
    val tomorrowCal = java.util.Calendar.getInstance(tz).apply {
      timeInMillis = nowMillis
      add(java.util.Calendar.DAY_OF_YEAR, 1)
    }
    val todaySched = com.taha.azanquran.domain.prayer.PrayerTimesCalculator.calculateDailySchedule(
      settings = settings,
      targetDate = java.util.Date(nowMillis),
    )
    val tomorrowSched = com.taha.azanquran.domain.prayer.PrayerTimesCalculator.calculateDailySchedule(
      settings = settings,
      targetDate = tomorrowCal.time,
    )
    val timeFmt = java.text.SimpleDateFormat(
      if (settings.use24Hour) "HH:mm" else "hh:mm a",
      if (isAr) java.util.Locale("ar") else java.util.Locale.US,
    ).apply { timeZone = tz }

    fardPrayers.map { prayer ->
      val cfg = settings.reminderConfigs[prayer]
        ?: com.taha.azanquran.domain.model.PrayerReminderConfig(prayer)
      if (!cfg.enabled) {
        prayer to (if (isAr) "معطّل" else "Disabled")
      } else {
        val shiftMillis = -(cfg.offsetMinutes * 60_000L)
        val todayEntry = todaySched.entries.firstOrNull { it.prayer == prayer }
        val tomorrowEntry = tomorrowSched.entries.firstOrNull { it.prayer == prayer }
        val todayTrigger = (todayEntry?.epochMillis ?: 0L) + shiftMillis
        val isToday = todayEntry != null && todayTrigger > nowMillis
        val targetMillis = if (isToday) {
          todayTrigger
        } else {
          (tomorrowEntry?.epochMillis ?: (todayTrigger + 86_400_000L)) + shiftMillis
        }
        val dayPrefix = if (isToday) {
          if (isAr) "اليوم" else "Today"
        } else {
          if (isAr) "غداً" else "Tomorrow"
        }
        prayer to "$dayPrefix • ${timeFmt.format(java.util.Date(targetMillis))}"
      }
    }
  }

  SettingsSectionCard(
    title = if (isAr) "تشخيص الأذان" else "Azan Diagnostics",
    icon = Icons.Default.Tune,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("settings_azan_diagnostics_section"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      DiagnosticsStatusRow(
        label = if (isAr) "المنبه الدقيق (Exact Alarm)" else "Exact Alarm Permission",
        value = if (canExactAlarms) {
          if (isAr) "مسموح" else "Allowed"
        } else {
          if (isAr) "غير مسموح" else "Not Allowed"
        },
        isHealthy = canExactAlarms,
        testTag = "diag_exact_alarm_status",
      )
      DiagnosticsStatusRow(
        label = if (isAr) "إشعارات التطبيق" else "App Notifications",
        value = if (areNotificationsEnabled) {
          if (isAr) "مسموحة" else "Enabled"
        } else {
          if (isAr) "مقفولة" else "Disabled"
        },
        isHealthy = areNotificationsEnabled,
        testTag = "diag_notifications_status",
      )
      DiagnosticsStatusRow(
        label = if (isAr) "الاستثناء من توفير البطارية" else "Battery Optimization Exemption",
        value = if (isBatteryUnrestricted) {
          if (isAr) "مستثنى" else "Exempt"
        } else {
          if (isAr) "غير مستثنى" else "Restricted"
        },
        isHealthy = isBatteryUnrestricted,
        testTag = "diag_battery_status",
      )

      HorizontalDivider()

      DiagnosticsInfoRow(
        label = if (isAr) "المدينة الحالية" else "Current City",
        value = "${settings.activeCity.name} (${settings.activeCity.country})",
      )
      DiagnosticsInfoRow(
        label = if (isAr) "طريقة الحساب" else "Calculation Method",
        value = settings.calculationMethod.localizedName(settings.language),
      )
      DiagnosticsInfoRow(
        label = if (isAr) "التوقيت الصيفي" else "Daylight Saving Time",
        value = if (settings.isSummerTimeActive) {
          if (isAr) "مفعّل (+1 ساعة)" else "Active (+1h)"
        } else {
          if (isAr) "غير مفعّل" else "Inactive"
        },
      )

      HorizontalDivider()

      Text(
        text = if (isAr) "التعديل اليدوي وميعاد التنبيه الجاي لكل صلاة" else "Manual Offsets & Next Alert Time",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )

      nextTriggers.forEach { (prayer, nextTimeLabel) ->
        val manualOffset = settings.manualOffsets[prayer] ?: 0
        val offsetText = "${if (manualOffset > 0) "+" else ""}$manualOffset ${if (isAr) "د" else "m"}"
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("diag_prayer_row_${prayer.name.lowercase()}"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${strings.prayerLabel(prayer)} ($offsetText)",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = nextTimeLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      Button(
        onClick = onOpenBatterySettings,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("settings_diagnostics_battery_button"),
      ) {
        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (isAr) "فتح إعدادات البطارية" else "Open Battery Settings", maxLines = 1)
      }

      if (!canExactAlarms && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        OutlinedButton(
          onClick = onOpenExactAlarmSettings,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("settings_diagnostics_exact_alarm_button"),
        ) {
          Text(if (isAr) "السماح بالمنبهات والتذكيرات" else "Allow Exact Alarms", maxLines = 1)
        }
      }

      if (!areNotificationsEnabled) {
        OutlinedButton(
          onClick = onOpenNotificationSettings,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("settings_diagnostics_notifications_button"),
        ) {
          Text(if (isAr) "فتح إعدادات الإشعارات" else "Open Notification Settings", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun DiagnosticsStatusRow(
  label: String,
  value: String,
  isHealthy: Boolean,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
      color = if (isHealthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
    )
  }
}

@Composable
private fun DiagnosticsInfoRow(
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

