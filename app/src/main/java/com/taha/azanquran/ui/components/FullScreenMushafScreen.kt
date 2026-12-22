package com.taha.azanquran.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AudioDownloadProgress
import com.taha.azanquran.domain.model.DownloadedSurahAudioInfo
import com.taha.azanquran.domain.model.MushafPageData
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.model.QuranWordSearchHit
import com.taha.azanquran.data.local.AyahNotesStore
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.BundledTafsirStore
import com.taha.azanquran.domain.quran.MadinaMushafPageCache
import com.taha.azanquran.domain.quran.MushafEdition
import com.taha.azanquran.domain.quran.MushafEditionPackManager
import com.taha.azanquran.domain.quran.OnlineTafsirRepository
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranJuzInfo
import com.taha.azanquran.domain.quran.QuranSpecialData
import com.taha.azanquran.domain.quran.QuranWordByWordRepository
import com.taha.azanquran.domain.quran.TafsirBook
import com.taha.azanquran.domain.quran.TajweedHighlighter
import com.taha.azanquran.domain.quran.WordByWordEntry
import com.taha.azanquran.domain.quran.WordByWordLoadResult
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.notifications.IslamicGreetingCardHelper
import com.taha.azanquran.localization.EnhancementCopy
import com.taha.azanquran.localization.EnhancementScreenCopy
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.QuranPlusCopy
import com.taha.azanquran.localization.QuranPlusStrings
import com.taha.azanquran.ui.theme.AmiriFontFamily
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import kotlinx.coroutines.launch

// Mushaf edition packs are not shipped in 4.0.1: the mushaf-editions release does not
// exist yet and non-Madina pages are not rendered. Keep false until both are done.
private const val MUSHAF_EDITIONS_ENABLED = false

