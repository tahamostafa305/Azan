package com.taha.azanquran.ui.screens.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignListRow
import com.taha.azanquran.ui.components.RedesignResumeCard
import com.taha.azanquran.ui.components.RedesignScreenHeader
import com.taha.azanquran.ui.components.RedesignSkyBackdrop
import com.taha.azanquran.ui.components.RedesignStatusBar
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType

@Immutable
data class RedesignAthkarCategoryItem(
  val id: String,
  val titleAr: String,
  val subtitleAr: String,
  val icon: ImageVector,
)

@Immutable
data class RedesignAthkarListUiState(
  val cityName: String,
  val hijriDateText: String,
  val currentPrayer: PrayerName?,
  val activeTabIndex: Int,
  val resumeTitle: String,
  val resumeDone: Int,
  val resumeTotal: Int,
  val categories: List<RedesignAthkarCategoryItem>,
)

private val ATHKAR_TABS = listOf("الأذكار", "التسبيح", "المحفوظات")

@Suppress("LongParameterList")
@Composable
fun RedesignAthkarListScreen(
  state: RedesignAthkarListUiState,
  onResumeClick: () -> Unit,
  onSelectTab: (Int) -> Unit,
  onCategoryClick: (RedesignAthkarCategoryItem) -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onLocationClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val period = SkyPeriod.fromCurrentPrayer(state.currentPrayer)
  val resumeProgress = if (state.resumeTotal > 0) {
    state.resumeDone.toFloat() / state.resumeTotal.toFloat()
  } else {
    0f
  }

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
            .padding(
              horizontal = RedesignDimens.screenPadHorizontal,
              vertical = RedesignDimens.screenPadTop,
            ),
        ) {
          RedesignStatusBar(
            cityName = state.cityName,
            hijriDateText = state.hijriDateText,
            onLocationClick = onLocationClick,
          )

          Spacer(Modifier.height(RedesignDimens.sp17))

          RedesignScreenHeader(
            title = "الأذكار",
            subtitle = "حصن يومك بالذكر، وتابع وردك من حيث توقفت",
            trailingText = "أذكار الصباح والمساء",
          )

          Spacer(Modifier.height(RedesignDimens.sp13))

          RedesignResumeCard(
            eyebrow = "ورد اليوم",
            title = state.resumeTitle,
            subtitle = "${state.resumeDone} من ${state.resumeTotal} ذكراً",
            progress = resumeProgress,
            onClick = onResumeClick,
          )

          Spacer(Modifier.height(RedesignDimens.sp17))

          AthkarTabStrip(
            tabs = ATHKAR_TABS,
            activeTabIndex = state.activeTabIndex,
            onSelectTab = onSelectTab,
          )

          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            contentPadding = PaddingValues(top = RedesignDimens.sp4, bottom = 36.dp),
          ) {
            items(
              items = state.categories,
              key = { it.id },
            ) { category ->
              RedesignListRow(
                title = category.titleAr,
                subtitle = category.subtitleAr,
                leading = {
                  CategoryIconBox(icon = category.icon)
                },
                showChevron = true,
                onClick = { onCategoryClick(category) },
              )
            }
          }
        }

        RedesignBottomBar(
          activeTab = RedesignDockTab.ATHKAR,
          onSelectTab = onSelectDockTab,
        )
      }
    }
  }
}

@Composable
private fun AthkarTabStrip(
  tabs: List<String>,
  activeTabIndex: Int,
  onSelectTab: (Int) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp22),
      verticalAlignment = Alignment.Bottom,
    ) {
      tabs.forEachIndexed { index, label ->
        val isActive = index == activeTabIndex
        val textColor = if (isActive) {
          RedesignColors.goldBright
        } else {
          RedesignColors.textMuted
        }
        Column(
          modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable { onSelectTab(index) },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = label,
            style = RedesignType.tab.copy(color = textColor),
            maxLines = 1,
          )
          Spacer(Modifier.height(RedesignDimens.sp6))
          if (isActive) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(RedesignDimens.hairline)
                .background(RedesignColors.goldBright),
            )
          } else {
            Spacer(Modifier.height(RedesignDimens.hairline))
          }
        }
      }
    }
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = RedesignColors.borderHairline,
    )
  }
}

@Composable
private fun CategoryIconBox(icon: ImageVector) {
  Box(
    modifier = Modifier
      .size(26.dp)
      .clip(RedesignShapes.iconBox)
      .background(RedesignColors.surfaceIcon),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = RedesignColors.goldDeco,
      modifier = Modifier.size(13.dp),
    )
  }
}
