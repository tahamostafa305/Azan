@file:Suppress("MatchingDeclarationName")

package com.taha.azanquran.ui.screens.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.worship.PrayerStreakSummary
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.notifications.PrayerTrackerReminderHelper
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignScreenHeader
import com.taha.azanquran.ui.components.RedesignSkyBackdrop
import com.taha.azanquran.ui.components.RedesignStatusBar
import com.taha.azanquran.ui.components.RedesignToggleSwitch
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.components.WorshipAnalyticsCalculator
import com.taha.azanquran.ui.components.WorshipAnalyticsCard
import com.taha.azanquran.ui.share.PrayerStreakShareHelper
import com.taha.azanquran.ui.theme.LocalRedesignPalette
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignModalTheme
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val TRACKED_FARD = listOf(
  PrayerName.FAJR,
  PrayerName.DHUHR,
  PrayerName.ASR,
  PrayerName.MAGHRIB,
  PrayerName.ISHA,
)

/**
 * Native Redesign Prayer Tracker screen (`Routes.PROFILE` when `useNewUi == true`).
 * Opened by the evening prayer-tracker notification and from the Tools hub.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
fun RedesignPrayerTrackerScreen(
  cityName: String,
  hijriDateText: String,
  currentPrayer: PrayerName?,
  todayDateKey: String,
  displayName: String,
  logs: List<WorshipLog>,
  streakSummary: PrayerStreakSummary,
  eveningReminderEnabled: Boolean,
  eveningReminderMinutes: Int,
  exemptionPauseEnabled: Boolean,
  qadaRemainingCount: Int,
  language: AppLanguage,
  use24Hour: Boolean,
  onTogglePrayer: (PrayerName) -> Unit,
  onToggleExemptionPause: (Boolean) -> Unit,
  onOpenQadaTracker: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAboutAndPrivacy: () -> Unit,
  onOpenLocation: () -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onStatusMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isAr = language.isRtl
  val layoutDir = if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
  val settingsRepo = remember(context) { SettingsRepository(context.applicationContext) }
  val liveSettings by settingsRepo.settingsFlow.collectAsState(initial = UserAppSettings())

  var showReminderTimePicker by remember { mutableStateOf(false) }

  val todayLog = remember(logs, todayDateKey) { logs.firstOrNull { it.dateKey == todayDateKey } }
  val completedSet = remember(todayLog) {
    buildSet {
      if (todayLog?.fajrDone == true) add(PrayerName.FAJR)
      if (todayLog?.dhuhrDone == true) add(PrayerName.DHUHR)
      if (todayLog?.asrDone == true) add(PrayerName.ASR)
      if (todayLog?.maghribDone == true) add(PrayerName.MAGHRIB)
      if (todayLog?.ishaDone == true) add(PrayerName.ISHA)
    }
  }
  val effectiveReminderEnabled = liveSettings.prayerTrackerReminderEnabled
  val effectiveReminderMinutes = liveSettings.prayerTrackerReminderMinutes.takeIf { it > 0 } ?: eveningReminderMinutes
  val reminderTimeText = remember(effectiveReminderMinutes, isAr, use24Hour) {
    val h = (effectiveReminderMinutes / 60).coerceIn(0, 23)
    val m = (effectiveReminderMinutes % 60).coerceIn(0, 59)
    if (use24Hour) {
      String.format(java.util.Locale.US, "%02d:%02d", h, m)
    } else {
      formatLocalizedTime(h, m, use24Hour = false, isAr = isAr)
    }
  }

  if (showReminderTimePicker) {
    val pickerState = rememberTimePickerState(
      initialHour = (effectiveReminderMinutes / 60).coerceIn(0, 23),
      initialMinute = (effectiveReminderMinutes % 60).coerceIn(0, 59),
      is24Hour = use24Hour,
    )
    RedesignModalTheme(enabled = true) {
      AlertDialog(
        onDismissRequest = { showReminderTimePicker = false },
        title = {
          Text(if (isAr) "وقت تذكير متابعة الصلوات" else "Prayer Tracker Reminder Time")
        },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
          TextButton(
            onClick = {
              val mins = pickerState.hour * 60 + pickerState.minute
              showReminderTimePicker = false
              scope.launch(Dispatchers.IO) {
                settingsRepo.setPrayerTrackerReminder(effectiveReminderEnabled, mins)
                val updated = settingsRepo.settingsFlow.first()
                PrayerTrackerReminderHelper.scheduleEveningReminder(context, updated)
                withContext(Dispatchers.Main) {
                  onStatusMessage(
                    if (isAr) "تم تحديث وقت التذكير المسائي" else "Evening reminder time updated",
                  )
                }
              }
            },
          ) {
            Text(if (isAr) "حفظ" else "Save")
          }
        },
        dismissButton = {
          TextButton(onClick = { showReminderTimePicker = false }) {
            Text(if (isAr) "إلغاء" else "Cancel")
          }
        },
      )
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(palette.backgroundBrush)
        .testTag("redesign_prayer_tracker_screen"),
    ) {
      RedesignSkyBackdrop(
        period = SkyPeriod.fromCurrentPrayer(currentPrayer),
        isCompact = true,
        modifier = Modifier.align(Alignment.TopCenter),
      )

      Column(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = RedesignDimens.screenPadHorizontal)
            .padding(top = RedesignDimens.screenPadTop),
        ) {
          RedesignStatusBar(
            cityName = cityName,
            hijriDateText = hijriDateText,
            onLocationClick = onOpenLocation,
          )
          Spacer(Modifier.height(RedesignDimens.headerTopGap))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val localizedDisplayName = if (isAr && displayName.equals("Taha Azan", ignoreCase = true)) {
              strings.appName
            } else {
              displayName
            }
            RedesignScreenHeader(
              title = if (isAr) "تتبع الصلاة" else "Prayer Tracker",
              subtitle = if (isAr) "سجل التزامك اليومي • $localizedDisplayName" else "Daily prayer log • $localizedDisplayName",
              modifier = Modifier.weight(1f),
            )
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(palette.surfaceIcon)
                .border(RedesignDimens.hairline, palette.borderChip, CircleShape)
                .clickable(onClick = onOpenSettings),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = strings.settingsTitle,
                tint = palette.goldDeco,
                modifier = Modifier.size(16.dp),
              )
            }
          }

          Spacer(Modifier.height(RedesignDimens.sp13))

          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RedesignDimens.sp10),
            contentPadding = PaddingValues(bottom = 32.dp),
          ) {
            // Streak summary card
            item(key = "streak_card") {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RedesignShapes.card)
                  .background(palette.surfaceCard)
                  .border(RedesignDimens.hairline, palette.resumeCardBorder, RedesignShapes.card)
                  .padding(RedesignDimens.sp13),
                verticalArrangement = Arrangement.spacedBy(RedesignDimens.sp10),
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
                      imageVector = Icons.Outlined.LocalFireDepartment,
                      contentDescription = null,
                      tint = palette.goldBright,
                      modifier = Modifier.size(18.dp),
                    )
                    Column {
                      Text(
                        text = if (isAr) "سلسلة الصلوات الخمس" else "5-Prayer Streak",
                        style = RedesignType.rowTitle.copy(color = palette.textPrimary),
                      )
                      Text(
                        text = if (isAr) {
                          "اليوم: ${completedSet.size} / 5 صلوات"
                        } else {
                          "Today: ${completedSet.size} / 5 prayers"
                        },
                        style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
                      )
                    }
                  }
                  Row(
                    modifier = Modifier
                      .clip(RedesignShapes.pill)
                      .background(palette.surahBadgeBg)
                      .border(RedesignDimens.hairline, palette.resumeCardBorder, RedesignShapes.pill)
                      .clickable {
                        val ok = PrayerStreakShareHelper.shareStreakCard(
                          context = context,
                          summary = streakSummary,
                          language = language,
                          displayName = displayName,
                        )
                        if (!ok) {
                          onStatusMessage(
                            if (isAr) "تعذر مشاركة بطاقة السلسلة" else "Unable to share streak card",
                          )
                        }
                      }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Share,
                      contentDescription = null,
                      tint = palette.goldBright,
                      modifier = Modifier.size(13.dp),
                    )
                    Text(
                      text = if (isAr) "مشاركة" else "Share",
                      style = RedesignType.chip.copy(color = palette.goldBright),
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
                ) {
                  StreakStatTile(
                    value = streakSummary.currentStreakDays.toString(),
                    label = if (isAr) "السلسلة الحالية (أيام)" else "Current Streak",
                    modifier = Modifier.weight(1f),
                  )
                  StreakStatTile(
                    value = streakSummary.bestStreakDays.toString(),
                    label = if (isAr) "أفضل سلسلة (أيام)" else "Best Streak",
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }

            // Today's 5 prayers interactive log
            item(key = "today_prayers") {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RedesignShapes.card)
                  .background(palette.surfaceCard)
                  .border(RedesignDimens.hairline, palette.borderHairline, RedesignShapes.card)
                  .padding(horizontal = RedesignDimens.sp13, vertical = RedesignDimens.sp10),
              ) {
                Text(
                  text = if (isAr) "صلوات اليوم" else "Today's Prayers",
                  style = RedesignType.settingsGroup.copy(color = palette.goldDim),
                  modifier = Modifier.padding(bottom = RedesignDimens.sp7),
                )
                TRACKED_FARD.forEachIndexed { idx, prayer ->
                  val done = prayer in completedSet
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RedesignShapes.card)
                      .clickable { onTogglePrayer(prayer) }
                      .padding(vertical = 9.dp)
                      .testTag("tracker_prayer_${prayer.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = strings.prayerLabel(prayer),
                      style = RedesignType.rowTitle.copy(
                        color = if (done) palette.goldBright else palette.textBody,
                        fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
                      ),
                    )
                    Box(
                      modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (done) palette.goldBase else palette.surfaceIcon)
                        .border(
                          width = RedesignDimens.hairline,
                          color = if (done) palette.goldBright else palette.borderChip,
                          shape = CircleShape,
                        ),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (done) {
                        Icon(
                          imageVector = Icons.Outlined.Check,
                          contentDescription = null,
                          tint = if (palette.isDark) palette.bgDeep else androidx.compose.ui.graphics.Color.White,
                          modifier = Modifier.size(14.dp),
                        )
                      }
                    }
                  }
                  if (idx < TRACKED_FARD.lastIndex) {
                    HorizontalDivider(thickness = RedesignDimens.hairline, color = palette.borderHairline)
                  }
                }
              }
            }

            // Evening reminder card
            item(key = "evening_reminder") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RedesignShapes.card)
                  .background(palette.surfaceCard)
                  .border(RedesignDimens.hairline, palette.borderHairline, RedesignShapes.card)
                  .padding(RedesignDimens.sp13),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
              ) {
                Icon(
                  imageVector = Icons.Outlined.NotificationsActive,
                  contentDescription = null,
                  tint = palette.goldDeco,
                  modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isAr) "تذكير مسائي للصلوات" else "Evening Prayer Reminder",
                    style = RedesignType.rowTitle.copy(color = palette.textPrimary),
                  )
                  Text(
                    text = if (isAr) {
                      "ينبهك عند وجود صلوات غير مسجلة"
                    } else {
                      "Notifies when today's prayers are unlogged"
                    },
                    style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
                  )
                }
                Row(
                  modifier = Modifier
                    .clip(RedesignShapes.pill)
                    .background(palette.surfaceIcon)
                    .border(RedesignDimens.hairline, palette.borderChip, RedesignShapes.pill)
                    .clickable { showReminderTimePicker = true }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = palette.goldSoft,
                    modifier = Modifier.size(12.dp),
                  )
                  Text(
                    text = reminderTimeText,
                    style = RedesignType.chip.copy(color = palette.textBody, fontSize = 10.sp),
                  )
                }
                RedesignToggleSwitch(
                  checked = effectiveReminderEnabled,
                  onCheckedChange = { next ->
                    scope.launch(Dispatchers.IO) {
                      settingsRepo.setPrayerTrackerReminder(next, effectiveReminderMinutes)
                      val updated = settingsRepo.settingsFlow.first()
                      PrayerTrackerReminderHelper.scheduleEveningReminder(context, updated)
                    }
                  },
                )
              }
            }

            // Analytics chart (7d / 30d) wrapped in dynamic RedesignModalTheme
            item(key = "analytics") {
              RedesignModalTheme(enabled = true) {
                WorshipAnalyticsCard(
                  logs = logs,
                  language = language,
                )
              }
            }

            // Exemption freeze toggle
            item(key = "exemption_pause") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RedesignShapes.card)
                  .background(palette.surfaceCard)
                  .border(RedesignDimens.hairline, palette.borderHairline, RedesignShapes.card)
                  .padding(RedesignDimens.sp13),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
              ) {
                Icon(
                  imageVector = Icons.Outlined.PauseCircle,
                  contentDescription = null,
                  tint = palette.goldDeco,
                  modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isAr) "إيقاف مؤقت للعذر الشرعي" else "Exemption / Streak Freeze",
                    style = RedesignType.rowTitle.copy(color = palette.textPrimary),
                  )
                  Text(
                    text = if (isAr) {
                      "يجمّد السلسلة ويوقف تذكيرات التسجيل"
                    } else {
                      "Freezes your streak and pauses tracker alerts"
                    },
                    style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
                  )
                }
                RedesignToggleSwitch(
                  checked = exemptionPauseEnabled,
                  onCheckedChange = onToggleExemptionPause,
                )
              }
            }

            // Qada & About quick rows
            item(key = "quick_actions") {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RedesignShapes.card)
                  .background(palette.surfaceCard)
                  .border(RedesignDimens.hairline, palette.borderHairline, RedesignShapes.card)
                  .padding(horizontal = RedesignDimens.sp13),
              ) {
                TrackerLinkRow(
                  icon = Icons.Outlined.VolunteerActivism,
                  title = if (isAr) "متابعة القضاء" else "Qada Tracker",
                  trailing = if (qadaRemainingCount > 0) qadaRemainingCount.toString() else null,
                  onClick = onOpenQadaTracker,
                )
                HorizontalDivider(thickness = RedesignDimens.hairline, color = palette.borderHairline)
                TrackerLinkRow(
                  icon = Icons.Outlined.Info,
                  title = if (isAr) "حول التطبيق والخصوصية" else "About & Privacy",
                  trailing = null,
                  onClick = onOpenAboutAndPrivacy,
                )
              }
            }
          }
        }

        RedesignBottomBar(
          activeTab = RedesignDockTab.TOOLS,
          onSelectTab = onSelectDockTab,
        )
      }
    }
  }
}

@Composable
private fun StreakStatTile(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Column(
    modifier = modifier
      .clip(RedesignShapes.card)
      .background(palette.surfaceIcon)
      .border(RedesignDimens.hairline, palette.borderHairline, RedesignShapes.card)
      .padding(vertical = 12.dp, horizontal = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = value,
      style = RedesignType.dhikrCounter.copy(fontSize = 26.sp, color = palette.goldBright),
      maxLines = 1,
    )
    Text(
      text = label,
      style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun TrackerLinkRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  trailing: String?,
  onClick: () -> Unit,
) {
  val palette = LocalRedesignPalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = palette.goldDeco,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = title,
      style = RedesignType.rowTitle.copy(color = palette.textBody),
      modifier = Modifier.weight(1f),
    )
    if (!trailing.isNullOrBlank()) {
      Text(
        text = trailing,
        style = RedesignType.chip.copy(color = palette.goldBright),
      )
    }
  }
}
