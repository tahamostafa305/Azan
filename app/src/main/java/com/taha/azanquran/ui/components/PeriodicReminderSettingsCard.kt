package com.taha.azanquran.ui.components

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog
import com.taha.azanquran.domain.dhikr.PeriodicReminderMode
import com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
import kotlin.math.roundToInt
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.notifications.AzanNotificationHelper

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PeriodicReminderSettingsCard(
  language: AppLanguage,
  enabled: Boolean,
  mode: PeriodicReminderMode,
  intervalMinutes: Int,
  reciter: QuranReciter,
  onEnabledChange: (Boolean) -> Unit,
  onModeChange: (PeriodicReminderMode) -> Unit,
  onIntervalMinutesChange: (Int) -> Unit,
  onReciterChange: (QuranReciter) -> Unit,
  onTestNow: () -> Unit,
  activeStartMinutes: Int = PeriodicReminderScheduleWindow.DEFAULT_ACTIVE_START_MINUTES,
  activeEndMinutes: Int = PeriodicReminderScheduleWindow.DEFAULT_ACTIVE_END_MINUTES,
  sleepDndEnabled: Boolean = false,
  sleepStartMinutes: Int = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_START_MINUTES,
  sleepEndMinutes: Int = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_END_MINUTES,
  volumePercent: Int = PeriodicReminderScheduleWindow.DEFAULT_VOLUME_PERCENT,
  onSelectActiveWindow: ((Int, Int) -> Unit)? = null,
  onUpdateSleepDnd: ((Boolean, Int, Int) -> Unit)? = null,
  onVolumeChange: ((Int) -> Unit)? = null,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var isPreviewPlaying by remember { mutableStateOf(false) }
  var activeTimePickerTarget by remember { mutableStateOf<Triple<String, Int, (Int) -> Unit>?>(null) }

  activeTimePickerTarget?.let { (pickerTitle, initialMinutes, onConfirm) ->
    val pickerState = rememberTimePickerState(
      initialHour = (initialMinutes / 60).coerceIn(0, 23),
      initialMinute = (initialMinutes % 60).coerceIn(0, 59),
      is24Hour = true,
    )
    AlertDialog(
      onDismissRequest = { activeTimePickerTarget = null },
      title = { Text(pickerTitle, style = MaterialTheme.typography.titleMedium) },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        TextButton(
          onClick = {
            onConfirm(pickerState.hour * 60 + pickerState.minute)
            activeTimePickerTarget = null
          },
        ) {
          Text(if (isAr) "تأكيد" else "Confirm")
        }
      },
      dismissButton = {
        TextButton(onClick = { activeTimePickerTarget = null }) {
          Text(if (isAr) "إلغاء" else "Cancel")
        }
      },
    )
  }

  DisposableEffect(Unit) {
    onDispose {
      AzanNotificationHelper.stopPeriodicReminderAudio()
    }
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("periodic_reminder_settings_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (enabled) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
      },
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = if (isAr) {
                "تذكير دوري: صلِّ على محمد ﷺ أو آية"
              } else {
                "Periodic Salawat & Quran Reminder"
              },
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (isAr) {
                if (enabled) {
                  "مفعّل • ${PeriodicReminderCatalog.formatIntervalLabel(intervalMinutes, language)}"
                } else {
                  "اختياري • صلاة على النبي بصوت مشاري العفاسي أو تلاوة قارئ كل مدة تختارها"
                }
              } else {
                if (enabled) {
                  "Active • ${PeriodicReminderCatalog.formatIntervalLabel(intervalMinutes, language)}"
                } else {
                  "Optional • Salawat by Mishary Alafasy or recited Quran Ayah on your schedule"
                }
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
          checked = enabled,
          onCheckedChange = { next ->
            if (!next && isPreviewPlaying) {
              AzanNotificationHelper.stopPeriodicReminderAudio()
              isPreviewPlaying = false
            }
            onEnabledChange(next)
          },
          modifier = Modifier.testTag("periodic_reminder_switch"),
        )
      }

      AnimatedVisibility(visible = enabled) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          // 1. Mode Selection (Salawat Human Voice vs Quran Ayah Reciter vs Both)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.RecordVoiceOver,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (isAr) "نوع الرسالة الصوتية" else "Reminder Voice Content",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PeriodicReminderMode.entries.forEach { option ->
              val label = when (option) {
                PeriodicReminderMode.SALAWAT -> if (isAr) {
                  "صلِّ على محمد ﷺ (مشاري العفاسي)"
                } else {
                  "Salawat ﷺ (Mishary Alafasy)"
                }
                PeriodicReminderMode.QURAN_AYAH -> if (isAr) {
                  "آية قرآنية (بصوت قارئ)"
                } else {
                  "Quran Ayah (Reciter)"
                }
                PeriodicReminderMode.BOTH_ALTERNATING -> if (isAr) {
                  "الاثنان بالتناوب"
                } else {
                  "Both Alternating"
                }
              }
              FilterChip(
                selected = mode == option,
                onClick = { onModeChange(option) },
                label = { Text(label) },
                modifier = Modifier.testTag("periodic_mode_${option.key.lowercase()}"),
              )
            }
          }

          // 2. Interval Selection
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (isAr) "تظهر كل قد إيه؟" else "Repeat Every",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PeriodicReminderCatalog.supportedIntervalsMinutes.forEach { mins ->
              FilterChip(
                selected = intervalMinutes == mins,
                onClick = { onIntervalMinutesChange(mins) },
                label = {
                  Text(PeriodicReminderCatalog.shortIntervalChipLabel(mins, language))
                },
                modifier = Modifier.testTag("periodic_interval_$mins"),
              )
            }
          }

          // 3. Reciter Selector (shown when Quran Ayah is included)
          if (mode == PeriodicReminderMode.QURAN_AYAH || mode == PeriodicReminderMode.BOTH_ALTERNATING) {
            Text(
              text = if (isAr) "صوت القارئ للآيات القرآنية" else "Quran Ayah Reciter",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              QuranReciter.entries.forEach { option ->
                FilterChip(
                  selected = reciter == option,
                  onClick = { onReciterChange(option) },
                  label = {
                    Text(PeriodicReminderCatalog.reciterDisplayLabel(option, language))
                  },
                  modifier = Modifier.testTag("periodic_reciter_${option.name.lowercase()}"),
                )
              }
            }
          }

          Spacer(Modifier.height(2.dp))
          HorizontalDivider()

          // 3b. Active Time Window
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (isAr) "الوقت النشط" else "Active window",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            val fromTimeText = PeriodicReminderScheduleWindow.formatMinutesOfDay(activeStartMinutes, isAr)
            val toTimeText = PeriodicReminderScheduleWindow.formatMinutesOfDay(activeEndMinutes, isAr)
            FilterChip(
              selected = true,
              onClick = {
                activeTimePickerTarget = Triple(
                  if (isAr) "بداية وقت التذكير" else "Reminder Window Start",
                  activeStartMinutes,
                ) { nextStart ->
                  onSelectActiveWindow?.invoke(nextStart, activeEndMinutes)
                }
              },
              label = {
                Text(if (isAr) "من $fromTimeText" else "From $fromTimeText")
              },
              modifier = Modifier.testTag("periodic_window_from_btn"),
            )
            FilterChip(
              selected = true,
              onClick = {
                activeTimePickerTarget = Triple(
                  if (isAr) "نهاية وقت التذكير" else "Reminder Window End",
                  activeEndMinutes,
                ) { nextEnd ->
                  onSelectActiveWindow?.invoke(activeStartMinutes, nextEnd)
                }
              },
              label = {
                Text(if (isAr) "إلى $toTimeText" else "To $toTimeText")
              },
              modifier = Modifier.testTag("periodic_window_to_btn"),
            )
          }

          // 3c. Sleep Do Not Disturb
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Bedtime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = if (isAr) "عدم الإزعاج وقت النوم" else "Do not disturb during sleep",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
              checked = sleepDndEnabled,
              onCheckedChange = { next ->
                onUpdateSleepDnd?.invoke(next, sleepStartMinutes, sleepEndMinutes)
              },
              modifier = Modifier.testTag("periodic_sleep_dnd_switch"),
            )
          }

          if (sleepDndEnabled) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              val sleepStartText = PeriodicReminderScheduleWindow.formatMinutesOfDay(sleepStartMinutes, isAr)
              val sleepEndText = PeriodicReminderScheduleWindow.formatMinutesOfDay(sleepEndMinutes, isAr)
              FilterChip(
                selected = true,
                onClick = {
                  activeTimePickerTarget = Triple(
                    if (isAr) "بداية وقت النوم" else "Sleep Start",
                    sleepStartMinutes,
                  ) { nextSleepStart ->
                    onUpdateSleepDnd?.invoke(true, nextSleepStart, sleepEndMinutes)
                  }
                },
                label = {
                  Text(if (isAr) "بداية النوم $sleepStartText" else "Sleep start $sleepStartText")
                },
                modifier = Modifier.testTag("periodic_sleep_start_btn"),
              )
              FilterChip(
                selected = true,
                onClick = {
                  activeTimePickerTarget = Triple(
                    if (isAr) "نهاية وقت النوم" else "Sleep End",
                    sleepEndMinutes,
                  ) { nextSleepEnd ->
                    onUpdateSleepDnd?.invoke(true, sleepStartMinutes, nextSleepEnd)
                  }
                },
                label = {
                  Text(if (isAr) "نهاية النوم $sleepEndText" else "Sleep end $sleepEndText")
                },
                modifier = Modifier.testTag("periodic_sleep_end_btn"),
              )
            }
          }

          // 3d. Dedicated Reminder Volume Slider (0–100%, independent from Azan volume)
          var sliderVolumePercent by remember(volumePercent) {
            mutableIntStateOf(volumePercent.coerceIn(0, 100))
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = if (isAr) "مستوى صوت التذكير" else "Reminder Volume",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = "${sliderVolumePercent}%",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Slider(
            value = sliderVolumePercent / 100f,
            onValueChange = { fraction ->
              val nextPercent = (fraction * 100f).roundToInt().coerceIn(0, 100)
              if (nextPercent != sliderVolumePercent) {
                sliderVolumePercent = nextPercent
                onVolumeChange?.invoke(nextPercent)
              }
            },
            valueRange = 0f..1f,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("periodic_volume_slider"),
          )

          Spacer(Modifier.height(2.dp))

          // 4. Preview Voice + Test Notification Actions
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                if (isPreviewPlaying) {
                  AzanNotificationHelper.stopPeriodicReminderAudio()
                  isPreviewPlaying = false
                } else {
                  isPreviewPlaying = true
                  if (mode == PeriodicReminderMode.QURAN_AYAH) {
                    AzanNotificationHelper.previewPeriodicAyahVoice(
                      context = context,
                      ayah = PeriodicReminderCatalog.offlineFallbackAyah,
                      reciter = reciter,
                    ) {
                      isPreviewPlaying = false
                    }
                  } else {
                    AzanNotificationHelper.playSalawatHumanVoice(
                      context = context,
                      isUserPreview = true,
                      volumePercent = sliderVolumePercent,
                    ) {
                      isPreviewPlaying = false
                    }
                  }
                }
              },
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("periodic_preview_voice_button"),
            ) {
              Icon(
                imageVector = if (isPreviewPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = if (isPreviewPlaying) {
                  if (isAr) "إيقاف" else "Stop"
                } else {
                  if (isAr) "سماع الصوت" else "Preview"
                },
                maxLines = 1,
              )
            }

            FilledTonalButton(
              onClick = onTestNow,
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("periodic_test_alert_button"),
            ) {
              Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = if (isAr) "تجربة التنبيه" else "Test Alert",
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}
