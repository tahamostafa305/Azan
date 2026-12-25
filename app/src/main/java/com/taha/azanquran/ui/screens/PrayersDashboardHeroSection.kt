package com.taha.azanquran.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.R
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.IqamaScheduleCalculator
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.OptimizationGuideCopy
import com.taha.azanquran.ui.components.TahaMihrabArchHeader
import com.taha.azanquran.ui.components.TahaSoundwaveOnPill
import com.taha.azanquran.ui.components.todayGregorianDateFallback
import com.taha.azanquran.ui.theme.LocalActiveThemePalette
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import com.taha.azanquran.ui.theme.nurAlFajrSkyGradient
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.util.TimeZone

@Composable
internal fun HeroCountdownCard(
  uiState: PrayerDashboardUiState,
  schedule: DailyPrayerSchedule?,
  hasLocationPermission: Boolean,
  strings: AppStrings,
  context: Context,
  countdownTextFlow: StateFlow<String>? = null,
  onRefreshGps: () -> Unit,
  onRequestLocation: () -> Unit,
  onQuickToggleTheme: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenHijriConverter: () -> Unit,
  onCustomizeNextPrayer: () -> Unit = {},
) {
  val paletteAccents = LocalTahaPaletteColors.current
  val activePalette = LocalActiveThemePalette.current
  val isNurAlFajr = activePalette == ThemePalette.NUR_ALFAJR
  val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
  val skyStops = if (isNurAlFajr) {
    nurAlFajrSkyGradient(uiState.nextPrayer?.prayer, darkTheme = !isLightTheme)
  } else {
    emptyList()
  }
  val isAr = uiState.settings.language == AppLanguage.AR || uiState.settings.language == AppLanguage.UR
  val nextPrayerReminder = uiState.nextPrayer?.prayer?.let {
    uiState.settings.reminderConfigs[it] ?: PrayerReminderConfig(it)
  }
  val isNextAlertOn = nextPrayerReminder?.enabled != false
  val cityDisplay = schedule?.cityName ?: uiState.settings.activeCity.name

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Signature Islamic Mihrab Arch header with cerulean sky top corners and metallic gold trim
    TahaMihrabArchHeader(skyGradient = if (isNurAlFajr) skyStops else null) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Discreet utility controls row inside upper arch
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, paletteAccents.goldAccent.copy(alpha = 0.45f)),
          ) {
            Text(
              text = strings.appName,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("dashboard_brand_title"),
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onQuickToggleTheme,
              modifier = Modifier
                .size(40.dp)
                .testTag("dashboard_theme_toggle"),
            ) {
              Icon(
                imageVector = Icons.Default.Brightness4,
                contentDescription = strings.darkMode,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(
              onClick = {
                if (schedule != null) {
                  val summary = buildString {
                    appendLine("${strings.appName} — ${schedule.cityName} (${schedule.hijriDate})")
                    val isArabicUi = uiState.settings.language == AppLanguage.AR
                    schedule.entries.forEach { e ->
                      appendLine("${strings.prayerLabel(e.prayer)}: ${localizePrayerTimeForDisplay(e.formattedTime, isArabicUi)}")
                    }
                    appendLine("${strings.qiblaDirection}: ${schedule.qiblaBearingDegrees.toInt()}°")
                  }
                  val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, summary)
                  }
                  runCatching {
                    val chooser = Intent.createChooser(shareIntent, strings.shareSchedule).apply {
                      if (context !is android.app.Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                      }
                    }
                    context.startActivity(chooser)
                  }
                }
              },
              modifier = Modifier
                .size(40.dp)
                .testTag("share_schedule_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Share,
                contentDescription = strings.shareSchedule,
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                modifier = Modifier.size(19.dp),
              )
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("dashboard_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = strings.settingsTitle,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(6.dp))

        Text(
          text = if (isAr) "مواقيت الصلاة اليوم" else "Today's Prayer Times",
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(4.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable {
              if (hasLocationPermission) onRefreshGps() else onRequestLocation()
            }
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("gps_refresh_button"),
        ) {
          if (uiState.isFetchingGps) {
            CircularProgressIndicator(
              modifier = Modifier.size(14.dp),
              color = MaterialTheme.colorScheme.secondary,
              strokeWidth = 1.8.dp,
              strokeCap = StrokeCap.Round,
            )
            Spacer(Modifier.width(6.dp))
          } else {
            Icon(
              imageVector = Icons.Default.MyLocation,
              contentDescription = strings.refreshLocation,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
          }
          Text(
            text = cityDisplay,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1,
          )
        }
      }
    }

    val heroBgBrush = remember(isNurAlFajr, skyStops, paletteAccents.heroGradient) {
      if (isNurAlFajr) {
        Brush.verticalGradient(colors = skyStops)
      } else {
        Brush.verticalGradient(colors = paletteAccents.heroGradient)
      }
    }
    val heroScrimBrush = remember(isNurAlFajr, isLightTheme, paletteAccents.heroGradient) {
      if (isNurAlFajr) {
        if (isLightTheme) {
          Brush.verticalGradient(
            colors = listOf(
              Color(0x00F7F3EA),
              Color(0x0FF2C879),
              Color(0x1AF7F3EA),
              Color(0x00F7F3EA),
            )
          )
        } else {
          Brush.verticalGradient(
            colors = listOf(
              Color(0xB80E1A26),
              Color(0x7A16283D),
              Color(0x9E1E3A56),
              Color(0xCC0E1A26),
            )
          )
        }
      } else {
        Brush.verticalGradient(
          colors = listOf(
            Color(0xB8080605),
            Color(0x7A3D1D06),
            Color(0x9E78350F),
            Color(0xCC0D0A08),
          )
        )
      }
    }
    val countdownGlowShadow = remember(isNurAlFajr, isLightTheme) {
      if (isLightTheme) {
        Shadow(
          color = Color.Transparent,
          offset = Offset(0f, 0f),
          blurRadius = 0f,
        )
      } else if (isNurAlFajr) {
        Shadow(
          color = Color(0x4DF2C879),
          offset = Offset(0f, 0f),
          blurRadius = 10f,
        )
      } else {
        Shadow(
          color = Color(0x4DF59E0B),
          offset = Offset(0f, 0f),
          blurRadius = 10f,
        )
      }
    }
    val heroBorderColor = if (isLightTheme) {
      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
    } else {
      Color.White.copy(alpha = 0.12f)
    }

    // Hero Countdown Card with subtle Mihrab Silhouette Arch
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      elevation = CardDefaults.cardElevation(defaultElevation = if (isLightTheme) 2.dp else 0.dp),
      border = BorderStroke(width = 1.dp, color = heroBorderColor),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(heroBgBrush),
      ) {
        // Warm sunset horizon mosque artwork
        Image(
          painter = painterResource(id = R.drawable.img_hero_mihrab),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          alpha = 0.30f,
          modifier = Modifier.matchParentSize(),
        )
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(heroScrimBrush)
        )
        // Centered subtle geometric Mihrab silhouette arch framing the countdown
        Spacer(
          modifier = Modifier
            .matchParentSize()
            .drawWithCache {
              val w = size.width
              val h = size.height
              val archLeft = w * 0.14f
              val archRight = w * 0.86f
              val archTop = h * 0.06f
              val archBottom = h * 0.96f
              val mihrabPath = Path().apply {
                moveTo(archLeft, archBottom)
                lineTo(archLeft, h * 0.42f)
                cubicTo(
                  archLeft, h * 0.22f,
                  w * 0.36f, h * 0.15f,
                  w * 0.50f, archTop,
                )
                cubicTo(
                  w * 0.64f, h * 0.15f,
                  archRight, h * 0.22f,
                  archRight, h * 0.42f,
                )
                lineTo(archRight, archBottom)
              }
              val mihrabFillBrush = Brush.verticalGradient(
                colors = if (isLightTheme && isNurAlFajr) {
                  listOf(
                    Color(0x18B4893C),
                    Color(0x0AB4893C),
                    Color.Transparent,
                  )
                } else {
                  listOf(
                    Color(0x1EF59E0B),
                    Color(0x0CD97706),
                    Color.Transparent,
                  )
                }
              )
              val mihrabStrokeBrush = Brush.verticalGradient(
                colors = if (isLightTheme && isNurAlFajr) {
                  listOf(
                    Color(0x4DB4893C),
                    Color(0x26B4893C),
                    Color(0x08B4893C),
                  )
                } else {
                  listOf(
                    Color(0x59FCD34D),
                    Color(0x2EF59E0B),
                    Color(0x0AB45309),
                  )
                }
              )
              val strokeStyle = Stroke(
                width = 1.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
              )
              onDrawBehind {
                drawPath(path = mihrabPath, brush = mihrabFillBrush)
                drawPath(path = mihrabPath, brush = mihrabStrokeBrush, style = strokeStyle)
              }
            },
        )

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = uiState.nextPrayer?.let { strings.prayerLabel(it.prayer) } ?: "--",
            style = MaterialTheme.typography.headlineLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 30.sp,
            ),
            color = if (isNurAlFajr) {
              if (isLightTheme) Color(0xFF16283D) else Color(0xFFF7F3EA)
            } else {
              Color(0xFFFAF7F2)
            },
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(4.dp))

          Text(
            text = if (isAr) "الوقت المتبقي" else strings.startsIn,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isNurAlFajr) {
              if (isLightTheme) Color(0xFF3E4E5E) else Color(0xFFC9D6E2).copy(alpha = 0.88f)
            } else {
              Color(0xFFE7D8C5).copy(alpha = 0.88f)
            },
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(4.dp))

          LiveCountdownText(
            countdownTextFlow = countdownTextFlow,
            fallbackText = uiState.countdownText,
            prefix = "",
            style = MaterialTheme.typography.displaySmall.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 38.sp,
              letterSpacing = 1.5.sp,
              fontFeatureSettings = "tnum",
              shadow = countdownGlowShadow,
            ),
            color = if (isNurAlFajr) {
              if (isLightTheme) Color(0xFF16283D) else Color(0xFFF2C879)
            } else {
              Color(0xFFFCD34D)
            },
          )

          if (uiState.settings.iqamaPreferences.hasAnyEnabled() && schedule != null) {
            val iqamaTimeZone = remember(uiState.settings.activeCity.timeZoneId) {
              uiState.settings.activeCity.timeZoneId.takeIf { it.isNotBlank() }?.let { TimeZone.getTimeZone(it) }
                ?: TimeZone.getDefault()
            }
            var iqamaNowMillis by remember(schedule, uiState.settings.iqamaPreferences) {
              mutableLongStateOf(System.currentTimeMillis())
            }
            LaunchedEffect(schedule, uiState.settings.iqamaPreferences) {
              while (true) {
                iqamaNowMillis = System.currentTimeMillis()
                delay(1000L)
              }
            }
            val upcomingIqama = IqamaScheduleCalculator.computeUpcomingIqama(
              schedule = schedule,
              prefs = uiState.settings.iqamaPreferences,
              nowMillis = iqamaNowMillis,
              timeZone = iqamaTimeZone,
              isSummerTimeActive = uiState.settings.isSummerTimeActive,
            )
            if (upcomingIqama != null) {
              val iqamaPrayerLabel = strings.prayerLabel(upcomingIqama.prayerName)
              val iqamaCountdown = IqamaScheduleCalculator.formatCountdown(
                remainingMillis = upcomingIqama.remainingMillis,
                isArabic = isAr,
              )
              val iqamaPillText = if (isAr) {
                "الإقامة ($iqamaPrayerLabel): $iqamaCountdown"
              } else {
                "Iqama ($iqamaPrayerLabel): $iqamaCountdown"
              }
              Spacer(Modifier.height(6.dp))
              Surface(
                shape = RoundedCornerShape(50),
                color = if (isNurAlFajr) {
                  if (isLightTheme) Color(0xF2FBEECB) else Color(0xCC16283D)
                } else {
                  Color(0xCC1E140A)
                },
                border = if (isNurAlFajr) {
                  BorderStroke(1.dp, if (isLightTheme) Color(0x99B4893C) else Color(0xFFF2C879))
                } else {
                  BorderStroke(1.dp, Color(0xFFFCD34D).copy(alpha = 0.85f))
                },
                modifier = Modifier
                  .semantics(mergeDescendants = true) {}
                  .testTag("hero_iqama_countdown_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = if (isNurAlFajr) {
                      if (isLightTheme) Color(0xFF16283D) else Color(0xFFF2C879)
                    } else {
                      Color(0xFFFCD34D)
                    },
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = iqamaPillText,
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = FontWeight.Bold,
                      fontFeatureSettings = "tnum",
                    ),
                    color = if (isNurAlFajr) {
                      if (isLightTheme) Color(0xFF16283D) else Color(0xFFF7F3EA)
                    } else {
                      Color(0xFFFEF3C7)
                    },
                    maxLines = 1,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(6.dp))

          val isArabicUi = uiState.settings.language == AppLanguage.AR
          TahaSoundwaveOnPill(
            enabled = isNextAlertOn,
            label = if (isArabicUi) {
              if (isNextAlertOn) "مفعّل" else "صامت"
            } else {
              if (isNextAlertOn) "On" else "Off"
            },
            onClick = onCustomizeNextPrayer,
            modifier = Modifier.testTag("hero_soundwave_pill"),
          )

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (isNurAlFajr) Color(0x33F2C879) else Color(0x33F59E0B))
                .clickable(onClick = onOpenHijriConverter)
                .padding(horizontal = 12.dp, vertical = 5.dp)
                .testTag("dashboard_hijri_date_badge"),
            ) {
              Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = strings.hijriCalendarTitle,
                tint = if (isNurAlFajr) {
                  if (isLightTheme) Color(0xFF16283D) else Color(0xFFF2C879)
                } else {
                  Color(0xFFFCD34D)
                },
                modifier = Modifier.size(13.dp),
              )
              Spacer(Modifier.width(5.dp))
              Text(
                text = schedule?.hijriDate.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = if (isNurAlFajr) {
                  if (isLightTheme) Color(0xFF16283D) else Color(0xFFF2C879)
                } else {
                  Color(0xFFFAF7F2)
                },
                maxLines = 1,
              )
            }

            Text(
              text = uiState.nextPrayer?.formattedTime?.let {
                localizePrayerTimeForDisplay(it, isArabicUi)
              } ?: "--:--",
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
              ),
              color = if (isNurAlFajr) {
                if (isLightTheme) Color(0xFF16283D) else Color(0xFFF2C879)
              } else {
                Color(0xFFFCD34D)
              },
            )
          }
        }
      }
    }
  }
}

