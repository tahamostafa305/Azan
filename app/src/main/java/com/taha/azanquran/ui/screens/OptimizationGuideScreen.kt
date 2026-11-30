package com.taha.azanquran.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.OemGuideCopy
import com.taha.azanquran.localization.OptimizationGuideCopy
import com.taha.azanquran.localization.OptimizationScreenCopy
import com.taha.azanquran.notifications.BatteryOptimizationDiagnostics
import com.taha.azanquran.notifications.DeviceCompatibilityHelper
import com.taha.azanquran.notifications.OemManufacturerGroup
import com.taha.azanquran.ui.components.MultiPaneLayout

@Composable
fun OptimizationGuideScreen(
  language: AppLanguage,
  onBack: () -> Unit,
  diagnosticsOverride: BatteryOptimizationDiagnostics? = null,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val appStrings = LocalAppStrings.current
  val copy = remember(language) { OptimizationGuideCopy.screenCopy(language) }

  var liveDiagnostics by remember(diagnosticsOverride) {
    mutableStateOf(diagnosticsOverride ?: DeviceCompatibilityHelper.inspectBatteryDiagnostics(context))
  }
  val diagnostics = diagnosticsOverride ?: liveDiagnostics
  var selectedOemGroup by remember(diagnostics.oemGroup) {
    mutableStateOf(diagnostics.oemGroup)
  }

  DisposableEffect(lifecycleOwner, context, diagnosticsOverride) {
    if (diagnosticsOverride != null) {
      onDispose {}
    } else {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          liveDiagnostics = DeviceCompatibilityHelper.inspectBatteryDiagnostics(context)
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }
  }

  val refreshDiagnostics: () -> Unit = {
    if (diagnosticsOverride == null) {
      liveDiagnostics = DeviceCompatibilityHelper.inspectBatteryDiagnostics(context)
    }
  }

  val activeGuide = remember(selectedOemGroup, language) {
    OptimizationGuideCopy.oemGuide(selectedOemGroup, language)
  }

  MultiPaneLayout(
    maxTwoPaneWidth = 1140.dp,
    primaryWeight = 0.47f,
    secondaryWeight = 0.53f,
    showPaneDivider = true,
    header = {
      OptimizationGuideHeader(
        copy = copy,
        backContentDescription = appStrings.navPrayers,
        onBack = onBack,
        onRefresh = refreshDiagnostics,
      )
    },
    primaryPane = { paneModifier ->
      Column(
        modifier = paneModifier
          .verticalScroll(rememberScrollState())
          .testTag("optimization_guide_status_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OptimizationStatusHeroCard(
          diagnostics = diagnostics,
          copy = copy,
        )
        com.taha.azanquran.ui.components.LockScreenAzanTestCard(
          language = language,
        )
        OptimizationChecksCard(
          diagnostics = diagnostics,
          copy = copy,
          language = language,
        )
        OptimizationActionButtonsCard(
          diagnostics = diagnostics,
          selectedOemGroup = selectedOemGroup,
          copy = copy,
          language = language,
          onOpenBatterySettings = {
            DeviceCompatibilityHelper.openBatteryOptimizationSettings(context)
          },
          onOpenOemPowerSettings = {
            DeviceCompatibilityHelper.openOemPowerSettings(context, selectedOemGroup)
          },
          onOpenNotificationSettings = {
            DeviceCompatibilityHelper.openAppNotificationSettings(context)
          },
          onOpenExactAlarmSettings = {
            DeviceCompatibilityHelper.openExactAlarmSettings(context)
          },
          onOpenFullScreenIntentSettings = {
            DeviceCompatibilityHelper.openFullScreenIntentSettings(context)
          },
        )
        Spacer(Modifier.height(12.dp))
      }
    },
    secondaryPane = { paneModifier ->
      Column(
        modifier = paneModifier
          .verticalScroll(rememberScrollState())
          .testTag("optimization_guide_steps_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OemWhitelistingGuideCard(
          detectedOem = diagnostics.oemGroup,
          selectedOem = selectedOemGroup,
          activeGuide = activeGuide,
          language = language,
          copy = copy,
          onSelectOem = { selectedOemGroup = it },
        )
        WhyAzanNeedsWhitelistingCard(copy = copy)
        Spacer(Modifier.height(12.dp))
      }
    },
    singleColumnContent = { singleModifier ->
      val guideListState = rememberLazyListState()
      val scrollScope = rememberCoroutineScope()
      val showScrollToTop by remember(guideListState) {
        derivedStateOf { guideListState.firstVisibleItemIndex > 1 }
      }
      Box(modifier = singleModifier) {
      LazyColumn(
        state = guideListState,
        modifier = Modifier
          .fillMaxSize()
          .testTag("optimization_guide_single_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "opt_header", contentType = "header") {
          OptimizationGuideHeader(
            copy = copy,
            backContentDescription = appStrings.navPrayers,
            onBack = onBack,
            onRefresh = refreshDiagnostics,
          )
        }
        item(key = "opt_status_hero", contentType = "hero") {
          OptimizationStatusHeroCard(
            diagnostics = diagnostics,
            copy = copy,
          )
        }
        item(key = "opt_lockscreen_test", contentType = "lockscreen_test") {
          com.taha.azanquran.ui.components.LockScreenAzanTestCard(
            language = language,
          )
        }
        item(key = "opt_actions", contentType = "actions") {
          OptimizationActionButtonsCard(
            diagnostics = diagnostics,
            selectedOemGroup = selectedOemGroup,
            copy = copy,
            language = language,
            onOpenBatterySettings = {
              DeviceCompatibilityHelper.openBatteryOptimizationSettings(context)
            },
            onOpenOemPowerSettings = {
              DeviceCompatibilityHelper.openOemPowerSettings(context, selectedOemGroup)
            },
            onOpenNotificationSettings = {
              DeviceCompatibilityHelper.openAppNotificationSettings(context)
            },
            onOpenExactAlarmSettings = {
              DeviceCompatibilityHelper.openExactAlarmSettings(context)
            },
            onOpenFullScreenIntentSettings = {
              DeviceCompatibilityHelper.openFullScreenIntentSettings(context)
            },
          )
        }
        item(key = "opt_checks", contentType = "checks") {
          OptimizationChecksCard(
            diagnostics = diagnostics,
            copy = copy,
            language = language,
          )
        }
        item(key = "opt_oem_guide", contentType = "oem_guide") {
          OemWhitelistingGuideCard(
            detectedOem = diagnostics.oemGroup,
            selectedOem = selectedOemGroup,
            activeGuide = activeGuide,
            language = language,
            copy = copy,
            onSelectOem = { selectedOemGroup = it },
          )
        }
        item(key = "opt_why_card", contentType = "info") {
          WhyAzanNeedsWhitelistingCard(copy = copy)
        }
        item(key = "opt_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
      }
      com.taha.azanquran.ui.components.TahaScrollToTopButton(
        visible = showScrollToTop,
        onClick = { scrollScope.launch { guideListState.animateScrollToItem(0) } },
        contentDescription = copy.title,
        testTag = "optimization_scroll_top_button",
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp),
      )
      }
    },
  )
}

