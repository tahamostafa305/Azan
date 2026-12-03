package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.data.local.HifzMaskMode
import com.taha.azanquran.data.local.HifzProgressEntity
import com.taha.azanquran.data.local.HifzSpacedRepetition
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily

/**
 * Compact "Due for Review" card surfaced inside the Quran tab directory.
 * Displays memorized Surah/Ayah ranges whose spaced-repetition review date has arrived,
 * along with one-tap self-test launch and rating buttons.
 */
@Composable
fun HifzDueReviewCard(
  allEntries: List<HifzProgressEntity>,
  dueEntries: List<HifzProgressEntity>,
  language: AppLanguage,
  onOpenReviewEntry: (HifzProgressEntity) -> Unit,
  onRecordReview: (entryId: String, rememberedWell: Boolean) -> Unit,
  onDeleteEntry: (entryId: String) -> Unit,
  onStartQuickHifz: () -> Unit,
  modifier: Modifier = Modifier,
  onOpenSurahFromMap: ((Int) -> Unit)? = null,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var showAllEntries by remember { mutableStateOf(false) }
  var showVisualMap by remember { mutableStateOf(false) }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (dueEntries.isNotEmpty()) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
      } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
      },
    ),
    border = if (dueEntries.isNotEmpty()) {
      BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
    } else {
      null
    },
    modifier = modifier
      .fillMaxWidth()
      .testTag("hifz_due_review_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Default.Psychology,
            contentDescription = if (isAr) "مراجعة الحفظ" else "Hifz Review",
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = if (isAr) "مراجعة الحفظ المستحقة" else "Due for Hifz Review",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = when {
                dueEntries.isNotEmpty() -> if (isAr) {
                  "${dueEntries.size} مقطع بانتظار المراجعة • إجمالي المحفوظ ${allEntries.size}"
                } else {
                  "${dueEntries.size} range(s) due today • ${allEntries.size} saved"
                }
                allEntries.isNotEmpty() -> if (isAr) {
                  "أحسنت! لا توجد مراجعات متأخرة • ${allEntries.size} مقطع محفوظ"
                } else {
                  "All caught up! ${allEntries.size} memorized range(s) scheduled"
                }
                else -> if (isAr) {
                  "فعّل وضع اختبار الحفظ في أي سورة لحفظ المقاطع بجدولة متباعدة (1، 3، 7، 14، 30 يوماً)"
                } else {
                  "Enable Hifz Mode in any Surah to track ranges with 1d–30d spaced repetition"
                }
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (allEntries.isNotEmpty()) {
          TextButton(
            onClick = { showAllEntries = !showAllEntries },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("hifz_toggle_all_entries"),
          ) {
            Text(
              text = if (showAllEntries) {
                if (isAr) "المستحق فقط" else "Due only"
              } else {
                if (isAr) "الكل (${allEntries.size})" else "All (${allEntries.size})"
              },
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }
      }

      val visibleEntries = if (showAllEntries) allEntries.take(6) else dueEntries.take(3)
      if (visibleEntries.isEmpty() && allEntries.isEmpty()) {
        FilledTonalButton(
          onClick = onStartQuickHifz,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("hifz_start_quick_session"),
        ) {
          Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(if (isAr) "ابدأ جلسة حفظ واختبار الآن" else "Start Hifz & Self-Test Session")
        }
      } else {
        visibleEntries.forEach { entry ->
          val intervalText = HifzSpacedRepetition.intervalLabel(entry.reviewStrength, isAr)
          val surahDisplay = if (isAr) entry.surahNameAr else "${entry.surahNameEn} (${entry.surahNameAr})"
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("hifz_entry_${entry.id}"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = surahDisplay,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = if (isAr) {
                      "الآيات ${entry.startAyah}–${entry.endAyah} • الفاصل: $intervalText • المراجعات: ${entry.reviewCount}"
                    } else {
                      "Ayahs ${entry.startAyah}–${entry.endAyah} • Interval: $intervalText • Reviews: ${entry.reviewCount}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { onDeleteEntry(entry.id) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("hifz_delete_${entry.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = if (isAr) "حذف مقطع الحفظ" else "Remove Hifz range",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FilledTonalButton(
                  onClick = { onOpenReviewEntry(entry) },
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("hifz_test_now_${entry.id}"),
                ) {
                  Text(if (isAr) "اختبر" else "Test", maxLines = 1)
                }
                OutlinedButton(
                  onClick = { onRecordReview(entry.id, false) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("hifz_review_again_${entry.id}"),
                ) {
                  Text(if (isAr) "إعادة" else "Again", maxLines = 1)
                }
                FilledTonalButton(
                  onClick = { onRecordReview(entry.id, true) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("hifz_review_good_${entry.id}"),
                ) {
                  Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(if (isAr) "متقن" else "Good", maxLines = 1)
                }
              }
            }
          }
        }
      }

      OutlinedButton(
        onClick = { showVisualMap = true },
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("hifz_open_visual_map_button"),
      ) {
        Icon(
          imageVector = Icons.Default.GridView,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = if (isAr) "خريطة الحفظ (114 سورة)" else "Hifz Map (114 Surahs)",
          maxLines = 1,
        )
      }
    }
  }

  if (showVisualMap) {
    HifzVisualMapSheet(
      entries = allEntries,
      language = language,
      onSelectSurah = { surahNumber ->
        showVisualMap = false
        onOpenSurahFromMap?.invoke(surahNumber)
      },
      onDismiss = { showVisualMap = false },
    )
  }
}

/**
 * Compact memorization & audio-repeat toolbar for SurahReaderContent and FullScreenMushafScreen.
 */
@Composable
fun HifzControlStrip(
  surahNumber: Int,
  surahNameAr: String,
  surahNameEn: String,
  totalAyahsInSurah: Int,
  maskMode: HifzMaskMode,
  playbackState: QuranPlaybackState,
  matchingEntry: HifzProgressEntity?,
  language: AppLanguage,
  onSelectMaskMode: (HifzMaskMode) -> Unit,
  onSetRepeatPerAyah: (Int) -> Unit,
  onSetAyahLoopRange: (Int?, Int?) -> Unit,
  onHideAllRevealed: () -> Unit,
  onSaveMemorizedRange: (startAyah: Int, endAyah: Int) -> Unit,
  onRecordReview: (entryId: String, rememberedWell: Boolean) -> Unit,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  modifier: Modifier = Modifier,
  repeatPauseSeconds: Int = 0,
  onSelectRepeatPause: ((Int) -> Unit)? = null,
  rangeRepeatCount: Int = 0,
  onSelectRangeRepeat: ((Int) -> Unit)? = null,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val maxAyah = totalAyahsInSurah.coerceAtLeast(1)
  var loopStart by remember(surahNumber, playbackState.loopStartAyah) {
    mutableIntStateOf((playbackState.loopStartAyah ?: 1).coerceIn(1, maxAyah))
  }
  var loopEnd by remember(surahNumber, playbackState.loopEndAyah, maxAyah) {
    mutableIntStateOf((playbackState.loopEndAyah ?: minOf(5, maxAyah)).coerceIn(loopStart, maxAyah))
  }
  var savedFeedback by remember(surahNumber, loopStart, loopEnd) { mutableStateOf(false) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("hifz_control_strip"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isAr) "وضع الحفظ والاختبار الذاتي" else "Hifz & Self-Test Controls",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = accentColor,
        )
        TextButton(
          onClick = onHideAllRevealed,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("hifz_hide_all_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (isAr) "إخفاء الكل" else "Hide All")
        }
      }

      // Masking mode selector
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = maskMode == HifzMaskMode.FULL_AYAH,
          onClick = { onSelectMaskMode(HifzMaskMode.FULL_AYAH) },
          leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(15.dp)) },
          label = { Text(if (isAr) "إخفاء كامل الآية" else "Full Ayah Mask") },
          modifier = Modifier.testTag("hifz_mask_full_ayah"),
        )
        FilterChip(
          selected = maskMode == HifzMaskMode.PROGRESSIVE_WORDS,
          onClick = { onSelectMaskMode(HifzMaskMode.PROGRESSIVE_WORDS) },
          leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp)) },
          label = { Text(if (isAr) "كلمة بكلمة" else "Progressive Words") },
          modifier = Modifier.testTag("hifz_mask_progressive_words"),
        )
      }

      // Integrated QuranAudioPlayer Ayah repeat & loop controls
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Default.Repeat,
          contentDescription = if (isAr) "تكرار الآية" else "Ayah repeat",
          tint = accentColor,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = if (isAr) "تكرار:" else "Repeat:",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        listOf(1, 3, 5, 10).forEach { count ->
          FilterChip(
            selected = playbackState.repeatPerAyah == count,
            onClick = { onSetRepeatPerAyah(count) },
            label = { Text("${count}x") },
            modifier = Modifier.testTag("hifz_repeat_${count}x"),
          )
        }
      }

      // Optional Pause Gap between repeats (0, 2, 4, 6s)
      if (onSelectRepeatPause != null) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isAr) "وقفة للترديد:" else "Pause gap:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          listOf(0, 2, 4, 6).forEach { seconds ->
            FilterChip(
              selected = repeatPauseSeconds == seconds,
              onClick = { onSelectRepeatPause(seconds) },
              label = { Text(if (isAr) "${seconds}ث" else "${seconds}s") },
              modifier = Modifier.testTag("hifz_pause_${seconds}s"),
            )
          }
        }
      }

      // Optional Range Loop Count (infinite or 1, 3, 5, 10)
      if (onSelectRangeRepeat != null) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isAr) "تكرار المقطع:" else "Range loop:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          listOf(0, 1, 3, 5, 10).forEach { count ->
            FilterChip(
              selected = rangeRepeatCount == count,
              onClick = { onSelectRangeRepeat(count) },
              label = { Text(if (count == 0) "∞" else "${count}x") },
              modifier = Modifier.testTag("hifz_range_repeat_$count"),
            )
          }
        }
      }

      // Ayah loop range stepper (both Start and End adjustable) + Save to Hifz spaced repetition
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isAr) "من:" else "From:",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = {
            loopStart = (loopStart - 1).coerceAtLeast(1)
            onSetAyahLoopRange(loopStart, loopEnd)
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("hifz_loop_start_dec"),
        ) { Text("-") }
        Text(
          text = "$loopStart",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          modifier = Modifier.padding(horizontal = 2.dp),
        )
        OutlinedButton(
          onClick = {
            loopStart = (loopStart + 1).coerceAtMost(maxAyah)
            if (loopEnd < loopStart) loopEnd = loopStart
            onSetAyahLoopRange(loopStart, loopEnd)
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("hifz_loop_start_inc"),
        ) { Text("+") }

        Text(
          text = if (isAr) "إلى:" else "To:",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 4.dp),
        )
        OutlinedButton(
          onClick = {
            loopEnd = (loopEnd - 1).coerceAtLeast(1)
            if (loopStart > loopEnd) loopStart = loopEnd
            onSetAyahLoopRange(loopStart, loopEnd)
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("hifz_loop_end_dec"),
        ) { Text("-") }
        Text(
          text = "$loopEnd",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          modifier = Modifier.padding(horizontal = 2.dp),
        )
        OutlinedButton(
          onClick = {
            loopEnd = (loopEnd + 1).coerceAtMost(maxAyah)
            onSetAyahLoopRange(loopStart, loopEnd)
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("hifz_loop_end_inc"),
        ) { Text("+") }

        if (playbackState.loopStartAyah != null || playbackState.loopEndAyah != null) {
          IconButton(
            onClick = { onSetAyahLoopRange(null, null) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("hifz_clear_loop_range"),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = if (isAr) "إلغاء التكرار المحدد" else "Clear loop range",
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = {
            onSetAyahLoopRange(loopStart, loopEnd)
            onSaveMemorizedRange(loopStart, loopEnd)
            savedFeedback = true
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("hifz_save_range_button"),
        ) {
          Icon(
            imageVector = if (savedFeedback) Icons.Default.Check else Icons.Default.BookmarkAdded,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (savedFeedback) {
              if (isAr) "تم الحفظ ($loopStart–$loopEnd)" else "Saved ($loopStart–$loopEnd)"
            } else {
              if (isAr) "حفظ النطاق ($loopStart–$loopEnd)" else "Track Hifz ($loopStart–$loopEnd)"
            },
            maxLines = 1,
          )
        }
      }

      if (matchingEntry != null) {
        val nextInterval = HifzSpacedRepetition.intervalLabel(
          (matchingEntry.reviewStrength + 1).coerceAtMost(HifzSpacedRepetition.INTERVAL_DAYS.lastIndex),
          isAr,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isAr) {
              "$surahNameAr (${matchingEntry.startAyah}–${matchingEntry.endAyah})"
            } else {
              "$surahNameEn (${matchingEntry.startAyah}–${matchingEntry.endAyah})"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          OutlinedButton(
            onClick = { onRecordReview(matchingEntry.id, false) },
            modifier = Modifier.testTag("hifz_strip_review_again"),
          ) {
            Text(if (isAr) "أعد (1ي)" else "Again (1d)", maxLines = 1)
          }
          FilledTonalButton(
            onClick = { onRecordReview(matchingEntry.id, true) },
            modifier = Modifier.testTag("hifz_strip_review_good"),
          ) {
            Text(if (isAr) "متقن ($nextInterval)" else "Good ($nextInterval)", maxLines = 1)
          }
        }
      }
    }
  }
}

/**
 * Interactive Ayah text masking widget supporting Full-Ayah hiding and Progressive-Word
 * tap-to-reveal self-testing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HifzMaskedAyahContent(
  ayahNumber: Int,
  arabicText: String,
  arabicFontSizeSp: Float,
  arabicColor: Color,
  maskMode: HifzMaskMode,
  isFullAyahRevealed: Boolean,
  revealedWordIndices: Set<Int>,
  isArabicUi: Boolean,
  onToggleFullAyahReveal: () -> Unit,
  onRevealWord: (Int) -> Unit,
  onRevealNextWord: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = remember(arabicText, maskMode, revealedWordIndices, isFullAyahRevealed) {
    HifzSpacedRepetition.tokenizeForSelfTest(
      arabicText = arabicText,
      maskMode = maskMode,
      revealedIndices = revealedWordIndices,
      isFullAyahRevealed = isFullAyahRevealed,
    )
  }

  when (maskMode) {
    HifzMaskMode.FULL_AYAH -> {
      Surface(
        onClick = onToggleFullAyahReveal,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("ayah_hifz_reveal_$ayahNumber"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.Visibility,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isArabicUi) "اضغط لإظهار الآية واختبار الحفظ" else "Tap to reveal Ayah for Hifz test",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }

    HifzMaskMode.PROGRESSIVE_WORDS -> {
      val remainingHidden = tokens.count { !it.isRevealed }
      Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            tokens.forEach { token ->
              if (token.isRevealed) {
                Text(
                  text = token.word,
                  fontFamily = ScheherazadeNewFontFamily,
                  fontSize = arabicFontSizeSp.sp,
                  lineHeight = (arabicFontSizeSp * 1.55f).sp,
                  color = arabicColor,
                  textAlign = TextAlign.Right,
                  modifier = Modifier.padding(horizontal = 2.dp),
                )
              } else {
                Surface(
                  onClick = { onRevealWord(token.index) },
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                  modifier = Modifier.testTag("ayah_${ayahNumber}_word_${token.index}"),
                ) {
                  Text(
                    text = "••••",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }
        }

        if (remainingHidden > 0) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = onRevealNextWord,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("ayah_hifz_reveal_next_$ayahNumber"),
            ) {
              Text(if (isArabicUi) "إظهار الكلمة التالية" else "Next Word")
            }
            TextButton(
              onClick = onToggleFullAyahReveal,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("ayah_hifz_reveal_$ayahNumber"),
            ) {
              Text(if (isArabicUi) "إظهار الآية كاملة" else "Reveal All")
            }
          }
        }
      }
    }

    HifzMaskMode.OFF -> Unit
  }
}
