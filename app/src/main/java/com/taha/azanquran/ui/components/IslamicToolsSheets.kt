package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.data.local.QadaProgressEntity
import com.taha.azanquran.domain.dhikr.AsmaUlHusnaCatalog
import com.taha.azanquran.domain.dhikr.HajjUmrahCatalog
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsmaUlHusnaBottomSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var query by remember { mutableStateOf("") }
  val filtered = remember(query) {
    val q = query.trim().lowercase()
    if (q.isBlank()) {
      AsmaUlHusnaCatalog.all
    } else {
      AsmaUlHusnaCatalog.all.filter { entry ->
        entry.arabic.contains(q) ||
          entry.transliteration.lowercase().contains(q) ||
          entry.englishMeaning.lowercase().contains(q) ||
          entry.arabicMeaning.contains(q) ||
          entry.number.toString() == q
      }
    }
  }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("asma_ul_husna_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .padding(bottom = 18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = if (isAr) "أسماء الله الحسنى (٩٩)" else "99 Names of Allah (Asma ul-Husna)",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        placeholder = {
          Text(if (isAr) "ابحث باسم أو رقم..." else "Search by name, meaning, or number...")
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("asma_search_input"),
      )

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 240.dp, max = 460.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filtered, key = { it.number }) { item ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("asma_card_${item.number}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(34.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "${item.number}",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = item.transliteration,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  )
                  Text(
                    text = if (isAr) item.arabicMeaning else item.englishMeaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Spacer(Modifier.width(10.dp))
              Text(
                text = item.arabic,
                fontFamily = AmiriFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QadaTrackerBottomSheet(
  qadaProgress: QadaProgressEntity,
  language: AppLanguage,
  onInitializePlan: (yearsMissed: Int, includeWitr: Boolean, fastsMissed: Int) -> Unit,
  onAdjustPrayer: (PrayerName, Int) -> Unit,
  onAdjustWitr: (Int) -> Unit,
  onAdjustFasts: (Int) -> Unit,
  onLogFullDay: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var yearsInput by remember { mutableIntStateOf(1) }
  var fastsInput by remember { mutableIntStateOf(0) }
  var includeWitr by remember { mutableStateOf(true) }
  var showSetup by remember(qadaProgress) {
    mutableStateOf(qadaProgress.totalPrayersRemaining == 0 && qadaProgress.fastsRemaining == 0)
  }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("qada_tracker_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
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
        ) {
          Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = if (isAr) "متابعة قضاء الصلوات والصيام" else "Qada Prayers & Fasts Tracker",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
        }
        OutlinedButton(
          onClick = { showSetup = !showSetup },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(if (showSetup) strings.closeLabel else if (isAr) "إعداد خطة" else "Plan Setup")
        }
      }

      if (showSetup) {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = if (isAr) "حساب خطة القضاء التقديرية" else "Estimate Missed Qada Plan",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(if (isAr) "عدد السنوات" else "Years missed")
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { yearsInput = (yearsInput - 1).coerceAtLeast(0) }) {
                  Icon(Icons.Default.Remove, contentDescription = "Decrease years")
                }
                Text("$yearsInput", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                IconButton(onClick = { yearsInput = (yearsInput + 1).coerceAtMost(40) }) {
                  Icon(Icons.Default.Add, contentDescription = "Increase years")
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(if (isAr) "أيام الصيام الفائتة" else "Missed fasts (days)")
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { fastsInput = (fastsInput - 1).coerceAtLeast(0) }) {
                  Icon(Icons.Default.Remove, contentDescription = "Decrease fasts")
                }
                Text("$fastsInput", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                IconButton(onClick = { fastsInput = (fastsInput + 1).coerceAtMost(365) }) {
                  Icon(Icons.Default.Add, contentDescription = "Increase fasts")
                }
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = includeWitr, onCheckedChange = { includeWitr = it })
              Spacer(Modifier.width(6.dp))
              Text(if (isAr) "تضمين صلاة الوتر" else "Include Witr prayer")
            }
            Button(
              onClick = {
                onInitializePlan(yearsInput, includeWitr, fastsInput)
                showSetup = false
              },
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("qada_initialize_button"),
            ) {
              Text(if (isAr) "اعتماد الخطة" else "Start Qada Plan")
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "${qadaProgress.totalPrayersRemaining}",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = if (isAr) "صلوات متبقية" else "Prayers left",
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "${qadaProgress.totalCompletedCount}",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = if (isAr) "إجمالي المقضي" else "Logged completed",
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      }

      FilledTonalButton(
        onClick = onLogFullDay,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("qada_log_full_day_button"),
      ) {
        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (isAr) "تسجيل قضاء يوم كامل (-١ للكل)" else "Log 1 Full Day (-1 Each Prayer)")
      }

      val prayerRows = listOf(
        Triple(strings.prayerLabel(PrayerName.FAJR), qadaProgress.fajrRemaining, PrayerName.FAJR),
        Triple(strings.prayerLabel(PrayerName.DHUHR), qadaProgress.dhuhrRemaining, PrayerName.DHUHR),
        Triple(strings.prayerLabel(PrayerName.ASR), qadaProgress.asrRemaining, PrayerName.ASR),
        Triple(strings.prayerLabel(PrayerName.MAGHRIB), qadaProgress.maghribRemaining, PrayerName.MAGHRIB),
        Triple(strings.prayerLabel(PrayerName.ISHA), qadaProgress.ishaRemaining, PrayerName.ISHA),
      )

      prayerRows.forEach { (label, count, prayer) ->
        QadaStepperRow(
          label = label,
          count = count,
          onDec = { onAdjustPrayer(prayer, -1) },
          onInc = { onAdjustPrayer(prayer, 1) },
          tagPrefix = "qada_${prayer.key.lowercase()}",
        )
      }

      QadaStepperRow(
        label = if (isAr) "الوتر" else "Witr",
        count = qadaProgress.witrRemaining,
        onDec = { onAdjustWitr(-1) },
        onInc = { onAdjustWitr(1) },
        tagPrefix = "qada_witr",
      )

      QadaStepperRow(
        label = if (isAr) "أيام الصيام" else "Missed Fasts",
        count = qadaProgress.fastsRemaining,
        onDec = { onAdjustFasts(-1) },
        onInc = { onAdjustFasts(1) },
        tagPrefix = "qada_fasts",
      )
    }
  }
}

