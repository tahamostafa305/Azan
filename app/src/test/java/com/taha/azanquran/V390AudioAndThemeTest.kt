package com.taha.azanquran

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.audio.QuranAudioPlayerHolder
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.QuranRepository
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.ui.theme.colorSchemeFor
import com.taha.azanquran.ui.theme.isDynamicColorEnabled
import com.taha.azanquran.ui.theme.resolveMaterialYouColorScheme
import com.taha.azanquran.ui.theme.setDynamicColorEnabled
import com.taha.azanquran.ui.viewmodel.QuranViewModel
import kotlinx.coroutines.awaitCancellation
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V390AudioAndThemeTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    QuranAudioPlayerHolder.clearForTests()
    context.getSharedPreferences("taha_dynamic_theme", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @After
  fun tearDown() {
    QuranAudioPlayerHolder.clearForTests()
    context.getSharedPreferences("taha_dynamic_theme", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @Test
  fun quranAudioPlayerHolder_returnsSameSingletonInstanceAcrossRepeatedCalls() {
    val first = QuranAudioPlayerHolder.get(context)
    val second = QuranAudioPlayerHolder.get(context)
    assertSame(first, second)

    QuranAudioPlayerHolder.clearForTests()
    val third = QuranAudioPlayerHolder.get(context)
    assertNotSame(first, third)
  }

  @Test
  fun quranViewModel_onClearedPreservesActivePlaybackAndStopsWhenIdle() {
    val db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    // Keep the in-memory DB open for GC rather than closing synchronously while QuranViewModel's
    // init Dispatchers.IO migration/sync coroutine may still be executing; closing here previously
    // caused UncaughtExceptionsBeforeTest to leak into subsequent Compose test classes on CI.
    val repo = QuranRepository(db.quranDao(), context, db.hifzProgressDao())
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val activeNetwork = cm.activeNetwork
    if (activeNetwork != null) {
      val caps = ShadowNetworkCapabilities.newInstance()
      Shadows.shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      Shadows.shadowOf(cm).setNetworkCapabilities(activeNetwork, caps)
    }
    val player = QuranAudioPlayerHolder.get(context)
    player.audioBytesFetcher = { awaitCancellation() }

    val store1 = ViewModelStore()
    val factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T =
        QuranViewModel(repository = repo, appContext = context) as T
    }
    ViewModelProvider(store1, factory)[QuranViewModel::class.java]
    assertNotNull(player.onSurahCompleted)

    val sampleAyah = QuranAyah(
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
      surahName = "Al-Faatiha",
      ayahs = listOf(sampleAyah),
      startIndex = 0,
      reciter = QuranReciter.ALAFASY,
    )
    assertTrue(player.state.value.isBuffering)

    // Clearing the ViewModel while buffering/playing detaches callback but keeps playback alive.
    store1.clear()
    assertNull(player.onSurahCompleted)
    assertTrue(player.state.value.isBuffering)

    // Re-creating a ViewModel attaches to the same holder player.
    val store2 = ViewModelStore()
    ViewModelProvider(store2, factory)[QuranViewModel::class.java]
    assertNotNull(player.onSurahCompleted)

    // Once stopped (idle), clearing the ViewModel detaches cleanly without killing the holder.
    player.stop()
    assertFalse(player.state.value.isPlaying)
    assertFalse(player.state.value.isBuffering)
    store2.clear()
    assertNull(player.onSurahCompleted)
    assertSame(player, QuranAudioPlayerHolder.get(context))
  }

  @Test
  fun dynamicColorPreference_persistsInSharedPreferences() {
    assertFalse(isDynamicColorEnabled(context))

    setDynamicColorEnabled(context, true)
    assertTrue(isDynamicColorEnabled(context))
    assertTrue(
      context.getSharedPreferences("taha_dynamic_theme", Context.MODE_PRIVATE)
        .all
        .values
        .contains(true)
    )

    setDynamicColorEnabled(context, false)
    assertFalse(isDynamicColorEnabled(context))
  }

  @Test
  fun resolveMaterialYouColorScheme_returnsNonNullOnApi31Plus() {
    val fallbackDark = colorSchemeFor(ThemePalette.TAHA_NAVY, darkTheme = true)
    val fallbackLight = colorSchemeFor(ThemePalette.TAHA_NAVY, darkTheme = false)

    val resolvedDark = resolveMaterialYouColorScheme(
      context = context,
      darkTheme = true,
      fallback = fallbackDark,
    )
    val resolvedLight = resolveMaterialYouColorScheme(
      context = context,
      darkTheme = false,
      fallback = fallbackLight,
    )

    assertNotNull(resolvedDark)
    assertNotNull(resolvedLight)
  }
}