internal fun localizePrayerTimeForDisplay(formattedTime: String, isArabic: Boolean): String {
  if (!isArabic) return formattedTime
  return formattedTime
    .replace(" AM", " ص")
    .replace(" PM", " م")
    .replace("AM", "ص")
    .replace("PM", "م")
}

@Composable
internal fun LiveCountdownText(
  countdownTextFlow: StateFlow<String>?,
  fallbackText: String,
  prefix: String,
  style: TextStyle = MaterialTheme.typography.labelMedium,
  color: Color = Color.White.copy(alpha = 0.9f),
) {
  val liveText = if (countdownTextFlow != null) {
    val collected by countdownTextFlow.collectAsStateWithLifecycle()
    collected
  } else {
    fallbackText
  }
  Text(
    text = if (prefix.isBlank()) liveText else "$prefix $liveText",
    style = style.copy(fontFeatureSettings = "tnum"),
    color = color,
  )
}

@Composable
internal fun TodayHijriCard(
  uiState: PrayerDashboardUiState,
  strings: AppStrings,
  onOpenHijriConverter: () -> Unit,
) {
  val currentGreg = uiState.currentGregorianDate ?: remember { todayGregorianDateFallback() }
  val currentHijri = uiState.currentHijriDate ?: remember(currentGreg, uiState.settings.hijriDayAdjustment) {
    HijriDateConverter.gregorianToHijri(
      currentGreg.year,
      currentGreg.month,
      currentGreg.day,
      dayAdjustment = uiState.settings.hijriDayAdjustment,
    )
  }
  val formattedHijriFull = remember(currentHijri, uiState.settings.language) {
    HijriDateConverter.formatHijriDate(
      date = currentHijri,
      language = uiState.settings.language,
      includeWeekday = true,
    )
  }
  val formattedGregFull = remember(currentGreg, uiState.settings.language) {
    HijriDateConverter.formatGregorianDate(
      date = currentGreg,
      language = uiState.settings.language,
      includeWeekday = false,
    )
  }
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dashboard_hijri_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(34.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = strings.hijriCalendarTitle,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Spacer(Modifier.width(10.dp))
          Text(
            text = strings.hijriDateLabel.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
        FilledTonalButton(
          onClick = onOpenHijriConverter,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("open_hijri_converter_button"),
        ) {
          Icon(
            imageVector = Icons.Default.SwapHoriz,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(strings.hijriConverterChip, maxLines = 1)
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = formattedHijriFull,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("dashboard_hijri_full_text"),
        )
        Text(
          text = formattedGregFull,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
internal fun PermissionsBannerCard(
  hasLocationPermission: Boolean,
  hasNotificationPermission: Boolean,
  strings: AppStrings,
  onRequestLocation: () -> Unit,
  onRequestNotification: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = strings.locationPermissionNeeded,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!hasLocationPermission) {
          FilledTonalButton(
            onClick = onRequestLocation,
            modifier = Modifier.testTag("grant_location_button"),
          ) {
            Text(strings.grantLocation)
          }
        }
        if (!hasNotificationPermission) {
          FilledTonalButton(
            onClick = onRequestNotification,
            modifier = Modifier.testTag("grant_notifications_button"),
          ) {
            Text(strings.grantNotifications)
          }
        }
      }
    }
  }
}

@Composable
internal fun ExactAlarmPermissionBannerCard(
  language: AppLanguage,
  onOpenExactAlarmSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f)),
    shape = RoundedCornerShape(18.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("exact_alarm_permission_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.Alarm,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (isAr) {
            "اسمح بالمنبهات والتذكيرات عشان الأذان يوصل في وقته"
          } else {
            "Allow alarms & reminders so Azan arrives on time"
          },
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
        FilledTonalButton(
          onClick = onOpenExactAlarmSettings,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("open_exact_alarm_settings_button"),
        ) {
          Text(
            text = if (isAr) "السماح بالمنبهات والتذكيرات" else "Allow Alarms & Reminders",
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
internal fun NotificationsDisabledBannerCard(
  language: AppLanguage,
  onOpenNotificationSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)),
    shape = RoundedCornerShape(18.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("notifications_disabled_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.NotificationsOff,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (isAr) "إشعارات التطبيق مقفولة" else "App notifications are disabled",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
          text = if (isAr) {
            "افتح إعدادات إشعارات التطبيق وفعّلها لتصلك مواعيد الأذان."
          } else {
            "Open app notification settings to enable prayer alerts."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
        )
        FilledTonalButton(
          onClick = onOpenNotificationSettings,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("open_app_notification_settings_button"),
        ) {
          Text(
            text = if (isAr) "إعدادات الإشعارات" else "Notification Settings",
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
internal fun BatteryRestrictionBannerCard(
  uiState: PrayerDashboardUiState,
  onOpenOptimizationGuide: () -> Unit,
) {
  val guideCopy = remember(uiState.settings.language) {
    OptimizationGuideCopy.screenCopy(uiState.settings.language)
  }
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dashboard_battery_restriction_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.BatteryAlert,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = guideCopy.statusRestrictedTitle,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
          text = guideCopy.statusRestrictedSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
        )
      }
      FilledTonalButton(
        onClick = onOpenOptimizationGuide,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("dashboard_open_optimization_guide_button"),
      ) {
        Text(guideCopy.chipLabel, maxLines = 1)
      }
    }
  }
}

@Composable
internal fun MosqueQuietModeQuickCard(
  isActive: Boolean,
  remainingMinutes: Int,
  language: AppLanguage,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  Card(
    onClick = onToggle,
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .testTag("dashboard_mosque_quiet_mode_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isActive) {
        MaterialTheme.colorScheme.secondaryContainer
      } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
      },
    ),
    border = BorderStroke(
      width = 1.dp,
      color = if (isActive) {
        MaterialTheme.colorScheme.secondary
      } else {
        MaterialTheme.colorScheme.outlineVariant
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = if (isActive) {
          MaterialTheme.colorScheme.secondary
        } else {
          MaterialTheme.colorScheme.primaryContainer
        },
        modifier = Modifier.size(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isActive) Icons.Default.NotificationsOff else Icons.Default.Mosque,
            contentDescription = if (isAr) "وضع المسجد الصامت" else "Mosque Quiet Mode",
            tint = if (isActive) {
              MaterialTheme.colorScheme.onSecondary
            } else {
              MaterialTheme.colorScheme.onPrimaryContainer
            },
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = if (isActive) {
            if (isAr) "وضع المسجد الصامت مفعّل • متبقي $remainingMinutes دقيقة"
            else "Mosque Quiet Mode Active • ${remainingMinutes}m remaining"
          } else {
            if (isAr) "وضع المسجد الصامت (30 دقيقة)"
            else "Mosque Quiet Mode (30m)"
          },
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = if (isActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (isActive) {
            if (isAr) "سيعود وضع الرنين تلقائياً بعد انتهاء المدة — اضغط للإنهاء الآن"
            else "Auto-restores after countdown — tap to restore sound now"
          } else {
            if (isAr) "تفعيل فوري للصامت/الاهتزاز 30 دقيقة ثم عودة تلقائية"
            else "1-tap silent/vibrate for 30 min then automatic restore"
          },
          style = MaterialTheme.typography.bodySmall,
          color = if (isActive) {
            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        )
      }
      Surface(
        shape = RoundedCornerShape(50),
        color = if (isActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
      ) {
        Text(
          text = if (isActive) {
            if (isAr) "إنهاء" else "Stop"
          } else {
            if (isAr) "تفعيل" else "Start"
          },
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = if (isActive) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
  }
}
