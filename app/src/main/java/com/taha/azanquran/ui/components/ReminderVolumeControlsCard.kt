package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.notifications.AzanNotificationHelper
import kotlin.math.roundToInt

private data class ReminderVolumeCopy(
  val sectionTitle: String,
  val preVolumeLabel: String,
  val preVoicesHint: String,
  val fajrTathweebTitle: String,
  val fajrTathweebSubtitle: String,
  val iqamahVolumeLabel: String,
  val previewIqamahButton: String,
  val stopPreviewLabel: String,
  val mutedLabel: String,
)

private fun reminderVolumeCopyFor(language: AppLanguage): ReminderVolumeCopy = when (language) {
  AppLanguage.AR -> ReminderVolumeCopy(
    sectionTitle = "درجة صوت التذكير قبل وبعد الصلاة",
    preVolumeLabel = "صوت التذكير قبل الصلاة",
    preVoicesHint = "معاينة صوت تذكير كل صلاة قبل الأذان (اقتربت صلاة...):",
    fajrTathweebTitle = "صوت التثويب قبل الفجر (الصلاة خير من النوم)",
    fajrTathweebSubtitle = "تشغيل نغمة «الصلاة خير من النوم» قبل الفجر بدلاً من «اقتربت صلاة الفجر»",
    iqamahVolumeLabel = "صوت التذكير بعد الصلاة (الإقامة)",
    previewIqamahButton = "معاينة صوت الإقامة (حي على الصلاة)",
    stopPreviewLabel = "إيقاف المعاينة",
    mutedLabel = "صامت",
  )
  AppLanguage.UR -> ReminderVolumeCopy(
    sectionTitle = "نماز سے پہلے اور بعد کی یاددہانی کی آواز",
    preVolumeLabel = "نماز سے پہلے یاددہانی کی آواز",
    preVoicesHint = "ہر نماز سے پہلے کی آواز سنیں:",
    fajrTathweebTitle = "فجر سے پہلے تثویب کی آواز (الصلاۃ خیر من النوم)",
    fajrTathweebSubtitle = "فجر سے پہلے تثویب کی خصوصی آواز چلائیں",
    iqamahVolumeLabel = "نماز کے بعد (اقامت) کی آواز",
    previewIqamahButton = "اقامت کی آواز سنیں",
    stopPreviewLabel = "آواز روکیں",
    mutedLabel = "خاموش",
  )
  AppLanguage.TR -> ReminderVolumeCopy(
    sectionTitle = "Namaz Öncesi ve Sonrası Hatırlatma Sesi",
    preVolumeLabel = "Namaz Öncesi Hatırlatma Sesi",
    preVoicesHint = "Her vakit için namaz öncesi sesli hatırlatmayı dinle:",
    fajrTathweebTitle = "İmsak / Sabah Özel Uyanış Sesi",
    fajrTathweebSubtitle = "Sabah namazı öncesinde özel uyandırma kaydını kullan",
    iqamahVolumeLabel = "Namaz Sonrası (İkamet) Sesi",
    previewIqamahButton = "İkamet Sesini Dinle",
    stopPreviewLabel = "Durdur",
    mutedLabel = "Sessiz",
  )
  AppLanguage.ID -> ReminderVolumeCopy(
    sectionTitle = "Volume Pengingat Sebelum & Sesudah Salat",
    preVolumeLabel = "Volume Pengingat Sebelum Salat",
    preVoicesHint = "Pratinjau suara pengingat tiap waktu salat:",
    fajrTathweebTitle = "Nada Khusus Sebelum Subuh",
    fajrTathweebSubtitle = "Gunakan rekaman bangun Subuh sebelum azan Subuh",
    iqamahVolumeLabel = "Volume Pengingat Sesudah Salat (Iqamah)",
    previewIqamahButton = "Pratinjau Suara Iqamah",
    stopPreviewLabel = "Hentikan",
    mutedLabel = "Senyap",
  )
  AppLanguage.MS -> ReminderVolumeCopy(
    sectionTitle = "Kelantangan Peringatan Sebelum & Selepas Solat",
    preVolumeLabel = "Kelantangan Peringatan Sebelum Solat",
    preVoicesHint = "Pratonton suara peringatan setiap waktu solat:",
    fajrTathweebTitle = "Nada Khas Sebelum Subuh",
    fajrTathweebSubtitle = "Gunakan rakaman bangkit Subuh sebelum azan Subuh",
    iqamahVolumeLabel = "Kelantangan Peringatan Selepas Solat (Iqamah)",
    previewIqamahButton = "Pratonton Suara Iqamah",
    stopPreviewLabel = "Hentikan",
    mutedLabel = "Senyap",
  )
  AppLanguage.BN -> ReminderVolumeCopy(
    sectionTitle = "নামাজের আগে ও পরের অনুস্মারক ভলিউম",
    preVolumeLabel = "নামাজের আগের অনুস্মারক ভলিউম",
    preVoicesHint = "প্রতিটি নামাজের পূর্ববর্তী কণ্ঠস্বর শুনুন:",
    fajrTathweebTitle = "ফজরের বিশেষ জাগরণ ধ্বনি",
    fajrTathweebSubtitle = "ফজরের আগে বিশেষ জাগরণ ধ্বনি ব্যবহার করুন",
    iqamahVolumeLabel = "নামাজের পরের (ইকামত) ভলিউম",
    previewIqamahButton = "ইকামত ধ্বনি শুনুন",
    stopPreviewLabel = "বন্ধ করুন",
    mutedLabel = "নীরব",
  )
  AppLanguage.FR -> ReminderVolumeCopy(
    sectionTitle = "Volume des rappels avant et après la prière",
    preVolumeLabel = "Volume du rappel avant la prière",
    preVoicesHint = "Écouter l'annonce vocale avant chaque prière :",
    fajrTathweebTitle = "Annonce spéciale avant le Fajr",
    fajrTathweebSubtitle = "Jouer le rappel d'éveil du Fajr avant l'Adhan",
    iqamahVolumeLabel = "Volume du rappel après la prière (Iqamah)",
    previewIqamahButton = "Écouter le son de l'Iqamah",
    stopPreviewLabel = "Arrêter",
    mutedLabel = "Muet",
  )
  AppLanguage.DE -> ReminderVolumeCopy(
    sectionTitle = "Lautstärke für Vor- & Nach-Gebets-Erinnerung",
    preVolumeLabel = "Lautstärke vor dem Gebet",
    preVoicesHint = "Sprachansage für jedes Gebet vorab anhören:",
    fajrTathweebTitle = "Spezieller Fajr-Weckruf",
    fajrTathweebSubtitle = "Weckruf vor dem Fajr-Gebet verwenden",
    iqamahVolumeLabel = "Lautstärke nach dem Gebet (Iqamah)",
    previewIqamahButton = "Iqamah-Stimme anhören",
    stopPreviewLabel = "Stopp",
    mutedLabel = "Stumm",
  )
  AppLanguage.ES -> ReminderVolumeCopy(
    sectionTitle = "Volumen de avisos antes y después del rezo",
    preVolumeLabel = "Volumen de aviso antes de la oración",
    preVoicesHint = "Escuchar la voz previa para cada oración:",
    fajrTathweebTitle = "Tono especial antes del Fajr",
    fajrTathweebSubtitle = "Usar el audio de despertar antes del Adhan del Fajr",
    iqamahVolumeLabel = "Volumen después de la oración (Iqamah)",
    previewIqamahButton = "Escuchar voz de Iqamah",
    stopPreviewLabel = "Detener",
    mutedLabel = "Silencio",
  )
  AppLanguage.EN -> ReminderVolumeCopy(
    sectionTitle = "Pre & Post Prayer Reminder Volume",
    preVolumeLabel = "Pre-Prayer Reminder Volume",
    preVoicesHint = "Preview each prayer's spoken pre-Adhan reminder:",
    fajrTathweebTitle = "Use Fajr Awakening Voice (Tathweeb)",
    fajrTathweebSubtitle = "Play \"As-Salatu Khayrun Min an-Nawm\" before Fajr",
    iqamahVolumeLabel = "Post-Prayer Reminder Volume (Iqamah)",
    previewIqamahButton = "Preview Iqamah Voice",
    stopPreviewLabel = "Stop Preview",
    mutedLabel = "Muted",
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderVolumeControlsCard(
  language: AppLanguage,
  preReminderVolumePercent: Int,
  iqamahVolumePercent: Int,
  useFajrTathweebPreAlert: Boolean,
  onPreReminderVolumeChange: (Int) -> Unit,
  onIqamahVolumeChange: (Int) -> Unit,
  onUseFajrTathweebChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val copy = remember(language) { reminderVolumeCopyFor(language) }

  var preSliderVol by remember(preReminderVolumePercent) {
    mutableIntStateOf(preReminderVolumePercent.coerceIn(0, 100))
  }
  var iqamahSliderVol by remember(iqamahVolumePercent) {
    mutableIntStateOf(iqamahVolumePercent.coerceIn(0, 100))
  }
  var activePreviewKey by remember { mutableStateOf<String?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      AzanNotificationHelper.stopIqamahSpeech()
    }
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = copy.sectionTitle,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )

      // 1. Pre-Prayer Volume Slider & Presets
      VolumeSliderBlock(
        label = copy.preVolumeLabel,
        mutedLabel = copy.mutedLabel,
        volumePercent = preSliderVol,
        valueBadgeTestTag = "settings_pre_reminder_volume_value",
        sliderTestTag = "settings_pre_reminder_volume_slider",
        presetTestTagPrefix = "settings_pre_reminder_volume_preset",
        onLiveChange = { updated ->
          preSliderVol = updated
          if (activePreviewKey?.startsWith("PRE_") == true) {
            AzanNotificationHelper.updateHumanVoiceVolume(updated)
          }
        },
        onCommit = { committed -> onPreReminderVolumeChange(committed) },
      )

      // Fajr Tathweeb toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .padding(end = 8.dp),
        ) {
          Text(
            text = copy.fajrTathweebTitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          )
          Text(
            text = copy.fajrTathweebSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = useFajrTathweebPreAlert,
          onCheckedChange = onUseFajrTathweebChange,
          modifier = Modifier.testTag("settings_fajr_tathweeb_pre_switch"),
        )
      }

      Text(
        text = copy.preVoicesHint,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PrayerName.entries.forEach { prayer ->
          val key = "PRE_${prayer.name}"
          val isPlaying = activePreviewKey == key
          val labelText = if (prayer == PrayerName.SUNRISE) {
            if (language == AppLanguage.AR) "منبه الفجر (التثويب)" else strings.prayerLabel(prayer)
          } else {
            strings.prayerLabel(prayer)
          }
          FilterChip(
            selected = isPlaying,
            onClick = {
              if (isPlaying) {
                AzanNotificationHelper.stopIqamahSpeech()
                activePreviewKey = null
              } else {
                activePreviewKey = key
                val playVol = preSliderVol.coerceAtLeast(15)
                AzanNotificationHelper.playPrePrayerHumanVoice(
                  context = context,
                  prayer = prayer,
                  useFajrTathweeb = useFajrTathweebPreAlert,
                  volumePercent = playVol,
                  isUserPreview = true,
                ) {
                  if (activePreviewKey == key) activePreviewKey = null
                }
              }
            },
            leadingIcon = {
              Icon(
                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) copy.stopPreviewLabel else labelText,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text(labelText) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("settings_pre_preview_${prayer.name.lowercase()}"),
          )
        }
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

      // 2. Post-Prayer (Iqamah) Volume Slider & Presets
      VolumeSliderBlock(
        label = copy.iqamahVolumeLabel,
        mutedLabel = copy.mutedLabel,
        volumePercent = iqamahSliderVol,
        valueBadgeTestTag = "settings_iqamah_volume_value",
        sliderTestTag = "settings_iqamah_volume_slider",
        presetTestTagPrefix = "settings_iqamah_volume_preset",
        onLiveChange = { updated ->
          iqamahSliderVol = updated
          if (activePreviewKey == "IQAMAH") {
            AzanNotificationHelper.updateHumanVoiceVolume(updated)
          }
        },
        onCommit = { committed -> onIqamahVolumeChange(committed) },
      )

      val iqamahPlaying = activePreviewKey == "IQAMAH"
      OutlinedButton(
        onClick = {
          if (iqamahPlaying) {
            AzanNotificationHelper.stopIqamahSpeech()
            activePreviewKey = null
          } else {
            activePreviewKey = "IQAMAH"
            val playVol = iqamahSliderVol.coerceAtLeast(15)
            AzanNotificationHelper.speakHayyaAlaSalah(
              context = context,
              volumePercent = playVol,
              isUserPreview = true,
            ) {
              if (activePreviewKey == "IQAMAH") activePreviewKey = null
            }
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("settings_iqamah_preview_button"),
      ) {
        Icon(
          imageVector = if (iqamahPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(if (iqamahPlaying) copy.stopPreviewLabel else copy.previewIqamahButton)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VolumeSliderBlock(
  label: String,
  mutedLabel: String,
  volumePercent: Int,
  valueBadgeTestTag: String,
  sliderTestTag: String,
  presetTestTagPrefix: String,
  onLiveChange: (Int) -> Unit,
  onCommit: (Int) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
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
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Text(
          text = if (volumePercent == 0) "0% ($mutedLabel)" else "$volumePercent%",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag(valueBadgeTestTag),
        )
      }
    }
    Slider(
      value = volumePercent.toFloat(),
      onValueChange = { raw ->
        onLiveChange(raw.roundToInt().coerceIn(0, 100))
      },
      onValueChangeFinished = {
        onCommit(volumePercent.coerceIn(0, 100))
      },
      valueRange = 0f..100f,
      modifier = Modifier
        .fillMaxWidth()
        .testTag(sliderTestTag),
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      listOf(0, 25, 50, 75, 100).forEach { preset ->
        FilterChip(
          selected = volumePercent == preset,
          onClick = {
            onLiveChange(preset)
            onCommit(preset)
          },
          label = { Text(if (preset == 0) mutedLabel else "$preset%") },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("${presetTestTagPrefix}_$preset"),
        )
      }
    }
  }
}
