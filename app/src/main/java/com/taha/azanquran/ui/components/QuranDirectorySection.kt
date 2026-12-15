package com.taha.azanquran.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranJuzInfo
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.ui.theme.AmiriFontFamily
import com.taha.azanquran.data.local.HifzProgressEntity
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import com.taha.azanquran.ui.viewmodel.QuranUiState

@Composable
fun SurahDirectoryContent(
  uiState: QuranUiState,
  onSearchChange: (String) -> Unit,
  onOpenSurah: (Int, Int?) -> Unit,
  onOpenJuz: (QuranJuzInfo) -> Unit,
  onSelectReciter: (QuranReciter) -> Unit,
  onSelectDirectoryTab: (Int) -> Unit,
  onOpenFullScreenMushaf: (Int?) -> Unit = {},
  language: AppLanguage = AppLanguage.EN,
  onSelectKhatmahDailyGoal: (Int) -> Unit = {},
  onContinueKhatmahWird: (Int) -> Unit = { onOpenFullScreenMushaf(it) },
  onLogKhatmahPageRead: () -> Unit = {},
  onStartNewKhatmah: () -> Unit = {},
  onOpenDuaaKhatm: () -> Unit = {},
  onDeleteBookmark: ((QuranBookmark) -> Unit)? = null,
  onOpenGroupKhatmah: (() -> Unit)? = null,
  onOpenHifzReviewEntry: (HifzProgressEntity) -> Unit = { onOpenSurah(it.surahNumber, it.startAyah) },
  onRecordHifzReview: (entryId: String, rememberedWell: Boolean) -> Unit = { _, _ -> },
  onDeleteHifzEntry: (entryId: String) -> Unit = {},
  onStartQuickHifz: () -> Unit = { onOpenSurah(uiState.lastSurahNumber, uiState.lastAyahNumber) },
) {
  val strings = LocalAppStrings.current
  val paletteAccents = LocalTahaPaletteColors.current
  val plusCopy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val bookmarksCopy = remember(language) { QuranBookmarksCopy.forLanguage(language) }
  val directoryListState = rememberLazyListState()
  val reciterRowState = rememberLazyListState()
  val bookmarksRowState = rememberLazyListState()
  val scrollScope = rememberCoroutineScope()
  val showScrollToTop by remember(directoryListState) {
    derivedStateOf { directoryListState.firstVisibleItemIndex > 3 }
  }
  val heroCardBrush = remember(paletteAccents.cardGradient) {
    Brush.linearGradient(colors = paletteAccents.cardGradient)
  }

  Box(modifier = Modifier.fillMaxSize()) {
  LazyColumn(
    state = directoryListState,
    modifier = Modifier
      .fillMaxSize()
      .testTag("quran_directory_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "quran_hero_card", contentType = "hero") {
      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(heroCardBrush)
            .padding(20.dp),
        ) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.quranTitle,
                  style = MaterialTheme.typography.headlineMedium,
                  color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = strings.quranSubtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
              Spacer(Modifier.width(12.dp))
              Surface(
                shape = CircleShape,
                color = Color(0xFFE8C468).copy(alpha = 0.2f),
                modifier = Modifier.size(48.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = strings.quranTitle,
                    tint = Color(0xFFE8C468),
                  )
                }
              }
            }

            Spacer(Modifier.height(14.dp))
            FilledTonalButton(
              onClick = { onOpenSurah(uiState.lastSurahNumber, uiState.lastAyahNumber) },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("quran_continue_button"),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              val isRtlUi = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
              val displayLastSurah = if (isRtlUi) {
                com.taha.azanquran.domain.quran.QuranCatalog.surahByNumber(uiState.lastSurahNumber)?.arabicName
                  ?: uiState.lastSurahName
              } else {
                uiState.lastSurahName
              }
              Text("${strings.continueReading}: $displayLastSurah (${uiState.lastAyahNumber})")
            }
          }
        }
      }
    }

    // Full-Screen Authentic Offline Mushaf Card (114 Surahs / 30 Juz / 604 Pages bundled)
    item(key = "fullscreen_mushaf_card", contentType = "mushaf_card") {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.OfflinePin,
              contentDescription = strings.offlineReady,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.fullScreenMushafLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              )
              Text(
                text = strings.offlineCompleteBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Button(
            onClick = { onOpenFullScreenMushaf(uiState.lastPageNumber) },
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("open_fullscreen_mushaf_button"),
          ) {
            Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("${strings.fullScreenMushafLabel} • ${strings.mushafPageLabel} ${uiState.lastPageNumber}", maxLines = 1)
          }
        }
      }
    }

    // Khatmah & Daily Wird Tracker
    item(key = "khatmah_wird_card", contentType = "khatmah") {
      KhatmahWirdCard(
        khatmahPlan = uiState.khatmahPlan,
        language = language,
        onSelectDailyGoal = onSelectKhatmahDailyGoal,
        onContinueWird = onContinueKhatmahWird,
        onLogPageRead = onLogKhatmahPageRead,
        onStartNewKhatmah = onStartNewKhatmah,
        onOpenDuaaKhatm = onOpenDuaaKhatm,
        onOpenGroupKhatmah = onOpenGroupKhatmah,
      )
    }

    // Hifz Due-for-Review Spaced Repetition Card
    item(key = "hifz_due_review_card", contentType = "hifz_review") {
      HifzDueReviewCard(
        allEntries = uiState.hifzEntries,
        dueEntries = uiState.dueHifzEntries,
        language = language,
        onOpenReviewEntry = onOpenHifzReviewEntry,
        onRecordReview = onRecordHifzReview,
        onDeleteEntry = onDeleteHifzEntry,
        onStartQuickHifz = onStartQuickHifz,
        onOpenSurahFromMap = { surahNumber -> onOpenSurah(surahNumber, null) },
      )
    }

    // Qari Voice Selector
    item(key = "reciter_selector", contentType = "chips_row") {
      val isAr = language == AppLanguage.AR || language == AppLanguage.UR
      Column {
        Text(
          text = strings.reciterLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(
          state = reciterRowState,
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(QuranReciter.entries, key = { it.name }, contentType = { "reciter_chip" }) { reciter ->
            FilterChip(
              selected = uiState.selectedReciter == reciter,
              onClick = { onSelectReciter(reciter) },
              leadingIcon = {
                Icon(Icons.Default.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(reciter.localizedName(isAr), maxLines = 1) },
              modifier = Modifier.testTag("reciter_chip_${reciter.name.lowercase()}"),
            )
          }
        }
      }
    }

    // Bookmarks Quick Row
    if (uiState.bookmarks.isNotEmpty()) {
      item(key = "bookmarks_quick_row", contentType = "chips_row") {
        Column {
          Text(
            text = strings.bookmarksLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.height(6.dp))
          LazyRow(
            state = bookmarksRowState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(
              items = uiState.bookmarks,
              key = { "quick_bm_${it.surahNumber}_${it.ayahNumber}" },
              contentType = { "quick_bookmark_chip" },
            ) { bm: QuranBookmark ->
              AssistChip(
                onClick = { onOpenSurah(bm.surahNumber, bm.ayahNumber) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text("${bm.surahName} : ${bm.ayahNumber}", maxLines = 1) },
                modifier = Modifier.testTag("bookmark_chip_${bm.surahNumber}_${bm.ayahNumber}"),
              )
            }
          }
        }
      }
    }

    // Surahs (114) vs Juz (30) vs Bookmarks (N) Index Switch
    item(key = "directory_tabs", contentType = "chips_row") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = uiState.directoryTab == 0,
          onClick = { onSelectDirectoryTab(0) },
          label = { Text("${strings.allSurahsTabLabel} (114)") },
          modifier = Modifier.testTag("tab_surahs"),
        )
        FilterChip(
          selected = uiState.directoryTab == 1,
          onClick = { onSelectDirectoryTab(1) },
          label = { Text("${strings.allJuzTabLabel} (30)") },
          modifier = Modifier.testTag("tab_juz"),
        )
        FilterChip(
          selected = uiState.directoryTab == 2,
          onClick = { onSelectDirectoryTab(2) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Bookmark,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          label = { Text("${strings.bookmarksLabel} (${uiState.bookmarks.size})") },
          modifier = Modifier.testTag("tab_bookmarks"),
        )
      }
    }

    when (uiState.directoryTab) {
      0 -> {
        item(key = "surah_search_field", contentType = "search") {
          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(strings.searchSurah) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = strings.searchSurah) },
            trailingIcon = {
              if (uiState.searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(Icons.Default.Close, contentDescription = strings.cancel)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("quran_search_field"),
          )
        }

        items(uiState.filteredSurahs, key = { it.number }, contentType = { "surah_row" }) { surah ->
          SurahListCard(
            surah = surah,
            onClick = { onOpenSurah(surah.number, null) },
          )
        }
      }

      1 -> {
        items(QuranCatalog.juzIndex, key = { it.juzNumber }, contentType = { "juz_row" }) { juz ->
          JuzListCard(
            juz = juz,
            onClick = { onOpenJuz(juz) },
          )
        }
      }

      else -> {
        if (uiState.bookmarks.isEmpty()) {
          item(key = "bookmarks_empty", contentType = "empty_state") {
            QuranBookmarksEmptyState(copy = bookmarksCopy)
          }
        } else {
          items(
            items = uiState.bookmarks,
            key = { "bm_${it.surahNumber}_${it.ayahNumber}" },
            contentType = { "bookmark_card" },
          ) { bm ->
            QuranBookmarkLocationCard(
              bookmark = bm,
              copy = bookmarksCopy,
              strings = strings,
              onOpen = { onOpenSurah(bm.surahNumber, bm.ayahNumber) },
              onDelete = onDeleteBookmark?.let { delete -> { delete(bm) } },
            )
          }
        }
      }
    }

    item(key = "directory_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
  }
  TahaScrollToTopButton(
    visible = showScrollToTop,
    onClick = { scrollScope.launch { directoryListState.animateScrollToItem(0) } },
    contentDescription = strings.quranTitle,
    testTag = "quran_scroll_top_button",
    modifier = Modifier
      .align(Alignment.BottomEnd)
      .padding(16.dp),
  )
  }
}

