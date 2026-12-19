package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.domain.quran.MadinaMushafAssetPackHelper
import com.taha.azanquran.domain.quran.MadinaMushafPageCache
import com.taha.azanquran.update.PlayUpdateState

@Composable
fun OfflineMadinaMushafSettingsCard(
  isAr: Boolean,
) {
  val context = LocalContext.current
  val bulkProgress by MadinaMushafPageCache.bulkDownloadProgress.collectAsStateWithLifecycle()
  var offlinePagesCount by remember { mutableIntStateOf(0) }
  LaunchedEffect(bulkProgress?.isRunning) {
    offlinePagesCount = MadinaMushafPageCache.countOfflineAvailablePages(context)
  }
  val isDownloading = bulkProgress?.isRunning == true
  val displayedCount = if (isDownloading) {
    bulkProgress?.completedPages ?: offlinePagesCount
  } else {
    maxOf(offlinePagesCount, bulkProgress?.completedPages ?: 0)
  }.coerceIn(0, MadinaMushafPageCache.TOTAL_PAGES)
  val allDownloaded = displayedCount >= MadinaMushafPageCache.TOTAL_PAGES

  SettingsMaintenanceSectionCard(
    title = if (isAr) "تحميل صفحات مصحف المدينة أوفلاين" else "Offline Madina Mushaf Pages",
    icon = Icons.AutoMirrored.Filled.MenuBook,
  ) {
    Text(
      text = if (isAr) {
        "الصفحات المحفوظة: $displayedCount / ${MadinaMushafPageCache.TOTAL_PAGES}"
      } else {
        "Downloaded pages: $displayedCount / ${MadinaMushafPageCache.TOTAL_PAGES}"
      },
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
      modifier = Modifier.testTag("settings_offline_mushaf_count"),
    )
    if (isDownloading) {
      LinearProgressIndicator(
        progress = { bulkProgress?.fraction ?: 0f },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_offline_mushaf_progress"),
      )
    } else if (allDownloaded) {
      Text(
        text = if (isAr) {
          "جميع صفحات مصحف المدينة جاهزة للقراءة بدون إنترنت."
        } else {
          "All Madina Mushaf pages are ready for offline reading."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    val downloadErr = bulkProgress?.errorMessage
    if (!downloadErr.isNullOrBlank()) {
      Text(
        text = downloadErr,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (isDownloading) {
        OutlinedButton(
          onClick = { MadinaMushafPageCache.cancelOfflineDownload() },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("settings_offline_mushaf_cancel_button"),
        ) {
          Text(if (isAr) "إلغاء التحميل" else "Cancel Download")
        }
      } else {
        FilledTonalButton(
          onClick = { MadinaMushafPageCache.downloadAllPagesOffline(context) },
          enabled = !allDownloaded,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("settings_offline_mushaf_download_button"),
        ) {
          Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            if (allDownloaded) {
              if (isAr) "مكتمل أوفلاين" else "Downloaded Offline"
            } else {
              if (isAr) "تحميل الصفحات أوفلاين" else "Download Pages Offline"
            }
          )
        }
      }
    }
  }
}

@Composable
fun AppUpdatesSettingsCard(
  isAr: Boolean,
  playUpdateState: PlayUpdateState,
  onCheckPlayUpdates: () -> Unit,
  onStartPlayUpdate: () -> Unit,
  onCompletePlayUpdate: () -> Unit,
) {
  val context = LocalContext.current
  val installedFromPlay = remember(context) {
    MadinaMushafAssetPackHelper.isInstalledFromPlayStore(context)
  }
  SettingsMaintenanceSectionCard(
    title = if (installedFromPlay) {
      if (isAr) "تحديثات التطبيق" else "App Updates"
    } else {
      if (isAr) "التحديثات الهوائية عبر GitHub" else "GitHub OTA Updates"
    },
    icon = Icons.Default.CloudDownload,
  ) {
    Text(
      text = if (isAr) {
        "الإصدار الحالي: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
      } else {
        "Current Version: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
      },
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
    )
    Text(
      text = if (installedFromPlay) {
        when (playUpdateState) {
          PlayUpdateState.Checking -> if (isAr) "جاري التحقق عبر متجر Google Play..." else "Checking Google Play..."
          PlayUpdateState.UpToDate -> if (isAr) "التطبيق محدّث لأحدث إصدار متاح على Google Play." else "Your app is up to date on Google Play."
          is PlayUpdateState.UpdateAvailable -> if (isAr) "يتوفر تحديث رسمي جديد على Google Play." else "A new official update is available on Google Play."
          is PlayUpdateState.Downloading -> if (isAr) "جاري تنزيل التحديث: ${playUpdateState.progressPercent}%" else "Downloading update: ${playUpdateState.progressPercent}%"
          PlayUpdateState.ReadyToInstall -> if (isAr) "التحديث جاهز للتثبيت. أعد التشغيل لتطبيق التحديث." else "Update downloaded. Restart to install."
          PlayUpdateState.Idle -> if (isAr) "تتم إدارة تحديثات تطبيق طه أذان بشكل رسمي وآمن عبر متجر Google Play." else "App updates are managed securely via Google Play."
        }
      } else {
        when (playUpdateState) {
          PlayUpdateState.Checking -> if (isAr) "جاري التحقق من أحدث إصدار عبر GitHub Releases..." else "Checking GitHub Releases for updates..."
          PlayUpdateState.UpToDate -> if (isAr) "التطبيق محدّث لأحدث إصدار متاح على GitHub." else "Your app is up to date with the latest GitHub release."
          else -> if (isAr) "تتم إدارة التحديثات الهوائية (OTA) مباشرة عبر إصدارات GitHub الرسمية." else "Over-the-air (OTA) updates are delivered directly via official GitHub Releases."
        }
      },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    when (playUpdateState) {
      is PlayUpdateState.UpdateAvailable -> {
        Button(
          onClick = onStartPlayUpdate,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("settings_play_update_install_button"),
        ) {
          Text(
            if (installedFromPlay) {
              if (isAr) "تحديث عبر Google Play" else "Update via Google Play"
            } else {
              if (isAr) "تحديث الآن" else "Update Now"
            }
          )
        }
      }
      PlayUpdateState.ReadyToInstall -> {
        Button(
          onClick = onCompletePlayUpdate,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("settings_play_update_restart_button"),
        ) {
          Text(if (isAr) "إعادة التشغيل والتثبيت" else "Restart & Install")
        }
      }
      else -> {
        FilledTonalButton(
          onClick = onCheckPlayUpdates,
          enabled = playUpdateState !is PlayUpdateState.Checking,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("settings_play_update_check_button"),
        ) {
          Text(
            if (installedFromPlay) {
              if (isAr) "التحقق من التحديثات على Google Play" else "Check for Google Play Updates"
            } else {
              if (isAr) "التحقق من تحديثات GitHub" else "Check for GitHub Updates"
            }
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsMaintenanceSectionCard(
  title: String,
  icon: ImageVector,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
      }
      content()
    }
  }
}
