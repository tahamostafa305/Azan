package com.taha.azanquran.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors

/**
 * Lightweight, scroll-state-driven scroll-to-top button designed to be paired with
 * `rememberLazyListState()` + `derivedStateOf` so high-frequency scroll ticks never
 * trigger unnecessary parent recompositions.
 */
@Composable
fun TahaScrollToTopButton(
  visible: Boolean,
  onClick: () -> Unit,
  contentDescription: String,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTahaPaletteColors.current
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn() + scaleIn(initialScale = 0.85f),
    exit = fadeOut() + scaleOut(targetScale = 0.85f),
    modifier = modifier,
  ) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      border = BorderStroke(1.2.dp, palette.goldAccent.copy(alpha = 0.55f)),
      shadowElevation = 6.dp,
      modifier = Modifier
        .size(48.dp)
        .minimumInteractiveComponentSize()
        .testTag(testTag),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Default.KeyboardArrowUp,
          contentDescription = contentDescription,
          tint = palette.goldAccent,
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }
}
