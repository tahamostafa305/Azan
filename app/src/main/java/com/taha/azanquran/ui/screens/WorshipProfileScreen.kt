package com.taha.azanquran.ui.screens

import android.app.TimePickerDialog
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.data.local.UserProfile
import com.taha.azanquran.data.local.UserProfileEntity
import com.taha.azanquran.data.local.WorshipLog
import com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
import com.taha.azanquran.domain.model.AchievementBadge
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.worship.ExemptionQadaHelper
import com.taha.azanquran.domain.worship.PrayerLogStatus
import com.taha.azanquran.domain.worship.PrayerLogStatusStore
import com.taha.azanquran.domain.worship.PrayerStreakCalculator
import com.taha.azanquran.domain.worship.PrayerStreakSummary
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.notifications.PrayerTrackerReminderHelper
import com.taha.azanquran.ui.components.AsmaUlHusnaBottomSheet
import com.taha.azanquran.ui.components.CloudSyncSection
import com.taha.azanquran.ui.components.DailyDhikrSection
import com.taha.azanquran.ui.components.GreetingCardStudioBottomSheet
import com.taha.azanquran.ui.components.WorshipAnalyticsCalculator
import com.taha.azanquran.ui.components.WorshipAnalyticsCard
import com.taha.azanquran.ui.components.ZakatCalculatorBottomSheet
import com.taha.azanquran.ui.share.PrayerStreakShareHelper
import com.taha.azanquran.ui.share.WorshipReportShareHelper
import com.taha.azanquran.ui.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorshipProfileScreen(
  profileState: UiState<UserProfile?>,
  logsState: UiState<List<WorshipLog>>,
  badges: List<AchievementBadge>,
  todayDateKey: String,
  tasbihSessionCount: Int,
  dailyDhikrItems: List<DailyDhikrEntity> = emptyList(),
  dailyDhikrTotal: Int = 0,
  onUpdateDisplayName: (String) -> Unit,
  onTogglePrayer: (PrayerName) -> Unit,
  onIncrementTasbih: (Int) -> Unit,
  onResetTasbihSession: () -> Unit,
  onIncrementDailyDhikr: (DailyDhikrEntity, Int) -> Unit = { _, _ -> },
  onResetDailyDhikr: (DailyDhikrEntity) -> Unit = {},
  onOpenDhikrScreen: (() -> Unit)? = null,
  onAdjustQuran: (Long) -> Unit,
  onAdjustSunnah: (Long) -> Unit,
  language: AppLanguage = AppLanguage.EN,
  exemptionPauseEnabled: Boolean = false,
  onToggleExemptionPause: (Boolean) -> Unit = {},
  qadaRemainingCount: Int = 0,
  onOpenQadaTracker: () -> Unit = {},
  onOpenAsmaUlHusna: () -> Unit = {},
  onOpenGreetingCards: () -> Unit = {},
  onOpenAboutAndPrivacy: () -> Unit = {},
  onOpenQuranRadio: () -> Unit = {},
  onOpenHadithLibrary: () -> Unit = {},
  onOpenPersonalDuas: () -> Unit = {},
  onOpenWuduPrayerGuide: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onStatusMessage: (String) -> Unit = {},
  onRecordQuranAyahsRead: (Long) -> Unit = {},
  prayerStreakSummary: PrayerStreakSummary? = null,
  eveningReminderEnabled: Boolean? = null,
  eveningReminderMinutes: Int? = null,
  onAddQadaFastDay: () -> Unit = {},
) {
  val context = LocalContext.current
  val settingsRepo = remember(context) { SettingsRepository(context.applicationContext) }
  val storedSettings by settingsRepo.settingsFlow.collectAsState(initial = UserAppSettings())
  val strings = LocalAppStrings.current
  val plusCopy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR

  val profile = (profileState as? UiState.Success)?.data
  val logs = remember(logsState) { (logsState as? UiState.Success)?.data.orEmpty() }
  val todayLog = remember(logs, todayDateKey) {
    logs.firstOrNull { it.dateKey == todayDateKey } ?: WorshipLog(dateKey = todayDateKey)
  }
  LaunchedEffect(todayDateKey, exemptionPauseEnabled, storedSettings.hijriDayAdjustment) {
    if (exemptionPauseEnabled) {
      val hijriMonth = ExemptionQadaHelper.resolveHijriMonthFromDateKey(
        dateKey = todayDateKey,
        dayAdjustment = storedSettings.hijriDayAdjustment,
      )
      ExemptionQadaHelper.syncRamadanQadaForDate(
        context = context,
        dateKey = todayDateKey,
        hijriMonth = hijriMonth,
        isExemptionActive = true,
      )
    }
  }
  val resolvedStreakSummary = prayerStreakSummary ?: remember(logs, todayDateKey, storedSettings.excusedDateKeys) {
    PrayerStreakCalculator.compute(
      logs = logs,
      todayDateKey = todayDateKey,
      excusedDateKeys = storedSettings.excusedDateKeys,
    )
  }
  val reminderEnabled = eveningReminderEnabled ?: storedSettings.prayerTrackerReminderEnabled
  val reminderMinutes = eveningReminderMinutes ?: storedSettings.prayerTrackerReminderMinutes
  val displayName = profile?.displayName ?: UserProfileEntity.DEFAULT_PROFILE_NAME

  var showEditNameDialog by remember { mutableStateOf(false) }
  var showZakatCalculator by remember { mutableStateOf(false) }
  var showLocalAsma by remember { mutableStateOf(false) }
  var showLocalGreetingCards by remember { mutableStateOf(false) }
  var editedName by remember(displayName) { mutableStateOf(displayName) }

  val profileListState = rememberLazyListState()
  val scrollScope = rememberCoroutineScope()
  val showScrollToTop by remember(profileListState) {
    derivedStateOf { profileListState.firstVisibleItemIndex > 2 }
  }

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      state = profileListState,
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Profile Header
      item(key = "profile_header", contentType = "header") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  editedName = displayName
                  showEditNameDialog = true
                },
                modifier = Modifier.testTag("edit_profile_name_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Edit,
                  contentDescription = strings.editName,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("profile_settings_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Settings,
                  contentDescription = strings.settingsTitle,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }

      // Prominent Current & Best Prayer Streak Card + Share + Evening Reminder
      item(key = "prayer_streak_card", contentType = "prayer_streak") {
        val formattedReminderTime = remember(reminderMinutes, isAr) {
          PeriodicReminderScheduleWindow.formatMinutesOfDay(reminderMinutes, isAr)
        }
        val saveAndScheduleReminder: (Boolean, Int) -> Unit = { nextEnabled, nextMinutes ->
          val clampedMinutes = nextMinutes.coerceIn(0, 1439)
          scrollScope.launch {
            withContext(Dispatchers.IO) {
              settingsRepo.setPrayerTrackerReminder(nextEnabled, clampedMinutes)
              val latest = runCatching { settingsRepo.settingsFlow.first() }
                .getOrDefault(storedSettings)
                .copy(
                  prayerTrackerReminderEnabled = nextEnabled,
                  prayerTrackerReminderMinutes = clampedMinutes,
                )
              PrayerTrackerReminderHelper.scheduleEveningReminder(
                context = context.applicationContext,
                settings = latest,
              )
            }
          }
        }

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_streak_card"),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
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
                  imageVector = Icons.Default.LocalFireDepartment,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                  Text(
                    text = if (isAr) "سلسلة الصلوات الخمس" else "5-Prayer Streak",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = if (isAr) {
                      "اليوم: ${resolvedStreakSummary.todayCompletedCount} / ${resolvedStreakSummary.todayTotalCount} صلوات"
                    } else {
                      "Today: ${resolvedStreakSummary.todayCompletedCount} / ${resolvedStreakSummary.todayTotalCount} prayers"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              FilledTonalButton(
                onClick = {
                  val ok = PrayerStreakShareHelper.shareStreakCard(
                    context = context,
                    summary = resolvedStreakSummary,
                    language = language,
                    displayName = displayName,
                  )
                  if (!ok) {
                    onStatusMessage(
                      if (isAr) "تعذّرت مشاركة بطاقة السلسلة" else "Could not share streak card"
                    )
                  }
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("share_streak_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Share,
                  contentDescription = if (isAr) "مشاركة السلسلة" else "Share streak",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (isAr) "مشاركة" else "Share",
                  maxLines = 1,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.weight(1f),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = "${resolvedStreakSummary.currentStreakDays}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = if (isAr) "السلسلة الحالية (أيام)" else "Current Streak (days)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.weight(1f),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = "${resolvedStreakSummary.bestStreakDays}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Text(
                    text = if (isAr) "أفضل سلسلة (أيام)" else "Best Streak (days)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                  )
                }
              }
            }

            if (exemptionPauseEnabled) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("exemption_streak_frozen_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.PauseCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = if (isAr) {
                      "السلسلة مجمّدة بأمان أثناء العذر • لا يتم احتساب تقصير"
                    } else {
                      "Streak safely frozen during excused days"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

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
                  imageVector = Icons.Default.NotificationsActive,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Column {
                  Text(
                    text = if (isAr) "تذكير مسائي للصلوات" else "Evening Prayer Reminder",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  )
                  Text(
                    text = if (isAr) {
                      "ينبّهك عند وجود صلوات غير مسجّلة"
                    } else {
                      "Reminds you if any prayers are unlogged"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    val initHour = (reminderMinutes / 60).coerceIn(0, 23)
                    val initMinute = (reminderMinutes % 60).coerceIn(0, 59)
                    runCatching {
                      TimePickerDialog(
                        context,
                        { _, selectedHour, selectedMinute ->
                          val newMinutes = selectedHour * 60 + selectedMinute
                          saveAndScheduleReminder(reminderEnabled, newMinutes)
                        },
                        initHour,
                        initMinute,
                        true,
                      ).show()
                    }
                  },
                  enabled = reminderEnabled,
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("evening_tracker_reminder_time_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = formattedReminderTime,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                  )
                }
                Switch(
                  checked = reminderEnabled,
                  onCheckedChange = { enabled ->
                    saveAndScheduleReminder(enabled, reminderMinutes)
                  },
                  modifier = Modifier.testTag("evening_tracker_reminder_switch"),
                )
              }
            }
          }
        }
      }

      // Weekly & Monthly Worship Analytics Chart
      item(key = "worship_analytics", contentType = "analytics") {
        WorshipAnalyticsCard(
          logs = logs,
          language = language,
        )
      }

      item(key = "worship_share_report", contentType = "share_report") {
        FilledTonalButton(
          onClick = {
            val analytics = WorshipAnalyticsCalculator.compute(
              logs = logs,
              periodDays = 7,
              isArabic = isAr,
            )
            var onTimeCount = 0
            var jamaahCount = 0
            var qadaCount = 0
            analytics.dailyBars.forEach { bar ->
              PrayerLogStatusStore.statusesForDate(context, bar.dateKey).values.forEach { status ->
                when (status) {
                  PrayerLogStatus.ON_TIME -> onTimeCount++
                  PrayerLogStatus.JAMA_AH -> jamaahCount++
                  PrayerLogStatus.LATE_QADA -> qadaCount++
                }
              }
            }
            val ok = WorshipReportShareHelper.shareWorshipReportCard(
              context = context,
              periodLabel = if (isAr) "آخر 7 أيام" else "Last 7 Days",
              prayersLogged = analytics.totalFardPrayers,
              currentStreak = resolvedStreakSummary.currentStreakDays,
              onTimeCount = onTimeCount,
              jamaahCount = jamaahCount,
              qadaCount = qadaCount,
              dhikrTotal = analytics.totalDhikr.coerceAtLeast(dailyDhikrTotal),
              quranPages = analytics.totalQuranPages,
              isArabic = isAr,
              displayName = displayName,
            )
            if (!ok) {
              onStatusMessage(
                if (isAr) "تعذّرت مشاركة تقرير العبادة" else "Could not share worship report"
              )
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("worship_share_report_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isAr) "مشاركة التقرير" else "Share Report",
            maxLines = 1,
          )
        }
      }

      // Stats Cards Row
      item(key = "stats_row", contentType = "stats") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatSummaryCard(
            label = strings.streakDaysLabel,
            value = "${resolvedStreakSummary.currentStreakDays}",
            icon = Icons.Default.LocalFireDepartment,
            modifier = Modifier.weight(1f),
          )
          StatSummaryCard(
            label = strings.totalPrayersLabel,
            value = "${profile?.totalPrayersLogged ?: 0}",
            icon = Icons.Default.CheckCircle,
            modifier = Modifier.weight(1f),
          )
          StatSummaryCard(
            label = strings.tasbihCounter,
            value = "${profile?.totalDhikrCount ?: 0}",
            icon = Icons.Default.EmojiEvents,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Quran Reading Streak & Badges Progress Card
      item(key = "quran_reading_streak_card", contentType = "reading_streak") {
        val readingStreak = profile?.readingStreak ?: 0
        val totalAyahs = profile?.totalAyahsRead ?: 0L
        val quranLoverProgress = (totalAyahs.toFloat() / 1000f).coerceIn(0f, 1f)
        val hasQuranLover = profile?.unlockedBadges?.contains("quran_lover") == true || totalAyahs > 1000L
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_reading_streak_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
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
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isAr) "سلسلة قراءة القرآن والإنجازات" else "Qur'an Reading Streak & Milestones",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = if (isAr) {
                    "$readingStreak يوم متتالي • $totalAyahs آية مقروءة"
                  } else {
                    "$readingStreak day streak • $totalAyahs Ayahs read"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = if (hasQuranLover) {
                  MaterialTheme.colorScheme.secondaryContainer
                } else {
                  MaterialTheme.colorScheme.primaryContainer
                },
              ) {
                Text(
                  text = if (hasQuranLover) {
                    if (isAr) "محبّ القرآن ✓" else "Qur'an Lover ✓"
                  } else {
                    "${totalAyahs.coerceAtMost(1000L)}/1000"
                  },
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (hasQuranLover) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  },
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
            androidx.compose.material3.LinearProgressIndicator(
              progress = { quranLoverProgress },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  onRecordQuranAyahsRead(15L)
                  onStatusMessage(
                    if (isAr) "تم تسجيل قراءة 15 آية وتحديث السلسلة" else "Logged 15 Ayahs & updated reading streak"
                  )
                },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("profile_log_15_ayahs_button"),
              ) {
                Text(if (isAr) "+15 آية (صفحة)" else "+15 Ayahs (Page)", maxLines = 1)
              }
              FilledTonalButton(
                onClick = {
                  onRecordQuranAyahsRead(50L)
                  onStatusMessage(
                    if (isAr) "تم تسجيل قراءة 50 آية وتحديث الأوسمة" else "Logged 50 Ayahs & checked badges"
                  )
                },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("profile_log_50_ayahs_button"),
              ) {
                Text(if (isAr) "+50 آية (وِرد)" else "+50 Ayahs (Wird)", maxLines = 1)
              }
            }
          }
        }
      }

      // Today's Five Prayers Checklist
      item(key = "today_prayers_checklist", contentType = "checklist") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.todayWorship, style = MaterialTheme.typography.titleMedium)
              Text(
                text = "${todayLog.completedFardCount()} / 5",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { todayLog.completedFardCount() / 5f },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            )
            Spacer(Modifier.height(12.dp))
            val prayerCheckItems = listOf(
              PrayerName.FAJR to todayLog.fajrDone,
              PrayerName.DHUHR to todayLog.dhuhrDone,
              PrayerName.ASR to todayLog.asrDone,
              PrayerName.MAGHRIB to todayLog.maghribDone,
              PrayerName.ISHA to todayLog.ishaDone,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              prayerCheckItems.forEach { (prayer, done) ->
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier
                    .clickable { onTogglePrayer(prayer) }
                    .testTag("worship_check_${prayer.key.lowercase()}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                      contentDescription = null,
                      tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = strings.prayerLabel(prayer),
                      style = MaterialTheme.typography.labelLarge,
                      color = if (done) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
            val selectedDateKey = todayDateKey
            var statusRefreshTick by remember { mutableStateOf(0) }
            val prayerStatuses = remember(context, selectedDateKey, todayLog, statusRefreshTick) {
              PrayerLogStatusStore.statusesForDate(context, selectedDateKey)
            }
            if (prayerStatuses.isNotEmpty()) {
              Spacer(Modifier.height(10.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("prayer_status_chips_row"),
              ) {
                prayerStatuses.forEach { (prayer, status) ->
                  val statusText = when (status) {
                    PrayerLogStatus.ON_TIME -> if (isAr) "في وقتها" else status.labelEn
                    PrayerLogStatus.JAMA_AH -> if (isAr) "جماعة" else status.labelEn
                    PrayerLogStatus.LATE_QADA -> if (isAr) "قضاء" else status.labelEn
                  }
                  val chipColor = when (status) {
                    PrayerLogStatus.ON_TIME -> MaterialTheme.colorScheme.primaryContainer
                    PrayerLogStatus.JAMA_AH -> MaterialTheme.colorScheme.secondaryContainer
                    PrayerLogStatus.LATE_QADA -> MaterialTheme.colorScheme.tertiaryContainer
                  }
                  val contentColor = when (status) {
                    PrayerLogStatus.ON_TIME -> MaterialTheme.colorScheme.onPrimaryContainer
                    PrayerLogStatus.JAMA_AH -> MaterialTheme.colorScheme.onSecondaryContainer
                    PrayerLogStatus.LATE_QADA -> MaterialTheme.colorScheme.onTertiaryContainer
                  }
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = chipColor,
                    modifier = Modifier
                      .clickable {
                        val nextStatus = when (status) {
                          PrayerLogStatus.ON_TIME -> PrayerLogStatus.JAMA_AH
                          PrayerLogStatus.JAMA_AH -> PrayerLogStatus.LATE_QADA
                          PrayerLogStatus.LATE_QADA -> PrayerLogStatus.ON_TIME
                        }
                        PrayerLogStatusStore.setStatus(context, selectedDateKey, prayer, nextStatus)
                        statusRefreshTick++
                      }
                      .testTag("prayer_status_chip_${prayer.key.lowercase()}"),
                  ) {
                    Text(
                      text = "${strings.prayerLabel(prayer)} • $statusText",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = contentColor,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Interactive Digital Tasbih + Quran & Sunnah Steppers
      item(key = "tasbih_and_steppers", contentType = "tasbih") {
        var tasbihPressed by remember { mutableStateOf(false) }
        val tasbihScale by animateFloatAsState(
          targetValue = if (tasbihPressed) 0.93f else 1f,
          animationSpec = spring(),
          finishedListener = { tasbihPressed = false },
          label = "tasbihScale",
        )
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.tasbihCounter, style = MaterialTheme.typography.titleMedium)
              TextButton(onClick = onResetTasbihSession) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.resetCount)
              }
            }
            Spacer(Modifier.height(8.dp))
            Box(
              modifier = Modifier
                .size(124.dp)
                .scale(tasbihScale)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable {
                  tasbihPressed = true
                  onIncrementTasbih(1)
                }
                .testTag("tasbih_tap_button"),
              contentAlignment = Alignment.Center,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "$tasbihSessionCount",
                  style = MaterialTheme.typography.displaySmall,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Text(
                  text = "/ 33",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                )
              }
            }
            Spacer(Modifier.height(8.dp))
            Text(
              text = strings.tapToCount,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              StepperBox(
                label = strings.quranPagesToday,
                value = todayLog.quranPages,
                onDec = { onAdjustQuran(-1L) },
                onInc = { onAdjustQuran(1L) },
                modifier = Modifier.weight(1f),
              )
              StepperBox(
                label = strings.sunnahPrayers,
                value = todayLog.sunnahCount,
                onDec = { onAdjustSunnah(-2L) },
                onInc = { onAdjustSunnah(2L) },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      item(key = "zakat_card", contentType = "action_card") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(42.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Calculate,
                    contentDescription = plusCopy.zakatTitle,
                    tint = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
              Column {
                Text(
                  text = plusCopy.zakatTitle,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                  text = plusCopy.zakatSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { showZakatCalculator = true },
              modifier = Modifier
                .height(48.dp)
                .testTag("open_zakat_calculator_button"),
            ) {
              Text(plusCopy.zakatChipLabel)
            }
          }
        }
      }

      item(key = "exemption_and_tools_card", contentType = "tools_card") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.PauseCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                  Text(
                    text = if (isAr) "إيقاف مؤقت للعذر الشرعي" else "Prayer Exemption Pause",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  )
                  Text(
                    text = if (isAr) {
                      "يحفظ سلسلة الأيام أثناء العذر دون احتساب تقصير"
                    } else {
                      "Pauses missed-prayer streak during excused days"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = exemptionPauseEnabled,
                onCheckedChange = onToggleExemptionPause,
                modifier = Modifier.testTag("exemption_pause_switch"),
              )
            }

            var muteAzanDuringExemption by remember(context) {
              mutableStateOf(ExemptionQadaHelper.isMuteAzanDuringExemptionEnabled(context))
            }
            val autoRamadanQadaDays = remember(storedSettings.excusedDateKeys, storedSettings.hijriDayAdjustment) {
              ExemptionQadaHelper.computeAutoRamadanQadaDays(storedSettings.excusedDateKeys) { dateKey ->
                ExemptionQadaHelper.resolveHijriMonthFromDateKey(
                  dateKey = dateKey,
                  dayAdjustment = storedSettings.hijriDayAdjustment,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (isAr) "كتم الأذان أثناء العذر الشرعي" else "Mute Azan during exemption",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = muteAzanDuringExemption,
                onCheckedChange = { enabled ->
                  muteAzanDuringExemption = enabled
                  ExemptionQadaHelper.setMuteAzanDuringExemptionEnabled(context, enabled)
                },
                modifier = Modifier.testTag("exemption_mute_azan_toggle"),
              )
            }

            if (autoRamadanQadaDays > 0) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("exemption_auto_ramadan_qada_badge"),
              ) {
                Text(
                  text = if (isAr) {
                    "قضاء رمضان المحسوب تلقائياً: $autoRamadanQadaDays يوم"
                  } else {
                    "Auto Ramadan Qada days: $autoRamadanQadaDays"
                  },
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }

            if (exemptionPauseEnabled) {
              FilledTonalButton(
                onClick = {
                  onAddQadaFastDay()
                  onStatusMessage(
                    if (isAr) "تمت إضافة يوم لقضاء الصيام" else "Added 1 Qada fast day"
                  )
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("exemption_add_qada_fast_button"),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (isAr) "+1 يوم قضاء صيام" else "+1 Qada Fast Day",
                  maxLines = 1,
                )
              }
            }

            val compactButtonPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = onOpenQadaTracker,
                contentPadding = compactButtonPadding,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("profile_qada_button"),
              ) {
                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = if (isAr) "القضاء ($qadaRemainingCount)" else "Qada ($qadaRemainingCount)",
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              }
              OutlinedButton(
                onClick = {
                  showLocalAsma = true
                  onOpenAsmaUlHusna()
                },
                contentPadding = compactButtonPadding,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("profile_asma_button"),
              ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = if (isAr) "الأسماء الحسنى" else "99 Names",
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  showLocalGreetingCards = true
                  onOpenGreetingCards()
                },
                contentPadding = compactButtonPadding,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("profile_greeting_cards_button"),
              ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = if (isAr) "بطاقات التهنئة" else "Greeting Cards",
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              }
              FilledTonalButton(
                onClick = onOpenQuranRadio,
                contentPadding = compactButtonPadding,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("profile_radio_button"),
              ) {
                Icon(Icons.Default.Radio, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = if (isAr) "إذاعة القرآن" else "Quran Radio",
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = onOpenHadithLibrary,
                contentPadding = compactButtonPadding,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("profile_hadith_button"),
              ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = if (isAr) "الأربعون النووية" else "40 Hadith",
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              }
              OutlinedButton(
                onClick = onOpenPersonalDuas,
                contentPadding = compactButtonPadding,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("profile_personal_duas_button"),
              ) {
                Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = if (isAr) "أدعيتي الخاصة" else "My Duas",
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              }
            }

            OutlinedButton(
              onClick = onOpenWuduPrayerGuide,
              contentPadding = compactButtonPadding,
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("profile_wudu_guide_button"),
            ) {
              Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isAr) "دليل الوضوء والصلاة" else "Wudu & Prayer Guide",
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (onOpenDhikrScreen != null || dailyDhikrItems.isNotEmpty()) {
        item(key = "daily_dhikr_section", contentType = "dhikr") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onOpenDhikrScreen != null) {
              Button(
                onClick = onOpenDhikrScreen,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("open_daily_dhikr_screen_button"),
              ) {
                Text(strings.openDhikrScreenLabel)
              }
            }
            if (dailyDhikrItems.isNotEmpty()) {
              DailyDhikrSection(
                items = dailyDhikrItems,
                todayTotal = dailyDhikrTotal,
                title = strings.dailyDhikrTitle,
                onIncrement = onIncrementDailyDhikr,
                onReset = onResetDailyDhikr,
              )
            }
          }
        }
      }

      // Badges & Achievements
      item(key = "achievements_section", contentType = "achievements") {
        Text(
          text = strings.achievementsTitle,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          badges.forEach { badge ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (badge.unlocked) {
                  MaterialTheme.colorScheme.secondaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceContainer
                }
              ),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Default.EmojiEvents,
                  contentDescription = null,
                  tint = if (badge.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                  modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                  Text(
                    text = badge.titleKey,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (badge.unlocked) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = badge.descKey,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (badge.unlocked) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Optional Cloud Backup & Sync (Google Sign-In + Firestore)
      item(key = "cloud_sync_section", contentType = "cloud_sync") {
        CloudSyncSection(
          language = language,
          onStatusMessage = onStatusMessage,
        )
      }

      // About, Privacy Policy & Rate App
      item(key = "about_privacy_button", contentType = "footer_action") {
        OutlinedButton(
          onClick = onOpenAboutAndPrivacy,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("profile_about_privacy_button"),
        ) {
          Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isAr) "عن التطبيق، سياسة الخصوصية والتقييم" else "About, Privacy Policy & Rate App",
          )
        }
      }

      item(key = "profile_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
    }
    com.taha.azanquran.ui.components.TahaScrollToTopButton(
      visible = showScrollToTop,
      onClick = { scrollScope.launch { profileListState.animateScrollToItem(0) } },
      contentDescription = strings.profileTitle,
      testTag = "profile_scroll_top_button",
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(16.dp),
    )
  }

  if (showEditNameDialog) {
    AlertDialog(
      onDismissRequest = { showEditNameDialog = false },
      title = { Text(strings.editName) },
      text = {
        OutlinedTextField(
          value = editedName,
          onValueChange = { editedName = it },
          label = { Text(strings.yourNameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("edit_name_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateDisplayName(editedName)
            showEditNameDialog = false
          },
          enabled = editedName.trim().isNotEmpty(),
          modifier = Modifier.testTag("save_name_button"),
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditNameDialog = false }) {
          Text(strings.cancel)
        }
      },
    )
  }

  if (showZakatCalculator) {
    ZakatCalculatorBottomSheet(
      language = language,
      onDismiss = { showZakatCalculator = false },
    )
  }

  if (showLocalAsma) {
    AsmaUlHusnaBottomSheet(
      language = language,
      onDismiss = { showLocalAsma = false },
    )
  }

  if (showLocalGreetingCards) {
    GreetingCardStudioBottomSheet(
      language = language,
      defaultSenderName = displayName,
      onCardShared = {},
      onDismiss = { showLocalGreetingCards = false },
    )
  }
}

@Composable
private fun StatSummaryCard(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
      Spacer(Modifier.height(6.dp))
      Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun StepperBox(
  label: String,
  value: Long,
  onDec: () -> Unit,
  onInc: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onDec) {
          Icon(Icons.Default.Remove, contentDescription = "Decrease")
        }
        Text(
          text = "$value",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
        IconButton(onClick = onInc) {
          Icon(Icons.Default.Add, contentDescription = "Increase")
        }
      }
    }
  }
}
