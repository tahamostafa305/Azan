package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.model.QuranWordSearchHit
import com.taha.azanquran.domain.quran.ArabicSearchNormalizer
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranJuzInfo
import com.taha.azanquran.domain.quran.QuranSpecialData
import com.taha.azanquran.localization.EnhancementCopy
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.ui.theme.AmiriFontFamily
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MushafIndexBottomSheet(
  surahs: List<QuranSurahMeta>,
  bookmarks: List<QuranBookmark>,
  currentPage: Int,
  onSelectPage: (Int) -> Unit,
  onSelectSurah: (Int) -> Unit,
  onSelectJuz: (QuranJuzInfo) -> Unit,
  onDismiss: () -> Unit,
  wordSearchResults: List<QuranWordSearchHit> = emptyList(),
  isSearchingWords: Boolean = false,
  onWordSearchQueryChange: (String) -> Unit = {},
  language: AppLanguage = AppLanguage.EN,
  totalSearchOccurrences: Int = wordSearchResults.size,
  selectedSurahFilter: Int? = null,
  selectedJuzFilter: Int? = null,
  onSelectSurahFilter: (Int?) -> Unit = {},
  onSelectJuzFilter: (Int?) -> Unit = {},
  onClearSearchFilters: () -> Unit = {},
  onSelectAyahResult: (surahNumber: Int, ayahNumber: Int, pageNumber: Int) -> Unit = { _, _, page ->
    onSelectPage(page)
  },
  onOpenDuaaKhatm: () -> Unit = {},
  onDeleteBookmark: ((QuranBookmark) -> Unit)? = null,
  initialTab: Int = 0,
  searchHistory: List<String> = emptyList(),
  onSaveSearchQuery: (String) -> Unit = {},
  onDeleteSearchQuery: (String) -> Unit = {},
) {
  val strings = LocalAppStrings.current
  val copy = remember(language) { EnhancementCopy.forLanguage(language) }
  val plusCopy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) } // 0=Surahs&Search, 1=Juz, 2=Sajdah, 3=Bookmarks
  var searchQuery by remember { mutableStateOf("") }
  var showSurahFilterMenu by remember { mutableStateOf(false) }
  var showJuzFilterMenu by remember { mutableStateOf(false) }

  val trimmed = searchQuery.trim()
  val numericPage = trimmed.toIntOrNull()?.takeIf { it in 1..BundledQuranStore.TOTAL_MUSHAF_PAGES }
  val filteredSurahs = remember(surahs, trimmed, selectedSurahFilter) {
    val base = if (selectedSurahFilter != null) {
      surahs.filter { it.number == selectedSurahFilter }
    } else {
      surahs
    }
    if (trimmed.isEmpty()) {
      base
    } else {
      val q = trimmed.lowercase()
      base.filter {
        it.number.toString() == q ||
          it.englishName.lowercase().contains(q) ||
          it.englishTranslation.lowercase().contains(q) ||
          it.arabicName.contains(trimmed)
      }
    }
  }

  val highlightBgColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
  val highlightTextColor = MaterialTheme.colorScheme.primary

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("mushaf_index_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.mushafIndexTitle,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenDuaaKhatm()
            },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("mushaf_index_khatm_duaa_button"),
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(plusCopy.duaaKhatmTitle, style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "${strings.mushafPageLabel} $currentPage / 604",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { next ->
          searchQuery = next
          onWordSearchQueryChange(next)
          if (selectedTab != 0 && next.isNotBlank()) {
            selectedTab = 0
          }
        },
        placeholder = { Text(copy.searchSurahOrWordPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = strings.searchSurah) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = {
                searchQuery = ""
                onWordSearchQueryChange("")
              }
            ) {
              Icon(Icons.Default.Close, contentDescription = strings.cancel)
            }
          }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
          onSearch = {
            if (trimmed.length >= 2) {
              onSaveSearchQuery(trimmed)
            }
          }
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("mushaf_index_search"),
      )

      if (searchQuery.isEmpty() && searchHistory.isNotEmpty()) {
        Text(
          text = if (language == AppLanguage.AR || language == AppLanguage.UR) "عمليات البحث الأخيرة" else "Recent Searches",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 2.dp),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_search_history_row"),
        ) {
          searchHistory.take(5).forEach { query ->
            FilterChip(
              selected = false,
              onClick = {
                searchQuery = query
                onWordSearchQueryChange(query)
                selectedTab = 0
              },
              label = { Text(query, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              trailingIcon = {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = if (language == AppLanguage.AR || language == AppLanguage.UR) "حذف من السجل" else "Delete search query",
                  modifier = Modifier
                    .size(16.dp)
                    .clickable { onDeleteSearchQuery(query) }
                    .testTag("mushaf_search_history_delete_$query"),
                )
              },
              modifier = Modifier.testTag("mushaf_search_history_chip_$query"),
            )
          }
        }
      }

      // Surah & Juz Search Filter Chips Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box {
          val selectedSurahMeta = remember(surahs, selectedSurahFilter) {
            selectedSurahFilter?.let { n -> surahs.firstOrNull { it.number == n } ?: QuranCatalog.surahByNumber(n) }
          }
          FilterChip(
            selected = selectedSurahFilter != null,
            onClick = { showSurahFilterMenu = true },
            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = {
              Text(
                selectedSurahMeta?.let { "${it.number}. ${it.englishName}" } ?: plusCopy.filterBySurahLabel,
                maxLines = 1,
              )
            },
            modifier = Modifier.testTag("mushaf_search_surah_filter"),
          )
          DropdownMenu(
            expanded = showSurahFilterMenu,
            onDismissRequest = { showSurahFilterMenu = false },
            modifier = Modifier
              .heightIn(max = 320.dp)
              .testTag("mushaf_search_surah_menu"),
          ) {
            DropdownMenuItem(
              text = { Text(plusCopy.allSurahsOption, fontWeight = FontWeight.SemiBold) },
              onClick = {
                onSelectSurahFilter(null)
                showSurahFilterMenu = false
              },
              modifier = Modifier.testTag("mushaf_filter_surah_all"),
            )
            surahs.forEach { surah ->
              DropdownMenuItem(
                text = { Text("${surah.number}. ${surah.englishName} (${surah.arabicName})") },
                onClick = {
                  onSelectSurahFilter(surah.number)
                  selectedTab = 0
                  showSurahFilterMenu = false
                },
                modifier = Modifier.testTag("mushaf_filter_surah_${surah.number}"),
              )
            }
          }
        }

        Box {
          FilterChip(
            selected = selectedJuzFilter != null,
            onClick = { showJuzFilterMenu = true },
            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = {
              Text(
                selectedJuzFilter?.let { "${strings.mushafJuzLabel} $it" } ?: plusCopy.filterByJuzLabel,
                maxLines = 1,
              )
            },
            modifier = Modifier.testTag("mushaf_search_juz_filter"),
          )
          DropdownMenu(
            expanded = showJuzFilterMenu,
            onDismissRequest = { showJuzFilterMenu = false },
            modifier = Modifier
              .heightIn(max = 320.dp)
              .testTag("mushaf_search_juz_menu"),
          ) {
            DropdownMenuItem(
              text = { Text(plusCopy.allJuzOption, fontWeight = FontWeight.SemiBold) },
              onClick = {
                onSelectJuzFilter(null)
                showJuzFilterMenu = false
              },
              modifier = Modifier.testTag("mushaf_filter_juz_all"),
            )
            (1..30).forEach { juzNum ->
              DropdownMenuItem(
                text = { Text("${strings.mushafJuzLabel} $juzNum") },
                onClick = {
                  onSelectJuzFilter(juzNum)
                  selectedTab = 0
                  showJuzFilterMenu = false
                },
                modifier = Modifier.testTag("mushaf_filter_juz_$juzNum"),
              )
            }
          }
        }

        if (selectedSurahFilter != null || selectedJuzFilter != null) {
          TextButton(
            onClick = onClearSearchFilters,
            modifier = Modifier.testTag("mushaf_search_clear_filters"),
          ) {
            Text(plusCopy.resetFiltersLabel)
          }
        }
      }

      if (numericPage != null) {
        FilledTonalButton(
          onClick = {
            onSelectPage(numericPage)
            onDismiss()
          },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("mushaf_jump_page_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("${strings.jumpToPageLabel}: $numericPage")
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          label = { Text("${strings.allSurahsTabLabel} (114)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag("mushaf_index_tab_surahs"),
        )
        FilterChip(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          label = { Text("${strings.allJuzTabLabel} (30)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag("mushaf_index_tab_juz"),
        )
        FilterChip(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          label = { Text(plusCopy.sajdahTabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag("mushaf_index_tab_sajdah"),
        )
        FilterChip(
          selected = selectedTab == 3,
          onClick = { selectedTab = 3 },
          label = { Text("${strings.bookmarksLabel} (${bookmarks.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag("mushaf_index_tab_bookmarks"),
        )
      }

      val indexListState = rememberLazyListState()
      val isListScrolled by remember(indexListState) {
        derivedStateOf {
          indexListState.firstVisibleItemIndex > 0 || indexListState.firstVisibleItemScrollOffset > 0
        }
      }
      LaunchedEffect(selectedTab) {
        indexListState.scrollToItem(0)
      }

      if (isListScrolled) {
        HorizontalDivider(
          thickness = 0.8.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        )
      }

      LazyColumn(
        state = indexListState,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 240.dp, max = 420.dp)
          .testTag("mushaf_index_list"),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        when (selectedTab) {
          0 -> {
            if (isSearchingWords) {
              item(key = "word_search_loading", contentType = "loading") {
                LinearProgressIndicator(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag("mushaf_index_word_loading"),
                )
              }
            }

            if (trimmed.isNotEmpty() && wordSearchResults.isNotEmpty()) {
              item(key = "header_matching_ayahs", contentType = "section_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("mushaf_search_total_occurrences"),
                  ) {
                    Text(
                      text = plusCopy.totalOccurrencesPattern.format(maxOf(totalSearchOccurrences, wordSearchResults.size)),
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                  }
                  Text(
                    text = "${copy.matchingAyahsSection} (${wordSearchResults.size})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                      .padding(top = 2.dp)
                      .testTag("mushaf_index_word_results_header"),
                  )
                }
              }

              items(
                items = wordSearchResults,
                key = { "hit_${it.globalNumber}" },
                contentType = { "word_search_hit" },
              ) { hit ->
                val highlightRanges = remember(hit.arabicText, trimmed) {
                  ArabicSearchNormalizer.findHighlightRanges(hit.arabicText, trimmed)
                }
                val highlightedAyahText = remember(hit.arabicText, highlightRanges, highlightBgColor, highlightTextColor) {
                  buildAnnotatedString {
                    if (highlightRanges.isEmpty()) {
                      append(hit.arabicText)
                    } else {
                      var cursor = 0
                      highlightRanges.forEach { range ->
                        val safeStart = range.first.coerceIn(0, hit.arabicText.length)
                        val safeEnd = (range.last + 1).coerceIn(safeStart, hit.arabicText.length)
                        if (safeStart > cursor) {
                          append(hit.arabicText.substring(cursor, safeStart))
                        }
                        if (safeEnd > safeStart) {
                          withStyle(
                            SpanStyle(
                              background = highlightBgColor,
                              color = highlightTextColor,
                              fontWeight = FontWeight.Bold,
                            )
                          ) {
                            append(hit.arabicText.substring(safeStart, safeEnd))
                          }
                        }
                        cursor = safeEnd
                      }
                      if (cursor < hit.arabicText.length) {
                        append(hit.arabicText.substring(cursor))
                      }
                    }
                    append(" ﴿${QuranCatalog.toArabicIndicDigits(hit.numberInSurah)}﴾")
                  }
                }

                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                  border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                  modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable {
                      if (trimmed.length >= 2) {
                        onSaveSearchQuery(trimmed)
                      }
                      onSelectAyahResult(hit.surahNumber, hit.numberInSurah, hit.pageNumber)
                      onDismiss()
                    }
                    .testTag("mushaf_index_word_${hit.surahNumber}_${hit.numberInSurah}"),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${hit.surahEnglishName} (${hit.surahNumber}:${hit.numberInSurah})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                      )
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                          shape = RoundedCornerShape(50),
                          color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                          Text(
                            text = "${strings.mushafJuzLabel} ${hit.juzNumber}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                          )
                        }
                        Surface(
                          shape = RoundedCornerShape(50),
                          color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                          Text(
                            text = "${strings.mushafPageLabel} ${hit.pageNumber}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                          )
                        }
                      }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                      Text(
                        text = highlightedAyahText,
                        fontFamily = ScheherazadeNewFontFamily,
                        fontSize = 18.sp,
                        lineHeight = 30.sp,
                        textAlign = TextAlign.Right,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }
                }
              }
            }

            if (trimmed.isNotEmpty() && filteredSurahs.isNotEmpty() && wordSearchResults.isNotEmpty()) {
              item(key = "header_matching_surahs", contentType = "section_header") {
                Text(
                  text = copy.matchingSurahsSection,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(top = 4.dp),
                )
              }
            }

            items(
              items = filteredSurahs,
              key = { "surah_${it.number}" },
              contentType = { "surah_row" },
            ) { surah ->
              val startPage = remember(surah.number) {
                BundledQuranStore.getStartingPageForSurah(surah.number, context)
              }
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clickable {
                    onSelectSurah(surah.number)
                    onDismiss()
                  }
                  .testTag("mushaf_index_surah_${surah.number}"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                      modifier = Modifier.size(36.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(
                          text = "${surah.number}",
                          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                      Text(
                        text = surah.englishName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                      )
                      Text(
                        text = "${surah.ayahCount} ${strings.ayahsLabel} • ${strings.mushafPageLabel} $startPage",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                      text = surah.arabicName,
                      fontFamily = ScheherazadeNewFontFamily,
                      fontSize = 20.sp,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }

            if (trimmed.isNotEmpty() && filteredSurahs.isEmpty() && wordSearchResults.isEmpty() && !isSearchingWords) {
              item(key = "no_search_results", contentType = "empty_state") {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp)
                    .testTag("mushaf_index_no_results"),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = copy.noSearchResultsLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          1 -> {
            items(
              items = QuranCatalog.juzIndex,
              key = { it.juzNumber },
              contentType = { "juz_row" },
            ) { juz ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clickable {
                    onSelectJuz(juz)
                    onDismiss()
                  }
                  .testTag("mushaf_index_juz_${juz.juzNumber}"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = juz.englishName,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                      text = "${strings.mushafPageLabel} ${juz.startPage}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                      text = juz.arabicName,
                      fontFamily = AmiriFontFamily,
                      fontSize = 16.sp,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }

          2 -> {
            item(key = "sajdah_directory_header", contentType = "section_header") {
              Text(
                text = plusCopy.sajdahDirectoryHeader,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .padding(vertical = 4.dp)
                  .testTag("mushaf_sajdah_directory_header"),
              )
            }
            items(
              items = QuranSpecialData.sajdahPositions,
              key = { "sajdah_${it.surahNumber}_${it.ayahNumber}" },
              contentType = { "sajdah_row" },
            ) { sajdah ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clickable {
                    onSelectAyahResult(sajdah.surahNumber, sajdah.ayahNumber, sajdah.pageNumber)
                    onDismiss()
                  }
                  .testTag("mushaf_index_sajdah_${sajdah.surahNumber}_${sajdah.ayahNumber}"),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "${sajdah.index}. ${sajdah.surahEnglishName} (${sajdah.surahNumber}:${sajdah.ayahNumber})",
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                      ) {
                        Text(
                          text = plusCopy.sajdahBadgeLabel,
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = MaterialTheme.colorScheme.onSecondaryContainer,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                      Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                      ) {
                        Text(
                          text = "${strings.mushafPageLabel} ${sajdah.pageNumber} • ${strings.mushafJuzLabel} ${sajdah.juzNumber}",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                    }
                  }
                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                      text = sajdah.arabicExcerpt,
                      fontFamily = ScheherazadeNewFontFamily,
                      fontSize = 18.sp,
                      lineHeight = 30.sp,
                      textAlign = TextAlign.Right,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                  Text(
                    text = if (sajdah.isShukrOrDifference) plusCopy.sajdahDifferenceNote else plusCopy.sajdahConsensusNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          else -> {
            if (bookmarks.isEmpty()) {
              item(key = "bookmarks_empty", contentType = "empty_state") {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = strings.mushafBookmarksEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            } else {
              items(
                items = bookmarks,
                key = { "${it.surahNumber}_${it.ayahNumber}" },
                contentType = { "bookmark_row" },
              ) { bm ->
                val resolvedPage = remember(bm.surahNumber, bm.ayahNumber, bm.pageNumber) {
                  if (bm.pageNumber > 0) bm.pageNumber else BundledQuranStore.getPageForAyah(bm.surahNumber, bm.ayahNumber, context)
                }
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable {
                      onSelectAyahResult(bm.surahNumber, bm.ayahNumber, resolvedPage)
                      onDismiss()
                    }
                    .testTag("mushaf_index_bookmark_${bm.surahNumber}_${bm.ayahNumber}"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Bookmark,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.secondary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${bm.surahName} : ${bm.ayahNumber} • ${strings.mushafPageLabel} $resolvedPage",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                      )
                      Text(
                        text = bm.arabicSnippet,
                        fontFamily = ScheherazadeNewFontFamily,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (onDeleteBookmark != null) {
                      IconButton(
                        onClick = { onDeleteBookmark(bm) },
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .testTag("mushaf_delete_bookmark_${bm.surahNumber}_${bm.ayahNumber}"),
                      ) {
                        Icon(
                          imageVector = Icons.Default.Close,
                          contentDescription = strings.removeBookmarkLabel,
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(4.dp))
    }
  }
}
