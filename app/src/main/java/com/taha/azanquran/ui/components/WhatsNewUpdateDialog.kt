package com.taha.azanquran.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.update.GitHubAppUpdateController
import com.taha.azanquran.update.GitHubReleaseInfo

@Composable
fun WhatsNewUpdateDialog(
  release: GitHubReleaseInfo,
  isRtl: Boolean,
  onUpdateNow: () -> Unit,
  onDismiss: () -> Unit,
) {
  val formattedNotes = remember(release.releaseNotes) {
    GitHubAppUpdateController.formatReleaseNotes(release.releaseNotes)
  }

  AlertDialog(
    modifier = Modifier.testTag("whats_new_update_dialog"),
    onDismissRequest = onDismiss,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (isRtl) "الجديد في التحديث" else "What's New",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = if (isRtl) {
            "طه أذان — الإصدار v${release.versionName}"
          } else {
            "Taha Azan — Version v${release.versionName}"
          },
          modifier = Modifier.testTag("whats_new_version_text"),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    text = if (formattedNotes.isNotBlank()) {
      {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .testTag("whats_new_notes_body"),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = formattedNotes,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      null
    },
    confirmButton = {
      TextButton(
        onClick = onUpdateNow,
        modifier = Modifier.testTag("whats_new_update_now_btn"),
      ) {
        Text(if (isRtl) "تحديث الآن" else "Update Now")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("whats_new_later_btn"),
      ) {
        Text(if (isRtl) "لاحقاً" else "Later")
      }
    },
  )
}
