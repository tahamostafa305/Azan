package com.taha.azanquran.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.SavedMosqueEntity
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.ForbiddenPrayerPeriod
import com.taha.azanquran.domain.model.ForbiddenPrayerWindow
import com.taha.azanquran.domain.model.NightAndSunnahMilestones
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.IslamicCalendarEvents
import com.taha.azanquran.domain.prayer.SunnahFastType
import com.taha.azanquran.domain.prayer.UpcomingIslamicEvent
import com.taha.azanquran.localization.FastingEventsCopy
import com.taha.azanquran.localization.FastingEventsStrings
import com.taha.azanquran.ui.components.todayGregorianDateFallback
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FastingTrackerCard(
  uiState: PrayerDashboardUiState,
  onToggleTodayFasting: () -> Unit,
  onToggleFastingDay: (String, String, SunnahFastType) -> Unit,
) {
  val lang = uiState.settings.language
  val copy: FastingEventsStrings = remember(lang) { FastingEventsCopy.forLanguage(lang) }
  val fallbackGreg = uiState.currentGregorianDate ?: todayGregorianDateFallback()
  val fallbackHijri = uiState.currentHijriDate ?: HijriDateConverter.gregorianToHijri(
    fallbackGreg.year,
    fallbackGreg.month,
    fallbackGreg.day,
  )
  val todayStatus = uiState.todayFastingStatus ?: remember(fallbackGreg, fallbackHijri) {
    IslamicCalendarEvents.inspectFastingDay(fallbackGreg, fallbackHijri)
  }
  val upcomingFasts = uiState.upcomingSunnahFasts.ifEmpty {
    remember(fallbackGreg) { IslamicCalendarEvents.upcomingSunnahFasts(fallbackGreg, limit = 5) }
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dashboard_fasting_tracker_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(36.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.NightsStay,
                contentDescription = copy.fastingTrackerTitle,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = copy.fastingTrackerTitle,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = copy.fastingTrackerSubtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = "${uiState.completedFastsCount} ${copy.totalFastedLabel}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
              .padding(horizontal = 10.dp, vertical = 4.dp)
              .testTag("fasting_completed_count_badge"),
          )
        }
      }

      if (todayStatus.recommendedTypes.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          todayStatus.recommendedTypes.forEach { fastType ->
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
              Text(
                text = "${copy.todayBadge}: ${copy.fastTypeLabel(fastType)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      FilledTonalButton(
        onClick = onToggleTodayFasting,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("toggle_today_fast_button"),
      ) {
        Icon(
          imageVector = if (todayStatus.isFasted) Icons.Default.Check else Icons.Default.EventAvailable,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (todayStatus.isFasted) copy.fastedTodayLabel else copy.markTodayFasted,
        )
      }

      Text(
        text = copy.upcomingSunnahTitle,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        upcomingFasts.take(4).forEach { fastDay ->
          val hijriShort = "${fastDay.hijriDate.day}/${fastDay.hijriDate.month}"
          val typeLabel = copy.fastTypeLabel(fastDay.primaryType)
          AssistChip(
            onClick = {
              val fullHijri = HijriDateConverter.formatHijriDate(
                date = fastDay.hijriDate,
                language = lang,
                includeWeekday = false,
              )
              onToggleFastingDay(fastDay.dateKey, fullHijri, fastDay.primaryType)
            },
            label = {
              Text("$typeLabel • $hijriShort")
            },
            leadingIcon = if (fastDay.isFasted) {
              {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = copy.fastedTodayLabel,
                  modifier = Modifier.size(16.dp),
                )
              }
            } else {
              null
            },
            modifier = Modifier.testTag("upcoming_fast_chip_${fastDay.dateKey}"),
          )
        }
      }
    }
  }
}

@Composable
internal fun NightMilestonesCard(
  milestones: NightAndSunnahMilestones,
  language: AppLanguage,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dashboard_night_milestones_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.NightsStay,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = if (isAr) "محطات الليل والضحى" else "Night & Sunnah Milestones",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MilestoneCell(
          label = if (isAr) "الإمساك" else "Imsak",
          value = milestones.imsakFormatted,
          modifier = Modifier.weight(1f),
        )
        MilestoneCell(
          label = if (isAr) "الضحى" else "Duha",
          value = milestones.duhaFormatted,
          modifier = Modifier.weight(1f),
        )
        MilestoneCell(
          label = if (isAr) "منتصف الليل" else "Midnight",
          value = milestones.midnightFormatted,
          modifier = Modifier.weight(1f),
        )
        MilestoneCell(
          label = if (isAr) "الثلث الأخير" else "Last 3rd",
          value = milestones.lastThirdFormatted,
          modifier = Modifier.weight(1f),
        )
      }
      if (milestones.forbiddenWindows.isNotEmpty()) {
        val activeWindow = milestones.activeForbiddenWindow(System.currentTimeMillis())
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_forbidden_times_section"),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isAr) "أوقات النهي عن النافلة" else "Prohibited Nafl Times",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (activeWindow != null) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFF59E0B).copy(alpha = 0.2f),
                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
              ) {
                Text(
                  text = if (isAr) "وقت نهي الآن" else "Active Now",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = Color(0xFFF59E0B),
                  modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .testTag("dashboard_forbidden_active_badge"),
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            milestones.forbiddenWindows.forEach { window ->
              ForbiddenWindowCell(
                window = window,
                isAr = isAr,
                isActive = window == activeWindow,
                modifier = Modifier.weight(1f),
              )
            }
          }
          Text(
            text = if (isAr) {
              "الأوقات تقريبية ومبنية على الشائع (الشروق، الزوال، الغروب). اسأل أهل العلم عن باقي الأوقات."
            } else {
              "Times are approximate and based on the commonly cited windows (sunrise, zenith, sunset). Consult scholars regarding other times."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("dashboard_forbidden_times_note"),
          )
        }
      }
    }
  }
}

