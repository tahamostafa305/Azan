package com.taha.azanquran.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType

/**
 * Shared UI components for Taha Azan `ui-redesign-v1`.
 * Zero emojis, zero drop shadows, strict RTL + Latin digits (0-9).
 */

@Composable
fun RedesignStatusBar(
  cityName: String,
  hijriDateText: String,
  onLocationClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(RedesignDimens.statusBarHeight),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = if (onLocationClick != null) {
        Modifier.clickable(onClick = onLocationClick)
      } else {
        Modifier
      },
    ) {
      Icon(
        imageVector = Icons.Outlined.LocationOn,
        contentDescription = null,
        tint = RedesignColors.textMuted,
        modifier = Modifier.size(12.dp),
      )
      Spacer(Modifier.width(RedesignDimens.iconTextGap))
      Text(
        text = cityName,
        style = RedesignType.statusBar,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Text(
      text = "طه أذان",
      style = RedesignType.wordmark,
      maxLines = 1,
    )

    Text(
      text = hijriDateText,
      style = RedesignType.statusBar,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

enum class RedesignDockTab(
  val labelAr: String,
  val icon: ImageVector,
) {
  HOME("الرئيسية", Icons.Outlined.Mosque),
  QURAN("القرآن", Icons.Outlined.MenuBook),
  QIBLA("القبلة", Icons.Outlined.Explore),
  ATHKAR("الأذكار", Icons.Outlined.AutoAwesome),
  TOOLS("الأدوات", Icons.Outlined.GridView),
}

@Composable
fun RedesignBottomBar(
  activeTab: RedesignDockTab?,
  onSelectTab: (RedesignDockTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(
        Brush.verticalGradient(
          0f to RedesignColors.bottomBarBgTop,
          1f to Color.Transparent,
        ),
      )
      .navigationBarsPadding(),
  ) {
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = RedesignColors.borderStrong,
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = RedesignDimens.sp14Or11(14), bottom = RedesignDimens.sp11),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RedesignDockTab.entries.forEach { tab ->
        val isActive = tab == activeTab
        val tint = if (isActive) RedesignColors.goldDeco else RedesignColors.textDock
        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RedesignShapes.card)
            .clickable { onSelectTab(tab) }
            .padding(vertical = RedesignDimens.sp2)
            .testTag("redesign_dock_${tab.name.lowercase()}"),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = tab.icon,
            contentDescription = tab.labelAr,
            tint = tint,
            modifier = Modifier.size(17.dp),
          )
          Spacer(Modifier.height(RedesignDimens.sp4))
          Text(
            text = tab.labelAr,
            style = RedesignType.bottomNavLabel.copy(color = tint),
            maxLines = 1,
          )
        }
      }
    }
  }
}

private fun RedesignDimens.sp14Or11(value: Int) = value.dp

@Composable
fun RedesignScreenHeader(
  title: String,
  subtitle: String,
  trailingText: String? = null,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Text(
        text = title,
        style = RedesignType.h1,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!trailingText.isNullOrBlank()) {
        Text(
          text = trailingText,
          style = RedesignType.h1Subtitle,
          maxLines = 1,
        )
      }
    }
    Spacer(Modifier.height(RedesignDimens.sp4))
    Text(
      text = subtitle,
      style = RedesignType.h1Subtitle,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Suppress("LongParameterList")
@Composable
fun RedesignResumeCard(
  eyebrow: String,
  title: String,
  subtitle: String,
  progress: Float,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clamped = progress.coerceIn(0f, 1f)
  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RedesignShapes.card)
      .background(
        Brush.verticalGradient(
          0f to RedesignColors.resumeCardTop,
          1f to RedesignColors.resumeCardBottom,
        ),
      )
      .border(RedesignDimens.hairline, RedesignColors.resumeCardBorder, RedesignShapes.card)
      .clickable(onClick = onClick)
      .padding(horizontal = RedesignDimens.sp11, vertical = RedesignDimens.sp10),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = eyebrow,
          style = RedesignType.rowSubtitle.copy(
            color = RedesignColors.goldDim,
            letterSpacing = 1.sp,
          ),
          maxLines = 1,
        )
        Spacer(Modifier.height(RedesignDimens.sp3))
        Text(
          text = title,
          style = RedesignType.rowTitle.copy(color = RedesignColors.textPrimary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(RedesignDimens.sp2))
        Text(
          text = subtitle,
          style = RedesignType.rowSubtitle,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(RedesignDimens.sp10))
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .border(RedesignDimens.hairline, RedesignColors.goldBase.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.PlayArrow,
          contentDescription = null,
          tint = RedesignColors.goldBright,
          modifier = Modifier.size(14.dp),
        )
      }
    }
    Spacer(Modifier.height(RedesignDimens.sp9))
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(1.5.dp),
    ) {
      drawLine(
        color = RedesignColors.ringTrack,
        start = Offset(0f, size.height / 2f),
        end = Offset(size.width, size.height / 2f),
        strokeWidth = size.height,
      )
      drawLine(
        color = RedesignColors.goldBase,
        start = Offset(size.width, size.height / 2f),
        end = Offset(size.width * (1f - clamped), size.height / 2f),
        strokeWidth = size.height,
      )
    }
  }
}

