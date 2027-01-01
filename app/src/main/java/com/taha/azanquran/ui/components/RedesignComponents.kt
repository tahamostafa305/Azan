package com.taha.azanquran.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import com.taha.azanquran.ui.theme.MotionTokens
import com.taha.azanquran.ui.theme.rememberReducedMotionEnabled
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.ui.theme.LocalRedesignPalette
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType

/**
 * Shared UI components for Taha Azan `ui-redesign-v1`.
 * Zero emojis, zero drop shadows, dynamic Light/Dark + Palette + Language + RTL/LTR.
 */

@Composable
fun RedesignStatusBar(
  cityName: String,
  hijriDateText: String,
  onLocationClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val strings = LocalAppStrings.current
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
        tint = palette.textMuted,
        modifier = Modifier.size(12.dp),
      )
      Spacer(Modifier.width(RedesignDimens.iconTextGap))
      Text(
        text = cityName,
        style = RedesignType.statusBar.copy(color = palette.textMuted),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Text(
      text = strings.appName,
      style = RedesignType.wordmark.copy(color = palette.goldBase),
      maxLines = 1,
    )

    Text(
      text = hijriDateText,
      style = RedesignType.statusBar.copy(color = palette.textMuted),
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
  TOOLS("الأدوات", Icons.Outlined.GridView);

  fun localizedLabel(strings: AppStrings): String = when (this) {
    HOME -> strings.navPrayers
    QURAN -> strings.navQuran
    QIBLA -> strings.navQibla
    ATHKAR -> strings.navDhikr
    TOOLS -> strings.navTools
  }
}

@Composable
fun RedesignBottomBar(
  activeTab: RedesignDockTab?,
  onSelectTab: (RedesignDockTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val strings = LocalAppStrings.current
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(
        Brush.verticalGradient(
          0f to palette.bottomBarBgTop,
          1f to if (palette.isDark) Color.Transparent else palette.bgDeep,
        ),
      )
      .navigationBarsPadding(),
  ) {
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = palette.borderStrong,
    )
    val tabs = RedesignDockTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val reducedMotion = rememberReducedMotionEnabled()
    val tintSpec = if (reducedMotion) {
      snap<Color>()
    } else {
      tween(durationMillis = MotionTokens.TAB_COLOR_MS, easing = MotionTokens.emphasized)
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val slotWidth = maxWidth / tabs.size
      // Compose Modifier.offset(x = ...) mirrors from Start automatically in RTL.
      val targetOffset = slotWidth * selectedIndex + (slotWidth - 28.dp) / 2f
      val indicatorOffset by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = if (reducedMotion) snap() else MotionTokens.dockIndicatorSpring(),
        label = "dock_indicator_offset",
      )
      Box(
        modifier = Modifier
          .offset(x = indicatorOffset)
          .width(28.dp)
          .height(2.5.dp)
          .clip(CircleShape)
          .background(palette.goldDeco),
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = RedesignDimens.sp14Or11(14), bottom = RedesignDimens.sp11),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        tabs.forEach { tab ->
          val isActive = tab == activeTab
          val tint by animateColorAsState(
            targetValue = if (isActive) palette.goldDeco else palette.textDock,
            animationSpec = tintSpec,
            label = "dock_tab_tint",
          )
          val label = tab.localizedLabel(strings)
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
              contentDescription = label,
              tint = tint,
              modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.height(RedesignDimens.sp4))
            Text(
              text = label,
              style = RedesignType.bottomNavLabel.copy(color = tint),
              maxLines = 1,
            )
          }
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
  val palette = LocalRedesignPalette.current
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Text(
        text = title,
        style = RedesignType.h1.copy(color = palette.textPrimary),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!trailingText.isNullOrBlank()) {
        Text(
          text = trailingText,
          style = RedesignType.h1Subtitle.copy(color = palette.textMuted2),
          maxLines = 1,
        )
      }
    }
    Spacer(Modifier.height(RedesignDimens.sp4))
    Text(
      text = subtitle,
      style = RedesignType.h1Subtitle.copy(color = palette.textMuted2),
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
  val palette = LocalRedesignPalette.current
  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  val clamped = progress.coerceIn(0f, 1f)
  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RedesignShapes.card)
      .background(
        Brush.verticalGradient(
          0f to palette.resumeCardTop,
          1f to palette.resumeCardBottom,
        ),
      )
      .border(RedesignDimens.hairline, palette.resumeCardBorder, RedesignShapes.card)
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
            color = palette.goldDim,
            letterSpacing = 1.sp,
          ),
          maxLines = 1,
        )
        Spacer(Modifier.height(RedesignDimens.sp3))
        Text(
          text = title,
          style = RedesignType.rowTitle.copy(color = palette.textPrimary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(RedesignDimens.sp2))
        Text(
          text = subtitle,
          style = RedesignType.rowSubtitle.copy(color = palette.textMuted2),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(RedesignDimens.sp10))
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .border(RedesignDimens.hairline, palette.goldBase.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.PlayArrow,
          contentDescription = null,
          tint = palette.goldBright,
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
        color = palette.ringTrack,
        start = Offset(0f, size.height / 2f),
        end = Offset(size.width, size.height / 2f),
        strokeWidth = size.height,
      )
      if (isRtl) {
        drawLine(
          color = palette.goldBase,
          start = Offset(size.width, size.height / 2f),
          end = Offset(size.width * (1f - clamped), size.height / 2f),
          strokeWidth = size.height,
        )
      } else {
        drawLine(
          color = palette.goldBase,
          start = Offset(0f, size.height / 2f),
          end = Offset(size.width * clamped, size.height / 2f),
          strokeWidth = size.height,
        )
      }
    }
  }
}

