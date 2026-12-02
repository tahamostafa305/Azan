package com.taha.azanquran.wear.data

import android.content.Context
import androidx.core.content.edit
import androidx.core.net.toUri
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.taha.azanquran.wear.tile.NextPrayerTileService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Local Wear OS persistence & Wearable Data Layer bridge repository.
 * Keeps cached schedules, Qibla bearing, Azan state, and Tasbeeh counts immediately available
 * even when the watch is temporarily disconnected from the phone.
 */
object WearPrayerStore {

  private const val PREFS_NAME = "taha_wear_companion_prefs"
  private const val PREF_SCHEDULE_JSON = "schedule_json"
  private const val PREF_NEXT_NAME = "next_name"
  private const val PREF_NEXT_KEY = "next_key"
  private const val PREF_NEXT_TIME = "next_time"
  private const val PREF_NEXT_EPOCH = "next_epoch"
  private const val PREF_CITY = "city_name"
  private const val PREF_HIJRI = "hijri_date"
  private const val PREF_QIBLA_DEG = "qibla_deg"
  private const val PREF_UPDATED_AT = "updated_at"
  private const val PREF_AZAN_ACTIVE = "azan_active"
  private const val PREF_AZAN_PRAYER = "azan_prayer"
  private const val PREF_AZAN_TIME = "azan_time"
  private const val PREF_AZAN_UPDATED_AT = "azan_updated_at"
  private const val PREF_TASBEEH_COUNT = "tasbeeh_count"
  private const val PREF_TASBEEH_TOTAL = "tasbeeh_total"
  private const val PREF_TASBEEH_INDEX = "tasbeeh_index"

  internal const val AZAN_ALERT_STALE_MILLIS = WearPrayerSnapshot.AZAN_ALERT_STALE_MILLIS

  private val storeLock = Any()
  private val _snapshot = MutableStateFlow(WearPrayerSnapshot())
  val snapshot: StateFlow<WearPrayerSnapshot> = _snapshot.asStateFlow()

  @Volatile
  private var loaded = false

