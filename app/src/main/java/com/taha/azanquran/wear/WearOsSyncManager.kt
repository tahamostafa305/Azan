package com.taha.azanquran.wear

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.prayer.PrayerTimeDisplayFormatter
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.stringsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

/**
 * Result of attempting to synchronize prayer times with paired Wear OS smartwatches.
 */
sealed class WearOsSyncStatus {
  data class SyncedToWatch(
    val connectedCount: Int,
    val deviceNames: List<String>,
  ) : WearOsSyncStatus()

  /**
   * Wearable Data Layer buffered the update locally, but no Wear OS watch is actively connected.
   * Wear OS will deliver the DataItem automatically once a paired watch reconnects.
   */
  data object QueuedNoWatchConnected : WearOsSyncStatus()

  /**
   * Google Play Services or the Wearable Data Layer API is not available on this device.
   */
  data object WearableApiUnavailable : WearOsSyncStatus()

  data class Failed(val reason: String) : WearOsSyncStatus()
}

/**
 * Synchronizes upcoming prayer data, full daily schedules, Qibla bearing, and Azan playback status
 * with paired Wear OS smartwatches via the Google Play Services Wearable Data Layer API.
 *
 * Uses [GoogleApiAvailability] guards before touching the Wearable API and checks active connected
 * nodes so the UI never reports a false-positive watch sync when no smartwatch is connected.
 */
object WearOsSyncManager {

  const val PATH_NEXT_PRAYER = "/taha/next_prayer"
  const val PATH_DAILY_SCHEDULE = "/taha/daily_schedule"
  const val PATH_AZAN_ALERT = "/taha/azan_alert"
  const val PATH_SILENCE_AZAN = "/taha/silence_azan"
  const val PATH_REQUEST_SYNC = "/taha/request_sync"
  const val PATH_MARK_PRAYER_DONE = "/taha/mark_prayer_done"
  const val PATH_TASBEEH_SYNC = "/taha/tasbeeh_sync"
  const val CAPABILITY_WATCH_APP = "taha_wear_app"
  const val CAPABILITY_PHONE_APP = "taha_phone_app"

  const val KEY_PRAYER_NAME = "prayer_name"
  const val KEY_PRAYER_KEY = "prayer_key"
  const val KEY_FORMATTED_TIME = "formatted_time"
  const val KEY_TARGET_EPOCH_MILLIS = "target_epoch_millis"
  const val KEY_REMAINING_LABEL = "remaining_label"
  const val KEY_CITY_NAME = "city_name"
  const val KEY_HIJRI_DATE = "hijri_date"
  const val KEY_QIBLA_BEARING = "qibla_bearing_deg"
  const val KEY_SCHEDULE_JSON = "schedule_json"
  const val KEY_UPDATED_AT = "updated_at_millis"
  const val KEY_AZAN_ACTIVE = "azan_active"

  private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private const val MAX_TASBEEH_DELTA = 10_000
  private const val DATE_KEY_MONTH_START = 5
  private const val DATE_KEY_MONTH_END = 7
  private const val DATE_KEY_DAY_START = 8
  private const val DATE_KEY_DAY_END = 10
  private const val MAX_MONTH = 12
  private const val MAX_DAY = 31
  private val DATE_KEY_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