@Composable
private fun OptimizationGuideHeader(
  copy: OptimizationScreenCopy,
  backContentDescription: String,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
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
          .testTag("optimization_guide_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = backContentDescription,
        )
      }
      Spacer(Modifier.width(4.dp))
      Column {
        Text(
          text = copy.title,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.testTag("optimization_guide_title"),
        )
        Text(
          text = copy.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    IconButton(
      onClick = onRefresh,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("refresh_optimization_status_button"),
    ) {
      Icon(
        imageVector = Icons.Default.Refresh,
        contentDescription = copy.refreshStatusBtn,
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun OptimizationStatusHeroCard(
  diagnostics: BatteryOptimizationDiagnostics,
  copy: OptimizationScreenCopy,
) {
  val isRestricted = diagnostics.hasAnyRestriction
  val heroStartColor by animateColorAsState(
    targetValue = if (isRestricted) {
      MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
    } else {
      MaterialTheme.colorScheme.primaryContainer
    },
    label = "optHeroStartColor",
  )
  val heroEndColor by animateColorAsState(
    targetValue = if (isRestricted) {
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    } else {
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
    },
    label = "optHeroEndColor",
  )

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("optimization_status_hero_card"),
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(
      1.dp,
      if (isRestricted) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.linearGradient(colors = listOf(heroStartColor, heroEndColor)))
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = if (isRestricted) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
          } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
          },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (isRestricted) Icons.Default.BatteryAlert else Icons.Default.Shield,
              contentDescription = null,
              tint = if (isRestricted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (isRestricted) copy.actionNeededLabel else copy.passedLabel,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = if (isRestricted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("optimization_status_badge"),
            )
          }
        }

        Text(
          text = "${diagnostics.readinessPercent}%",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = if (isRestricted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("optimization_readiness_percent"),
        )
      }

      Text(
        text = if (isRestricted) copy.statusRestrictedTitle else copy.statusOptimalTitle,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
      )

      Text(
        text = if (isRestricted) copy.statusRestrictedSubtitle else copy.statusOptimalSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      LinearProgressIndicator(
        progress = { diagnostics.checksPassedCount.toFloat() / diagnostics.totalChecksCount.toFloat() },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(50)),
        color = if (isRestricted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.PhoneAndroid,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "${diagnostics.deviceDisplayName} • Android ${diagnostics.androidRelease.ifBlank { diagnostics.sdkInt.toString() }}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("optimization_device_info"),
        )
      }

      if (diagnostics.isPowerSaveModeActive) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("power_saver_active_banner"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.WarningAmber,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = copy.powerSaverActiveTitle,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.error,
              )
              Text(
                text = copy.powerSaverActiveBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (diagnostics.isBackgroundRestricted) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("background_restricted_banner"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.BatteryAlert,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = copy.backgroundRestrictedTitle,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.error,
              )
              Text(
                text = copy.backgroundRestrictedBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OptimizationChecksCard(
  diagnostics: BatteryOptimizationDiagnostics,
  copy: OptimizationScreenCopy,
  language: AppLanguage = AppLanguage.EN,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("optimization_checklist_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = copy.checksHeader,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )

      DiagnosticCheckRow(
        icon = Icons.Default.BatteryChargingFull,
        title = copy.checkBatteryExemptionTitle,
        passed = diagnostics.isIgnoringBatteryOptimizations,
        passedLabel = copy.passedLabel,
        actionLabel = copy.actionNeededLabel,
        tag = "check_battery_optimization",
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      DiagnosticCheckRow(
        icon = Icons.Default.BatteryAlert,
        title = copy.checkPowerSaverTitle,
        passed = !diagnostics.isPowerSaveModeActive,
        passedLabel = copy.passedLabel,
        actionLabel = copy.actionNeededLabel,
        tag = "check_power_save_mode",
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      DiagnosticCheckRow(
        icon = Icons.Default.Shield,
        title = copy.checkBackgroundActivityTitle,
        passed = !diagnostics.isBackgroundRestricted,
        passedLabel = copy.passedLabel,
        actionLabel = copy.actionNeededLabel,
        tag = "check_background_restriction",
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      DiagnosticCheckRow(
        icon = Icons.Default.NotificationsActive,
        title = copy.checkNotificationsTitle,
        passed = diagnostics.areNotificationsEnabled,
        passedLabel = copy.passedLabel,
        actionLabel = copy.actionNeededLabel,
        tag = "check_notifications_enabled",
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      DiagnosticCheckRow(
        icon = Icons.Default.Alarm,
        title = copy.checkExactAlarmsTitle,
        passed = diagnostics.canScheduleExactAlarms,
        passedLabel = copy.passedLabel,
        actionLabel = copy.actionNeededLabel,
        tag = "check_exact_alarms",
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      DiagnosticCheckRow(
        icon = Icons.Default.PhoneAndroid,
        title = if (isAr) "تنبيه الأذان بملء الشاشة (Android 14+)" else "Full-Screen Azan Intent (Android 14+)",
        passed = diagnostics.canUseFullScreenIntent,
        passedLabel = copy.passedLabel,
        actionLabel = copy.actionNeededLabel,
        tag = "check_full_screen_intent",
      )
    }
  }
}

@Composable
private fun DiagnosticCheckRow(
  icon: ImageVector,
  title: String,
  passed: Boolean,
  passedLabel: String,
  actionLabel: String,
  tag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    Surface(
      shape = RoundedCornerShape(50),
      color = if (passed) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.errorContainer
      },
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = if (passed) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
          contentDescription = null,
          tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = if (passed) passedLabel else actionLabel,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = if (passed) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onErrorContainer
          },
        )
      }
    }
  }
}

@Composable
private fun OptimizationActionButtonsCard(
  diagnostics: BatteryOptimizationDiagnostics,
  selectedOemGroup: OemManufacturerGroup,
  copy: OptimizationScreenCopy,
  language: AppLanguage = AppLanguage.EN,
  onOpenBatterySettings: () -> Unit,
  onOpenOemPowerSettings: () -> Unit,
  onOpenNotificationSettings: () -> Unit,
  onOpenExactAlarmSettings: () -> Unit,
  onOpenFullScreenIntentSettings: () -> Unit = {},
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("optimization_actions_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = onOpenBatterySettings,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("guide_open_battery_settings_button"),
      ) {
        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(copy.openBatterySettingsBtn)
      }

      if (selectedOemGroup != OemManufacturerGroup.GENERIC) {
        OutlinedButton(
          onClick = onOpenOemPowerSettings,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("guide_open_oem_settings_button"),
        ) {
          Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(copy.openOemPowerSettingsBtn)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpenNotificationSettings,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("guide_open_notifications_button"),
        ) {
          Text(copy.openNotificationsSettingsBtn, maxLines = 1)
        }
        if (!diagnostics.canScheduleExactAlarms) {
          OutlinedButton(
            onClick = onOpenExactAlarmSettings,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("guide_open_exact_alarm_button"),
          ) {
            Text(copy.openExactAlarmsBtn, maxLines = 1)
          }
        }
      }

      if (!diagnostics.canUseFullScreenIntent) {
        OutlinedButton(
          onClick = onOpenFullScreenIntentSettings,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("guide_open_fullscreen_intent_button"),
        ) {
          Text(
            if (isAr) "السماح بتنبيهات ملء الشاشة (Android 14+)" else "Allow Full-Screen Azan Intent (Android 14+)",
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OemWhitelistingGuideCard(
  detectedOem: OemManufacturerGroup,
  selectedOem: OemManufacturerGroup,
  activeGuide: OemGuideCopy,
  language: AppLanguage,
  copy: OptimizationScreenCopy,
  onSelectOem: (OemManufacturerGroup) -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("optimization_oem_guide_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = copy.guideSectionTitle,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OemManufacturerGroup.entries.forEach { group ->
          val chipGuide = remember(group, language) {
            OptimizationGuideCopy.oemGuide(group, language)
          }
          val isDetected = group == detectedOem
          FilterChip(
            selected = selectedOem == group,
            onClick = { onSelectOem(group) },
            label = {
              Text(
                text = if (isDetected) "${chipGuide.manufacturerLabel} • ${copy.detectedBadgeLabel}" else chipGuide.manufacturerLabel,
                maxLines = 1,
              )
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("oem_chip_${group.name.lowercase()}"),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "${activeGuide.manufacturerLabel} (${activeGuide.osEnvironmentName})",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("active_oem_guide_title"),
          )
          Text(
            text = activeGuide.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      activeGuide.steps.forEachIndexed { index, step ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("oem_step_${index + 1}"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimary,
              )
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = step.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WhyAzanNeedsWhitelistingCard(copy: OptimizationScreenCopy) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("optimization_why_azan_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = copy.whyAzanNeedsThisTitle,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
      Text(
        text = copy.whyAzanNeedsThisBody,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
      )
    }
  }
}
