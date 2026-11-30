package com.taha.azanquran.wear.data

import com.google.android.gms.wearable.CapabilityInfo
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.taha.azanquran.wear.complication.NextPrayerComplicationService
import com.taha.azanquran.wear.tile.NextPrayerTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Background Wearable Data Layer listener running on Wear OS.
 * Updates [WearPrayerStore] and refreshes watch face complications and tiles immediately when the
 * paired phone pushes a new daily prayer schedule, next prayer update, or Azan ringing state.
 */
class WearDataSyncListenerService : WearableListenerService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onDataChanged(dataEvents: DataEventBuffer) {
    super.onDataChanged(dataEvents)
    var shouldUpdateComplication = false
    var shouldUpdateTile = false

    for (event in dataEvents) {
      if (event.type != DataEvent.TYPE_CHANGED) continue
      val item = event.dataItem
      val path = item.uri.path ?: continue
      val map = runCatching { DataMapItem.fromDataItem(item).dataMap }.getOrNull() ?: continue

      when (path) {
        WearSyncProtocol.PATH_DAILY_SCHEDULE -> {
          val rawJson = map.getString(WearSyncProtocol.KEY_SCHEDULE_JSON).orEmpty()
          if (rawJson.isNotBlank()) {
            WearPrayerStore.saveScheduleJson(applicationContext, rawJson)
            shouldUpdateComplication = true
            shouldUpdateTile = true
          }
        }
        WearSyncProtocol.PATH_NEXT_PRAYER -> {
          WearPrayerStore.saveNextPrayer(
            context = applicationContext,
            prayerName = map.getString(WearSyncProtocol.KEY_PRAYER_NAME).orEmpty(),
            prayerKey = map.getString(WearSyncProtocol.KEY_PRAYER_KEY).orEmpty(),
            formattedTime = map.getString(WearSyncProtocol.KEY_FORMATTED_TIME).orEmpty(),
            targetEpochMillis = map.getLong(WearSyncProtocol.KEY_TARGET_EPOCH_MILLIS, 0L),
            cityName = map.getString(WearSyncProtocol.KEY_CITY_NAME).orEmpty(),
            hijriDate = map.getString(WearSyncProtocol.KEY_HIJRI_DATE).orEmpty(),
            qiblaBearingDegrees = if (map.containsKey(WearSyncProtocol.KEY_QIBLA_BEARING)) {
              map.getDouble(WearSyncProtocol.KEY_QIBLA_BEARING)
            } else {
              null
            },
            updatedAtMillis = map.getLong(WearSyncProtocol.KEY_UPDATED_AT, System.currentTimeMillis()),
          )
          shouldUpdateComplication = true
          shouldUpdateTile = true
        }
        WearSyncProtocol.PATH_AZAN_ALERT -> {
          val isActive = map.getBoolean(WearSyncProtocol.KEY_AZAN_ACTIVE, false)
          val updatedAt = map.getLong(WearSyncProtocol.KEY_UPDATED_AT, 0L)
          val effectiveUpdatedAt = if (updatedAt > 0L) updatedAt else System.currentTimeMillis()
          val isStaleActive = isActive &&
            updatedAt > 0L &&
            (System.currentTimeMillis() - updatedAt) > WearPrayerStore.AZAN_ALERT_STALE_MILLIS
          if (!isStaleActive) {
            WearPrayerStore.saveAzanAlertState(
              context = applicationContext,
              prayerName = map.getString(WearSyncProtocol.KEY_PRAYER_NAME).orEmpty(),
              formattedTime = map.getString(WearSyncProtocol.KEY_FORMATTED_TIME).orEmpty(),
              isActive = isActive,
              updatedAtMillis = effectiveUpdatedAt,
            )
            shouldUpdateTile = true
          }
        }
      }
    }

    if (shouldUpdateComplication) {
      NextPrayerComplicationService.requestUpdate(applicationContext)
    }
    if (shouldUpdateTile) {
      NextPrayerTileService.requestUpdate(applicationContext)
    }
  }

  override fun onMessageReceived(messageEvent: MessageEvent) {
    super.onMessageReceived(messageEvent)
    val payload = messageEvent.data.toString(Charsets.UTF_8)
    when (messageEvent.path) {
      WearSyncProtocol.PATH_NEXT_PRAYER -> {
        if (payload.trimStart().startsWith("{")) {
          WearPrayerStore.saveScheduleJson(applicationContext, payload)
          NextPrayerComplicationService.requestUpdate(applicationContext)
          NextPrayerTileService.requestUpdate(applicationContext)
        } else {
          val parts = payload.split("|")
          if (parts.size >= 4) {
            val payloadUpdatedAt = parts.getOrNull(4)?.toLongOrNull()?.takeIf { it > 0L } ?: 0L
            WearPrayerStore.saveNextPrayer(
              context = applicationContext,
              prayerKey = parts[0],
              prayerName = parts[1],
              formattedTime = parts[2],
              targetEpochMillis = parts[3].toLongOrNull() ?: 0L,
              cityName = "",
              hijriDate = "",
              qiblaBearingDegrees = null,
              updatedAtMillis = payloadUpdatedAt,
            )
            NextPrayerComplicationService.requestUpdate(applicationContext)
            NextPrayerTileService.requestUpdate(applicationContext)
          }
        }
      }
      WearSyncProtocol.PATH_DAILY_SCHEDULE -> {
        if (payload.trimStart().startsWith("{")) {
          WearPrayerStore.saveScheduleJson(applicationContext, payload)
          NextPrayerComplicationService.requestUpdate(applicationContext)
          NextPrayerTileService.requestUpdate(applicationContext)
        }
      }
      WearSyncProtocol.PATH_AZAN_ALERT -> {
        val parts = payload.split("|")
        if (parts.size >= 3) {
          WearPrayerStore.saveAzanAlertState(
            context = applicationContext,
            prayerName = parts[0],
            formattedTime = parts[1],
            isActive = parts[2].toBooleanStrictOrNull() ?: false,
          )
          NextPrayerTileService.requestUpdate(applicationContext)
        }
      }
    }
  }

  override fun onCapabilityChanged(capabilityInfo: CapabilityInfo) {
    super.onCapabilityChanged(capabilityInfo)
    if (capabilityInfo.name == WearSyncProtocol.CAPABILITY_PHONE_APP && capabilityInfo.nodes.isNotEmpty()) {
      val appCtx = applicationContext
      serviceScope.launch {
        runCatching {
          withTimeoutOrNull(SYNC_TIMEOUT_MILLIS) {
            WearPrayerStore.requestSyncFromPhone(appCtx)
            NextPrayerComplicationService.requestUpdate(appCtx)
            NextPrayerTileService.requestUpdate(appCtx)
          }
        }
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
