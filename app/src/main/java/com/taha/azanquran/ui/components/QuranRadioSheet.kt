package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.domain.model.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranRadioSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val radioState by QuranRadioPlayer.state.collectAsStateWithLifecycle()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("quran_radio_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Radio,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
          Column {
            Text(
              text = if (isAr) "إذاعة القرآن الكريم المباشرة" else "Live Quran Radio",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = if (isAr) "بث مباشر 24 ساعة لأشهر القراء والتفسير" else "24/7 Live Reciters, Tafseer & Athkar",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (radioState.currentStation != null) {
          IconButton(
            onClick = { QuranRadioPlayer.stop() },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("radio_stop_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Stop,
              contentDescription = if (isAr) "إيقاف البث" else "Stop Radio",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      // Now Playing Banner
      radioState.currentStation?.let { active ->
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("radio_now_playing_card"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isAr) active.nameAr else active.nameEn,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = when {
                  radioState.isBuffering -> if (isAr) "جاري الاتصال بالبث المباشر..." else "Connecting live stream..."
                  radioState.isPlaying -> if (isAr) "يعمل الآن • بث مباشر" else "Live Now • Playing"
                  else -> if (isAr) "متوقف مؤقتاً" else "Paused"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              )
            }
            if (radioState.isBuffering) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.4.dp)
            } else {
              FilledTonalIconButton(
                onClick = { QuranRadioPlayer.togglePlayPause(context) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("radio_play_pause_button"),
              ) {
                Icon(
                  imageVector = if (radioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = if (radioState.isPlaying) "Pause" else "Play",
                )
              }
            }
          }
        }
      }

      val displayError = if (isAr) {
        radioState.errorMessage
      } else {
        radioState.errorMessageEn ?: radioState.errorMessage
      }
      displayError?.let { err ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("radio_error_banner"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (radioState.isOfflineError) Icons.Default.WifiOff else Icons.Default.Radio,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = err,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            radioState.currentStation?.let { failedStation ->
              TextButton(
                onClick = { QuranRadioPlayer.playStation(context, failedStation) },
                modifier = Modifier.testTag("radio_retry_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(if (isAr) "إعادة" else "Retry")
              }
            }
          }
        }
      }

      // Sleep Timer Chips
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Default.Timer,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = if (isAr) "مؤقت النوم:" else "Sleep:",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        listOf(null, 15, 30, 60).forEach { mins ->
          FilterChip(
            selected = radioState.sleepTimerMinutes == mins,
            onClick = { QuranRadioPlayer.setSleepTimer(mins) },
            label = {
              Text(
                when (mins) {
                  null -> if (isAr) "إيقاف" else "Off"
                  else -> if (isAr) "$mins د" else "${mins}m"
                }
              )
            },
            modifier = Modifier.testTag("radio_sleep_${mins ?: 0}"),
          )
        }
      }

      val stationsListState = rememberLazyListState()
      val isStationsScrolled by remember(stationsListState) {
        derivedStateOf {
          stationsListState.firstVisibleItemIndex > 0 || stationsListState.firstVisibleItemScrollOffset > 0
        }
      }
      if (isStationsScrolled) {
        HorizontalDivider(
          thickness = 0.8.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        )
      }

      LazyColumn(
        state = stationsListState,
        modifier = Modifier
          .fillMaxWidth()
          .height(380.dp)
          .testTag("radio_stations_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(QuranRadioPlayer.stations, key = { it.id }, contentType = { "radio_station" }) { station ->
          val isSelected = radioState.currentStation?.id == station.id
          Card(
            onClick = {
              if (isSelected) {
                QuranRadioPlayer.togglePlayPause(context)
              } else {
                QuranRadioPlayer.playStation(context, station)
              }
            },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
              } else {
                MaterialTheme.colorScheme.surfaceContainerLow
              },
            ),
            border = if (isSelected) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("radio_station_${station.id}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isAr) station.nameAr else station.nameEn,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = if (isAr) station.subtitleAr else station.subtitleEn,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.width(8.dp))
              Icon(
                imageVector = if (isSelected && radioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))
    }
  }
}
