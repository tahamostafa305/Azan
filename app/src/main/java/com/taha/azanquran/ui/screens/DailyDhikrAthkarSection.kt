package com.taha.azanquran.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.domain.dhikr.HisnCategory
import com.taha.azanquran.domain.dhikr.HisnSupplication
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.EnhancementScreenCopy
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.localization.TasbeehScreenCopy
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily

@Composable
internal fun DailyDhikrSummaryCard(
  copy: TasbeehScreenCopy,
  strings: AppStrings,
  todayTotal: Int,
  dailyGoal: Int,
  completedTargets: Int,
  totalTargets: Int,
  overallProgress: Float,
  editGoalLabel: String,
  onEditGoal: (() -> Unit)?,
) {
  val paletteAccents = LocalTahaPaletteColors.current
  val ivoryText = Color(0xFFF4F1EA)
  val luminousGold = paletteAccents.goldAccent

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    border = BorderStroke(1.dp, luminousGold.copy(alpha = 0.42f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.linearGradient(paletteAccents.heroGradient))
        .padding(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = copy.totalTodayLabel,
            style = MaterialTheme.typography.labelLarge,
            color = ivoryText.copy(alpha = 0.82f),
          )
          Spacer(Modifier.height(4.dp))
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "$todayTotal",
              style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
              color = luminousGold,
              modifier = Modifier.testTag("dhikr_screen_total_count"),
            )
            Text(
              text = "/ $dailyGoal",
              style = MaterialTheme.typography.titleMedium,
              color = ivoryText.copy(alpha = 0.78f),
              modifier = Modifier
                .padding(bottom = 4.dp)
                .testTag("dhikr_screen_daily_goal"),
            )
          }
        }
        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = Color(0x28FFFFFF),
            border = BorderStroke(1.dp, luminousGold.copy(alpha = 0.4f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = luminousGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "$completedTargets / $totalTargets ${strings.dhikrTargetsCompletedLabel}",
                style = MaterialTheme.typography.labelLarge,
                color = ivoryText,
                modifier = Modifier.testTag("dhikr_screen_completed_targets"),
              )
            }
          }
          if (onEditGoal != null) {
            AssistChip(
              onClick = onEditGoal,
              leadingIcon = {
                Icon(
                  Icons.Default.Edit,
                  contentDescription = null,
                  tint = luminousGold,
                  modifier = Modifier.size(14.dp),
                )
              },
              label = {
                Text(
                  editGoalLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = ivoryText,
                )
              },
              border = BorderStroke(1.dp, luminousGold.copy(alpha = 0.45f)),
              modifier = Modifier.testTag("dhikr_edit_overall_goal_button"),
            )
          }
        }
      }
      Spacer(Modifier.height(14.dp))
      LinearProgressIndicator(
        progress = { overallProgress },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(4.dp)),
        color = luminousGold,
        trackColor = ivoryText.copy(alpha = 0.18f),
      )
    }
  }
}

