package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.prayer.RamadanCountdownTarget
import com.taha.azanquran.domain.prayer.RamadanImsakiyahCalculator
import com.taha.azanquran.domain.prayer.RamadanStatus
import com.taha.azanquran.ui.share.DailyImsakiyahShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.delay

/**
 * Dedicated Ramadan Mode header card shown on the Prayers Dashboard whenever Ramadan is active
 * (auto-detected via HijriDateConverter or enabled via Settings Ramadan Preview toggle).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RamadanDashboardHeaderCard(
  ramadanStatus: RamadanStatus,
  schedule: DailyPrayerSchedule?,
  settings: UserAppSettings,
  onToggleCheckin: (dateKey: String, checkinKey: String) -> Unit,
  onOpenImsakiyah: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(schedule) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay(1_000L)
    }
  }

  val countdown = remember(schedule, nowMillis, settings.ramadanImsakOffsetMinutes, settings.use24Hour) {
    schedule?.let {
      RamadanImsakiyahCalculator.computeLiveCountdown(
        schedule = it,
        nowMillis = nowMillis,
        imsakOffsetMinutes = settings.ramadanImsakOffsetMinutes,
        timeZoneId = settings.activeCity.timeZoneId,
        use24Hour = settings.use24Hour,
      )
    }
  }

  val todayDateKey = remember(nowMillis / 60_000L, settings.activeCity.timeZoneId) {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
    }.format(Date(nowMillis))
  }
  val sameCheckinDay = settings.ramadanCheckinDateKey == todayDateKey
  val taraweehDone = sameCheckinDay && settings.ramadanTaraweehDone
  val qiyamDone = sameCheckinDay && settings.ramadanQiyamDone
  val khatmahDone = sameCheckinDay && settings.ramadanKhatmahDone

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("ramadan_dashboard_header_card"),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            listOf(
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
            ),
          ),
        )
        .padding(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
              imageVector = Icons.Default.NightsStay,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
            Column {
              Text(
                text = if (isAr) {
                  "وضع رمضان المبارك ${ramadanStatus.hijriYear} هـ"
                } else {
                  "Ramadan Mode ${ramadanStatus.hijriYear} AH"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = when {
                  ramadanStatus.isPreviewMode && isAr -> "معاينة رمضان • الإمساك قبل الفجر بـ ${settings.ramadanImsakOffsetMinutes} د"
                  ramadanStatus.isPreviewMode -> "Ramadan Preview • Imsak ${settings.ramadanImsakOffsetMinutes}m before Fajr"
                  isAr -> "اليوم ${ramadanStatus.ramadanDay} من ${ramadanStatus.daysInRamadan} • ${settings.activeCity.name}"
                  else -> "Day ${ramadanStatus.ramadanDay} of ${ramadanStatus.daysInRamadan} • ${settings.activeCity.name}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          FilledTonalButton(
            onClick = onOpenImsakiyah,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("open_ramadan_imsakiyah_button"),
          ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "الإمساكية" else "Imsakiyah", maxLines = 1)
          }
        }

        if (countdown != null) {
          val targetLabel = when (countdown.target) {
            RamadanCountdownTarget.IMSAK_SUHOOR ->
              if (isAr) "العدّ التنازلي للإمساك والسحور" else "Countdown to Suhoor / Imsak"
            RamadanCountdownTarget.IFTAR ->
              if (isAr) "العدّ التنازلي للإفطار (المغرب)" else "Countdown to Iftar (Maghrib)"
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = if (countdown.target == RamadanCountdownTarget.IFTAR) {
                      Icons.Default.WbTwilight
                    } else {
                      Icons.Default.AutoAwesome
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                Text(
                  text = countdown.formattedCountdown,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("ramadan_live_countdown_text"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                val imsakText = if (isAr) countdown.imsakFormatted.replace(" AM", " ص").replace(" PM", " م") else countdown.imsakFormatted
                val fajrText = if (isAr) countdown.fajrFormatted.replace(" AM", " ص").replace(" PM", " م") else countdown.fajrFormatted
                val iftarText = if (isAr) countdown.maghribFormatted.replace(" AM", " ص").replace(" PM", " م") else countdown.maghribFormatted
                Text(
                  text = if (isAr) "الإمساك: $imsakText" else "Imsak: $imsakText",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = if (isAr) "الفجر: $fajrText" else "Fajr: $fajrText",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = if (isAr) "الإفطار: $iftarText" else "Iftar: $iftarText",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = if (isAr) "متابعة عبادات اليوم في رمضان:" else "Daily Ramadan Check-ins:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = taraweehDone,
              onClick = { onToggleCheckin(todayDateKey, "taraweeh") },
              label = { Text(if (isAr) "التراويح" else "Taraweeh") },
              leadingIcon = if (taraweehDone) {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else {
                null
              },
              modifier = Modifier.testTag("ramadan_checkin_taraweeh"),
            )
            FilterChip(
              selected = qiyamDone,
              onClick = { onToggleCheckin(todayDateKey, "qiyam") },
              label = { Text(if (isAr) "قيام الليل" else "Qiyam") },
              leadingIcon = if (qiyamDone) {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else {
                null
              },
              modifier = Modifier.testTag("ramadan_checkin_qiyam"),
            )
            FilterChip(
              selected = khatmahDone,
              onClick = { onToggleCheckin(todayDateKey, "khatmah") },
              label = { Text(if (isAr) "ورد ختمة رمضان" else "Ramadan Khatmah") },
              leadingIcon = if (khatmahDone) {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else {
                null
              },
              modifier = Modifier.testTag("ramadan_checkin_khatmah"),
            )
          }
        }

        // Ramadan Pack quick actions: Share Today's Imsakiyah & Zakat al-Fitr / Reminders
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              val tz = TimeZone.getTimeZone(settings.activeCity.timeZoneId)
              val gregText = SimpleDateFormat(
                "d MMM yyyy",
                if (isAr) Locale.forLanguageTag("ar") else Locale.ENGLISH,
              ).apply {
                timeZone = tz
              }.format(Date(nowMillis))
              val hijriText = when {
                ramadanStatus.ramadanDay > 0 && isAr ->
                  "${ramadanStatus.ramadanDay} رمضان ${ramadanStatus.hijriYear} هـ"
                ramadanStatus.ramadanDay > 0 ->
                  "${ramadanStatus.ramadanDay} Ramadan ${ramadanStatus.hijriYear} AH"
                isAr -> "رمضان ${ramadanStatus.hijriYear} هـ"
                else -> "Ramadan ${ramadanStatus.hijriYear} AH"
              }
              DailyImsakiyahShareHelper.shareDailyImsakiyah(
                context = context,
                cityName = settings.activeCity.name,
                hijriDateText = hijriText,
                gregorianDateText = gregText,
                imsakTime = countdown?.imsakFormatted ?: "--:--",
                fajrTime = countdown?.fajrFormatted ?: "--:--",
                iftarTime = countdown?.maghribFormatted ?: "--:--",
                isRtl = isAr,
              )
            },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("ramadan_share_today_imsakiyah_btn"),
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isAr) "مشاركة إمساكية اليوم" else "Share Today",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          FilledTonalButton(
            onClick = onOpenImsakiyah,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("ramadan_open_pack_tools_btn"),
          ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isAr) "زكاة الفطر والتنبيهات" else "Zakat & Alerts",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
