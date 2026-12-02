package com.taha.azanquran.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Text
import com.taha.azanquran.wear.R
import com.taha.azanquran.wear.data.WearPrayerEntry
import com.taha.azanquran.wear.data.WearScheduleParser
import com.taha.azanquran.wear.theme.TahaWearColors
import kotlinx.coroutines.delay

@Composable
fun WearNextPrayerPage(
  uiState: WearUiState,
  onSyncNow: () -> Unit,
  onSilenceAzan: () -> Unit,
) {
  val lifecycleOwner = LocalLifecycleOwner.current
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (true) {
        nowMillis = System.currentTimeMillis()
        delay(1_000L)
      }
    }
  }

  val snapshot = uiState.snapshot
  val isAzanRinging = snapshot.isAzanAlertActive(nowMillis)
  val upcoming = remember(snapshot, nowMillis / 10_000L) {
    snapshot.resolveUpcomingPrayer(nowMillis)
  }
  val progress = if (upcoming != null) snapshot.progressToward(upcoming, nowMillis) else 0f

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.radialGradient(
          colors = listOf(
            if (isAzanRinging) Color(0x40EF4444) else Color(0x33F59E0B),
            TahaWearColors.OledBlack,
          ),
        ),
      ),
    contentAlignment = Alignment.Center,
  ) {
    // Circular watch-edge progress arc toward the next prayer
    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
      val strokePx = 4.dp.toPx()
      val arcSize = Size(size.width - strokePx, size.height - strokePx)
      val topLeft = Offset(strokePx / 2f, strokePx / 2f)
      drawArc(
        color = Color(0x28F59E0B),
        startAngle = 140f,
        sweepAngle = 260f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      if (progress > 0f) {
        drawArc(
          color = if (isAzanRinging) TahaWearColors.AlertCrimson else TahaWearColors.AmberPrimary,
          startAngle = 140f,
          sweepAngle = 260f * progress,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }

    if (isAzanRinging) {
      // High-priority one-tap Silence Azan control when Azan is actively ringing on phone
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = stringResource(R.string.wear_azan_ringing),
          color = TahaWearColors.SoftGold,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = snapshot.azanPrayerName.ifBlank { upcoming?.label.orEmpty() },
          color = TahaWearColors.WarmCream,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (snapshot.azanFormattedTime.isNotBlank()) {
          Text(
            text = snapshot.azanFormattedTime,
            color = TahaWearColors.MutedSand,
            fontSize = 12.sp,
          )
        }
        Spacer(Modifier.height(10.dp))
        Button(
          onClick = onSilenceAzan,
          modifier = Modifier
            .size(56.dp)
            .testTag("wear_silence_azan_button"),
          colors = ButtonDefaults.buttonColors(
            backgroundColor = TahaWearColors.AlertCrimson,
            contentColor = Color.White,
          ),
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsOff,
            contentDescription = stringResource(R.string.wear_silence_azan),
            modifier = Modifier.size(26.dp),
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.wear_silence_azan),
          color = TahaWearColors.WarmCream,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    } else if (upcoming != null) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        if (snapshot.cityName.isNotBlank()) {
          Text(
            text = snapshot.cityName,
            color = TahaWearColors.MutedSand,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = upcoming.label,
          color = TahaWearColors.SoftGold,
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = upcoming.formattedTime,
          color = TahaWearColors.WarmCream,
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        if (upcoming.epochMillis > nowMillis) {
          Text(
            text = WearScheduleParser.formatLiveCountdown(upcoming.epochMillis, nowMillis),
            color = TahaWearColors.AmberPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
          )
        }
        if (snapshot.hijriDate.isNotBlank()) {
          Spacer(Modifier.height(2.dp))
          Text(
            text = snapshot.hijriDate,
            color = TahaWearColors.MutedSand,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
          )
        }
        Spacer(Modifier.height(8.dp))
        Chip(
          onClick = onSyncNow,
          enabled = !uiState.isSyncing,
          modifier = Modifier
            .height(32.dp)
            .testTag("wear_sync_button"),
          colors = ChipDefaults.chipColors(
            backgroundColor = TahaWearColors.ObsidianElevated,
            contentColor = TahaWearColors.SoftGold,
          ),
          icon = {
            if (uiState.isSyncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                indicatorColor = TahaWearColors.AmberPrimary,
              )
            } else {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.wear_sync_now),
                modifier = Modifier.size(15.dp),
              )
            }
          },
          label = {
            Text(
              text = stringResource(if (uiState.isSyncing) R.string.wear_syncing else R.string.wear_sync_now),
              fontSize = 11.sp,
              maxLines = 1,
            )
          },
        )
      }
    } else {
      // Friendly first-launch empty state before initial sync
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = stringResource(R.string.wear_app_name),
          color = TahaWearColors.SoftGold,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.wear_no_schedule),
          color = TahaWearColors.MutedSand,
          fontSize = 12.sp,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Chip(
          onClick = onSyncNow,
          enabled = !uiState.isSyncing,
          modifier = Modifier.testTag("wear_empty_sync_button"),
          colors = ChipDefaults.chipColors(
            backgroundColor = TahaWearColors.AmberPrimary,
            contentColor = Color(0xFF1A0F00),
          ),
          icon = {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = stringResource(R.string.wear_sync_now),
              modifier = Modifier.size(16.dp),
            )
          },
          label = {
            Text(
              text = stringResource(if (uiState.isSyncing) R.string.wear_syncing else R.string.wear_sync_now),
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
            )
          },
        )
      }
    }
  }
}