@Composable
fun RedesignSurahOctagonBadge(
  number: Int,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Box(
    modifier = modifier
      .size(22.dp)
      .clip(RedesignShapes.surahOctagon)
      .background(palette.surahBadgeBg),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = number.toString(),
      style = RedesignType.ayahBadgeNumber.copy(
        fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp),
        color = palette.goldSoft,
      ),
      maxLines = 1,
    )
  }
}

@Composable
fun RedesignCircleBackButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  Box(
    modifier = modifier
      .size(32.dp)
      .clip(CircleShape)
      .border(RedesignDimens.hairline, palette.borderChip, CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
      contentDescription = if (isRtl) "رجوع" else "Back",
      tint = palette.textBody,
      modifier = Modifier.size(14.dp),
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
  val palette = LocalRedesignPalette.current
  val borderColor = if (selected) palette.goldBright else palette.borderChip
  val bgColor = if (selected) palette.surahBadgeBg else palette.surfaceCard
  val textColor = if (selected) palette.goldBright else palette.textDock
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
  val palette = LocalRedesignPalette.current
  val trackColor = if (checked) palette.switchOnBg else palette.switchOffBg
  val thumbColor = if (checked) palette.goldBright else palette.textMuted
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
  val palette = LocalRedesignPalette.current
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
          style = RedesignType.rowTitle.copy(color = palette.textBody),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(RedesignDimens.sp2))
        Text(
          text = subtitle,
          style = RedesignType.rowSubtitle.copy(color = palette.textMuted2),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (!trailingTop.isNullOrBlank()) {
        Spacer(Modifier.width(RedesignDimens.sp9))
        Text(
          text = trailingTop,
          style = RedesignType.rowTrailing.copy(color = palette.textFaint),
          maxLines = 1,
        )
      }
      if (showChevron) {
        Spacer(Modifier.width(RedesignDimens.sp6))
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
          contentDescription = null,
          tint = palette.textFaintest,
          modifier = Modifier.size(14.dp),
        )
      }
    }
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = palette.borderHairline,
    )
  }
}