  internal fun isAzanAlertStale(
    isActive: Boolean,
    azanUpdatedAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!isActive) return false
    if (azanUpdatedAtMillis <= 0L) return true
    return (nowMillis - azanUpdatedAtMillis) > AZAN_ALERT_STALE_MILLIS
  }

  fun ensureLoaded(context: Context): WearPrayerSnapshot = synchronized(storeLock) {
    val appCtx = context.applicationContext
    if (!loaded) {
      val restored = readFromPrefsLocked(appCtx)
      _snapshot.value = restored
      loaded = true
    } else {
      expireStaleAzanLocked(appCtx)
    }
    _snapshot.value
  }

  fun readFromPrefs(context: Context): WearPrayerSnapshot = synchronized(storeLock) {
    readFromPrefsLocked(context.applicationContext)
  }

  private fun expireStaleAzanLocked(
    appContext: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val current = _snapshot.value
    if (current.azanActive && !current.isAzanAlertActive(nowMillis)) {
      val cleared = current.expireStaleAzan(nowMillis)
      val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      prefs.edit {
        putBoolean(PREF_AZAN_ACTIVE, false)
        putString(PREF_AZAN_PRAYER, "")
        putString(PREF_AZAN_TIME, "")
        putLong(PREF_AZAN_UPDATED_AT, 0L)
      }
      _snapshot.value = cleared
    }
  }

  private fun readFromPrefsLocked(
    appContext: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ): WearPrayerSnapshot {
    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val rawAzanActive = prefs.getBoolean(PREF_AZAN_ACTIVE, false)
    val rawAzanUpdatedAt = prefs.getLong(PREF_AZAN_UPDATED_AT, 0L)
    val azanStillActive = rawAzanActive && !isAzanAlertStale(rawAzanActive, rawAzanUpdatedAt, nowMillis)
    if (rawAzanActive && !azanStillActive) {
      prefs.edit {
        putBoolean(PREF_AZAN_ACTIVE, false)
        putString(PREF_AZAN_PRAYER, "")
        putString(PREF_AZAN_TIME, "")
        putLong(PREF_AZAN_UPDATED_AT, 0L)
      }
    }
    val base = WearPrayerSnapshot(
      nextPrayerName = prefs.getString(PREF_NEXT_NAME, "").orEmpty(),
      nextPrayerKey = prefs.getString(PREF_NEXT_KEY, "").orEmpty(),
      nextPrayerTime = prefs.getString(PREF_NEXT_TIME, "").orEmpty(),
      nextPrayerEpochMillis = prefs.getLong(PREF_NEXT_EPOCH, 0L),
      cityName = prefs.getString(PREF_CITY, "").orEmpty(),
      hijriDate = prefs.getString(PREF_HIJRI, "").orEmpty(),
      qiblaBearingDegrees = prefs.getFloat(PREF_QIBLA_DEG, 136f).toDouble(),
      azanActive = azanStillActive,
      azanPrayerName = if (azanStillActive) prefs.getString(PREF_AZAN_PRAYER, "").orEmpty() else "",
      azanFormattedTime = if (azanStillActive) prefs.getString(PREF_AZAN_TIME, "").orEmpty() else "",
      updatedAtMillis = prefs.getLong(PREF_UPDATED_AT, 0L),
      azanUpdatedAtMillis = if (azanStillActive) rawAzanUpdatedAt else 0L,
    )
    val rawJson = prefs.getString(PREF_SCHEDULE_JSON, "").orEmpty()
    val parsed = WearScheduleParser.parseScheduleJson(rawJson, base) ?: return base
    return if (base.updatedAtMillis > 0L && parsed.updatedAtMillis > 0L && parsed.updatedAtMillis < base.updatedAtMillis) {
      base.copy(dailyPrayers = parsed.dailyPrayers)
    } else {
      parsed
    }
  }

  fun saveScheduleJson(context: Context, rawJson: String) = synchronized(storeLock) {
    val appCtx = context.applicationContext
    val current = ensureLoaded(appCtx)
    val parsed = WearScheduleParser.parseScheduleJson(rawJson, current) ?: return@synchronized
    val merged = if (
      current.updatedAtMillis > 0L &&
      parsed.updatedAtMillis > 0L &&
      parsed.updatedAtMillis < current.updatedAtMillis
    ) {
      current.copy(dailyPrayers = parsed.dailyPrayers)
    } else {
      parsed
    }
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit {
      putString(PREF_SCHEDULE_JSON, rawJson)
      putString(PREF_NEXT_NAME, merged.nextPrayerName)
      putString(PREF_NEXT_KEY, merged.nextPrayerKey)
      putString(PREF_NEXT_TIME, merged.nextPrayerTime)
      putLong(PREF_NEXT_EPOCH, merged.nextPrayerEpochMillis)
      putString(PREF_CITY, merged.cityName)
      putString(PREF_HIJRI, merged.hijriDate)
      putFloat(PREF_QIBLA_DEG, merged.qiblaBearingDegrees.toFloat())
      putLong(PREF_UPDATED_AT, merged.updatedAtMillis)
    }
    _snapshot.value = merged
  }

  fun saveNextPrayer(
    context: Context,
    prayerName: String,
    prayerKey: String,
    formattedTime: String,
    targetEpochMillis: Long,
    cityName: String,
    hijriDate: String,
    qiblaBearingDegrees: Double?,
    updatedAtMillis: Long,
  ) = synchronized(storeLock) {
    val appCtx = context.applicationContext
    val current = ensureLoaded(appCtx)
    if (current.updatedAtMillis > 0L && updatedAtMillis > 0L && updatedAtMillis < current.updatedAtMillis) {
      return@synchronized
    }
    val qibla = qiblaBearingDegrees?.takeIf { it.isFinite() } ?: current.qiblaBearingDegrees
    val effectiveUpdatedAt = maxOf(current.updatedAtMillis, updatedAtMillis)
    val updated = current.copy(
      nextPrayerName = prayerName.ifBlank { current.nextPrayerName },
      nextPrayerKey = prayerKey.ifBlank { current.nextPrayerKey },
      nextPrayerTime = formattedTime.ifBlank { current.nextPrayerTime },
      nextPrayerEpochMillis = if (targetEpochMillis > 0L) targetEpochMillis else current.nextPrayerEpochMillis,
      cityName = cityName.ifBlank { current.cityName },
      hijriDate = hijriDate.ifBlank { current.hijriDate },
      qiblaBearingDegrees = qibla,
      updatedAtMillis = effectiveUpdatedAt,
    )
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit {
      putString(PREF_NEXT_NAME, updated.nextPrayerName)
      putString(PREF_NEXT_KEY, updated.nextPrayerKey)
      putString(PREF_NEXT_TIME, updated.nextPrayerTime)
      putLong(PREF_NEXT_EPOCH, updated.nextPrayerEpochMillis)
      putString(PREF_CITY, updated.cityName)
      putString(PREF_HIJRI, updated.hijriDate)
      putFloat(PREF_QIBLA_DEG, updated.qiblaBearingDegrees.toFloat())
      putLong(PREF_UPDATED_AT, updated.updatedAtMillis)
    }
    _snapshot.value = updated
  }

  fun saveAzanAlertState(
    context: Context,
    prayerName: String,
    formattedTime: String,
    isActive: Boolean,
    updatedAtMillis: Long = System.currentTimeMillis(),
  ) = synchronized(storeLock) {
    val appCtx = context.applicationContext
    val current = ensureLoaded(appCtx)
    val nowMillis = System.currentTimeMillis()
    val effectiveTimestamp = if (isActive) {
      if (updatedAtMillis > 0L) updatedAtMillis else nowMillis
    } else {
      0L
    }
    val effectiveActive = isActive && !isAzanAlertStale(isActive, effectiveTimestamp, nowMillis)
    val updated = current.copy(
      azanActive = effectiveActive,
      azanPrayerName = if (effectiveActive) prayerName else "",
      azanFormattedTime = if (effectiveActive) formattedTime else "",
      azanUpdatedAtMillis = if (effectiveActive) effectiveTimestamp else 0L,
    )
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit {
      putBoolean(PREF_AZAN_ACTIVE, updated.azanActive)
      putString(PREF_AZAN_PRAYER, updated.azanPrayerName)
      putString(PREF_AZAN_TIME, updated.azanFormattedTime)
      putLong(PREF_AZAN_UPDATED_AT, updated.azanUpdatedAtMillis)
    }
    _snapshot.value = updated
  }

  fun readTasbeehState(context: Context): Triple<Int, Int, Int> = synchronized(storeLock) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    Triple(
      prefs.getInt(PREF_TASBEEH_COUNT, 0),
      prefs.getInt(PREF_TASBEEH_TOTAL, 0),
      prefs.getInt(PREF_TASBEEH_INDEX, 0),
    )
  }

  fun saveTasbeehState(context: Context, count: Int, total: Int, phraseIndex: Int) = synchronized(storeLock) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit {
      putInt(PREF_TASBEEH_COUNT, count)
      putInt(PREF_TASBEEH_TOTAL, total)
      putInt(PREF_TASBEEH_INDEX, phraseIndex)
    }
  }

  private suspend fun isWearableApiAvailable(context: Context): Boolean {
    val appCtx = context.applicationContext
    val hasGms = runCatching {
      GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appCtx) == ConnectionResult.SUCCESS
    }.getOrDefault(false)
    if (!hasGms) return false

    val dataClientOk = try {
      GoogleApiAvailability.getInstance().checkApiAvailability(Wearable.getDataClient(appCtx)).await()
      true
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      false
    }
    if (dataClientOk) return true

    return try {
      Wearable.getNodeClient(appCtx).connectedNodes.await()
      true
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      false
    }
  }

  private suspend fun discoverPhoneNodes(
    context: Context,
  ): List<com.google.android.gms.wearable.Node> {
    val appCtx = context.applicationContext
    val nodesById = LinkedHashMap<String, com.google.android.gms.wearable.Node>()
    try {
      for (node in Wearable.getNodeClient(appCtx).connectedNodes.await()) {
        nodesById[node.id] = node
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      // Fall through to CapabilityClient lookup
    }

    try {
      val capInfo = Wearable.getCapabilityClient(appCtx)
        .getCapability(
          WearSyncProtocol.CAPABILITY_PHONE_APP,
          com.google.android.gms.wearable.CapabilityClient.FILTER_REACHABLE,
        )
        .await()
      for (node in capInfo.nodes) {
        nodesById[node.id] = node
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      // Ignore capability lookup errors if connectedNodes succeeded
    }
    return nodesById.values.toList()
  }

  /**
   * Pulls any buffered DataItems from the Wearable Data Layer (written while watch was offline).
   */
  suspend fun pullBufferedDataItems(context: Context): Boolean = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    if (!isWearableApiAvailable(appCtx)) return@withContext false
    try {
      val dataClient = Wearable.getDataClient(appCtx)
      val buffer = dataClient.getDataItems("wear://*/taha/".toUri(), DataClient.FILTER_PREFIX).await()
      var foundAny = false
      try {
        for (item in buffer) {
          val path = item.uri.path ?: continue
          val map = runCatching { DataMapItem.fromDataItem(item).dataMap }.getOrNull() ?: continue
          when (path) {
            WearSyncProtocol.PATH_DAILY_SCHEDULE -> {
              val rawJson = map.getString(WearSyncProtocol.KEY_SCHEDULE_JSON).orEmpty()
              if (rawJson.isNotBlank()) {
                saveScheduleJson(appCtx, rawJson)
                foundAny = true
              }
            }
            WearSyncProtocol.PATH_NEXT_PRAYER -> {
              saveNextPrayer(
                context = appCtx,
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
              foundAny = true
            }
            WearSyncProtocol.PATH_AZAN_ALERT -> {
              val isActive = map.getBoolean(WearSyncProtocol.KEY_AZAN_ACTIVE, false)
              val updatedAt = map.getLong(WearSyncProtocol.KEY_UPDATED_AT, 0L)
              val effectiveUpdatedAt = if (updatedAt > 0L) updatedAt else System.currentTimeMillis()
              val isStaleActive = isActive &&
                updatedAt > 0L &&
                (System.currentTimeMillis() - updatedAt) > AZAN_ALERT_STALE_MILLIS
              if (!isStaleActive) {
                saveAzanAlertState(
                  context = appCtx,
                  prayerName = map.getString(WearSyncProtocol.KEY_PRAYER_NAME).orEmpty(),
                  formattedTime = map.getString(WearSyncProtocol.KEY_FORMATTED_TIME).orEmpty(),
                  isActive = isActive,
                  updatedAtMillis = effectiveUpdatedAt,
                )
              }
            }
          }
        }
      } finally {
        buffer.release()
      }
      foundAny
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      false
    }
  }

  /**
   * Sends `/taha/request_sync` to the connected Android phone so `:app` replies immediately with fresh data.
   */
  suspend fun requestSyncFromPhone(context: Context): Boolean = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    if (!isWearableApiAvailable(appCtx)) return@withContext false
    try {
      val foundBuffered = pullBufferedDataItems(appCtx)
      val nodes = discoverPhoneNodes(appCtx)
      if (nodes.isEmpty()) return@withContext foundBuffered
      val msgClient = Wearable.getMessageClient(appCtx)
      var sentAny = false
      for (node in nodes) {
        val ok = runCatching {
          msgClient.sendMessage(node.id, WearSyncProtocol.PATH_REQUEST_SYNC, ByteArray(0)).await()
          true
        }.getOrDefault(false)
        if (ok) sentAny = true
      }
      sentAny || foundBuffered
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      false
    }
  }

  /**
   * Sends `/taha/silence_azan` to the paired phone to silence ringing Azan immediately.
   */
  suspend fun sendSilenceAzanToPhone(context: Context): Boolean = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    saveAzanAlertState(appCtx, "", "", isActive = false)
    WearDataSyncListenerService.cancelLocalAzanNotification(appCtx)
    NextPrayerTileService.requestUpdate(appCtx)
    if (!isWearableApiAvailable(appCtx)) return@withContext false
    try {
      val nodes = discoverPhoneNodes(appCtx)
      val msgClient = Wearable.getMessageClient(appCtx)
      var sentAny = false
      for (node in nodes) {
        val ok = runCatching {
          msgClient.sendMessage(node.id, WearSyncProtocol.PATH_SILENCE_AZAN, ByteArray(0)).await()
          true
        }.getOrDefault(false)
        if (ok) sentAny = true
      }
      sentAny
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      false
    }
  }
}
