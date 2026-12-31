package com.taha.azanquran.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection

/**
 * One-time Egyptian Arabic notice shown after an app update when Android 14+ has reset
 * `USE_FULL_SCREEN_INTENT` to denied.
 */
@Composable
fun FullScreenIntentNoticeDialog(
  isRtl: Boolean,
  onEnableClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    AlertDialog(
      onDismissRequest = onDismiss,
      modifier = Modifier.testTag("fsi_update_notice_dialog"),
      icon = {
        Icon(
          imageVector = Icons.Outlined.Fullscreen,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      title = {
        Text(
          text = if (isRtl) "صلاحية الشاشة الكاملة مقفولة" else "Full-screen permission is off",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = if (isRtl) {
            "بعد التحديث، أندرويد بيقفل صلاحية الشاشة الكاملة لوحده.\n" +
              "الأذان هيشتغل بالصوت والتنبيه العادي، بس مش هيبان على الشاشة المقفولة."
          } else {
            "After an update, Android resets full-screen permission to off.\n" +
              "Adhan will still play sound with a normal notification, but won't appear on the lock screen."
          },
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = onEnableClick,
          modifier = Modifier.testTag("fsi_notice_enable_btn"),
        ) {
          Text(text = if (isRtl) "فعّلها" else "Enable")
        }
      },
      dismissButton = {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("fsi_notice_later_btn"),
        ) {
          Text(text = if (isRtl) "بعدين" else "Later")
        }
      },
    )
  }
}