@Composable
private fun SurahListCard(
  surah: QuranSurahMeta,
  onClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val revLabel = if (surah.revelationType.equals("Medinan", ignoreCase = true)) {
    strings.medinan
  } else {
    strings.meccan
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .testTag("surah_row_${surah.number}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
          modifier = Modifier.size(42.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "${surah.number}",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Spacer(Modifier.width(12.dp))
        Column {
          Text(
            text = surah.englishName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          )
          Text(
            text = "${surah.englishTranslation} • $revLabel • ${surah.ayahCount} ${strings.ayahsLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(Modifier.width(8.dp))
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
          text = surah.arabicName,
          fontFamily = ScheherazadeNewFontFamily,
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun JuzListCard(
  juz: QuranJuzInfo,
  onClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val startSurahMeta = remember(juz.startSurah) { QuranCatalog.surahByNumber(juz.startSurah) }
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .testTag("juz_row_${juz.juzNumber}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
          modifier = Modifier.size(42.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "${juz.juzNumber}",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
        Spacer(Modifier.width(12.dp))
        Column {
          Text(
            text = juz.englishName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          )
          Text(
            text = "${startSurahMeta?.englishName ?: "Surah ${juz.startSurah}"} : ${juz.startAyah} • ${strings.mushafPageLabel} ${juz.startPage}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(Modifier.width(8.dp))
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
          text = juz.arabicName,
          fontFamily = AmiriFontFamily,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
