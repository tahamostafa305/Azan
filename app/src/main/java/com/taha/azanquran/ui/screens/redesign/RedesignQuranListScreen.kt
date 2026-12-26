package com.taha.azanquran.ui.screens.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import com.taha.azanquran.ui.components.RedesignSurahOctagonBadge
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType
import com.taha.azanquran.ui.theme.ensureSingleSurahPrefix
import com.taha.azanquran.ui.theme.formatArabicAyahCount

@Immutable
data class RedesignSurahItem(
  val number: Int,
  val nameAr: String,
  val isMakki: Boolean,
  val ayahCount: Int,
  val startPage: Int,
  val juz: Int,
)

@Immutable
data class RedesignQuranListUiState(
  val cityName: String,
  val hijriDateText: String,
  val currentPrayer: PrayerName?,
  val searchQuery: String,
  val activeTabIndex: Int,
  val resumeSurahName: String,
  val resumeJuz: Int,
  val resumeAyah: Int,
  val resumeProgress: Float,
  val surahs: List<RedesignSurahItem>,
)

@Immutable
data class RedesignQuranListActions(
  val onSearchQueryChange: (String) -> Unit = {},
  val onSelectTab: (Int) -> Unit = {},
  val onResumeClick: () -> Unit = {},
  val onSelectSurah: (RedesignSurahItem) -> Unit = {},
  val onSelectDockTab: (RedesignDockTab) -> Unit = {},
  val onOpenLocation: () -> Unit = {},
)

private val QURAN_TABS = listOf("السور", "الأجزاء", "المحفوظات")

/**
 * Quran surah/juz/bookmarks directory screen (`ui-redesign-v1`, Section 7.1).
 */
@Composable
fun RedesignQuranListScreen(
  state: RedesignQuranListUiState,
  actions: RedesignQuranListActions,
  modifier: Modifier = Modifier,
) {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(RedesignColors.backgroundBrush),
    ) {
      RedesignSkyBackdrop(
        period = SkyPeriod.fromCurrentPrayer(state.currentPrayer),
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
            onLocationClick = actions.onOpenLocation,
          )

          Spacer(Modifier.height(RedesignDimens.sp17))

          RedesignScreenHeader(
            title = "المصحف",
            subtitle = "اقرأ وردك وتابع من حيث توقفت",
            trailingText = "${state.surahs.size} سورة",
          )

          Spacer(Modifier.height(RedesignDimens.sp13))

          QuranSearchField(
            query = state.searchQuery,
            onQueryChange = actions.onSearchQueryChange,
          )

          Spacer(Modifier.height(RedesignDimens.sp13))

          RedesignResumeCard(
            eyebrow = "متابعة القراءة",
            title = state.resumeSurahName,
            subtitle = "الجزء ${state.resumeJuz} • الآية ${state.resumeAyah}",
            progress = state.resumeProgress,
            onClick = actions.onResumeClick,
          )

          Spacer(Modifier.height(RedesignDimens.sp17))

          QuranDirectoryTabs(
            activeTabIndex = state.activeTabIndex,
            onSelectTab = actions.onSelectTab,
          )

          QuranDirectoryList(
            surahs = state.surahs,
            activeTabIndex = state.activeTabIndex,
            onSelectSurah = actions.onSelectSurah,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          )
        }

        RedesignBottomBar(
          activeTab = RedesignDockTab.QURAN,
          onSelectTab = actions.onSelectDockTab,
        )
      }
    }
  }
}

@Composable
private fun QuranSearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(35.dp)
      .clip(RedesignShapes.pill)
      .background(RedesignColors.surfaceCard)
      .border(RedesignDimens.hairline, RedesignColors.borderField, RedesignShapes.pill)
      .padding(horizontal = RedesignDimens.sp13),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = Icons.Outlined.Search,
      contentDescription = null,
      tint = RedesignColors.textFaint,
      modifier = Modifier.size(13.dp),
    )
    Spacer(Modifier.width(RedesignDimens.sp7))
    Box(
      modifier = Modifier.weight(1f),
      contentAlignment = Alignment.CenterStart,
    ) {
      if (query.isEmpty()) {
        Text(
          text = "ابحث عن سورة أو آية",
          style = RedesignType.tab.copy(color = RedesignColors.textFaint),
          maxLines = 1,
        )
      }
      BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = RedesignType.settingsRowTitle.copy(color = RedesignColors.textBody),
        cursorBrush = SolidColor(RedesignColors.goldBright),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("redesign_quran_search"),
      )
    }
    if (query.isNotEmpty()) {
      Spacer(Modifier.width(RedesignDimens.sp6))
      Icon(
        imageVector = Icons.Outlined.Close,
        contentDescription = "مسح البحث",
        tint = RedesignColors.textFaint,
        modifier = Modifier
          .size(13.dp)
          .clickable { onQueryChange("") },
      )
    }
  }
}

@Composable
private fun QuranDirectoryTabs(
  activeTabIndex: Int,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp22),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      QURAN_TABS.forEachIndexed { index, label ->
        val isActive = activeTabIndex == index
        val textColor = if (isActive) RedesignColors.goldBright else RedesignColors.textMuted
        val underlineColor = if (isActive) RedesignColors.goldBright else Color.Transparent

        Column(
          modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable { onSelectTab(index) }
            .testTag("redesign_quran_tab_$index"),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = label,
            style = RedesignType.tab.copy(color = textColor),
            maxLines = 1,
          )
          Spacer(Modifier.height(RedesignDimens.sp7))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(RedesignDimens.hairline)
              .background(underlineColor),
          )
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
private fun QuranDirectoryList(
  surahs: List<RedesignSurahItem>,
  activeTabIndex: Int,
  onSelectSurah: (RedesignSurahItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val juzGroups = remember(surahs, activeTabIndex) {
    if (activeTabIndex == 1) {
      surahs.groupBy { it.juz }.toSortedMap().entries.toList()
    } else {
      emptyList()
    }
  }

  if (surahs.isEmpty()) {
    Box(
      modifier = modifier,
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = if (activeTabIndex == 2) "لا توجد محفوظات بعد" else "لا توجد نتائج مطابقة",
        style = RedesignType.rowSubtitle.copy(color = RedesignColors.textMuted),
        maxLines = 1,
      )
    }
    return
  }

  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(bottom = 36.dp),
  ) {
    if (activeTabIndex == 1) {
      items(juzGroups, key = { it.key }) { (juzNumber, itemsInJuz) ->
        val firstSurah = itemsInJuz.first()
        val lastSurah = itemsInJuz.last()
        val rangeLabel = if (firstSurah.number == lastSurah.number) {
          ensureSingleSurahPrefix(firstSurah.nameAr)
        } else {
          "من ${firstSurah.nameAr} إلى ${lastSurah.nameAr}"
        }
        RedesignListRow(
          title = "الجزء $juzNumber",
          subtitle = rangeLabel,
          trailingTop = "صفحة ${firstSurah.startPage}",
          leading = { RedesignSurahOctagonBadge(number = juzNumber) },
          onClick = { onSelectSurah(firstSurah) },
        )
      }
    } else {
      items(surahs, key = { it.number }) { surah ->
        val originLabel = if (surah.isMakki) "مكية" else "مدنية"
        RedesignListRow(
          title = ensureSingleSurahPrefix(surah.nameAr),
          subtitle = "$originLabel • ${formatArabicAyahCount(surah.ayahCount)}",
          trailingTop = "صفحة ${surah.startPage}",
          leading = { RedesignSurahOctagonBadge(number = surah.number) },
          onClick = { onSelectSurah(surah) },
        )
      }
    }
  }
}
