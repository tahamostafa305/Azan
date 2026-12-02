package com.taha.azanquran.wear.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.wearable.CapabilityInfo
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.taha.azanquran.wear.R
import com.taha.azanquran.wear.WearMainActivity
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
          val prayerName = map.getString(WearSyncProtocol.KEY_PRAYER_NAME).orEmpty()
          val formattedTime = map.getString(WearSyncProtocol.KEY_FORMATTED_TIME).orEmpty()
          if (handleAzanAlertUpdate(prayerName, formattedTime, isActive, updatedAt)) {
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
          val prayerName = parts[0]
          val formattedTime = parts[1]
          val isActive = parts[2].toBooleanStrictOrNull() ?: false
          val updatedAt = parts.getOrNull(3)?.toLongOrNull()?.takeIf { it > 0L } ?: 0L
          if (handleAzanAlertUpdate(prayerName, formattedTime, isActive, updatedAt)) {
            NextPrayerTileService.requestUpdate(applicationContext)
          }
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

  private fun handleAzanAlertUpdate(
    prayerName: String,
    formattedTime: String,
    isActive: Boolean,
    updatedAtMillis: Long,
  ): Boolean {
    val nowMillis = System.currentTimeMillis()
    val effectiveUpdatedAt = if (updatedAtMillis > 0L) updatedAtMillis else nowMillis
    val isStaleActive = isActive &&
      updatedAtMillis > 0L &&
      (nowMillis - updatedAtMillis) > WearPrayerStore.AZAN_ALERT_STALE_MILLIS
    if (isStaleActive) return false

    WearPrayerStore.saveAzanAlertState(
      context = applicationContext,
      prayerName = prayerName,
      formattedTime = formattedTime,
      isActive = isActive,
      updatedAtMillis = effectiveUpdatedAt,
    )

    if (isActive) {
      val shouldNotify = synchronized(azanAlertDedupLock) {
        val sameTimestamp = updatedAtMillis > 0L && updatedAtMillis == lastNotifiedUpdatedAt
        val sameAlertWithinWindow = prayerName == lastNotifiedPrayer &&
          formattedTime == lastNotifiedTime &&
          (nowMillis - lastNotifiedAtMillis) in 0L..AZAN_ALERT_DEDUP_WINDOW_MILLIS
        if (sameTimestamp || sameAlertWithinWindow) {
          false
        } else {
          lastNotifiedPrayer = prayerName
          lastNotifiedTime = formattedTime
          lastNotifiedUpdatedAt = updatedAtMillis
          lastNotifiedAtMillis = nowMillis
          true
        }
      }
      if (shouldNotify) {
        triggerAzanHaptic(applicationContext)
        postLocalAzanNotification(applicationContext, prayerName, formattedTime)
      }
    } else {
      synchronized(azanAlertDedupLock) {
        lastNotifiedPrayer = ""
        lastNotifiedTime = ""
        lastNotifiedUpdatedAt = 0L
        lastNotifiedAtMillis = 0L
      }
      cancelLocalAzanNotification(applicationContext)
    }
    return true
  }

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val SYNC_TIMEOUT_MILLIS = 10_000L
    private const val AZAN_ALERT_DEDUP_WINDOW_MILLIS = 10_000L
    const val CHANNEL_WEAR_AZAN_ALERTS = "wear_azan_alerts"
    const val NOTIFICATION_ID_WEAR_AZAN = 4101

    private val azanAlertDedupLock = Any()
    private var lastNotifiedPrayer: String = ""
    private var lastNotifiedTime: String = ""
    private var lastNotifiedUpdatedAt: Long = 0L
    private var lastNotifiedAtMillis: Long = 0L

    private fun triggerAzanHaptic(context: Context) {
      runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          manager?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vibrator.hasVibrator()) return
        val pattern = longArrayOf(0L, 350L, 180L, 350L, 180L, 500L)
        val amplitudes = intArrayOf(0, 220, 0, 220, 0, 255)
        val effect = if (vibrator.hasAmplitudeControl()) {
          VibrationEffect.createWaveform(pattern, amplitudes, -1)
        } else {
          VibrationEffect.createWaveform(pattern, -1)
        }
        vibrator.vibrate(effect)
      }
    }

    private fun postLocalAzanNotification(
      context: Context,
      prayerName: String,
      formattedTime: String,
    ) {
      val appCtx = context.applicationContext
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
      ) {
        return
      }
      val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      nm.createNotificationChannel(
        NotificationChannel(
          CHANNEL_WEAR_AZAN_ALERTS,
          appCtx.getString(R.string.wear_azan_ringing),
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          enableVibration(true)
        },
      )

      val openIntent = Intent(appCtx, WearMainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
      val openPending = PendingIntent.getActivity(
        appCtx,
        NOTIFICATION_ID_WEAR_AZAN,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val title = prayerName.ifBlank { appCtx.getString(R.string.wear_app_name) }
      val content = if (formattedTime.isNotBlank()) {
        "${appCtx.getString(R.string.wear_azan_ringing)} • $formattedTime"
      } else {
        appCtx.getString(R.string.wear_azan_ringing)
      }

      val notification = NotificationCompat.Builder(appCtx, CHANNEL_WEAR_AZAN_ALERTS)
        .setSmallIcon(R.drawable.ic_complication_mosque)
        .setContentTitle(title)
        .setContentText(content)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setTimeoutAfter(WearPrayerStore.AZAN_ALERT_STALE_MILLIS)
        .setContentIntent(openPending)
        .build()

      runCatching { nm.notify(NOTIFICATION_ID_WEAR_AZAN, notification) }
    }

    fun cancelLocalAzanNotification(context: Context) {
      runCatching {
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
          ?: return
        nm.cancel(NOTIFICATION_ID_WEAR_AZAN)
      }
    }
  }
}