@Composable
internal fun DhikrGoalItemCard(
  entry: DailyDhikrEntity,
  strings: AppStrings,
  isSelectedActive: Boolean,
  onSelectActive: () -> Unit,
  onIncrement: (Int) -> Unit,
  onReset: () -> Unit,
  editTargetContentDesc: String = "Edit goal",
  onEditTarget: (() -> Unit)? = null,
  onExportAsCard: (() -> Unit)? = null,
) {
  val isGoalReached = entry.targetCount > 0 && entry.count >= entry.targetCount
  val progress = if (entry.targetCount > 0) {
    (entry.count.toFloat() / entry.targetCount.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dhikr_screen_card_${entry.phraseKey}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isGoalReached) {
        MaterialTheme.colorScheme.secondaryContainer
      } else {
        MaterialTheme.colorScheme.surfaceContainer
      }
    ),
    border = if (isSelectedActive) {
      BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
      null
    },
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .clickable(onClick = onSelectActive),
        ) {
          Text(
            text = entry.arabicPhrase,
            style = MaterialTheme.typography.headlineSmall.copy(
              fontFamily = ScheherazadeNewFontFamily,
              fontWeight = FontWeight.Bold,
            ),
            color = if (isGoalReached) {
              MaterialTheme.colorScheme.onSecondaryContainer
            } else {
              MaterialTheme.colorScheme.onSurface
            },
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = entry.transliteration,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isGoalReached) {
              MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isGoalReached) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
          }
          if (onExportAsCard != null) {
            IconButton(
              onClick = onExportAsCard,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("dhikr_export_card_${entry.phraseKey}"),
            ) {
              Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.Image,
                contentDescription = "Export Dhikr as Card",
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Text(
            text = "${entry.count} / ${entry.targetCount}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isGoalReached) {
              MaterialTheme.colorScheme.onSecondaryContainer
            } else {
              MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.testTag("dhikr_screen_count_${entry.phraseKey}"),
          )
          if (onEditTarget != null) {
            IconButton(
              onClick = onEditTarget,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("dhikr_edit_target_${entry.phraseKey}"),
            ) {
              Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "$editTargetContentDesc ${entry.transliteration}",
                tint = if (isGoalReached) {
                  MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp)),
        color = if (isGoalReached) {
          MaterialTheme.colorScheme.secondary
        } else {
          MaterialTheme.colorScheme.primary
        },
      )

      Spacer(Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = { onIncrement(1) },
          modifier = Modifier
            .weight(1.4f)
            .height(48.dp)
            .testTag("dhikr_screen_inc1_${entry.phraseKey}"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("+1")
        }
        FilledTonalButton(
          onClick = { onIncrement(5) },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("dhikr_screen_inc5_${entry.phraseKey}"),
        ) {
          Text("+5")
        }
        OutlinedButton(
          onClick = { onIncrement(33) },
          modifier = Modifier
            .height(48.dp)
            .testTag("dhikr_screen_inc33_${entry.phraseKey}"),
        ) {
          Text("+33")
        }
        IconButton(
          onClick = onReset,
          enabled = entry.count > 0,
          modifier = Modifier
            .size(48.dp)
            .testTag("dhikr_screen_reset_${entry.phraseKey}"),
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "${strings.resetCount} ${entry.transliteration}",
          )
        }
      }
    }
  }
}

