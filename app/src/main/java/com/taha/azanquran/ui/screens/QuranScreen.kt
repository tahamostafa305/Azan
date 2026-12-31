package com.taha.azanquran.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AudioDownloadProgress
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSurahContent
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.model.QuranTranslationEdition
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.QuranJuzInfo
import com.taha.azanquran.domain.quran.TajweedHighlighter
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.ui.components.DuaaKhatmBottomSheet
import com.taha.azanquran.ui.components.CurrentReadingPosition
import com.taha.azanquran.ui.components.FullScreenMushafScreen
import com.taha.azanquran.ui.components.GroupKhatmahModalSheet
import com.taha.azanquran.ui.components.ListDetailMultiPaneLayout
import com.taha.azanquran.ui.components.MushafPageCard
import com.taha.azanquran.ui.components.MushafPageSlice
import com.taha.azanquran.ui.components.MushafSurahFooterNav
import com.taha.azanquran.ui.components.QuranBookmarksCopy
import com.taha.azanquran.ui.components.QuranBookmarksModalSheet
import com.taha.azanquran.ui.components.SurahDirectoryContent
import com.taha.azanquran.ui.components.TahaQuranMihrabRibbon
import com.taha.azanquran.notifications.IslamicGreetingCardHelper
import com.taha.azanquran.data.local.HifzMaskMode
import com.taha.azanquran.data.local.HifzProgressEntity
import com.taha.azanquran.ui.components.HifzControlStrip
import com.taha.azanquran.ui.components.HifzMaskedAyahContent
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import com.taha.azanquran.ui.viewmodel.QuranUiState

