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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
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
import com.taha.azanquran.ui.theme.LocalRedesignPalette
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
data class RedesignSavedDhikrItem(
  val id: String,
  val title: String,
  val reference: String,
  val categoryId: String,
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
  val savedItems: List<RedesignSavedDhikrItem> = emptyList(),
  val isRtl: Boolean = true,
)

@Suppress("LongParameterList")
@Composable
fun RedesignAthkarListScreen(
  state: RedesignAthkarListUiState,
  onResumeClick: () -> Unit,
  onSelectTab: (Int) -> Unit,
  onCategoryClick: (RedesignAthkarCategoryItem) -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onSavedItemClick: (RedesignSavedDhikrItem) -> Unit = {},
  onLocationClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  val layoutDir = if (state.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val period = SkyPeriod.fromCurrentPrayer(state.currentPrayer)
  val resumeProgress = if (state.resumeTotal > 0) {
    state.resumeDone.toFloat() / state.resumeTotal.toFloat()
  } else {
    0f
  }
  val tabs = if (state.isRtl) {
    listOf("الأذكار", "التسبيح", "المحفوظات")
  } else {
    listOf("Athkar", "Tasbih", "Saved")
  }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(palette.backgroundBrush),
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
            title = if (state.isRtl) "الأذكار" else "Athkar",
            subtitle = if (state.isRtl) {
              "حصن المسلم يومك بالذكر، وتابع وردك من حيث توقفت"
            } else {
              "Authentic Hisn al-Muslim supplications & daily tasbih"
            },
            trailingText = if (state.isRtl) "حصن المسلم" else "Hisn al-Muslim",
          )

          Spacer(Modifier.height(RedesignDimens.sp13))

          RedesignResumeCard(
            eyebrow = if (state.isRtl) "ورد اليوم" else "Daily Wird",
            title = state.resumeTitle,
            subtitle = if (state.isRtl) {
              "${state.resumeDone} من ${state.resumeTotal} ذكراً"
            } else {
              "${state.resumeDone} of ${state.resumeTotal}"
            },
            progress = resumeProgress,
            onClick = onResumeClick,
          )

          Spacer(Modifier.height(RedesignDimens.sp17))

          AthkarTabStrip(
            tabs = tabs,
            activeTabIndex = state.activeTabIndex,
            onSelectTab = onSelectTab,
          )

          if (state.activeTabIndex == 2) {
            if (state.savedItems.isEmpty()) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (state.isRtl) {
                    "لا توجد أذكار محفوظة بعد — اضغط أيقونة الحفظ داخل الذكر"
                  } else {
                    "No saved athkar yet — tap bookmark inside any supplication"
                  },
                  style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                contentPadding = PaddingValues(top = RedesignDimens.sp4, bottom = 36.dp),
              ) {
                items(
                  items = state.savedItems,
                  key = { it.id },
                ) { saved ->
                  RedesignListRow(
                    title = saved.title,
                    subtitle = saved.reference,
                    leading = { CategoryIconBox(icon = Icons.Outlined.Bookmark) },
                    showChevron = true,
                    onClick = { onSavedItemClick(saved) },
                  )
                }
              }
            }
          } else {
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
                  leading = { CategoryIconBox(icon = category.icon) },
                  showChevron = true,
                  onClick = { onCategoryClick(category) },
                )
              }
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
  val palette = LocalRedesignPalette.current
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp22),
      verticalAlignment = Alignment.Bottom,
    ) {
      tabs.forEachIndexed { index, label ->
        val isActive = index == activeTabIndex
        val textColor = if (isActive) palette.goldBright else palette.textMuted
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
                .background(palette.goldBright),
            )
          } else {
            Spacer(Modifier.height(RedesignDimens.hairline))
          }
        }
      }
    }
    HorizontalDivider(
      thickness = RedesignDimens.hairline,
      color = palette.borderHairline,
    )
  }
}

@Composable
private fun CategoryIconBox(icon: ImageVector) {
  val palette = LocalRedesignPalette.current
  Box(
    modifier = Modifier
      .size(28.dp)
      .clip(RedesignShapes.iconBox)
      .background(palette.surfaceIcon),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = palette.goldDeco,
      modifier = Modifier.size(14.dp),
    )
  }
}
