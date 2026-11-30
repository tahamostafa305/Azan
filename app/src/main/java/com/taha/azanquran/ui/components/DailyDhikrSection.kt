package com.taha.azanquran.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.audio.TasbeehHapticIntensity
import com.taha.azanquran.audio.rememberTasbeehHapticEngine
import com.taha.azanquran.data.local.DailyDhikrEntity

@Composable
fun DailyDhikrSection(
  items: List<DailyDhikrEntity>,
  todayTotal: Int,
  title: String,
  onIncrement: (DailyDhikrEntity, Int) -> Unit,
  onReset: (DailyDhikrEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val hapticEngine = rememberTasbeehHapticEngine()
  val view = LocalView.current

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = "$todayTotal",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
              .padding(horizontal = 12.dp, vertical = 4.dp)
              .testTag("daily_dhikr_total_badge"),
          )
        }
      }

      items.forEach { entry ->
        val progress = if (entry.targetCount > 0) {
          (entry.count.toFloat() / entry.targetCount.toFloat()).coerceIn(0f, 1f)
        } else {
          0f
        }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_row_${entry.phraseKey}"),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = entry.arabicPhrase,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = entry.transliteration,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "${entry.count} / ${entry.targetCount}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (entry.count >= entry.targetCount) {
                  MaterialTheme.colorScheme.secondary
                } else {
                  MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.testTag("dhikr_count_${entry.phraseKey}"),
              )
            }

            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
              color = if (entry.count >= entry.targetCount) {
                MaterialTheme.colorScheme.secondary
              } else {
                MaterialTheme.colorScheme.primary
              },
            )

            Spacer(Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilledTonalButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  val nextCount = entry.count + 1
                  when {
                    entry.targetCount > 0 && entry.count < entry.targetCount && nextCount >= entry.targetCount ->
                      hapticEngine.performGoalCompleted(TasbeehHapticIntensity.MEDIUM, view)
                    nextCount > 0 && nextCount % 33 == 0 ->
                      hapticEngine.performCycleMilestone(TasbeehHapticIntensity.MEDIUM, view)
                    else ->
                      hapticEngine.performCountTap(TasbeehHapticIntensity.MEDIUM, view)
                  }
                  onIncrement(entry, 1)
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("dhikr_inc_1_${entry.phraseKey}"),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("+1")
              }
              OutlinedButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  hapticEngine.performCountTap(TasbeehHapticIntensity.MEDIUM, view)
                  onIncrement(entry, 5)
                },
                modifier = Modifier
                  .height(48.dp)
                  .testTag("dhikr_inc_5_${entry.phraseKey}"),
              ) {
                Text("+5")
              }
              IconButton(
                onClick = {
                  hapticEngine.performResetTick(view)
                  onReset(entry)
                },
                enabled = entry.count > 0,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("dhikr_reset_${entry.phraseKey}"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = "Reset ${entry.transliteration}",
                )
              }
            }
          }
        }
      }
    }
  }
}