@Composable
private fun QadaStepperRow(
  label: String,
  count: Int,
  onDec: () -> Unit,
  onInc: () -> Unit,
  tagPrefix: String,
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onDec,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("${tagPrefix}_dec"),
        ) {
          Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
        }
        Text(
          text = "$count",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          modifier = Modifier.padding(horizontal = 8.dp),
        )
        IconButton(
          onClick = onInc,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("${tagPrefix}_inc"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Increase $label")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HajjUmrahGuideBottomSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Umrah, 1 = Hajj, 2 = Jumuah
  var tawafCount by remember { mutableIntStateOf(0) }
  val checkedJumuah = remember { mutableStateListOf<Int>() }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("hajj_umrah_guide_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Default.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = if (isAr) "دليل الحج والعمرة وسنن الجمعة" else "Hajj, Umrah & Jumu'ah Guide",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
      }

      // Live 7-Lap Tawaf / Sa'i Counter Card
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = if (isAr) "عدّاد أشواط الطواف والسعي ($tawafCount / ٧)" else "Tawaf & Sa'i Lap Counter ($tawafCount / 7)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedButton(
              onClick = { tawafCount = (tawafCount - 1).coerceAtLeast(0) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Default.Remove, contentDescription = "-1")
            }
            Button(
              onClick = { tawafCount = if (tawafCount >= 7) 0 else tawafCount + 1 },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("tawaf_counter_inc"),
            ) {
              Text(if (tawafCount >= 7) (if (isAr) "اكتمل ٧/٧ • إعادة" else "Completed 7/7 • Reset") else "+1 Round")
            }
            IconButton(onClick = { tawafCount = 0 }) {
              Icon(Icons.Default.Refresh, contentDescription = "Reset")
            }
          }
          Text(
            text = HajjUmrahCatalog.TALBIYAH_ARABIC,
            fontFamily = AmiriFontFamily,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          label = { Text(if (isAr) "العمرة" else "Umrah") },
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          label = { Text(if (isAr) "الحج" else "Hajj") },
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          label = { Text(if (isAr) "سنن الجمعة" else "Jumu'ah") },
          modifier = Modifier.weight(1f),
        )
      }

      when (selectedTab) {
        0, 1 -> {
          val steps = if (selectedTab == 0) HajjUmrahCatalog.umrahSteps else HajjUmrahCatalog.hajjMilestones
          steps.forEach { step ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "${step.stepNumber}. ${if (isAr) step.titleAr else step.titleEn}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = if (isAr) step.summaryAr else step.summaryEn,
                  style = MaterialTheme.typography.bodyMedium,
                )
                if (step.duaArabic.isNotBlank()) {
                  Text(
                    text = step.duaArabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
            }
          }
        }
        else -> {
          HajjUmrahCatalog.jumuahSunnahChecklist.forEachIndexed { idx, pair ->
            val checked = idx in checkedJumuah
            Surface(
              onClick = {
                if (checked) checkedJumuah.remove(idx) else checkedJumuah.add(idx)
              },
              shape = RoundedCornerShape(14.dp),
              color = if (checked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                  contentDescription = null,
                  tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                  text = if (isAr) pair.second else pair.first,
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
        }
      }
    }
  }
}
