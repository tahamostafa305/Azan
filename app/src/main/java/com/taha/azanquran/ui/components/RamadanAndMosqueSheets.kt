package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import com.taha.azanquran.data.local.SavedMosqueEntity
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.NightAndSunnahMilestones
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.RamadanImsakiyahCalculator
import com.taha.azanquran.domain.zakat.ZakatAlFitrCalculator
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.notifications.GreetingCardTemplate
import com.taha.azanquran.notifications.IslamicGreetingCardHelper
import com.taha.azanquran.notifications.MonthlyScheduleShareHelper
import com.taha.azanquran.notifications.RamadanReminderHelper
import com.taha.azanquran.ui.share.DailyImsakiyahShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamadanImsakiyahBottomSheet(
  settings: UserAppSettings,
  nightMilestones: NightAndSunnahMilestones?,
  nextPrayer: PrayerTimeEntry?,
  countdownText: String,
  currentHijriDate: HijriDate?,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
  var isExporting by remember { mutableStateOf(false) }

  val targetRamadanYear = remember(currentHijriDate) {
    val cur = currentHijriDate
    if (cur == null) 1448 else if (cur.month <= 9) cur.year else cur.year + 1
  }
  val todayRamadanDay = if (currentHijriDate?.month == 9 && currentHijriDate.year == targetRamadanYear) {
    currentHijriDate.day
  } else {
    -1
  }

  val rowsData by produceState<List<IslamicGreetingCardHelper.RamadanImsakiyahRowData>>(
    initialValue = emptyList(),
    settings,
    targetRamadanYear,
  ) {
    value = withContext(Dispatchers.Default) {
      RamadanImsakiyahCalculator.build30DayImsakiyah(
        ramadanHijriYear = targetRamadanYear,
        settings = settings,
      ).map { row ->
        IslamicGreetingCardHelper.RamadanImsakiyahRowData(
          dayNumber = row.ramadanDay,
          gregorianLabel = row.gregorianLabel,
          imsak = row.imsakFormatted,
          fajr = row.fajrFormatted,
          maghrib = row.maghribFormatted,
        )
      }
    }
  }

  val oddNightsDone = remember { mutableStateListOf<Int>() }
  val settingsRepo = remember(context) { SettingsRepository(context) }

  var zakatPeople by remember(settings.zakatFitrPeopleCount) {
    mutableIntStateOf(settings.zakatFitrPeopleCount.coerceIn(1, 99))
  }
  var zakatAmountInput by remember(settings.zakatFitrAmountPerPerson) {
    val raw = settings.zakatFitrAmountPerPerson
    val formatted = if (raw % 1.0 == 0.0) raw.toInt().toString() else String.format(Locale.US, "%.2f", raw)
    mutableStateOf(formatted)
  }
  var musaharatiEnabled by remember(settings.ramadanMusaharatiEnabled) {
    mutableStateOf(settings.ramadanMusaharatiEnabled)
  }
  var musaharatiMinutes by remember(settings.ramadanMusaharatiMinutesBeforeFajr) {
    mutableIntStateOf(settings.ramadanMusaharatiMinutesBeforeFajr)
  }
  var laylatAlQadrEnabled by remember(settings.ramadanLaylatAlQadrEnabled) {
    mutableStateOf(settings.ramadanLaylatAlQadrEnabled)
  }

  val parsedZakatAmount = zakatAmountInput.replace(',', '.').toDoubleOrNull() ?: 0.0
  val zakatResult = ZakatAlFitrCalculator.calculate(
    peopleCount = zakatPeople,
    amountPerPerson = parsedZakatAmount,
  )

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("ramadan_imsakiyah_sheet"),
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item(key = "header") {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Default.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = if (isAr) "إمساكية رمضان $targetRamadanYear هـ" else "Ramadan Imsakiyah $targetRamadanYear AH",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      if (nightMilestones != null || nextPrayer != null) {
        item(key = "today_summary") {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = if (isAr) "الإمساك اليوم: ${nightMilestones?.imsakFormatted ?: "--:--"}" else "Today Imsak: ${nightMilestones?.imsakFormatted ?: "--:--"}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                if (nextPrayer != null) {
                  Text(
                    text = "${nextPrayer.prayer.key}: ${nextPrayer.formattedTime} • $countdownText",
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
              }
              Text(
                text = settings.activeCity.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      // Share Today's Imsakiyah Image button
      item(key = "share_today_imsakiyah") {
        val todayRow = rowsData.firstOrNull { it.dayNumber == todayRamadanDay } ?: rowsData.firstOrNull()
        FilledTonalButton(
          onClick = {
            val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
            val gregText = SimpleDateFormat(
              "d MMM yyyy",
              if (isAr) Locale.forLanguageTag("ar") else Locale.ENGLISH,
            ).apply {
              timeZone = tz
            }.format(Date())
            val hijriText = when {
              todayRamadanDay > 0 && isAr -> "$todayRamadanDay رمضان $targetRamadanYear هـ"
              todayRamadanDay > 0 -> "$todayRamadanDay Ramadan $targetRamadanYear AH"
              isAr -> "رمضان $targetRamadanYear هـ"
              else -> "Ramadan $targetRamadanYear AH"
            }
            DailyImsakiyahShareHelper.shareDailyImsakiyah(
              context = context,
              cityName = settings.activeCity.name,
              hijriDateText = hijriText,
              gregorianDateText = gregText,
              imsakTime = todayRow?.imsak ?: nightMilestones?.imsakFormatted ?: "--:--",
              fajrTime = todayRow?.fajr ?: "--:--",
              iftarTime = todayRow?.maghrib ?: "--:--",
              isRtl = isAr,
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("ramadan_sheet_share_today_imsakiyah_btn"),
        ) {
          Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(if (isAr) "مشاركة صورة إمساكية اليوم" else "Share Today's Imsakiyah Image")
        }
      }

      // Shareable 30-day Imsakiyah PDF, PNG & Text actions (rendered on background thread)
      item(key = "share_30_day_actions") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = {
              if (isExporting || rowsData.isEmpty()) return@Button
              isExporting = true
              scope.launch {
                val generated = withContext(Dispatchers.IO) {
                  MonthlyScheduleShareHelper.generateRamadanImsakiyahPdf(
                    context = context,
                    hijriYear = targetRamadanYear,
                    cityName = settings.activeCity.name,
                    imsakOffsetMinutes = settings.ramadanImsakOffsetMinutes,
                    rows = rowsData,
                    useArabic = isAr,
                  )
                }
                isExporting = false
                if (generated != null) {
                  MonthlyScheduleShareHelper.launchPdfShareChooser(context, generated)
                }
              }
            },
            enabled = !isExporting && rowsData.isNotEmpty(),
            modifier = Modifier.weight(1f).testTag("ramadan_share_pdf_button"),
          ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isAr) "PDF" else "PDF", maxLines = 1)
          }
          FilledTonalButton(
            onClick = {
              if (isExporting || rowsData.isEmpty()) return@FilledTonalButton
              isExporting = true
              scope.launch {
                withContext(Dispatchers.Default) {
                  IslamicGreetingCardHelper.shareRamadanImsakiyahPng(
                    context = context,
                    hijriYear = targetRamadanYear,
                    cityName = settings.activeCity.name,
                    rows = rowsData,
                    useArabic = isAr,
                  )
                }
                isExporting = false
              }
            },
            enabled = !isExporting && rowsData.isNotEmpty(),
            modifier = Modifier.weight(1f).testTag("ramadan_share_png_button"),
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isAr) "صورة" else "PNG", maxLines = 1)
          }
          OutlinedButton(
            onClick = {
              if (rowsData.isEmpty()) return@OutlinedButton
              IslamicGreetingCardHelper.shareRamadanImsakiyahText(
                context = context,
                hijriYear = targetRamadanYear,
                cityName = settings.activeCity.name,
                rows = rowsData,
                useArabic = isAr,
              )
            },
            enabled = rowsData.isNotEmpty(),
            modifier = Modifier.weight(1f).testTag("ramadan_share_text_button"),
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isAr) "نص" else "Text", maxLines = 1)
          }
        }
      }

      // Zakat al-Fitr Calculator card
      item(key = "zakat_fitr_card") {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("ramadan_zakat_fitr_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(
                text = if (isAr) "حاسبة زكاة الفطر" else "Zakat al-Fitr Calculator",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (isAr) "عدد أفراد الأسرة" else "Household Members",
                style = MaterialTheme.typography.bodyMedium,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                IconButton(
                  onClick = {
                    val next = (zakatPeople - 1).coerceAtLeast(1)
                    zakatPeople = next
                    scope.launch { settingsRepo.setZakatAlFitrDefaults(next, parsedZakatAmount) }
                  },
                  modifier = Modifier.testTag("zakat_fitr_minus_btn"),
                ) {
                  Icon(Icons.Default.Remove, contentDescription = if (isAr) "إنقاص" else "Decrease")
                }
                Text(
                  text = "$zakatPeople",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  modifier = Modifier.testTag("zakat_fitr_people_count"),
                )
                IconButton(
                  onClick = {
                    val next = (zakatPeople + 1).coerceAtMost(99)
                    zakatPeople = next
                    scope.launch { settingsRepo.setZakatAlFitrDefaults(next, parsedZakatAmount) }
                  },
                  modifier = Modifier.testTag("zakat_fitr_plus_btn"),
                ) {
                  Icon(Icons.Default.Add, contentDescription = if (isAr) "زيادة" else "Increase")
                }
              }
            }

            OutlinedTextField(
              value = zakatAmountInput,
              onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                zakatAmountInput = filtered
                val parsed = filtered.replace(',', '.').toDoubleOrNull()
                if (parsed != null) {
                  scope.launch { settingsRepo.setZakatAlFitrDefaults(zakatPeople, parsed) }
                }
              },
              label = {
                Text(if (isAr) "قيمة زكاة الفطر للفرد" else "Amount per person")
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("zakat_fitr_amount_input"),
            )

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (isAr) "الإجمالي المستحق" else "Total Due",
                  style = MaterialTheme.typography.labelLarge,
                )
                val totalFormatted = if (zakatResult.totalAmount % 1.0 == 0.0) {
                  zakatResult.totalAmount.toLong().toString()
                } else {
                  String.format(Locale.US, "%.2f", zakatResult.totalAmount)
                }
                Text(
                  text = totalFormatted,
                  style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("zakat_fitr_total_text"),
                )
              }
            }

            Text(
              text = if (isAr) zakatResult.eidPrayerNoteAr else zakatResult.eidPrayerNoteEn,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Ramadan Reminders card (Musaharati & Laylat al-Qadr odd nights)
      item(key = "ramadan_reminders_card") {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("ramadan_reminders_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(
                text = if (isAr) "تنبيهات رمضان" else "Ramadan Reminders",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              )
            }

            // Musaharati toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isAr) "تذكير المسحّراتي (قبل الفجر)" else "Musaharati Reminder (Before Fajr)",
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                  text = if (isAr) {
                    "تنبيه للسحور قبل أذان الفجر بـ $musaharatiMinutes دقيقة"
                  } else {
                    "Suhoor wake-up alert $musaharatiMinutes min before Fajr"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = musaharatiEnabled,
                onCheckedChange = { checked ->
                  musaharatiEnabled = checked
                  scope.launch {
                    settingsRepo.setRamadanMusaharati(checked, musaharatiMinutes)
                    val updated = settings.copy(
                      ramadanMusaharatiEnabled = checked,
                      ramadanMusaharatiMinutesBeforeFajr = musaharatiMinutes,
                    )
                    RamadanReminderHelper.scheduleRamadanReminders(context, updated)
                  }
                },
                modifier = Modifier.testTag("ramadan_musaharati_switch"),
              )
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(30, 45, 60, 90).forEach { mins ->
                FilterChip(
                  selected = musaharatiMinutes == mins,
                  onClick = {
                    musaharatiMinutes = mins
                    scope.launch {
                      settingsRepo.setRamadanMusaharati(musaharatiEnabled, mins)
                      val updated = settings.copy(
                        ramadanMusaharatiEnabled = musaharatiEnabled,
                        ramadanMusaharatiMinutesBeforeFajr = mins,
                      )
                      RamadanReminderHelper.scheduleRamadanReminders(context, updated)
                    }
                  },
                  label = { Text(if (isAr) "$mins د" else "${mins}m") },
                  modifier = Modifier.testTag("ramadan_musaharati_chip_$mins"),
                )
              }
            }

            HorizontalDivider()

            // Laylat al-Qadr odd-nights toggle (OFF by default)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isAr) "تذكير ليالي القدر الوترية" else "Laylat al-Qadr Odd-Night Alerts",
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                  text = if (isAr) {
                    "تذكير واحد عند المغرب في ليالي 21، 23، 25، 27، 29 (اختياري)"
                  } else {
                    "One alert at Maghrib for nights 21, 23, 25, 27, 29 (opt-in)"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = laylatAlQadrEnabled,
                onCheckedChange = { checked ->
                  laylatAlQadrEnabled = checked
                  scope.launch {
                    settingsRepo.setRamadanLaylatAlQadrEnabled(checked)
                    val updated = settings.copy(ramadanLaylatAlQadrEnabled = checked)
                    RamadanReminderHelper.scheduleRamadanReminders(context, updated)
                  }
                },
                modifier = Modifier.testTag("ramadan_laylat_al_qadr_switch"),
              )
            }
          }
        }
      }

      if (rowsData.isEmpty()) {
        item(key = "loading_rows") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
            Text(
              text = if (isAr) "جارٍ حساب إمساكية 30 يوماً…" else "Calculating 30-day Imsakiyah…",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }

      item(key = "odd_nights_checklist") {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(21, 23, 25, 27, 29).forEach { odd ->
            FilterChip(
              selected = odd in oddNightsDone,
              onClick = { if (odd in oddNightsDone) oddNightsDone.remove(odd) else oddNightsDone.add(odd) },
              label = { Text(if (isAr) "ليلة $odd" else "Night $odd") },
            )
          }
        }
      }

      items(rowsData, key = { it.dayNumber }) { row ->
        val isTodayRow = row.dayNumber == todayRamadanDay
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (isTodayRow) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
          } else {
            MaterialTheme.colorScheme.surfaceContainer
          },
          border = if (isTodayRow) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = if (isAr) "${row.dayNumber} رمضان" else "Day ${row.dayNumber}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = row.gregorianLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = "${row.imsak} / ${row.fajr}",
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              text = if (isAr) "الإفطار ${row.maghrib}" else "Iftar ${row.maghrib}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MosqueDirectoryBottomSheet(
  mosques: List<SavedMosqueEntity>,
  language: AppLanguage,
  onSaveMosque: (SavedMosqueEntity) -> Unit,
  onDeleteMosque: (Long) -> Unit,
  onFindNearbyOnMap: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var showAddForm by remember { mutableStateOf(false) }
  var name by remember { mutableStateOf("") }
  var neighborhood by remember { mutableStateOf("") }
  var fajrIq by remember { mutableStateOf("05:30") }
  var dhuhrIq by remember { mutableStateOf("12:30") }
  var asrIq by remember { mutableStateOf("15:45") }
  var maghribIq by remember { mutableStateOf("17:45") }
  var ishaIq by remember { mutableStateOf("19:30") }
  var jumuahTime by remember { mutableStateOf("12:45") }
  var isPrimary by remember { mutableStateOf(true) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("mosque_directory_sheet"),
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Default.Mosque, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = if (isAr) "مساجدي ومواعيد الإقامة" else "My Mosques & Iqamah Times",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onFindNearbyOnMap,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("mosque_directory_nearby_map_button"),
        ) {
          Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isAr) "أقرب المساجد" else "Nearby on Map", maxLines = 1)
        }
        Button(
          onClick = { showAddForm = !showAddForm },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("add_mosque_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isAr) "إضافة مسجد" else "Add Mosque", maxLines = 1)
        }
      }

      if (showAddForm) {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text(if (isAr) "اسم المسجد" else "Mosque Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("mosque_name_input"),
            )
            OutlinedTextField(
              value = neighborhood,
              onValueChange = { neighborhood = it },
              label = { Text(if (isAr) "الحي / العنوان" else "Neighborhood") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = fajrIq, onValueChange = { fajrIq = it }, label = { Text("Fajr") }, singleLine = true, modifier = Modifier.weight(1f))
              OutlinedTextField(value = dhuhrIq, onValueChange = { dhuhrIq = it }, label = { Text("Dhuhr") }, singleLine = true, modifier = Modifier.weight(1f))
              OutlinedTextField(value = asrIq, onValueChange = { asrIq = it }, label = { Text("Asr") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = maghribIq, onValueChange = { maghribIq = it }, label = { Text("Maghrib") }, singleLine = true, modifier = Modifier.weight(1f))
              OutlinedTextField(value = ishaIq, onValueChange = { ishaIq = it }, label = { Text("Isha") }, singleLine = true, modifier = Modifier.weight(1f))
              OutlinedTextField(value = jumuahTime, onValueChange = { jumuahTime = it }, label = { Text("Jumuah") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = isPrimary, onCheckedChange = { isPrimary = it })
              Spacer(Modifier.width(4.dp))
              Text(if (isAr) "تعيين كمسجد رئيسي" else "Set as Primary Home Mosque")
            }
            Button(
              onClick = {
                if (name.trim().isNotEmpty()) {
                  onSaveMosque(
                    SavedMosqueEntity(
                      name = name.trim(),
                      neighborhood = neighborhood.trim(),
                      fajrIqamah = fajrIq.trim(),
                      dhuhrIqamah = dhuhrIq.trim(),
                      asrIqamah = asrIq.trim(),
                      maghribIqamah = maghribIq.trim(),
                      ishaIqamah = ishaIq.trim(),
                      jumuahTime = jumuahTime.trim(),
                      isPrimary = isPrimary,
                    )
                  )
                  name = ""
                  neighborhood = ""
                  showAddForm = false
                }
              },
              enabled = name.trim().isNotEmpty(),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_mosque_button"),
            ) {
              Text(strings.save)
            }
          }
        }
      }

      if (mosques.isEmpty()) {
        Text(
          text = if (isAr) "لم تضف مساجد محفوظة بعد. أضف مسجدك المفضل لعرض أوقات الإقامة والجمعة." else "No saved mosques yet. Add your local mosque to display congregation Iqamah and Jumu'ah times.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        mosques.forEach { mosque ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = if (mosque.isPrimary) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier.fillMaxWidth().testTag("saved_mosque_card_${mosque.id}"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  if (mosque.isPrimary) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                  }
                  Column {
                    Text(mosque.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    if (mosque.neighborhood.isNotBlank()) {
                      Text(mosque.neighborhood, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
                IconButton(onClick = { onDeleteMosque(mosque.id) }) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Delete mosque", tint = MaterialTheme.colorScheme.error)
                }
              }
              Text(
                text = "Fajr ${mosque.fajrIqamah} • Dhuhr ${mosque.dhuhrIqamah} • Asr ${mosque.asrIqamah} • Maghrib ${mosque.maghribIqamah} • Isha ${mosque.ishaIqamah} • Jumu'ah ${mosque.jumuahTime}",
                style = MaterialTheme.typography.bodySmall,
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
fun GreetingCardStudioBottomSheet(
  language: AppLanguage,
  defaultSenderName: String,
  onCardShared: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var selectedTemplate by remember { mutableStateOf(GreetingCardTemplate.RAMADAN) }
  var customMessage by remember { mutableStateOf("") }
  var senderName by remember(defaultSenderName) { mutableStateOf(defaultSenderName) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("greeting_card_studio_sheet"),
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
        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = if (isAr) "استوديو بطاقات التهنئة الإسلامية" else "Islamic Greeting Card Studio",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GreetingCardTemplate.entries.forEach { tpl ->
          FilterChip(
            selected = selectedTemplate == tpl,
            onClick = { selectedTemplate = tpl },
            label = { Text(if (isAr) tpl.titleAr else tpl.titleEn) },
            modifier = Modifier.testTag("greeting_template_${tpl.key.lowercase()}"),
          )
        }
      }

      val topColor = Color(android.graphics.Color.parseColor(selectedTemplate.topBgHex))
      val accentColor = Color(android.graphics.Color.parseColor(selectedTemplate.accentColorHex))
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = topColor,
        border = BorderStroke(2.dp, accentColor),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(if (isAr) "طه أذان" else "Taha Azan", style = MaterialTheme.typography.labelLarge, color = accentColor)
          Text(
            text = if (isAr) selectedTemplate.titleAr else selectedTemplate.titleEn,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
          )
          Text(
            text = customMessage.ifBlank { if (isAr) selectedTemplate.subtitleAr else selectedTemplate.subtitleEn },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE6F2EF),
          )
          if (senderName.isNotBlank()) {
            Text(text = "— $senderName", style = MaterialTheme.typography.labelLarge, color = accentColor)
          }
        }
      }

      OutlinedTextField(
        value = customMessage,
        onValueChange = { customMessage = it },
        label = { Text(if (isAr) "رسالة التهنئة (اختياري)" else "Custom message (optional)") },
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = senderName,
        onValueChange = { senderName = it },
        label = { Text(if (isAr) "المرسل" else "Sender name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = {
          val ok = IslamicGreetingCardHelper.shareGreetingCard(
            context = context,
            template = selectedTemplate,
            customMessage = customMessage,
            senderName = senderName,
            useArabic = isAr,
          )
          onCardShared(
            if (ok) (if (isAr) "تم إنشاء البطاقة ومشاركتها" else "Greeting card ready to share")
            else (if (isAr) "تعذر مشاركة البطاقة" else "Unable to share card")
          )
        },
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("share_greeting_card_button"),
      ) {
        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (isAr) "مشاركة كصورة PNG" else "Share PNG Card")
      }
    }
  }
}