  private fun hasPlayServices(context: Context): Boolean = runCatching {
    GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context.applicationContext) ==
      ConnectionResult.SUCCESS
  }.getOrDefault(false)

  /**
   * Verifies whether Google Play Services is available and at least one Wearable API client
   * (`NodeClient`, `CapabilityClient`, or `DataClient`) responds on this device.
   */
  suspend fun isWearableApiAvailable(context: Context): Boolean = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    if (!hasPlayServices(appCtx)) return@withContext false

    val availability = GoogleApiAvailability.getInstance()
    val dataClientAvailable = try {
      availability.checkApiAvailability(Wearable.getDataClient(appCtx)).await()
      true
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      false
    }
    if (dataClientAvailable) return@withContext true

    val nodeClientAvailable = try {
      Wearable.getNodeClient(appCtx).connectedNodes.await()
      true
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      false
    }
    if (nodeClientAvailable) return@withContext true

    try {
      Wearable.getCapabilityClient(appCtx)
        .getCapability(CAPABILITY_WATCH_APP, com.google.android.gms.wearable.CapabilityClient.FILTER_REACHABLE)
        .await()
      true
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      false
    }
  }

  private suspend fun discoverReachableWatchNodes(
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
        .getCapability(CAPABILITY_WATCH_APP, com.google.android.gms.wearable.CapabilityClient.FILTER_REACHABLE)
        .await()
      for (node in capInfo.nodes) {
        nodesById[node.id] = node
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      // Ignore capability lookup error if NodeClient already succeeded
    }

    val nodes = nodesById.values.toList()
    if (nodes.isNotEmpty()) {
      SmartwatchBridgeManager.recordWearOsNodeSeen(appCtx)
    }
    return nodes
  }

  /**
   * Returns the display names of currently connected Wear OS nodes, or an empty list if none.
   */
  suspend fun getConnectedWatchNames(context: Context): List<String> = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    if (!hasPlayServices(appCtx)) return@withContext emptyList()
    discoverReachableWatchNodes(appCtx).map { it.displayName }
  }

  /**
   * Asynchronously calculates and pushes today's full schedule + next prayer from [UserAppSettings].
   * Independent of notification permissions or the optional ongoing countdown bar.
   */
  fun syncScheduleFromSettingsAsync(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val appCtx = context.applicationContext
    syncScope.launch {
      syncFullSchedule(appCtx, settings, nowMillis)
    }
  }

  /**
   * Pushes both [PATH_NEXT_PRAYER] and [PATH_DAILY_SCHEDULE] (all daily prayers + Qibla bearing)
   * to the Wearable Data Layer, and sends an immediate message to any actively connected watch nodes.
   */
  suspend fun syncFullSchedule(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ): WearOsSyncStatus = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    if (!isWearableApiAvailable(appCtx)) {
      return@withContext WearOsSyncStatus.WearableApiUnavailable
    }

    try {
      val (todaySchedule, nextEntry) = PrayerTimesCalculator.findNextFardPrayer(settings, nowMillis)
      val strings = stringsFor(settings.language)
      val isArabic = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
      val nextPrayerLabel = strings.prayerLabel(nextEntry.prayer)
      val remainingLabel = formatRemainingDuration(
        targetEpochMillis = nextEntry.epochMillis,
        nowMillis = nowMillis,
        isArabic = isArabic,
      )
      val formattedNextTime = PrayerTimeDisplayFormatter.format(nextEntry.formattedTime, settings.language)
      val scheduleJson = buildDailySchedulePayloadJson(
        schedule = todaySchedule,
        nextEntry = nextEntry,
        strings = strings,
        updatedAtMillis = nowMillis,
        language = settings.language,
      )

      val safeQibla = if (todaySchedule.qiblaBearingDegrees.isFinite()) {
        todaySchedule.qiblaBearingDegrees
      } else {
        0.0
      }

      val dataClient = Wearable.getDataClient(appCtx)

      val nextRequest = PutDataMapRequest.create(PATH_NEXT_PRAYER).apply {
        dataMap.putString(KEY_PRAYER_NAME, nextPrayerLabel)
        dataMap.putString(KEY_PRAYER_KEY, nextEntry.prayer.key)
        dataMap.putString(KEY_FORMATTED_TIME, formattedNextTime)
        dataMap.putLong(KEY_TARGET_EPOCH_MILLIS, nextEntry.epochMillis)
        dataMap.putString(KEY_REMAINING_LABEL, remainingLabel)
        dataMap.putString(KEY_CITY_NAME, todaySchedule.cityName)
        dataMap.putString(KEY_HIJRI_DATE, todaySchedule.hijriDate)
        dataMap.putDouble(KEY_QIBLA_BEARING, safeQibla)
        dataMap.putLong(KEY_UPDATED_AT, nowMillis)
      }.asPutDataRequest().setUrgent()

      val scheduleRequest = PutDataMapRequest.create(PATH_DAILY_SCHEDULE).apply {
        dataMap.putString(KEY_CITY_NAME, todaySchedule.cityName)
        dataMap.putString(KEY_HIJRI_DATE, todaySchedule.hijriDate)
        dataMap.putDouble(KEY_QIBLA_BEARING, safeQibla)
        dataMap.putString(KEY_SCHEDULE_JSON, scheduleJson)
        dataMap.putLong(KEY_UPDATED_AT, nowMillis)
      }.asPutDataRequest().setUrgent()

      val dataWriteSucceeded = runCatching {
        dataClient.putDataItem(nextRequest).await()
        dataClient.putDataItem(scheduleRequest).await()
        true
      }.getOrDefault(false)

      val nodes = discoverReachableWatchNodes(appCtx)
      if (nodes.isEmpty()) {
        return@withContext if (dataWriteSucceeded) {
          WearOsSyncStatus.QueuedNoWatchConnected
        } else {
          WearOsSyncStatus.WearableApiUnavailable
        }
      }

      val messageClient = Wearable.getMessageClient(appCtx)
      val payloadBytes = scheduleJson.toByteArray(Charsets.UTF_8)
      var deliveredAnyMessage = false
      for (node in nodes) {
        val sentDaily = runCatching {
          messageClient.sendMessage(node.id, PATH_DAILY_SCHEDULE, payloadBytes).await()
          true
        }.getOrDefault(false)
        if (sentDaily) {
          deliveredAnyMessage = true
        }
      }

      if (deliveredAnyMessage || dataWriteSucceeded) {
        WearOsSyncStatus.SyncedToWatch(
          connectedCount = nodes.size,
          deviceNames = nodes.map { it.displayName },
        )
      } else {
        WearOsSyncStatus.Failed("Wearable channel did not acknowledge sync")
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (err: Throwable) {
      WearOsSyncStatus.Failed(err.message ?: "Wear OS sync failed")
    }
  }

  /**
   * Sends the next prayer details and countdown info to paired Wear OS devices asynchronously.
   */
  fun syncNextPrayerAsync(
    context: Context,
    prayerName: String,
    prayerKey: String,
    formattedTime: String,
    targetEpochMillis: Long,
    remainingLabel: String,
    cityName: String,
    hijriDate: String,
  ) {
    val appCtx = context.applicationContext
    syncScope.launch {
      syncNextPrayerDetailed(
        context = appCtx,
        prayerName = prayerName,
        prayerKey = prayerKey,
        formattedTime = formattedTime,
        targetEpochMillis = targetEpochMillis,
        remainingLabel = remainingLabel,
        cityName = cityName,
        hijriDate = hijriDate,
      )
    }
  }

  /**
   * Pushes the next prayer DataItem to the Wear OS DataClient and reports exact connection status.
   */
  suspend fun syncNextPrayerDetailed(
    context: Context,
    prayerName: String,
    prayerKey: String,
    formattedTime: String,
    targetEpochMillis: Long,
    remainingLabel: String,
    cityName: String,
    hijriDate: String,
  ): WearOsSyncStatus = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    if (!isWearableApiAvailable(appCtx)) {
      return@withContext WearOsSyncStatus.WearableApiUnavailable
    }
    try {
      val now = System.currentTimeMillis()
      val dataClient = Wearable.getDataClient(appCtx)
      val request = PutDataMapRequest.create(PATH_NEXT_PRAYER).apply {
        dataMap.putString(KEY_PRAYER_NAME, prayerName)
        dataMap.putString(KEY_PRAYER_KEY, prayerKey)
        dataMap.putString(KEY_FORMATTED_TIME, formattedTime)
        dataMap.putLong(KEY_TARGET_EPOCH_MILLIS, targetEpochMillis)
        dataMap.putString(KEY_REMAINING_LABEL, remainingLabel)
        dataMap.putString(KEY_CITY_NAME, cityName)
        dataMap.putString(KEY_HIJRI_DATE, hijriDate)
        dataMap.putLong(KEY_UPDATED_AT, now)
      }.asPutDataRequest().setUrgent()

      val dataWriteOk = runCatching {
        dataClient.putDataItem(request).await()
        true
      }.getOrDefault(false)

      val nodes = discoverReachableWatchNodes(appCtx)
      if (nodes.isEmpty()) {
        return@withContext if (dataWriteOk) {
          WearOsSyncStatus.QueuedNoWatchConnected
        } else {
          WearOsSyncStatus.WearableApiUnavailable
        }
      }

      val messageClient = Wearable.getMessageClient(appCtx)
      val payload = "$prayerKey|$prayerName|$formattedTime|$targetEpochMillis".toByteArray(Charsets.UTF_8)
      var deliveredAny = false
      for (node in nodes) {
        val ok = runCatching {
          messageClient.sendMessage(node.id, PATH_NEXT_PRAYER, payload).await()
          true
        }.getOrDefault(false)
        if (ok) deliveredAny = true
      }

      if (deliveredAny || dataWriteOk) {
        WearOsSyncStatus.SyncedToWatch(
          connectedCount = nodes.size,
          deviceNames = nodes.map { it.displayName },
        )
      } else {
        WearOsSyncStatus.Failed("Wearable message delivery failed")
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (err: Throwable) {
      WearOsSyncStatus.Failed(err.message ?: "Wear OS sync failed")
    }
  }

  /**
   * Pushes the next prayer DataItem to the Wear OS DataClient.
   * Returns true only if at least one Wear OS watch is actively connected and synced.
   */
  suspend fun syncNextPrayer(
    context: Context,
    prayerName: String,
    prayerKey: String,
    formattedTime: String,
    targetEpochMillis: Long,
    remainingLabel: String,
    cityName: String,
    hijriDate: String,
  ): Boolean = syncNextPrayerDetailed(
    context = context,
    prayerName = prayerName,
    prayerKey = prayerKey,
    formattedTime = formattedTime,
    targetEpochMillis = targetEpochMillis,
    remainingLabel = remainingLabel,
    cityName = cityName,
    hijriDate = hijriDate,
  ) is WearOsSyncStatus.SyncedToWatch

  /**
   * Notifies paired Wear OS devices whether an Azan alert is actively ringing on the phone.
   */
  fun syncAzanPlaybackStateAsync(
    context: Context,
    prayerName: String,
    formattedTime: String,
    isActive: Boolean,
  ) {
    val appCtx = context.applicationContext
    syncScope.launch {
      if (!isWearableApiAvailable(appCtx)) return@launch
      try {
        val updatedAtMillis = System.currentTimeMillis()
        val dataClient = Wearable.getDataClient(appCtx)
        val request = PutDataMapRequest.create(PATH_AZAN_ALERT).apply {
          dataMap.putString(KEY_PRAYER_NAME, prayerName)
          dataMap.putString(KEY_FORMATTED_TIME, formattedTime)
          dataMap.putBoolean(KEY_AZAN_ACTIVE, isActive)
          dataMap.putLong(KEY_UPDATED_AT, updatedAtMillis)
        }.asPutDataRequest().setUrgent()
        runCatching { dataClient.putDataItem(request).await() }

        val nodes = discoverReachableWatchNodes(appCtx)
        val messageClient = Wearable.getMessageClient(appCtx)
        val payload = "$prayerName|$formattedTime|$isActive|$updatedAtMillis".toByteArray(Charsets.UTF_8)
        for (node in nodes) {
          runCatching {
            messageClient.sendMessage(node.id, PATH_AZAN_ALERT, payload).await()
          }
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        // Ignore gracefully when no Wear OS watch is paired
      }
    }
  }

  /**
   * Builds a compact UTF-8 JSON snapshot (< 2 KB) of today's prayer schedule, next prayer, and
   * Qibla bearing so Wear OS tiles/complications remain accurate even while temporarily offline.
   */
  internal fun buildDailySchedulePayloadJson(
    schedule: DailyPrayerSchedule,
    nextEntry: PrayerTimeEntry,
    strings: AppStrings,
    updatedAtMillis: Long = System.currentTimeMillis(),
    language: AppLanguage = AppLanguage.EN,
  ): String {
    val safeQibla = if (schedule.qiblaBearingDegrees.isFinite()) {
      kotlin.math.round(schedule.qiblaBearingDegrees * 10.0) / 10.0
    } else {
      0.0
    }
    val prayersArray = JSONArray().apply {
      for (entry in schedule.entries) {
        put(
          JSONObject().apply {
            put("key", entry.prayer.key)
            put("label", strings.prayerLabel(entry.prayer))
            put("time", PrayerTimeDisplayFormatter.format(entry.formattedTime, language))
            put("epochMillis", entry.epochMillis)
            put("fard", entry.prayer.isFard)
          },
        )
      }
    }
    val nextObj = JSONObject().apply {
      put("key", nextEntry.prayer.key)
      put("label", strings.prayerLabel(nextEntry.prayer))
      put("time", PrayerTimeDisplayFormatter.format(nextEntry.formattedTime, language))
      put("epochMillis", nextEntry.epochMillis)
    }
    return JSONObject().apply {
      put("dateKey", schedule.dateKey)
      put("city", schedule.cityName)
      put("hijri", schedule.hijriDate)
      put("qiblaDeg", safeQibla)
      put("updatedAt", updatedAtMillis)
      put("next", nextObj)
      put("prayers", prayersArray)
    }.toString()
  }

  /**
   * Formats the remaining duration until [targetEpochMillis] into a compact Wear-friendly string.
   */
  fun formatRemainingDuration(
    targetEpochMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    isArabic: Boolean = true,
  ): String {
    val diffMinutes = ((targetEpochMillis - nowMillis).coerceAtLeast(0L) + 59_999L) / 60_000L
    val hours = diffMinutes / 60L
    val mins = diffMinutes % 60L
    return if (isArabic) {
      when {
        hours > 0L && mins > 0L -> "متبقي $hours س $mins د"
        hours > 0L -> "متبقي $hours س"
        else -> "متبقي $mins د"
      }
    } else {
      when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m left"
        hours > 0L -> "${hours}h left"
        else -> "${mins}m left"
      }
    }
  }

  /**
   * Parses a watch-originated `/taha/mark_prayer_done` payload (`"<prayerKey>|<yyyy-MM-dd>"`)
   * into `(canonicalPrayerKey, dateKey)`, or returns `null` when malformed or invalid.
   */
  fun parseMarkPrayerDonePayload(raw: ByteArray): Pair<String, String>? {
    if (raw.isEmpty()) return null
    val text = raw.toString(Charsets.UTF_8).trim()
    val parts = text.split("|")
    if (parts.size != 2) return null

    val rawPrayerKey = parts[0].trim()
    val dateKey = parts[1].trim()
    if (rawPrayerKey.isEmpty() || !isValidDateKey(dateKey)) return null

    val matchedPrayer = PrayerName.entries.firstOrNull {
      it.isFard && it.key.equals(rawPrayerKey, ignoreCase = true)
    } ?: return null

    return matchedPrayer.key to dateKey
  }

  private fun isValidDateKey(dateKey: String): Boolean {
    if (!DATE_KEY_REGEX.matches(dateKey)) return false
    val month = dateKey.substring(DATE_KEY_MONTH_START, DATE_KEY_MONTH_END).toIntOrNull() ?: return false
    val day = dateKey.substring(DATE_KEY_DAY_START, DATE_KEY_DAY_END).toIntOrNull() ?: return false
    return month in 1..MAX_MONTH && day in 1..MAX_DAY
  }

  /**
   * Parses a watch-originated `/taha/tasbeeh_sync` payload into a positive count delta in `1..10_000`,
   * or returns `null` when malformed or out of bounds.
   */
  fun parseTasbeehSyncPayload(raw: ByteArray): Int? {
    if (raw.isEmpty()) return null
    val delta = raw.toString(Charsets.UTF_8).trim().toIntOrNull() ?: return null
    return delta.takeIf { it in 1..MAX_TASBEEH_DELTA }
  }

  /**
   * Returns a context-bound [WearOsSyncClient] supporting `WearOsSyncManager(context).syncPrayerData(...)`.
   */
  operator fun invoke(context: Context): WearOsSyncClient = WearOsSyncClient(context.applicationContext)
}

/**
 * Context-bound client for Wear OS prayer synchronization.
 */
class WearOsSyncClient(private val context: Context) {
  suspend fun syncPrayerData(
    currentPrayerName: String,
    timeRemaining: String,
    prayerKey: String = currentPrayerName,
    formattedTime: String = "",
    targetEpochMillis: Long = System.currentTimeMillis(),
    cityName: String = "",
    hijriDate: String = "",
  ): Boolean = WearOsSyncManager.syncNextPrayer(
    context = context,
    prayerName = currentPrayerName,
    prayerKey = prayerKey,
    formattedTime = formattedTime,
    targetEpochMillis = targetEpochMillis,
    remainingLabel = timeRemaining,
    cityName = cityName,
    hijriDate = hijriDate,
  )

  suspend fun syncFullSchedule(
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ): WearOsSyncStatus = WearOsSyncManager.syncFullSchedule(
    context = context,
    settings = settings,
    nowMillis = nowMillis,
  )
}
