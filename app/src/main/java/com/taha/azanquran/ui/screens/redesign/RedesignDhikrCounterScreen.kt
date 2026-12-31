@file:Suppress("MatchingDeclarationName")

package com.taha.azanquran.ui.screens.redesign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignCircleBackButton
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignPillChip
import com.taha.azanquran.ui.theme.LocalRedesignPalette
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignPalette
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType

@Immutable
data class RedesignDhikrCounterUiState(
  val categoryTitle: String,
  val currentIndex: Int,
  val totalCount: Int,
  val dhikrText: String,
  val sourceLabel: String,
  val repeatLabel: String,
  val doneRepeats: Int,
  val targetRepeats: Int,
  val isRtl: Boolean = true,
  val isBookmarked: Boolean = false,
  val audioEnabled: Boolean = false,
  val hapticEnabled: Boolean = false,
  val isTasbeehMode: Boolean = false,
  val subtitleTranslation: String? = null,
)

@Suppress("LongParameterList")
@Composable
fun RedesignDhikrCounterScreen(
  state: RedesignDhikrCounterUiState,
  onBack: () -> Unit,
  onIncrement: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onIncrementBy: ((Int) -> Unit)? = null,
  onReset: (() -> Unit)? = null,
  onToggleBookmark: (() -> Unit)? = null,
  onToggleAudio: (() -> Unit)? = null,
  onToggleHaptic: (() -> Unit)? = null,
  onAddCustomDhikr: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val layoutDir = if (state.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val listProgress = if (state.totalCount > 0) {
    ((state.currentIndex + 1).toFloat() / state.totalCount.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }
  val repeatProgress = if (state.targetRepeats > 0) {
    (state.doneRepeats.toFloat() / state.targetRepeats.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }
  val displayIndex = if (state.totalCount > 0) state.currentIndex + 1 else 0
  val canGoPrev = state.currentIndex > 0
  val canGoNext = state.totalCount > 0 && state.currentIndex < state.totalCount - 1

  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    Column(
      modifier = modifier
        .fillMaxSize()
        .background(palette.backgroundBrush),
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(
            horizontal = RedesignDimens.screenPadHorizontal,
            vertical = RedesignDimens.screenPadTop,
          ),
      ) {
        DhikrCounterTopBar(
          data = DhikrTopBarData(
            categoryTitle = state.categoryTitle,
            progressText = if (state.isRtl) "$displayIndex من ${state.totalCount}" else "$displayIndex / ${state.totalCount}",
            isBookmarked = state.isBookmarked,
          ),
          palette = palette,
          onToggleBookmark = onToggleBookmark,
          onBack = onBack,
        )

        Spacer(Modifier.height(RedesignDimens.sp10))

        DirectionalLinearProgressBar(progress = listProgress, isRtl = state.isRtl, palette = palette)

        val hasToolbarActions = listOfNotNull(
          onToggleAudio,
          onToggleHaptic,
          onReset,
          onAddCustomDhikr,
        ).isNotEmpty()
        if (hasToolbarActions) {
          Spacer(Modifier.height(RedesignDimens.sp10))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp6, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (onToggleAudio != null) {
              MiniToolIconButton(
                icon = if (state.audioEnabled) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                active = state.audioEnabled,
                contentDescription = if (state.isRtl) "صوت التسبيح" else "Click Sound",
                onClick = onToggleAudio,
              )
            }
            if (onToggleHaptic != null) {
              MiniToolIconButton(
                icon = Icons.Outlined.Vibration,
                active = state.hapticEnabled,
                contentDescription = if (state.isRtl) "الاهتزاز" else "Vibration",
                onClick = onToggleHaptic,
              )
            }
            if (onReset != null) {
              MiniToolIconButton(
                icon = Icons.Outlined.Refresh,
                active = false,
                contentDescription = if (state.isRtl) "تصفير" else "Reset",
                onClick = onReset,
              )
            }
            if (state.isTasbeehMode && onAddCustomDhikr != null) {
              MiniToolIconButton(
                icon = Icons.Outlined.Add,
                active = true,
                contentDescription = if (state.isRtl) "إضافة ذكر" else "Add Dhikr",
                onClick = onAddCustomDhikr,
              )
            }
          }
        }

        Spacer(Modifier.height(RedesignDimens.sp15))

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
        ) {
          Text(
            text = state.dhikrText,
            style = RedesignType.dhikrText.copy(color = palette.textDhikr),
            textAlign = if (state.isRtl) TextAlign.Right else TextAlign.Left,
            modifier = Modifier.fillMaxWidth(),
          )

          if (!state.subtitleTranslation.isNullOrBlank() && !state.isRtl) {
            Spacer(Modifier.height(RedesignDimens.sp7))
            Text(
              text = state.subtitleTranslation,
              style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Spacer(Modifier.height(RedesignDimens.sp11))

          DhikrSourceLine(
            repeatLabel = state.repeatLabel,
            sourceLabel = state.sourceLabel,
            palette = palette,
          )
        }

        Spacer(Modifier.weight(1f))

        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          DhikrCountingRing(
            ring = DhikrRingState(
              doneRepeats = state.doneRepeats,
              targetRepeats = state.targetRepeats,
              progress = repeatProgress,
              tapLabel = if (state.isRtl) "اضغط للعدّ" else "Tap to count",
            ),
            palette = palette,
            onIncrement = onIncrement,
          )
        }

        if (state.isTasbeehMode && onIncrementBy != null) {
          Spacer(Modifier.height(RedesignDimens.sp9))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp6, Alignment.CenterHorizontally),
          ) {
            RedesignPillChip(text = "+1", onClick = { onIncrementBy(1) })
            RedesignPillChip(text = "+5", onClick = { onIncrementBy(5) })
            RedesignPillChip(text = "+33", onClick = { onIncrementBy(33) })
          }
        }

        Spacer(Modifier.height(RedesignDimens.sp9))

        Text(
          text = if (state.isRtl) {
            "أكملت ${state.doneRepeats} من ${state.targetRepeats} — اضغط الدائرة عند كل مرة"
          } else {
            "Completed ${state.doneRepeats} of ${state.targetRepeats}"
          },
          style = RedesignType.rowTrailing.copy(color = palette.textFaint),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(RedesignDimens.sp15))

        DhikrNavigationRow(
          nav = DhikrNavRowState(
            canGoPrev = canGoPrev,
            canGoNext = canGoNext,
            prevLabel = if (state.isRtl) "السابق" else "Previous",
            nextLabel = if (state.isRtl) "التالي" else "Next",
          ),
          palette = palette,
          onPrevious = onPrevious,
          onNext = onNext,
        )
      }

      RedesignBottomBar(
        activeTab = RedesignDockTab.ATHKAR,
        onSelectTab = onSelectDockTab,
      )
    }
  }
}

