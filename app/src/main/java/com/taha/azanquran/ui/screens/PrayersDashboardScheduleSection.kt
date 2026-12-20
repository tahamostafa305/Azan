package com.taha.azanquran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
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
  if (LocalActiveThemePalette.current == ThemePalette.NUR_ALFAJR) {
    NurAlFajrPrayerRow(entry, isNext, reminder, onClick, isPrayerLogged, onTogglePrayerLogged)
    return
  }
  val strings = LocalAppStrings.current
  val paletteAccents = LocalTahaPaletteColors.current
  val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f

  val inactiveSurface = if (isLightTheme) MaterialTheme.colorScheme.surface else Color(0xFF141414)
  val containerColor = if (isNext) Color(0xFF241406) else inactiveSurface
  val activeBorderBrush = remember(paletteAccents.goldAccent) {
    Brush.horizontalGradient(
      colors = listOf(
        Color(0xFFD97706),
        Color(0xFFF59E0B),
        Color(0xFFFCD34D),
        Color(0xFFF59E0B),
        Color(0xFFD97706),
      )
    )
  }
  val activeBgBrush = remember {
    Brush.horizontalGradient(
      colors = listOf(
        Color(0xFF221305),
        Color(0xFF472306),
        Color(0xFF6B3409),
      )
    )
  }

  val prayerNameColor = when {
    isNext -> Color(0xFFFAF7F2)
    isLightTheme -> MaterialTheme.colorScheme.onSurface
    else -> Color(0xFFFAF7F2)
  }
  val prayerSubColor = when {
    isNext -> Color(0xFFFCD34D).copy(alpha = 0.92f)
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  val prayerTimeColor = when {
    isNext -> Color(0xFFFCD34D)
    isLightTheme -> MaterialTheme.colorScheme.primary
    else -> Color(0xFFFAF7F2)
  }
  val alertIconTint = when {
    isNext && reminder.enabled -> Color(0xFFFCD34D)
    isNext -> Color.White.copy(alpha = 0.45f)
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

  // Dark Charcoal Prayer Card (16dp radius) with Glowing Amber Border & warm gradient on next prayer
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .testTag("prayer_row_${entry.prayer.key.lowercase()}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isNext) 4.dp else 0.dp),
    border = if (isNext) {
      BorderStroke(
        width = 1.8.dp,
        brush = activeBorderBrush,
      )
    } else {
      BorderStroke(1.dp, if (isLightTheme) Color(0xFFE7DFD3) else Color(0xFF2D2418))
    },
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .then(
          if (isNext) {
            Modifier.background(activeBgBrush)
          } else {
            Modifier
          }
        ),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier.size(36.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = CircleShape,
              color = if (isNext) {
                paletteAccents.goldAccent.copy(alpha = 0.22f)
              } else {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
              },
              border = BorderStroke(
                width = 1.dp,
                color = if (isNext) {
                  paletteAccents.goldAccent.copy(alpha = 0.7f)
                } else {
                  MaterialTheme.colorScheme.secondary.copy(alpha = 0.32f)
                },
              ),
              modifier = Modifier.size(34.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = prayerIcon,
                  contentDescription = strings.prayerLabel(entry.prayer),
                  tint = if (isNext) paletteAccents.goldAccent else MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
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
          val isArabic = strings.prayerLabel(PrayerName.FAJR) == "الفجر"
          Text(
            text = localizePrayerTimeForDisplay(entry.formattedTime, isArabic),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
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
                  isNext -> Color(0xFFFCD34D).copy(alpha = 0.78f)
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
}

@Composable
private fun NurAlFajrPrayerRow(
  entry: PrayerTimeEntry,
  isNext: Boolean,
  reminder: PrayerReminderConfig,
  onClick: () -> Unit,
  isPrayerLogged: Boolean = false,
  onTogglePrayerLogged: (() -> Unit)? = null,
) {
  val strings = LocalAppStrings.current
  val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f

  val nextHighlightColor = if (isLightTheme) Color(0xFF16283D) else Color(0xFFF2C879)
  val nextGoldTint = if (isLightTheme) Color(0xFFB4893C) else Color(0xFFF2C879)
  val prayerNameColor = if (isNext) nextHighlightColor else MaterialTheme.colorScheme.onSurface
  val prayerTimeColor = if (isNext) nextHighlightColor else MaterialTheme.colorScheme.onSurface
  val prayerSubColor = MaterialTheme.colorScheme.onSurfaceVariant
  val alertIconTint = when {
    isNext && reminder.enabled -> nextHighlightColor
    isNext -> nextHighlightColor.copy(alpha = 0.45f)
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

  val rowContent: @Composable () -> Unit = {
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
                nextGoldTint.copy(alpha = 0.22f)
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
            tint = if (isNext) nextGoldTint else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
          )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.padding(end = 8.dp)) {
          Text(
            text = strings.prayerLabel(entry.prayer),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.SemiBold,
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
            fontWeight = FontWeight.Bold,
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
                isNext -> nextHighlightColor.copy(alpha = 0.78f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
              },
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }
    }
  }

  if (isNext) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .testTag("prayer_row_${entry.prayer.key.lowercase()}"),
      shape = RoundedCornerShape(14.dp),
      color = if (isLightTheme) Color(0xFFFBEECB) else Color(0xFF1E3348),
      shadowElevation = 0.dp,
      tonalElevation = 0.dp,
      border = BorderStroke(
        width = 1.2.dp,
        color = if (isLightTheme) Color(0xFFB4893C) else Color(0xFFF2C879),
      ),
    ) {
      rowContent()
    }
  } else {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .testTag("prayer_row_${entry.prayer.key.lowercase()}"),
    ) {
      rowContent()
      HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
      )
    }
  }
}
