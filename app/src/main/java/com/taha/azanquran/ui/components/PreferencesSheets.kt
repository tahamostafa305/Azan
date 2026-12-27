package com.taha.azanquran.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.taha.azanquran.audio.MuezzinSoundPackManager
import com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog
import com.taha.azanquran.domain.dhikr.PeriodicReminderMode
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.localization.EnhancementCopy
import com.taha.azanquran.localization.FastingEventsCopy
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.OptimizationGuideCopy
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.DeviceCompatibilityHelper
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerAlertCustomizationSheet(
  initialConfig: PrayerReminderConfig,
  onDismiss: () -> Unit,
  onSave: (PrayerReminderConfig) -> Unit,
  onTestAlert: ((PrayerReminderConfig) -> Unit)? = null,
  onTestPreReminder: ((PrayerReminderConfig) -> Unit)? = null,
  onTestIqamah: ((PrayerReminderConfig) -> Unit)? = null,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  var enabled by remember(initialConfig) { mutableStateOf(initialConfig.enabled) }
  var alertMode by remember(initialConfig) { mutableStateOf(initialConfig.alertMode) }
  var sound by remember(initialConfig) { mutableStateOf(initialConfig.sound) }
  var offsetMinutes by remember(initialConfig) { mutableIntStateOf(initialConfig.offsetMinutes) }
  var preAzanEnabled by remember(initialConfig) { mutableStateOf(initialConfig.preAzanEnabled) }
  var preAzanMinutes by remember(initialConfig) { mutableIntStateOf(initialConfig.preAzanMinutes.coerceIn(5, 30)) }
  var iqamaEnabled by remember(initialConfig) { mutableStateOf(initialConfig.iqamaEnabled) }
  var iqamaDelayMinutes by remember(initialConfig) { mutableIntStateOf(initialConfig.iqamaDelayMinutes.coerceIn(5, 30)) }
  var volumePercent by remember(initialConfig) { mutableIntStateOf(initialConfig.volumePercent.coerceIn(0, 100)) }
  var customSoundUri by remember(initialConfig) { mutableStateOf(initialConfig.customSoundUri) }
  var isPlayingPreview by remember { mutableStateOf(false) }
  var isPlayingTwoTakbeersPreview by remember { mutableStateOf(false) }
  var playingDownloadedPackId by remember { mutableStateOf<String?>(null) }
  val downloadedPacks = remember(context) { MuezzinSoundPackManager.listDownloadedPacks(context) }

  val customPrayerAudioLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      customSoundUri = uri.toString()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      AzanNotificationHelper.stopPreview()
    }
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
      Text(
        text = "${strings.customizeAlert} • ${strings.prayerLabel(initialConfig.prayerName)}",
        style = MaterialTheme.typography.headlineSmall,
      )
      Spacer(Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.alertEnabled, style = MaterialTheme.typography.titleMedium)
        Switch(
          checked = enabled,
          onCheckedChange = { enabled = it },
          modifier = Modifier.testTag("alert_enabled_switch"),
        )
      }

      Spacer(Modifier.height(14.dp))
      Text(strings.alertModeLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
      Spacer(Modifier.height(8.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AlertMode.entries.forEach { mode ->
          FilterChip(
            selected = alertMode == mode,
            onClick = {
              if (alertMode != mode) {
                AzanNotificationHelper.stopPreview()
                isPlayingPreview = false
                isPlayingTwoTakbeersPreview = false
              }
              alertMode = mode
            },
            label = { Text(strings.alertModeLabel(mode)) },
            modifier = Modifier.testTag("alert_mode_${mode.key.lowercase()}"),
          )
        }
      }

      if (alertMode == AlertMode.FULL_ADHAN || alertMode == AlertMode.SOFT_CHIME) {
        Spacer(Modifier.height(16.dp))
        val isArSheet = strings.save == "حفظ"
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (volumePercent == 0) {
                Icons.AutoMirrored.Filled.VolumeOff
              } else {
                Icons.AutoMirrored.Filled.VolumeUp
              },
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = if (isArSheet) "مستوى صوت الأذان" else "Azan Volume",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "$volumePercent%",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("prayer_volume_value"),
            )
          }
        }
        Slider(
          value = volumePercent.toFloat(),
          onValueChange = { raw ->
            val updated = raw.roundToInt().coerceIn(0, 100)
            volumePercent = updated
            if (isPlayingPreview || isPlayingTwoTakbeersPreview) {
              AzanNotificationHelper.updatePreviewVolume(updated)
            }
          },
          valueRange = 0f..100f,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_volume_slider"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(25, 50, 75, 100).forEach { preset ->
            FilterChip(
              selected = volumePercent == preset,
              onClick = {
                volumePercent = preset
                if (isPlayingPreview || isPlayingTwoTakbeersPreview) {
                  AzanNotificationHelper.updatePreviewVolume(preset)
                }
              },
              label = { Text("$preset%") },
              modifier = Modifier.testTag("prayer_volume_preset_$preset"),
            )
          }
        }

        if (alertMode == AlertMode.SOFT_CHIME) {
          Spacer(Modifier.height(14.dp))
          Card(
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.modeSoftChime,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = strings.soundMetaLabel(AdhanSound.TWO_TAKBEERS),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.width(8.dp))
              FilledTonalButton(
                onClick = {
                  if (isPlayingTwoTakbeersPreview) {
                    AzanNotificationHelper.stopPreview()
                    isPlayingTwoTakbeersPreview = false
                  } else {
                    isPlayingPreview = false
                    isPlayingTwoTakbeersPreview = true
                    AzanNotificationHelper.previewSound(
                      context = context,
                      sound = AdhanSound.TWO_TAKBEERS,
                      volumePercent = volumePercent,
                    ) {
                      isPlayingTwoTakbeersPreview = false
                    }
                  }
                },
                modifier = Modifier.testTag("preview_two_takbeers_button"),
              ) {
                Icon(
                  imageVector = if (isPlayingTwoTakbeersPreview) Icons.Default.Stop else Icons.Default.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (isPlayingTwoTakbeersPreview) strings.stopSound else strings.previewSound,
                  maxLines = 1,
                )
              }
            }
          }
        } else {
          Spacer(Modifier.height(14.dp))
          Text(strings.adhanSoundLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.height(6.dp))
          val selectedDownloadedPackUri = downloadedPacks
            .firstOrNull { MuezzinSoundPackManager.fileUriFor(it) == customSoundUri }
            ?.let { MuezzinSoundPackManager.fileUriFor(it) }
          AdhanSound.entries.forEach { option ->
            val isBundledSelected = sound == option && selectedDownloadedPackUri == null
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  sound = option
                  if (selectedDownloadedPackUri != null) {
                    customSoundUri = null
                  }
                }
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                RadioButton(
                  selected = isBundledSelected,
                  onClick = {
                    sound = option
                    if (selectedDownloadedPackUri != null) {
                      customSoundUri = null
                    }
                  },
                )
                Spacer(Modifier.width(6.dp))
                Column {
                  Text(strings.soundLabel(option), style = MaterialTheme.typography.bodyLarge)
                  Text(
                    text = strings.soundMetaLabel(option),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              IconButton(
                onClick = {
                  if (isPlayingPreview && playingDownloadedPackId == null && sound == option) {
                    AzanNotificationHelper.stopPreview()
                    isPlayingPreview = false
                  } else {
                    sound = option
                    if (selectedDownloadedPackUri != null) {
                      customSoundUri = null
                    }
                    isPlayingTwoTakbeersPreview = false
                    playingDownloadedPackId = null
                    isPlayingPreview = true
                    AzanNotificationHelper.previewSound(
                      context = context,
                      sound = option,
                      volumePercent = volumePercent,
                    ) {
                      isPlayingPreview = false
                    }
                  }
                },
                modifier = Modifier.testTag("preview_sound_${option.key.lowercase()}"),
              ) {
                Icon(
                  imageVector = if (isPlayingPreview && playingDownloadedPackId == null && sound == option) Icons.Default.Stop else Icons.Default.PlayArrow,
                  contentDescription = if (isPlayingPreview && playingDownloadedPackId == null && sound == option) strings.stopSound else strings.previewSound,
                  tint = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }

          if (downloadedPacks.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
              text = if (isArSheet) "أصوات المؤذنين المحمّلة" else "Downloaded Muezzin Packs",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            downloadedPacks.forEach { pack ->
              val packUri = MuezzinSoundPackManager.fileUriFor(pack)
              val isPackSelected = customSoundUri == packUri
              val isPackPlaying = isPlayingPreview && playingDownloadedPackId == pack.id
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { customSoundUri = packUri }
                  .padding(vertical = 6.dp)
                  .testTag("downloaded_pack_option_${pack.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  RadioButton(
                    selected = isPackSelected,
                    onClick = { customSoundUri = packUri },
                  )
                  Spacer(Modifier.width(6.dp))
                  Column {
                    Text(
                      text = if (isArSheet) pack.nameAr else pack.nameEn,
                      style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                      text = "${pack.muezzinNameAr} • ${MuezzinSoundPackManager.formatFileSize(pack.sizeBytes, isArabic = isArSheet)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                IconButton(
                  onClick = {
                    if (isPackPlaying) {
                      AzanNotificationHelper.stopPreview()
                      isPlayingPreview = false
                      playingDownloadedPackId = null
                    } else {
                      customSoundUri = packUri
                      isPlayingTwoTakbeersPreview = false
                      playingDownloadedPackId = pack.id
                      isPlayingPreview = true
                      AzanNotificationHelper.previewCustomUri(
                        context = context,
                        uriString = packUri,
                        volumePercent = volumePercent,
                      ) {
                        isPlayingPreview = false
                        playingDownloadedPackId = null
                      }
                    }
                  },
                  modifier = Modifier.testTag("preview_downloaded_pack_${pack.id}"),
                ) {
                  Icon(
                    imageVector = if (isPackPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isPackPlaying) strings.stopSound else strings.previewSound,
                    tint = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilledTonalButton(
              onClick = { customPrayerAudioLauncher.launch(arrayOf("audio/*")) },
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("prayer_pick_custom_sound_button"),
            ) {
              Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (!customSoundUri.isNullOrBlank()) {
                  if (isArSheet) "تغيير الصوت المخصص لهذه الصلاة" else "Change Custom Audio"
                } else {
                  if (isArSheet) "اختيار ملف صوتي مخصص لهذه الصلاة" else "Pick Custom Audio File"
                },
                maxLines = 1,
              )
            }
            if (!customSoundUri.isNullOrBlank()) {
              IconButton(
                onClick = {
                  val uriStr = customSoundUri ?: return@IconButton
                  if (isPlayingPreview) {
                    AzanNotificationHelper.stopPreview()
                    isPlayingPreview = false
                  } else {
                    isPlayingTwoTakbeersPreview = false
                    isPlayingPreview = true
                    AzanNotificationHelper.previewCustomUri(
                      context = context,
                      uriString = uriStr,
                      volumePercent = volumePercent,
                    ) {
                      isPlayingPreview = false
                    }
                  }
                },
                modifier = Modifier.testTag("prayer_preview_custom_sound_button"),
              ) {
                Icon(
                  imageVector = if (isPlayingPreview) Icons.Default.Stop else Icons.Default.PlayArrow,
                  contentDescription = if (isArSheet) "معاينة الصوت المخصص" else "Preview custom audio",
                  tint = MaterialTheme.colorScheme.secondary,
                )
              }
              IconButton(
                onClick = {
                  AzanNotificationHelper.stopPreview()
                  isPlayingPreview = false
                  customSoundUri = null
                },
                modifier = Modifier.testTag("prayer_clear_custom_sound_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteOutline,
                  contentDescription = if (isArSheet) "إزالة الصوت المخصص" else "Clear custom audio",
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))
      Text(strings.reminderOffset, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
      Spacer(Modifier.height(8.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0, 5, 10, 15, 30).forEach { mins ->
          val label = if (mins == 0) strings.atPrayerTime else "$mins ${strings.minutesBefore}"
          FilterChip(
            selected = offsetMinutes == mins,
            onClick = { offsetMinutes = mins },
            label = { Text(label) },
          )
        }
      }

      Spacer(Modifier.height(14.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.preReminder15mToggleLabel,
          style = MaterialTheme.typography.bodyLarge,
          modifier = Modifier.weight(1f),
        )
        Switch(
          checked = preAzanEnabled,
          onCheckedChange = { preAzanEnabled = it },
          modifier = Modifier.testTag("prayer_pre_azan_switch"),
        )
      }
      if (preAzanEnabled) {
        Spacer(Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(5, 10, 15, 20, 30).forEach { mins ->
            FilterChip(
              selected = preAzanMinutes == mins,
              onClick = { preAzanMinutes = mins },
              label = { Text("$mins ${strings.minutesBefore}") },
              modifier = Modifier.testTag("prayer_pre_azan_min_$mins"),
            )
          }
        }
      }

      if (initialConfig.prayerName.isFard) {
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.iqamah15mToggleLabel,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = iqamaEnabled,
            onCheckedChange = { iqamaEnabled = it },
            modifier = Modifier.testTag("prayer_iqama_switch"),
          )
        }
        if (iqamaEnabled) {
          Spacer(Modifier.height(4.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(5, 10, 15, 20, 30).forEach { mins ->
              FilterChip(
                selected = iqamaDelayMinutes == mins,
                onClick = { iqamaDelayMinutes = mins },
                label = { Text("+${mins}m") },
                modifier = Modifier.testTag("prayer_iqama_min_$mins"),
              )
            }
          }
        }
      }

      val draftConfig = initialConfig.copy(
        enabled = enabled,
        alertMode = alertMode,
        sound = sound,
        offsetMinutes = offsetMinutes,
        preAzanEnabled = preAzanEnabled,
        preAzanMinutes = preAzanMinutes,
        iqamaEnabled = iqamaEnabled,
        iqamaDelayMinutes = iqamaDelayMinutes,
        volumePercent = volumePercent,
        customSoundUri = customSoundUri?.takeIf { it.isNotBlank() },
      )

      if (onTestAlert != null) {
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
          onClick = { onTestAlert(draftConfig) },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("test_prayer_alert_button"),
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(strings.testAlertLabel)
        }
      }

      if (onTestPreReminder != null || (onTestIqamah != null && initialConfig.prayerName.isFard)) {
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (onTestPreReminder != null) {
            OutlinedButton(
              onClick = { onTestPreReminder(draftConfig) },
              modifier = Modifier
                .weight(1f)
                .testTag("test_pre_reminder_button"),
            ) {
              Text(strings.testPreReminderLabel, maxLines = 1)
            }
          }
          if (onTestIqamah != null && initialConfig.prayerName.isFard) {
            OutlinedButton(
              onClick = { onTestIqamah(draftConfig) },
              modifier = Modifier
                .weight(1f)
                .testTag("test_iqamah_button"),
            ) {
              Text(strings.testIqamahLabel, maxLines = 1)
            }
          }
        }
      }

      Spacer(Modifier.height(18.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text(strings.cancel)
        }
        Button(
          onClick = { onSave(draftConfig) },
          modifier = Modifier.weight(1f).testTag("save_alert_button"),
        ) {
          Text(strings.save)
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
fun LanguageSelectorDialog(
  selectedLanguage: AppLanguage,
  onSelect: (AppLanguage) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.languageLabel) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        AppLanguage.entries.forEach { lang ->
          ListItem(
            headlineContent = { Text(lang.nativeName) },
            trailingContent = {
              if (lang == selectedLanguage) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              }
            },
            modifier = Modifier
              .clickable {
                onSelect(lang)
                onDismiss()
              }
              .testTag("lang_option_${lang.code}"),
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CalculationAndSettingsDialog(
  selectedMethod: CalculationMethod,
  selectedAsr: AsrJuristic,
  selectedTheme: ThemeMode,
  use24Hour: Boolean,
  isSummerTimeActive: Boolean = false,
  manualOffsets: Map<PrayerName, Int> = emptyMap(),
  flipToSilenceEnabled: Boolean = true,
  fadeInAzanEnabled: Boolean = true,
  autoSilentDuringPrayer: Boolean = false,
  silentDurationMinutes: Int = 20,
  preReminder15mEnabled: Boolean = true,
  preReminderMinutes: Int = 15,
  preReminderVolumePercent: Int = 100,
  useFajrTathweebPreAlert: Boolean = false,
  iqamah15mEnabled: Boolean = true,
  iqamahDelayMinutes: Int = 15,
  iqamahVolumePercent: Int = 100,
  selectedLanguage: AppLanguage = AppLanguage.EN,
  morningAthkarEnabled: Boolean = true,
  morningAthkarHour: Int = 7,
  morningAthkarMinute: Int = 0,
  eveningAthkarEnabled: Boolean = true,
  eveningAthkarHour: Int = 17,
  eveningAthkarMinute: Int = 0,
  highLatitudeRule: HighLatitudeRuleOption = HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT,
  ongoingCountdownEnabled: Boolean = true,
  fullScreenAzanEnabled: Boolean = false,
  fridayKahfReminderEnabled: Boolean = true,
  tahajjudReminderEnabled: Boolean = false,
  customAzanUri: String? = null,
  hijriDayAdjustment: Int = 0,
  dailyInspirationEnabled: Boolean = true,
  periodicReminderEnabled: Boolean = true,
  periodicReminderMode: PeriodicReminderMode = PeriodicReminderMode.SALAWAT,
  periodicReminderIntervalMinutes: Int = PeriodicReminderCatalog.DEFAULT_INTERVAL_MINUTES,
  periodicReminderReciter: QuranReciter = QuranReciter.ALAFASY,
  onMethodChange: (CalculationMethod) -> Unit,
  onAsrChange: (AsrJuristic) -> Unit,
  onThemeChange: (ThemeMode) -> Unit,
  onUse24HourChange: (Boolean) -> Unit,
  onSummerTimeChange: (Boolean) -> Unit = {},
  onManualOffsetChange: (PrayerName, Int) -> Unit = { _, _ -> },
  onKhushuChange: (Boolean, Boolean, Boolean, Int) -> Unit = { _, _, _, _ -> },
  onPreReminder15mChange: (Boolean) -> Unit = {},
  onPreReminderMinutesChange: (Int) -> Unit = {},
  onPreReminderVolumeChange: (Int) -> Unit = {},
  onUseFajrTathweebChange: (Boolean) -> Unit = {},
  onIqamah15mChange: (Boolean) -> Unit = {},
  onIqamahDelayMinutesChange: (Int) -> Unit = {},
  onIqamahVolumeChange: (Int) -> Unit = {},
  onMorningAthkarChange: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
  onEveningAthkarChange: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
  onHighLatitudeRuleChange: (HighLatitudeRuleOption) -> Unit = {},
  onOngoingCountdownChange: (Boolean) -> Unit = {},
  onFullScreenAzanChange: (Boolean) -> Unit = {},
  onFridayKahfChange: (Boolean) -> Unit = {},
  onTahajjudChange: (Boolean) -> Unit = {},
  onCustomAzanUriChange: (String?) -> Unit = {},
  onHijriDayAdjustmentChange: (Int) -> Unit = {},
  onDailyInspirationChange: (Boolean) -> Unit = {},
  onPeriodicReminderEnabledChange: (Boolean) -> Unit = {},
  onPeriodicReminderModeChange: (PeriodicReminderMode) -> Unit = {},
  onPeriodicReminderIntervalChange: (Int) -> Unit = {},
  onPeriodicReminderReciterChange: (QuranReciter) -> Unit = {},
  onTestPeriodicReminder: () -> Unit = {},
  onNotifyStatus: (String) -> Unit = {},
  onOpenOptimizationGuide: (() -> Unit)? = null,
  onOpenAboutAndPrivacy: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val guideCopy = remember(selectedLanguage) { OptimizationGuideCopy.screenCopy(selectedLanguage) }
  val fastingEventsCopy = remember(selectedLanguage) { FastingEventsCopy.forLanguage(selectedLanguage) }
  val enhancementCopy = remember(selectedLanguage) { EnhancementCopy.forLanguage(selectedLanguage) }
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val oemGroup = remember { DeviceCompatibilityHelper.detectOemGroup() }
  var isBatteryUnrestricted by remember {
    mutableStateOf(DeviceCompatibilityHelper.isIgnoringBatteryOptimizations(context))
  }
  var hasDndAccess by remember {
    mutableStateOf(AutoSilentDndManager.hasNotificationPolicyAccess(context))
  }
  var canExactAlarms by remember {
    mutableStateOf(DeviceCompatibilityHelper.canScheduleExactAlarms(context))
  }
  var canFullScreenIntent by remember {
    mutableStateOf(DeviceCompatibilityHelper.canUseFullScreenIntent(context))
  }
  var athkarPickerTarget by remember { mutableStateOf<String?>(null) }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        isBatteryUnrestricted = DeviceCompatibilityHelper.isIgnoringBatteryOptimizations(context)
        hasDndAccess = AutoSilentDndManager.hasNotificationPolicyAccess(context)
        canExactAlarms = DeviceCompatibilityHelper.canScheduleExactAlarms(context)
        canFullScreenIntent = DeviceCompatibilityHelper.canUseFullScreenIntent(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.settingsTitle) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(strings.darkMode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ThemeMode.entries.forEach { mode ->
            val label = when (mode) {
              ThemeMode.SYSTEM -> strings.systemTheme
              ThemeMode.LIGHT -> strings.lightMode
              ThemeMode.DARK -> strings.darkMode
            }
            FilterChip(
              selected = selectedTheme == mode,
              onClick = { onThemeChange(mode) },
              label = { Text(label) },
              modifier = Modifier.testTag("theme_chip_${mode.key.lowercase()}"),
            )
          }
        }

        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.timeFormat24h, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
          Switch(checked = use24Hour, onCheckedChange = onUse24HourChange)
        }

        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.summerTimeLabel, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
          Switch(
            checked = isSummerTimeActive,
            onCheckedChange = onSummerTimeChange,
            modifier = Modifier.testTag("summer_time_switch"),
          )
        }

        val isArSettings = selectedLanguage == AppLanguage.AR || selectedLanguage == AppLanguage.UR
        val hijriPreview = remember(hijriDayAdjustment, selectedLanguage) {
          val cal = java.util.Calendar.getInstance()
          com.taha.azanquran.domain.prayer.PrayerTimesCalculator.toHijriDateString(
            year = cal.get(java.util.Calendar.YEAR),
            month = cal.get(java.util.Calendar.MONTH) + 1,
            day = cal.get(java.util.Calendar.DAY_OF_MONTH),
            language = selectedLanguage,
            hijriDayAdjustment = hijriDayAdjustment,
          )
        }
        Spacer(Modifier.height(10.dp))
        Text(
          text = if (isArSettings) "تعديل التاريخ الهجري (± يومين)" else "Hijri Date Adjustment (±2 days)",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = hijriPreview,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("hijri_adjustment_preview"),
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(-2, -1, 0, 1, 2).forEach { delta ->
            val label = when {
              delta > 0 -> "+$delta"
              else -> delta.toString()
            }
            FilterChip(
              selected = hijriDayAdjustment == delta,
              onClick = { onHijriDayAdjustmentChange(delta) },
              label = { Text(label) },
              modifier = Modifier.testTag("hijri_adjust_${delta}"),
            )
          }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(strings.asrMethod, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        AsrJuristic.entries.forEach { asr ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onAsrChange(asr) }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(selected = selectedAsr == asr, onClick = { onAsrChange(asr) })
            Spacer(Modifier.width(4.dp))
            Text(if (asr == AsrJuristic.STANDARD) strings.standardShafii else strings.hanafi)
          }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(strings.calculationMethod, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        CalculationMethod.entries.forEach { method ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onMethodChange(method) }
              .padding(vertical = 4.dp)
              .testTag("method_option_${method.key.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(selected = selectedMethod == method, onClick = { onMethodChange(method) })
            Spacer(Modifier.width(4.dp))
            Column {
              Text(method.localizedName(selectedLanguage), style = MaterialTheme.typography.bodyLarge)
              val isArSheet = selectedLanguage == AppLanguage.AR || selectedLanguage == AppLanguage.UR
              val anglesLabel = if (isArSheet) {
                val ishaText = method.ishaMinutesAfterMaghrib?.let { "$it د بعد المغرب" } ?: "${method.ishaAngle}°"
                "الفجر ${method.fajrAngle}° • العشاء $ishaText"
              } else {
                "Fajr ${method.fajrAngle}° • Isha ${method.ishaMinutesAfterMaghrib?.let { "$it min" } ?: "${method.ishaAngle}°"}"
              }
              Text(
                anglesLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(strings.manualOffsetsLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        PrayerName.entries.forEach { prayer ->
          val offset = manualOffsets[prayer] ?: 0
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.prayerLabel(prayer), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { onManualOffsetChange(prayer, (offset - 1).coerceIn(-30, 30)) },
                modifier = Modifier.size(48.dp).testTag("offset_minus_${prayer.key.lowercase()}"),
              ) {
                Icon(Icons.Default.Remove, contentDescription = "-1 min")
              }
              Text(
                text = if (offset > 0) "+${offset}m" else "${offset}m",
                style = MaterialTheme.typography.labelLarge,
              )
              IconButton(
                onClick = { onManualOffsetChange(prayer, (offset + 1).coerceIn(-30, 30)) },
                modifier = Modifier.size(48.dp).testTag("offset_plus_${prayer.key.lowercase()}"),
              ) {
                Icon(Icons.Default.Add, contentDescription = "+1 min")
              }
            }
          }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(strings.khushuSectionLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.fadeInAzanLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Switch(
            checked = fadeInAzanEnabled,
            onCheckedChange = { onKhushuChange(flipToSilenceEnabled, it, autoSilentDuringPrayer, silentDurationMinutes) },
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.flipToSilenceLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Switch(
            checked = flipToSilenceEnabled,
            onCheckedChange = { onKhushuChange(it, fadeInAzanEnabled, autoSilentDuringPrayer, silentDurationMinutes) },
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.autoSilentLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Switch(
            checked = autoSilentDuringPrayer,
            onCheckedChange = { onKhushuChange(flipToSilenceEnabled, fadeInAzanEnabled, it, silentDurationMinutes) },
            modifier = Modifier.testTag("auto_silent_switch"),
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = fastingEventsCopy.silentDurationLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(15, 20, 25, 30).forEach { mins ->
            FilterChip(
              selected = silentDurationMinutes == mins,
              onClick = {
                onKhushuChange(flipToSilenceEnabled, fadeInAzanEnabled, autoSilentDuringPrayer, mins)
              },
              label = { Text("$mins ${fastingEventsCopy.minutesUnit}") },
              modifier = Modifier.testTag("auto_silent_duration_$mins"),
            )
          }
        }
        Spacer(Modifier.height(8.dp))
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dnd_permission_card"),
          colors = CardDefaults.cardColors(
            containerColor = if (hasDndAccess) {
              MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
              MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
            },
          ),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.DoNotDisturbOn,
                contentDescription = fastingEventsCopy.dndSectionTitle,
                tint = if (hasDndAccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = fastingEventsCopy.dndSectionTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = if (hasDndAccess) fastingEventsCopy.dndAccessGranted else fastingEventsCopy.dndAccessMissing,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasDndAccess) {
              OutlinedButton(
                onClick = { AutoSilentDndManager.openDndPolicySettings(context) },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("grant_dnd_access_button"),
              ) {
                Text(fastingEventsCopy.grantDndAccessButton)
              }
            }
          }
        }
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.preReminder15mToggleLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Switch(
            checked = preReminder15mEnabled,
            onCheckedChange = onPreReminder15mChange,
            modifier = Modifier.testTag("pre_reminder_15m_switch"),
          )
        }
        if (preReminder15mEnabled) {
          Text(
            text = fastingEventsCopy.preAzanLeadLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(4.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(5, 10, 15, 20, 30).forEach { mins ->
              FilterChip(
                selected = preReminderMinutes == mins,
                onClick = { onPreReminderMinutesChange(mins) },
                label = { Text("$mins ${fastingEventsCopy.minutesUnit}") },
                modifier = Modifier.testTag("pre_reminder_min_$mins"),
              )
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.iqamah15mToggleLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Switch(
            checked = iqamah15mEnabled,
            onCheckedChange = onIqamah15mChange,
            modifier = Modifier.testTag("iqamah_15m_switch"),
          )
        }
        if (iqamah15mEnabled) {
          Text(
            text = fastingEventsCopy.iqamaDelayLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(4.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(5, 10, 15, 20, 30).forEach { mins ->
              FilterChip(
                selected = iqamahDelayMinutes == mins,
                onClick = { onIqamahDelayMinutesChange(mins) },
                label = { Text("+${mins} ${fastingEventsCopy.minutesUnit}") },
                modifier = Modifier.testTag("iqamah_delay_min_$mins"),
              )
            }
          }
        }
        Spacer(Modifier.height(10.dp))
        ReminderVolumeControlsCard(
          language = selectedLanguage,
          preReminderVolumePercent = preReminderVolumePercent,
          iqamahVolumePercent = iqamahVolumePercent,
          useFajrTathweebPreAlert = useFajrTathweebPreAlert,
          onPreReminderVolumeChange = onPreReminderVolumeChange,
          onIqamahVolumeChange = onIqamahVolumeChange,
          onUseFajrTathweebChange = onUseFajrTathweebChange,
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(
          text = enhancementCopy.athkarRemindersSectionTitle,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = enhancementCopy.morningAthkarLabel,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = { athkarPickerTarget = "MORNING" },
            enabled = morningAthkarEnabled,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("morning_athkar_time_button"),
          ) {
            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(String.format(Locale.US, "%02d:%02d", morningAthkarHour, morningAthkarMinute))
          }
          Spacer(Modifier.width(8.dp))
          Switch(
            checked = morningAthkarEnabled,
            onCheckedChange = { onMorningAthkarChange(it, morningAthkarHour, morningAthkarMinute) },
            modifier = Modifier.testTag("morning_athkar_switch"),
          )
        }
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = enhancementCopy.eveningAthkarLabel,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = { athkarPickerTarget = "EVENING" },
            enabled = eveningAthkarEnabled,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("evening_athkar_time_button"),
          ) {
            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(String.format(Locale.US, "%02d:%02d", eveningAthkarHour, eveningAthkarMinute))
          }
          Spacer(Modifier.width(8.dp))
          Switch(
            checked = eveningAthkarEnabled,
            onCheckedChange = { onEveningAthkarChange(it, eveningAthkarHour, eveningAthkarMinute) },
            modifier = Modifier.testTag("evening_athkar_switch"),
          )
        }
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (selectedLanguage == AppLanguage.AR || selectedLanguage == AppLanguage.UR) {
              "إشعار آية وحديث اليوم (8:30 ص)"
            } else {
              "Daily Ayah & Hadith reminder (8:30 AM)"
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = dailyInspirationEnabled,
            onCheckedChange = onDailyInspirationChange,
            modifier = Modifier.testTag("daily_inspiration_switch"),
          )
        }

        Spacer(Modifier.height(10.dp))
        PeriodicReminderSettingsCard(
          language = selectedLanguage,
          enabled = periodicReminderEnabled,
          mode = periodicReminderMode,
          intervalMinutes = periodicReminderIntervalMinutes,
          reciter = periodicReminderReciter,
          onEnabledChange = onPeriodicReminderEnabledChange,
          onModeChange = onPeriodicReminderModeChange,
          onIntervalMinutesChange = onPeriodicReminderIntervalChange,
          onReciterChange = onPeriodicReminderReciterChange,
          onTestNow = onTestPeriodicReminder,
        )

        AdvancedPrayerAndBackupSettings(
          language = selectedLanguage,
          highLatitudeRule = highLatitudeRule,
          ongoingCountdownEnabled = ongoingCountdownEnabled,
          fullScreenAzanEnabled = fullScreenAzanEnabled,
          fridayKahfReminderEnabled = fridayKahfReminderEnabled,
          tahajjudReminderEnabled = tahajjudReminderEnabled,
          customAzanUri = customAzanUri,
          onHighLatitudeRuleChange = onHighLatitudeRuleChange,
          onOngoingCountdownChange = onOngoingCountdownChange,
          onFullScreenAzanChange = onFullScreenAzanChange,
          onFridayKahfChange = onFridayKahfChange,
          onTahajjudChange = onTahajjudChange,
          onCustomAzanUriChange = onCustomAzanUriChange,
          onNotifyStatus = onNotifyStatus,
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(
          text = strings.notificationReliabilityLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("battery_reliability_card"),
          colors = CardDefaults.cardColors(
            containerColor = if (isBatteryUnrestricted) {
              MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
              MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            },
          ),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.BatteryChargingFull,
                contentDescription = null,
                tint = if (isBatteryUnrestricted) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.error
                },
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (isBatteryUnrestricted) {
                  strings.batteryUnrestrictedLabel
                } else {
                  strings.batteryOptimizedLabel
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (isBatteryUnrestricted) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.error
                },
                modifier = Modifier.testTag("battery_status_text"),
              )
            }
            Text(
              text = strings.oemBatteryTip(oemGroup),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = { DeviceCompatibilityHelper.openBatteryOptimizationSettings(context) },
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("open_battery_settings_button"),
            ) {
              Text(strings.openBatterySettingsLabel)
            }
            if (!canExactAlarms) {
              OutlinedButton(
                onClick = { DeviceCompatibilityHelper.openExactAlarmSettings(context) },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("settings_exact_alarm_button"),
              ) {
                Text(
                  if (selectedLanguage == AppLanguage.AR || selectedLanguage == AppLanguage.UR) {
                    "السماح بالمنبهات الدقيقة (Android 12+)"
                  } else {
                    "Allow Exact Alarms (Android 12+)"
                  },
                )
              }
            }
            if (!canFullScreenIntent) {
              OutlinedButton(
                onClick = { DeviceCompatibilityHelper.openFullScreenIntentSettings(context) },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("settings_fullscreen_intent_button"),
              ) {
                Text(
                  if (selectedLanguage == AppLanguage.AR || selectedLanguage == AppLanguage.UR) {
                    "السماح بشاشة الأذان الكاملة (Android 14+)"
                  } else {
                    "Allow Full-Screen Azan (Android 14+)"
                  },
                )
              }
            }
            if (onOpenOptimizationGuide != null) {
              Button(
                onClick = {
                  onDismiss()
                  onOpenOptimizationGuide()
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("open_optimization_guide_button"),
              ) {
                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(guideCopy.openGuideFromSettingsLabel)
              }
            }
          }
        }

        if (onOpenAboutAndPrivacy != null) {
          Spacer(Modifier.height(10.dp))
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenAboutAndPrivacy()
            },
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("settings_about_privacy_button"),
          ) {
            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              if (selectedLanguage == AppLanguage.AR || selectedLanguage == AppLanguage.UR) {
                "عن التطبيق، سياسة الخصوصية، والتقييم"
              } else {
                "About, Privacy Policy & Rate App"
              },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) { Text(strings.save) }
    },
  )

  val targetPeriod = athkarPickerTarget
  if (targetPeriod != null) {
    val isMorning = targetPeriod == "MORNING"
    val timePickerState = rememberTimePickerState(
      initialHour = if (isMorning) morningAthkarHour else eveningAthkarHour,
      initialMinute = if (isMorning) morningAthkarMinute else eveningAthkarMinute,
      is24Hour = use24Hour,
    )
    AlertDialog(
      onDismissRequest = { athkarPickerTarget = null },
      modifier = Modifier.testTag("athkar_time_picker_dialog"),
      title = {
        Text(
          text = "${enhancementCopy.pickTimeTitle} • ${if (isMorning) enhancementCopy.morningAthkarLabel else enhancementCopy.eveningAthkarLabel}",
        )
      },
      text = {
        TimePicker(state = timePickerState)
      },
      dismissButton = {
        TextButton(onClick = { athkarPickerTarget = null }) {
          Text(strings.cancel)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (isMorning) {
              onMorningAthkarChange(morningAthkarEnabled, timePickerState.hour, timePickerState.minute)
            } else {
              onEveningAthkarChange(eveningAthkarEnabled, timePickerState.hour, timePickerState.minute)
            }
            athkarPickerTarget = null
          },
          modifier = Modifier.testTag("athkar_time_picker_confirm"),
        ) {
          Text(enhancementCopy.confirmTimeLabel)
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerVoicesStudioSheet(
  activeDefaultSound: AdhanSound,
  onApplyToAll: (AdhanSound) -> Unit,
  onDismiss: () -> Unit,
  onOpenSoundPacks: (() -> Unit)? = null,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  var selectedSound by remember(activeDefaultSound) { mutableStateOf(activeDefaultSound) }
  var playingSound by remember { mutableStateOf<AdhanSound?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      AzanNotificationHelper.stopPreview()
    }
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
      Text(
        text = strings.prayerVoicesTitle,
        style = MaterialTheme.typography.headlineSmall,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = strings.prayerVoicesSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(14.dp))

      AdhanSound.entries.forEach { option ->
        val isPreviewing = playingSound == option
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { selectedSound = option }
            .padding(vertical = 6.dp)
            .testTag("studio_voice_row_${option.key.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            RadioButton(selected = selectedSound == option, onClick = { selectedSound = option })
            Spacer(Modifier.width(8.dp))
            Column {
              Text(
                text = strings.soundLabel(option),
                style = MaterialTheme.typography.bodyLarge,
              )
              Text(
                text = strings.soundMetaLabel(option),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(
            onClick = {
              if (isPreviewing) {
                AzanNotificationHelper.stopPreview()
                playingSound = null
              } else {
                selectedSound = option
                playingSound = option
                AzanNotificationHelper.previewSound(context, option) {
                  playingSound = null
                }
              }
            },
            modifier = Modifier.testTag("studio_preview_${option.key.lowercase()}"),
          ) {
            Icon(
              imageVector = if (isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
              contentDescription = if (isPreviewing) strings.stopSound else strings.previewSound,
              tint = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }

      if (onOpenSoundPacks != null) {
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = {
            onDismiss()
            onOpenSoundPacks()
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_open_sound_packs_button"),
        ) {
          Text(
            text = if (strings.settingsTitle == "الإعدادات") {
              "تنزيل حزم أذان إضافية"
            } else {
              "Download extra Adhan sound packs"
            },
          )
        }
      }

      Spacer(Modifier.height(18.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text(strings.cancel)
        }
        Button(
          onClick = { onApplyToAll(selectedSound) },
          modifier = Modifier
            .weight(1.4f)
            .testTag("apply_voice_all_button"),
        ) {
          Text(strings.applyToAllPrayers)
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

