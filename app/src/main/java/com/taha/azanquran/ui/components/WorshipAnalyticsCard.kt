package com.taha.azanquran.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.model.AppLanguage
import java.util.Calendar
import java.util.Locale

data class DailyPrayerBarPoint(
  val dateKey: String,
  val dayShortLabel: String,
  val fardCount: Int, // 0..5
  val quranPages: Int,
  val dhikrCount: Int,
)

data class WorshipAnalyticsSummary(
  val periodDays: Int,
  val dailyBars: List<DailyPrayerBarPoint>,
  val totalFardPrayers: Int,
  val maxPossibleFard: Int,
  val consistencyPercent: Int,
  val perfectDaysCount: Int,
  val totalQuranPages: Int,
  val totalDhikr: Int,
  val totalSunnah: Int,
)

object WorshipAnalyticsCalculator {

  fun compute(
    logs: List<WorshipLog>,
    periodDays: Int = 7,
    isArabic: Boolean = false,
    referenceCalendar: Calendar = Calendar.getInstance(),
  ): WorshipAnalyticsSummary {
    val safeDays = periodDays.coerceIn(7, 30)
    val byDate = logs.associateBy { it.dateKey }
    val dayNamesAr = arrayOf("أحد", "إثن", "ثلا", "أرب", "خمي", "جمع", "سبت")
    val dayNamesEn = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    val points = mutableListOf<DailyPrayerBarPoint>()
    var totalFard = 0
    var perfectDays = 0
    var totalQuran = 0
    var totalDhikr = 0
    var totalSunnah = 0

    for (offset in (safeDays - 1) downTo 0) {
      val cal = (referenceCalendar.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, -offset)
      }
      val key = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
      val dowIdx = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
      val shortLabel = if (isArabic) dayNamesAr[dowIdx] else dayNamesEn[dowIdx]

      val log = byDate[key]
      val fard = if (log != null) {
        listOf(log.fajrDone, log.dhuhrDone, log.asrDone, log.maghribDone, log.ishaDone).count { it }
      } else {
        0
      }
      val quran = log?.quranPages?.toInt() ?: 0
      val dhikr = log?.dhikrCount?.toInt() ?: 0
      val sunnah = log?.sunnahCount?.toInt() ?: 0

      totalFard += fard
      if (fard == 5) perfectDays++
      totalQuran += quran
      totalDhikr += dhikr
      totalSunnah += sunnah

      points += DailyPrayerBarPoint(
        dateKey = key,
        dayShortLabel = shortLabel,
        fardCount = fard,
        quranPages = quran,
        dhikrCount = dhikr,
      )
    }

    val maxPossible = safeDays * 5
    val consistency = if (maxPossible > 0) ((totalFard * 100) / maxPossible).coerceIn(0, 100) else 0

    return WorshipAnalyticsSummary(
      periodDays = safeDays,
      dailyBars = points,
      totalFardPrayers = totalFard,
      maxPossibleFard = maxPossible,
      consistencyPercent = consistency,
      perfectDaysCount = perfectDays,
      totalQuranPages = totalQuran,
      totalDhikr = totalDhikr,
      totalSunnah = totalSunnah,
    )
  }
}

/**
 * Interactive Weekly (7-day) & Monthly (30-day) Worship Analytics card featuring
 * a custom Compose Canvas Fard prayer consistency chart and key spiritual metrics.
 */
@Composable
fun WorshipAnalyticsCard(
  logs: List<WorshipLog>,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var showMonthly by remember { mutableStateOf(false) }
  val summary = remember(logs, showMonthly, isAr) {
    WorshipAnalyticsCalculator.compute(
      logs = logs,
      periodDays = if (showMonthly) 30 else 7,
      isArabic = isAr,
    )
  }
  val chartBars = remember(summary) {
    summary.dailyBars.takeLast(7)
  }

  val barActiveColor = MaterialTheme.colorScheme.primary
  val barPerfectColor = MaterialTheme.colorScheme.secondary
  val barTrackColor = MaterialTheme.colorScheme.surfaceVariant

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("worship_analytics_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.BarChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (isAr) "إحصائيات العبادة" else "Worship Analytics",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = !showMonthly,
            onClick = { showMonthly = false },
            label = { Text(if (isAr) "7 أيام" else "7D") },
            modifier = Modifier.testTag("analytics_period_7d"),
          )
          FilterChip(
            selected = showMonthly,
            onClick = { showMonthly = true },
            label = { Text(if (isAr) "30 يوماً" else "30D") },
            modifier = Modifier.testTag("analytics_period_30d"),
          )
        }
      }

      // Consistency banner
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (isAr) {
            val dayUnit = if (summary.periodDays in 3..10) "أيام" else "يوماً"
            "الالتزام بالصلوات (${summary.periodDays} $dayUnit)"
          } else {
            "Prayer Consistency (${summary.periodDays} days)"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "${summary.consistencyPercent}% • ${summary.totalFardPrayers}/${summary.maxPossibleFard}",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("analytics_consistency_value"),
        )
      }

      // 7-day Fard bar chart rendered with Compose Canvas
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(110.dp)
          .testTag("analytics_bar_chart"),
      ) {
        val count = chartBars.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.44f).coerceIn(14f, 44f)
        val maxHeight = size.height - 10f

        chartBars.forEachIndexed { idx, point ->
          val left = idx * slotWidth + (slotWidth - barWidth) / 2f
          // Background track
          drawRoundRect(
            color = barTrackColor,
            topLeft = Offset(left, 6f),
            size = Size(barWidth, maxHeight),
            cornerRadius = CornerRadius(12f, 12f),
          )
          val fraction = (point.fardCount / 5f).coerceIn(0f, 1f)
          if (fraction > 0f) {
            val filledHeight = (maxHeight * fraction).coerceAtLeast(10f)
            drawRoundRect(
              color = if (point.fardCount == 5) barPerfectColor else barActiveColor,
              topLeft = Offset(left, 6f + (maxHeight - filledHeight)),
              size = Size(barWidth, filledHeight),
              cornerRadius = CornerRadius(12f, 12f),
            )
          }
        }
      }

      // Day labels + count under bars
      Row(modifier = Modifier.fillMaxWidth()) {
        chartBars.forEach { point ->
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "${point.fardCount}/5",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = if (point.fardCount == 5) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )
            Text(
              text = point.dayShortLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      Spacer(Modifier.height(2.dp))

      // 3 Summary metric pills
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AnalyticsStatPill(
          label = if (isAr) "أيام مكتملة" else "Perfect Days",
          value = summary.perfectDaysCount.toString(),
          modifier = Modifier.weight(1f),
        )
        AnalyticsStatPill(
          label = if (isAr) "صفحات القرآن" else "Quran Pages",
          value = summary.totalQuranPages.toString(),
          modifier = Modifier.weight(1f),
        )
        AnalyticsStatPill(
          label = if (isAr) "التسبيح والذكر" else "Dhikr Total",
          value = summary.totalDhikr.toString(),
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun AnalyticsStatPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}
