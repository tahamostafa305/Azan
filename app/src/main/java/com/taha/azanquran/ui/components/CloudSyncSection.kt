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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.cloud.AccountDeletionResult
import com.taha.azanquran.data.cloud.CloudBackupRepository
import com.taha.azanquran.data.cloud.CloudBackupSnapshot
import com.taha.azanquran.data.cloud.GoogleAuthManager
import com.taha.azanquran.data.cloud.GoogleSignInResult
import com.taha.azanquran.domain.model.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.text.DateFormat

/**
 * Optional Google Sign-In & Firestore Cloud Backup card.
 * Enforces strict auth gating: zero Firestore listeners or calls run while signed out.
 */
@Composable
fun CloudSyncSection(
  language: AppLanguage,
  onStatusMessage: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val scope = rememberCoroutineScope()
  val authFlow = remember(context) { GoogleAuthManager.observeAuthState(context) }
  val currentUser by authFlow.collectAsState(initial = GoogleAuthManager.currentUser(context))

  var isBusy by remember { mutableStateOf(false) }
  var localFeedback by remember { mutableStateOf<String?>(null) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("cloud_sync_section"),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CloudDone,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isAr) "النسخ الاحتياطي السحابي (Google)" else "Cloud Backup & Sync (Google)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (isAr) {
              "احفظ إعداداتك، علامات القرآن، وسجل صلواتك بأمان على حسابك الشخصي."
            } else {
              "Safely sync your settings, Quran bookmarks, and prayer logs to your private account."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val user = currentUser
      if (user == null) {
        Button(
          onClick = {
            if (isBusy) return@Button
            scope.launch {
              isBusy = true
              localFeedback = null
              when (val res = GoogleAuthManager.signInWithGoogle(context)) {
                is GoogleSignInResult.Success -> {
                  val msg = if (isAr) {
                    "تم تسجيل الدخول بنجاح باسم ${res.user.displayName ?: res.user.email.orEmpty()}"
                  } else {
                    "Signed in as ${res.user.displayName ?: res.user.email.orEmpty()}"
                  }
                  localFeedback = msg
                  onStatusMessage(msg)
                }
                GoogleSignInResult.Cancelled -> {
                  localFeedback = if (isAr) "تم إلغاء تسجيل الدخول" else "Sign-in cancelled"
                }
                is GoogleSignInResult.Error -> {
                  localFeedback = res.message
                  onStatusMessage(res.message)
                }
              }
              isBusy = false
            }
          },
          enabled = !isBusy,
          modifier = Modifier.fillMaxWidth().testTag("cloud_sign_in_button"),
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
          }
          Spacer(Modifier.width(8.dp))
          Text(if (isAr) "تسجيل الدخول بحساب Google" else "Sign in with Google")
        }
      } else {
        key(user.uid) {
          var backupStreamError by remember(user.uid) { mutableStateOf<String?>(null) }
          val latestBackupFlow = remember(user.uid, isAr) {
            CloudBackupRepository.observeLatestBackup(context, user.uid)
              .onEach { backupStreamError = null }
              .catch { err ->
                if (err is CancellationException && err.cause == null) throw err
                backupStreamError = if (isAr) {
                  "تعذر تحميل حالة النسخة السحابية حالياً"
                } else {
                  "Unable to load cloud backup status right now"
                }
                emit(null)
              }
          }
          val latestBackup: CloudBackupSnapshot? by latestBackupFlow.collectAsState(initial = null)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = user.displayName?.takeIf { it.isNotBlank() } ?: user.email.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              val backupMeta = backupStreamError ?: latestBackup?.let { snap ->
                val dateText = snap.updatedAt?.toDate()?.let {
                  DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(it)
                } ?: if (isAr) "الآن" else "Just now"
                if (isAr) {
                  "آخر نسخة: $dateText • ${snap.recentPrayerLogs.size} يوم • ${snap.quranBookmarks.size} علامة"
                } else {
                  "Last backup: $dateText • ${snap.recentPrayerLogs.size} logs • ${snap.quranBookmarks.size} bookmarks"
                }
              } ?: if (isAr) "لا توجد نسخة سحابية محفوظة بعد" else "No cloud backup saved yet"
              Text(
                text = backupMeta,
                style = MaterialTheme.typography.labelSmall,
                color = if (backupStreamError != null) {
                  MaterialTheme.colorScheme.error
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
              )
            }

            TextButton(
              onClick = {
                if (isBusy) return@TextButton
                scope.launch {
                  isBusy = true
                  GoogleAuthManager.signOutWithCleanup(context)
                  val msg = if (isAr) "تم تسجيل الخروج من النسخ السحابي" else "Signed out of Cloud Sync"
                  localFeedback = msg
                  onStatusMessage(msg)
                  isBusy = false
                }
              },
              modifier = Modifier.testTag("cloud_sign_out_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isAr) "خروج" else "Sign Out")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilledTonalButton(
              onClick = {
                if (isBusy) return@FilledTonalButton
                scope.launch {
                  isBusy = true
                  val res = CloudBackupRepository.backupNow(context, user.uid)
                  val msg = res.fold(
                    onSuccess = {
                      if (isAr) "تم رفع النسخة السحابية بنجاح" else "Cloud backup uploaded successfully"
                    },
                    onFailure = { err ->
                      if (isAr) "تعذر رفع النسخة: ${err.message}" else "Backup failed: ${err.message}"
                    },
                  )
                  localFeedback = msg
                  onStatusMessage(msg)
                  isBusy = false
                }
              },
              enabled = !isBusy,
              modifier = Modifier.weight(1f).testTag("cloud_backup_now_button"),
            ) {
              Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(17.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isAr) "نسخ الآن" else "Backup Now")
            }

            OutlinedButton(
              onClick = {
                if (isBusy) return@OutlinedButton
                scope.launch {
                  isBusy = true
                  val res = CloudBackupRepository.restoreLatest(context, user.uid)
                  val msg = res.fold(
                    onSuccess = { summary ->
                      if (isAr) {
                        "تمت الاستعادة (${summary.prayerLogsRestored} يوم، ${summary.bookmarksRestored} علامة)"
                      } else {
                        "Restored ${summary.prayerLogsRestored} logs & ${summary.bookmarksRestored} bookmarks"
                      }
                    },
                    onFailure = { err ->
                      if (isAr) "تعذرت الاستعادة: ${err.message}" else "Restore failed: ${err.message}"
                    },
                  )
                  localFeedback = msg
                  onStatusMessage(msg)
                  isBusy = false
                }
              },
              enabled = !isBusy && latestBackup != null,
              modifier = Modifier.weight(1f).testTag("cloud_restore_now_button"),
            ) {
              Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(17.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isAr) "استعادة" else "Restore")
            }
          }

          TextButton(
            onClick = { if (!isBusy) showDeleteConfirm = true },
            enabled = !isBusy,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
              .align(Alignment.End)
              .testTag("cloud_delete_account_button"),
          ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isAr) "حذف الحساب والبيانات السحابية" else "Delete Account & Cloud Data")
          }
        }
      }

      localFeedback?.let { msg ->
        Text(
          text = msg,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("cloud_sync_feedback"),
        )
      }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { if (!isBusy) showDeleteConfirm = false },
      modifier = Modifier.testTag("delete_account_confirm_dialog"),
      icon = {
        Icon(
          imageVector = Icons.Rounded.DeleteForever,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
      },
      title = {
        Text(
          text = if (isAr) "حذف الحساب والبيانات السحابية؟" else "Delete Account & Cloud Data?",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = if (isAr) {
            "سيتم حذف نسختك الاحتياطية السحابية وحسابك المرتبط في طه أذان نهائياً. ستبقى مواقيت الصلاة وبياناتك المحلية على هذا الجهاز كما هي."
          } else {
            "This permanently deletes your cloud backup snapshot and linked Taha Azan account from Firebase. Your local prayer times and device data will remain untouched."
          },
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (isBusy) return@Button
            showDeleteConfirm = false
            scope.launch {
              isBusy = true
              val msg = when (val res = GoogleAuthManager.deleteAccountAndCloudData(context)) {
                AccountDeletionResult.Success ->
                  if (isAr) "تم حذف الحساب والبيانات السحابية نهائياً" else "Account and cloud data permanently deleted"
                AccountDeletionResult.RequiresRecentLogin ->
                  if (isAr) {
                    "لأمانك، يرجى تسجيل الخروج ثم إعادة الدخول بحساب Google لإتمام حذف الحساب."
                  } else {
                    "For security, please sign out and sign in again with Google to finish deleting your account."
                  }
                is AccountDeletionResult.Error ->
                  if (isAr) "تعذر حذف الحساب: ${res.message}" else "Deletion failed: ${res.message}"
              }
              localFeedback = msg
              onStatusMessage(msg)
              isBusy = false
            }
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("confirm_delete_account_button"),
        ) {
          Text(if (isAr) "حذف نهائي" else "Delete Permanently")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDeleteConfirm = false },
          modifier = Modifier.testTag("cancel_delete_account_button"),
        ) {
          Text(if (isAr) "إلغاء" else "Cancel")
        }
      },
    )
  }
}