@Composable
fun FullScreenMushafScreen(
  currentPage: Int,
  surahs: List<QuranSurahMeta>,
  bookmarks: List<QuranBookmark>,
  arabicFontSizeSp: Float,
  isParchmentPaper: Boolean,
  selectedReciter: QuranReciter,
  playbackState: QuranPlaybackState,
  onPageChanged: (Int) -> Unit,
  onSelectSurahForPage: (Int) -> Unit,
  onSelectJuzForPage: (QuranJuzInfo) -> Unit,
  onToggleBookmarkForPage: (Int) -> Unit,
  onTogglePaperTheme: () -> Unit,
  onAdjustFontSize: (Float) -> Unit,
  onPlayPage: (Int) -> Unit,
  onTogglePlayPause: () -> Unit,
  onClose: () -> Unit,
  readingTheme: MushafReadingTheme = if (isParchmentPaper) MushafReadingTheme.CLASSIC_CREAM else MushafReadingTheme.DARK_NIGHT,
  onSelectReadingTheme: (MushafReadingTheme) -> Unit = { onTogglePaperTheme() },
  onToggleBookmarkForAyah: (QuranSurahMeta, QuranAyah, Int) -> Unit = { _, _, page -> onToggleBookmarkForPage(page) },
  language: AppLanguage = AppLanguage.EN,
  wordSearchResults: List<QuranWordSearchHit> = emptyList(),
  isSearchingWords: Boolean = false,
  onWordSearchQueryChange: (String) -> Unit = {},
  downloadedSurahs: Map<Int, DownloadedSurahAudioInfo> = emptyMap(),
  activeAudioDownload: AudioDownloadProgress? = null,
  onSelectReciter: (QuranReciter) -> Unit = {},
  onDownloadSurahAudio: (Int) -> Unit = {},
  onDeleteSurahAudio: (Int) -> Unit = {},
  onCancelAudioDownload: () -> Unit = {},
  onPlayNextAyah: () -> Unit = {},
  onPlayPreviousAyah: () -> Unit = {},
  onStopAudio: () -> Unit = {},
  onPlaySurahFromStart: (Int) -> Unit = {},
  totalSearchOccurrences: Int = wordSearchResults.size,
  selectedSearchSurahFilter: Int? = null,
  selectedSearchJuzFilter: Int? = null,
  highlightedSearchAyah: Pair<Int, Int>? = null,
  onSelectSearchSurahFilter: (Int?) -> Unit = {},
  onSelectSearchJuzFilter: (Int?) -> Unit = {},
  onClearSearchFilters: () -> Unit = {},
  onSelectAyahSearchResult: (surahNumber: Int, ayahNumber: Int, pageNumber: Int) -> Unit = { _, _, page ->
    onPageChanged(page)
  },
  tajweedHighlightEnabled: Boolean = false,
  onToggleTajweed: () -> Unit = {},
  onSetPlaybackSpeed: (Float) -> Unit = {},
  onSetRepeatPerAyah: (Int) -> Unit = {},
  onSetAyahLoopRange: (Int?, Int?) -> Unit = { _, _ -> },
  onSetSleepTimer: (Int?) -> Unit = {},
  onDeleteBookmark: ((QuranBookmark) -> Unit)? = null,
  searchHistory: List<String> = emptyList(),
  onSaveSearchQuery: (String) -> Unit = {},
  onDeleteSearchQuery: (String) -> Unit = {},
  onDownloadReciterPack: (QuranReciter) -> Unit = {},
  hifzEntries: List<com.taha.azanquran.data.local.HifzProgressEntity> = emptyList(),
  hifzMaskMode: com.taha.azanquran.data.local.HifzMaskMode = com.taha.azanquran.data.local.HifzMaskMode.FULL_AYAH,
  onSelectHifzMaskMode: (com.taha.azanquran.data.local.HifzMaskMode) -> Unit = {},
  onSaveHifzRange: (surahNumber: Int, surahNameAr: String, surahNameEn: String, startAyah: Int, endAyah: Int) -> Unit = { _, _, _, _, _ -> },
  onRecordHifzReview: (entryId: String, rememberedWell: Boolean) -> Unit = { _, _ -> },
  onPlayFromAyah: (surahMeta: QuranSurahMeta, ayahNumber: Int) -> Unit = { _, _ -> },
) {
  BackHandler { onClose() }

  val strings = LocalAppStrings.current
  val enhancementCopy = remember(language) { EnhancementCopy.forLanguage(language) }
  val plusCopy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val clampedInitial = currentPage.coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
  val pagerState = rememberPagerState(
    initialPage = clampedInitial - 1,
    pageCount = { BundledQuranStore.TOTAL_MUSHAF_PAGES },
  )

  var showControls by remember { mutableStateOf(true) }
  var showIndexSheet by remember { mutableStateOf(false) }
  var indexSheetInitialTab by remember { mutableStateOf(0) }
  var showAudioSheet by remember { mutableStateOf(false) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showEditionPickerSheet by remember { mutableStateOf(false) }
  var activeMushafEdition by remember(context) {
    mutableStateOf(MushafEditionPackManager.resolveEffectiveEdition(context))
  }
  var showDuaaKhatmSheet by remember { mutableStateOf(false) }
  var selectedTafsirTarget by remember { mutableStateOf<Pair<QuranSurahMeta, QuranAyah>?>(null) }
  var localHighlightedAyah by remember(highlightedSearchAyah) { mutableStateOf(highlightedSearchAyah) }
  var hifzHideMode by remember { mutableStateOf(false) }
  var wbwModeEnabled by remember { mutableStateOf(false) }
  var localHifzMaskMode by remember(hifzMaskMode) { mutableStateOf(hifzMaskMode) }
  var revealedHifzAyahKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
  var revealedWordCountsByAyahKey by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
  var showVoiceCoach by remember { mutableStateOf(false) }
  var voiceMatchedAyahKeys by remember(pagerState.currentPage) { mutableStateOf<Set<String>>(emptySet()) }
  val mushafHintPrefs = remember(context) {
    context.getSharedPreferences("taha_mushaf_hints", Context.MODE_PRIVATE)
  }
  var showTafsirLongPressHint by remember(mushafHintPrefs) {
    mutableStateOf(!mushafHintPrefs.getBoolean("tafsir_long_press_hint_seen", false))
  }
  val dismissTafsirHint: () -> Unit = {
    if (showTafsirLongPressHint) {
      showTafsirLongPressHint = false
      mushafHintPrefs.edit().putBoolean("tafsir_long_press_hint_seen", true).apply()
    }
  }

  LaunchedEffect(selectedTafsirTarget) {
    if (selectedTafsirTarget != null) {
      dismissTafsirHint()
    }
  }

  LaunchedEffect(currentPage) {
    val targetIdx = (currentPage - 1).coerceIn(0, BundledQuranStore.TOTAL_MUSHAF_PAGES - 1)
    if (pagerState.currentPage != targetIdx) {
      pagerState.scrollToPage(targetIdx)
    }
  }

  LaunchedEffect(pagerState.settledPage) {
    val settled = pagerState.settledPage + 1
    if (settled != currentPage) {
      onPageChanged(settled)
    }
  }

  LaunchedEffect(playbackState.currentPageNumber, playbackState.isPlaying, playbackState.isBuffering) {
    val playbackPage = playbackState.currentPageNumber
    if ((playbackState.isPlaying || playbackState.isBuffering) &&
      playbackPage in 1..BundledQuranStore.TOTAL_MUSHAF_PAGES
    ) {
      val targetIdx = playbackPage - 1
      if (pagerState.currentPage != targetIdx) {
        pagerState.animateScrollToPage(targetIdx)
      }
    }
  }

  val activePageNumber = pagerState.currentPage + 1
  val activePageData by produceState<MushafPageData?>(
    initialValue = null,
    key1 = activePageNumber,
    key2 = selectedReciter,
  ) {
    value = withContext(Dispatchers.IO) {
      BundledQuranStore.getMushafPage(activePageNumber, selectedReciter, context.applicationContext)
    }
  }

  val palette = remember(readingTheme) { paletteFor(readingTheme) }
  val paperBg = palette.paperBg
  val innerTint = palette.innerTint
  val inkColor = palette.inkColor
  val goldAccent = palette.goldAccent
  val emeraldAccent = palette.emeraldAccent
  val highlightBg = palette.highlightBg
  val barSurface = palette.barSurface

  val firstAyahOnPage = activePageData?.sections?.firstOrNull()?.ayahs?.firstOrNull()
  val primarySurahNum = activePageData?.primarySurah?.number
  val isPageBookmarked = remember(bookmarks, primarySurahNum, firstAyahOnPage) {
    firstAyahOnPage != null && bookmarks.any {
      it.surahNumber == primarySurahNum && it.ayahNumber == firstAyahOnPage.numberInSurah
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(paperBg)
      .testTag("fullscreen_mushaf_container"),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top Immersive Controls
      AnimatedVisibility(
        visible = showControls,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("mushaf_fs_top_bar"),
      ) {
        Surface(
          color = barSurface,
          tonalElevation = 6.dp,
          shadowElevation = 6.dp,
          border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .statusBarsPadding()
              .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              IconButton(
                onClick = onClose,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("mushaf_fs_close_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = strings.closeLabel,
                  tint = inkColor,
                )
              }
              Column(
                modifier = Modifier
                  .weight(1f)
                  .padding(horizontal = 4.dp)
                  .testTag("mushaf_fs_title_column"),
              ) {
                Text(
                  text = activePageData?.primarySurah?.arabicName ?: "المصحف الشريف",
                  fontFamily = AmiriFontFamily,
                  fontSize = 17.sp,
                  fontWeight = FontWeight.Bold,
                  color = inkColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_fs_surah_title"),
                )
                val juzNum = activePageData?.juzNumber ?: 1
                val hizbNum = (((activePageData?.hizbQuarter ?: 1) - 1) / 4) + 1
                Text(
                  text = "${strings.mushafPageLabel} $activePageNumber • ${strings.mushafJuzLabel} $juzNum • ${strings.hizbLabel} $hizbNum",
                  style = MaterialTheme.typography.labelSmall,
                  color = emeraldAccent,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              val isCurrentSurahOfflineReady = primarySurahNum != null && downloadedSurahs[primarySurahNum]?.isComplete == true
              val isRtlLang = language == AppLanguage.AR || language == AppLanguage.UR
              IconButton(
                onClick = { wbwModeEnabled = !wbwModeEnabled },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("mushaf_wbw_mode_toggle"),
              ) {
                Icon(
                  imageVector = Icons.Default.Translate,
                  contentDescription = if (isRtlLang) "كلمة بكلمة" else "Word by Word",
                  tint = if (wbwModeEnabled) goldAccent else emeraldAccent,
                  modifier = Modifier.size(22.dp),
                )
              }
              IconButton(
                onClick = { onToggleBookmarkForPage(activePageNumber) },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("mushaf_fs_bookmark_button"),
              ) {
                Icon(
                  imageVector = if (isPageBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                  contentDescription = if (isPageBookmarked) strings.removeBookmarkLabel else strings.addBookmarkLabel,
                  tint = if (isPageBookmarked) goldAccent else inkColor,
                  modifier = Modifier.size(22.dp),
                )
              }
              Box {
                IconButton(
                  onClick = { showOverflowMenu = true },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("mushaf_fs_overflow_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = if (isRtlLang) "المزيد من الخيارات" else "More options",
                    tint = inkColor,
                    modifier = Modifier.size(22.dp),
                  )
                }
                DropdownMenu(
                  expanded = showOverflowMenu,
                  onDismissRequest = { showOverflowMenu = false },
                  modifier = Modifier.testTag("mushaf_fs_overflow_menu"),
                ) {
                  DropdownMenuItem(
                    text = { Text(text = strings.mushafIndexTitle) },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                        contentDescription = null,
                        tint = emeraldAccent,
                      )
                    },
                    onClick = {
                      indexSheetInitialTab = 0
                      showIndexSheet = true
                      showOverflowMenu = false
                    },
                    modifier = Modifier.testTag("mushaf_fs_index_button"),
                  )
                  DropdownMenuItem(
                    text = { Text(text = plusCopy.searchIconDesc) },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = emeraldAccent,
                      )
                    },
                    onClick = {
                      indexSheetInitialTab = 0
                      showIndexSheet = true
                      showOverflowMenu = false
                    },
                    modifier = Modifier.testTag("mushaf_fs_search_button"),
                  )
                  DropdownMenuItem(
                    text = { Text(text = enhancementCopy.offlineAudioTitle) },
                    leadingIcon = {
                      Icon(
                        imageVector = if (isCurrentSurahOfflineReady) Icons.Default.OfflinePin else Icons.Default.DownloadForOffline,
                        contentDescription = null,
                        tint = if (isCurrentSurahOfflineReady) emeraldAccent else goldAccent,
                      )
                    },
                    onClick = {
                      showAudioSheet = true
                      showOverflowMenu = false
                    },
                    modifier = Modifier.testTag("mushaf_fs_audio_manager_button"),
                  )
                  if (MUSHAF_EDITIONS_ENABLED) {
                    DropdownMenuItem(
                      text = {
                        Text(
                          text = if (isRtlLang) "طبعة المصحف" else "Mushaf Edition",
                        )
                      },
                      leadingIcon = {
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.MenuBook,
                          contentDescription = null,
                          tint = emeraldAccent,
                        )
                      },
                      onClick = {
                        showEditionPickerSheet = true
                        showOverflowMenu = false
                      },
                      modifier = Modifier.testTag("mushaf_fs_edition_button"),
                    )
                  }
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = if (isRtlLang) "مدقق التلاوة الصوتي" else "Voice Recitation Coach",
                        fontWeight = if (showVoiceCoach) FontWeight.Bold else FontWeight.Normal,
                      )
                    },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = if (showVoiceCoach) goldAccent else emeraldAccent,
                      )
                    },
                    trailingIcon = if (showVoiceCoach) {
                      {
                        Icon(
                          imageVector = Icons.Default.Check,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                    } else null,
                    onClick = {
                      showVoiceCoach = !showVoiceCoach
                      if (!showVoiceCoach) {
                        voiceMatchedAyahKeys = emptySet()
                      }
                      showOverflowMenu = false
                    },
                    modifier = Modifier.testTag("mushaf_fs_voice_coach_button"),
                  )
                  HorizontalDivider()
                  MushafReadingTheme.entries.forEach { option ->
                    val optionPalette = paletteFor(option)
                    val optionTag = when (option) {
                      MushafReadingTheme.CLASSIC_CREAM -> "mushaf_theme_classic_cream"
                      MushafReadingTheme.WARM_SEPIA -> "mushaf_theme_warm_sepia"
                      MushafReadingTheme.DARK_NIGHT -> "mushaf_theme_dark_night"
                    }
                    DropdownMenuItem(
                      text = {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                          Surface(
                            shape = CircleShape,
                            color = optionPalette.swatchColor,
                            border = BorderStroke(1.2.dp, optionPalette.goldAccent),
                            modifier = Modifier.size(18.dp),
                          ) {}
                          Text(
                            text = enhancementCopy.mushafThemeLabel(option),
                            fontWeight = if (readingTheme == option) FontWeight.Bold else FontWeight.Normal,
                          )
                        }
                      },
                      trailingIcon = if (readingTheme == option) {
                        {
                          Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                      } else null,
                      onClick = {
                        onSelectReadingTheme(option)
                        showOverflowMenu = false
                      },
                      modifier = Modifier.testTag(optionTag),
                    )
                  }
                  HorizontalDivider()
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = if (isRtlLang) "أحكام التجويد بالألوان" else "Tajweed Colors",
                        fontWeight = if (tajweedHighlightEnabled) FontWeight.Bold else FontWeight.Normal,
                      )
                    },
                    trailingIcon = if (tajweedHighlightEnabled) {
                      {
                        Icon(
                          imageVector = Icons.Default.Check,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                    } else null,
                    onClick = {
                      onToggleTajweed()
                      showOverflowMenu = false
                    },
                    modifier = Modifier.testTag("mushaf_tajweed_toggle"),
                  )
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = if (isRtlLang) "وضع اختبار الحفظ (إخفاء الآيات)" else "Hifz Test Mode (Hide Ayahs)",
                        fontWeight = if (hifzHideMode) FontWeight.Bold else FontWeight.Normal,
                      )
                    },
                    leadingIcon = {
                      Icon(
                        imageVector = if (hifzHideMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = if (hifzHideMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    },
                    trailingIcon = if (hifzHideMode) {
                      {
                        Icon(
                          imageVector = Icons.Default.Check,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                    } else null,
                    onClick = {
                      hifzHideMode = !hifzHideMode
                      if (!hifzHideMode) {
                        revealedHifzAyahKeys = emptySet()
                        revealedWordCountsByAyahKey = emptyMap()
                      }
                      showOverflowMenu = false
                    },
                    modifier = Modifier.testTag("mushaf_hifz_mode_toggle"),
                  )
                }
              }
            }
          }
        }
      }

      AnimatedVisibility(
        visible = showVoiceCoach,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        MushafVoiceCoachBar(
          pageData = activePageData,
          language = language,
          inkColor = inkColor,
          goldAccent = goldAccent,
          emeraldAccent = emeraldAccent,
          onMatchedAyahsChanged = { voiceMatchedAyahKeys = it },
          onDismiss = {
            showVoiceCoach = false
            voiceMatchedAyahKeys = emptySet()
          },
        )
      }

      AnimatedVisibility(
        visible = showTafsirLongPressHint,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 4.dp)
          .testTag("mushaf_tafsir_long_press_hint"),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = barSurface,
          tonalElevation = 2.dp,
          border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = emeraldAccent,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = if (language == AppLanguage.AR || language == AppLanguage.UR) {
                  "اضغط مطوّلاً على أي آية للتفسير • اسحب أو اضغط الحواف لتقليب الصفحات"
                } else {
                  "Long-press any Ayah for Tafsir • Swipe or tap edges to turn pages"
                },
                style = MaterialTheme.typography.labelMedium,
                color = inkColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = dismissTafsirHint,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("mushaf_tafsir_hint_dismiss"),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = strings.closeLabel,
                tint = inkColor.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      // Authentic RTL Mushaf Page Flipper
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .then(if (!showControls) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier),
      ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          HorizontalPager(
            state = pagerState,
            modifier = Modifier
              .fillMaxSize()
              .testTag("mushaf_fs_pager"),
          ) { pageIdx ->
            val pageNum = pageIdx + 1
            val pageData by produceState<MushafPageData?>(
              initialValue = null,
              key1 = pageNum,
              key2 = selectedReciter,
            ) {
              value = withContext(Dispatchers.IO) {
                BundledQuranStore.getMushafPage(pageNum, selectedReciter, context.applicationContext)
              }
            }
            if (pageData != null) {
              val renderTextSurface: @Composable () -> Unit = {
                AuthenticMushafPageSurface(
                  pageData = pageData!!,
                  arabicFontSizeSp = arabicFontSizeSp,
                  paperBg = paperBg,
                  innerTint = innerTint,
                  inkColor = inkColor,
                  goldAccent = goldAccent,
                  emeraldAccent = emeraldAccent,
                  highlightBg = highlightBg,
                  playbackState = playbackState,
                  highlightedSearchAyah = localHighlightedAyah,
                  plusCopy = plusCopy,
                  tafsirHint = enhancementCopy.tafsirTapHint,
                  tajweedHighlightEnabled = tajweedHighlightEnabled,
                  isDarkPaper = readingTheme == MushafReadingTheme.DARK_NIGHT,
                  hifzHideMode = hifzHideMode,
                  hifzMaskMode = localHifzMaskMode,
                  revealedHifzAyahKeys = revealedHifzAyahKeys,
                  revealedWordCountsByAyahKey = revealedWordCountsByAyahKey,
                  voiceMatchedAyahKeys = voiceMatchedAyahKeys,
                  onToggleHifzRevealAyah = { key ->
                    if (localHifzMaskMode == com.taha.azanquran.data.local.HifzMaskMode.PROGRESSIVE_WORDS && key !in revealedHifzAyahKeys) {
                      val curExtra = revealedWordCountsByAyahKey[key] ?: 0
                      val ayahWordCount = pageData?.sections
                        ?.flatMap { sec -> sec.ayahs.map { "${sec.meta.number}_${it.numberInSurah}" to it.arabicText } }
                        ?.firstOrNull { it.first == key }
                        ?.second
                        ?.trim()
                        ?.split(Regex("\\s+"))
                        ?.size
                        ?: 1
                      val nextExtra = curExtra + 1
                      if (nextExtra >= ayahWordCount - 1) {
                        revealedHifzAyahKeys = revealedHifzAyahKeys + key
                      } else {
                        revealedWordCountsByAyahKey = revealedWordCountsByAyahKey + (key to nextExtra)
                      }
                    } else {
                      revealedHifzAyahKeys = if (key in revealedHifzAyahKeys) {
                        revealedHifzAyahKeys - key
                      } else {
                        revealedHifzAyahKeys + key
                      }
                      revealedWordCountsByAyahKey = revealedWordCountsByAyahKey - key
                    }
                  },
                  onTapPage = { showControls = !showControls },
                  onSelectAyah = { surahMeta, ayah ->
                    selectedTafsirTarget = surahMeta to ayah
                  },
                  onOpenDuaaKhatm = { showDuaaKhatmSheet = true },
                )
              }

              if (!hifzHideMode && !showVoiceCoach) {
                MadinaMushafPageView(
                  pageData = pageData!!,
                  readingTheme = readingTheme,
                  paperBg = paperBg,
                  inkColor = inkColor,
                  goldAccent = goldAccent,
                  emeraldAccent = emeraldAccent,
                  onTapPage = { showControls = !showControls },
                  offlineFallback = renderTextSurface,
                  playbackState = playbackState,
                  highlightedSearchAyah = localHighlightedAyah,
                  onSelectAyah = { surahMeta, ayah ->
                    localHighlightedAyah = surahMeta.number to ayah.numberInSurah
                    selectedTafsirTarget = surahMeta to ayah
                  },
                  onTurnPage = { delta ->
                    val next = (pagerState.currentPage + delta).coerceIn(0, BundledQuranStore.TOTAL_MUSHAF_PAGES - 1)
                    if (next != pagerState.currentPage) {
                      scope.launch { pagerState.animateScrollToPage(next) }
                    }
                  },
                )
              } else {
                renderTextSurface()
              }
            }
          }
        }
      }

      // Interactive Word-by-Word Bottom Panel (when Word-by-Word mode is enabled)
      AnimatedVisibility(
        visible = wbwModeEnabled,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        MushafWordByWordPanel(
          pageData = activePageData,
          language = language,
          playbackState = playbackState,
          barSurface = barSurface,
          inkColor = inkColor,
          goldAccent = goldAccent,
          emeraldAccent = emeraldAccent,
          onWordAudioError = { errorMsg ->
            val fallbackMsg = if (language == AppLanguage.AR || language == AppLanguage.UR) {
              "تعذّر تشغيل صوت الكلمة، تحقق من الاتصال"
            } else {
              "Unable to play word audio. Check your connection."
            }
            val displayMsg = if (language == AppLanguage.AR || language == AppLanguage.UR) {
              fallbackMsg
            } else {
              errorMsg.ifBlank { fallbackMsg }
            }
            scope.launch { snackbarHostState.showSnackbar(displayMsg) }
          },
          onDismiss = { wbwModeEnabled = false },
        )
      }

      // Bottom Immersive Controls & Page Scrubber
      AnimatedVisibility(
        visible = showControls,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("mushaf_fs_bottom_bar"),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = barSurface,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
            if (hifzHideMode) {
              val primaryMeta = activePageData?.primarySurah
              if (primaryMeta != null) {
                val matchingHifz = remember(hifzEntries, primaryMeta.number) {
                  hifzEntries.firstOrNull { it.surahNumber == primaryMeta.number }
                }
                HifzControlStrip(
                  surahNumber = primaryMeta.number,
                  surahNameAr = primaryMeta.arabicName,
                  surahNameEn = primaryMeta.englishName,
                  totalAyahsInSurah = primaryMeta.ayahCount,
                  maskMode = localHifzMaskMode,
                  playbackState = playbackState,
                  matchingEntry = matchingHifz,
                  language = language,
                  onSelectMaskMode = { mode ->
                    localHifzMaskMode = mode
                    onSelectHifzMaskMode(mode)
                  },
                  onSetRepeatPerAyah = onSetRepeatPerAyah,
                  onSetAyahLoopRange = onSetAyahLoopRange,
                  onHideAllRevealed = {
                    revealedHifzAyahKeys = emptySet()
                    revealedWordCountsByAyahKey = emptyMap()
                  },
                  onSaveMemorizedRange = { startA, endA ->
                    onSaveHifzRange(
                      primaryMeta.number,
                      primaryMeta.arabicName,
                      primaryMeta.englishName,
                      startA,
                      endA,
                    )
                  },
                  onRecordReview = onRecordHifzReview,
                  accentColor = emeraldAccent,
                  modifier = Modifier.padding(bottom = 6.dp),
                )
              }
            }
            val pageSnapshot = activePageData
            if (pageSnapshot != null && pageSnapshot.sections.isNotEmpty()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                pageSnapshot.sections.forEach { section ->
                  section.ayahs.forEach { ayah ->
                    val hasSajdah = QuranSpecialData.isSajdahAyah(section.meta.number, ayah.numberInSurah)
                    val isRecitingThisAyah = playbackState.surahNumber == section.meta.number &&
                      playbackState.currentAyahNumber == ayah.numberInSurah
                    val isHighlightedTarget = isRecitingThisAyah ||
                      localHighlightedAyah == (section.meta.number to ayah.numberInSurah)
                    val hifzKey = "${section.meta.number}_${ayah.numberInSurah}"
                    val isRevealed = hifzKey in revealedHifzAyahKeys
                    Surface(
                      onClick = {
                        if (hifzHideMode) {
                          revealedHifzAyahKeys = if (isRevealed) {
                            revealedHifzAyahKeys - hifzKey
                          } else {
                            revealedHifzAyahKeys + hifzKey
                          }
                        } else {
                          localHighlightedAyah = section.meta.number to ayah.numberInSurah
                          selectedTafsirTarget = section.meta to ayah
                        }
                      },
                      shape = RoundedCornerShape(50),
                      color = when {
                        isRecitingThisAyah -> emeraldAccent.copy(alpha = 0.28f)
                        hifzHideMode && isRevealed -> emeraldAccent.copy(alpha = 0.25f)
                        isHighlightedTarget -> emeraldAccent.copy(alpha = 0.24f)
                        hasSajdah -> goldAccent.copy(alpha = 0.26f)
                        else -> goldAccent.copy(alpha = 0.14f)
                      },
                      border = BorderStroke(
                        if (hasSajdah || isHighlightedTarget || (hifzHideMode && isRevealed)) 1.3.dp else 0.8.dp,
                        if (isHighlightedTarget || (hifzHideMode && isRevealed)) emeraldAccent else goldAccent.copy(alpha = 0.55f),
                      ),
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_tafsir_pill_${section.meta.number}_${ayah.numberInSurah}"),
                    ) {
                      Text(
                        text = if (hasSajdah) {
                          "۩ ﴿${QuranCatalog.toArabicIndicDigits(ayah.numberInSurah)}﴾"
                        } else {
                          "﴿${QuranCatalog.toArabicIndicDigits(ayah.numberInSurah)}﴾"
                        },
                        fontFamily = AmiriFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isHighlightedTarget || (hifzHideMode && isRevealed)) emeraldAccent else goldAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      )
                    }
                  }
                }
              }
            }

            var sliderValue by remember(activePageNumber) { mutableFloatStateOf(activePageNumber.toFloat()) }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(
                  onClick = {
                    if (activePageNumber > 1) {
                      scope.launch { pagerState.animateScrollToPage(activePageNumber - 2) }
                    }
                  },
                  enabled = activePageNumber > 1,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = strings.prevSurahLabel,
                    tint = inkColor,
                  )
                }

                Slider(
                  value = sliderValue,
                  onValueChange = { sliderValue = it },
                  onValueChangeFinished = {
                    val target = sliderValue.toInt().coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
                    scope.launch { pagerState.scrollToPage(target - 1) }
                    onPageChanged(target)
                  },
                  valueRange = 1f..BundledQuranStore.TOTAL_MUSHAF_PAGES.toFloat(),
                  colors = SliderDefaults.colors(
                    thumbColor = goldAccent,
                    activeTrackColor = emeraldAccent,
                    inactiveTrackColor = goldAccent.copy(alpha = 0.28f),
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("mushaf_fs_page_slider"),
                )

                IconButton(
                  onClick = {
                    if (activePageNumber < BundledQuranStore.TOTAL_MUSHAF_PAGES) {
                      scope.launch { pagerState.animateScrollToPage(activePageNumber) }
                    }
                  },
                  enabled = activePageNumber < BundledQuranStore.TOTAL_MUSHAF_PAGES,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = strings.nextSurahLabel,
                    tint = inkColor,
                  )
                }
              }
            }

            if (activeAudioDownload != null && activeAudioDownload.errorMessage == null) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp)
                  .testTag("mushaf_fs_download_progress"),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                LinearProgressIndicator(
                  progress = { activeAudioDownload.fraction },
                  color = emeraldAccent,
                  modifier = Modifier.fillMaxWidth(),
                )
                Text(
                  text = "${activeAudioDownload.surahName}: ${activeAudioDownload.downloadedCount}/${activeAudioDownload.totalCount}",
                  style = MaterialTheme.typography.labelSmall,
                  color = emeraldAccent,
                )
              }
            }

            if (playbackState.surahNumber != null || playbackState.errorMessage != null) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = emeraldAccent.copy(alpha = 0.11f),
                border = BorderStroke(0.8.dp, goldAccent.copy(alpha = 0.4f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp)
                  .testTag("mushaf_fs_audio_strip"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    if (playbackState.errorMessage != null) {
                      Text(
                        text = playbackState.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    } else {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = "${playbackState.surahName} • ${playbackState.currentAyahNumber}/${playbackState.totalAyahs}",
                          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                          color = inkColor,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (playbackState.isOfflineSource) {
                          Surface(
                            shape = RoundedCornerShape(50),
                            color = emeraldAccent.copy(alpha = 0.2f),
                            modifier = Modifier.testTag("mushaf_fs_offline_badge"),
                          ) {
                            Text(
                              text = enhancementCopy.playingOfflineLabel,
                              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                              color = emeraldAccent,
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                          }
                        }
                      }
                      Text(
                        text = playbackState.reciter.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = inkColor.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = onPlayPreviousAyah,
                      enabled = playbackState.currentAyahIndex > 0,
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_fs_prev_ayah"),
                    ) {
                      Icon(Icons.Default.SkipPrevious, contentDescription = strings.prevSurahLabel, tint = inkColor)
                    }
                    IconButton(
                      onClick = onPlayNextAyah,
                      enabled = playbackState.currentAyahIndex + 1 < playbackState.totalAyahs,
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_fs_next_ayah"),
                    ) {
                      Icon(Icons.Default.SkipNext, contentDescription = strings.nextSurahLabel, tint = inkColor)
                    }
                    IconButton(
                      onClick = onStopAudio,
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mushaf_fs_stop_audio"),
                    ) {
                      Icon(Icons.Default.Stop, contentDescription = strings.stopAudio, tint = inkColor)
                    }
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                  onClick = { onAdjustFontSize(-2f) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mushaf_fs_font_dec"),
                ) {
                  Text("A-", color = inkColor, fontWeight = FontWeight.Bold)
                }
                Text(
                  text = "${arabicFontSizeSp.toInt()}sp",
                  style = MaterialTheme.typography.labelMedium,
                  color = emeraldAccent,
                )
                TextButton(
                  onClick = { onAdjustFontSize(2f) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mushaf_fs_font_inc"),
                ) {
                  Text("A+", color = inkColor, fontWeight = FontWeight.Bold)
                }
              }

              val isActiveSurahPlaying = playbackState.surahNumber == primarySurahNum && playbackState.isPlaying
              FilledPlayPill(
                isPlaying = isActiveSurahPlaying,
                label = if (isActiveSurahPlaying) strings.pauseAudio else strings.playSurah,
                emeraldAccent = emeraldAccent,
                onClick = {
                  if (playbackState.surahNumber == primarySurahNum && (playbackState.isPlaying || playbackState.isBuffering)) {
                    onTogglePlayPause()
                  } else {
                    onPlayPage(activePageNumber)
                  }
                },
              )
              }
            }
          }
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = if (showControls) 110.dp else 16.dp),
    )
  }

  if (showIndexSheet) {
    MushafIndexBottomSheet(
      surahs = surahs,
      bookmarks = bookmarks,
      currentPage = activePageNumber,
      onSelectPage = { page ->
        localHighlightedAyah = null
        scope.launch { pagerState.scrollToPage((page - 1).coerceIn(0, BundledQuranStore.TOTAL_MUSHAF_PAGES - 1)) }
        onPageChanged(page)
      },
      onSelectSurah = { surahNum ->
        localHighlightedAyah = null
        onSelectSurahForPage(surahNum)
      },
      onSelectJuz = { juz ->
        localHighlightedAyah = null
        onSelectJuzForPage(juz)
      },
      onDismiss = { showIndexSheet = false },
      wordSearchResults = wordSearchResults,
      isSearchingWords = isSearchingWords,
      onWordSearchQueryChange = onWordSearchQueryChange,
      language = language,
      totalSearchOccurrences = totalSearchOccurrences,
      selectedSurahFilter = selectedSearchSurahFilter,
      selectedJuzFilter = selectedSearchJuzFilter,
      onSelectSurahFilter = onSelectSearchSurahFilter,
      onSelectJuzFilter = onSelectSearchJuzFilter,
      onClearSearchFilters = onClearSearchFilters,
      onSelectAyahResult = { sNum, aNum, targetPage ->
        localHighlightedAyah = sNum to aNum
        scope.launch { pagerState.scrollToPage((targetPage - 1).coerceIn(0, BundledQuranStore.TOTAL_MUSHAF_PAGES - 1)) }
        onSelectAyahSearchResult(sNum, aNum, targetPage)
      },
      onOpenDuaaKhatm = { showDuaaKhatmSheet = true },
      onDeleteBookmark = onDeleteBookmark,
      initialTab = indexSheetInitialTab,
      searchHistory = searchHistory,
      onSaveSearchQuery = onSaveSearchQuery,
      onDeleteSearchQuery = onDeleteSearchQuery,
    )
  }

  if (showDuaaKhatmSheet) {
    DuaaKhatmBottomSheet(
      language = language,
      onDismiss = { showDuaaKhatmSheet = false },
    )
  }

  if (showAudioSheet) {
    MushafOfflineAudioSheet(
      currentSurah = activePageData?.primarySurah,
      surahs = surahs,
      selectedReciter = selectedReciter,
      downloadedSurahs = downloadedSurahs,
      activeDownload = activeAudioDownload,
      copy = enhancementCopy,
      onSelectReciter = onSelectReciter,
      onDownloadSurah = onDownloadSurahAudio,
      onDeleteSurah = onDeleteSurahAudio,
      onCancelDownload = onCancelAudioDownload,
      onPlaySurah = { surahNum ->
        val targetStartPage = BundledQuranStore.getStartingPageForSurah(surahNum, context)
        scope.launch { pagerState.scrollToPage((targetStartPage - 1).coerceIn(0, BundledQuranStore.TOTAL_MUSHAF_PAGES - 1)) }
        onPageChanged(targetStartPage)
        onPlaySurahFromStart(surahNum)
      },
      onDismiss = { showAudioSheet = false },
      playbackState = playbackState,
      onSetPlaybackSpeed = onSetPlaybackSpeed,
      onSetRepeatPerAyah = onSetRepeatPerAyah,
      onSetAyahLoopRange = onSetAyahLoopRange,
      onSetSleepTimer = onSetSleepTimer,
      onDownloadReciterPack = onDownloadReciterPack,
    )
  }

  if (MUSHAF_EDITIONS_ENABLED && showEditionPickerSheet) {
    MushafEditionPickerSheet(
      activeEdition = activeMushafEdition,
      language = language,
      onSelectEdition = { selected ->
        if (!selected.isBundled && !MushafEditionPackManager.isPackInstalled(context, selected)) {
          activeMushafEdition = MushafEdition.MADINA_HAFS
          MushafEditionPackManager.setActiveEdition(context, MushafEdition.MADINA_HAFS)
          scope.launch {
            snackbarHostState.showSnackbar(MushafEditionPackManager.STATUS_UNAVAILABLE_AR)
          }
        } else {
          activeMushafEdition = selected
          val msg = if (language == AppLanguage.AR || language == AppLanguage.UR) {
            "الطبعة المختارة: ${selected.titleAr}"
          } else {
            "Selected edition: ${selected.titleEn}"
          }
          scope.launch { snackbarHostState.showSnackbar(msg) }
        }
      },
      onDismiss = { showEditionPickerSheet = false },
    )
  }

  val tafsirPair = selectedTafsirTarget
  if (tafsirPair != null) {
    val (surahMeta, selectedAyah) = tafsirPair
    val isAyahBookmarked = remember(bookmarks, surahMeta.number, selectedAyah.numberInSurah) {
      bookmarks.any { it.surahNumber == surahMeta.number && it.ayahNumber == selectedAyah.numberInSurah }
    }
    AyahTafsirBottomSheet(
      surahMeta = surahMeta,
      ayah = selectedAyah,
      isBookmarked = isAyahBookmarked,
      copy = enhancementCopy,
      language = language,
      onCopyAyah = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val textToCopy = "${selectedAyah.arabicText}\n— ${surahMeta.arabicName} (${surahMeta.number}:${selectedAyah.numberInSurah})"
        clipboard?.setPrimaryClip(ClipData.newPlainText("Quran Ayah", textToCopy))
        scope.launch { snackbarHostState.showSnackbar(enhancementCopy.copiedAyahToast) }
      },
      onShareAyah = { tafsirTitle, tafsirText ->
        val shareText = buildString {
          appendLine(selectedAyah.arabicText)
          appendLine("— ${surahMeta.arabicName} (${surahMeta.number}:${selectedAyah.numberInSurah})")
          if (!tafsirTitle.isNullOrBlank() && !tafsirText.isNullOrBlank()) {
            appendLine()
            appendLine("$tafsirTitle:")
            append(tafsirText)
          }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_TEXT, shareText)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
          context.startActivity(Intent.createChooser(intent, enhancementCopy.shareAyahLabel))
        }
      },
      onShareAyahImage = {
        IslamicGreetingCardHelper.shareAyahImageCard(
          context = context,
          surahArabicName = surahMeta.arabicName,
          surahEnglishName = surahMeta.englishName,
          surahNumber = surahMeta.number,
          ayahNumber = selectedAyah.numberInSurah,
          arabicText = selectedAyah.arabicText,
          translationText = selectedAyah.translationText,
          useArabic = language == AppLanguage.AR || language == AppLanguage.UR,
        )
      },
      onToggleBookmark = {
        onToggleBookmarkForAyah(surahMeta, selectedAyah, activePageNumber)
      },
      onNoteSaved = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
      },
      onDismiss = { selectedTafsirTarget = null },
      onPlayFromAyah = {
        onPlayFromAyah(surahMeta, selectedAyah.numberInSurah)
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MushafWordByWordPanel(
  pageData: MushafPageData?,
  language: AppLanguage,
  playbackState: QuranPlaybackState,
  barSurface: Color,
  inkColor: Color,
  goldAccent: Color,
  emeraldAccent: Color,
  onWordAudioError: ((String) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val pageAyahs = remember(pageData) {
    pageData?.sections?.flatMap { sec -> sec.ayahs.map { sec.meta to it } }.orEmpty()
  }
  var selectedAyahIndex by remember(pageData?.pageNumber) { mutableIntStateOf(0) }
  val safeIndex = if (pageAyahs.isEmpty()) 0 else selectedAyahIndex.coerceIn(0, pageAyahs.lastIndex)
  val activePair = pageAyahs.getOrNull(safeIndex)
  val activeSurah = activePair?.first
  val activeAyah = activePair?.second

  var retryTrigger by remember(activeSurah?.number, activeAyah?.numberInSurah, language.code) { mutableIntStateOf(0) }
  var isLoading by remember(activeSurah?.number, activeAyah?.numberInSurah, language.code) { mutableStateOf(true) }
  var loadResult by remember(activeSurah?.number, activeAyah?.numberInSurah, language.code) {
    mutableStateOf<WordByWordLoadResult?>(null)
  }
  var selectedWord by remember(activeSurah?.number, activeAyah?.numberInSurah, language.code) {
    mutableStateOf<WordByWordEntry?>(null)
  }

  LaunchedEffect(activeSurah?.number, activeAyah?.numberInSurah, language.code, retryTrigger) {
    if (activeSurah == null || activeAyah == null) {
      isLoading = true
      loadResult = null
      return@LaunchedEffect
    }
    isLoading = true
    selectedWord = null
    loadResult = QuranWordByWordRepository.resolveWords(
      context = context,
      surahNumber = activeSurah.number,
      ayahNumber = activeAyah.numberInSurah,
      languageCode = language.code,
    )
    isLoading = false
  }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = barSurface,
    tonalElevation = 6.dp,
    shadowElevation = 6.dp,
    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.5f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("mushaf_wbw_panel"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 300.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Default.Translate,
            contentDescription = null,
            tint = emeraldAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (activeSurah != null && activeAyah != null) {
              val prefix = if (isAr) "كلمة بكلمة" else "Word by Word"
              "$prefix • ${activeSurah.arabicName} (${activeSurah.number}:${activeAyah.numberInSurah})"
            } else {
              if (isAr) "كلمة بكلمة" else "Word by Word"
            },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = inkColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(32.dp)
            .testTag("mushaf_wbw_close"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = if (isAr) "إغلاق" else "Close",
            tint = inkColor.copy(alpha = 0.75f),
            modifier = Modifier.size(18.dp),
          )
        }
      }

      if (pageAyahs.size > 1) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          pageAyahs.forEachIndexed { idx, (surahMeta, ayah) ->
            val isSelected = idx == safeIndex
            Surface(
              onClick = { selectedAyahIndex = idx },
              shape = RoundedCornerShape(50),
              color = if (isSelected) emeraldAccent.copy(alpha = 0.22f) else goldAccent.copy(alpha = 0.12f),
              border = BorderStroke(
                if (isSelected) 1.2.dp else 0.8.dp,
                if (isSelected) emeraldAccent else goldAccent.copy(alpha = 0.45f),
              ),
              modifier = Modifier.testTag("mushaf_wbw_ayah_pill_${surahMeta.number}_${ayah.numberInSurah}"),
            ) {
              Text(
                text = "﴿${QuranCatalog.toArabicIndicDigits(ayah.numberInSurah)}﴾",
                fontFamily = AmiriFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) emeraldAccent else goldAccent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
              )
            }
          }
        }
      }

      when {
        isLoading || loadResult == null -> {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp)
              .testTag("mushaf_wbw_loading"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = emeraldAccent,
            )
            Text(
              text = if (isAr) "جارٍ تحميل معاني الكلمات..." else "Loading word meanings...",
              style = MaterialTheme.typography.bodySmall,
              color = inkColor.copy(alpha = 0.8f),
            )
          }
        }

        loadResult is WordByWordLoadResult.Success -> {
          val success = loadResult as WordByWordLoadResult.Success
          MushafWordByWordAudioChipRow(
            words = success.words,
            selectedWord = selectedWord,
            surahNumber = activeSurah?.number,
            ayahNumber = activeAyah?.numberInSurah,
            playbackState = playbackState,
            inkColor = inkColor,
            goldAccent = goldAccent,
            emeraldAccent = emeraldAccent,
            onSelectWord = { selectedWord = it },
            onWordAudioError = onWordAudioError,
          )

          val activeWord = selectedWord
          val fallbackNoteText = if (isAr) {
            "المعاني بالإنجليزية لعدم توفر هذه اللغة في المصدر"
          } else {
            "Shown in English (this language is not available from the source)"
          }
          if (activeWord != null) {
            val isOfflineCached = activeSurah != null && activeAyah != null && (
              success.fromCache || QuranWordByWordRepository.isCachedOffline(
                context = context,
                surahNumber = activeSurah.number,
                ayahNumber = activeAyah.numberInSurah,
                languageCode = language.code,
              )
            )
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = emeraldAccent.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("mushaf_wbw_translation_card"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = activeWord.arabicWord,
                  fontFamily = ScheherazadeNewFontFamily,
                  fontSize = 22.sp,
                  fontWeight = FontWeight.Bold,
                  color = inkColor,
                )
                Text(
                  text = activeWord.translationEn,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = emeraldAccent,
                )
                if (success.fellBackToEnglish) {
                  Text(
                    text = fallbackNoteText,
                    style = MaterialTheme.typography.labelSmall,
                    color = inkColor.copy(alpha = 0.68f),
                    modifier = Modifier.testTag("mushaf_wbw_fallback_note"),
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = QuranWordByWordRepository.SOURCE_ATTRIBUTION,
                    style = MaterialTheme.typography.labelSmall,
                    color = inkColor.copy(alpha = 0.7f),
                  )
                  if (isOfflineCached) {
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = emeraldAccent.copy(alpha = 0.2f),
                      modifier = Modifier.testTag("mushaf_wbw_offline_badge"),
                    ) {
                      Text(
                        text = if (isAr) "متاح أوفلاين" else "Available offline",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = emeraldAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
              }
            }
          } else {
            Text(
              text = if (isAr) "اضغط على أي كلمة لعرض معناها (Quran.com API)" else "Tap any word above to view its meaning (Quran.com API)",
              style = MaterialTheme.typography.labelSmall,
              color = inkColor.copy(alpha = 0.7f),
            )
            if (success.fellBackToEnglish) {
              Text(
                text = fallbackNoteText,
                style = MaterialTheme.typography.labelSmall,
                color = inkColor.copy(alpha = 0.68f),
                modifier = Modifier.testTag("mushaf_wbw_fallback_note"),
              )
            }
          }
        }

        loadResult is WordByWordLoadResult.OfflineUnavailable -> {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = goldAccent,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (isAr) {
                  "ترجمة كلمة بكلمة غير متاحة حاليًا دون اتصال بالإنترنت لهذه الآية. اتصل بالإنترنت لتحميلها وحفظها أوفلاين."
                } else {
                  "Word-by-word translation is currently unavailable offline for this Ayah. Connect once to cache it automatically for offline use."
                },
                style = MaterialTheme.typography.bodySmall,
                color = inkColor.copy(alpha = 0.85f),
              )
            }
            OutlinedButton(
              onClick = { retryTrigger++ },
              modifier = Modifier.testTag("mushaf_wbw_retry"),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isAr) "إعادة المحاولة" else "Retry")
            }
          }
        }

        loadResult is WordByWordLoadResult.Error -> {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = if (isAr) {
                "تعذّر تحميل معاني الكلمات حاليًا. يرجى المحاولة مرة أخرى."
              } else {
                "Unable to load word-by-word meanings right now. Please try again."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
            OutlinedButton(
              onClick = { retryTrigger++ },
              modifier = Modifier.testTag("mushaf_wbw_retry"),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isAr) "إعادة المحاولة" else "Retry")
            }
          }
        }
      }
    }
  }
}