@Composable
fun WearSchedulePage(
  uiState: WearUiState,
  isActive: Boolean = true,
  onSyncNow: () -> Unit,
) {
  val listState = rememberScalingLazyListState()
  val focusRequester = remember { FocusRequester() }
  val lifecycleOwner = LocalLifecycleOwner.current
  val snapshot = uiState.snapshot
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (true) {
        nowMillis = System.currentTimeMillis()
        delay(30_000L)
      }
    }
  }

  LaunchedEffect(isActive) {
    if (isActive) {
      runCatching { focusRequester.requestFocus() }
    }
  }

  val upcomingKey = remember(snapshot, nowMillis / 30_000L) {
    snapshot.resolveUpcomingPrayer(nowMillis)?.key
  }

  Box(modifier = Modifier.fillMaxSize().background(TahaWearColors.OledBlack)) {
    ScalingLazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .rotaryScrollable(
          behavior = RotaryScrollableDefaults.behavior(scrollableState = listState),
          focusRequester = focusRequester,
        ),
      contentPadding = PaddingValues(top = 28.dp, bottom = 36.dp, start = 10.dp, end = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      item(key = "schedule_header") {
        Column(
          modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = stringResource(R.string.wear_today_schedule),
            color = TahaWearColors.SoftGold,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          )
          if (snapshot.cityName.isNotBlank()) {
            Text(
              text = snapshot.cityName,
              color = TahaWearColors.MutedSand,
              fontSize = 10.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (snapshot.dailyPrayers.isEmpty()) {
        item(key = "schedule_empty") {
          Text(
            text = stringResource(R.string.wear_no_schedule),
            color = TahaWearColors.MutedSand,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
          )
        }
      } else {
        items(snapshot.dailyPrayers, key = { it.key }) { entry ->
          WearPrayerScheduleRow(
            entry = entry,
            isUpcoming = entry.key == upcomingKey,
          )
        }
      }

      item(key = "schedule_sync_btn") {
        Spacer(Modifier.height(4.dp))
        Chip(
          onClick = onSyncNow,
          enabled = !uiState.isSyncing,
          modifier = Modifier.fillMaxWidth().testTag("wear_schedule_sync_button"),
          colors = ChipDefaults.chipColors(
            backgroundColor = TahaWearColors.ObsidianElevated,
            contentColor = TahaWearColors.SoftGold,
          ),
          icon = {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = stringResource(R.string.wear_sync_now),
              modifier = Modifier.size(16.dp),
            )
          },
          label = {
            Text(
              text = stringResource(if (uiState.isSyncing) R.string.wear_syncing else R.string.wear_sync_now),
              fontSize = 12.sp,
            )
          },
        )
      }
    }

    PositionIndicator(scalingLazyListState = listState)
  }
}

@Composable
private fun WearPrayerScheduleRow(
  entry: WearPrayerEntry,
  isUpcoming: Boolean,
) {
  val bgColor = if (isUpcoming) Color(0xFF281D0A) else TahaWearColors.ObsidianSurface
  val borderColor = if (isUpcoming) TahaWearColors.AmberPrimary else Color(0x22FFFFFF)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(bgColor, RoundedCornerShape(18.dp))
      .border(if (isUpcoming) 1.2.dp else 0.6.dp, borderColor, RoundedCornerShape(18.dp))
      .padding(horizontal = 14.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = entry.label,
      color = if (isUpcoming) TahaWearColors.SoftGold else TahaWearColors.WarmCream,
      fontSize = 13.sp,
      fontWeight = if (isUpcoming) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = entry.formattedTime,
      color = if (isUpcoming) TahaWearColors.AmberPrimary else TahaWearColors.MutedSand,
      fontSize = 13.sp,
      fontWeight = if (isUpcoming) FontWeight.ExtraBold else FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}
