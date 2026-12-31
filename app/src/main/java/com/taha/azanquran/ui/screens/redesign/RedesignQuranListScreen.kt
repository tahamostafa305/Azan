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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranJuzInfo
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.components.RedesignListRow
import com.taha.azanquran.ui.components.RedesignPillChip
import com.taha.azanquran.ui.components.RedesignResumeCard
import com.taha.azanquran.ui.components.RedesignScreenHeader
import com.taha.azanquran.ui.components.RedesignSkyBackdrop
import com.taha.azanquran.ui.components.RedesignStatusBar
import com.taha.azanquran.ui.components.RedesignSurahOctagonBadge
import com.taha.azanquran.ui.components.SkyPeriod
import com.taha.azanquran.ui.theme.LocalRedesignPalette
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
  val nameEn: String = nameAr,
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
  val isRtl: Boolean = true,
  val bookmarks: List<QuranBookmark> = emptyList(),
  val juzList: List<QuranJuzInfo> = QuranCatalog.juzIndex,
)

@Immutable
data class RedesignQuranListActions(
  val onSearchQueryChange: (String) -> Unit = {},
  val onSelectTab: (Int) -> Unit = {},
  val onResumeClick: () -> Unit = {},
  val onSelectSurah: (RedesignSurahItem) -> Unit = {},
  val onSelectDockTab: (RedesignDockTab) -> Unit = {},
  val onOpenLocation: () -> Unit = {},
  val onSelectJuz: ((QuranJuzInfo) -> Unit)? = null,
  val onSelectBookmark: ((QuranBookmark) -> Unit)? = null,
  val onDeleteBookmark: ((QuranBookmark) -> Unit)? = null,
  val onOpenFullScreenMushaf: (() -> Unit)? = null,
  val onOpenKhatmah: (() -> Unit)? = null,
)

/**
 * Quran surah/juz/bookmarks directory screen (`ui-redesign-v1`, Section 7.1).
 * Opens the full [FullScreenMushafScreen] (with Voice Coach, Audio, Tafsir, Hifz,
 * Bookmarks, Word-by-Word, Tajweed, and font size) for every Surah, Juz, Bookmark,
 * and Resume action.
 */
