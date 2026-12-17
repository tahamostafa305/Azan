package com.taha.azanquran.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranReciter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranAudioEngineV380Test {

  @Test
  fun playNext_atLastAyah_invokesOnSurahCompletedForSurah1To113_andStopsAt114() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val player = QuranAudioPlayer(context)
    var completedSurah: Int? = null
    player.onSurahCompleted = { completedSurah = it }

    val surah1Ayah = QuranAyah(
      globalNumber = 7,
      numberInSurah = 7,
      arabicText = "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ",
      translationText = "The path of those...",
      audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/7.mp3",
      juz = 1,
      page = 1,
    )
    player.playAyah(
      surahNumber = 1,
      surahName = "الفاتحة",
      reciter = QuranReciter.ALAFASY,
      ayahs = listOf(surah1Ayah),
      startIndex = 0,
    )
    player.playNext()
    assertEquals(1, completedSurah)

    // Surah 114 should NOT trigger next surah autoplay
    completedSurah = null
    player.playAyah(
      surahNumber = 114,
      surahName = "الناس",
      reciter = QuranReciter.ALAFASY,
      ayahs = listOf(surah1Ayah.copy(globalNumber = 6236, numberInSurah = 6)),
      startIndex = 0,
    )
    player.playNext()
    assertNull(completedSurah)
    assertFalse(player.state.value.isPlaying)
    player.release()
  }

  @Test
  fun togglePlayPause_whileBuffering_cancelsAndPausesCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val player = QuranAudioPlayer(context)
    val ayah = QuranAyah(
      globalNumber = 1,
      numberInSurah = 1,
      arabicText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
      translationText = "In the name of Allah",
      audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3",
      juz = 1,
      page = 1,
    )
    player.playAyah(
      surahNumber = 1,
      surahName = "الفاتحة",
      reciter = QuranReciter.ALAFASY,
      ayahs = listOf(ayah),
      startIndex = 0,
    )
    player.togglePlayPause()
    assertFalse("isPlaying must be false after togglePlayPause during buffering", player.state.value.isPlaying)
    assertFalse("isBuffering must be false after togglePlayPause during buffering", player.state.value.isBuffering)
    player.release()
  }
}