@Composable
private fun MiniToolIconButton(
  icon: ImageVector,
  active: Boolean,
  contentDescription: String,
  onClick: () -> Unit,
) {
  val palette = LocalRedesignPalette.current
  Box(
    modifier = Modifier
      .size(32.dp)
      .clip(RedesignShapes.iconBox)
      .background(if (active) palette.surahBadgeBg else palette.surfaceIcon)
      .border(
        width = RedesignDimens.hairline,
        color = if (active) palette.resumeCardBorder else palette.borderHairline,
        shape = RedesignShapes.iconBox,
      )
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (active) palette.goldBright else palette.textMuted,
      modifier = Modifier.size(16.dp),
    )
  }
}

private data class DhikrTopBarData(
  val categoryTitle: String,
  val progressText: String,
  val isBookmarked: Boolean,
)

@Composable
private fun DhikrCounterTopBar(
  data: DhikrTopBarData,
  palette: RedesignPalette,
  onToggleBookmark: (() -> Unit)?,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    RedesignCircleBackButton(onClick = onBack)
    Spacer(Modifier.width(RedesignDimens.sp10))
    Text(
      text = data.categoryTitle,
      style = RedesignType.readerTitle.copy(color = palette.textPrimary),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (onToggleBookmark != null) {
      Spacer(Modifier.width(RedesignDimens.sp6))
      MiniToolIconButton(
        icon = if (data.isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
        active = data.isBookmarked,
        contentDescription = "حفظ",
        onClick = onToggleBookmark,
      )
    }
    Spacer(Modifier.width(RedesignDimens.sp9))
    Text(
      text = data.progressText,
      style = RedesignType.rowTrailing.copy(color = palette.textFaint),
      maxLines = 1,
    )
  }
}

@Composable
private fun DirectionalLinearProgressBar(
  progress: Float,
  isRtl: Boolean,
  palette: RedesignPalette,
) {
  val clamped = progress.coerceIn(0f, 1f)
  Canvas(
    modifier = Modifier
      .fillMaxWidth()
      .height(1.5.dp),
  ) {
    val yCenter = size.height / 2f
    drawLine(
      color = palette.ringTrack,
      start = Offset(0f, yCenter),
      end = Offset(size.width, yCenter),
      strokeWidth = size.height,
    )
    if (isRtl) {
      drawLine(
        color = palette.goldBase,
        start = Offset(size.width, yCenter),
        end = Offset(size.width * (1f - clamped), yCenter),
        strokeWidth = size.height,
      )
    } else {
      drawLine(
        color = palette.goldBase,
        start = Offset(0f, yCenter),
        end = Offset(size.width * clamped, yCenter),
        strokeWidth = size.height,
      )
    }
  }
}

@Composable
private fun DhikrSourceLine(
  repeatLabel: String,
  sourceLabel: String,
  palette: RedesignPalette,
) {
  val annotated = buildAnnotatedString {
    withStyle(SpanStyle(color = palette.goldDim)) {
      append(repeatLabel)
    }
    if (sourceLabel.isNotBlank()) {
      withStyle(SpanStyle(color = palette.textMuted2)) {
        append(" • $sourceLabel")
      }
    }
  }
  Text(
    text = annotated,
    style = RedesignType.rowSubtitle.copy(color = palette.textMuted2),
    modifier = Modifier.fillMaxWidth(),
  )
}

private data class DhikrRingState(
  val doneRepeats: Int,
  val targetRepeats: Int,
  val progress: Float,
  val tapLabel: String,
)

@Composable
private fun DhikrCountingRing(
  ring: DhikrRingState,
  palette: RedesignPalette,
  onIncrement: () -> Unit,
) {
  val clamped = ring.progress.coerceIn(0f, 1f)
  Box(
    modifier = Modifier
      .size(216.dp)
      .clip(CircleShape)
      .clickable(onClick = onIncrement),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val ringRadius = 92.dp.toPx()
      val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
      val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

      drawCircle(
        color = palette.dhikrTrack,
        radius = ringRadius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx()),
      )

      val sweepAngle = 360f * clamped
      if (sweepAngle > 0f) {
        drawArc(
          color = palette.goldBase,
          startAngle = -90f,
          sweepAngle = sweepAngle,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(
            width = 3.5.dp.toPx(),
            cap = StrokeCap.Round,
          ),
        )
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
          text = "${ring.doneRepeats} / ${ring.targetRepeats}",
          style = RedesignType.dhikrCounter.copy(color = palette.textPrimary),
          maxLines = 1,
        )
      }
      Spacer(Modifier.height(RedesignDimens.sp4))
      Text(
        text = ring.tapLabel,
        style = RedesignType.rowSubtitle.copy(color = palette.goldDim),
        maxLines = 1,
      )
    }
  }
}

