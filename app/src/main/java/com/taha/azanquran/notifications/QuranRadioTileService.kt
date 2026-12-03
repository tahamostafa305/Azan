package com.taha.azanquran.notifications

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.audio.QuranRadioStation
import com.taha.azanquran.audio.QuranRadioUiState
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

data class QuranRadioTilePresentation(
  val tileState: Int,
  val label: String,
  val subtitle: String,
)

@RequiresApi(Build.VERSION_CODES.N)
class QuranRadioTileService : TileService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onStartListening() {
    super.onStartListening()
    applyTileState(isArabic = isDefaultLocaleArabic())
    refreshTileStateWithUserLanguage()
  }

  override fun onClick() {
    super.onClick()
    QuranRadioPlayer.togglePlayPause(applicationContext)
    applyTileState(isArabic = isDefaultLocaleArabic())
    refreshTileStateWithUserLanguage()
  }

  private fun applyTileState(isArabic: Boolean) {
    val tile = qsTile ?: return
    val radioState = QuranRadioPlayer.state.value
    val persistedStation = QuranRadioPlayer.getPersistedStation(applicationContext)
    val presentation = resolveTilePresentation(
      state = radioState,
      persistedStation = persistedStation,
      isArabic = isArabic,
    )
    tile.state = presentation.tileState
    tile.label = presentation.label
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      tile.subtitle = presentation.subtitle
    }
    runCatching { tile.updateTile() }
  }

  private fun refreshTileStateWithUserLanguage() {
    scope.launch {
      val settings = runCatching {
        SettingsRepository(applicationContext).settingsFlow.first()
      }.getOrNull() ?: return@launch
      val isArabic = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
      applyTileState(isArabic = isArabic)
    }
  }

  private fun isDefaultLocaleArabic(): Boolean {
    val lang = Locale.getDefault().language.lowercase(Locale.US)
    return lang == "ar" || lang == "ur"
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }

  companion object {
    const val LABEL_AR = "إذاعة القرآن"
    const val LABEL_EN = "Quran Radio"
    const val CONNECTING_AR = "جارٍ التحميل..."
    const val CONNECTING_EN = "Connecting..."

    fun resolveTilePresentation(
      state: QuranRadioUiState,
      persistedStation: QuranRadioStation,
      isArabic: Boolean,
    ): QuranRadioTilePresentation {
      val active = state.isPlaying || state.isBuffering
      val tileState = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
      val label = if (isArabic) LABEL_AR else LABEL_EN
      val station = state.currentStation ?: persistedStation
      val subtitle = when {
        state.isBuffering -> if (isArabic) CONNECTING_AR else CONNECTING_EN
        else -> if (isArabic) station.nameAr else station.nameEn
      }
      return QuranRadioTilePresentation(
        tileState = tileState,
        label = label,
        subtitle = subtitle,
      )
    }

    fun requestTileUpdate(context: Context) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
      runCatching {
        val appCtx = context.applicationContext ?: context
        TileService.requestListeningState(
          appCtx,
          ComponentName(appCtx, QuranRadioTileService::class.java),
        )
      }
    }
  }
}