@Composable
fun CustomHijriEventDialog(
  language: AppLanguage,
  onSave: (title: String, hijriMonth: Int, hijriDay: Int, notes: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var title by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var hijriMonth by remember { mutableIntStateOf(9) }
  var hijriDay by remember { mutableIntStateOf(1) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isAr) "إضافة مناسبة هجرية شخصية" else "Add Personal Hijri Event") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(if (isAr) "عنوان المناسبة" else "Event title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_event_title_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(strings.monthLabel, style = MaterialTheme.typography.labelMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
              TextButton(onClick = { hijriMonth = if (hijriMonth <= 1) 12 else hijriMonth - 1 }) { Text("-") }
              Text("$hijriMonth", fontWeight = FontWeight.Bold)
              TextButton(onClick = { hijriMonth = if (hijriMonth >= 12) 1 else hijriMonth + 1 }) { Text("+") }
            }
          }
          Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(strings.dayLabel, style = MaterialTheme.typography.labelMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
              TextButton(onClick = { hijriDay = if (hijriDay <= 1) 30 else hijriDay - 1 }) { Text("-") }
              Text("$hijriDay", fontWeight = FontWeight.Bold)
              TextButton(onClick = { hijriDay = if (hijriDay >= 30) 1 else hijriDay + 1 }) { Text("+") }
            }
          }
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(if (isAr) "ملاحظات (اختياري)" else "Notes (optional)") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.trim().isNotEmpty()) {
            onSave(title.trim(), hijriMonth, hijriDay, notes.trim())
            onDismiss()
          }
        },
        enabled = title.trim().isNotEmpty(),
        modifier = Modifier.testTag("save_custom_event_button"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}
