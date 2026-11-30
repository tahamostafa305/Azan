package com.taha.azanquran.wear

import android.app.NotificationManager
import android.content.Context
import com.google.android.gms.wearable.CapabilityInfo
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.diagnostics.AppCrashReporter
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.AzanPlaybackForegroundService
import com.taha.azanquran.notifications.FullScreenAzanActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Receives two-way commands from paired Wear OS smartwatches over the Wearable MessageClient:
 * - `/taha/silence_azan`: Silences active Azan playback (foreground service, full-screen activity, or preview)
 *   and broadcasts `isActive = false` back to the watch.
 * - `/taha/request_sync`: Pushes the latest daily prayer schedule, next prayer countdown, and Qibla bearing
 *   back to the requesting smartwatch.
 */
class TahaWearableListenerService : WearableListenerService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onMessageReceived(messageEvent: MessageEvent) {
    super.onMessageReceived(messageEvent)
    when (messageEvent.path) {
      WearOsSyncManager.PATH_SILENCE_AZAN -> handleSilenceFromWatch()
      WearOsSyncManager.PATH_REQUEST_SYNC -> handleSyncRequestFromWatch()
    }
  }

  override fun onCapabilityChanged(capabilityInfo: CapabilityInfo) {
    super.onCapabilityChanged(capabilityInfo)
    if (capabilityInfo.name == WearOsSyncManager.CAPABILITY_WATCH_APP && capabilityInfo.nodes.isNotEmpty()) {
      handleSyncRequestFromWatch()
    }
  }

  private fun handleSilenceFromWatch() {
    FullScreenAzanActivity.silenceActiveIfRunning()
    AzanPlaybackForegroundService.stop(applicationContext)
    AzanNotificationHelper.stopPreview()
    SmartwatchBridgeManager.cancelAzanWatchMirrorAlert(applicationContext)
    runCatching {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return@runCatching
      nm.cancel(AzanPlaybackForegroundService.NOTIFICATION_ID)
      for (prayer in PrayerName.entries) {
        nm.cancel(2100 + prayer.ordinal)
      }
    }
    WearOsSyncManager.syncAzanPlaybackStateAsync(
      context = applicationContext,
      prayerName = "",
      formattedTime = "",
      isActive = false,
    )
  }

  private fun handleSyncRequestFromWatch() {
    val appCtx = applicationContext
    serviceScope.launch {
      try {
        withTimeoutOrNull(SYNC_TIMEOUT_MILLIS) {
          val settings = SettingsRepository(appCtx).settingsFlow.first()
          WearOsSyncManager.syncFullSchedule(
            context = appCtx,
            settings = settings,
          )
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (err: Throwable) {
        AppCrashReporter.recordNonFatal(appCtx, "TahaWearableListenerService.syncRequest", err)
      }
    }
  }

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val SYNC_TIMEOUT_MILLIS = 10_000L
  }
}
