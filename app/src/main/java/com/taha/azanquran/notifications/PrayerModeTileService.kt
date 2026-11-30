package com.taha.azanquran.notifications

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerModeTileService : TileService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onStartListening() {
    super.onStartListening()
    refreshTileState()
  }

  override fun onClick() {
    super.onClick()
    val tile = qsTile ?: return
    val currentlyActive = AutoSilentDndManager.getMosqueQuietStatus(applicationContext).isActive
    if (currentlyActive) {
      AutoSilentDndManager.restorePreviousRingerMode(applicationContext)
      tile.state = Tile.STATE_INACTIVE
    } else {
      val outcome = AutoSilentDndManager.activatePrayerSilentMode(
        context = applicationContext,
        durationMinutes = 20,
        preferDndSilent = AutoSilentDndManager.hasNotificationPolicyAccess(applicationContext),
      )
      val activated = outcome == AutoSilentActivationOutcome.ACTIVATED_VIBRATE ||
        outcome == AutoSilentActivationOutcome.ACTIVATED_DND_SILENT ||
        outcome == AutoSilentActivationOutcome.ALREADY_ACTIVE
      tile.state = if (activated) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
    }
    tile.updateTile()
    refreshTileState()
  }

  private fun refreshTileState() {
    scope.launch {
      val settings = runCatching {
        SettingsRepository(applicationContext).settingsFlow.first()
      }.getOrNull()
      val tile = qsTile ?: return@launch
      val now = System.currentTimeMillis()
      val isSilentActive = AutoSilentDndManager.getMosqueQuietStatus(applicationContext, now).isActive
      tile.state = if (isSilentActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE

      if (settings != null) {
        val (_, next) = PrayerTimesCalculator.findNextFardPrayer(settings, now)
        val strings = stringsFor(settings.language)
        tile.label = strings.prayerLabel(next.prayer)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          tile.subtitle = next.formattedTime
        }
      }
      runCatching { tile.updateTile() }
    }
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }
}
