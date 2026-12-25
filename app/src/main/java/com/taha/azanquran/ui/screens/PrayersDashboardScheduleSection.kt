package com.taha.azanquran.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.ui.theme.LocalActiveThemePalette
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors

@Composable
internal fun DailyScheduleSectionHeader(
  strings: AppStrings,
  onOpenMonthlyCalendar: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = strings.dailyScheduleHeader,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    TextButton(
      onClick = onOpenMonthlyCalendar,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("open_monthly_calendar_button"),
    ) {
      Icon(
        imageVector = Icons.Default.DateRange,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(4.dp))
      Text(strings.monthlyCalendarChip)
    }
  }
}

@Composable
internal fun PrayerRowCard(
  entry: PrayerTimeEntry,
  isNext: Boolean,
  reminder: PrayerReminderConfig,
  onClick: () -> Unit,
  isPrayerLogged: Boolean = false,
  onTogglePrayerLogged: (() -> Unit)? = null,
) {
  val strings = LocalAppStrings.current
  val paletteAccents = LocalTahaPaletteColors.current
  val activePalette = LocalActiveThemePalette.current
  val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f

  val accentColor = if (isLightTheme) {
    if (activePalette == ThemePalette.NUR_ALFAJR) Color(0xFFB4893C) else MaterialTheme.colorScheme.primary
  } else {
    paletteAccents.goldAccent
  }
  val activeRowBg = if (isLightTheme) {
    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
  } else {
    paletteAccents.prayerRowActiveBg.copy(alpha = 0.72f)
  }
  val prayerNameColor = if (isNext && isLightTheme) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.onSurface
  }
  val prayerSubColor = MaterialTheme.colorScheme.onSurfaceVariant
  val prayerTimeColor = if (isNext) accentColor else MaterialTheme.colorScheme.onSurface
  val alertIconTint = when {
    isNext && reminder.enabled -> accentColor
    isNext -> accentColor.copy(alpha = 0.45f)
    reminder.enabled -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
  }

  val prayerIcon: ImageVector = when (entry.prayer) {
    PrayerName.FAJR -> Icons.Outlined.WbTwilight
    PrayerName.SUNRISE -> Icons.Outlined.WbSunny
    PrayerName.DHUHR -> Icons.Outlined.WbSunny
    PrayerName.ASR -> Icons.Outlined.WbSunny
    PrayerName.MAGHRIB -> Icons.Outlined.WbTwilight
    PrayerName.ISHA -> Icons.Rounded.NightsStay
  }

  val alertIcon: ImageVector = when {
    !reminder.enabled -> Icons.Default.NotificationsOff
    reminder.alertMode == AlertMode.FULL_ADHAN -> Icons.AutoMirrored.Filled.VolumeUp
    reminder.alertMode == AlertMode.VIBRATE_ONLY -> Icons.Default.Vibration
    else -> Icons.Default.NotificationsActive
  }

  val subText = if (!reminder.enabled) {
    strings.modeSilent
  } else {
    val offsetLabel = if (reminder.offsetMinutes > 0) " • -${reminder.offsetMinutes}m" else ""
    val volumeLabel = if (reminder.alertMode == AlertMode.FULL_ADHAN || reminder.alertMode == AlertMode.SOFT_CHIME) {
      " • ${reminder.volumePercent}%"
    } else {
      ""
    }
    when (reminder.alertMode) {
      AlertMode.FULL_ADHAN -> "${strings.soundLabel(reminder.sound)}$volumeLabel$offsetLabel"
      AlertMode.SOFT_CHIME -> "${strings.alertModeLabel(reminder.alertMode)} • ${strings.soundLabel(reminder.sound)}$volumeLabel$offsetLabel"
      else -> "${strings.alertModeLabel(reminder.alertMode)}$offsetLabel"
    }
  }

  val isArabic = strings.prayerLabel(PrayerName.FAJR) == "الفجر"
  val rowShape = RoundedCornerShape(14.dp)

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(rowShape)
      .clickable(onClick = onClick)
      .testTag("prayer_row_${entry.prayer.key.lowercase()}"),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = rowShape,
      color = if (isNext) activeRowBg else Color.Transparent,
      shadowElevation = 0.dp,
      tonalElevation = 0.dp,
    ) {
      Box(modifier = Modifier.fillMaxWidth()) {
        if (isNext) {
          Box(
            modifier = Modifier
              .align(Alignment.CenterStart)
              .padding(start = 4.dp)
              .width(3.dp)
              .height(28.dp)
              .clip(CircleShape)
              .background(accentColor),
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .background(
                  color = if (isNext) {
                    accentColor.copy(alpha = 0.18f)
                  } else {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                  },
                  shape = CircleShape,
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = prayerIcon,
                contentDescription = strings.prayerLabel(entry.prayer),
                tint = if (isNext) accentColor else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
              )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.padding(end = 8.dp)) {
              Text(
                text = strings.prayerLabel(entry.prayer),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = prayerNameColor,
              )
              Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = prayerSubColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = localizePrayerTimeForDisplay(entry.formattedTime, isArabic),
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
              ),
              color = prayerTimeColor,
            )
            Spacer(Modifier.width(10.dp))
            Icon(
              imageVector = alertIcon,
              contentDescription = strings.customizeAlert,
              tint = alertIconTint,
              modifier = Modifier.size(18.dp),
            )
            if (entry.prayer.isFard && onTogglePrayerLogged != null) {
              Spacer(Modifier.width(4.dp))
              IconButton(
                onClick = onTogglePrayerLogged,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("home_prayer_check_${entry.prayer.name}"),
              ) {
                Icon(
                  imageVector = if (isPrayerLogged) {
                    Icons.Default.CheckCircle
                  } else {
                    Icons.Outlined.RadioButtonUnchecked
                  },
                  contentDescription = if (isArabic) {
                    if (isPrayerLogged) "تم تسجيل ${strings.prayerLabel(entry.prayer)}"
                    else "تسجيل ${strings.prayerLabel(entry.prayer)}"
                  } else {
                    if (isPrayerLogged) "${strings.prayerLabel(entry.prayer)} logged"
                    else "Log ${strings.prayerLabel(entry.prayer)}"
                  },
                  tint = when {
                    isPrayerLogged -> Color(0xFF10B981)
                    isNext -> accentColor.copy(alpha = 0.78f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                  },
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    }

    if (entry.prayer != PrayerName.ISHA) {
      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
      )
    }
  }
}
