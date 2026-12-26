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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignScreenHeader
import com.taha.azanquran.ui.components.RedesignSkyBackdrop
import com.taha.azanquran.ui.components.RedesignStatusBar
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType

@Immutable
data class RedesignToolItem(
  val id: String,
  val titleAr: String,
  val subtitleAr: String,
  val icon: ImageVector,
)

@Immutable
data class RedesignToolsUiState(
  val cityName: String,
  val hijriDateText: String,
  val currentPrayer: PrayerName?,
  val tools: List<RedesignToolItem>,
)

@Composable
fun RedesignToolsScreen(
  state: RedesignToolsUiState,
  onToolClick: (RedesignToolItem) -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onLocationClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val period = SkyPeriod.fromCurrentPrayer(state.currentPrayer)
  val rows = state.tools.chunked(2)

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(RedesignColors.backgroundBrush),
    ) {
      RedesignSkyBackdrop(
        period = period,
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
            cityName = state.cityName,
            hijriDateText = state.hijriDateText,
            onLocationClick = onLocationClick,
          )

          Spacer(Modifier.height(RedesignDimens.headerTopGap))

          RedesignScreenHeader(
            title = "الأدوات",
            subtitle = "المسبحة والتقويم والمساجد والإذاعة ومكتبة الحديث",
          )

          Spacer(Modifier.height(RedesignDimens.sp13))

          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
            contentPadding = PaddingValues(bottom = 36.dp),
          ) {
            items(rows) { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
              ) {
                pair.forEach { item ->
                  ToolGridCard(
                    item = item,
                    onClick = { onToolClick(item) },
                    modifier = Modifier.weight(1f),
                  )
                }
                if (pair.size == 1) {
                  Spacer(Modifier.weight(1f))
                }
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
private fun ToolGridCard(
  item: RedesignToolItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RedesignShapes.card)
      .background(RedesignColors.surfaceCard)
      .border(RedesignDimens.hairline, RedesignColors.borderHairline, RedesignShapes.card)
      .clickable(onClick = onClick)
      .padding(horizontal = RedesignDimens.sp11, vertical = RedesignDimens.sp11),
  ) {
    Box(
      modifier = Modifier
        .size(28.dp)
        .clip(RedesignShapes.iconBox)
        .background(RedesignColors.surfaceIcon),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = item.icon,
        contentDescription = null,
        tint = RedesignColors.goldDeco,
        modifier = Modifier.size(15.dp),
      )
    }
    Spacer(Modifier.height(RedesignDimens.sp9))
    Text(
      text = item.titleAr,
      style = RedesignType.rowTitle,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(RedesignDimens.sp2))
    Text(
      text = item.subtitleAr,
      style = RedesignType.rowSubtitle,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
