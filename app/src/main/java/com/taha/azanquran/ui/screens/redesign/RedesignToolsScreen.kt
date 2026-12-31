@file:Suppress("MatchingDeclarationName")

package com.taha.azanquran.ui.screens.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignPillChip
import com.taha.azanquran.ui.components.RedesignScreenHeader
import com.taha.azanquran.ui.components.RedesignSkyBackdrop
import com.taha.azanquran.ui.components.RedesignStatusBar
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.theme.LocalRedesignPalette
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType

@Immutable
data class RedesignToolsUiState(
  val cityName: String,
  val hijriDateText: String,
  val currentPrayer: PrayerName?,
  val tools: List<RedesignToolItem>,
  val searchQuery: String = "",
  val selectedCategory: RedesignToolCategory = RedesignToolCategory.ALL,
  val isArabic: Boolean = true,
)

@Suppress("LongParameterList")
@Composable
fun RedesignToolsScreen(
  state: RedesignToolsUiState,
  onToolClick: (RedesignToolItem) -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  onLocationClick: () -> Unit,
  modifier: Modifier = Modifier,
  onSearchQueryChange: (String) -> Unit = {},
  onCategorySelected: (RedesignToolCategory) -> Unit = {},
) {
  val period = SkyPeriod.fromCurrentPrayer(state.currentPrayer)
  val totalCount = state.tools.size
  val filteredTools = remember(state.tools, state.selectedCategory, state.searchQuery) {
    RedesignToolsCatalog.filterTools(state.tools, state.selectedCategory, state.searchQuery)
  }
  val isFiltered = state.selectedCategory != RedesignToolCategory.ALL || state.searchQuery.isNotBlank()
  val trailingCountText = when {
    state.isArabic && isFiltered -> "${filteredTools.size} من $totalCount"
    state.isArabic -> "$totalCount أداة"
    isFiltered -> "${filteredTools.size} of $totalCount"
    else -> "$totalCount tools"
  }
  val visibleCategories = remember(state.selectedCategory) {
    if (state.selectedCategory == RedesignToolCategory.ALL) {
      RedesignToolsCatalog.sectionOrder
    } else {
      listOf(state.selectedCategory)
    }
  }
  val groupedTools = remember(filteredTools, visibleCategories) {
    visibleCategories.mapNotNull { cat ->
      val matching = filteredTools.filter { it.category == cat }
      if (matching.isNotEmpty()) cat to matching else null
    }
  }

  val palette = LocalRedesignPalette.current
  val layoutDir = if (state.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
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
            title = if (state.isArabic) "الأدوات" else "Tools",
            subtitle = if (state.isArabic) {
              "العبادة والعلم والخدمات وتخصيص التطبيق"
            } else {
              "Worship, knowledge, services & customization"
            },
            trailingText = trailingCountText,
          )

          Spacer(Modifier.height(RedesignDimens.sp10))

          ToolsSearchBar(
            query = state.searchQuery,
            isArabic = state.isArabic,
            onQueryChange = onSearchQueryChange,
          )

          Spacer(Modifier.height(RedesignDimens.sp9))

          ToolsCategoryRow(
            selected = state.selectedCategory,
            isArabic = state.isArabic,
            onSelect = onCategorySelected,
          )

          Spacer(Modifier.height(RedesignDimens.sp10))

          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
            contentPadding = PaddingValues(bottom = 36.dp),
          ) {
            if (groupedTools.isEmpty()) {
              item(key = "tools_empty") {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = if (state.isArabic) "لا توجد أدوات مطابقة للبحث" else "No matching tools found",
                    style = RedesignType.rowSubtitle.copy(
                      fontSize = 12.sp,
                      color = palette.textMuted,
                    ),
                    maxLines = 1,
                  )
                }
              }
            } else {
              groupedTools.forEach { (category, categoryTools) ->
                if (state.selectedCategory == RedesignToolCategory.ALL) {
                  item(key = "section_${category.key}") {
                    Text(
                      text = category.localizedLabel(state.isArabic),
                      style = RedesignType.settingsGroup.copy(color = palette.goldDim),
                      maxLines = 1,
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = RedesignDimens.sp4),
                    )
                  }
                }
                val rows = categoryTools.chunked(2)
                items(
                  items = rows,
                  key = { pair -> "row_${category.key}_${pair.joinToString("_") { it.id }}" },
                ) { pair ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp9),
                  ) {
                    pair.forEach { item ->
                      ToolGridCard(
                        item = item,
                        isArabic = state.isArabic,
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
private fun ToolsSearchBar(
  query: String,
  isArabic: Boolean,
  onQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(35.dp)
      .clip(RedesignShapes.pill)
      .background(palette.surfaceCard)
      .border(RedesignDimens.hairline, palette.borderField, RedesignShapes.pill)
      .padding(horizontal = RedesignDimens.sp13),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = Icons.Outlined.Search,
      contentDescription = null,
      tint = palette.textFaint,
      modifier = Modifier.size(13.dp),
    )
    Spacer(Modifier.width(RedesignDimens.sp7))
    Box(
      modifier = Modifier.weight(1f),
      contentAlignment = Alignment.CenterStart,
    ) {
      if (query.isEmpty()) {
        Text(
          text = if (isArabic) "ابحث عن أداة (الزكاة، الإذاعة، المساجد...)" else "Search tools...",
          style = RedesignType.tab.copy(color = palette.textFaint),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = RedesignType.settingsRowTitle.copy(color = palette.textBody),
        cursorBrush = SolidColor(palette.goldBright),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("redesign_tools_search"),
      )
    }
    if (query.isNotEmpty()) {
      Spacer(Modifier.width(RedesignDimens.sp6))
      Icon(
        imageVector = Icons.Outlined.Close,
        contentDescription = if (isArabic) "مسح البحث" else "Clear search",
        tint = palette.textFaint,
        modifier = Modifier
          .size(13.dp)
          .clickable { onQueryChange("") },
      )
    }
  }
}

@Composable
private fun ToolsCategoryRow(
  selected: RedesignToolCategory,
  isArabic: Boolean,
  onSelect: (RedesignToolCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp6),
  ) {
    RedesignToolCategory.entries.forEach { category ->
      RedesignPillChip(
        text = category.localizedLabel(isArabic),
        selected = selected == category,
        onClick = { onSelect(category) },
        modifier = Modifier.testTag("redesign_tools_category_${category.key}"),
      )
    }
  }
}

@Composable
private fun ToolGridCard(
  item: RedesignToolItem,
  isArabic: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Column(
    modifier = modifier
      .clip(RedesignShapes.card)
      .background(palette.surfaceCard)
      .border(RedesignDimens.hairline, palette.borderHairline, RedesignShapes.card)
      .clickable(onClick = onClick)
      .testTag(item.testTag)
      .padding(horizontal = RedesignDimens.sp11, vertical = RedesignDimens.sp11),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(RedesignShapes.iconBox)
          .background(palette.surfaceIcon),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = item.icon,
          contentDescription = null,
          tint = palette.goldDeco,
          modifier = Modifier.size(15.dp),
        )
      }
      if (!item.badge.isNullOrBlank()) {
        Box(
          modifier = Modifier
            .clip(RedesignShapes.pill)
            .background(palette.surahBadgeBg)
            .border(RedesignDimens.hairline, palette.resumeCardBorder, RedesignShapes.pill)
            .padding(horizontal = RedesignDimens.sp6, vertical = RedesignDimens.sp2),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = item.badge,
            style = RedesignType.chip.copy(
              fontSize = 8.sp,
              color = palette.goldBright,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    Spacer(Modifier.height(RedesignDimens.sp9))
    Text(
      text = item.localizedTitle(isArabic),
      style = RedesignType.rowTitle.copy(color = palette.textBody),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(RedesignDimens.sp2))
    Text(
      text = item.localizedSubtitle(isArabic),
      style = RedesignType.rowSubtitle.copy(color = palette.textMuted2),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
