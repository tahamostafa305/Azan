package com.taha.azanquran.enhancements

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.audio.AyahAudioFetcher
import com.taha.azanquran.audio.QuranAudioPlayer
import com.taha.azanquran.audio.QuranOfflineAudioManager
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.QuranDao
import com.taha.azanquran.data.local.QuranRepository
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.DownloadedSurahAudioInfo
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranWordSearchHit
import com.taha.azanquran.domain.quran.ArabicSearchNormalizer
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranFallbackData
import com.taha.azanquran.ui.components.FullScreenMushafScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineQuranSearchAndAudioTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var db: NoorAzanDatabase
  private lateinit var dao: QuranDao
  private lateinit var audioTestDir: File

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(app, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = db.quranDao()
    audioTestDir = File(app.cacheDir, "test_quran_audio_${System.nanoTime()}").apply { mkdirs() }
  }

  @After
  fun teardown() {
    audioTestDir.deleteRecursively()
    db.close()
  }

  // ---------------------------------------------------------------------------
  // 1. ArabicSearchNormalizer + Indexed Room FTS4 Offline Quran Search
  // ---------------------------------------------------------------------------

  @Test
  fun arabicSearchNormalizer_handlesTashkeelAndUthmaniOrthography() {
    val basmalahIndexed = ArabicSearchNormalizer.buildIndexedText("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ")
    assertTrue(basmalahIndexed.contains("بسم الله الرحمن الرحيم"))

    val salahIndexed = ArabicSearchNormalizer.buildIndexedText("وَيُقِيمُونَ ٱلصَّلَوٰةَ")
    assertTrue("Expected standard الصلاه spelling variant to be indexed", salahIndexed.contains("الصلاه"))

    val malikIndexed = ArabicSearchNormalizer.buildIndexedText("مَٰلِكِ يَوْمِ ٱلدِّينِ")
    assertTrue("Expected stripped tokens", malikIndexed.contains("ملك يوم الدين"))
    assertTrue("Expected expanded مالك token", malikIndexed.contains("مالك"))

    assertEquals("الكرسي", ArabicSearchNormalizer.normalizeQuery("الْكُرْسِيّ"))
  }

  @Test
  fun roomSearchIndex_populatesAll6236Ayahs_andFindsWordsOffline() = runBlocking {
    val repo = QuranRepository(dao, app)
    val totalIndexed = repo.ensureSearchIndexPopulated()
    assertEquals(6236, totalIndexed)

    // Searching Ayatul Kursi via root word "كرسي" (matches كُرْسِيُّهُ) and "الحي القيوم" (2:255 -> page 42)
    val kursiHits = repo.searchQuranWords("كرسي")
    assertTrue("Expected Ayatul Kursi (2:255) in results", kursiHits.any { it.surahNumber == 2 && it.numberInSurah == 255 })
    assertEquals(42, kursiHits.first { it.surahNumber == 2 && it.numberInSurah == 255 }.pageNumber)

    val hayyQayyumHits = repo.searchQuranWords("الحي القيوم")
    assertTrue("Expected 2:255 for الحي القيوم", hayyQayyumHits.any { it.surahNumber == 2 && it.numberInSurah == 255 })

    // Multi-word modern spelling "مالك يوم الدين" matches Uthmani "مَٰلِكِ يَوْمِ ٱلدِّينِ" (1:4) via FTS4
    val malikHits = repo.searchQuranWords("مالك يوم الدين")
    assertTrue("Expected Al-Fatihah 1:4 for مالك يوم الدين", malikHits.any { it.surahNumber == 1 && it.numberInSurah == 4 })

    // Standard modern Arabic "الصلاة" matches Uthmani "ٱلصَّلَوٰةَ"
    val salahHits = repo.searchQuranWords("الصلاة")
    assertTrue("Expected verses mentioning Salah", salahHits.any { it.surahNumber == 2 && it.numberInSurah == 3 })

    // Surah Al-Ikhlas 112:1 query
    val ikhlasHits = repo.searchQuranWords("قل هو الله احد")
    assertTrue(ikhlasHits.any { it.surahNumber == 112 && it.numberInSurah == 1 && it.pageNumber == 604 })
  }

  // ---------------------------------------------------------------------------
  // 2. Offline Ayah-by-Ayah Audio Download, Caching, Deletion & Local Playback
  // ---------------------------------------------------------------------------

  @Test
  fun offlineAudioManager_downloadsCachesAndDeletesSurah_andPlayerPrefersLocalFile() = runBlocking {
    val requestedUrls = mutableListOf<String>()
    val fakeMp3Bytes = byteArrayOf(0x49, 0x44, 0x33, 0x03, 0x00, 0x01, 0x02, 0x03) // valid-looking header bytes
    val manager = QuranOfflineAudioManager(
      rootDir = audioTestDir,
      dao = dao,
      fetcher = AyahAudioFetcher { url ->
        requestedUrls.add(url)
        fakeMp3Bytes
      },
    )

    val surahOne = QuranFallbackData.offlineFallbackSurah(1, QuranReciter.ALAFASY)!!
    val result = manager.downloadSurah(
      surahNumber = 1,
      surahName = surahOne.meta.englishName,
      ayahs = surahOne.ayahs,
      reciter = QuranReciter.ALAFASY,
    )
    assertTrue(result.isSuccess)
    assertEquals(7, requestedUrls.size)

    val globalNumbers = surahOne.ayahs.map { it.globalNumber }
    assertTrue(manager.isSurahFullyCached(QuranReciter.ALAFASY, globalNumbers))
    assertEquals(7, manager.countCachedAyahs(QuranReciter.ALAFASY, globalNumbers))
    val cachedFile = manager.localAyahFile(QuranReciter.ALAFASY, globalNumbers.first())
    assertNotNull(cachedFile)
    assertEquals(fakeMp3Bytes.size.toLong(), cachedFile!!.length())

    val roomEntries = dao.observeDownloadedAudioForReciter(QuranReciter.ALAFASY.editionId).first()
    assertEquals(1, roomEntries.size)
    assertTrue(roomEntries.first().isComplete)
    assertEquals(7, roomEntries.first().downloadedAyahs)

    // Verify QuranAudioPlayer resolves offline source when local cached file exists
    val player = QuranAudioPlayer { reciter, globalNum ->
      manager.localAyahFile(reciter, globalNum)
    }
    player.playAyah(
      surahNumber = 1,
      surahName = surahOne.meta.englishName,
      ayahs = surahOne.ayahs,
      startIndex = 0,
      reciter = QuranReciter.ALAFASY,
      autoAdvance = false,
    )
    assertTrue("Expected player state to mark offline local source", player.state.value.isOfflineSource)
    assertEquals(1, player.state.value.currentPageNumber)
    player.stop()

    // Delete downloaded audio and confirm cleanup
    manager.deleteSurahAudio(1, surahOne.ayahs, QuranReciter.ALAFASY)
    assertFalse(manager.isSurahFullyCached(QuranReciter.ALAFASY, globalNumbers))
    assertNull(manager.localAyahFile(QuranReciter.ALAFASY, globalNumbers.first()))
    assertTrue(dao.observeDownloadedAudioForReciter(QuranReciter.ALAFASY.editionId).first().isEmpty())
  }

  // ---------------------------------------------------------------------------
  // 3. UI Integration: Word Search in Index Sheet + Offline Audio Manager & Strip
  // ---------------------------------------------------------------------------

  @Test
  fun fullScreenMushaf_indexSheetSearchesWordsAndJumpsToPage() {
    var activePage by mutableIntStateOf(1)
    var wordHits by mutableStateOf<List<QuranWordSearchHit>>(emptyList())

    val sampleKursiHit = QuranWordSearchHit(
      globalNumber = 262,
      surahNumber = 2,
      numberInSurah = 255,
      surahArabicName = "سُورَةُ البَقَرَةِ",
      surahEnglishName = "Al-Baqara",
      pageNumber = 42,
      juzNumber = 3,
      arabicText = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ",
    )

    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = activePage,
          surahs = QuranCatalog.allSurahsMeta,
          bookmarks = emptyList(),
          arabicFontSizeSp = 24f,
          isParchmentPaper = true,
          selectedReciter = QuranReciter.ALAFASY,
          playbackState = QuranPlaybackState(),
          onPageChanged = { activePage = it },
          onSelectSurahForPage = {},
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = {},
          onTogglePaperTheme = {},
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = {},
          wordSearchResults = wordHits,
          onWordSearchQueryChange = { q ->
            wordHits = if (q.contains("الكرسي")) listOf(sampleKursiHit) else emptyList()
          },
          language = AppLanguage.EN,
        )
      }
    }

    composeRule.onNodeWithTag("mushaf_fs_overflow_button").performClick()
    composeRule.onNodeWithTag("mushaf_fs_index_button").performClick()
    composeRule.onNodeWithTag("mushaf_index_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_index_search").performTextInput("الكرسي")
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("mushaf_index_word_results_header").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_index_word_2_255").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    assertEquals(42, activePage)
  }

  @Test
  fun fullScreenMushaf_offlineAudioSheetDownloadsAndDisplaysOfflinePlaybackStrip() {
    var downloadedMap by mutableStateOf<Map<Int, DownloadedSurahAudioInfo>>(emptyMap())
    var playbackState by mutableStateOf(QuranPlaybackState())
    var downloadedSurahRequested = 0

    composeRule.setContent {
      NoorAzanTheme {
        FullScreenMushafScreen(
          currentPage = 1,
          surahs = QuranCatalog.allSurahsMeta,
          bookmarks = emptyList(),
          arabicFontSizeSp = 24f,
          isParchmentPaper = true,
          selectedReciter = QuranReciter.ALAFASY,
          playbackState = playbackState,
          onPageChanged = {},
          onSelectSurahForPage = {},
          onSelectJuzForPage = {},
          onToggleBookmarkForPage = {},
          onTogglePaperTheme = {},
          onAdjustFontSize = {},
          onPlayPage = {},
          onTogglePlayPause = {},
          onClose = {},
          downloadedSurahs = downloadedMap,
          onDownloadSurahAudio = { sNum ->
            downloadedSurahRequested = sNum
            downloadedMap = mapOf(
              sNum to DownloadedSurahAudioInfo(
                reciterId = QuranReciter.ALAFASY.editionId,
                surahNumber = sNum,
                totalAyahs = 7,
                downloadedAyahs = 7,
                totalBytes = 140_000L,
                isComplete = true,
              )
            )
          },
          onPlaySurahFromStart = { sNum ->
            playbackState = QuranPlaybackState(
              isPlaying = true,
              surahNumber = sNum,
              surahName = "Al-Faatiha",
              currentAyahIndex = 0,
              currentAyahNumber = 1,
              currentPageNumber = 1,
              totalAyahs = 7,
              reciter = QuranReciter.ALAFASY,
              isOfflineSource = true,
            )
          },
        )
      }
    }

    composeRule.onNodeWithTag("mushaf_fs_overflow_button").performClick()
    composeRule.onNodeWithTag("mushaf_fs_audio_manager_button").performClick()
    composeRule.onNodeWithTag("mushaf_audio_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_audio_download_current").performClick()
    assertEquals(1, downloadedSurahRequested)

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mushaf_audio_play_current").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("mushaf_fs_audio_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("mushaf_fs_offline_badge").assertIsDisplayed()
  }
}
