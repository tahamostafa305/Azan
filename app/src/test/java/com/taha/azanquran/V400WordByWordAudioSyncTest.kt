package com.taha.azanquran

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.audio.QuranAudioPlayer
import com.taha.azanquran.audio.WordPronunciationPlayer
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.quran.QuranWordByWordRepository
import com.taha.azanquran.domain.quran.WordTimingSegment
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V400WordByWordAudioSyncTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    WordPronunciationPlayer.stop()
  }

  @After
  fun tearDown() {
    WordPronunciationPlayer.stop()
  }

  @Test
  fun normalizeWordAudioUrl_handlesNullBlankRelativeAndFullHttpsUrls() {
    assertNull(QuranWordByWordRepository.normalizeWordAudioUrl(null))
    assertNull(QuranWordByWordRepository.normalizeWordAudioUrl("   "))
    assertEquals(
      "https://audio.qurancdn.com/wbw/001_001_001.mp3",
      QuranWordByWordRepository.normalizeWordAudioUrl("wbw/001_001_001.mp3"),
    )
    assertEquals(
      "https://audio.qurancdn.com/wbw/001_001_002.mp3",
      QuranWordByWordRepository.normalizeWordAudioUrl(" /wbw/001_001_002.mp3 "),
    )
    assertEquals(
      "https://audio.qurancdn.com/wbw/001_001_003.mp3",
      QuranWordByWordRepository.normalizeWordAudioUrl("https://audio.qurancdn.com/wbw/001_001_003.mp3"),
    )
    assertEquals(
      "https://mirrors.example.com/wbw/001_001_004.mp3",
      QuranWordByWordRepository.normalizeWordAudioUrl("//mirrors.example.com/wbw/001_001_004.mp3"),
    )
  }

  @Test
  fun parseWordsJson_extractsNormalizedAudioUrlAndPreservesBackwardsCompatWhenAbsent() {
    val payload = """
      {
        "verse": {
          "id": 1,
          "verse_key": "1:1",
          "words": [
            {
              "position": 1,
              "char_type_name": "word",
              "text_uthmani": "بِسْمِ",
              "audio_url": "wbw/001_001_001.mp3",
              "translation": { "text": "In (the) name" }
            },
            {
              "position": 2,
              "char_type_name": "word",
              "text_uthmani": "ٱللَّهِ",
              "audio_url": "https://audio.qurancdn.com/wbw/001_001_002.mp3",
              "translation": { "text": "(of) Allah" }
            },
            {
              "position": 3,
              "char_type_name": "word",
              "text_uthmani": "ٱلرَّحْمَـٰنِ",
              "translation": { "text": "the Most Gracious" }
            },
            {
              "position": 4,
              "char_type_name": "end",
              "text_uthmani": "١",
              "translation": { "text": null }
            }
          ]
        }
      }
    """.trimIndent()

    val parsed = QuranWordByWordRepository.parseWordsJson(payload)
    assertEquals(3, parsed.size)
    assertEquals("https://audio.qurancdn.com/wbw/001_001_001.mp3", parsed[0].audioUrl)
    assertEquals("https://audio.qurancdn.com/wbw/001_001_002.mp3", parsed[1].audioUrl)
    assertNull(parsed[2].audioUrl)
  }

  @Test
  fun parseRecitationSegmentsJson_parsesRealAlafasy1_1Payload() {
    val payload = """
      {
        "audio_files": [
          {
            "verse_key": "1:1",
            "segments": [
              [0, 1, 60, 610],
              [1, 2, 620, 1310],
              [2, 3, 1320, 2240],
              [3, 4, 2250, 3850]
            ],
            "url": "Alafasy/mp3/001001.mp3"
          }
        ]
      }
    """.trimIndent()

    val segments = QuranWordByWordRepository.parseRecitationSegmentsJson(payload)
    assertEquals(
      listOf(
        WordTimingSegment(wordPosition = 1, startMs = 60L, endMs = 610L),
        WordTimingSegment(wordPosition = 2, startMs = 620L, endMs = 1310L),
        WordTimingSegment(wordPosition = 3, startMs = 1320L, endMs = 2240L),
        WordTimingSegment(wordPosition = 4, startMs = 2250L, endMs = 3850L),
      ),
      segments,
    )
  }

  @Test
  fun findActiveWordPosition_matchesExactBoundariesAndReturnsNullOutsideRange() {
    val segments = listOf(
      WordTimingSegment(wordPosition = 1, startMs = 60L, endMs = 610L),
      WordTimingSegment(wordPosition = 2, startMs = 620L, endMs = 1310L),
      WordTimingSegment(wordPosition = 3, startMs = 1320L, endMs = 2240L),
      WordTimingSegment(wordPosition = 4, startMs = 2250L, endMs = 3850L),
    )

    assertNull(QuranWordByWordRepository.findActiveWordPosition(segments, -1L))
    assertNull(QuranWordByWordRepository.findActiveWordPosition(segments, 59L))
    assertEquals(1, QuranWordByWordRepository.findActiveWordPosition(segments, 60L))
    assertEquals(1, QuranWordByWordRepository.findActiveWordPosition(segments, 350L))
    assertEquals(1, QuranWordByWordRepository.findActiveWordPosition(segments, 610L))
    assertNull(QuranWordByWordRepository.findActiveWordPosition(segments, 615L))
    assertEquals(2, QuranWordByWordRepository.findActiveWordPosition(segments, 620L))
    assertEquals(2, QuranWordByWordRepository.findActiveWordPosition(segments, 1310L))
    assertEquals(4, QuranWordByWordRepository.findActiveWordPosition(segments, 2250L))
    assertEquals(4, QuranWordByWordRepository.findActiveWordPosition(segments, 3850L))
    assertNull(QuranWordByWordRepository.findActiveWordPosition(segments, 3851L))
    assertNull(QuranWordByWordRepository.findActiveWordPosition(emptyList(), 500L))
  }

  @Test
  fun recitationIdFor_mapsKnownRecitersAndReturnsNullForUnmappedOnes() {
    assertEquals(7, QuranWordByWordRepository.recitationIdFor(QuranReciter.ALAFASY))
    assertEquals(2, QuranWordByWordRepository.recitationIdFor(QuranReciter.ABDUL_BASIT))
    assertEquals(9, QuranWordByWordRepository.recitationIdFor(QuranReciter.MINSHAWI))
    assertEquals(6, QuranWordByWordRepository.recitationIdFor(QuranReciter.HUSARY))
    assertEquals(10, QuranWordByWordRepository.recitationIdFor(QuranReciter.SHURAIM))
    assertEquals(3, QuranWordByWordRepository.recitationIdFor(QuranReciter.SUDAIS))
    assertEquals(4, QuranWordByWordRepository.recitationIdFor(QuranReciter.SHATRI))
    assertEquals(5, QuranWordByWordRepository.recitationIdFor(QuranReciter.HANI_RIFAI))
    assertNull(QuranWordByWordRepository.recitationIdFor(QuranReciter.MAHER))
    assertNull(QuranWordByWordRepository.recitationIdFor(QuranReciter.AYYUB))
  }

  @Test
  fun resolveWordTimingSegments_cachesOnDiskAndReturnsEmptyListWhenOfflineOrErrored() = runBlocking {
    val filesRoot = tempFolder.newFolder("wbw_segments_test")
    val samplePayload = """
      {
        "audio_files": [
          {
            "verse_key": "1:1",
            "segments": [[0, 1, 60, 610], [1, 2, 620, 1310]]
          }
        ]
      }
    """.trimIndent()

    val offlineBefore = QuranWordByWordRepository.resolveWordTimingSegments(
      filesRoot = filesRoot,
      recitationId = 7,
      surahNumber = 1,
      ayahNumber = 1,
      allowNetwork = false,
      isOnline = false,
      networkFetch = { _, _, _ -> throw AssertionError("Must not hit network offline") },
    )
    assertTrue(offlineBefore.isEmpty())

    val errored = QuranWordByWordRepository.resolveWordTimingSegments(
      filesRoot = filesRoot,
      recitationId = 7,
      surahNumber = 1,
      ayahNumber = 1,
      allowNetwork = true,
      isOnline = true,
      networkFetch = { _, _, _ -> error("Simulated network failure") },
    )
    assertTrue(errored.isEmpty())

    val fetched = QuranWordByWordRepository.resolveWordTimingSegments(
      filesRoot = filesRoot,
      recitationId = 7,
      surahNumber = 1,
      ayahNumber = 1,
      allowNetwork = true,
      isOnline = true,
      networkFetch = { _, _, _ -> samplePayload },
    )
    assertEquals(2, fetched.size)
    val cacheFile = QuranWordByWordRepository.segmentsCacheFileFor(filesRoot, 7, 1, 1)
    assertTrue(cacheFile.exists())
    assertTrue(cacheFile.path.replace('\\', '/').endsWith("wbw_cache_v1/segments/7/1_1.json"))

    val offlineAfter = QuranWordByWordRepository.resolveWordTimingSegments(
      filesRoot = filesRoot,
      recitationId = 7,
      surahNumber = 1,
      ayahNumber = 1,
      allowNetwork = false,
      isOnline = false,
      networkFetch = { _, _, _ -> throw AssertionError("Should read from disk cache") },
    )
    assertEquals(fetched, offlineAfter)
  }

  @Test
  fun quranAudioPlayer_getCurrentPositionMs_and_wordPronunciationPlayer_areSafeOnRobolectric() {
    val player = QuranAudioPlayer(appContext = context)
    assertEquals(0L, player.getCurrentPositionMs())
    player.release()

    var errorText: String? = null
    WordPronunciationPlayer.playWord(
      context = context,
      wordPosition = 1,
      audioUrl = null,
      onError = { errorText = it },
    )
    assertEquals("Pronunciation audio is unavailable for this word.", errorText)
    assertNull(WordPronunciationPlayer.isPlayingWordPosition)
  }
}
