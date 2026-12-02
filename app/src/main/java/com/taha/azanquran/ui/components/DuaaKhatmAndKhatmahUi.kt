package com.taha.azanquran.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.KhatmahPlanState
import com.taha.azanquran.domain.model.KhatmahSmartPlanner
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.KhatmahShareHelper
import com.taha.azanquran.domain.quran.QuranSpecialData
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuaaKhatmBottomSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val copy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("duaa_khatm_sheet"),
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = copy.duaaKhatmTitle,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = copy.duaaKhatmTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
          Text(
            text = copy.duaaKhatmSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(
              ClipData.newPlainText("Duaa Khatm", QuranSpecialData.formatFullDuaaForSharing())
            )
            scope.launch { snackbarHostState.showSnackbar(copy.copiedDuaaToast) }
          },
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("duaa_khatm_copy_button"),
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = copy.copyDuaaLabel, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(copy.copyDuaaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = {
            val intent = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, QuranSpecialData.formatFullDuaaForSharing())
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
              context.startActivity(Intent.createChooser(intent, copy.shareDuaaLabel))
            }
          },
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("duaa_khatm_share_button"),
        ) {
          Icon(Icons.Default.Share, contentDescription = copy.shareDuaaLabel, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(copy.shareDuaaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      QuranSpecialData.duaaKhatmAlQuran.forEach { section ->
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
              Text(
                text = section.arabicText,
                fontFamily = ScheherazadeNewFontFamily,
                fontSize = 21.sp,
                lineHeight = 36.sp,
                textAlign = TextAlign.Right,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
              )
            }
            if (language != AppLanguage.AR) {
              Text(
                text = section.englishMeaning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      SnackbarHost(hostState = snackbarHostState)
    }
  }
}

@Composable
fun KhatmahWirdCard(
  khatmahPlan: KhatmahPlanState,
  language: AppLanguage,
  onSelectDailyGoal: (Int) -> Unit,
  onContinueWird: (Int) -> Unit,
  onLogPageRead: () -> Unit,
  onStartNewKhatmah: () -> Unit,
  onOpenDuaaKhatm: () -> Unit,
  onShareKhatmah: (() -> Unit)? = null,
  onOpenGroupKhatmah: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val copy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val presetGoals = listOf(
    4 to "4 ${copy.pagesPerDayUnit}",
    10 to copy.oneHizbPreset,
    20 to copy.oneJuzPreset,
  )

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("khatmah_wird_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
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
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(38.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = copy.khatmahTitle,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Column {
            Text(
              text = copy.khatmahTitle,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = copy.khatmahSubtitle,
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
            text = "${khatmahPlan.highestPageReached}/${BundledQuranStore.TOTAL_MUSHAF_PAGES}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
              .padding(horizontal = 10.dp, vertical = 4.dp)
              .testTag("khatmah_progress_badge"),
          )
        }
      }

      // Overall Khatmah progress
      LinearProgressIndicator(
        progress = { khatmahPlan.overallProgressFraction },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(4.dp)),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = copy.todayWirdPattern.format(khatmahPlan.todayPagesRead, khatmahPlan.dailyGoalPages),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("khatmah_today_wird_text"),
        )
        Text(
          text = copy.daysRemainingPattern.format(khatmahPlan.daysRemaining),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.testTag("khatmah_days_remaining_text"),
        )
      }

      LinearProgressIndicator(
        progress = { khatmahPlan.todayProgressFraction },
        modifier = Modifier
          .fillMaxWidth()
          .height(5.dp)
          .clip(RoundedCornerShape(3.dp)),
        color = MaterialTheme.colorScheme.secondary,
        trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
      )

      // Goal presets + custom stepper
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        presetGoals.forEach { (pages, label) ->
          FilterChip(
            selected = khatmahPlan.dailyGoalPages == pages,
            onClick = { onSelectDailyGoal(pages) },
            label = { Text(label, maxLines = 1) },
            modifier = Modifier.testTag("khatmah_goal_preset_$pages"),
          )
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = {
                if (khatmahPlan.dailyGoalPages > 1) onSelectDailyGoal(khatmahPlan.dailyGoalPages - 1)
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("khatmah_goal_dec"),
            ) {
              Icon(Icons.Default.Remove, contentDescription = "Decrease goal")
            }
            Text(
              text = "${khatmahPlan.dailyGoalPages}",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.testTag("khatmah_goal_value"),
            )
            IconButton(
              onClick = {
                if (khatmahPlan.dailyGoalPages < 100) onSelectDailyGoal(khatmahPlan.dailyGoalPages + 1)
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("khatmah_goal_inc"),
            ) {
              Icon(Icons.Default.Add, contentDescription = "Increase goal")
            }
          }
        }
      }

      // Smart Personal Khatmah (Dynamic Redistribution)
      val isAr = language == AppLanguage.AR || language == AppLanguage.UR
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = if (isAr) "خطة ختمة مرنة (توزيع تلقائي للمتبقي)" else "Smart Khatmah Plan (Auto-Redistribute)",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          KhatmahSmartPlanner.presetTargetDays.forEach { targetDays ->
            val dynamicPages = KhatmahSmartPlanner.recommendedDailyPages(
              remainingPages = khatmahPlan.remainingPages,
              targetDays = targetDays,
            )
            val label = if (isAr) {
              "$targetDays يوم ($dynamicPages ص/يوم)"
            } else {
              "${targetDays}d ($dynamicPages p/day)"
            }
            FilterChip(
              selected = khatmahPlan.dailyGoalPages == dynamicPages,
              onClick = { onSelectDailyGoal(dynamicPages) },
              label = { Text(label, maxLines = 1) },
              modifier = Modifier.testTag("khatmah_smart_plan_${targetDays}d"),
            )
          }
        }
      }

      if (khatmahPlan.isKhatmahCompleted) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(
              text = copy.khatmahCompleteBadge,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onStartNewKhatmah) {
              Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(copy.startNewKhatmahButton)
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { onContinueWird(khatmahPlan.currentPage) },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier
            .weight(1.25f)
            .minimumInteractiveComponentSize()
            .testTag("khatmah_continue_button"),
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(copy.continueWirdButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = onLogPageRead,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("khatmah_log_page_button"),
        ) {
          Text(copy.markPageReadButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      OutlinedButton(
        onClick = onOpenDuaaKhatm,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("khatmah_open_duaa_button"),
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(copy.openDuaaKhatmLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      FilledTonalButton(
        onClick = {
          if (onShareKhatmah != null) {
            onShareKhatmah()
          } else {
            KhatmahShareHelper.shareKhatmahProgress(
              context = context,
              khatmahPlan = khatmahPlan,
              language = language,
              chooserTitle = copy.shareKhatmahChooserTitle,
            )
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("khatmah_share_family_button"),
      ) {
        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(copy.shareKhatmahFamilyButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      if (onOpenGroupKhatmah != null) {
        val groupLabel = when (language) {
          AppLanguage.AR -> "غرف الختمة الجماعية الحية (30 جزءاً)"
          AppLanguage.UR -> "لائیو اجتماعی ختمِ قرآن رومز (30 پارے)"
          AppLanguage.TR -> "Canlı Grup Hatim Odaları (30 Cüz)"
          AppLanguage.ID -> "Ruang Khatam Bersama Live (30 Juz)"
          AppLanguage.MS -> "Bilik Khatam Kumpulan Langsung (30 Juz)"
          AppLanguage.BN -> "লাইভ গ্রুপ খতম রুম (৩০ পারা)"
          AppLanguage.FR -> "Salles de Khatmah en Direct (30 Juz)"
          AppLanguage.DE -> "Live-Gruppen-Khatmah-Räume (30 Dschuz)"
          AppLanguage.ES -> "Salas de Khatmah en Vivo (30 Juz)"
          AppLanguage.EN -> "Live Group Khatmah Rooms (30 Juz)"
        }
        Button(
          onClick = onOpenGroupKhatmah,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("khatmah_open_group_rooms_button"),
        ) {
          Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(groupLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}