@Composable
fun RedesignQuranListScreen(
  state: RedesignQuranListUiState,
  actions: RedesignQuranListActions,
  modifier: Modifier = Modifier,
  miniPlayerSlot: (@Composable () -> Unit)? = null,
) {
  val palette = LocalRedesignPalette.current
  val layoutDir = if (state.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val tabs = if (state.isRtl) {
    listOf("السور", "الأجزاء", "المحفوظات")
  } else {
    listOf("Surahs", "Juz", "Bookmarks")
  }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(palette.backgroundBrush),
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
            title = if (state.isRtl) "المصحف" else "Quran",
            subtitle = if (state.isRtl) {
              "المصحف الكامل بالتسميع والصوت والتفسير والحفظ"
            } else {
              "Full Mushaf with recitation, audio, tafsir & hifz"
            },
            trailingText = if (state.isRtl) "${state.surahs.size} سورة" else "${state.surahs.size} surahs",
          )

          Spacer(Modifier.height(RedesignDimens.sp13))

          QuranSearchField(
            query = state.searchQuery,
            isRtl = state.isRtl,
            onQueryChange = actions.onSearchQueryChange,
          )

          Spacer(Modifier.height(RedesignDimens.sp10))

          RedesignResumeCard(
            eyebrow = if (state.isRtl) "متابعة القراءة" else "Continue Reading",
            title = state.resumeSurahName,
            subtitle = if (state.isRtl) {
              "الجزء ${state.resumeJuz} • الآية ${state.resumeAyah}"
            } else {
              "Juz ${state.resumeJuz} • Ayah ${state.resumeAyah}"
            },
            progress = state.resumeProgress,
            onClick = actions.onResumeClick,
          )

          if (actions.onOpenFullScreenMushaf != null || actions.onOpenKhatmah != null) {
            Spacer(Modifier.height(RedesignDimens.sp9))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp6),
            ) {
              if (actions.onOpenFullScreenMushaf != null) {
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RedesignShapes.pill)
                    .background(palette.surahBadgeBg)
                    .border(RedesignDimens.hairline, palette.resumeCardBorder, RedesignShapes.pill)
                    .clickable(onClick = actions.onOpenFullScreenMushaf)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("redesign_open_full_mushaf"),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.MenuBook,
                    contentDescription = null,
                    tint = palette.goldBright,
                    modifier = Modifier.size(13.dp),
                  )
                  Spacer(Modifier.width(5.dp))
                  Text(
                    text = if (state.isRtl) "المصحف الكامل" else "Full Mushaf",
                    style = RedesignType.chip.copy(color = palette.goldBright),
                    maxLines = 1,
                  )
                }
              }
              if (actions.onOpenKhatmah != null) {
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RedesignShapes.pill)
                    .background(palette.surfaceCard)
                    .border(RedesignDimens.hairline, palette.borderChip, RedesignShapes.pill)
                    .clickable(onClick = actions.onOpenKhatmah)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("redesign_open_khatmah"),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.goldDeco,
                    modifier = Modifier.size(13.dp),
                  )
                  Spacer(Modifier.width(5.dp))
                  Text(
                    text = if (state.isRtl) "ورد الختمة" else "Khatmah Wird",
                    style = RedesignType.chip.copy(color = palette.textBody),
                    maxLines = 1,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(RedesignDimens.sp15))

          QuranDirectoryTabs(
            tabs = tabs,
            activeTabIndex = state.activeTabIndex,
            onSelectTab = actions.onSelectTab,
          )

          QuranDirectoryList(
            state = state,
            actions = actions,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          )
        }

        if (miniPlayerSlot != null) {
          miniPlayerSlot()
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
  isRtl: Boolean,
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
          text = if (isRtl) "ابحث عن سورة" else "Search surah",
          style = RedesignType.tab.copy(color = palette.textFaint),
          maxLines = 1,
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
          .testTag("redesign_quran_search"),
      )
    }
    if (query.isNotEmpty()) {
      Spacer(Modifier.width(RedesignDimens.sp6))
      Icon(
        imageVector = Icons.Outlined.Close,
        contentDescription = if (isRtl) "مسح البحث" else "Clear search",
        tint = palette.textFaint,
        modifier = Modifier
          .size(13.dp)
          .clickable { onQueryChange("") },
      )
    }
  }
}

@Composable
private fun QuranDirectoryTabs(
  tabs: List<String>,
  activeTabIndex: Int,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(RedesignDimens.sp22),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEachIndexed { index, label ->
        val isActive = activeTabIndex == index
        val textColor = if (isActive) palette.goldBright else palette.textMuted
        val underlineColor = if (isActive) palette.goldBright else Color.Transparent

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
      color = palette.borderHairline,
    )
  }
}