@Composable
internal fun AthkarDailyGuideHeaderCard(
  copy: EnhancementScreenCopy,
  language: AppLanguage = AppLanguage.EN,
  selectedPeriod: String,
  onSelectPeriod: (String) -> Unit,
  selectedCategory: HisnCategory,
  onSelectCategory: (HisnCategory) -> Unit,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  focusModeEnabled: Boolean = false,
  onToggleFocusMode: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val plusCopy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val athkarAudioState by QuranRadioPlayer.state.collectAsStateWithLifecycle()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("athkar_daily_guide_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = plusCopy.hisnSectionTitle,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        val targetStationId = if (selectedCategory == HisnCategory.MORNING_EVENING && selectedPeriod == "EVENING") {
          "athkar_masa"
        } else {
          "cairo_quran"
        }
        val audioActive = (athkarAudioState.isPlaying || athkarAudioState.isBuffering) &&
          athkarAudioState.currentStation?.id == targetStationId
        FilledTonalButton(
          onClick = {
            if (audioActive) {
              QuranRadioPlayer.stop()
            } else {
              val station = QuranRadioPlayer.stations.firstOrNull { it.id == targetStationId }
                ?: QuranRadioPlayer.stations.first()
              QuranRadioPlayer.playStation(context, station)
            }
          },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("athkar_audio_toggle_button"),
        ) {
          Icon(
            imageVector = if (audioActive) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = when {
              athkarAudioState.isBuffering -> if (isAr) "جارٍ التحميل..." else "Loading..."
              audioActive -> if (isAr) "إيقاف البث" else "Stop Stream"
              targetStationId == "athkar_masa" -> if (isAr) "بث أذكار المساء" else "Evening Radio"
              else -> if (isAr) "إذاعة القرآن" else "Quran Radio"
            },
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(plusCopy.hisnSearchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("hisn_search_input"),
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HisnCategory.entries.forEach { category ->
          FilterChip(
            selected = selectedCategory == category,
            onClick = { onSelectCategory(category) },
            label = { Text(category.label(language), maxLines = 1) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("hisn_category_${category.key}"),
          )
        }
      }

      if (selectedCategory == HisnCategory.MORNING_EVENING || onToggleFocusMode != null) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (selectedCategory == HisnCategory.MORNING_EVENING) {
            FilterChip(
              selected = selectedPeriod == "MORNING",
              onClick = { onSelectPeriod("MORNING") },
              leadingIcon = { Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text(copy.athkarMorningTab) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("athkar_tab_morning"),
            )
            FilterChip(
              selected = selectedPeriod == "EVENING",
              onClick = { onSelectPeriod("EVENING") },
              leadingIcon = { Icon(Icons.Default.NightsStay, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text(copy.athkarEveningTab) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("athkar_tab_evening"),
            )
          }
          if (onToggleFocusMode != null) {
            FilterChip(
              selected = focusModeEnabled,
              onClick = onToggleFocusMode,
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.ViewCarousel,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(if (isAr) "وضع التركيز" else "Focus Deck") },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("athkar_focus_deck_toggle"),
            )
          }
        }
      }
    }
  }
}

internal fun LazyListScope.hisnAthkarGuideSection(
  copy: EnhancementScreenCopy,
  language: AppLanguage,
  selectedPeriod: String,
  onSelectPeriod: (String) -> Unit,
  selectedCategory: HisnCategory,
  onSelectCategory: (HisnCategory) -> Unit,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  focusModeEnabled: Boolean,
  onToggleFocusMode: () -> Unit,
  filteredSupplications: List<HisnSupplication>,
  tapProgress: Map<String, Int>,
  onPersistCount: (String, Int) -> Unit,
  onExportAsCard: (HisnSupplication) -> Unit,
) {
  item(key = "athkar_daily_guide", contentType = "athkar_guide_header") {
    AthkarDailyGuideHeaderCard(
      copy = copy,
      language = language,
      selectedPeriod = selectedPeriod,
      onSelectPeriod = onSelectPeriod,
      selectedCategory = selectedCategory,
      onSelectCategory = onSelectCategory,
      searchQuery = searchQuery,
      onSearchQueryChange = onSearchQueryChange,
      focusModeEnabled = focusModeEnabled,
      onToggleFocusMode = onToggleFocusMode,
    )
  }

  if (focusModeEnabled) {
    item(key = "athkar_focus_deck", contentType = "athkar_focus_deck") {
      HisnFocusDeckPager(
        supplications = filteredSupplications,
        language = language,
        tapProgress = tapProgress,
        onTapCount = { supplication, nextCount ->
          onPersistCount(supplication.id, nextCount)
        },
        onResetCount = { supplication ->
          onPersistCount(supplication.id, 0)
        },
        onExportAsCard = onExportAsCard,
      )
    }
  } else {
    items(
      items = filteredSupplications,
      key = { "hisn_${it.id}" },
      contentType = { "hisn_supplication" },
    ) { supplication ->
      val currentDone = tapProgress[supplication.id] ?: 0
      HisnSupplicationItemCard(
        supplication = supplication,
        language = language,
        currentDone = currentDone,
        onTapCount = {
          val targetCount = supplication.targetCountInt
          if (currentDone < targetCount) {
            onPersistCount(supplication.id, currentDone + 1)
          }
        },
        onResetCount = { onPersistCount(supplication.id, 0) },
        onExportAsCard = { onExportAsCard(supplication) },
      )
    }
  }
}

@Composable
internal fun HisnFocusDeckPager(
  supplications: List<HisnSupplication>,
  language: AppLanguage,
  tapProgress: Map<String, Int>,
  onTapCount: (HisnSupplication, Int) -> Unit,
  onResetCount: (HisnSupplication) -> Unit,
  onExportAsCard: ((HisnSupplication) -> Unit)? = null,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  if (supplications.isEmpty()) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("athkar_focus_deck_empty"),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (isAr) "لا توجد أذكار مطابقة" else "No matching supplications",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
    return
  }

  val pagerState = rememberPagerState(pageCount = { supplications.size })
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val deckKey = remember(supplications) { supplications.joinToString(",") { it.id } }
  LaunchedEffect(deckKey) {
    if (pagerState.currentPage != 0) {
      pagerState.scrollToPage(0)
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Text(
          text = "${pagerState.currentPage + 1} / ${supplications.size}",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("athkar_focus_deck_progress"),
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
            scope.launch { pagerState.animateScrollToPage(prev) }
          },
          enabled = pagerState.currentPage > 0,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("athkar_focus_deck_prev"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = if (isAr) "الذكر السابق" else "Previous supplication",
          )
        }
        IconButton(
          onClick = {
            val next = (pagerState.currentPage + 1).coerceAtMost(supplications.lastIndex)
            scope.launch { pagerState.animateScrollToPage(next) }
          },
          enabled = pagerState.currentPage < supplications.lastIndex,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("athkar_focus_deck_next"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (isAr) "الذكر التالي" else "Next supplication",
          )
        }
      }
    }

    LinearProgressIndicator(
      progress = { (pagerState.currentPage + 1).toFloat() / supplications.size.coerceAtLeast(1).toFloat() },
      modifier = Modifier
        .fillMaxWidth()
        .height(5.dp)
        .clip(RoundedCornerShape(3.dp)),
    )

    HorizontalPager(
      state = pagerState,
      pageSpacing = 12.dp,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("athkar_focus_deck_pager"),
    ) { page ->
      val supplication = supplications.getOrNull(page) ?: return@HorizontalPager
      val currentDone = tapProgress[supplication.id] ?: 0
      val targetCount = supplication.targetCountInt
      val isCompleted = currentDone >= targetCount

      val triggerFocusTap: () -> Unit = {
        if (!isCompleted) {
          val willComplete = currentDone + 1 >= targetCount
          haptics.performHapticFeedback(
            if (willComplete) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
          )
          onTapCount(supplication, currentDone + 1)
          if (currentDone + 1 == targetCount) {
            val next = page + 1
            if (next < supplications.size) {
              scope.launch {
                pagerState.animateScrollToPage(next)
              }
            }
          }
        }
      }

      Surface(
        onClick = triggerFocusTap,
        shape = RoundedCornerShape(24.dp),
        color = if (isCompleted) {
          MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        } else {
          MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
          width = 1.dp,
          color = if (isCompleted) {
            MaterialTheme.colorScheme.secondary
          } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
          },
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("hisn_focus_card_${supplication.id}"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (language == AppLanguage.AR) supplication.titleAr else supplication.titleEn,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            HisnSupplicationActionIcons(
              supplication = supplication,
              exportTag = "hisn_focus_export_${supplication.id}",
              onExportAsCard = onExportAsCard?.let { export -> { export(supplication) } },
            )
          }

          Text(
            text = supplication.arabicText,
            style = MaterialTheme.typography.headlineSmall.copy(
              fontFamily = ScheherazadeNewFontFamily,
              fontSize = 24.sp,
              lineHeight = 42.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )

          if (language != AppLanguage.AR) {
            Text(
              text = supplication.translationEn,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = supplication.reference,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.weight(1f),
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = { onResetCount(supplication) },
                enabled = currentDone > 0,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("hisn_focus_reset_${supplication.id}"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = if (isAr) "إعادة التعيين" else "Reset counter",
                  modifier = Modifier.size(18.dp),
                )
              }
              FilledTonalButton(
                onClick = triggerFocusTap,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("hisn_focus_count_${supplication.id}"),
              ) {
                if (isCompleted) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                } else {
                  Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                }
                Text(
                  text = if (isCompleted) {
                    if (isAr) "تم ($currentDone/$targetCount)" else "Done ($currentDone/$targetCount)"
                  } else {
                    "$currentDone / $targetCount"
                  },
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HisnSupplicationActionIcons(
  supplication: HisnSupplication,
  exportTag: String,
  onExportAsCard: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  Row(verticalAlignment = Alignment.CenterVertically) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
      Text(
        text = supplication.repetition,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
      )
    }
    IconButton(
      onClick = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(supplication.titleEn, supplication.arabicText))
      },
      modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
      Icon(Icons.Default.ContentCopy, contentDescription = "Copy supplication", modifier = Modifier.size(17.dp))
    }
    if (onExportAsCard != null) {
      IconButton(
        onClick = onExportAsCard,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag(exportTag),
      ) {
        Icon(
          imageVector = Icons.Default.Image,
          contentDescription = "Export as Card",
          modifier = Modifier.size(17.dp),
        )
      }
    }
    IconButton(
      onClick = {
        val text = "${supplication.arabicText}\n\n${supplication.translationEn}\n[${supplication.reference}]"
        val intent = Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_TEXT, text)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, supplication.titleEn)) }
      },
      modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
      Icon(Icons.Default.Share, contentDescription = "Share supplication", modifier = Modifier.size(17.dp))
    }
  }
}