private data class DhikrNavRowState(
  val canGoPrev: Boolean,
  val canGoNext: Boolean,
  val prevLabel: String,
  val nextLabel: String,
)

private data class DhikrCapsuleSpec(
  val label: String,
  val icon: ImageVector,
  val iconLeading: Boolean,
  val enabled: Boolean,
)

@Composable
private fun DhikrNavigationRow(
  nav: DhikrNavRowState,
  palette: RedesignPalette,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    DhikrCapsuleButton(
      spec = DhikrCapsuleSpec(
        label = nav.prevLabel,
        icon = Icons.AutoMirrored.Outlined.ArrowBack,
        iconLeading = true,
        enabled = nav.canGoPrev,
      ),
      palette = palette,
      onClick = onPrevious,
    )
    DhikrCapsuleButton(
      spec = DhikrCapsuleSpec(
        label = nav.nextLabel,
        icon = Icons.AutoMirrored.Outlined.ArrowForward,
        iconLeading = false,
        enabled = nav.canGoNext,
      ),
      palette = palette,
      onClick = onNext,
    )
  }
}

@Composable
private fun DhikrCapsuleButton(
  spec: DhikrCapsuleSpec,
  palette: RedesignPalette,
  onClick: () -> Unit,
) {
  val contentColor = if (spec.enabled) palette.textBody else palette.textFaintest
  val borderColor = if (spec.enabled) palette.borderChip else palette.borderHairline

  Row(
    modifier = Modifier
      .clip(RedesignShapes.pill)
      .border(RedesignDimens.hairline, borderColor, RedesignShapes.pill)
      .clickable(enabled = spec.enabled, onClick = onClick)
      .padding(horizontal = RedesignDimens.sp13, vertical = RedesignDimens.sp7),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (spec.iconLeading) {
      Icon(
        imageVector = spec.icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(13.dp),
      )
      Spacer(Modifier.width(RedesignDimens.sp6))
    }
    Text(
      text = spec.label,
      style = RedesignType.chip.copy(color = contentColor),
      maxLines = 1,
    )
    if (!spec.iconLeading) {
      Spacer(Modifier.width(RedesignDimens.sp6))
      Icon(
        imageVector = spec.icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(13.dp),
      )
    }
  }
}
