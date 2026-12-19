package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.audio.QuranAudioPlayerHolder
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.audio.WordPronunciationPlayer
import com.taha.azanquran.domain.quran.QuranWordByWordRepository
import com.taha.azanquran.domain.quran.WordByWordEntry
import com.taha.azanquran.domain.quran.WordTimingSegment
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val WBW_POSITION_POLL_INTERVAL_MS = 120L

/**
 * Resolves and caches Quran.com recitation word-timing segments for [surahNumber]:[ayahNumber]
 * under [playbackState].reciter, and smoothly polls the active audio position every 120ms while
 * that exact ayah is playing to return the active 1-based word position (or null when inactive).
 */
@Composable
fun rememberSyncedActiveWordPosition(
  surahNumber: Int?,
  ayahNumber: Int?,
  playbackState: QuranPlaybackState,
  currentPositionMsProvider: (() -> Long)? = null,
): Int? {
  val context = LocalContext.current
  val recitationId = remember(playbackState.reciter) {
    QuranWordByWordRepository.recitationIdFor(playbackState.reciter)
  }
  var segments by remember(surahNumber, ayahNumber, recitationId) {
    mutableStateOf<List<WordTimingSegment>>(emptyList())
  }
  var activeWordPosition by remember(surahNumber, ayahNumber, recitationId) {
    mutableStateOf<Int?>(null)
  }

  LaunchedEffect(surahNumber, ayahNumber, recitationId) {
    if (surahNumber == null || ayahNumber == null || recitationId == null) {
      segments = emptyList()
      return@LaunchedEffect
    }
    segments = QuranWordByWordRepository.resolveWordTimingSegments(
      context = context,
      recitationId = recitationId,
      surahNumber = surahNumber,
      ayahNumber = ayahNumber,
    )
  }

  val isThisAyahPlaying = playbackState.isPlaying &&
    surahNumber != null &&
    ayahNumber != null &&
    playbackState.surahNumber == surahNumber &&
    playbackState.currentAyahNumber == ayahNumber

  LaunchedEffect(isThisAyahPlaying, segments) {
    if (!isThisAyahPlaying || segments.isEmpty()) {
      activeWordPosition = null
      return@LaunchedEffect
    }
    val readPositionMs: () -> Long = currentPositionMsProvider ?: {
      runCatching { QuranAudioPlayerHolder.get(context).getCurrentPositionMs() }.getOrDefault(0L)
    }
    while (isActive) {
      val posMs = readPositionMs()
      activeWordPosition = QuranWordByWordRepository.findActiveWordPosition(segments, posMs)
      delay(WBW_POSITION_POLL_INTERVAL_MS)
    }
  }

  return activeWordPosition
}

/**
 * Reusable RTL word-by-word chip grid with tap-to-pronounce via [WordPronunciationPlayer]
 * and real-time recitation word highlighting synced to [QuranAudioPlayer.getCurrentPositionMs].
 *
 * Designed as a drop-in replacement for the `FlowRow` block inside `MushafWordByWordPanel`
 * while preserving `mushaf_wbw_word_{position}` testTags and RTL layout.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MushafWordByWordAudioChipRow(
  words: List<WordByWordEntry>,
  selectedWord: WordByWordEntry?,
  surahNumber: Int?,
  ayahNumber: Int?,
  playbackState: QuranPlaybackState,
  inkColor: Color,
  goldAccent: Color,
  emeraldAccent: Color,
  onSelectWord: (WordByWordEntry) -> Unit,
  modifier: Modifier = Modifier,
  onWordAudioError: ((String) -> Unit)? = null,
  currentPositionMsProvider: (() -> Long)? = null,
) {
  val context = LocalContext.current
  val pronouncingPosition by WordPronunciationPlayer.playingWordPosition.collectAsStateWithLifecycle()
  val syncedWordPosition = rememberSyncedActiveWordPosition(
    surahNumber = surahNumber,
    ayahNumber = ayahNumber,
    playbackState = playbackState,
    currentPositionMsProvider = currentPositionMsProvider,
  )

  DisposableEffect(surahNumber, ayahNumber) {
    onDispose {
      WordPronunciationPlayer.stop()
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    FlowRow(
      modifier = modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      words.forEach { entry ->
        val isSelected = selectedWord?.position == entry.position
        val isRecitingWord = syncedWordPosition == entry.position
        val isPronouncingWord = pronouncingPosition == entry.position
        val isHighlighted = isRecitingWord || isPronouncingWord
        val hasAudio = !entry.audioUrl.isNullOrBlank()

        val containerColor = when {
          isRecitingWord -> goldAccent.copy(alpha = 0.28f)
          isPronouncingWord || isSelected -> emeraldAccent.copy(alpha = 0.22f)
          else -> goldAccent.copy(alpha = 0.10f)
        }
        val borderColor = when {
          isRecitingWord -> goldAccent
          isPronouncingWord || isSelected -> emeraldAccent
          else -> goldAccent.copy(alpha = 0.4f)
        }
        val borderWidth = if (isHighlighted || isSelected) 1.5.dp else 0.8.dp

        Surface(
          onClick = {
            onSelectWord(entry)
            if (hasAudio) {
              WordPronunciationPlayer.playWord(
                context = context,
                wordPosition = entry.position,
                audioUrl = entry.audioUrl,
                onError = onWordAudioError,
              )
            }
          },
          shape = RoundedCornerShape(12.dp),
          color = containerColor,
          border = BorderStroke(borderWidth, borderColor),
          modifier = Modifier.testTag("mushaf_wbw_word_${entry.position}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = entry.arabicWord,
              fontFamily = ScheherazadeNewFontFamily,
              fontSize = 19.sp,
              fontWeight = if (isHighlighted || isSelected) FontWeight.Bold else FontWeight.Medium,
              color = inkColor,
            )
            if (hasAudio) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = if (isPronouncingWord) {
                  emeraldAccent
                } else if (isRecitingWord) {
                  goldAccent
                } else {
                  emeraldAccent.copy(alpha = 0.72f)
                },
                modifier = Modifier
                  .size(14.dp)
                  .testTag("mushaf_wbw_word_speaker_${entry.position}"),
              )
            }
          }
        }
      }
    }
  }
}
