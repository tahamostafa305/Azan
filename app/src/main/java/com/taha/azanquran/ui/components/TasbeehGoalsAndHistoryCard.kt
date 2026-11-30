package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.DhikrDailyHistoryRow
import com.taha.azanquran.domain.model.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DhikrDayPoint(
  val dateKey: String,
  val shortLabel: String,
  val count: Int,
  val goalMet: Boolean,
)

data class DhikrProgressSummary(
  val points: List<DhikrDayPoint>,
  val periodTotal: Int,
  val dailyAverage: Int,
  val goalMetDays: Int,
  val currentGoalStreak: Int,
  val dailyGoal: Int,
)

object DhikrProgressCalculator {
  fun compute(
    historyRows: List<DhikrDailyHistoryRow>,
    todayDateKey: String,
    todayTotal: Int,
    dailyGoal: Int,
    rangeDays: Int = 7,
  ): DhikrProgressSummary {
    val safeGoal = dailyGoal.coerceAtLeast(1)
    val safeRange = rangeDays.coerceIn(7, 30)
    val countByDate = historyRows.associate { it.dateKey to it.totalCount }.toMutableMap()
    val existingToday = countByDate[todayDateKey] ?: 0
    if (todayTotal > existingToday) {
      countByDate[todayDateKey] = todayTotal
    }

    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("d", Locale.US)
    val baseCal = Calendar.getInstance().apply {
      runCatching { sdf.parse(todayDateKey) }.getOrNull()?.let { time = it }
    }

    val points = (safeRange - 1 downTo 0).map { offset ->
      val cal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
      val key = sdf.format(cal.time)
      val count = countByDate[key] ?: 0
      DhikrDayPoint(
        dateKey = key,
        shortLabel = dayFmt.format(cal.time),
        count = count,
        goalMet = count >= safeGoal,
      )
    }

    val periodTotal = points.sumOf { it.count }
    val activeDays = points.count { it.count > 0 }.coerceAtLeast(1)
    val dailyAverage = periodTotal / activeDays
    val goalMetDays = points.count { it.goalMet }

    // Streak counting backward from today (or yesterday if today hasn't reached goal yet)
    var streak = 0
    val reversed = points.asReversed()
    val startIndex = if (reversed.isNotEmpty() && !reversed[0].goalMet && reversed.size > 1 && reversed[1].goalMet) 1 else 0
    for (i in startIndex until reversed.size) {
      if (reversed[i].goalMet) streak++ else break
    }

    return DhikrProgressSummary(
      points = points,
      periodTotal = periodTotal,
      dailyAverage = dailyAverage,
      goalMetDays = goalMetDays,
      currentGoalStreak = streak,
      dailyGoal = safeGoal,
    )
  }
}

