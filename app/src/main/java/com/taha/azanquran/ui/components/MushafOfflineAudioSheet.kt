package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.domain.model.AudioDownloadProgress
import com.taha.azanquran.domain.model.DownloadedSurahAudioInfo
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.localization.EnhancementScreenCopy
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MushafOfflineAudioSheet(
  currentSurah: QuranSurahMeta?,
  surahs: List<QuranSurahMeta>,
  selectedReciter: QuranReciter,
  downloadedSurahs: Map<Int, DownloadedSurahAudioInfo>,
  activeDownload: AudioDownloadProgress?,
  copy: EnhancementScreenCopy,
  onSelectReciter: (QuranReciter) -> Unit,
  onDownloadSurah: (Int) -> Unit,
  onDeleteSurah: (Int) -> Unit,
  onCancelDownload: () -> Unit,
  onPlaySurah: (Int) -> Unit,
  onDismiss: () -> Unit,
  playbackState: QuranPlaybackState = QuranPlaybackState(),
  onSetPlaybackSpeed: (Float) -> Unit = {},
  onSetRepeatPerAyah: (Int) -> Unit = {},
  onSetAyahLoopRange: (Int?, Int?) -> Unit = { _, _ -> },
  onSetSleepTimer: (Int?) -> Unit = {},
  onDownloadReciterPack: (QuranReciter) -> Unit = {},
  onDismissError: () -> Unit = onCancelDownload,
) {
  val strings = LocalAppStrings.current
  val isAr = LocalLayoutDirection.current == LayoutDirection.Rtl
  val retryLabel = if (isAr) "إعادة المحاولة" else "Retry"
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("mushaf_audio_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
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
          Icon(
            imageVector = Icons.Default.Headphones,
            contentDescription = copy.offlineAudioTitle,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = copy.offlineAudioTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = "${downloadedSurahs.count { it.value.isComplete }} / 114",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      // Reciter selector
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QuranReciter.entries.forEach { reciter ->
          FilterChip(
            selected = selectedReciter == reciter,
            onClick = { onSelectReciter(reciter) },
            label = { Text(reciter.localizedName(isAr)) },
            modifier = Modifier.testTag("mushaf_audio_reciter_${reciter.name.lowercase()}"),
          )
        }
      }

      // Full Reciter Offline Pack download button / progress / error
      val packDownload = activeDownload?.takeIf { it.surahNumber == 0 && it.errorMessage == null }
      val packError = activeDownload?.takeIf { it.surahNumber == 0 && it.errorMessage != null }
      val surahError = activeDownload?.takeIf { it.surahNumber > 0 && it.errorMessage != null }
      val completedCount = downloadedSurahs.count { it.value.isComplete }
      if (packDownload != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_audio_pack_progress_card"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${packDownload.surahName} (${packDownload.downloadedCount}/${packDownload.totalCount})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onCancelDownload,
                modifier = Modifier.testTag("mushaf_audio_pack_cancel"),
              ) {
                Icon(Icons.Default.Close, contentDescription = copy.cancelDownloadLabel)
              }
            }
            LinearProgressIndicator(
              progress = { packDownload.fraction },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      } else if (packError != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_audio_pack_error_card"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = packError.errorMessage.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onDismissError,
                modifier = Modifier.testTag("mushaf_audio_pack_error_dismiss"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = strings.cancel,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              TextButton(
                onClick = { onDownloadReciterPack(packError.reciter) },
                modifier = Modifier.testTag("mushaf_audio_pack_retry"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = retryLabel,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      } else if (completedCount < 114) {
        OutlinedButton(
          onClick = { onDownloadReciterPack(selectedReciter) },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("mushaf_audio_download_reciter_pack"),
        ) {
          Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = "${selectedReciter.localizedName(isAr)} • ${copy.downloadSurahAudio} (114)",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (surahError != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_audio_surah_error_card"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = surahError.surahName,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = surahError.errorMessage.orEmpty(),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = onDismissError,
                modifier = Modifier.testTag("mushaf_audio_surah_error_dismiss"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = strings.cancel,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              TextButton(
                onClick = { onDownloadSurah(surahError.surahNumber) },
                modifier = Modifier.testTag("mushaf_audio_surah_retry"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = retryLabel,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      // Active Surah on Page Spotlight Card
      if (currentSurah != null) {
        val cachedInfo = downloadedSurahs[currentSurah.number]
        val isDownloadingCurrent = activeDownload != null && activeDownload.surahNumber == currentSurah.number && activeDownload.errorMessage == null
        val isDownloadedComplete = cachedInfo?.isComplete == true

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_audio_current_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${currentSurah.number}. ${currentSurah.englishName} • ${currentSurah.arabicName}",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                  text = if (cachedInfo != null && cachedInfo.isComplete) {
                    "${copy.offlineAudioReadyLabel} • ${formatByteSize(cachedInfo.totalBytes)}"
                  } else {
                    "${currentSurah.ayahCount} ${strings.ayahsLabel} • ${selectedReciter.localizedName(isAr)}"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isDownloadedComplete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (isDownloadedComplete) {
                Icon(
                  imageVector = Icons.Default.OfflinePin,
                  contentDescription = copy.offlineAudioReadyLabel,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }

            if (activeDownload != null && activeDownload.surahNumber == currentSurah.number && activeDownload.errorMessage == null) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                  progress = { activeDownload.fraction },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_audio_progress_bar"),
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${copy.downloadingAudioLabel} (${activeDownload.downloadedCount}/${activeDownload.totalCount})",
                    style = MaterialTheme.typography.labelSmall,
                  )
                  OutlinedButton(
                    onClick = onCancelDownload,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("mushaf_audio_cancel_download"),
                  ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(copy.cancelDownloadLabel)
                  }
                }
              }
            } else {
              if (activeDownload?.errorMessage != null && activeDownload.surahNumber == currentSurah.number) {
                Text(
                  text = activeDownload.errorMessage,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (isDownloadedComplete) {
                  Button(
                    onClick = {
                      onPlaySurah(currentSurah.number)
                      onDismiss()
                    },
                    modifier = Modifier
                      .weight(1f)
                      .minimumInteractiveComponentSize()
                      .testTag("mushaf_audio_play_current"),
                  ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.playSurah, maxLines = 1)
                  }
                  OutlinedButton(
                    onClick = { onDeleteSurah(currentSurah.number) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("mushaf_audio_delete_current"),
                  ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = copy.deleteAudioLabel, modifier = Modifier.size(18.dp))
                  }
                } else {
                  Button(
                    onClick = { onDownloadSurah(currentSurah.number) },
                    modifier = Modifier
                      .weight(1f)
                      .minimumInteractiveComponentSize()
                      .testTag("mushaf_audio_download_current"),
                  ) {
                    Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(copy.downloadSurahAudio, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  OutlinedButton(
                    onClick = {
                      onPlaySurah(currentSurah.number)
                      onDismiss()
                    },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("mushaf_audio_play_current"),
                  ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = strings.playSurah, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
          }
        }
      }

      // Hifz & Study Audio Controls Card
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("mushaf_audio_hifz_controls"),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
              text = "Speed & Hifz Repeat",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
              FilterChip(
                selected = kotlin.math.abs(playbackState.playbackSpeed - speed) < 0.05f,
                onClick = { onSetPlaybackSpeed(speed) },
                label = { Text("${speed}x") },
                modifier = Modifier.testTag("hifz_speed_$speed"),
              )
            }
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf(1 to "1x", 3 to "3x", 5 to "5x", 0 to "∞").forEach { (count, label) ->
              FilterChip(
                selected = playbackState.repeatPerAyah == count,
                onClick = { onSetRepeatPerAyah(count) },
                label = { Text("Repeat $label") },
                modifier = Modifier.testTag("hifz_repeat_$count"),
              )
            }
            val loopActive = playbackState.loopStartAyah != null && playbackState.loopEndAyah != null
            val defaultEnd = (currentSurah?.ayahCount ?: playbackState.totalAyahs).coerceAtLeast(1)
            val startA = playbackState.currentAyahNumber.takeIf { it > 0 } ?: 1
            FilterChip(
              selected = loopActive,
              onClick = {
                if (loopActive) onSetAyahLoopRange(null, null) else onSetAyahLoopRange(startA, defaultEnd)
              },
              leadingIcon = { Icon(Icons.Default.Loop, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = {
                Text(
                  if (loopActive) "Loop ${playbackState.loopStartAyah}–${playbackState.loopEndAyah}"
                  else "A–B Loop",
                )
              },
              modifier = Modifier.testTag("hifz_loop_toggle"),
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
          ) {
            Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
            listOf(null to "Timer Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
              FilterChip(
                selected = playbackState.sleepTimerMinutes == mins,
                onClick = { onSetSleepTimer(mins) },
                label = { Text(label) },
                modifier = Modifier.testTag("hifz_timer_${mins ?: 0}"),
              )
            }
          }
        }
      }

      // All 114 Surahs Offline Manager List
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 180.dp, max = 320.dp)
          .testTag("mushaf_audio_surah_list"),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(surahs, key = { it.number }) { surah ->
          val cached = downloadedSurahs[surah.number]
          val isComplete = cached?.isComplete == true
          val isDownloadingThis = activeDownload != null && activeDownload.surahNumber == surah.number && activeDownload.errorMessage == null

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mushaf_audio_surah_row_${surah.number}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                  modifier = Modifier.size(34.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "${surah.number}",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = surah.englishName,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = surah.arabicName,
                      fontFamily = AmiriFontFamily,
                      fontSize = 15.sp,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                    )
                  }
                  Text(
                    text = when {
                      activeDownload != null && activeDownload.surahNumber == surah.number && activeDownload.errorMessage == null ->
                        "${activeDownload.downloadedCount}/${activeDownload.totalCount} ${strings.ayahsLabel}"
                      cached != null && cached.isComplete ->
                        "${copy.offlineAudioReadyLabel} • ${formatByteSize(cached.totalBytes)}"
                      else ->
                        "${surah.ayahCount} ${strings.ayahsLabel}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isComplete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = {
                    onPlaySurah(surah.number)
                    onDismiss()
                  },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = strings.playSurah,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                if (isComplete) {
                  IconButton(
                    onClick = { onDeleteSurah(surah.number) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("mushaf_audio_delete_surah_${surah.number}"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = copy.deleteAudioLabel,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                } else if (isDownloadingThis) {
                  IconButton(
                    onClick = onCancelDownload,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Close,
                      contentDescription = copy.cancelDownloadLabel,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                } else {
                  IconButton(
                    onClick = { onDownloadSurah(surah.number) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("mushaf_audio_download_surah_${surah.number}"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.DownloadForOffline,
                      contentDescription = copy.downloadSurahAudio,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(4.dp))
    }
  }
}

private fun formatByteSize(bytes: Long): String {
  if (bytes <= 0L) return "0 KB"
  val kb = bytes / 1024.0
  return if (kb >= 1024.0) {
    String.format(java.util.Locale.US, "%.1f MB", kb / 1024.0)
  } else {
    String.format(java.util.Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
  }
}
