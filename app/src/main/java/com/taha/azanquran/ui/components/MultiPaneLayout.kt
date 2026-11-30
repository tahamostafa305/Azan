package com.taha.azanquran.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Adaptive layout mode derived dynamically from the container's available width
 * so phones, split-screen multi-window, foldables, and tablets adapt smoothly.
 */
enum class AdaptivePaneMode {
  SINGLE_COLUMN,
  TWO_PANE,
}

data class AdaptiveLayoutSpec(
  val availableWidth: Dp,
  val availableHeight: Dp,
  val mode: AdaptivePaneMode,
) {
  val isTwoPane: Boolean get() = mode == AdaptivePaneMode.TWO_PANE
}

/**
 * Reusable container-aware responsive layout for Azan.
 *
 * Automatically switches between:
 * - [AdaptivePaneMode.SINGLE_COLUMN] on compact phone widths (`< twoPaneBreakpoint`)
 * - [AdaptivePaneMode.TWO_PANE] side-by-side layout on tablets and unfolded foldables (`>= twoPaneBreakpoint`)
 */
@Composable
fun MultiPaneLayout(
  modifier: Modifier = Modifier,
  twoPaneBreakpoint: Dp = 600.dp,
  maxTwoPaneWidth: Dp = 1140.dp,
  maxSingleColumnWidth: Dp = 680.dp,
  primaryWeight: Float = 0.48f,
  secondaryWeight: Float = 0.52f,
  paneSpacing: Dp = 16.dp,
  twoPaneHorizontalPadding: Dp = 20.dp,
  twoPaneVerticalPadding: Dp = 14.dp,
  showPaneDivider: Boolean = false,
  twoPaneVerticalAlignment: Alignment.Vertical = Alignment.Top,
  header: (@Composable (AdaptiveLayoutSpec) -> Unit)? = null,
  primaryPane: @Composable (Modifier) -> Unit,
  secondaryPane: @Composable (Modifier) -> Unit,
  singleColumnContent: (@Composable (Modifier) -> Unit)? = null,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val paneMode = if (maxWidth >= twoPaneBreakpoint) {
      AdaptivePaneMode.TWO_PANE
    } else {
      AdaptivePaneMode.SINGLE_COLUMN
    }
    val spec = AdaptiveLayoutSpec(
      availableWidth = maxWidth,
      availableHeight = maxHeight,
      mode = paneMode,
    )

    if (spec.isTwoPane) {
      Column(
        modifier = Modifier
          .widthIn(max = maxTwoPaneWidth)
          .fillMaxSize()
          .padding(horizontal = twoPaneHorizontalPadding, vertical = twoPaneVerticalPadding)
          .testTag("multi_pane_two_pane_container"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        header?.invoke(spec)

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .testTag("multi_pane_two_pane_row"),
          horizontalArrangement = Arrangement.spacedBy(paneSpacing),
          verticalAlignment = twoPaneVerticalAlignment,
        ) {
          primaryPane(
            Modifier
              .weight(primaryWeight)
              .let {
                if (twoPaneVerticalAlignment == Alignment.Top) it.fillMaxHeight() else it
              }
          )

          if (showPaneDivider) {
            VerticalDivider(
              modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 8.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )
          }

          secondaryPane(
            Modifier
              .weight(secondaryWeight)
              .let {
                if (twoPaneVerticalAlignment == Alignment.Top) it.fillMaxHeight() else it
              }
          )
        }
      }
    } else {
      if (singleColumnContent != null) {
        Box(
          modifier = Modifier
            .widthIn(max = maxSingleColumnWidth)
            .fillMaxSize()
            .testTag("multi_pane_single_column"),
        ) {
          singleColumnContent(Modifier.fillMaxSize())
        }
      } else {
        Column(
          modifier = Modifier
            .widthIn(max = maxSingleColumnWidth)
            .fillMaxSize()
            .testTag("multi_pane_single_column"),
        ) {
          header?.invoke(spec)
          primaryPane(Modifier.fillMaxWidth())
          secondaryPane(Modifier.fillMaxWidth())
        }
      }
    }
  }
}

/**
 * List-Detail canonical specialization of [MultiPaneLayout] for master-detail navigation
 * (e.g., Qur'an Surahs & Juz' directory alongside the Mushaf reader, or Traveler city picker & schedule).
 *
 * - Phones (`< twoPaneBreakpoint`): displays either the single-column list OR the selected detail view.
 * - Tablets & Foldables (`>= twoPaneBreakpoint`): displays both list and detail side-by-side simultaneously.
 */
@Composable
fun ListDetailMultiPaneLayout(
  hasDetailSelection: Boolean,
  modifier: Modifier = Modifier,
  twoPaneBreakpoint: Dp = 600.dp,
  maxTwoPaneWidth: Dp = 1200.dp,
  maxSingleColumnWidth: Dp = 720.dp,
  listWeight: Float = 0.42f,
  detailWeight: Float = 0.58f,
  paneSpacing: Dp = 14.dp,
  listPane: @Composable (paneModifier: Modifier) -> Unit,
  detailPane: @Composable (paneModifier: Modifier, isTwoPane: Boolean) -> Unit,
  emptyDetailPane: @Composable (paneModifier: Modifier) -> Unit,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isTwoPane = maxWidth >= twoPaneBreakpoint

    if (isTwoPane) {
      Row(
        modifier = Modifier
          .widthIn(max = maxTwoPaneWidth)
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 8.dp)
          .testTag("multi_pane_two_pane_row"),
        horizontalArrangement = Arrangement.spacedBy(paneSpacing),
      ) {
        Box(
          modifier = Modifier
            .weight(listWeight)
            .fillMaxHeight()
            .testTag("multi_pane_list_pane"),
        ) {
          listPane(Modifier.fillMaxSize())
        }

        VerticalDivider(
          modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 8.dp),
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        Box(
          modifier = Modifier
            .weight(detailWeight)
            .fillMaxHeight()
            .testTag("multi_pane_detail_pane"),
        ) {
          if (hasDetailSelection) {
            detailPane(Modifier.fillMaxSize(), true)
          } else {
            emptyDetailPane(Modifier.fillMaxSize())
          }
        }
      }
    } else {
      Box(
        modifier = Modifier
          .widthIn(max = maxSingleColumnWidth)
          .fillMaxSize()
          .testTag("multi_pane_single_column"),
      ) {
        AnimatedContent(
          targetState = hasDetailSelection,
          transitionSpec = {
            fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
          },
          label = "singleColumnListDetailTransition",
        ) { showDetail ->
          if (showDetail) {
            detailPane(Modifier.fillMaxSize(), false)
          } else {
            listPane(Modifier.fillMaxSize())
          }
        }
      }
    }
  }
}