@Composable
private fun QuranDirectoryList(
  state: RedesignQuranListUiState,
  actions: RedesignQuranListActions,
  modifier: Modifier = Modifier,
) {
  val palette = LocalRedesignPalette.current
  when (state.activeTabIndex) {
    // Tab 1: Full authentic 30 Juz index (QuranCatalog.juzIndex)
    1 -> {
      LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 36.dp),
      ) {
        items(state.juzList, key = { it.juzNumber }) { juz ->
          val title = if (state.isRtl) juz.arabicName else juz.englishName
          val surahMeta = QuranCatalog.surahByNumber(juz.startSurah)
          val surahName = if (state.isRtl) {
            surahMeta?.arabicName.orEmpty()
          } else {
            surahMeta?.englishName.orEmpty()
          }
          val subtitle = if (state.isRtl) {
            "$surahName • الآية ${juz.startAyah}"
          } else {
            "$surahName • Ayah ${juz.startAyah}"
          }
          RedesignListRow(
            title = title,
            subtitle = subtitle,
            trailingTop = if (state.isRtl) "صفحة ${juz.startPage}" else "p. ${juz.startPage}",
            leading = { RedesignSurahOctagonBadge(number = juz.juzNumber) },
            onClick = {
              if (actions.onSelectJuz != null) {
                actions.onSelectJuz.invoke(juz)
              } else {
                state.surahs.firstOrNull { it.number == juz.startSurah }?.let(actions.onSelectSurah)
              }
            },
          )
        }
      }
    }
    // Tab 2: Real ayah bookmarks with page/ayah number & delete action
    2 -> {
      if (state.bookmarks.isEmpty()) {
        Box(
          modifier = modifier,
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (state.isRtl) "لا توجد علامات مرجعية بعد" else "No bookmarks saved yet",
            style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
            maxLines = 1,
          )
        }
      } else {
        LazyColumn(
          modifier = modifier,
          contentPadding = PaddingValues(bottom = 36.dp),
        ) {
          items(state.bookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { bm ->
            val surahMeta = QuranCatalog.surahByNumber(bm.surahNumber)
            val title = if (state.isRtl) {
              ensureSingleSurahPrefix(surahMeta?.arabicName ?: bm.surahName)
            } else {
              surahMeta?.englishName ?: bm.surahName
            }
            val sub = if (state.isRtl) {
              "الآية ${bm.ayahNumber} • صفحة ${bm.pageNumber}"
            } else {
              "Ayah ${bm.ayahNumber} • p. ${bm.pageNumber}"
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  if (actions.onSelectBookmark != null) {
                    actions.onSelectBookmark.invoke(bm)
                  } else {
                    state.surahs.firstOrNull { it.number == bm.surahNumber }?.let(actions.onSelectSurah)
                  }
                }
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.Bookmark,
                contentDescription = null,
                tint = palette.goldBright,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(RedesignDimens.sp9))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = title,
                  style = RedesignType.rowTitle.copy(color = palette.textBody),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = sub,
                  style = RedesignType.rowSubtitle.copy(color = palette.textMuted2),
                  maxLines = 1,
                )
              }
              if (actions.onDeleteBookmark != null) {
                IconButton(onClick = { actions.onDeleteBookmark.invoke(bm) }) {
                  Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = if (state.isRtl) "حذف" else "Delete",
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            HorizontalDivider(thickness = RedesignDimens.hairline, color = palette.borderHairline)
          }
        }
      }
    }
    // Tab 0: Surahs directory
    else -> {
      if (state.surahs.isEmpty()) {
        Box(
          modifier = modifier,
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (state.isRtl) "لا توجد نتائج مطابقة" else "No matching surahs",
            style = RedesignType.rowSubtitle.copy(color = palette.textMuted),
            maxLines = 1,
          )
        }
      } else {
        LazyColumn(
          modifier = modifier,
          contentPadding = PaddingValues(bottom = 36.dp),
        ) {
          items(state.surahs, key = { it.number }) { surah ->
            val originLabel = when {
              state.isRtl && surah.isMakki -> "مكية"
              state.isRtl -> "مدنية"
              surah.isMakki -> "Meccan"
              else -> "Medinan"
            }
            val title = if (state.isRtl) ensureSingleSurahPrefix(surah.nameAr) else surah.nameEn
            val subtitle = if (state.isRtl) {
              "$originLabel • ${formatArabicAyahCount(surah.ayahCount)}"
            } else {
              "$originLabel • ${surah.ayahCount} ayahs"
            }
            RedesignListRow(
              title = title,
              subtitle = subtitle,
              trailingTop = if (state.isRtl) "صفحة ${surah.startPage}" else "p. ${surah.startPage}",
              leading = { RedesignSurahOctagonBadge(number = surah.number) },
              onClick = { actions.onSelectSurah(surah) },
            )
          }
        }
      }
    }
  }
}
