package com.taha.azanquran.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.BackupRepository
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.notifications.AzanNotificationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedPrayerAndBackupSettings(
  language: AppLanguage,
  highLatitudeRule: HighLatitudeRuleOption,
  ongoingCountdownEnabled: Boolean,
  fullScreenAzanEnabled: Boolean,
  fridayKahfReminderEnabled: Boolean,
  tahajjudReminderEnabled: Boolean,
  customAzanUri: String?,
  onHighLatitudeRuleChange: (HighLatitudeRuleOption) -> Unit,
  onOngoingCountdownChange: (Boolean) -> Unit,
  onFullScreenAzanChange: (Boolean) -> Unit,
  onFridayKahfChange: (Boolean) -> Unit,
  onTahajjudChange: (Boolean) -> Unit,
  onCustomAzanUriChange: (String?) -> Unit,
  onNotifyStatus: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR

  val customAudioPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      onCustomAzanUriChange(uri.toString())
      onNotifyStatus(if (isAr) "تم اختيار ملف الأذان المخصص" else "Custom Azan audio selected")
    }
  }

  val backupExportLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val res = BackupRepository(context).exportToJsonUri(uri)
        onNotifyStatus(
          if (res.isSuccess) {
            if (isAr) "تم حفظ النسخة الاحتياطية بنجاح" else "Backup exported successfully"
          } else {
            res.exceptionOrNull()?.localizedMessage ?: "Export failed"
          }
        )
      }
    }
  }

  val backupImportLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val res = BackupRepository(context).importFromUri(uri)
        res.onSuccess { summary ->
          onNotifyStatus(
            if (isAr) {
              "تمت الاستعادة: ${summary.bookmarksRestored} علامة، ${summary.mosquesRestored} مسجد"
            } else {
              "Restored ${summary.bookmarksRestored} bookmarks, ${summary.mosquesRestored} mosques"
            }
          )
        }.onFailure { err ->
          onNotifyStatus(err.localizedMessage ?: "Import failed")
        }
      }
    }
  }

  HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
  Text(
    text = if (isAr) "قاعدة خطوط العرض العليا" else "High-Latitude Adjustment",
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
  )
  Spacer(Modifier.height(6.dp))
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    HighLatitudeRuleOption.entries.forEach { rule ->
      val label = when (rule) {
        HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT -> if (isAr) "منتصف الليل" else "Middle of Night"
        HighLatitudeRuleOption.SEVENTH_OF_THE_NIGHT -> if (isAr) "سبع الليل" else "Seventh of Night"
        HighLatitudeRuleOption.TWILIGHT_ANGLE -> if (isAr) "زاوية الشفق" else "Twilight Angle"
      }
      FilterChip(
        selected = highLatitudeRule == rule,
        onClick = { onHighLatitudeRuleChange(rule) },
        label = { Text(label) },
        modifier = Modifier.testTag("high_lat_rule_${rule.key.lowercase()}"),
      )
    }
  }

  HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
  Text(
    text = if (isAr) "التنبيهات المتقدمة وشاشة القفل" else "Advanced Alerts & Lock Screen",
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
  )
  Spacer(Modifier.height(4.dp))

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = if (isAr) "شريط العد التنازلي المستمر" else "Ongoing status-bar countdown",
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f),
    )
    Switch(
      checked = ongoingCountdownEnabled,
      onCheckedChange = onOngoingCountdownChange,
      modifier = Modifier.testTag("ongoing_countdown_switch"),
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = if (isAr) "شاشة الأذان الكاملة وقت القفل" else "Full-screen lock Azan screen",
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f),
    )
    Switch(
      checked = fullScreenAzanEnabled,
      onCheckedChange = onFullScreenAzanChange,
      modifier = Modifier.testTag("fullscreen_azan_switch"),
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = if (isAr) "تذكير سورة الكهف كل جمعة" else "Friday Surah Al-Kahf reminder",
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f),
    )
    Switch(
      checked = fridayKahfReminderEnabled,
      onCheckedChange = onFridayKahfChange,
      modifier = Modifier.testTag("friday_kahf_switch"),
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = if (isAr) "تذكير الثلث الأخير (التهجد)" else "Last-third night Tahajjud reminder",
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f),
    )
    Switch(
      checked = tahajjudReminderEnabled,
      onCheckedChange = onTahajjudChange,
      modifier = Modifier.testTag("tahajjud_reminder_switch"),
    )
  }

  Spacer(Modifier.height(8.dp))
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    OutlinedButton(
      onClick = { customAudioPicker.launch(arrayOf("audio/*")) },
      modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_custom_azan_button"),
    ) {
      Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(
        text = if (customAzanUri.isNullOrBlank()) {
          if (isAr) "اختيار صوت أذان مخصص" else "Custom Azan MP3"
        } else {
          if (isAr) "ملف أذان مخصص مفعل" else "Custom Azan Active"
        },
        maxLines = 1,
      )
    }
    if (!customAzanUri.isNullOrBlank()) {
      IconButton(
        onClick = { AzanNotificationHelper.previewCustomUri(context, customAzanUri) {} },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = "Preview custom Azan")
      }
      IconButton(
        onClick = { onCustomAzanUriChange(null) },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Default.Clear, contentDescription = "Clear custom Azan")
      }
    }
  }

  HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
  CloudSyncSection(
    language = language,
    onStatusMessage = onNotifyStatus,
  )

  HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
  Text(
    text = if (isAr) "النسخ الاحتياطي المحلي (JSON)" else "Offline Worship Backup (JSON)",
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
  )
  Spacer(Modifier.height(6.dp))
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    OutlinedButton(
      onClick = { backupExportLauncher.launch("taha_azan_backup.json") },
      modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("backup_export_button"),
    ) {
      Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(if (isAr) "تصدير" else "Export", maxLines = 1)
    }
    OutlinedButton(
      onClick = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) },
      modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("backup_import_button"),
    ) {
      Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(if (isAr) "استعادة" else "Restore", maxLines = 1)
    }
  }
}
