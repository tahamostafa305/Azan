package com.taha.azanquran.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.localization.stringsFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranRepositoryTest {

  private lateinit var context: Context
  private lateinit var db: NoorAzanDatabase
  private lateinit var dao: QuranDao

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = db.quranDao()
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun observeSurahs_providesAll114OfflineSurahs() = runBlocking {
    val repo = QuranRepository(dao, context)
    repo.syncSurahDirectory().getOrThrow()
    val surahs = repo.observeSurahs().first()
    assertEquals(114, surahs.size)
    assertTrue(surahs.any { it.number == 1 && it.englishName == "Al-Faatiha" })
    assertTrue(surahs.any { it.number == 114 })
    assertEquals(114, repo.observeCachedSurahCount().first())
  }

  @Test
  fun bundledOfflineQuran_loadsAll114Surahs_and_all604Pages_completelyOffline() = runBlocking {
    val repo = QuranRepository(dao, context)

    // Verify all 114 Surahs load completely offline with zero network dependency
    for (surahNum in 1..BundledQuranStore.TOTAL_SURAHS) {
      val res = repo.loadSurah(
        surahNumber = surahNum,
        metaHint = null,
        language = AppLanguage.EN,
        reciter = QuranReciter.ALAFASY,
      )
      assertTrue("Expected offline Surah $surahNum to succeed", res.isSuccess)
      val surah = res.getOrThrow()
      assertTrue("Surah $surahNum should have ayahs", surah.ayahs.isNotEmpty())
      assertTrue("Surah $surahNum should be marked offline ready", surah.isOfflineCached)
    }

    // Verify all 604 Mushaf pages load completely offline with valid Juz & Hizb metadata
    for (page in 1..BundledQuranStore.TOTAL_MUSHAF_PAGES) {
      val pageData = repo.loadMushafPage(page, QuranReciter.ALAFASY)
      assertNotNull("Missing Mushaf page $page", pageData)
      assertEquals(page, pageData!!.pageNumber)
      assertTrue("Invalid Juz on page $page", pageData.juzNumber in 1..30)
      assertTrue("Invalid Hizb quarter on page $page", pageData.hizbQuarter in 1..240)
      assertTrue("Page $page should contain at least one section", pageData.sections.isNotEmpty())
    }

    // Verify multi-Surah page (Page 604 has Surahs 112, 113, 114)
    val page604 = repo.loadMushafPage(604)!!
    assertEquals(listOf(112, 113, 114), page604.sections.map { it.meta.number })
    assertTrue(page604.sections.all { it.startsOnThisPage })
  }

  @Test
  fun loadSurah_usesRoomCacheOverrideFirst() = runBlocking {
    val repo = QuranRepository(dao, context)
    repo.ensureVerifiedQuranTextMigrated()

    dao.upsertSurahs(
      listOf(
        QuranSurahEntity(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Faatiha", "The Opening", "Meccan", 1)
      )
    )
    dao.upsertAyahs(
      listOf(
        QuranAyahEntity(
          key = "1_1_en.sahih_ar.mahermuaiqly",
          surahNumber = 1,
          globalNumber = 1,
          numberInSurah = 1,
          arabicText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
          translationText = "Cached translation",
          audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.mahermuaiqly/1.mp3",
          translationEdition = "en.sahih",
          reciterId = "ar.mahermuaiqly",
          juz = 1,
          page = 1,
        )
      )
    )
    val metaHint = repo.observeSurahs().first().first { it.number == 1 }
    val cachedResult = repo.loadSurah(1, metaHint, AppLanguage.EN, QuranReciter.MAHER)
    assertTrue(cachedResult.isSuccess)
    assertEquals("Cached translation", cachedResult.getOrThrow().ayahs.first().translationText)
  }

  @Test
  fun bookmarksAndProgress_persistPageAndClampCorrectly() = runBlocking {
    val repo = QuranRepository(dao, context)

    val added = repo.toggleBookmark(1, 5, "Al-Faatiha", "إِيَّاكَ نَعْبُدُ", pageNumber = 1)
    assertTrue(added)
    val bookmarks = repo.observeBookmarks().first()
    assertEquals(1, bookmarks.size)
    assertEquals(1, bookmarks.first().pageNumber)

    val removed = repo.toggleBookmark(1, 5, "Al-Faatiha", "إِيَّاكَ نَعْبُدُ", pageNumber = 1)
    assertFalse(removed)
    assertTrue(repo.observeBookmarks().first().isEmpty())

    repo.updateProgress(18, 10, "Al-Kahf", pageNumber = 294)
    repo.setPreferredReciter(QuranReciter.HUSARY)
    repo.adjustArabicFontSize(100f)

    val progress = repo.observeProgress().first()
    assertEquals(18, progress.lastSurahNumber)
    assertEquals(10, progress.lastAyahNumber)
    assertEquals("Al-Kahf", progress.lastSurahName)
    assertEquals(294, progress.lastPageNumber)
    assertEquals(QuranReciter.HUSARY.editionId, progress.preferredReciterId)
    assertEquals(38f, progress.arabicFontSizeSp, 0.01f)
  }

  @Test
  fun allAdhanVoices_haveValidRawResourcesAndLocalizedLabels() {
    assertTrue("Expected at least 15 Adhan voices", AdhanSound.entries.size >= 15)
    AdhanSound.entries.forEach { sound ->
      val resId = context.resources.getIdentifier(sound.rawResName, "raw", context.packageName)
      assertNotEquals("Missing raw resource for ${sound.rawResName}", 0, resId)
      val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
      when (sound) {
        AdhanSound.SOFT_TAKBIR -> Unit
        AdhanSound.TWO_TAKBEERS -> {
          assertTrue(
            "Expected real trimmed Two-Takbeers MP3 (>10KB) for ${sound.rawResName}, was ${bytes.size} bytes",
            bytes.size > 10_000,
          )
        }
        else -> {
          assertTrue(
            "Expected real Adhan MP3 (>100KB) for ${sound.rawResName}, was ${bytes.size} bytes",
            bytes.size > 100_000,
          )
        }
      }
      AppLanguage.entries.forEach { lang ->
        val strings = stringsFor(lang)
        val label = strings.soundLabel(sound)
        val meta = strings.soundMetaLabel(sound)
        assertTrue("Blank label for $sound in $lang", label.isNotBlank())
        assertTrue("Blank meta for $sound in $lang", meta.isNotBlank())
      }
    }
  }
}
