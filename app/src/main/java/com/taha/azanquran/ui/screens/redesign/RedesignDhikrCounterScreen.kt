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
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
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
  modifier: Modifier = Modifier,
) {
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

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(
      modifier = modifier
        .fillMaxSize()
        .background(RedesignColors.backgroundBrush),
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
          categoryTitle = state.categoryTitle,
          progressText = "$displayIndex من ${state.totalCount}",
          onBack = onBack,
        )

        Spacer(Modifier.height(RedesignDimens.sp10))

        RtlLinearProgressBar(progress = listProgress)

        Spacer(Modifier.height(RedesignDimens.sp23))

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
        ) {
          Text(
            text = state.dhikrText,
            style = RedesignType.dhikrText,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(Modifier.height(RedesignDimens.sp11))

          DhikrSourceLine(
            repeatLabel = state.repeatLabel,
            sourceLabel = state.sourceLabel,
          )
        }

        Spacer(Modifier.weight(1f))

        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          DhikrCountingRing(
            doneRepeats = state.doneRepeats,
            targetRepeats = state.targetRepeats,
            progress = repeatProgress,
            onIncrement = onIncrement,
          )
        }

        Spacer(Modifier.height(RedesignDimens.sp9))

        Text(
          text = "أكملت ${state.doneRepeats} من ${state.targetRepeats} — اضغط الدائرة عند كل مرة",
          style = RedesignType.rowTrailing,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(RedesignDimens.sp15))

        DhikrNavigationRow(
          canGoPrev = canGoPrev,
          canGoNext = canGoNext,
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
private fun DhikrCounterTopBar(
  categoryTitle: String,
  progressText: String,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    RedesignCircleBackButton(onClick = onBack)
    Spacer(Modifier.width(RedesignDimens.sp10))
    Text(
      text = categoryTitle,
      style = RedesignType.readerTitle,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Spacer(Modifier.width(RedesignDimens.sp10))
    Text(
      text = progressText,
      style = RedesignType.rowTrailing,
      maxLines = 1,
    )
  }
}

@Composable
private fun RtlLinearProgressBar(progress: Float) {
  val clamped = progress.coerceIn(0f, 1f)
  Canvas(
    modifier = Modifier
      .fillMaxWidth()
      .height(1.5.dp),
  ) {
    val yCenter = size.height / 2f
    drawLine(
      color = RedesignColors.ringTrack,
      start = Offset(0f, yCenter),
      end = Offset(size.width, yCenter),
      strokeWidth = size.height,
    )
    drawLine(
      color = RedesignColors.goldBase,
      start = Offset(size.width, yCenter),
      end = Offset(size.width * (1f - clamped), yCenter),
      strokeWidth = size.height,
    )
  }
}

@Composable
private fun DhikrSourceLine(
  repeatLabel: String,
  sourceLabel: String,
) {
  val annotated = buildAnnotatedString {
    withStyle(SpanStyle(color = RedesignColors.goldDim)) {
      append(repeatLabel)
    }
    if (sourceLabel.isNotBlank()) {
      withStyle(SpanStyle(color = RedesignColors.textMuted2)) {
        append(" • $sourceLabel")
      }
    }
  }
  Text(
    text = annotated,
    style = RedesignType.rowSubtitle,
    modifier = Modifier.fillMaxWidth(),
  )
}

@Composable
private fun DhikrCountingRing(
  doneRepeats: Int,
  targetRepeats: Int,
  progress: Float,
  onIncrement: () -> Unit,
) {
  val clamped = progress.coerceIn(0f, 1f)
  Box(
    modifier = Modifier
      .size(233.dp)
      .clip(CircleShape)
      .clickable(onClick = onIncrement),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val ringRadius = 97.dp.toPx()
      val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
      val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

      drawCircle(
        color = RedesignColors.dhikrTrack,
        radius = ringRadius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx()),
      )

      val sweepAngle = 360f * clamped
      if (sweepAngle > 0f) {
        drawArc(
          color = RedesignColors.goldBase,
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
          text = "$doneRepeats / $targetRepeats",
          style = RedesignType.dhikrCounter,
          maxLines = 1,
        )
      }
      Spacer(Modifier.height(RedesignDimens.sp4))
      Text(
        text = "اضغط للعدّ",
        style = RedesignType.rowSubtitle.copy(color = RedesignColors.goldDim),
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun DhikrNavigationRow(
  canGoPrev: Boolean,
  canGoNext: Boolean,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    DhikrCapsuleButton(
      label = "السابق",
      icon = Icons.AutoMirrored.Outlined.ArrowBack,
      iconLeading = true,
      enabled = canGoPrev,
      onClick = onPrevious,
    )
    DhikrCapsuleButton(
      label = "التالي",
      icon = Icons.AutoMirrored.Outlined.ArrowForward,
      iconLeading = false,
      enabled = canGoNext,
      onClick = onNext,
    )
  }
}

@Composable
private fun DhikrCapsuleButton(
  label: String,
  icon: ImageVector,
  iconLeading: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  val contentColor = if (enabled) {
    RedesignColors.textBody
  } else {
    RedesignColors.textFaintest
  }
  val borderColor = if (enabled) {
    RedesignColors.borderChip
  } else {
    RedesignColors.borderHairline
  }

  Row(
    modifier = Modifier
      .clip(RedesignShapes.pill)
      .border(RedesignDimens.hairline, borderColor, RedesignShapes.pill)
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = RedesignDimens.sp13, vertical = RedesignDimens.sp7),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (iconLeading) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(13.dp),
      )
      Spacer(Modifier.width(RedesignDimens.sp6))
    }
    Text(
      text = label,
      style = RedesignType.chip.copy(color = contentColor),
      maxLines = 1,
    )
    if (!iconLeading) {
      Spacer(Modifier.width(RedesignDimens.sp6))
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(13.dp),
      )
    }
  }
}
