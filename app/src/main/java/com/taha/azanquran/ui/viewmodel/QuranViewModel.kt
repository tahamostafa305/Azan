package com.taha.azanquran.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taha.azanquran.audio.QuranAudioPlayer
import com.taha.azanquran.audio.QuranAudioPlayerHolder
import com.taha.azanquran.audio.QuranMediaPlaybackService
import com.taha.azanquran.audio.QuranOfflineAudioManager
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.data.local.HifzMaskMode
import com.taha.azanquran.data.local.HifzProgressEntity
import com.taha.azanquran.data.local.HifzSpacedRepetition
import com.taha.azanquran.data.local.QuranRepository
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AudioDownloadProgress
import com.taha.azanquran.domain.model.DownloadedSurahAudioInfo
import com.taha.azanquran.domain.model.KhatmahPlanState
import com.taha.azanquran.domain.model.MushafPageData
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranSurahContent
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.model.QuranTranslationEdition
import com.taha.azanquran.domain.model.QuranWordSearchHit
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranJuzInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuranUiState(
  val surahs: List<QuranSurahMeta> = emptyList(),
  val filteredSurahs: List<QuranSurahMeta> = emptyList(),
  val searchQuery: String = "",
  val indexSearchQuery: String = "",
  val wordSearchResults: List<QuranWordSearchHit> = emptyList(),
  val isSearchingWords: Boolean = false,
  val indexSearchSurahFilter: Int? = null,
  val indexSearchJuzFilter: Int? = null,
  val totalSearchOccurrences: Int = 0,
  val highlightedSearchAyah: Pair<Int, Int>? = null,
  val searchHistory: List<String> = emptyList(),
  val khatmahPlan: KhatmahPlanState = KhatmahPlanState(),
  val selectedSurah: QuranSurahContent? = null,
  val isLoadingSurah: Boolean = false,
  val errorMessage: String? = null,
  val bookmarks: List<QuranBookmark> = emptyList(),
  val lastSurahNumber: Int = 1,
  val lastAyahNumber: Int = 1,
  val lastSurahName: String = "Al-Faatiha",
  val lastPageNumber: Int = 1,
  val selectedReciter: QuranReciter = QuranReciter.ALAFASY,
  val arabicFontSizeSp: Float = 28f,
  val playbackState: QuranPlaybackState = QuranPlaybackState(),
  val downloadedSurahs: Map<Int, DownloadedSurahAudioInfo> = emptyMap(),
  val activeAudioDownload: AudioDownloadProgress? = null,
  val targetAyahNumber: Int? = null,
  val isMushafMode: Boolean = true,
  val isMushafParchmentPaper: Boolean = false,
  val mushafReadingTheme: MushafReadingTheme = MushafReadingTheme.DARK_NIGHT,
  val directoryTab: Int = 0, // 0 = Surahs (114), 1 = Juz (30)
  val cachedSurahCount: Int = BundledQuranStore.TOTAL_SURAHS,
  val isFullScreenMushafOpen: Boolean = false,
  val currentMushafPage: Int = 1,
  val tajweedHighlightEnabled: Boolean = false,
  val quranTranslationEdition: QuranTranslationEdition = QuranTranslationEdition.EN_SAHIH,
  val isDownloadingTranslation: Boolean = false,
  val isCurrentSurahTranslationCached: Boolean = false,
  val hifzModeEnabled: Boolean = false,
  val hifzMaskMode: HifzMaskMode = HifzMaskMode.FULL_AYAH,
  val hifzEntries: List<HifzProgressEntity> = emptyList(),
  val dueHifzEntries: List<HifzProgressEntity> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class QuranViewModel(
  private val repository: QuranRepository,
  audioPlayer: QuranAudioPlayer? = null,
  private val settingsRepository: SettingsRepository? = null,
  private val offlineAudioManager: QuranOfflineAudioManager? = null,
  appContext: Context? = null,
) : ViewModel() {

  private val player: QuranAudioPlayer = audioPlayer ?: run {
    val localProvider = offlineAudioManager?.let { mgr ->
      { reciter: QuranReciter, globalNum: Int -> mgr.localAyahFile(reciter, globalNum) }
    }
    if (appContext != null) {
      QuranAudioPlayerHolder.get(appContext, localProvider)
    } else {
      QuranAudioPlayer(localFileProvider = localProvider)
    }
  }

  private val _language = MutableStateFlow(AppLanguage.EN)
  private val _searchQuery = MutableStateFlow("")
  private val _indexSearchQuery = MutableStateFlow("")
  private val _wordSearchResults = MutableStateFlow<List<QuranWordSearchHit>>(emptyList())
  private val _isSearchingWords = MutableStateFlow(false)
  private val _indexSearchSurahFilter = MutableStateFlow<Int?>(null)
  private val _indexSearchJuzFilter = MutableStateFlow<Int?>(null)
  private val _totalSearchOccurrences = MutableStateFlow(0)
  private val _highlightedSearchAyah = MutableStateFlow<Pair<Int, Int>?>(null)
  private val _selectedSurah = MutableStateFlow<QuranSurahContent?>(null)
  private val _isLoadingSurah = MutableStateFlow(false)
  private val _errorMessage = MutableStateFlow<String?>(null)
  private val _targetAyahNumber = MutableStateFlow<Int?>(null)
  private val _isMushafMode = MutableStateFlow(true)
  private val _mushafReadingTheme = MutableStateFlow(MushafReadingTheme.DARK_NIGHT)
  private val _directoryTab = MutableStateFlow(0)
  private val _isFullScreenMushafOpen = MutableStateFlow(false)
  val isFullScreenMushafOpen: StateFlow<Boolean> = _isFullScreenMushafOpen
  private val _currentMushafPage = MutableStateFlow(1)
  private val _tajweedHighlightEnabled = MutableStateFlow(false)
  private val _quranTranslationEdition = MutableStateFlow(QuranTranslationEdition.EN_SAHIH)
  private val _isDownloadingTranslation = MutableStateFlow(false)
  private val _hifzModeEnabled = MutableStateFlow(false)
  private val _hifzMaskMode = MutableStateFlow(HifzMaskMode.FULL_AYAH)
  private val _surahOrJuzMilestoneCount = MutableStateFlow(0)
  val surahOrJuzMilestoneCount: StateFlow<Int> = _surahOrJuzMilestoneCount.asStateFlow()

  private var wordSearchJob: Job? = null
  private var downloadJob: Job? = null
  private var openSurahJob: Job? = null
  private var translationJob: Job? = null

  private val downloadedSurahsFlow = repository.observeProgress()
    .map { QuranReciter.fromId(it.preferredReciterId) }
    .distinctUntilChanged()
    .flatMapLatest { reciter -> repository.observeDownloadedSurahs(reciter) }
    .map { list -> list.associateBy { it.surahNumber } }

  private val downloadProgressFlow: StateFlow<AudioDownloadProgress?> =
    offlineAudioManager?.downloadProgress ?: MutableStateFlow(null)

  private val audioStateFlow = combine(
    player.state,
    downloadedSurahsFlow,
    downloadProgressFlow,
  ) { playback, downloadedMap, activeDownload ->
    AudioAuxState(
      playbackState = playback,
      downloadedSurahs = downloadedMap,
      activeAudioDownload = activeDownload,
    )
  }

  private val wordSearchFiltersFlow = combine(
    _indexSearchSurahFilter,
    _indexSearchJuzFilter,
    _totalSearchOccurrences,
    _highlightedSearchAyah,
  ) { surahF, juzF, totalOcc, highlighted ->
    WordSearchFilterState(
      surahFilter = surahF,
      juzFilter = juzF,
      totalOccurrences = totalOcc,
      highlightedAyah = highlighted,
    )
  }

  private val wordSearchFlow = combine(
    _indexSearchQuery,
    _wordSearchResults,
    _isSearchingWords,
    wordSearchFiltersFlow,
    repository.observeSearchHistory(),
  ) { q, hits, loading, filters, history ->
    WordSearchState(
      query = q,
      hits = hits,
      isSearching = loading,
      surahFilter = filters.surahFilter,
      juzFilter = filters.juzFilter,
      totalOccurrences = filters.totalOccurrences,
      highlightedAyah = filters.highlightedAyah,
      searchHistory = history,
    )
  }

  private val readerAuxFlow = combine(
    _selectedSurah,
    _isLoadingSurah,
    _errorMessage,
    _targetAyahNumber,
    audioStateFlow,
  ) { selectedSurah, isLoading, errorMsg, targetAyah, audioAux ->
    ReaderAuxState(
      selectedSurah = selectedSurah,
      isLoadingSurah = isLoading,
      errorMessage = errorMsg,
      targetAyahNumber = targetAyah,
      playbackState = audioAux.playbackState,
      downloadedSurahs = audioAux.downloadedSurahs,
      activeAudioDownload = audioAux.activeAudioDownload,
    )
  }

  private val mushafPrefsBaseFlow = combine(
    _isMushafMode,
    _mushafReadingTheme,
    _directoryTab,
    _isFullScreenMushafOpen,
    _currentMushafPage,
  ) { mushafMode, readingTheme, dirTab, fullScreenOpen, currentPage ->
    MushafPrefsState(
      isMushafMode = mushafMode,
      mushafReadingTheme = readingTheme,
      directoryTab = dirTab,
      isFullScreenMushafOpen = fullScreenOpen,
      currentMushafPage = currentPage,
    )
  }

  private val currentSurahTranslationCachedFlow = combine(
    _selectedSurah.map { it?.meta?.number }.distinctUntilChanged(),
    _quranTranslationEdition,
    _isDownloadingTranslation,
  ) { surahNumber, edition, isDownloading ->
    Triple(surahNumber, edition, isDownloading)
  }
    .distinctUntilChanged()
    .map { (surahNumber, edition, _) ->
      if (surahNumber == null) {
        false
      } else {
        repository.hasCachedTranslation(surahNumber, edition)
      }
    }
    .flowOn(Dispatchers.IO)
    .distinctUntilChanged()

  private val quranEnhancementsFlow = combine(
    _tajweedHighlightEnabled,
    _quranTranslationEdition,
    _isDownloadingTranslation,
    currentSurahTranslationCachedFlow,
  ) { tajweed, edition, downloadingTr, isCached ->
    QuranEnhancementsState(
      tajweedHighlightEnabled = tajweed,
      quranTranslationEdition = edition,
      isDownloadingTranslation = downloadingTr,
      isCurrentSurahTranslationCached = isCached,
    )
  }

  private val hifzStateFlow = combine(
    _hifzModeEnabled,
    _hifzMaskMode,
    repository.observeHifzProgress(),
  ) { enabled, maskMode, entries ->
    val now = System.currentTimeMillis()
    HifzUiAuxState(
      enabled = enabled,
      maskMode = maskMode,
      entries = entries,
      dueEntries = entries.filter { HifzSpacedRepetition.isDue(it, now) },
    )
  }

  private val mushafPrefsFlow = combine(
    mushafPrefsBaseFlow,
    quranEnhancementsFlow,
    hifzStateFlow,
  ) { base, enhancements, hifz ->
    base.copy(
      tajweedHighlightEnabled = enhancements.tajweedHighlightEnabled,
      quranTranslationEdition = enhancements.quranTranslationEdition,
      isDownloadingTranslation = enhancements.isDownloadingTranslation,
      isCurrentSurahTranslationCached = enhancements.isCurrentSurahTranslationCached,
      hifzModeEnabled = hifz.enabled,
      hifzMaskMode = hifz.maskMode,
      hifzEntries = hifz.entries,
      dueHifzEntries = hifz.dueEntries,
    )
  }

  private val directoryDataFlow = combine(
    repository.observeSurahs(),
    repository.observeBookmarks(),
    repository.observeProgress(),
    repository.observeCachedSurahCount(),
    _searchQuery,
  ) { surahs, bookmarks, progress, cachedCount, query ->
    DirectoryDataState(
      surahs = surahs,
      bookmarks = bookmarks,
      progress = progress,
      cachedSurahCount = cachedCount,
      searchQuery = query,
    )
  }

  val uiState: StateFlow<QuranUiState> = combine(
    directoryDataFlow,
    readerAuxFlow,
    mushafPrefsFlow,
    wordSearchFlow,
    repository.observeKhatmahPlan(),
  ) { dir, aux, prefs, wordSearch, khatmahPlan ->
    val trimmed = dir.searchQuery.trim().lowercase()
    val filtered = if (trimmed.isEmpty()) {
      dir.surahs
    } else {
      dir.surahs.filter {
        it.number.toString() == trimmed ||
          it.englishName.lowercase().contains(trimmed) ||
          it.englishTranslation.lowercase().contains(trimmed) ||
          it.arabicName.contains(dir.searchQuery.trim())
      }
    }

    QuranUiState(
      surahs = dir.surahs,
      filteredSurahs = filtered,
      searchQuery = dir.searchQuery,
      indexSearchQuery = wordSearch.query,
      wordSearchResults = wordSearch.hits,
      isSearchingWords = wordSearch.isSearching,
      indexSearchSurahFilter = wordSearch.surahFilter,
      indexSearchJuzFilter = wordSearch.juzFilter,
      totalSearchOccurrences = wordSearch.totalOccurrences,
      highlightedSearchAyah = wordSearch.highlightedAyah,
      searchHistory = wordSearch.searchHistory,
      khatmahPlan = khatmahPlan,
      selectedSurah = aux.selectedSurah,
      isLoadingSurah = aux.isLoadingSurah,
      errorMessage = aux.errorMessage,
      bookmarks = dir.bookmarks,
      lastSurahNumber = dir.progress.lastSurahNumber,
      lastAyahNumber = dir.progress.lastAyahNumber,
      lastSurahName = dir.progress.lastSurahName,
      lastPageNumber = dir.progress.lastPageNumber,
      selectedReciter = QuranReciter.fromId(dir.progress.preferredReciterId),
      arabicFontSizeSp = dir.progress.arabicFontSizeSp,
      playbackState = aux.playbackState,
      downloadedSurahs = aux.downloadedSurahs,
      activeAudioDownload = aux.activeAudioDownload,
      targetAyahNumber = aux.targetAyahNumber,
      isMushafMode = prefs.isMushafMode,
      isMushafParchmentPaper = prefs.mushafReadingTheme != MushafReadingTheme.DARK_NIGHT,
      mushafReadingTheme = prefs.mushafReadingTheme,
      directoryTab = prefs.directoryTab,
      cachedSurahCount = dir.cachedSurahCount,
      isFullScreenMushafOpen = prefs.isFullScreenMushafOpen,
      currentMushafPage = prefs.currentMushafPage,
      tajweedHighlightEnabled = prefs.tajweedHighlightEnabled,
      quranTranslationEdition = prefs.quranTranslationEdition,
      isDownloadingTranslation = prefs.isDownloadingTranslation,
      isCurrentSurahTranslationCached = prefs.isCurrentSurahTranslationCached,
      hifzModeEnabled = prefs.hifzModeEnabled,
      hifzMaskMode = prefs.hifzMaskMode,
      hifzEntries = prefs.hifzEntries,
      dueHifzEntries = prefs.dueHifzEntries,
    )
  }.flowOn(Dispatchers.IO).stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = QuranUiState(),
  )

  init {
    player.onSurahCompleted = { completedSurah ->
      handleSurahCompleted(completedSurah)
    }
    QuranMediaPlaybackService.registerPlayer(player)
    viewModelScope.launch(Dispatchers.IO) {
      repository.ensureVerifiedQuranTextMigrated()
      repository.syncSurahDirectory()
      repository.ensureSearchIndexPopulated()
    }
    if (settingsRepository != null) {
      viewModelScope.launch {
        settingsRepository.settingsFlow.collect { appSettings ->
          _mushafReadingTheme.value = appSettings.mushafReadingTheme
          _tajweedHighlightEnabled.value = appSettings.tajweedHighlightEnabled
          _quranTranslationEdition.value = appSettings.quranTranslationEdition
        }
      }
    }
  }

  fun setLanguage(language: AppLanguage) {
    val changed = _language.value != language
    _language.value = language
    val currentSurah = _selectedSurah.value
    if (changed && currentSurah != null) {
      openSurah(currentSurah.meta.number)
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun updateIndexSearchQuery(query: String) {
    _indexSearchQuery.value = query
    runFilteredWordSearch()
  }

  fun setIndexSearchSurahFilter(surahNumber: Int?) {
    _indexSearchSurahFilter.value = surahNumber
    runFilteredWordSearch()
  }

  fun setIndexSearchJuzFilter(juzNumber: Int?) {
    _indexSearchJuzFilter.value = juzNumber
    runFilteredWordSearch()
  }

  fun clearIndexSearchFilters() {
    _indexSearchSurahFilter.value = null
    _indexSearchJuzFilter.value = null
    runFilteredWordSearch()
  }

  fun saveSearchHistoryQuery(query: String) {
    val clean = query.trim()
    if (clean.length < 2) return
    viewModelScope.launch {
      repository.saveSearchQuery(clean)
    }
  }

  fun deleteSearchHistoryQuery(query: String) {
    viewModelScope.launch {
      repository.deleteSearchQuery(query)
    }
  }

  private fun runFilteredWordSearch() {
    wordSearchJob?.cancel()
    val trimmed = _indexSearchQuery.value.trim()
    val surahF = _indexSearchSurahFilter.value
    val juzF = _indexSearchJuzFilter.value
    if (trimmed.length < 2 && !trimmed.contains(':')) {
      _wordSearchResults.value = emptyList()
      _totalSearchOccurrences.value = 0
      _isSearchingWords.value = false
      return
    }
    wordSearchJob = viewModelScope.launch {
      _isSearchingWords.value = true
      delay(100L)
      val response = withContext(Dispatchers.IO) {
        repository.searchQuranWithCount(
          rawQuery = trimmed,
          surahFilter = surahF,
          juzFilter = juzF,
          limit = 80,
        )
      }
      _wordSearchResults.value = response.hits
      _totalSearchOccurrences.value = response.totalOccurrences
      _isSearchingWords.value = false
    }
  }

  fun downloadSurahAudioOffline(surahNumber: Int) {
    val mgr = offlineAudioManager ?: return
    val reciter = uiState.value.selectedReciter
    downloadJob?.cancel()
    downloadJob = viewModelScope.launch {
      val metaHint = uiState.value.surahs.firstOrNull { it.number == surahNumber }
        ?: QuranCatalog.surahByNumber(surahNumber)
      val loaded = repository.loadSurah(
        surahNumber = surahNumber,
        metaHint = metaHint,
        language = _language.value,
        reciter = reciter,
      )
      loaded.onSuccess { surahContent ->
        mgr.downloadSurah(
          surahNumber = surahContent.meta.number,
          surahName = surahContent.meta.englishName,
          ayahs = surahContent.ayahs,
          reciter = reciter,
        )
      }
    }
  }

  fun downloadReciterPack(reciter: QuranReciter = uiState.value.selectedReciter) {
    val mgr = offlineAudioManager ?: return
    downloadJob?.cancel()
    downloadJob = viewModelScope.launch {
      mgr.downloadReciterPack(
        reciterId = reciter.editionId,
        surahAyahsProvider = { surahNum ->
          val metaHint = uiState.value.surahs.firstOrNull { it.number == surahNum }
            ?: QuranCatalog.surahByNumber(surahNum)
          repository.loadSurah(
            surahNumber = surahNum,
            metaHint = metaHint,
            language = _language.value,
            reciter = reciter,
          ).getOrNull()?.ayahs.orEmpty()
        },
      )
    }
  }

  fun cancelAudioDownload() {
    downloadJob?.cancel()
    offlineAudioManager?.cancelActiveDownload()
  }

  fun dismissAudioDownloadError() {
    offlineAudioManager?.dismissError()
  }

  fun deleteSurahAudioOffline(surahNumber: Int) {
    val mgr = offlineAudioManager ?: return
    val reciter = uiState.value.selectedReciter
    viewModelScope.launch {
      val metaHint = uiState.value.surahs.firstOrNull { it.number == surahNumber }
        ?: QuranCatalog.surahByNumber(surahNumber)
      val ayahs = repository.loadSurah(
        surahNumber = surahNumber,
        metaHint = metaHint,
        language = _language.value,
        reciter = reciter,
      ).getOrNull()?.ayahs.orEmpty()
      mgr.deleteSurahAudio(surahNumber, ayahs, reciter)
    }
  }

  fun setDirectoryTab(tab: Int) {
    _directoryTab.value = tab.coerceIn(0, 2)
  }

  fun setMushafMode(enabled: Boolean) {
    _isMushafMode.value = enabled
  }

  fun toggleMushafPaperTheme() {
    val next = when (_mushafReadingTheme.value) {
      MushafReadingTheme.CLASSIC_CREAM -> MushafReadingTheme.WARM_SEPIA
      MushafReadingTheme.WARM_SEPIA -> MushafReadingTheme.DARK_NIGHT
      MushafReadingTheme.DARK_NIGHT -> MushafReadingTheme.CLASSIC_CREAM
    }
    setMushafReadingTheme(next)
  }

  fun setMushafReadingTheme(theme: MushafReadingTheme) {
    _mushafReadingTheme.value = theme
    if (settingsRepository != null) {
      viewModelScope.launch {
        settingsRepository.setMushafReadingTheme(theme)
      }
    }
  }

  fun setTajweedHighlightEnabled(enabled: Boolean) {
    _tajweedHighlightEnabled.value = enabled
    if (settingsRepository != null) {
      viewModelScope.launch {
        settingsRepository.setTajweedHighlightEnabled(enabled)
      }
    }
  }

  fun setQuranTranslationEdition(edition: QuranTranslationEdition) {
    _quranTranslationEdition.value = edition
    if (settingsRepository != null) {
      viewModelScope.launch {
        settingsRepository.setQuranTranslationEdition(edition)
      }
    }
    val open = _selectedSurah.value
    if (open != null) {
      translationJob?.cancel()
      translationJob = viewModelScope.launch {
        _isDownloadingTranslation.value = true
        try {
          if (!repository.hasCachedTranslation(open.meta.number, edition)) {
            repository.fetchAndCacheSurahTranslation(open.meta.number, edition)
          }
          val reloaded = repository.loadSurah(
            surahNumber = open.meta.number,
            metaHint = open.meta,
            language = _language.value,
            reciter = uiState.value.selectedReciter,
            translationEdition = edition,
          ).getOrNull()
          if (reloaded != null && _selectedSurah.value?.meta?.number == open.meta.number) {
            _selectedSurah.value = reloaded
          }
        } finally {
          _isDownloadingTranslation.value = false
        }
      }
    }
  }

  fun downloadSurahTranslation(surahNumber: Int) {
    val edition = _quranTranslationEdition.value
    translationJob?.cancel()
    translationJob = viewModelScope.launch {
      _isDownloadingTranslation.value = true
      try {
        val res = repository.fetchAndCacheSurahTranslation(surahNumber, edition)
        val open = _selectedSurah.value
        if (res.isSuccess && open != null && open.meta.number == surahNumber) {
          repository.loadSurah(
            surahNumber = surahNumber,
            metaHint = open.meta,
            language = _language.value,
            reciter = uiState.value.selectedReciter,
            translationEdition = edition,
          ).onSuccess {
            if (_selectedSurah.value?.meta?.number == surahNumber) {
              _selectedSurah.value = it
            }
          }
        }
      } finally {
        _isDownloadingTranslation.value = false
      }
    }
  }

  fun getMushafPageData(pageNumber: Int): MushafPageData? =
    repository.loadMushafPage(pageNumber, uiState.value.selectedReciter)

  fun openFullScreenMushaf(pageNumber: Int? = null) {
    val resolvedPage = (pageNumber
      ?: _selectedSurah.value?.ayahs?.firstOrNull()?.page
      ?: uiState.value.lastPageNumber)
      .coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
    _currentMushafPage.value = resolvedPage
    _isFullScreenMushafOpen.value = true
    persistPageProgress(resolvedPage, recordKhatmah = true)
  }

  fun openFullScreenMushafForSurah(surahNumber: Int, ayahNumber: Int = 1) {
    val page = repository.getPageForAyah(surahNumber, ayahNumber)
      .coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
    _highlightedSearchAyah.value = null
    _currentMushafPage.value = page
    _isFullScreenMushafOpen.value = true
    val meta = QuranCatalog.surahByNumber(surahNumber)
    viewModelScope.launch {
      repository.updateProgress(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        surahName = meta?.englishName ?: "Surah $surahNumber",
        pageNumber = page,
      )
      repository.recordKhatmahPageVisit(page, countAsWirdProgress = false)
    }
  }

  fun openFullScreenMushafForJuz(juz: QuranJuzInfo) {
    openFullScreenMushafForSurah(juz.startSurah, juz.startAyah)
  }

  fun openMushafAtAyah(surahNumber: Int, ayahNumber: Int, pageNumber: Int? = null) {
    val resolvedPage = (pageNumber ?: repository.getPageForAyah(surahNumber, ayahNumber))
      .coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
    _highlightedSearchAyah.value = surahNumber to ayahNumber
    _currentMushafPage.value = resolvedPage
    _isFullScreenMushafOpen.value = true
    val meta = QuranCatalog.surahByNumber(surahNumber)
    viewModelScope.launch {
      repository.updateProgress(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        surahName = meta?.englishName ?: "Surah $surahNumber",
        pageNumber = resolvedPage,
      )
      repository.recordKhatmahPageVisit(resolvedPage, countAsWirdProgress = false)
    }
  }

  fun clearHighlightedSearchAyah() {
    _highlightedSearchAyah.value = null
  }

  fun setKhatmahDailyGoal(pagesPerDay: Int) {
    viewModelScope.launch {
      repository.setKhatmahDailyGoal(pagesPerDay)
    }
  }

  fun logKhatmahWirdIncrement(pagesDelta: Int = 1) {
    viewModelScope.launch {
      repository.logManualWirdPages(pagesDelta)
    }
  }

  fun continueKhatmahWird() {
    val page = uiState.value.khatmahPlan.currentPage.coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
    openFullScreenMushaf(page)
  }

  fun completeKhatmahCycle() {
    viewModelScope.launch {
      repository.completeKhatmahAndRestart()
      _surahOrJuzMilestoneCount.value += 1
    }
  }

  fun closeFullScreenMushaf() {
    _isFullScreenMushafOpen.value = false
    _highlightedSearchAyah.value = null
  }

  fun jumpToMushafPage(pageNumber: Int) {
    val clamped = pageNumber.coerceIn(1, BundledQuranStore.TOTAL_MUSHAF_PAGES)
    val prevPage = _currentMushafPage.value
    val changed = prevPage != clamped
    if (changed) {
      val prevJuz = repository.loadMushafPage(prevPage, uiState.value.selectedReciter)?.juzNumber
      val nextJuz = repository.loadMushafPage(clamped, uiState.value.selectedReciter)?.juzNumber
      if (prevJuz != null && nextJuz != null && nextJuz == prevJuz + 1) {
        _surahOrJuzMilestoneCount.value += 1
      }
      _currentMushafPage.value = clamped
    }
    persistPageProgress(clamped, recordKhatmah = changed)
  }

  private fun persistPageProgress(pageNumber: Int, recordKhatmah: Boolean = true) {
    val pageData = repository.loadMushafPage(pageNumber, uiState.value.selectedReciter) ?: return
    val firstSection = pageData.sections.firstOrNull() ?: return
    val firstAyah = firstSection.ayahs.firstOrNull() ?: return
    viewModelScope.launch {
      repository.updateProgress(
        surahNumber = firstSection.meta.number,
        ayahNumber = firstAyah.numberInSurah,
        surahName = firstSection.meta.englishName,
        pageNumber = pageNumber,
      )
      if (recordKhatmah) {
        repository.recordKhatmahPageVisit(pageNumber, countAsWirdProgress = true)
      }
    }
  }

  fun toggleBookmarkForPage(pageNumber: Int) {
    val pageData = repository.loadMushafPage(pageNumber, uiState.value.selectedReciter) ?: return
    val firstSection = pageData.sections.firstOrNull() ?: return
    val firstAyah = firstSection.ayahs.firstOrNull() ?: return
    toggleBookmarkForAyah(firstSection.meta, firstAyah, pageNumber)
  }

  fun toggleBookmarkForAyah(
    surahMeta: QuranSurahMeta,
    ayah: QuranAyah,
    pageNumber: Int = ayah.page,
  ) {
    viewModelScope.launch {
      repository.toggleBookmark(
        surahNumber = surahMeta.number,
        ayahNumber = ayah.numberInSurah,
        surahName = surahMeta.englishName,
        arabicText = ayah.arabicText,
        pageNumber = pageNumber,
      )
    }
  }

  fun playMushafPage(pageNumber: Int) {
    val pageData = repository.loadMushafPage(pageNumber, uiState.value.selectedReciter) ?: return
    val firstSection = pageData.sections.firstOrNull() ?: return
    val targetAyah = firstSection.ayahs.firstOrNull() ?: return
    playSurahFromAyah(firstSection.meta.number, firstSection.meta, targetAyah.numberInSurah)
  }

  fun playSurahFromAyah(
    surahNumber: Int,
    metaHint: QuranSurahMeta? = null,
    ayahNumber: Int = 1,
  ) {
    val reciter = uiState.value.selectedReciter
    viewModelScope.launch {
      val result = repository.loadSurah(
        surahNumber = surahNumber,
        metaHint = metaHint ?: QuranCatalog.surahByNumber(surahNumber),
        language = _language.value,
        reciter = reciter,
      )
      result.onSuccess { fullSurah ->
        val idx = fullSurah.ayahs.indexOfFirst { it.numberInSurah == ayahNumber }.coerceAtLeast(0)
        player.playAyah(
          surahNumber = fullSurah.meta.number,
          surahName = fullSurah.meta.englishName,
          ayahs = fullSurah.ayahs,
          startIndex = idx,
          reciter = reciter,
          autoAdvance = true,
        )
      }
    }
  }

  fun openJuz(juz: QuranJuzInfo) {
    openSurah(juz.startSurah, juz.startAyah)
  }

  fun openNextSurah() {
    val cur = _selectedSurah.value?.meta?.number ?: return
    if (cur < 114) {
      _surahOrJuzMilestoneCount.value += 1
      openSurah(cur + 1)
    }
  }

  fun openPreviousSurah() {
    val cur = _selectedSurah.value?.meta?.number ?: return
    if (cur > 1) {
      openSurah(cur - 1)
    }
  }

  fun openSurah(surahNumber: Int, scrollToAyah: Int? = null) {
    openSurahJob?.cancel()
    openSurahJob = viewModelScope.launch {
      _isLoadingSurah.value = true
      _errorMessage.value = null
      _targetAyahNumber.value = scrollToAyah

      try {
        val metaHint = uiState.value.surahs.firstOrNull { it.number == surahNumber }
          ?: QuranCatalog.surahByNumber(surahNumber)
        val reciter = uiState.value.selectedReciter

        val result = repository.loadSurah(
          surahNumber = surahNumber,
          metaHint = metaHint,
          language = _language.value,
          reciter = reciter,
          translationEdition = _quranTranslationEdition.value,
        )
        result.fold(
          onSuccess = { content ->
            _selectedSurah.value = content
            _isLoadingSurah.value = false
            val targetAyah = scrollToAyah ?: 1
            val page = repository.getPageForAyah(content.meta.number, targetAyah)
            repository.updateProgress(
              surahNumber = content.meta.number,
              ayahNumber = targetAyah,
              surahName = content.meta.englishName,
              pageNumber = page,
            )
          },
          onFailure = { err ->
            _isLoadingSurah.value = false
            _errorMessage.value = err.localizedMessage ?: "Failed to load Surah"
          },
        )
      } catch (ce: kotlinx.coroutines.CancellationException) {
        throw ce
      } finally {
        if (openSurahJob?.isActive != true) {
          _isLoadingSurah.value = false
        }
      }
    }
  }

  fun closeSurah() {
    openSurahJob?.cancel()
    openSurahJob = null
    _isLoadingSurah.value = false
    _selectedSurah.value = null
    _errorMessage.value = null
    _targetAyahNumber.value = null
  }

  fun clearTargetAyah() {
    _targetAyahNumber.value = null
  }

  fun selectReciter(reciter: QuranReciter) {
    viewModelScope.launch {
      repository.setPreferredReciter(reciter)
      val activeState = player.state.value
      val wasPlaying = activeState.isPlaying || activeState.isBuffering
      val activeSurahNum = activeState.surahNumber
      val activeAyahIdx = activeState.currentAyahIndex.coerceAtLeast(0)
      if (wasPlaying) {
        player.stop()
      }

      val open = _selectedSurah.value
      if (open != null) {
        _isLoadingSurah.value = true
        _errorMessage.value = null
        val result = repository.loadSurah(
          surahNumber = open.meta.number,
          metaHint = open.meta,
          language = _language.value,
          reciter = reciter,
        )
        result.fold(
          onSuccess = { reloaded ->
            _selectedSurah.value = reloaded
            _isLoadingSurah.value = false
            if (wasPlaying && reloaded.ayahs.isNotEmpty()) {
              val safeIdx = activeAyahIdx.coerceIn(0, reloaded.ayahs.lastIndex)
              player.playAyah(
                surahNumber = reloaded.meta.number,
                surahName = reloaded.meta.englishName,
                ayahs = reloaded.ayahs,
                startIndex = safeIdx,
                reciter = reciter,
                autoAdvance = true,
              )
            }
          },
          onFailure = { err ->
            _isLoadingSurah.value = false
            _errorMessage.value = err.localizedMessage ?: "Failed to switch reciter"
          },
        )
      } else if (wasPlaying && activeSurahNum != null) {
        val loaded = repository.loadSurah(
          surahNumber = activeSurahNum,
          metaHint = QuranCatalog.surahByNumber(activeSurahNum),
          language = _language.value,
          reciter = reciter,
        ).getOrNull()
        if (loaded != null && loaded.ayahs.isNotEmpty()) {
          val safeIdx = activeAyahIdx.coerceIn(0, loaded.ayahs.lastIndex)
          player.playAyah(
            surahNumber = loaded.meta.number,
            surahName = loaded.meta.englishName,
            ayahs = loaded.ayahs,
            startIndex = safeIdx,
            reciter = reciter,
            autoAdvance = true,
          )
        }
      }
    }
  }

  fun toggleBookmark(ayah: QuranAyah) {
    val surah = _selectedSurah.value ?: return
    viewModelScope.launch {
      repository.toggleBookmark(
        surahNumber = surah.meta.number,
        ayahNumber = ayah.numberInSurah,
        surahName = surah.meta.englishName,
        arabicText = ayah.arabicText,
        pageNumber = ayah.page,
      )
    }
  }

  fun removeBookmark(bookmark: QuranBookmark) {
    viewModelScope.launch {
      repository.deleteBookmark(bookmark.surahNumber, bookmark.ayahNumber)
    }
  }

  fun adjustArabicFontSize(deltaSp: Float) {
    viewModelScope.launch {
      repository.adjustArabicFontSize(deltaSp)
    }
  }

  fun playSurahFromStart() {
    val surah = _selectedSurah.value ?: return
    if (surah.ayahs.isEmpty()) return
    val firstAyah = surah.ayahs.first()
    player.playAyah(
      surahNumber = surah.meta.number,
      surahName = surah.meta.englishName,
      ayahs = surah.ayahs,
      startIndex = 0,
      reciter = surah.reciter,
      autoAdvance = true,
    )
    viewModelScope.launch {
      repository.updateProgress(surah.meta.number, firstAyah.numberInSurah, surah.meta.englishName, firstAyah.page)
    }
  }

  fun playAyahAt(index: Int) {
    val surah = _selectedSurah.value ?: return
    if (index !in surah.ayahs.indices) return
    val ayah = surah.ayahs[index]
    player.playAyah(
      surahNumber = surah.meta.number,
      surahName = surah.meta.englishName,
      ayahs = surah.ayahs,
      startIndex = index,
      reciter = surah.reciter,
      autoAdvance = true,
    )
    viewModelScope.launch {
      repository.updateProgress(surah.meta.number, ayah.numberInSurah, surah.meta.englishName, ayah.page)
    }
  }

  fun togglePlayPause() = player.togglePlayPause()

  fun playNextAyah() = player.playNext()

  fun playPreviousAyah() = player.playPrevious()

  fun stopAudio() = player.stop()

  fun clearAudioError() = player.clearError()

  fun setPlaybackSpeed(speed: Float) = player.setPlaybackSpeed(speed)

  fun setRepeatPerAyah(count: Int) = player.setRepeatPerAyah(count)

  fun setAyahLoopRange(startAyah: Int?, endAyah: Int?) = player.setAyahLoopRange(startAyah, endAyah)

  fun setSleepTimer(minutes: Int?) = player.setSleepTimer(minutes)

  fun setHifzModeEnabled(enabled: Boolean) {
    _hifzModeEnabled.value = enabled
    if (enabled && _hifzMaskMode.value == HifzMaskMode.OFF) {
      _hifzMaskMode.value = HifzMaskMode.FULL_AYAH
    }
  }

  fun setHifzMaskMode(mode: HifzMaskMode) {
    _hifzMaskMode.value = mode
    _hifzModeEnabled.value = mode != HifzMaskMode.OFF
  }

  fun saveHifzRange(
    surahNumber: Int,
    surahNameAr: String,
    surahNameEn: String,
    startAyah: Int,
    endAyah: Int,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.saveHifzRange(
        surahNumber = surahNumber,
        surahNameAr = surahNameAr,
        surahNameEn = surahNameEn,
        startAyah = startAyah,
        endAyah = endAyah,
      )
      val meta = QuranCatalog.surahByNumber(surahNumber)
      if (meta != null && startAyah <= 1 && endAyah >= meta.ayahCount) {
        _surahOrJuzMilestoneCount.value += 1
      }
    }
  }

  fun recordHifzReview(entryId: String, rememberedWell: Boolean) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.recordHifzReview(entryId, rememberedWell)
    }
  }

  fun deleteHifzEntry(entryId: String) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.deleteHifzEntry(entryId)
    }
  }

  fun openHifzReviewEntry(entry: HifzProgressEntity) {
    _isMushafMode.value = false
    _hifzModeEnabled.value = true
    if (_hifzMaskMode.value == HifzMaskMode.OFF) {
      _hifzMaskMode.value = HifzMaskMode.FULL_AYAH
    }
    player.setAyahLoopRange(entry.startAyah, entry.endAyah)
    openSurah(entry.surahNumber, entry.startAyah)
  }

  private fun handleSurahCompleted(completedSurah: Int) {
    val nextSurahNumber = completedSurah + 1
    if (nextSurahNumber !in 1..114) {
      player.stop()
      return
    }
    val reciter = uiState.value.selectedReciter
    viewModelScope.launch {
      val metaHint = uiState.value.surahs.firstOrNull { it.number == nextSurahNumber }
        ?: QuranCatalog.surahByNumber(nextSurahNumber)
      val result = repository.loadSurah(
        surahNumber = nextSurahNumber,
        metaHint = metaHint,
        language = _language.value,
        reciter = reciter,
        translationEdition = _quranTranslationEdition.value,
      )
      result.fold(
        onSuccess = { nextSurah ->
          if (nextSurah.ayahs.isEmpty()) {
            player.stop()
            return@fold
          }
          if (_selectedSurah.value?.meta?.number == completedSurah) {
            _selectedSurah.value = nextSurah
          }
          val firstAyah = nextSurah.ayahs.first()
          player.setAyahLoopRange(null, null)
          player.playAyah(
            surahNumber = nextSurah.meta.number,
            surahName = nextSurah.meta.englishName,
            ayahs = nextSurah.ayahs,
            startIndex = 0,
            reciter = reciter,
            autoAdvance = true,
          )
          repository.updateProgress(
            surahNumber = nextSurah.meta.number,
            ayahNumber = firstAyah.numberInSurah,
            surahName = nextSurah.meta.englishName,
            pageNumber = firstAyah.page,
          )
        },
        onFailure = {
          player.stop()
        },
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    openSurahJob?.cancel()
    translationJob?.cancel()
    wordSearchJob?.cancel()
    downloadJob?.cancel()
    player.onSurahCompleted = null
    if (!player.state.value.isPlaying && !player.state.value.isBuffering) {
      QuranMediaPlaybackService.unregisterPlayer(player)
      if (QuranAudioPlayerHolder.isHeld(player)) {
        player.stop()
      } else {
        player.release()
      }
    }
  }

  private data class AudioAuxState(
    val playbackState: QuranPlaybackState = QuranPlaybackState(),
    val downloadedSurahs: Map<Int, DownloadedSurahAudioInfo> = emptyMap(),
    val activeAudioDownload: AudioDownloadProgress? = null,
  )

  private data class WordSearchFilterState(
    val surahFilter: Int? = null,
    val juzFilter: Int? = null,
    val totalOccurrences: Int = 0,
    val highlightedAyah: Pair<Int, Int>? = null,
  )

  private data class WordSearchState(
    val query: String = "",
    val hits: List<QuranWordSearchHit> = emptyList(),
    val isSearching: Boolean = false,
    val surahFilter: Int? = null,
    val juzFilter: Int? = null,
    val totalOccurrences: Int = 0,
    val highlightedAyah: Pair<Int, Int>? = null,
    val searchHistory: List<String> = emptyList(),
  )

  private data class ReaderAuxState(
    val selectedSurah: QuranSurahContent? = null,
    val isLoadingSurah: Boolean = false,
    val errorMessage: String? = null,
    val targetAyahNumber: Int? = null,
    val playbackState: QuranPlaybackState = QuranPlaybackState(),
    val downloadedSurahs: Map<Int, DownloadedSurahAudioInfo> = emptyMap(),
    val activeAudioDownload: AudioDownloadProgress? = null,
  )

  private data class HifzUiAuxState(
    val enabled: Boolean = false,
    val maskMode: HifzMaskMode = HifzMaskMode.FULL_AYAH,
    val entries: List<HifzProgressEntity> = emptyList(),
    val dueEntries: List<HifzProgressEntity> = emptyList(),
  )

  private data class QuranEnhancementsState(
    val tajweedHighlightEnabled: Boolean = false,
    val quranTranslationEdition: QuranTranslationEdition = QuranTranslationEdition.EN_SAHIH,
    val isDownloadingTranslation: Boolean = false,
    val isCurrentSurahTranslationCached: Boolean = false,
  )

  private data class MushafPrefsState(
    val isMushafMode: Boolean = true,
    val mushafReadingTheme: MushafReadingTheme = MushafReadingTheme.CLASSIC_CREAM,
    val directoryTab: Int = 0,
    val isFullScreenMushafOpen: Boolean = false,
    val currentMushafPage: Int = 1,
    val tajweedHighlightEnabled: Boolean = false,
    val quranTranslationEdition: QuranTranslationEdition = QuranTranslationEdition.EN_SAHIH,
    val isDownloadingTranslation: Boolean = false,
    val isCurrentSurahTranslationCached: Boolean = false,
    val hifzModeEnabled: Boolean = false,
    val hifzMaskMode: HifzMaskMode = HifzMaskMode.FULL_AYAH,
    val hifzEntries: List<HifzProgressEntity> = emptyList(),
    val dueHifzEntries: List<HifzProgressEntity> = emptyList(),
  )

  private data class DirectoryDataState(
    val surahs: List<QuranSurahMeta>,
    val bookmarks: List<QuranBookmark>,
    val progress: com.taha.azanquran.data.local.QuranProgressEntity,
    val cachedSurahCount: Int,
    val searchQuery: String,
  )
}