@Composable
internal fun HisnSupplicationItemCard(
  supplication: HisnSupplication,
  language: AppLanguage,
  currentDone: Int,
  onTapCount: () -> Unit,
  onResetCount: () -> Unit,
  onExportAsCard: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val targetCount = supplication.targetCountInt
  val isCompleted = currentDone >= targetCount

  val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
  val triggerTapWithHaptics: () -> Unit = {
    if (!isCompleted) {
      val willComplete = currentDone + 1 >= targetCount
      haptics.performHapticFeedback(
        if (willComplete) {
          androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
        } else {
          androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
        },
      )
      onTapCount()
    }
  }

  Surface(
    onClick = triggerTapWithHaptics,
    shape = RoundedCornerShape(16.dp),
    color = if (isCompleted) {
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    } else {
      MaterialTheme.colorScheme.surfaceContainer
    },
    border = BorderStroke(
      width = 1.dp,
      color = if (isCompleted) {
        MaterialTheme.colorScheme.secondary
      } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
      },
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("hisn_item_${supplication.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (language == AppLanguage.AR) supplication.titleAr else supplication.titleEn,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        HisnSupplicationActionIcons(
          supplication = supplication,
          exportTag = "hisn_export_card_${supplication.id}",
          onExportAsCard = onExportAsCard,
        )
      }
      Text(
        text = supplication.arabicText,
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = ScheherazadeNewFontFamily,
          lineHeight = 30.sp,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
      )
      if (language != AppLanguage.AR) {
        Text(
          text = supplication.translationEn,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = supplication.reference,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.weight(1f),
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (currentDone > 0) {
            IconButton(
              onClick = onResetCount,
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Reset counter",
                modifier = Modifier.size(16.dp),
              )
            }
          }
          FilledTonalButton(
            onClick = triggerTapWithHaptics,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("hisn_count_${supplication.id}"),
          ) {
            if (isCompleted) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
            }
            Text(
              text = if (isCompleted) {
                if (isAr) "تم ($currentDone/$targetCount)" else "Done ($currentDone/$targetCount)"
              } else {
                "$currentDone / $targetCount"
              },
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }
  }
}
