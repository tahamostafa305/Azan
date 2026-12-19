package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.quran.MushafEdition
import com.taha.azanquran.domain.quran.MushafEditionPackManager
import com.taha.azanquran.domain.quran.MushafEditionPackManifestItem
import com.taha.azanquran.ui.theme.AmiriFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafEditionPickerSheet(
  activeEdition: MushafEdition,
  language: AppLanguage = AppLanguage.AR,
  onSelectEdition: (MushafEdition) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isRtlLang = language == AppLanguage.AR || language == AppLanguage.UR

  var refreshTick by remember { mutableIntStateOf(0) }
  var manifestItems by remember { mutableStateOf<Map<String, MushafEditionPackManifestItem>>(emptyMap()) }
  var isCheckingManifest by remember { mutableStateOf(false) }
  var downloadingEdition by remember { mutableStateOf<MushafEdition?>(null) }
  var downloadProgress by remember { mutableFloatStateOf(0f) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  val installedStates = remember(context, refreshTick) {
    MushafEdition.entries.associateWith { edition ->
      MushafEditionPackManager.isPackInstalled(context, edition)
    }
  }
  val installedSizes = remember(context, refreshTick) {
    MushafEdition.entries.associateWith { edition ->
      MushafEditionPackManager.installedSizeBytes(context, edition)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("mushaf_edition_sheet"),
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.MenuBook,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(
                text = "طبعة المصحف",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Bold,
              )
              if (!isRtlLang) {
                Text(
                  text = "Mushaf Edition",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = if (isRtlLang) "إغلاق" else "Close",
            )
          }
        }

        OutlinedButton(
          onClick = {
            if (isCheckingManifest || downloadingEdition != null) return@OutlinedButton
            isCheckingManifest = true
            statusMessage = null
            scope.launch {
              val result = MushafEditionPackManager.fetchManifest()
              isCheckingManifest = false
              result.onSuccess { items ->
                manifestItems = items.associateBy { it.editionId }
                if (items.isEmpty()) {
                  statusMessage = MushafEditionPackManager.STATUS_UNAVAILABLE_AR
                }
              }.onFailure {
                statusMessage = MushafEditionPackManager.STATUS_UNAVAILABLE_AR
              }
            }
          },
          enabled = !isCheckingManifest && downloadingEdition == null,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_edition_check_packs"),
        ) {
          if (isCheckingManifest) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.size(8.dp))
          } else {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
          }
          Text(
            text = if (isRtlLang) "فحص الحزم المتاحة" else "فحص الحزم المتاحة • Check for Packs",
          )
        }

        if (!statusMessage.isNullOrBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mushaf_edition_status_banner"),
          ) {
            Text(
              text = statusMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
          }
        }

        MushafEdition.entries.forEach { edition ->
          val isInstalled = installedStates[edition] == true
          val sizeBytes = installedSizes[edition] ?: 0L
          val manifestItem = manifestItems[edition.id]
          val isSelected = activeEdition == edition && (edition.isBundled || isInstalled)
          val isDownloadingThis = downloadingEdition == edition

          val badgeText = when {
            edition.isBundled -> "مدمج"
            isInstalled -> "محمّل"
            else -> "يتطلب حزمة"
          }
          val badgeContainerColor = when {
            edition.isBundled -> MaterialTheme.colorScheme.primaryContainer
            isInstalled -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
          }
          val badgeContentColor = when {
            edition.isBundled -> MaterialTheme.colorScheme.onPrimaryContainer
            isInstalled -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }

          Card(
            onClick = {
              if (downloadingEdition != null) return@Card
              if (edition.isBundled || isInstalled) {
                MushafEditionPackManager.setActiveEdition(context, edition)
                onSelectEdition(edition)
                onDismiss()
              } else if (manifestItem != null && manifestItem.downloadUrl.isNotBlank()) {
                downloadingEdition = edition
                downloadProgress = 0f
                statusMessage = null
                scope.launch {
                  val res = MushafEditionPackManager.downloadAndVerifyPack(
                    context = context,
                    item = manifestItem,
                    onProgress = { pct -> downloadProgress = pct },
                  )
                  downloadingEdition = null
                  res.onSuccess {
                    refreshTick += 1
                    MushafEditionPackManager.setActiveEdition(context, edition)
                    onSelectEdition(edition)
                  }.onFailure {
                    statusMessage = MushafEditionPackManager.STATUS_UNAVAILABLE_AR
                  }
                }
              } else {
                MushafEditionPackManager.setActiveEdition(context, MushafEdition.MADINA_HAFS)
                statusMessage = MushafEditionPackManager.STATUS_UNAVAILABLE_AR
              }
            },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surface
              },
            ),
            border = BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.outlineVariant
              },
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mushaf_edition_row_${edition.id}"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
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
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  Text(
                    text = edition.titleAr,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Surface(
                  color = badgeContainerColor,
                  shape = RoundedCornerShape(999.dp),
                ) {
                  Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeContentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              Text(
                text = if (!edition.isBundled && isInstalled && sizeBytes > 0L) {
                  "حزمة مثبتة (${MushafEditionPackManager.formatFileSize(sizeBytes, isArabic = true)})"
                } else {
                  edition.subtitleAr
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              if (isDownloadingThis) {
                LinearProgressIndicator(
                  progress = { downloadProgress.coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth(),
                )
              }

              if (!edition.isBundled && isInstalled) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                ) {
                  IconButton(
                    onClick = {
                      val deleted = MushafEditionPackManager.deletePack(context, edition)
                      if (deleted) {
                        refreshTick += 1
                        if (activeEdition == edition) {
                          onSelectEdition(MushafEdition.MADINA_HAFS)
                        }
                      }
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("mushaf_edition_delete_${edition.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.DeleteOutline,
                      contentDescription = if (isRtlLang) "حذف الحزمة" else "Delete pack",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              } else if (!edition.isBundled && manifestItem != null && manifestItem.downloadUrl.isNotBlank() && !isDownloadingThis) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                ) {
                  Button(
                    onClick = {
                      downloadingEdition = edition
                      downloadProgress = 0f
                      statusMessage = null
                      scope.launch {
                        val res = MushafEditionPackManager.downloadAndVerifyPack(
                          context = context,
                          item = manifestItem,
                          onProgress = { pct -> downloadProgress = pct },
                        )
                        downloadingEdition = null
                        res.onSuccess {
                          refreshTick += 1
                          MushafEditionPackManager.setActiveEdition(context, edition)
                          onSelectEdition(edition)
                        }.onFailure {
                          statusMessage = MushafEditionPackManager.STATUS_UNAVAILABLE_AR
                        }
                      }
                    },
                  ) {
                    Icon(
                      imageVector = Icons.Default.DownloadForOffline,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                      text = "تحميل (${MushafEditionPackManager.formatFileSize(manifestItem.sizeBytes, isArabic = true)})",
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}