@Composable
fun RedesignSurahOctagonBadge(
  number: Int,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(22.dp)
      .clip(RedesignShapes.surahOctagon)
      .background(RedesignColors.surahBadgeBg),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = number.toString(),
      style = RedesignType.ayahBadgeNumber.copy(fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp)),
      maxLines = 1,
    )
  }
}

@Composable
fun RedesignCircleBackButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(25.dp)
      .clip(CircleShape)
      .border(RedesignDimens.hairline, RedesignColors.borderChip, CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
      contentDescription = "رجوع",
      tint = RedesignColors.textBody,
      modifier = Modifier.size(13.dp),
    )
  }
}

@Composable
fun RedesignPillChip(
  text: String,
  modifier: Modifier = Modifier,
  selected: Boolean = false,
  onClick: (() -> Unit)? = null,
) {
  val borderColor = if (selected) RedesignColors.goldBright else RedesignColors.borderChip
  val bgColor = if (selected) RedesignColors.surahBadgeBg else RedesignColors.surfaceCard
  val textColor = if (selected) RedesignColors.goldBright else RedesignColors.textDock
  Box(
    modifier = modifier
      .clip(RedesignShapes.pill)
      .background(bgColor)
      .border(RedesignDimens.hairline, borderColor, RedesignShapes.pill)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(horizontal = RedesignDimens.sp9, vertical = RedesignDimens.sp5),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      style = RedesignType.chip.copy(color = textColor),
      maxLines = 1,
    )
  }
}

@Composable
fun RedesignToggleSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val trackColor = if (checked) RedesignColors.switchOnBg else RedesignColors.switchOffBg
  val thumbColor = if (checked) RedesignColors.goldBright else RedesignColors.textMuted
  // RTL: ON puts thumb on the left (Alignment.CenterStart in RTL? Actually Row/Box start=right, end=left!)
  val thumbAlign = if (checked) Alignment.CenterEnd else Alignment.CenterStart

  Box(
    modifier = modifier
      .width(31.dp)
      .height(17.dp)
      .clip(RedesignShapes.pill)
      .background(trackColor)
      .clickable { onCheckedChange(!checked) }
      .padding(horizontal = 2.dp),
    contentAlignment = thumbAlign,
  ) {
    Box(
      modifier = Modifier
        .size(14.dp)
        .clip(CircleShape)
        .background(thumbColor),
    )
  }
}

@Suppress("LongParameterList")
@Composable
fun RedesignListRow(
  title: String,
  subtitle: String,
  trailingTop: String? = null,
  leading: @Composable (() -> Unit)? = null,
  showChevron: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = RedesignDimens.sp10),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (leading != null) {
        leading()
        Spacer(Modifier.width(RedesignDimens.sp9))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = RedesignType.rowTitle,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(RedesignDimens.sp2))
        Text(
          text = subtitle,
          style = RedesignType.rowSubtitle,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (!trailingTop.isNullOrBlank()) {
        Spacer(Modifier.width(RedesignDimens.sp9))
        Text(
          text = trailingTop,
          style = RedesignType.rowTrailing,
          maxLines = 1,
        )
      }
      if (showChevron) {
        Spacer(Modifier.width(RedesignDimens.sp6))
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
          contentDescription = null,
          tint = RedesignColors.textFaintest,
          modifier = Modifier.size(14.dp),
        )
      }
    }
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = RedesignColors.borderHairline,
    )
  }
}
