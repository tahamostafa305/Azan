package com.taha.azanquran.notifications

import android.content.Context
import android.service.quicksettings.Tile
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.audio.QuranRadioUiState
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranRadioTileServiceTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun resolveTilePresentation_whenInactive_usesInactiveStateAndPersistedStation() {
    val persisted = QuranRadioPlayer.stations.first()
    val state = QuranRadioUiState(
      currentStation = null,
      isPlaying = false,
      isBuffering = false,
    )

    val arPresentation = QuranRadioTileService.resolveTilePresentation(
      state = state,
      persistedStation = persisted,
      isArabic = true,
    )
    assertEquals(Tile.STATE_INACTIVE, arPresentation.tileState)
    assertEquals("إذاعة القرآن", arPresentation.label)
    assertEquals(persisted.nameAr, arPresentation.subtitle)

    val enPresentation = QuranRadioTileService.resolveTilePresentation(
      state = state,
      persistedStation = persisted,
      isArabic = false,
    )
    assertEquals(Tile.STATE_INACTIVE, enPresentation.tileState)
    assertEquals("Quran Radio", enPresentation.label)
    assertEquals(persisted.nameEn, enPresentation.subtitle)
  }

  @Test
  fun resolveTilePresentation_whenPlaying_usesActiveStateAndActiveStationName() {
    val persisted = QuranRadioPlayer.stations.first()
    val activeStation = QuranRadioPlayer.stations[1]
    val state = QuranRadioUiState(
      currentStation = activeStation,
      isPlaying = true,
      isBuffering = false,
    )

    val arPresentation = QuranRadioTileService.resolveTilePresentation(
      state = state,
      persistedStation = persisted,
      isArabic = true,
    )
    assertEquals(Tile.STATE_ACTIVE, arPresentation.tileState)
    assertEquals(activeStation.nameAr, arPresentation.subtitle)

    val enPresentation = QuranRadioTileService.resolveTilePresentation(
      state = state,
      persistedStation = persisted,
      isArabic = false,
    )
    assertEquals(Tile.STATE_ACTIVE, enPresentation.tileState)
    assertEquals(activeStation.nameEn, enPresentation.subtitle)
  }

  @Test
  fun resolveTilePresentation_whenBuffering_usesActiveStateAndConnectingSubtitle() {
    val station = QuranRadioPlayer.stations.first()
    val state = QuranRadioUiState(
      currentStation = station,
      isPlaying = false,
      isBuffering = true,
    )

    val arPresentation = QuranRadioTileService.resolveTilePresentation(
      state = state,
      persistedStation = station,
      isArabic = true,
    )
    assertEquals(Tile.STATE_ACTIVE, arPresentation.tileState)
    assertEquals("جارٍ التحميل...", arPresentation.subtitle)

    val enPresentation = QuranRadioTileService.resolveTilePresentation(
      state = state,
      persistedStation = station,
      isArabic = false,
    )
    assertEquals(Tile.STATE_ACTIVE, enPresentation.tileState)
    assertEquals("Connecting...", enPresentation.subtitle)
  }

  @Test
  fun requestTileUpdate_isSafeAndDoesNotThrow() {
    QuranRadioTileService.requestTileUpdate(context)
  }
}