internal data class DhikrGoalsHistoryCopy(
  val progressOverTimeTitle: String,
  val range7d: String,
  val range30d: String,
  val goalStreakLabel: String,
  val dailyAvgLabel: String,
  val goalsMetLabel: String,
  val periodTotalLabel: String,
  val goalLineLegend: (Int) -> String,
  val emptyHistoryHint: String,
  val editDailyGoalLabel: String,
  val editGoalDialogTitle: String,
  val customGoalInputLabel: String,
  val addCustomDhikrLabel: String,
  val addCustomDialogTitle: String,
  val arabicPhraseHint: String,
  val transliterationHint: String,
  val dailyTargetHint: String,
  val saveLabel: String,
  val cancelLabel: String,
  val editTargetContentDesc: String,
) {
  companion object {
    fun forLanguage(language: AppLanguage): DhikrGoalsHistoryCopy = when (language) {
      AppLanguage.AR -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "تقدّم الأذكار عبر الوقت",
        range7d = "7 أيام",
        range30d = "30 يوماً",
        goalStreakLabel = "سلسلة الهدف",
        dailyAvgLabel = "المتوسط اليومي",
        goalsMetLabel = "أيام تحقق الهدف",
        periodTotalLabel = "إجمالي الفترة",
        goalLineLegend = { g -> "خط الهدف اليومي: $g تسبيحة" },
        emptyHistoryHint = "ابدأ التسبيح اليوم ليظهر تقدمك اليومي على الرسم البياني.",
        editDailyGoalLabel = "تعديل الهدف",
        editGoalDialogTitle = "تحديد هدف الأذكار اليومي",
        customGoalInputLabel = "العدد المستهدف يومياً",
        addCustomDhikrLabel = "إضافة ذكر مخصص",
        addCustomDialogTitle = "إضافة ذكر جديد بهدف يومي",
        arabicPhraseHint = "نص الذكر (مثال: لا حول ولا قوة إلا بالله)",
        transliterationHint = "الاسم المختصر (اختياري)",
        dailyTargetHint = "الهدف اليومي",
        saveLabel = "حفظ",
        cancelLabel = "إلغاء",
        editTargetContentDesc = "تعديل هدف الذكر",
      )
      AppLanguage.UR -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "ذکر کی پیشرفت",
        range7d = "7 دن",
        range30d = "30 دن",
        goalStreakLabel = "ہدف سلسلہ",
        dailyAvgLabel = "روزانہ اوسط",
        goalsMetLabel = "مکمل دن",
        periodTotalLabel = "کل تعداد",
        goalLineLegend = { g -> "روزانہ ہدف: $g" },
        emptyHistoryHint = "آج تسبیح شروع کریں تاکہ گراف میں پیشرفت نظر آئے۔",
        editDailyGoalLabel = "ہدف بدلیں",
        editGoalDialogTitle = "روزانہ ذکر کا ہدف مقرر کریں",
        customGoalInputLabel = "روزانہ ہدف",
        addCustomDhikrLabel = "نیا ذکر شامل کریں",
        addCustomDialogTitle = "اپنا ذکر اور روزانہ ہدف شامل کریں",
        arabicPhraseHint = "ذکر کا متن",
        transliterationHint = "مختصر نام (اختیاری)",
        dailyTargetHint = "روزانہ ہدف",
        saveLabel = "محفوظ کریں",
        cancelLabel = "منسوخ",
        editTargetContentDesc = "ہدف تبدیل کریں",
      )
      AppLanguage.TR -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "Zaman İçinde Zikir İlerlemesi",
        range7d = "7 Gün",
        range30d = "30 Gün",
        goalStreakLabel = "Hedef Serisi",
        dailyAvgLabel = "Günlük Ort.",
        goalsMetLabel = "Hedefe Ulaşılan",
        periodTotalLabel = "Dönem Toplamı",
        goalLineLegend = { g -> "Günlük Hedef Çizgisi: $g" },
        emptyHistoryHint = "İlerlemenizi takip etmek için bugün tesbihe başlayın.",
        editDailyGoalLabel = "Hedefi Düzenle",
        editGoalDialogTitle = "Günlük Zikir Hedefi Belirle",
        customGoalInputLabel = "Günlük hedef sayısı",
        addCustomDhikrLabel = "Özel Zikir Ekle",
        addCustomDialogTitle = "Günlük Hedefli Özel Zikir",
        arabicPhraseHint = "Zikir metni",
        transliterationHint = "Kısa başlık (isteğe bağlı)",
        dailyTargetHint = "Günlük hedef",
        saveLabel = "Kaydet",
        cancelLabel = "İptal",
        editTargetContentDesc = "Zikir hedefini düzenle",
      )
      AppLanguage.ID -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "Progres Dzikir dari Waktu ke Waktu",
        range7d = "7 Hari",
        range30d = "30 Hari",
        goalStreakLabel = "Streak Target",
        dailyAvgLabel = "Rata-rata Harian",
        goalsMetLabel = "Target Tercapai",
        periodTotalLabel = "Total Periode",
        goalLineLegend = { g -> "Garis Target Harian: $g" },
        emptyHistoryHint = "Mulai bertasbih hari ini untuk melihat grafik progres harian.",
        editDailyGoalLabel = "Atur Target",
        editGoalDialogTitle = "Atur Target Dzikir Harian",
        customGoalInputLabel = "Jumlah target harian",
        addCustomDhikrLabel = "Tambah Dzikir Kustom",
        addCustomDialogTitle = "Tambah Dzikir & Target Harian",
        arabicPhraseHint = "Teks dzikir",
        transliterationHint = "Label singkat (opsional)",
        dailyTargetHint = "Target harian",
        saveLabel = "Simpan",
        cancelLabel = "Batal",
        editTargetContentDesc = "Ubah target dzikir",
      )
      AppLanguage.FR -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "Progression du Dhikr dans le Temps",
        range7d = "7 Jours",
        range30d = "30 Jours",
        goalStreakLabel = "Série d'Objectif",
        dailyAvgLabel = "Moy. Quotidienne",
        goalsMetLabel = "Objectifs Atteints",
        periodTotalLabel = "Total Période",
        goalLineLegend = { g -> "Objectif quotidien : $g" },
        emptyHistoryHint = "Commencez votre tasbih aujourd'hui pour voir votre progression.",
        editDailyGoalLabel = "Modifier l'Objectif",
        editGoalDialogTitle = "Définir l'Objectif Quotidien",
        customGoalInputLabel = "Objectif quotidien",
        addCustomDhikrLabel = "Ajouter un Dhikr",
        addCustomDialogTitle = "Nouveau Dhikr Personnalisé",
        arabicPhraseHint = "Phrase de dhikr",
        transliterationHint = "Libellé court (optionnel)",
        dailyTargetHint = "Objectif quotidien",
        saveLabel = "Enregistrer",
        cancelLabel = "Annuler",
        editTargetContentDesc = "Modifier l'objectif du dhikr",
      )
      AppLanguage.MS -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "Kemajuan Zikir Mengikut Masa",
        range7d = "7 Hari",
        range30d = "30 Hari",
        goalStreakLabel = "Siri Sasaran",
        dailyAvgLabel = "Purata Harian",
        goalsMetLabel = "Sasaran Dicapai",
        periodTotalLabel = "Jumlah Tempoh",
        goalLineLegend = { g -> "Garis Sasaran Harian: $g" },
        emptyHistoryHint = "Ketuk pembilang Tasbih hari ini untuk mula merekod sejarah harian anda.",
        editDailyGoalLabel = "Tetap Sasaran",
        editGoalDialogTitle = "Tetapkan Sasaran Zikir Harian",
        customGoalInputLabel = "Jumlah sasaran harian",
        addCustomDhikrLabel = "Tambah Zikir Tersuai",
        addCustomDialogTitle = "Tambah Zikir & Sasaran Harian",
        arabicPhraseHint = "Lafaz zikir (Arab atau teks)",
        transliterationHint = "Label ringkas (pilihan)",
        dailyTargetHint = "Sasaran harian",
        saveLabel = "Simpan",
        cancelLabel = "Batal",
        editTargetContentDesc = "Edit sasaran zikir",
      )
      AppLanguage.BN -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "সময়ের সাথে জিকিরের অগ্রগতি",
        range7d = "৭ দিন",
        range30d = "৩০ দিন",
        goalStreakLabel = "লক্ষ্য ধারা",
        dailyAvgLabel = "দৈনিক গড়",
        goalsMetLabel = "লক্ষ্য পূরণ",
        periodTotalLabel = "মোট গণনা",
        goalLineLegend = { g -> "দৈনিক লক্ষ্য রেখা: $g" },
        emptyHistoryHint = "দৈনিক ইতিহাস দেখতে আজ তাসবিহ গণনা শুরু করুন।",
        editDailyGoalLabel = "লক্ষ্য নির্ধারণ",
        editGoalDialogTitle = "দৈনিক জিকিরের লক্ষ্য নির্ধারণ করুন",
        customGoalInputLabel = "দৈনিক লক্ষ্য সংখ্যা",
        addCustomDhikrLabel = "কাস্টম জিকির যোগ করুন",
        addCustomDialogTitle = "নতুন জিকির ও দৈনিক লক্ষ্য",
        arabicPhraseHint = "জিকিরের বাক্য (আরবি বা টেক্সট)",
        transliterationHint = "সংক্ষিপ্ত শিরোনাম (ঐচ্ছিক)",
        dailyTargetHint = "দৈনিক লক্ষ্য",
        saveLabel = "সংরক্ষণ",
        cancelLabel = "বাতিল",
        editTargetContentDesc = "জিকিরের লক্ষ্য সম্পাদনা করুন",
      )
      AppLanguage.DE -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "Dhikr-Fortschritt im Zeitverlauf",
        range7d = "7 Tage",
        range30d = "30 Tage",
        goalStreakLabel = "Zielserie",
        dailyAvgLabel = "Tagesschnitt",
        goalsMetLabel = "Ziele erreicht",
        periodTotalLabel = "Zeitraum gesamt",
        goalLineLegend = { g -> "Tagesziel-Linie: $g" },
        emptyHistoryHint = "Tippen Sie heute auf den Tasbih-Zähler, um Ihren Verlauf aufzuzeichnen.",
        editDailyGoalLabel = "Ziel setzen",
        editGoalDialogTitle = "Tägliches Dhikr-Ziel festlegen",
        customGoalInputLabel = "Tägliche Zielanzahl",
        addCustomDhikrLabel = "Eigenes Dhikr hinzufügen",
        addCustomDialogTitle = "Eigenes Dhikr-Ziel hinzufügen",
        arabicPhraseHint = "Dhikr-Text (Arabisch oder Text)",
        transliterationHint = "Kurzes Label (optional)",
        dailyTargetHint = "Tagesziel",
        saveLabel = "Speichern",
        cancelLabel = "Abbrechen",
        editTargetContentDesc = "Dhikr-Ziel bearbeiten",
      )
      AppLanguage.ES -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "Progreso de Dhikr en el Tiempo",
        range7d = "7 Días",
        range30d = "30 Días",
        goalStreakLabel = "Racha de Meta",
        dailyAvgLabel = "Prom. Diario",
        goalsMetLabel = "Metas Cumplidas",
        periodTotalLabel = "Total del Período",
        goalLineLegend = { g -> "Meta diaria: $g" },
        emptyHistoryHint = "Toca el contador de Tasbih hoy para iniciar tu historial diario.",
        editDailyGoalLabel = "Definir Meta",
        editGoalDialogTitle = "Definir Meta Diaria de Dhikr",
        customGoalInputLabel = "Conteo objetivo diario",
        addCustomDhikrLabel = "Añadir Dhikr",
        addCustomDialogTitle = "Nuevo Dhikr con Meta Diaria",
        arabicPhraseHint = "Frase de dhikr (árabe o texto)",
        transliterationHint = "Etiqueta corta (opcional)",
        dailyTargetHint = "Meta diaria",
        saveLabel = "Guardar",
        cancelLabel = "Cancelar",
        editTargetContentDesc = "Editar meta de frase",
      )
      AppLanguage.EN -> DhikrGoalsHistoryCopy(
        progressOverTimeTitle = "Dhikr Progress Over Time",
        range7d = "7 Days",
        range30d = "30 Days",
        goalStreakLabel = "Goal Streak",
        dailyAvgLabel = "Daily Avg",
        goalsMetLabel = "Goals Met",
        periodTotalLabel = "Period Total",
        goalLineLegend = { g -> "Daily Goal Line: $g" },
        emptyHistoryHint = "Tap the Tasbeeh counter today to start tracking your daily history.",
        editDailyGoalLabel = "Set Goal",
        editGoalDialogTitle = "Set Daily Dhikr Goal",
        customGoalInputLabel = "Daily target count",
        addCustomDhikrLabel = "Add Custom Dhikr",
        addCustomDialogTitle = "Add Custom Dhikr Goal",
        arabicPhraseHint = "Dhikr phrase (Arabic or text)",
        transliterationHint = "Short label (optional)",
        dailyTargetHint = "Daily goal",
        saveLabel = "Save",
        cancelLabel = "Cancel",
        editTargetContentDesc = "Edit phrase goal",
      )
    }
  }
}