@Composable
private fun ForbiddenWindowCell(
  window: ForbiddenPrayerWindow,
  isAr: Boolean,
  isActive: Boolean,
  modifier: Modifier = Modifier,
) {
  val amberColor = Color(0xFFF59E0B)
  val label = when (window.period) {
    ForbiddenPrayerPeriod.AFTER_SUNRISE -> if (isAr) "الشروق" else "Sunrise"
    ForbiddenPrayerPeriod.SOLAR_ZENITH -> if (isAr) "الزوال" else "Zenith"
    ForbiddenPrayerPeriod.BEFORE_SUNSET -> if (isAr) "الغروب" else "Sunset"
  }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = if (isActive) amberColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
    border = if (isActive) BorderStroke(1.dp, amberColor) else null,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        ),
        color = if (isActive) amberColor else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = "${window.startFormatted} - ${window.endFormatted}",
        style = MaterialTheme.typography.labelSmall,
        color = if (isActive) amberColor else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun MilestoneCell(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
      )
    }
  }
}

@Composable
internal fun PrimaryMosqueIqamahCard(
  mosque: SavedMosqueEntity,
  language: AppLanguage,
  onManage: () -> Unit,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dashboard_primary_mosque_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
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
          Icon(Icons.Default.Mosque, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
          Column {
            Text(mosque.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            if (mosque.neighborhood.isNotBlank()) {
              Text(mosque.neighborhood, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
        TextButton(onClick = onManage, modifier = Modifier.minimumInteractiveComponentSize()) {
          Text(if (isAr) "إدارة" else "Manage")
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("${if (isAr) "الفجر" else "Fajr"} ${mosque.fajrIqamah}", style = MaterialTheme.typography.labelSmall)
        Text("${if (isAr) "الظهر" else "Dhuhr"} ${mosque.dhuhrIqamah}", style = MaterialTheme.typography.labelSmall)
        Text("${if (isAr) "العصر" else "Asr"} ${mosque.asrIqamah}", style = MaterialTheme.typography.labelSmall)
        Text("${if (isAr) "المغرب" else "Maghrib"} ${mosque.maghribIqamah}", style = MaterialTheme.typography.labelSmall)
        Text("${if (isAr) "العشاء" else "Isha"} ${mosque.ishaIqamah}", style = MaterialTheme.typography.labelSmall)
      }
      if (mosque.jumuahTime.isNotBlank()) {
        Text(
          text = if (isAr) "صلاة الجمعة: ${mosque.jumuahTime}" else "Jumu'ah Khutbah: ${mosque.jumuahTime}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    }
  }
}

@Composable
internal fun IslamicEventsCard(
  uiState: PrayerDashboardUiState,
  onOpenAddEvent: () -> Unit = {},
  onDeleteCustomEvent: (Long) -> Unit = {},
) {
  val lang = uiState.settings.language
  val copy = remember(lang) { FastingEventsCopy.forLanguage(lang) }
  val isArabicScript = lang == AppLanguage.AR || lang == AppLanguage.UR
  val fallbackGreg = uiState.currentGregorianDate ?: todayGregorianDateFallback()
  val events: List<UpcomingIslamicEvent> = uiState.upcomingIslamicEvents.ifEmpty {
    remember(fallbackGreg) { IslamicCalendarEvents.upcomingIslamicEvents(fallbackGreg, limit = 4) }
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dashboard_islamic_events_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.CalendarMonth,
            contentDescription = copy.islamicEventsTitle,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = copy.islamicEventsTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        TextButton(
          onClick = onOpenAddEvent,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("add_custom_hijri_event_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (isArabicScript) "مناسبة" else "Add Event")
        }
      }

      if (uiState.customHijriEvents.isNotEmpty()) {
        uiState.customHijriEvents.forEach { custom ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("custom_hijri_event_row_${custom.id}"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = custom.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              )
              Text(
                text = "${custom.hijriDay}/${custom.hijriMonth} AH" +
                  if (custom.notes.isNotBlank()) " • ${custom.notes}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { onDeleteCustomEvent(custom.id) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete custom event",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      events.forEach { event ->
        val gregLabel = remember(event.gregorianDate, lang) {
          HijriDateConverter.formatGregorianDate(
            date = event.gregorianDate,
            language = lang,
            includeWeekday = false,
          )
        }
        val badgeText = when (event.daysUntil) {
          0 -> copy.todayBadge
          1 -> copy.tomorrowBadge
          else -> "${event.daysUntil} ${copy.daysUntilSuffix}"
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("islamic_event_row_${event.category.key}"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = copy.eventTitle(event.category, isArabic = isArabicScript),
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = gregLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.width(8.dp))
          Surface(
            shape = RoundedCornerShape(50),
            color = if (event.daysUntil <= 1) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.secondaryContainer
            },
          ) {
            Text(
              text = badgeText,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = if (event.daysUntil <= 1) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSecondaryContainer
              },
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}
