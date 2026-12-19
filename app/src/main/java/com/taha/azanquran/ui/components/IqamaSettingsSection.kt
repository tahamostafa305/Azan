package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.IqamaMode
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.PrayerIqamaConfig
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IqamaSettingsBottomSheet(
  prefs: IqamaPreferences,
  isArabic: Boolean,
  onPrefsChange: (IqamaPreferences) -> Unit,
  onDismiss: () -> Unit,
  primaryMosqueName: String? = null,
  onImportFromPrimaryMosque: (() -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    IqamaSettingsContent(
      prefs = prefs,
      isArabic = isArabic,
      onPrefsChange = onPrefsChange,
      onDismiss = onDismiss,
      primaryMosqueName = primaryMosqueName,
      onImportFromPrimaryMosque = onImportFromPrimaryMosque,
    )
  }
}

@Composable
fun IqamaSettingsContent(
  prefs: IqamaPreferences,
  isArabic: Boolean,
  onPrefsChange: (IqamaPreferences) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  primaryMosqueName: String? = null,
  onImportFromPrimaryMosque: (() -> Unit)? = null,
) {
  val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
  var pickerPrayer by remember { mutableStateOf<PrayerName?>(null) }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    Column(
      modifier = modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 20.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "أوقات الإقامة" else "Iqama Schedule",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (isArabic) {
              "خصّص وقت الإقامة لكل صلاة (بعد الأذان أو وقت ثابت)"
            } else {
              "Configure Iqama per prayer (after Azan or fixed time)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = if (isArabic) "إغلاق" else "Close",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (onImportFromPrimaryMosque != null) {
        val importLabel = if (isArabic) {
          "استيراد من المسجد المفضّل"
        } else {
          "Import from Primary Mosque"
        }
        OutlinedButton(
          onClick = onImportFromPrimaryMosque,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Mosque,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = importLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          if (!primaryMosqueName.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "• $primaryMosqueName",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Top switch: Light 5-min pre-Iqama reminder (off by default)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isArabic) {
                "إشعار خفيف قبل الإقامة بـ 5 دقائق"
              } else {
                "Light reminder 5 min before Iqama"
              },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (isArabic) {
                "مستقل تماماً عن منبه الأذان ولا يؤثر عليه"
              } else {
                "Completely independent from Azan alarms"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = prefs.notifyBefore5MinEnabled,
            onCheckedChange = { enabled ->
              onPrefsChange(prefs.copy(notifyBefore5MinEnabled = enabled))
            },
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Per-prayer rows for the 5 Fard prayers
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IqamaPreferences.FIVE_PRAYERS.forEach { prayer ->
          val cfg = prefs.configFor(prayer)
          PrayerIqamaCard(
            prayer = prayer,
            config = cfg,
            isArabic = isArabic,
            onConfigChange = { updated ->
              onPrefsChange(prefs.withPrayerConfig(prayer, updated))
            },
            onOpenTimePicker = { pickerPrayer = prayer },
          )
        }
      }
    }
  }

  val activePickerPrayer = pickerPrayer
  if (activePickerPrayer != null) {
    val currentCfg = prefs.configFor(activePickerPrayer)
    FixedIqamaTimePickerDialog(
      prayer = activePickerPrayer,
      initialHour = currentCfg.fixedHour,
      initialMinute = currentCfg.fixedMinute,
      isArabic = isArabic,
      onConfirm = { hour, minute ->
        onPrefsChange(
          prefs.withPrayerConfig(
            activePickerPrayer,
            currentCfg.copy(
              mode = IqamaMode.FIXED_TIME,
              fixedHour = hour,
              fixedMinute = minute,
            ),
          ),
        )
        pickerPrayer = null
      },
      onDismiss = { pickerPrayer = null },
    )
  }
}

@Composable
private fun PrayerIqamaCard(
  prayer: PrayerName,
  config: PrayerIqamaConfig,
  isArabic: Boolean,
  onConfigChange: (PrayerIqamaConfig) -> Unit,
  onOpenTimePicker: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = iqamaPrayerTitle(prayer, isArabic),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (config.mode != IqamaMode.OFF) {
          Text(
            text = when (config.mode) {
              IqamaMode.AFTER_AZAN -> if (isArabic) {
                "+${config.offsetMinutes} دقيقة"
              } else {
                "+${config.offsetMinutes} min"
              }
              IqamaMode.FIXED_TIME -> config.formattedFixedTime()
              IqamaMode.OFF -> ""
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      // Segmented / Chip mode selector
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = config.mode == IqamaMode.OFF,
          onClick = { onConfigChange(config.copy(mode = IqamaMode.OFF)) },
          label = {
            Text(
              text = if (isArabic) "مفيش (إيقاف)" else "Off",
              style = MaterialTheme.typography.labelMedium,
            )
          },
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = config.mode == IqamaMode.AFTER_AZAN,
          onClick = { onConfigChange(config.copy(mode = IqamaMode.AFTER_AZAN)) },
          label = {
            Text(
              text = if (isArabic) "بعد الأذان" else "After Azan",
              style = MaterialTheme.typography.labelMedium,
            )
          },
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = config.mode == IqamaMode.FIXED_TIME,
          onClick = { onConfigChange(config.copy(mode = IqamaMode.FIXED_TIME)) },
          label = {
            Text(
              text = if (isArabic) "وقت ثابت" else "Fixed Time",
              style = MaterialTheme.typography.labelMedium,
            )
          },
          modifier = Modifier.weight(1f),
        )
      }

      when (config.mode) {
        IqamaMode.OFF -> Unit
        IqamaMode.AFTER_AZAN -> {
          val clamped = config.offsetMinutes.coerceIn(5, 60)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(
                onClick = {
                  onConfigChange(config.copy(offsetMinutes = (clamped - 1).coerceAtLeast(5)))
                },
                enabled = clamped > 5,
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Remove,
                  contentDescription = if (isArabic) "إنقاص" else "Decrease",
                )
              }
              Text(
                text = if (isArabic) {
                  "بعد الأذان بـ $clamped دقيقة"
                } else {
                  "$clamped min after Azan"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              IconButton(
                onClick = {
                  onConfigChange(config.copy(offsetMinutes = (clamped + 1).coerceAtMost(60)))
                },
                enabled = clamped < 60,
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = if (isArabic) "زيادة" else "Increase",
                )
              }
            }
            Slider(
              value = clamped.toFloat(),
              onValueChange = { value ->
                onConfigChange(config.copy(offsetMinutes = value.roundToInt().coerceIn(5, 60)))
              },
              valueRange = 5f..60f,
              steps = 10,
            )
          }
        }
        IqamaMode.FIXED_TIME -> {
          Surface(
            onClick = onOpenTimePicker,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isArabic) {
                  "وقت الإقامة الثابت: ${config.formattedFixedTime()}"
                } else {
                  "Fixed Iqama Time: ${config.formattedFixedTime()}"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FixedIqamaTimePickerDialog(
  prayer: PrayerName,
  initialHour: Int,
  initialMinute: Int,
  isArabic: Boolean,
  onConfirm: (hour: Int, minute: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var hour by remember(initialHour) { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
  var minute by remember(initialMinute) { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (isArabic) {
          "وقت إقامة ${iqamaPrayerTitle(prayer, true)}"
        } else {
          "${iqamaPrayerTitle(prayer, false)} Fixed Iqama Time"
        },
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Hour stepper
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = if (isArabic) "الساعة" else "Hour",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          IconButton(onClick = { hour = (hour + 1) % 24 }) {
            Icon(Icons.Default.Add, contentDescription = null)
          }
          Text(
            text = String.format(Locale.US, "%02d", hour),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          IconButton(onClick = { hour = (hour + 23) % 24 }) {
            Icon(Icons.Default.Remove, contentDescription = null)
          }
        }

        Text(
          text = ":",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )

        // Minute stepper
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = if (isArabic) "الدقيقة" else "Minute",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          IconButton(onClick = { minute = (minute + 5) % 60 }) {
            Icon(Icons.Default.Add, contentDescription = null)
          }
          Text(
            text = String.format(Locale.US, "%02d", minute),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          IconButton(onClick = { minute = (minute + 55) % 60 }) {
            Icon(Icons.Default.Remove, contentDescription = null)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(hour, minute) }) {
        Text(text = if (isArabic) "حفظ" else "Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = if (isArabic) "إلغاء" else "Cancel")
      }
    },
  )
}

internal fun iqamaPrayerTitle(prayer: PrayerName, isArabic: Boolean): String = when (prayer) {
  PrayerName.FAJR -> if (isArabic) "الفجر" else "Fajr"
  PrayerName.DHUHR -> if (isArabic) "الظهر" else "Dhuhr"
  PrayerName.ASR -> if (isArabic) "العصر" else "Asr"
  PrayerName.MAGHRIB -> if (isArabic) "المغرب" else "Maghrib"
  PrayerName.ISHA -> if (isArabic) "العشاء" else "Isha"
  PrayerName.SUNRISE -> if (isArabic) "الشروق" else "Sunrise"
}