@Composable
fun TasbeehProgressOverTimeCard(
  historyRows: List<DhikrDailyHistoryRow>,
  todayDateKey: String,
  todayTotal: Int,
  dailyGoal: Int,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val copy = remember(language) { DhikrGoalsHistoryCopy.forLanguage(language) }
  var rangeDays by remember { mutableIntStateOf(7) }
  val summary = remember(historyRows, todayDateKey, todayTotal, dailyGoal, rangeDays) {
    DhikrProgressCalculator.compute(
      historyRows = historyRows,
      todayDateKey = todayDateKey,
      todayTotal = todayTotal,
      dailyGoal = dailyGoal,
      rangeDays = rangeDays,
    )
  }

  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val mutedColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("tasbeeh_progress_history_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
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
            imageVector = Icons.Default.BarChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = copy.progressOverTimeTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = rangeDays == 7,
            onClick = { rangeDays = 7 },
            label = { Text(copy.range7d) },
            modifier = Modifier.testTag("dhikr_history_range_7"),
          )
          FilterChip(
            selected = rangeDays == 30,
            onClick = { rangeDays = 30 },
            label = { Text(copy.range30d) },
            modifier = Modifier.testTag("dhikr_history_range_30"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DhikrKpiPill(
          icon = Icons.Default.LocalFireDepartment,
          value = "${summary.currentGoalStreak}d",
          label = copy.goalStreakLabel,
          modifier = Modifier.weight(1f),
          valueTag = "dhikr_history_streak",
        )
        DhikrKpiPill(
          icon = Icons.Default.EmojiEvents,
          value = "${summary.goalMetDays}/$rangeDays",
          label = copy.goalsMetLabel,
          modifier = Modifier.weight(1f),
          valueTag = "dhikr_history_goals_met",
        )
        DhikrKpiPill(
          icon = Icons.Default.CheckCircle,
          value = "${summary.dailyAverage}",
          label = copy.dailyAvgLabel,
          modifier = Modifier.weight(1f),
          valueTag = "dhikr_history_daily_avg",
        )
      }

      val maxVal = maxOf(
        summary.dailyGoal,
        summary.points.maxOfOrNull { it.count } ?: 1,
      ).coerceAtLeast(1)

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(110.dp)
          .testTag("dhikr_history_bar_chart"),
      ) {
        val barCount = summary.points.size.coerceAtLeast(1)
        val gap = if (barCount <= 7) 10.dp.toPx() else 3.dp.toPx()
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(4f)
        val chartHeight = size.height - 6.dp.toPx()

        // Dashed horizontal Daily Goal reference line
        val goalY = chartHeight * (1f - (summary.dailyGoal.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))
        drawLine(
          color = secondaryColor.copy(alpha = 0.75f),
          start = Offset(0f, goalY),
          end = Offset(size.width, goalY),
          strokeWidth = 1.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
        )

        summary.points.forEachIndexed { idx, pt ->
          val x = idx * (barWidth + gap)
          val ratio = (pt.count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
          val barHeight = if (pt.count > 0) (chartHeight * ratio).coerceAtLeast(6.dp.toPx()) else 4.dp.toPx()
          val barColor = when {
            pt.goalMet -> secondaryColor
            pt.count > 0 -> primaryColor
            else -> mutedColor
          }
          drawRoundRect(
            color = barColor,
            topLeft = Offset(x, chartHeight - barHeight),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }

      if (rangeDays == 7) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          summary.points.forEach { pt ->
            Text(
              text = pt.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (pt.goalMet) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = copy.goalLineLegend(summary.dailyGoal),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.secondary,
        )
        Text(
          text = "${copy.periodTotalLabel}: ${summary.periodTotal}",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("dhikr_history_period_total"),
        )
      }

      if (summary.periodTotal == 0) {
        Text(
          text = copy.emptyHistoryHint,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun DhikrKpiPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  value: String,
  label: String,
  modifier: Modifier = Modifier,
  valueTag: String,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = value,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          modifier = Modifier.testTag(valueTag),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun EditDhikrGoalDialog(
  title: String,
  subtitle: String? = null,
  currentGoal: Int,
  presets: List<Int>,
  language: AppLanguage,
  onSave: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val copy = remember(language) { DhikrGoalsHistoryCopy.forLanguage(language) }
  var goalInput by remember(currentGoal) { mutableStateOf(currentGoal.toString()) }
  val parsedGoal = goalInput.trim().toIntOrNull()?.coerceIn(1, 10_000)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        presets.chunked(3).forEach { rowPresets ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            rowPresets.forEach { preset ->
              FilterChip(
                selected = parsedGoal == preset,
                onClick = { goalInput = preset.toString() },
                label = { Text("$preset", maxLines = 1) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("dhikr_goal_preset_$preset"),
              )
            }
          }
        }
        OutlinedTextField(
          value = goalInput,
          onValueChange = { raw ->
            goalInput = raw.filter { it.isDigit() }.take(5)
          },
          label = { Text(copy.customGoalInputLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_goal_custom_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val value = parsedGoal ?: currentGoal
          onSave(value)
          onDismiss()
        },
        enabled = parsedGoal != null && parsedGoal > 0,
        modifier = Modifier.testTag("dhikr_goal_save_button"),
      ) {
        Text(copy.saveLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(copy.cancelLabel)
      }
    },
  )
}

@Composable
fun AddCustomDhikrDialog(
  language: AppLanguage,
  onAdd: (arabicPhrase: String, transliteration: String, targetCount: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val copy = remember(language) { DhikrGoalsHistoryCopy.forLanguage(language) }
  var phrase by remember { mutableStateOf("") }
  var label by remember { mutableStateOf("") }
  var targetInput by remember { mutableStateOf("33") }
  val parsedTarget = targetInput.trim().toIntOrNull()?.coerceIn(1, 10_000)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(copy.addCustomDialogTitle) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = phrase,
          onValueChange = { phrase = it.take(120) },
          label = { Text(copy.arabicPhraseHint) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_dhikr_phrase_input"),
        )
        OutlinedTextField(
          value = label,
          onValueChange = { label = it.take(80) },
          label = { Text(copy.transliterationHint) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_dhikr_label_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(33, 50, 100, 300).forEach { preset ->
            FilterChip(
              selected = parsedTarget == preset,
              onClick = { targetInput = preset.toString() },
              label = { Text("$preset", maxLines = 1) },
              modifier = Modifier
                .weight(1f)
                .testTag("custom_dhikr_target_$preset"),
            )
          }
        }
        OutlinedTextField(
          value = targetInput,
          onValueChange = { raw -> targetInput = raw.filter { it.isDigit() }.take(5) },
          label = { Text(copy.dailyTargetHint) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_dhikr_target_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onAdd(phrase.trim(), label.trim(), parsedTarget ?: 33)
          onDismiss()
        },
        enabled = phrase.trim().isNotEmpty() && parsedTarget != null,
        modifier = Modifier.testTag("custom_dhikr_save_button"),
      ) {
        Text(copy.saveLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(copy.cancelLabel)
      }
    },
  )
}
