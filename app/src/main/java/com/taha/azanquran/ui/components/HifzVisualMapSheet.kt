package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.HifzProgressEntity
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.quran.HifzVisualMapCalculator
import com.taha.azanquran.domain.quran.JuzHifzCell
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.SurahHifzCell
import com.taha.azanquran.domain.quran.SurahHifzStatus

private enum class HifzMapTab {
  SURAHS,
  JUZ,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HifzVisualMapSheet(
  entries: List<HifzProgressEntity>,
  language: AppLanguage,
  onSelectSurah: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val summary = remember(entries) { HifzVisualMapCalculator.compute(entries) }
  var selectedTab by remember { mutableStateOf(HifzMapTab.SURAHS) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("hifz_visual_map_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Sheet header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isAr) "خريطة الحفظ البصرية" else "Visual Hifz Map",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
          Text(
            text = if (isAr) {
              "تتبّع إتقان السور الـ 114 والأجزاء الـ 30"
            } else {
              "Track mastery across all 114 Surahs & 30 Juz"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = if (isAr) "إغلاق" else "Close",
          )
        }
      }

      // Overall progress & legend card
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        modifier = Modifier.fillMaxWidth(),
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
            Column {
              Text(
                text = "${summary.overallPercent}%",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = if (isAr) {
                  "${summary.totalMemorizedAyahs} / ${summary.totalQuranAyahs} آية"
                } else {
                  "${summary.totalMemorizedAyahs} / ${summary.totalQuranAyahs} ayahs"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "${summary.masteredSurahsCount} / 114",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              )
              Text(
                text = if (isAr) "سورة متقنة" else "Mastered Surahs",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          LinearProgressIndicator(
            progress = {
              if (summary.totalQuranAyahs <= 0) {
                0f
              } else {
                (summary.totalMemorizedAyahs.toFloat() / summary.totalQuranAyahs.toFloat())
                  .coerceIn(0f, 1f)
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(999.dp)),
          )

          // Color legend
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            HifzLegendItem(
              color = statusContainerColor(SurahHifzStatus.MASTERED),
              label = if (isAr) "متقن" else "Mastered",
            )
            HifzLegendItem(
              color = statusContainerColor(SurahHifzStatus.IN_PROGRESS),
              label = if (isAr) "قيد الحفظ" else "In Progress",
            )
            HifzLegendItem(
              color = statusContainerColor(SurahHifzStatus.DUE_REVIEW),
              label = if (isAr) "مستحق" else "Due",
            )
            HifzLegendItem(
              color = statusContainerColor(SurahHifzStatus.NOT_STARTED),
              label = if (isAr) "لم يبدأ" else "Unstarted",
            )
          }
        }
      }

      // Segmented toggle between 114 Surahs and 30 Juz
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedTab == HifzMapTab.SURAHS,
          onClick = { selectedTab = HifzMapTab.SURAHS },
          label = {
            Text(
              text = if (isAr) "114 سورة" else "114 Surahs",
              modifier = Modifier.fillMaxWidth(),
              textAlign = TextAlign.Center,
            )
          },
          modifier = Modifier
            .weight(1f)
            .testTag("hifz_map_tab_surahs"),
        )
        FilterChip(
          selected = selectedTab == HifzMapTab.JUZ,
          onClick = { selectedTab = HifzMapTab.JUZ },
          label = {
            Text(
              text = if (isAr) "30 جزءاً" else "30 Juz",
              modifier = Modifier.fillMaxWidth(),
              textAlign = TextAlign.Center,
            )
          },
          modifier = Modifier
            .weight(1f)
            .testTag("hifz_map_tab_juz"),
        )
      }

      // Heatmap grid
      when (selectedTab) {
        HifzMapTab.SURAHS -> {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 68.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 420.dp),
          ) {
            items(summary.surahCells, key = { it.surahNumber }) { cell ->
              SurahHeatmapTile(
                cell = cell,
                isAr = isAr,
                onClick = {
                  onSelectSurah(cell.surahNumber)
                  onDismiss()
                },
              )
            }
          }
        }

        HifzMapTab.JUZ -> {
          LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 420.dp),
          ) {
            items(summary.juzCells, key = { it.juzNumber }) { cell ->
              JuzHeatmapTile(
                cell = cell,
                isAr = isAr,
                onClick = {
                  val startSurah = QuranCatalog.juzIndex
                    .getOrNull(cell.juzNumber - 1)
                    ?.startSurah
                    ?: 1
                  onSelectSurah(startSurah)
                  onDismiss()
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HifzLegendItem(
  color: Color,
  label: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(10.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
private fun SurahHeatmapTile(
  cell: SurahHifzCell,
  isAr: Boolean,
  onClick: () -> Unit,
) {
  val bgColor = statusContainerColor(cell.status)
  val borderColor = statusBorderColor(cell.status)
  val textColor = statusContentColor(cell.status)
  val pct = (cell.coverageFraction * 100f).toInt()

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = "${cell.surahNumber}",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = textColor,
      )
      Text(
        text = if (isAr) cell.nameAr.removePrefix("سُورَةُ ").trim() else cell.nameEn,
        style = MaterialTheme.typography.labelSmall,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
      if (cell.memorizedAyahs > 0) {
        Text(
          text = "$pct%",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = textColor.copy(alpha = 0.85f),
          maxLines = 1,
        )
      } else {
        Spacer(Modifier.height(2.dp))
      }
    }
  }
}

@Composable
private fun JuzHeatmapTile(
  cell: JuzHifzCell,
  isAr: Boolean,
  onClick: () -> Unit,
) {
  val bgColor = statusContainerColor(cell.status)
  val borderColor = statusBorderColor(cell.status)
  val textColor = statusContentColor(cell.status)
  val pct = (cell.averageCoverage * 100f).toInt()

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = if (isAr) "الجزء ${cell.juzNumber}" else "Juz ${cell.juzNumber}",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = textColor,
        maxLines = 1,
      )
      Text(
        text = "${cell.memorizedSurahs}/${cell.totalSurahs} • $pct%",
        style = MaterialTheme.typography.labelSmall,
        color = textColor.copy(alpha = 0.85f),
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun statusContainerColor(status: SurahHifzStatus): Color = when (status) {
  SurahHifzStatus.MASTERED -> Color(0xFF1B5E20).copy(alpha = 0.22f)
  SurahHifzStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
  SurahHifzStatus.DUE_REVIEW -> Color(0xFFE65100).copy(alpha = 0.20f)
  SurahHifzStatus.NOT_STARTED -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
}

@Composable
private fun statusBorderColor(status: SurahHifzStatus): Color = when (status) {
  SurahHifzStatus.MASTERED -> Color(0xFF2E7D32).copy(alpha = 0.65f)
  SurahHifzStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
  SurahHifzStatus.DUE_REVIEW -> Color(0xFFEF6C00).copy(alpha = 0.65f)
  SurahHifzStatus.NOT_STARTED -> MaterialTheme.colorScheme.outlineVariant
}

@Composable
private fun statusContentColor(status: SurahHifzStatus): Color = when (status) {
  SurahHifzStatus.MASTERED -> MaterialTheme.colorScheme.onSurface
  SurahHifzStatus.IN_PROGRESS -> MaterialTheme.colorScheme.onPrimaryContainer
  SurahHifzStatus.DUE_REVIEW -> MaterialTheme.colorScheme.onSurface
  SurahHifzStatus.NOT_STARTED -> MaterialTheme.colorScheme.onSurfaceVariant
}