@Composable
fun QuranScreen(
  uiState: QuranUiState,
  onSearchChange: (String) -> Unit,
  onOpenSurah: (surahNumber: Int, scrollToAyah: Int?) -> Unit,
  onCloseSurah: () -> Unit,
  onClearTargetAyah: () -> Unit,
  onSelectReciter: (QuranReciter) -> Unit,
  onToggleBookmark: (QuranAyah) -> Unit,
  onAdjustFontSize: (Float) -> Unit,
  onPlaySurahFromStart: () -> Unit,
  onPlayAyahAt: (Int) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPlayNextAyah: () -> Unit,
  onPlayPreviousAyah: () -> Unit,
  onStopAudio: () -> Unit,
  onClearAudioError: () -> Unit,
  onOpenJuz: (QuranJuzInfo) -> Unit = { onOpenSurah(it.startSurah, it.startAyah) },
  onSelectDirectoryTab: (Int) -> Unit = {},
  onSetMushafMode: (Boolean) -> Unit = {},
  onToggleMushafPaperTheme: () -> Unit = {},
  onPreviousSurah: () -> Unit = {},
  onNextSurah: () -> Unit = {},
  onOpenFullScreenMushaf: (Int?) -> Unit = {},
  onCloseFullScreenMushaf: () -> Unit = {},
  onJumpToMushafPage: (Int) -> Unit = {},
  onOpenFullScreenSurah: (Int) -> Unit = {},
  onOpenFullScreenJuz: (QuranJuzInfo) -> Unit = {},
  onToggleBookmarkForPage: (Int) -> Unit = {},
  onPlayMushafPage: (Int) -> Unit = {},
  onSelectMushafReadingTheme: (MushafReadingTheme) -> Unit = {},
  onToggleBookmarkForAyah: (QuranSurahMeta, QuranAyah, Int) -> Unit = { _, _, page -> onToggleBookmarkForPage(page) },
  onWordSearchQueryChange: (String) -> Unit = {},
  onDownloadSurahAudio: (Int) -> Unit = {},
  onDeleteSurahAudio: (Int) -> Unit = {},
  onCancelAudioDownload: () -> Unit = {},
  onPlaySurahFromNumber: (Int) -> Unit = { onOpenSurah(it, 1) },
  language: AppLanguage = AppLanguage.EN,
  onSelectSearchSurahFilter: (Int?) -> Unit = {},
  onSelectSearchJuzFilter: (Int?) -> Unit = {},
  onClearSearchFilters: () -> Unit = {},
  onOpenMushafAtAyah: (Int, Int, Int) -> Unit = { _, _, page -> onJumpToMushafPage(page) },
  onSelectKhatmahDailyGoal: (Int) -> Unit = {},
  onContinueKhatmahWird: () -> Unit = { onOpenFullScreenMushaf(uiState.khatmahPlan.currentPage) },
  onLogKhatmahPageRead: () -> Unit = {},
  onStartNewKhatmah: () -> Unit = {},
  onToggleTajweed: (Boolean) -> Unit = {},
  onSelectTranslationEdition: (QuranTranslationEdition) -> Unit = {},
  onDownloadSurahTranslation: (Int) -> Unit = {},
  onSetPlaybackSpeed: (Float) -> Unit = {},
  onSetRepeatPerAyah: (Int) -> Unit = {},
  onSetAyahLoopRange: (Int?, Int?) -> Unit = { _, _ -> },
  onSetSleepTimer: (Int?) -> Unit = {},
  onDeleteBookmark: (QuranBookmark) -> Unit = {},
  onSaveSearchQuery: (String) -> Unit = {},
  onDeleteSearchQuery: (String) -> Unit = {},
  onDownloadReciterPack: (QuranReciter) -> Unit = {},
  onSetHifzModeEnabled: (Boolean) -> Unit = {},
  onSetHifzMaskMode: (HifzMaskMode) -> Unit = {},
  onSaveHifzRange: (surahNumber: Int, surahNameAr: String, surahNameEn: String, startAyah: Int, endAyah: Int) -> Unit = { _, _, _, _, _ -> },
  onRecordHifzReview: (entryId: String, rememberedWell: Boolean) -> Unit = { _, _ -> },
  onDeleteHifzEntry: (entryId: String) -> Unit = {},
  onOpenHifzReviewEntry: (HifzProgressEntity) -> Unit = { onOpenSurah(it.surahNumber, it.startAyah) },
  onPlayMushafAyah: (surahMeta: QuranSurahMeta, ayahNumber: Int) -> Unit = { meta, _ -> onPlaySurahFromNumber(meta.number) },
  onDismissAudioDownloadError: () -> Unit = onCancelAudioDownload,
) {
  var showDuaaKhatmSheet by remember { mutableStateOf(false) }
  var showGroupKhatmahSheet by remember { mutableStateOf(false) }

  if (uiState.isFullScreenMushafOpen) {
    FullScreenMushafScreen(
      currentPage = uiState.currentMushafPage,
      surahs = uiState.surahs,
      bookmarks = uiState.bookmarks,
      arabicFontSizeSp = uiState.arabicFontSizeSp,
      isParchmentPaper = uiState.isMushafParchmentPaper,
      selectedReciter = uiState.selectedReciter,
      playbackState = uiState.playbackState,
      onPageChanged = onJumpToMushafPage,
      onSelectSurahForPage = onOpenFullScreenSurah,
      onSelectJuzForPage = onOpenFullScreenJuz,
      onToggleBookmarkForPage = onToggleBookmarkForPage,
      onTogglePaperTheme = onToggleMushafPaperTheme,
      onAdjustFontSize = onAdjustFontSize,
      onPlayPage = onPlayMushafPage,
      onTogglePlayPause = onTogglePlayPause,
      onClose = onCloseFullScreenMushaf,
      readingTheme = uiState.mushafReadingTheme,
      onSelectReadingTheme = onSelectMushafReadingTheme,
      onToggleBookmarkForAyah = onToggleBookmarkForAyah,
      language = language,
      wordSearchResults = uiState.wordSearchResults,
      isSearchingWords = uiState.isSearchingWords,
      onWordSearchQueryChange = onWordSearchQueryChange,
      downloadedSurahs = uiState.downloadedSurahs,
      activeAudioDownload = uiState.activeAudioDownload,
      onSelectReciter = onSelectReciter,
      onDownloadSurahAudio = onDownloadSurahAudio,
      onDeleteSurahAudio = onDeleteSurahAudio,
      onCancelAudioDownload = onCancelAudioDownload,
      onPlayNextAyah = onPlayNextAyah,
      onPlayPreviousAyah = onPlayPreviousAyah,
      onStopAudio = onStopAudio,
      onPlaySurahFromStart = onPlaySurahFromNumber,
      totalSearchOccurrences = uiState.totalSearchOccurrences,
      selectedSearchSurahFilter = uiState.indexSearchSurahFilter,
      selectedSearchJuzFilter = uiState.indexSearchJuzFilter,
      highlightedSearchAyah = uiState.highlightedSearchAyah,
      onSelectSearchSurahFilter = onSelectSearchSurahFilter,
      onSelectSearchJuzFilter = onSelectSearchJuzFilter,
      onClearSearchFilters = onClearSearchFilters,
      onSelectAyahSearchResult = onOpenMushafAtAyah,
      tajweedHighlightEnabled = uiState.tajweedHighlightEnabled,
      onToggleTajweed = { onToggleTajweed(!uiState.tajweedHighlightEnabled) },
      onSetPlaybackSpeed = onSetPlaybackSpeed,
      onSetRepeatPerAyah = onSetRepeatPerAyah,
      onSetAyahLoopRange = onSetAyahLoopRange,
      onSetSleepTimer = onSetSleepTimer,
      onDeleteBookmark = onDeleteBookmark,
      searchHistory = uiState.searchHistory,
      onSaveSearchQuery = onSaveSearchQuery,
      onDeleteSearchQuery = onDeleteSearchQuery,
      onDownloadReciterPack = onDownloadReciterPack,
      hifzEntries = uiState.hifzEntries,
      hifzMaskMode = uiState.hifzMaskMode,
      onSelectHifzMaskMode = onSetHifzMaskMode,
      onSaveHifzRange = onSaveHifzRange,
      onRecordHifzReview = onRecordHifzReview,
      onPlayFromAyah = onPlayMushafAyah,
    )
    return
  }

  val selectedSurah = uiState.selectedSurah
  val hasActiveAudio = uiState.playbackState.surahNumber != null
  val hasDetailSelection = selectedSurah != null || uiState.isLoadingSurah || uiState.errorMessage != null

  BackHandler(enabled = hasDetailSelection) {
    onCloseSurah()
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      ListDetailMultiPaneLayout(
        hasDetailSelection = hasDetailSelection,
        listPane = { paneModifier ->
          Box(modifier = paneModifier) {
            SurahDirectoryContent(
              uiState = uiState,
              onSearchChange = onSearchChange,
              onOpenSurah = onOpenSurah,
              onOpenJuz = onOpenJuz,
              onSelectReciter = onSelectReciter,
              onSelectDirectoryTab = onSelectDirectoryTab,
              onOpenFullScreenMushaf = onOpenFullScreenMushaf,
              language = language,
              onSelectKhatmahDailyGoal = onSelectKhatmahDailyGoal,
              onContinueKhatmahWird = { onContinueKhatmahWird() },
              onLogKhatmahPageRead = onLogKhatmahPageRead,
              onStartNewKhatmah = onStartNewKhatmah,
              onOpenDuaaKhatm = { showDuaaKhatmSheet = true },
              onDeleteBookmark = onDeleteBookmark,
              onOpenGroupKhatmah = { showGroupKhatmahSheet = true },
              onOpenHifzReviewEntry = onOpenHifzReviewEntry,
              onRecordHifzReview = onRecordHifzReview,
              onDeleteHifzEntry = onDeleteHifzEntry,
              onStartQuickHifz = {
                onSetMushafMode(false)
                onSetHifzModeEnabled(true)
                onOpenSurah(uiState.lastSurahNumber, uiState.lastAyahNumber)
              },
            )
          }
        },
        detailPane = { paneModifier, _ ->
          Box(modifier = paneModifier) {
            when {
              uiState.isLoadingSurah && selectedSurah == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator(modifier = Modifier.testTag("quran_loading_spinner"))
                }
              }

              uiState.errorMessage != null && selectedSurah == null -> {
                val strings = LocalAppStrings.current
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                  verticalArrangement = Arrangement.Center,
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                  )
                  Spacer(Modifier.height(12.dp))
                  Text(
                    text = uiState.errorMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                  )
                  Spacer(Modifier.height(16.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onCloseSurah) {
                      Text(strings.cancel)
                    }
                    Button(onClick = { onOpenSurah(uiState.lastSurahNumber, null) }) {
                      Text(strings.retry)
                    }
                  }
                }
              }

              selectedSurah != null -> {
                SurahReaderContent(
                  surah = selectedSurah,
                  bookmarks = uiState.bookmarks,
                  selectedReciter = uiState.selectedReciter,
                  arabicFontSizeSp = uiState.arabicFontSizeSp,
                  playbackState = uiState.playbackState,
                  isSurahAudioOfflineReady = uiState.downloadedSurahs[selectedSurah.meta.number]?.isComplete == true,
                  isDownloadingThisSurah = uiState.activeAudioDownload?.surahNumber == selectedSurah.meta.number && uiState.activeAudioDownload.errorMessage == null,
                  activeAudioDownload = uiState.activeAudioDownload,
                  targetAyahNumber = uiState.targetAyahNumber,
                  isLoading = uiState.isLoadingSurah,
                  isMushafMode = uiState.isMushafMode,
                  isMushafParchmentPaper = uiState.isMushafParchmentPaper,
                  onBack = onCloseSurah,
                  onClearTargetAyah = onClearTargetAyah,
                  onSelectReciter = onSelectReciter,
                  onAdjustFontSize = onAdjustFontSize,
                  onPlaySurah = onPlaySurahFromStart,
                  onPlayAyahAt = onPlayAyahAt,
                  onTogglePlayPause = onTogglePlayPause,
                  onToggleBookmark = onToggleBookmark,
                  onSetMushafMode = onSetMushafMode,
                  onToggleMushafPaperTheme = onToggleMushafPaperTheme,
                  onPreviousSurah = onPreviousSurah,
                  onNextSurah = onNextSurah,
                  onOpenFullScreenMushaf = { page -> onOpenFullScreenMushaf(page) },
                  onDownloadSurahAudio = { onDownloadSurahAudio(selectedSurah.meta.number) },
                  onCancelAudioDownload = onCancelAudioDownload,
                  onDismissAudioDownloadError = onDismissAudioDownloadError,
                  language = language,
                  onOpenDuaaKhatm = { showDuaaKhatmSheet = true },
                  tajweedHighlightEnabled = uiState.tajweedHighlightEnabled,
                  selectedTranslationEdition = uiState.quranTranslationEdition,
                  isDownloadingTranslation = uiState.isDownloadingTranslation,
                  isCurrentSurahTranslationCached = uiState.isCurrentSurahTranslationCached,
                  onToggleTajweed = { onToggleTajweed(!uiState.tajweedHighlightEnabled) },
                  onSelectTranslationEdition = onSelectTranslationEdition,
                  onDownloadSurahTranslation = { onDownloadSurahTranslation(selectedSurah.meta.number) },
                  onOpenBookmark = { bm -> onOpenSurah(bm.surahNumber, bm.ayahNumber) },
                  onDeleteBookmark = onDeleteBookmark,
                  hifzModeEnabled = uiState.hifzModeEnabled,
                  hifzMaskMode = uiState.hifzMaskMode,
                  hifzEntries = uiState.hifzEntries,
                  onSetHifzModeEnabled = onSetHifzModeEnabled,
                  onSetHifzMaskMode = onSetHifzMaskMode,
                  onSetRepeatPerAyah = onSetRepeatPerAyah,
                  onSetAyahLoopRange = onSetAyahLoopRange,
                  onSaveHifzRange = onSaveHifzRange,
                  onRecordHifzReview = onRecordHifzReview,
                )
              }
            }
          }
        },
        emptyDetailPane = { paneModifier ->
          QuranTwoPaneEmptyDetail(
            uiState = uiState,
            onOpenSurah = onOpenSurah,
            onOpenFullScreenMushaf = onOpenFullScreenMushaf,
            modifier = paneModifier,
          )
        },
      )
    }

    if (hasActiveAudio || uiState.playbackState.errorMessage != null) {
      QuranAudioMiniBar(
        playback = uiState.playbackState,
        onTogglePlayPause = onTogglePlayPause,
        onPrevious = onPlayPreviousAyah,
        onNext = onPlayNextAyah,
        onStop = {
          onStopAudio()
          onClearAudioError()
        },
        onOpenPlayingSurah = {
          uiState.playbackState.surahNumber?.let { sNum ->
            onOpenSurah(sNum, uiState.playbackState.currentAyahNumber)
          }
        },
      )
    }
  }

  if (showDuaaKhatmSheet) {
    DuaaKhatmBottomSheet(
      language = language,
      onDismiss = { showDuaaKhatmSheet = false },
    )
  }

  if (showGroupKhatmahSheet) {
    GroupKhatmahModalSheet(
      language = language,
      onDismiss = { showGroupKhatmahSheet = false },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuranTwoPaneEmptyDetail(
  uiState: QuranUiState,
  onOpenSurah: (Int, Int?) -> Unit,
  onOpenFullScreenMushaf: (Int?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  Column(
    modifier = modifier
      .padding(28.dp)
      .testTag("quran_empty_detail_pane"),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.size(72.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = strings.quranTitle,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(36.dp),
        )
      }
    }
    Spacer(Modifier.height(16.dp))
    Text(
      text = strings.quranTitle,
      style = MaterialTheme.typography.headlineMedium,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = strings.quranSubtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(20.dp))
    Button(
      onClick = { onOpenSurah(uiState.lastSurahNumber, uiState.lastAyahNumber) },
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("quran_two_pane_continue_button"),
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
    Spacer(Modifier.height(10.dp))
    OutlinedButton(
      onClick = { onOpenFullScreenMushaf(uiState.lastPageNumber) },
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("quran_two_pane_fullscreen_mushaf_button"),
    ) {
      Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(strings.fullScreenMushafLabel)
    }
    Spacer(Modifier.height(14.dp))
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(1 to "Al-Faatiha", 18 to "Al-Kahf", 36 to "Yaseen", 67 to "Al-Mulk").forEach { (num, label) ->
        OutlinedButton(
          onClick = { onOpenSurah(num, null) },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(label, maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun SurahReaderContent(
  surah: QuranSurahContent,
  bookmarks: List<QuranBookmark>,
  selectedReciter: QuranReciter,
  arabicFontSizeSp: Float,
  playbackState: QuranPlaybackState,
  targetAyahNumber: Int?,
  isLoading: Boolean,
  isMushafMode: Boolean,
  isMushafParchmentPaper: Boolean,
  onBack: () -> Unit,
  onClearTargetAyah: () -> Unit,
  onSelectReciter: (QuranReciter) -> Unit,
  onAdjustFontSize: (Float) -> Unit,
  onPlaySurah: () -> Unit,
  onPlayAyahAt: (Int) -> Unit,
  onTogglePlayPause: () -> Unit,
  onToggleBookmark: (QuranAyah) -> Unit,
  onSetMushafMode: (Boolean) -> Unit,
  onToggleMushafPaperTheme: () -> Unit,
  onPreviousSurah: () -> Unit,
  onNextSurah: () -> Unit,
  onOpenFullScreenMushaf: (Int) -> Unit = {},
  isSurahAudioOfflineReady: Boolean = false,
  isDownloadingThisSurah: Boolean = false,
  activeAudioDownload: AudioDownloadProgress? = null,
  onDownloadSurahAudio: () -> Unit = {},
  onCancelAudioDownload: () -> Unit = {},
  onDismissAudioDownloadError: () -> Unit = onCancelAudioDownload,
  language: AppLanguage = AppLanguage.EN,
  onOpenDuaaKhatm: () -> Unit = {},
  tajweedHighlightEnabled: Boolean = false,
  selectedTranslationEdition: QuranTranslationEdition = QuranTranslationEdition.EN_SAHIH,
  isDownloadingTranslation: Boolean = false,
  isCurrentSurahTranslationCached: Boolean = false,
  onToggleTajweed: () -> Unit = {},
  onSelectTranslationEdition: (QuranTranslationEdition) -> Unit = {},
  onDownloadSurahTranslation: () -> Unit = {},
  onOpenBookmark: (QuranBookmark) -> Unit = {},
  onDeleteBookmark: (QuranBookmark) -> Unit = {},
  hifzModeEnabled: Boolean = false,
  hifzMaskMode: HifzMaskMode = HifzMaskMode.FULL_AYAH,
  hifzEntries: List<HifzProgressEntity> = emptyList(),
  onSetHifzModeEnabled: (Boolean) -> Unit = {},
  onSetHifzMaskMode: (HifzMaskMode) -> Unit = {},
  onSetRepeatPerAyah: (Int) -> Unit = {},
  onSetAyahLoopRange: (Int?, Int?) -> Unit = { _, _ -> },
  onSaveHifzRange: (surahNumber: Int, surahNameAr: String, surahNameEn: String, startAyah: Int, endAyah: Int) -> Unit = { _, _, _, _, _ -> },
  onRecordHifzReview: (entryId: String, rememberedWell: Boolean) -> Unit = { _, _ -> },
) {
  val strings = LocalAppStrings.current
  val plusCopy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val bookmarksCopy = remember(language) { QuranBookmarksCopy.forLanguage(language) }
  val listState = rememberLazyListState()
  var showBookmarksSheet by remember { mutableStateOf(false) }
  var hifzHideMode by remember(hifzModeEnabled) { mutableStateOf(hifzModeEnabled) }
  var localHifzMaskMode by remember(hifzMaskMode) {
    mutableStateOf(if (hifzMaskMode == HifzMaskMode.OFF) HifzMaskMode.FULL_AYAH else hifzMaskMode)
  }
  var revealedAyahNums by remember(surah.meta.number) { mutableStateOf<Set<Int>>(emptySet()) }
  var revealedWordsByAyah by remember(surah.meta.number) { mutableStateOf<Map<Int, Set<Int>>>(emptyMap()) }
  val bookmarkedAyahs = remember(bookmarks, surah.meta.number) {
    bookmarks.filter { it.surahNumber == surah.meta.number }.map { it.ayahNumber }.toSet()
  }

  val pageSlices = remember(surah.ayahs) {
    surah.ayahs
      .groupBy { it.page.coerceAtLeast(1) }
      .toSortedMap()
      .map { (pageNum, pageAyahs) ->
        MushafPageSlice(
          pageNumber = pageNum,
          juzNumber = pageAyahs.firstOrNull()?.juz?.coerceAtLeast(1) ?: 1,
          ayahs = pageAyahs,
        )
      }
  }

  val isThisSurahActive = playbackState.surahNumber == surah.meta.number

  LaunchedEffect(targetAyahNumber, surah.meta.number, isMushafMode) {
    if (targetAyahNumber != null) {
      if (isMushafMode) {
        val pageIdx = pageSlices.indexOfFirst { slice ->
          slice.ayahs.any { it.numberInSurah == targetAyahNumber }
        }
        if (pageIdx >= 0) {
          listState.animateScrollToItem(pageIdx + 1)
        }
      } else {
        val idx = surah.ayahs.indexOfFirst { it.numberInSurah == targetAyahNumber }
        if (idx >= 0) {
          val offset = if (surah.meta.number != 1 && surah.meta.number != 9) 2 else 1
          listState.animateScrollToItem(idx + offset)
        }
      }
      onClearTargetAyah()
    }
  }

  LaunchedEffect(playbackState.currentAyahIndex, isThisSurahActive, isMushafMode) {
    if (isThisSurahActive && playbackState.currentAyahIndex >= 0) {
      if (isMushafMode) {
        val curAyah = surah.ayahs.getOrNull(playbackState.currentAyahIndex)
        if (curAyah != null) {
          val pageIdx = pageSlices.indexOfFirst { it.pageNumber == curAyah.page }
          if (pageIdx >= 0) listState.animateScrollToItem(pageIdx + 1)
        }
      } else {
        val offset = if (surah.meta.number != 1 && surah.meta.number != 9) 2 else 1
        listState.animateScrollToItem(playbackState.currentAyahIndex + offset)
      }
    }
  }

  LazyColumn(
    state = listState,
    modifier = Modifier
      .fillMaxSize()
      .testTag("mushaf_reader_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "surah_header_card", contentType = "header") {
      val isArabicUi = language == AppLanguage.AR || language == AppLanguage.UR
      val firstJuz = pageSlices.firstOrNull()?.juzNumber ?: surah.ayahs.firstOrNull()?.juz ?: 1
      val juzLabel = if (isArabicUi) "الجزء $firstJuz" else "Juz $firstJuz"

      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      ) {
        Column {
          // Ornate cerulean & metallic gold Mihrab Surah ribbon header matching Screen 3
          TahaQuranMihrabRibbon(
            surahArabicName = surah.meta.arabicName,
            juzSubtitle = "$juzLabel • ${surah.ayahs.size} ${strings.ayahsLabel}",
          )
          Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("quran_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = strings.cancel,
                )
              }
              Column {
                Text(
                  text = "${surah.meta.number}. ${surah.meta.englishName}",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                  text = "${surah.meta.englishTranslation} • ${surah.ayahs.size} ${strings.ayahsLabel}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              CurrentReadingBookmarkButton(
                listState = listState,
                surah = surah,
                pageSlices = pageSlices,
                isMushafMode = isMushafMode,
                bookmarkedAyahs = bookmarkedAyahs,
                saveCurrentPositionDesc = bookmarksCopy.saveCurrentPositionDesc,
                onToggleBookmark = onToggleBookmark,
              )
              IconButton(
                onClick = { showBookmarksSheet = true },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("surah_open_bookmarks_sheet"),
              ) {
                Icon(
                  imageVector = Icons.Default.Bookmarks,
                  contentDescription = bookmarksCopy.openBookmarksDesc,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              IconButton(
                onClick = {
                  val firstPage = pageSlices.firstOrNull()?.pageNumber ?: 1
                  onOpenFullScreenMushaf(firstPage)
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("surah_open_fullscreen_mushaf"),
              ) {
                Icon(
                  imageVector = Icons.Default.Fullscreen,
                  contentDescription = strings.fullScreenMushafLabel,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              if (isMushafMode) {
                IconButton(
                  onClick = onToggleMushafPaperTheme,
                  modifier = Modifier.testTag("mushaf_paper_toggle"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Contrast,
                    contentDescription = strings.mushafPaperThemeLabel,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              if (surah.isOfflineCached) {
                Icon(
                  imageVector = Icons.Default.OfflinePin,
                  contentDescription = strings.offlineReady,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          Spacer(Modifier.height(8.dp))

          // Mushaf View vs Ayah List Mode toggle
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = isMushafMode,
              onClick = { onSetMushafMode(true) },
              leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text(strings.mushafViewLabel) },
              modifier = Modifier.weight(1f).testTag("mode_mushaf_chip"),
            )
            FilterChip(
              selected = !isMushafMode,
              onClick = { onSetMushafMode(false) },
              leadingIcon = { Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text(strings.ayahListViewLabel) },
              modifier = Modifier.weight(1f).testTag("mode_ayah_list_chip"),
            )
          }

          Spacer(Modifier.height(8.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = tajweedHighlightEnabled,
              onClick = onToggleTajweed,
              leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = {
                Text(if (language == AppLanguage.AR || language == AppLanguage.UR) "التجويد" else "Tajweed")
              },
              modifier = Modifier.testTag("surah_tajweed_chip"),
            )
            FilterChip(
              selected = hifzHideMode,
              onClick = {
                val next = !hifzHideMode
                hifzHideMode = next
                onSetHifzModeEnabled(next)
                if (!next) {
                  revealedAyahNums = emptySet()
                  revealedWordsByAyah = emptyMap()
                }
                if (next && isMushafMode) onSetMushafMode(false)
              },
              leadingIcon = {
                Icon(
                  imageVector = if (hifzHideMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = {
                Text(if (language == AppLanguage.AR || language == AppLanguage.UR) "اختبار الحفظ" else "Hifz Test")
              },
              modifier = Modifier.testTag("surah_hifz_mode_chip"),
            )
            QuranTranslationEdition.entries.forEach { edition ->
              FilterChip(
                selected = selectedTranslationEdition == edition,
                onClick = { onSelectTranslationEdition(edition) },
                label = { Text(edition.displayName) },
                modifier = Modifier.testTag("translation_edition_${edition.editionId}"),
              )
            }
            IconButton(
              onClick = onDownloadSurahTranslation,
              enabled = !isDownloadingTranslation,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("surah_translation_download_button"),
            ) {
              if (isDownloadingTranslation) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              } else {
                Icon(
                  imageVector = if (isCurrentSurahTranslationCached) Icons.Default.OfflinePin else Icons.Default.Download,
                  contentDescription = "Cache Surah translation offline",
                  tint = if (isCurrentSurahTranslationCached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Spacer(Modifier.height(8.dp))

          LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(QuranReciter.entries, key = { it.name }) { reciter ->
              FilterChip(
                selected = selectedReciter == reciter,
                onClick = { onSelectReciter(reciter) },
                label = { Text(reciter.localizedName(isArabicUi), maxLines = 1) },
              )
            }
          }

          Spacer(Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  if (isThisSurahActive && (playbackState.isPlaying || playbackState.isBuffering)) {
                    onTogglePlayPause()
                  } else {
                    onPlaySurah()
                  }
                },
                modifier = Modifier.testTag("play_surah_button"),
              ) {
                Icon(
                  imageVector = if (isThisSurahActive && playbackState.isPlaying) {
                    Icons.Default.Pause
                  } else {
                    Icons.Default.PlayArrow
                  },
                  contentDescription = null,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  if (isThisSurahActive && playbackState.isPlaying) strings.pauseAudio else strings.playSurah
                )
              }

              IconButton(
                onClick = {
                  if (isDownloadingThisSurah) onCancelAudioDownload() else onDownloadSurahAudio()
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("surah_download_audio_button"),
              ) {
                if (isDownloadingThisSurah) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                  Icon(
                    imageVector = Icons.Default.OfflinePin,
                    contentDescription = strings.offlineReady,
                    tint = if (isSurahAudioOfflineReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              TextButton(
                onClick = { onAdjustFontSize(-2f) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("font_decrease_button"),
              ) {
                Text("A-", style = MaterialTheme.typography.labelLarge)
              }
              Text(
                text = "${arabicFontSizeSp.toInt()}sp",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              TextButton(
                onClick = { onAdjustFontSize(2f) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("font_increase_button"),
              ) {
                Text("A+", style = MaterialTheme.typography.labelLarge)
              }
            }
          }

          if (hifzHideMode) {
            Spacer(Modifier.height(10.dp))
            val matchingHifz = remember(hifzEntries, surah.meta.number) {
              hifzEntries.firstOrNull { it.surahNumber == surah.meta.number }
            }
            HifzControlStrip(
              surahNumber = surah.meta.number,
              surahNameAr = surah.meta.arabicName,
              surahNameEn = surah.meta.englishName,
              totalAyahsInSurah = surah.ayahs.size,
              maskMode = localHifzMaskMode,
              playbackState = playbackState,
              matchingEntry = matchingHifz,
              language = language,
              onSelectMaskMode = { mode ->
                localHifzMaskMode = mode
                onSetHifzMaskMode(mode)
              },
              onSetRepeatPerAyah = onSetRepeatPerAyah,
              onSetAyahLoopRange = onSetAyahLoopRange,
              onHideAllRevealed = {
                revealedAyahNums = emptySet()
                revealedWordsByAyah = emptyMap()
              },
              onSaveMemorizedRange = { startA, endA ->
                onSaveHifzRange(
                  surah.meta.number,
                  surah.meta.arabicName,
                  surah.meta.englishName,
                  startA,
                  endA,
                )
              },
              onRecordReview = onRecordHifzReview,
            )
          }

          if (activeAudioDownload?.surahNumber == surah.meta.number && activeAudioDownload.errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("surah_audio_download_error_banner"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = activeAudioDownload.errorMessage,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                TextButton(
                  onClick = onDownloadSurahAudio,
                  modifier = Modifier.testTag("surah_audio_download_retry_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = if (isArabicUi) "إعادة المحاولة" else "Retry",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                IconButton(
                  onClick = onDismissAudioDownloadError,
                  modifier = Modifier.testTag("surah_audio_download_error_dismiss"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.cancel,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          if (isLoading) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              Spacer(Modifier.width(8.dp))
              Text(selectedReciter.localizedName(isArabicUi), style = MaterialTheme.typography.labelSmall)
            }
          }
          }
        }
      }
    }

    if (isMushafMode) {
      itemsIndexed(
        items = pageSlices,
        key = { _, slice -> "page_${slice.pageNumber}" },
        contentType = { _, _ -> "mushaf_page" },
      ) { index, slice ->
        MushafPageCard(
          surah = surah,
          pageSlice = slice,
          showSurahBanner = index == 0,
          arabicFontSizeSp = arabicFontSizeSp,
          isParchmentPaper = isMushafParchmentPaper,
          playbackState = playbackState,
          bookmarkedAyahs = bookmarkedAyahs,
          onPlayPageFirstAyah = onPlayAyahAt,
          onBookmarkPageFirstAyah = onToggleBookmark,
          tajweedHighlightEnabled = tajweedHighlightEnabled,
        )
      }
    } else {
      if (BundledQuranStore.shouldDisplayOpeningBasmalah(surah.meta.number)) {
        item(key = "basmala_header", contentType = "basmala") {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
              text = BundledQuranStore.CANONICAL_BASMALAH_UTHMANI,
              fontFamily = ScheherazadeNewFontFamily,
              fontSize = 26.sp,
              textAlign = TextAlign.Center,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            )
          }
        }
      }

      itemsIndexed(
        items = surah.ayahs,
        key = { _, ayah -> ayah.numberInSurah },
        contentType = { _, _ -> "ayah_card" },
      ) { index, ayah ->
        val isPlayingThisAyah = isThisSurahActive && playbackState.currentAyahIndex == index
        val isBookmarked = ayah.numberInSurah in bookmarkedAyahs
        val isHiddenForHifz = hifzHideMode && ayah.numberInSurah !in revealedAyahNums && !isPlayingThisAyah
        val revealedWords = revealedWordsByAyah[ayah.numberInSurah].orEmpty()
        AyahCard(
          surahName = surah.meta.englishName,
          surahArabicName = surah.meta.arabicName,
          surahNumber = surah.meta.number,
          ayah = ayah,
          arabicFontSizeSp = arabicFontSizeSp,
          isPlayingThisAyah = isPlayingThisAyah,
          isCurrentlyPlaying = isPlayingThisAyah && playbackState.isPlaying,
          isBookmarked = isBookmarked,
          tajweedHighlightEnabled = tajweedHighlightEnabled,
          isHiddenForHifz = isHiddenForHifz,
          hifzMaskMode = localHifzMaskMode,
          revealedWordIndices = revealedWords,
          isArabicUi = language == AppLanguage.AR || language == AppLanguage.UR,
          onToggleHifzReveal = {
            revealedAyahNums = if (ayah.numberInSurah in revealedAyahNums) {
              revealedAyahNums - ayah.numberInSurah
            } else {
              revealedAyahNums + ayah.numberInSurah
            }
            revealedWordsByAyah = revealedWordsByAyah - ayah.numberInSurah
          },
          onRevealHifzWord = { wordIdx ->
            val current = revealedWordsByAyah[ayah.numberInSurah].orEmpty()
            revealedWordsByAyah = revealedWordsByAyah + (ayah.numberInSurah to (current + wordIdx))
          },
          onRevealNextHifzWord = {
            val wordCount = ayah.arabicText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
            val current = revealedWordsByAyah[ayah.numberInSurah].orEmpty()
            val nextIdx = (1 until wordCount).firstOrNull { it !in current }
            if (nextIdx != null) {
              val updated = current + nextIdx
              revealedWordsByAyah = revealedWordsByAyah + (ayah.numberInSurah to updated)
              if (updated.size >= (wordCount - 1).coerceAtLeast(1)) {
                revealedAyahNums = revealedAyahNums + ayah.numberInSurah
              }
            } else {
              revealedAyahNums = revealedAyahNums + ayah.numberInSurah
            }
          },
          onPlayClick = {
            if (isPlayingThisAyah) onTogglePlayPause() else onPlayAyahAt(index)
          },
          onBookmarkClick = { onToggleBookmark(ayah) },
        )
      }
    }

    if (surah.meta.number == 114) {
      item(key = "surah_nas_khatm_duaa", contentType = "duaa_cta") {
        FilledTonalButton(
          onClick = onOpenDuaaKhatm,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("surah_nas_khatm_duaa_button"),
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(plusCopy.openDuaaKhatmLabel, fontWeight = FontWeight.Bold)
        }
      }
    }

    item(key = "surah_footer_nav", contentType = "footer") {
      val currentAyahForSave by remember(listState, surah, pageSlices, isMushafMode) {
        androidx.compose.runtime.derivedStateOf {
          resolveCurrentReadingAyah(
            firstVisibleItemIndex = listState.firstVisibleItemIndex,
            surah = surah,
            pageSlices = pageSlices,
            isMushafMode = isMushafMode,
          )
        }
      }
      MushafSurahFooterNav(
        surahNumber = surah.meta.number,
        onPreviousSurah = onPreviousSurah,
        onNextSurah = onNextSurah,
        onSaveBookmark = {
          currentAyahForSave?.let(onToggleBookmark)
        },
        isSaved = currentAyahForSave?.numberInSurah in bookmarkedAyahs,
        isArabic = language == AppLanguage.AR || language == AppLanguage.UR,
      )
    }

    item(key = "surah_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
  }

  if (showBookmarksSheet) {
    val activeAyah = resolveCurrentReadingAyah(
      firstVisibleItemIndex = listState.firstVisibleItemIndex,
      surah = surah,
      pageSlices = pageSlices,
      isMushafMode = isMushafMode,
    )
    val activePos = activeAyah?.let { ayah ->
      CurrentReadingPosition(
        surahNumber = surah.meta.number,
        surahEnglishName = surah.meta.englishName,
        surahArabicName = surah.meta.arabicName,
        ayahNumber = ayah.numberInSurah,
        pageNumber = ayah.page.coerceAtLeast(1),
        arabicSnippet = ayah.arabicText.take(80),
        isBookmarked = ayah.numberInSurah in bookmarkedAyahs,
      )
    }
    QuranBookmarksModalSheet(
      bookmarks = bookmarks,
      currentPosition = activePos,
      language = language,
      onSaveCurrentPosition = {
        activeAyah?.let(onToggleBookmark)
      },
      onSelectBookmark = { bm ->
        onOpenBookmark(bm)
      },
      onDeleteBookmark = onDeleteBookmark,
      onDismiss = { showBookmarksSheet = false },
    )
  }
}

private fun resolveCurrentReadingAyah(
  firstVisibleItemIndex: Int,
  surah: QuranSurahContent,
  pageSlices: List<MushafPageSlice>,
  isMushafMode: Boolean,
): QuranAyah? {
  return if (isMushafMode) {
    val sliceIdx = (firstVisibleItemIndex - 1).coerceIn(0, (pageSlices.lastIndex).coerceAtLeast(0))
    pageSlices.getOrNull(sliceIdx)?.ayahs?.firstOrNull() ?: surah.ayahs.firstOrNull()
  } else {
    val offset = if (surah.meta.number != 1 && surah.meta.number != 9) 2 else 1
    val ayahIdx = (firstVisibleItemIndex - offset).coerceIn(0, (surah.ayahs.lastIndex).coerceAtLeast(0))
    surah.ayahs.getOrNull(ayahIdx) ?: surah.ayahs.firstOrNull()
  }
}

@Composable
private fun CurrentReadingBookmarkButton(
  listState: androidx.compose.foundation.lazy.LazyListState,
  surah: QuranSurahContent,
  pageSlices: List<MushafPageSlice>,
  isMushafMode: Boolean,
  bookmarkedAyahs: Set<Int>,
  saveCurrentPositionDesc: String,
  onToggleBookmark: (QuranAyah) -> Unit,
) {
  val currentReadingAyah by remember(surah, pageSlices, isMushafMode, listState) {
    androidx.compose.runtime.derivedStateOf {
      resolveCurrentReadingAyah(
        firstVisibleItemIndex = listState.firstVisibleItemIndex,
        surah = surah,
        pageSlices = pageSlices,
        isMushafMode = isMushafMode,
      )
    }
  }
  val isBookmarked = currentReadingAyah?.numberInSurah in bookmarkedAyahs
  IconButton(
    onClick = { currentReadingAyah?.let(onToggleBookmark) },
    enabled = currentReadingAyah != null,
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .testTag("surah_save_position_bookmark"),
  ) {
    Icon(
      imageVector = if (isBookmarked) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
      contentDescription = saveCurrentPositionDesc,
      tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
    )
  }
}

@Composable
private fun AyahCard(
  surahName: String,
  surahArabicName: String,
  surahNumber: Int,
  ayah: QuranAyah,
  arabicFontSizeSp: Float,
  isPlayingThisAyah: Boolean,
  isCurrentlyPlaying: Boolean,
  isBookmarked: Boolean,
  tajweedHighlightEnabled: Boolean = false,
  isHiddenForHifz: Boolean = false,
  hifzMaskMode: HifzMaskMode = HifzMaskMode.FULL_AYAH,
  revealedWordIndices: Set<Int> = emptySet(),
  isArabicUi: Boolean = false,
  onToggleHifzReveal: () -> Unit = {},
  onRevealHifzWord: (Int) -> Unit = {},
  onRevealNextHifzWord: () -> Unit = {},
  onPlayClick: () -> Unit,
  onBookmarkClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val bg = if (isPlayingThisAyah) {
    MaterialTheme.colorScheme.primaryContainer
  } else {
    MaterialTheme.colorScheme.surfaceContainer
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ayah_card_${surahNumber}_${ayah.numberInSurah}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = bg),
    border = if (isPlayingThisAyah) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else null,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        ) {
          Text(
            text = "${surahNumber}:${ayah.numberInSurah}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              IslamicGreetingCardHelper.shareAyahImageCard(
                context = context,
                surahArabicName = surahArabicName,
                surahEnglishName = surahName,
                surahNumber = surahNumber,
                ayahNumber = ayah.numberInSurah,
                arabicText = ayah.arabicText,
                translationText = ayah.translationText,
                useArabic = isArabicUi,
              )
            },
            modifier = Modifier.testTag("share_ayah_image_${ayah.numberInSurah}"),
          ) {
            Icon(
              imageVector = Icons.Default.Image,
              contentDescription = if (isArabicUi) "مشاركة الآية كصورة" else "Share Ayah as image",
              modifier = Modifier.size(19.dp),
            )
          }

          IconButton(
            onClick = {
              val text = "${ayah.arabicText}\n\n${ayah.translationText}\n— $surahName (${surahNumber}:${ayah.numberInSurah})"
              val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
              }
              runCatching {
                val chooser = Intent.createChooser(intent, strings.shareAyah).apply {
                  if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  }
                }
                context.startActivity(chooser)
              }
            },
            modifier = Modifier.testTag("share_ayah_${ayah.numberInSurah}"),
          ) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = strings.shareAyah,
              modifier = Modifier.size(19.dp),
            )
          }

          IconButton(
            onClick = onBookmarkClick,
            modifier = Modifier.testTag("bookmark_ayah_${ayah.numberInSurah}"),
          ) {
            Icon(
              imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
              contentDescription = strings.bookmarksLabel,
              tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          FilledTonalIconButton(
            onClick = onPlayClick,
            modifier = Modifier.testTag("play_ayah_${ayah.numberInSurah}"),
          ) {
            Icon(
              imageVector = if (isCurrentlyPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = if (isCurrentlyPlaying) strings.pauseAudio else strings.playSurah,
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      val arabicColor = if (isPlayingThisAyah) {
        MaterialTheme.colorScheme.onPrimaryContainer
      } else {
        MaterialTheme.colorScheme.onSurface
      }
      val isDarkBg = MaterialTheme.colorScheme.background.luminance() < 0.5f

      if (isHiddenForHifz) {
        HifzMaskedAyahContent(
          ayahNumber = ayah.numberInSurah,
          arabicText = ayah.arabicText,
          arabicFontSizeSp = arabicFontSizeSp,
          arabicColor = arabicColor,
          maskMode = hifzMaskMode,
          isFullAyahRevealed = false,
          revealedWordIndices = revealedWordIndices,
          isArabicUi = isArabicUi,
          onToggleFullAyahReveal = onToggleHifzReveal,
          onRevealWord = onRevealHifzWord,
          onRevealNextWord = onRevealNextHifzWord,
        )
      } else {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          if (tajweedHighlightEnabled) {
            val styledText = remember(ayah.arabicText, arabicColor, isDarkBg) {
              TajweedHighlighter.formatAnnotatedAyah(
                text = ayah.arabicText,
                defaultColor = arabicColor,
                isDarkSurface = isDarkBg,
              )
            }
            Text(
              text = styledText,
              fontFamily = ScheherazadeNewFontFamily,
              fontSize = arabicFontSizeSp.sp,
              lineHeight = (arabicFontSizeSp * 1.75f).sp,
              textAlign = TextAlign.Right,
              modifier = Modifier.fillMaxWidth(),
            )
          } else {
            Text(
              text = ayah.arabicText,
              fontFamily = ScheherazadeNewFontFamily,
              fontSize = arabicFontSizeSp.sp,
              lineHeight = (arabicFontSizeSp * 1.75f).sp,
              textAlign = TextAlign.Right,
              color = arabicColor,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        if (ayah.translationText.isNotBlank()) {
          Spacer(Modifier.height(10.dp))
          Text(
            text = ayah.translationText,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isPlayingThisAyah) {
              MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
      }
    }
  }
}

@Composable
internal fun QuranAudioMiniBar(
  playback: QuranPlaybackState,
  onTogglePlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onStop: () -> Unit,
  onOpenPlayingSurah: () -> Unit,
) {
  val strings = LocalAppStrings.current
  Surface(
    tonalElevation = 6.dp,
    shadowElevation = 6.dp,
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("quran_mini_player"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(enabled = playback.surahNumber != null, onClick = onOpenPlayingSurah)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        if (playback.errorMessage != null) {
          Text(
            text = playback.errorMessage,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        } else {
          Text(
            text = "${playback.surahName} • ${playback.currentAyahNumber}/${playback.totalAyahs}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = playback.reciter.localizedName(LocalLayoutDirection.current == LayoutDirection.Rtl),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, enabled = playback.currentAyahIndex > 0) {
          Icon(Icons.Default.SkipPrevious, contentDescription = null)
        }
        if (playback.isBuffering) {
          Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
          }
        } else {
          IconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.testTag("mini_player_play_pause"),
          ) {
            Icon(
              imageVector = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = if (playback.isPlaying) strings.pauseAudio else strings.playSurah,
            )
          }
        }
        IconButton(onClick = onNext, enabled = playback.currentAyahIndex + 1 < playback.totalAyahs) {
          Icon(Icons.Default.SkipNext, contentDescription = null)
        }
        IconButton(
          onClick = onStop,
          modifier = Modifier.testTag("mini_player_stop"),
        ) {
          Icon(Icons.Default.Stop, contentDescription = strings.stopAudio)
        }
      }
    }
  }
}
