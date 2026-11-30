package com.taha.azanquran.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.localization.AppStrings
import java.util.Locale

data class MonthlyConsistencyMetrics(
  val isFutureMonth: Boolean,
  val elapsedDays: Int,
  val totalPrayersCompleted: Int,
  val totalPossiblePrayers: Int,
  val consistencyPercent: Int,
  val perfectDaysCount: Int,
  val bestStreakInMonth: Int,
  val prayerCounts: Map<PrayerName, Int>,
  val logByDay: Map<Int, WorshipLog>,
)

object MonthlyConsistencyCalculator {
  val fardPrayers: List<PrayerName> = listOf(
    PrayerName.FAJR,
    PrayerName.DHUHR,
    PrayerName.ASR,
    PrayerName.MAGHRIB,
    PrayerName.ISHA,
  )

  fun formatDateKey(year: Int, month: Int, day: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

  fun isFutureDate(year: Int, month: Int, day: Int, today: GregorianDate): Boolean {
    if (year != today.year) return year > today.year
    if (month != today.month) return month > today.month
    return day > today.day
  }

  fun compute(
    year: Int,
    month: Int,
    daysInMonth: Int,
    todayDate: GregorianDate,
    logs: List<WorshipLog>,
  ): MonthlyConsistencyMetrics {
    val monthPrefix = String.format(Locale.US, "%04d-%02d-", year, month)
    val logByDay = buildMap<Int, WorshipLog> {
      logs.forEach { log ->
        if (log.dateKey.startsWith(monthPrefix)) {
          val dayNum = log.dateKey.removePrefix(monthPrefix).toIntOrNull()
          if (dayNum != null && dayNum in 1..daysInMonth) {
            put(dayNum, log)
          }
        }
      }
    }

    val isFutureMonth = year > todayDate.year || (year == todayDate.year && month > todayDate.month)
    val isCurrentMonth = year == todayDate.year && month == todayDate.month
    val elapsedDays = when {
      isFutureMonth -> 0
      isCurrentMonth -> todayDate.day.coerceIn(1, daysInMonth)
      else -> daysInMonth
    }

    var totalCompleted = 0
    var perfectDays = 0
    var bestStreak = 0
    var runningStreak = 0
    val perPrayer = mutableMapOf(
      PrayerName.FAJR to 0,
      PrayerName.DHUHR to 0,
      PrayerName.ASR to 0,
      PrayerName.MAGHRIB to 0,
      PrayerName.ISHA to 0,
    )

    for (day in 1..elapsedDays) {
      val log = logByDay[day]
      val count = log?.completedFardCount() ?: 0
      totalCompleted += count
      if (count == 5) perfectDays++
      if (count > 0) {
        runningStreak++
        if (runningStreak > bestStreak) bestStreak = runningStreak
      } else {
        runningStreak = 0
      }
      if (log != null) {
        if (log.fajrDone) perPrayer[PrayerName.FAJR] = (perPrayer[PrayerName.FAJR] ?: 0) + 1
        if (log.dhuhrDone) perPrayer[PrayerName.DHUHR] = (perPrayer[PrayerName.DHUHR] ?: 0) + 1
        if (log.asrDone) perPrayer[PrayerName.ASR] = (perPrayer[PrayerName.ASR] ?: 0) + 1
        if (log.maghribDone) perPrayer[PrayerName.MAGHRIB] = (perPrayer[PrayerName.MAGHRIB] ?: 0) + 1
        if (log.ishaDone) perPrayer[PrayerName.ISHA] = (perPrayer[PrayerName.ISHA] ?: 0) + 1
      }
    }

    val possible = (elapsedDays * 5).coerceAtLeast(0)
    val percent = if (possible > 0) ((totalCompleted * 100f) / possible).toInt().coerceIn(0, 100) else 0

    return MonthlyConsistencyMetrics(
      isFutureMonth = isFutureMonth,
      elapsedDays = elapsedDays,
      totalPrayersCompleted = totalCompleted,
      totalPossiblePrayers = possible,
      consistencyPercent = percent,
      perfectDaysCount = perfectDays,
      bestStreakInMonth = bestStreak,
      prayerCounts = perPrayer,
      logByDay = logByDay,
    )
  }
}

internal data class MonthlyConsistencyCopy(
  val title: String,
  val prayersLoggedLabel: String,
  val perfectDaysLabel: String,
  val streakLabel: String,
  val futurePreviewNote: String,
  val tapToTrackHint: String,
  val markAllPrayedLabel: String,
  val allPrayedLabel: String,
  val upcomingReadOnlyNote: String,
  val legendPerfect: String,
  val legendPartial: String,
  val legendNone: String,
) {
  companion object {
    fun forLanguage(language: AppLanguage): MonthlyConsistencyCopy = when (language) {
      AppLanguage.AR -> MonthlyConsistencyCopy(
        title = "التزام العبادة الشهري",
        prayersLoggedLabel = "الصلوات المسجلة",
        perfectDaysLabel = "أيام مكتملة 5/5",
        streakLabel = "أطول سلسلة",
        futurePreviewNote = "معاينة لمواقيت شهر قادم — سيتاح تسجيل الالتزام عند حلول أيامه.",
        tapToTrackHint = "اضغط على أي صلاة لتسجيل أدائها في هذا اليوم",
        markAllPrayedLabel = "تحديد الكل 5/5",
        allPrayedLabel = "مكتمل 5/5",
        upcomingReadOnlyNote = "يوم قادم — مواقيت للعرض فقط",
        legendPerfect = "5/5 مكتمل",
        legendPartial = "جزئي",
        legendNone = "غير مسجل",
      )
      AppLanguage.UR -> MonthlyConsistencyCopy(
        title = "ماہانہ عبادت کی پابندی",
        prayersLoggedLabel = "ادا شدہ نمازیں",
        perfectDaysLabel = "مکمل دن 5/5",
        streakLabel = "بہترین سلسلہ",
        futurePreviewNote = "آنے والے مہینے کے اوقات کا پیش منظر۔",
        tapToTrackHint = "اس دن کی نماز ریکارڈ کرنے کے لیے ٹیپ کریں",
        markAllPrayedLabel = "سب مکمل 5/5",
        allPrayedLabel = "مکمل 5/5",
        upcomingReadOnlyNote = "آنے والا دن — صرف اوقات",
        legendPerfect = "5/5 مکمل",
        legendPartial = "جزوی",
        legendNone = "غیر ریکارڈ شدہ",
      )
      AppLanguage.TR -> MonthlyConsistencyCopy(
        title = "Aylık İbadet Tutarlılığı",
        prayersLoggedLabel = "Kılınan Namaz",
        perfectDaysLabel = "Tam Gün 5/5",
        streakLabel = "En İyi Seri",
        futurePreviewNote = "Gelecek ay vakit önizlemesi — takip gün geldiğinde açılır.",
        tapToTrackHint = "Bu gün için namazı işaretlemek üzere dokunun",
        markAllPrayedLabel = "Tümünü İşaretle 5/5",
        allPrayedLabel = "Tamamlandı 5/5",
        upcomingReadOnlyNote = "Gelecek gün — yalnızca vakitler",
        legendPerfect = "5/5 Tam",
        legendPartial = "Kısmi",
        legendNone = "Kayıt yok",
      )
      AppLanguage.ID -> MonthlyConsistencyCopy(
        title = "Konsistensi Ibadah Bulanan",
        prayersLoggedLabel = "Shalat Tercatat",
        perfectDaysLabel = "Hari Penuh 5/5",
        streakLabel = "Streak Terbaik",
        futurePreviewNote = "Pratinjau jadwal bulan mendatang — pencatatan aktif saat harinya tiba.",
        tapToTrackHint = "Ketuk shalat untuk mencatat ibadah hari ini",
        markAllPrayedLabel = "Tandai Semua 5/5",
        allPrayedLabel = "Lengkap 5/5",
        upcomingReadOnlyNote = "Hari mendatang — hanya jadwal",
        legendPerfect = "5/5 Penuh",
        legendPartial = "Sebagian",
        legendNone = "Belum dicatat",
      )
      AppLanguage.FR -> MonthlyConsistencyCopy(
        title = "Régularité Mensuelle",
        prayersLoggedLabel = "Prières Suivies",
        perfectDaysLabel = "Jours Complets 5/5",
        streakLabel = "Meilleure Série",
        futurePreviewNote = "Aperçu d'un mois futur — le suivi s'active à la date.",
        tapToTrackHint = "Touchez une prière pour enregistrer ce jour",
        markAllPrayedLabel = "Tout Marquer 5/5",
        allPrayedLabel = "Complet 5/5",
        upcomingReadOnlyNote = "Jour futur — horaires uniquement",
        legendPerfect = "5/5 Complet",
        legendPartial = "Partiel",
        legendNone = "Aucun",
      )
      AppLanguage.MS -> MonthlyConsistencyCopy(
        title = "Konsistensi Ibadah Bulanan",
        prayersLoggedLabel = "Solat Direkod",
        perfectDaysLabel = "Hari Penuh 5/5",
        streakLabel = "Siri Terbaik",
        futurePreviewNote = "Pratonton jadual bulan hadapan — rekod solat dibuka apabila harinya tiba.",
        tapToTrackHint = "Ketik mana-mana solat fardu di bawah untuk rekod hari ini",
        markAllPrayedLabel = "Tanda Semua 5/5",
        allPrayedLabel = "Lengkap 5/5",
        upcomingReadOnlyNote = "Tarikh akan datang — waktu ramalan",
        legendPerfect = "5/5 Penuh",
        legendPartial = "Separa",
        legendNone = "Belum direkod",
      )
      AppLanguage.BN -> MonthlyConsistencyCopy(
        title = "মাসিক ইবাদতের ধারাবাহিকতা",
        prayersLoggedLabel = "আদায়কৃত নামাজ",
        perfectDaysLabel = "পূর্ণ ৫/৫ দিন",
        streakLabel = "সেরা ধারা",
        futurePreviewNote = "আগামী মাসের সময়সূচির পূর্বরূপ — দিন এলে রেকর্ড করা যাবে।",
        tapToTrackHint = "এই দিনের নামাজ রেকর্ড করতে যেকোনো ফরজ নামাজে ট্যাপ করুন",
        markAllPrayedLabel = "সব ৫/৫ চিহ্নিত করুন",
        allPrayedLabel = "সম্পূর্ণ ৫/৫",
        upcomingReadOnlyNote = "আসন্ন তারিখ — শুধুমাত্র সময়সূচি",
        legendPerfect = "৫/৫ পূর্ণ",
        legendPartial = "আংশিক",
        legendNone = "অচিহ্নিত",
      )
      AppLanguage.DE -> MonthlyConsistencyCopy(
        title = "Monatliche Gebetskonstanz",
        prayersLoggedLabel = "Erfasste Gebete",
        perfectDaysLabel = "Volle 5/5-Tage",
        streakLabel = "Beste Serie",
        futurePreviewNote = "Vorschau auf einen kommenden Monat — Protokollierung startet am jeweiligen Tag.",
        tapToTrackHint = "Tippen Sie unten auf ein Pflichtgebet, um diesen Tag zu erfassen",
        markAllPrayedLabel = "Alle 5/5 markieren",
        allPrayedLabel = "Vollständig 5/5",
        upcomingReadOnlyNote = "Kommendes Datum — nur Gebetszeiten",
        legendPerfect = "5/5 Voll",
        legendPartial = "Teilweise",
        legendNone = "Offen",
      )
      AppLanguage.ES -> MonthlyConsistencyCopy(
        title = "Constancia Mensual de Oración",
        prayersLoggedLabel = "Oraciones Registradas",
        perfectDaysLabel = "Días Completos 5/5",
        streakLabel = "Mejor Racha",
        futurePreviewNote = "Vista previa de un mes futuro — el registro se desbloquea cada día.",
        tapToTrackHint = "Toca cualquier oración obligatoria para registrarla en este día",
        markAllPrayedLabel = "Marcar Todas 5/5",
        allPrayedLabel = "Completo 5/5",
        upcomingReadOnlyNote = "Fecha futura — solo horarios",
        legendPerfect = "5/5 Completo",
        legendPartial = "Parcial",
        legendNone = "Sin registro",
      )
      AppLanguage.EN -> MonthlyConsistencyCopy(
        title = "Monthly Worship Consistency",
        prayersLoggedLabel = "Prayers Logged",
        perfectDaysLabel = "Perfect 5/5 Days",
        streakLabel = "Best Streak",
        futurePreviewNote = "Future month schedule preview — prayer logging unlocks on each day.",
        tapToTrackHint = "Tap any Fard prayer below to track consistency for this day",
        markAllPrayedLabel = "Mark All 5/5",
        allPrayedLabel = "Completed 5/5",
        upcomingReadOnlyNote = "Upcoming date — forecast times",
        legendPerfect = "5/5 Perfect",
        legendPartial = "Partial",
        legendNone = "Unlogged",
      )
    }
  }
}

@Composable
fun MonthlyWorshipConsistencyCard(
  metrics: MonthlyConsistencyMetrics,
  language: AppLanguage,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val copy = remember(language) { MonthlyConsistencyCopy.forLanguage(language) }
  val animatedRatio by animateFloatAsState(
    targetValue = (metrics.consistencyPercent / 100f).coerceIn(0f, 1f),
    animationSpec = spring(),
    label = "monthlyConsistencyRing",
  )

  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("monthly_consistency_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier.size(72.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            drawArc(
              color = trackColor,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
              color = if (metrics.consistencyPercent >= 80) secondaryColor else primaryColor,
              startAngle = -90f,
              sweepAngle = 360f * animatedRatio,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }
          Text(
            text = if (metrics.isFutureMonth) "—" else "${metrics.consistencyPercent}%",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("monthly_consistency_percent"),
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = copy.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (metrics.isFutureMonth) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = copy.futurePreviewNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ConsistencyMiniMetric(
                label = copy.prayersLoggedLabel,
                value = "${metrics.totalPrayersCompleted}/${metrics.totalPossiblePrayers}",
                icon = Icons.Default.CheckCircle,
                modifier = Modifier.weight(1f),
                valueTag = "monthly_consistency_logged",
              )
              ConsistencyMiniMetric(
                label = copy.perfectDaysLabel,
                value = "${metrics.perfectDaysCount}",
                icon = Icons.Default.AutoAwesome,
                modifier = Modifier.weight(1f),
                valueTag = "monthly_consistency_perfect",
              )
              ConsistencyMiniMetric(
                label = copy.streakLabel,
                value = "${metrics.bestStreakInMonth}d",
                icon = Icons.Default.LocalFireDepartment,
                modifier = Modifier.weight(0.9f),
                valueTag = "monthly_consistency_streak",
              )
            }
          }
        }
      }

      if (!metrics.isFutureMonth && metrics.elapsedDays > 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          MonthlyConsistencyCalculator.fardPrayers.forEach { prayer ->
            val count = metrics.prayerCounts[prayer] ?: 0
            val ratio = (count.toFloat() / metrics.elapsedDays.toFloat()).coerceIn(0f, 1f)
            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = strings.prayerLabel(prayer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = if (ratio >= 0.8f) secondaryColor else primaryColor,
                trackColor = trackColor,
              )
              Text(
                text = "$count/${metrics.elapsedDays}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ConsistencyMiniMetric(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  modifier: Modifier = Modifier,
  valueTag: String,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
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
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = value,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
