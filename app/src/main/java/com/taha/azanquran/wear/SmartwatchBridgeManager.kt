package com.taha.azanquran.wear

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.annotation.VisibleForTesting
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.SmartwatchMirrorPrefs
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor
import com.taha.azanquran.notifications.AzanAlarmReceiver
import com.taha.azanquran.notifications.AzanPlaybackForegroundService
import kotlin.math.roundToInt

data class SmartwatchCompanionApp(
  val packageName: String,
  val brandLabelAr: String,
  val brandLabelEn: String,
  val categoryTag: String,
)

data class SmartwatchEnvironmentSnapshot(
  val wearOsNodeNames: List<String> = emptyList(),
  val installedCompanions: List<SmartwatchCompanionApp> = emptyList(),
  val connectedBluetoothAudioNames: List<String> = emptyList(),
) {
  val hasWearOsNodes: Boolean get() = wearOsNodeNames.isNotEmpty()
  val hasCompanionApps: Boolean get() = installedCompanions.isNotEmpty()
  val hasBluetoothDevice: Boolean get() = connectedBluetoothAudioNames.isNotEmpty()
  val hasAnyDetectedWatch: Boolean
    get() = hasWearOsNodes || hasCompanionApps || hasBluetoothDevice

  fun primarySummaryLabel(language: AppLanguage): String {
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    return when {
      wearOsNodeNames.isNotEmpty() -> wearOsNodeNames.joinToString(", ")
      installedCompanions.isNotEmpty() -> installedCompanions.joinToString(" • ") {
        if (isAr) it.brandLabelAr else it.brandLabelEn
      }
      connectedBluetoothAudioNames.isNotEmpty() -> connectedBluetoothAudioNames.joinToString(", ")
      else -> if (isAr) "وضع الإشعارات الشامل لأي ساعة" else "Universal Watch Notification Mode"
    }
  }
}

sealed class UniversalWatchSyncResult {
  data class SyncedAll(
    val wearStatus: WearOsSyncStatus,
    val environment: SmartwatchEnvironmentSnapshot,
    val notificationBridged: Boolean,
  ) : UniversalWatchSyncResult()

  data class NotificationPermissionMissing(
    val wearStatus: WearOsSyncStatus,
    val environment: SmartwatchEnvironmentSnapshot,
  ) : UniversalWatchSyncResult()
}

/**
 * Universal smartwatch compatibility layer supporting:
 * 1) Native Wear OS watches via [WearOsSyncManager] (`DataClient`, `MessageClient`, `CapabilityClient`).
 * 2) ALL other paired smartwatches (Samsung Galaxy Wearable, Huawei Health, Amazfit/Zepp,
 *    Xiaomi Mi Fitness/Zepp Life, Honor Health, Garmin Connect, Realme Link, Fitbit, Da Fit,
 *    VeryFit, NoiseFit, Wearfit, and generic Bluetooth watches) via non-ongoing, un-silenced
 *    wearable-bridged notifications (`setOngoing(false)` + `WearableExtender`) because third-party
 *    smartwatch companion NotificationListeners drop ongoing status bars and foreground services.
 *
 * Uses zero runtime dangerous permissions (no `BLUETOOTH_CONNECT`, no `QUERY_ALL_PACKAGES`).
 */
object SmartwatchBridgeManager {

  const val CHANNEL_WATCH_SCHEDULE = "taha_smartwatch_schedule_v1"
  const val CHANNEL_WATCH_AZAN_MIRROR = "taha_smartwatch_azan_alert_v1"
  const val NOTIFICATION_ID_WATCH_SCHEDULE = 2950
  const val NOTIFICATION_ID_AZAN_MIRROR = 2955

  private const val PREFS_SMARTWATCH_MIRROR = "taha_smartwatch_mirror_prefs"
  private const val KEY_LAST_WEAR_OS_NODE_SEEN_AT = "last_wear_os_node_seen_at_millis"
  internal const val WEAR_OS_NODE_SEEN_TTL_MILLIS = 7L * 24L * 60L * 60L * 1000L

  val knownCompanions: List<SmartwatchCompanionApp> = listOf(
    SmartwatchCompanionApp("com.google.android.wearable.app", "Wear OS", "Wear OS", "wear"),
    SmartwatchCompanionApp("com.google.android.apps.wear.companion", "Google Pixel Watch", "Pixel Watch", "wear"),
    SmartwatchCompanionApp("com.samsung.android.app.watchmanager", "Galaxy Wearable (سامسونج)", "Samsung Galaxy Wearable", "samsung"),
    SmartwatchCompanionApp("com.huawei.health", "Huawei Health (هواوي)", "Huawei Health", "huawei"),
    SmartwatchCompanionApp("com.huami.watch.hmwatchmanager", "Zepp / Amazfit", "Zepp / Amazfit", "amazfit"),
    SmartwatchCompanionApp("com.xiaomi.wearable", "Mi Fitness (شاومي)", "Xiaomi Mi Fitness", "xiaomi"),
    SmartwatchCompanionApp("com.xiaomi.hm.health", "Zepp Life / Mi Fit", "Zepp Life / Mi Fit", "xiaomi"),
    SmartwatchCompanionApp("com.mi.health", "Mi Health (شاومي)", "Xiaomi Mi Health", "xiaomi"),
    SmartwatchCompanionApp("com.hihonor.health", "Honor Health (أونر)", "Honor Health", "honor"),
    SmartwatchCompanionApp("com.garmin.android.apps.connectmobile", "Garmin Connect (جارمن)", "Garmin Connect", "garmin"),
    SmartwatchCompanionApp("com.realme.link", "Realme Link (ريلمي)", "Realme Link", "realme"),
    SmartwatchCompanionApp("com.heytap.health.international", "OnePlus / HeyTap Health", "OnePlus / HeyTap Health", "oneplus"),
    SmartwatchCompanionApp("com.oplus.health", "OHealth (ون بلس)", "OHealth (OnePlus / OPPO)", "oneplus"),
    SmartwatchCompanionApp("com.oneplus.health", "OnePlus Health (ون بلس)", "OnePlus Health", "oneplus"),
    SmartwatchCompanionApp("com.heytap.health", "HeyTap Health", "HeyTap Health", "oneplus"),
    SmartwatchCompanionApp("com.mobvoi.companion.at", "Mobvoi Health (تيك ووتش)", "Mobvoi / TicWatch", "wear"),
    SmartwatchCompanionApp("com.fossil.wearables.fossil", "Fossil Smartwatches", "Fossil Smartwatches", "wear"),
    SmartwatchCompanionApp("com.fitbit.FitbitMobile", "Fitbit", "Fitbit", "fitbit"),
    SmartwatchCompanionApp("com.oraimo.sound", "oraimo Health", "oraimo Health", "generic"),
    SmartwatchCompanionApp("com.haylou.fun", "Haylou Fun", "Haylou Fun", "generic"),
    SmartwatchCompanionApp("com.nothing.cmf.watch", "CMF Watch (Nothing)", "CMF Watch (Nothing)", "generic"),
    SmartwatchCompanionApp("com.coros.coros", "COROS", "COROS", "sports"),
    SmartwatchCompanionApp("com.suunto.movescountandroid", "Suunto", "Suunto", "sports"),
    SmartwatchCompanionApp("com.polar.polarflow", "Polar Flow", "Polar Flow", "sports"),
    SmartwatchCompanionApp("com.withings.wiscale2", "Withings", "Withings", "health"),
    SmartwatchCompanionApp("com.crrepa.band.dafit", "Da Fit", "Da Fit", "generic"),
    SmartwatchCompanionApp("com.veryfit.multi", "VeryFit", "VeryFit", "generic"),
    SmartwatchCompanionApp("com.noisefit", "NoiseFit", "NoiseFit", "generic"),
    SmartwatchCompanionApp("com.wakeup.howear", "Wearfit Pro", "Wearfit Pro", "generic"),
    SmartwatchCompanionApp("cn.xiaofengkj.fitpro", "FitPro", "FitPro", "generic"),
  )

  private val watchNameKeywords = listOf(
    "watch", "band", "fit", "amazfit", "zepp", "huawei", "honor",
    "galaxy", "gear", "garmin", "miband", "mi ", "redmi", "ticwatch",
    "pixel", "fossil", "wear", "oraimo", "haylou", "kieslect", "cmf", "nothing",
  )

  @VisibleForTesting
  internal var wearOsNodesProvider: suspend (Context) -> List<String> = { ctx ->
    WearOsSyncManager.getConnectedWatchNames(ctx)
  }

  @VisibleForTesting
  internal var installedPackagesProvider: (Context) -> Set<String> = ::queryInstalledCompanions

  @VisibleForTesting
  internal var bluetoothDeviceNamesProvider: (Context) -> List<String> = ::queryConnectedBluetoothOutputs

  @VisibleForTesting
  internal fun resetTestHooks() {
    wearOsNodesProvider = { ctx -> WearOsSyncManager.getConnectedWatchNames(ctx) }
    installedPackagesProvider = ::queryInstalledCompanions
    bluetoothDeviceNamesProvider = ::queryConnectedBluetoothOutputs
  }

  private fun queryInstalledCompanions(context: Context): Set<String> {
    val pm = context.packageManager
    val installed = LinkedHashSet<String>()
    for (companion in knownCompanions) {
      val present = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(companion.packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(companion.packageName, 0)
        }
        true
      }.getOrDefault(false)
      if (present) installed += companion.packageName
    }
    return installed
  }

  private fun queryConnectedBluetoothOutputs(context: Context): List<String> {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return emptyList()
    return runCatching {
      val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
      devices.filter { info ->
        info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
          info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
          (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (info.type == AudioDeviceInfo.TYPE_BLE_HEADSET || info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)) ||
          (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            info.type == AudioDeviceInfo.TYPE_BLE_BROADCAST)
      }
        .mapNotNull { it.productName?.toString()?.trim()?.takeIf(String::isNotBlank) }
        .distinct()
    }.getOrDefault(emptyList())
  }

  suspend fun detectEnvironment(context: Context): SmartwatchEnvironmentSnapshot {
    val appCtx = context.applicationContext
    val wearNodes = runCatching { wearOsNodesProvider(appCtx) }.getOrDefault(emptyList())
    val installedPkgs = runCatching { installedPackagesProvider(appCtx) }.getOrDefault(emptySet())
    val companions = knownCompanions.filter { it.packageName in installedPkgs }
    val btOutputs = runCatching { bluetoothDeviceNamesProvider(appCtx) }.getOrDefault(emptyList())
    return SmartwatchEnvironmentSnapshot(
      wearOsNodeNames = wearNodes,
      installedCompanions = companions,
      connectedBluetoothAudioNames = btOutputs,
    )
  }

  fun hasCompanionOrBluetoothWatchSync(context: Context): Boolean {
    val appCtx = context.applicationContext
    if (installedPackagesProvider(appCtx).isNotEmpty()) return true
    val btNames = bluetoothDeviceNamesProvider(appCtx)
    return btNames.any { name ->
      val lower = name.lowercase()
      watchNameKeywords.any { kw -> lower.contains(kw) }
    }
  }

  fun recordWearOsNodeSeen(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    context.applicationContext
      .getSharedPreferences(PREFS_SMARTWATCH_MIRROR, Context.MODE_PRIVATE)
      .edit {
        putLong(KEY_LAST_WEAR_OS_NODE_SEEN_AT, nowMillis)
      }
  }

  fun hasRecentWearOsNode(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val lastSeen = context.applicationContext
      .getSharedPreferences(PREFS_SMARTWATCH_MIRROR, Context.MODE_PRIVATE)
      .getLong(KEY_LAST_WEAR_OS_NODE_SEEN_AT, 0L)
    if (lastSeen <= 0L) return false
    return (nowMillis - lastSeen) in 0L..WEAR_OS_NODE_SEEN_TTL_MILLIS
  }

  fun shouldAutoMirrorAzan(context: Context): Boolean {
    val appCtx = context.applicationContext
    if (!SmartwatchMirrorPrefs.isMirrorEnabled(appCtx, fallback = true)) return false
    if (SmartwatchMirrorPrefs.isForceAllWatches(appCtx, fallback = false)) return true
    return hasCompanionOrBluetoothWatchSync(appCtx) || hasRecentWearOsNode(appCtx)
  }

  fun canPostNotifications(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_WATCH_SCHEDULE,
        "Smartwatch Prayer Sync Card",
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = "Non-ongoing prayer schedule summary mirrored to all paired smartwatches"
        setSound(null, null)
        enableVibration(true)
      }
    )

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_WATCH_AZAN_MIRROR,
        "Smartwatch Azan Alert Mirror",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Non-ongoing Azan notification so third-party smartwatches vibrate on prayer time"
        setSound(null, null)
        enableVibration(true)
      }
    )
  }

  fun pushWatchScheduleNotification(
    context: Context,
    settings: UserAppSettings,
    forceNotify: Boolean = true,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val appCtx = context.applicationContext
    if (!canPostNotifications(appCtx)) return false
    ensureChannels(appCtx)

    val (todaySchedule, nextEntry) = PrayerTimesCalculator.findNextFardPrayer(settings, nowMillis)
    val strings = stringsFor(settings.language)
    val isAr = settings.language == AppLanguage.AR || settings.language == AppLanguage.UR
    val nextLabel = strings.prayerLabel(nextEntry.prayer)
    val remaining = WearOsSyncManager.formatRemainingDuration(
      targetEpochMillis = nextEntry.epochMillis,
      nowMillis = nowMillis,
      isArabic = isAr,
    )
    val fardLines = todaySchedule.entries
      .filter { it.prayer.isFard }
      .joinToString("\n") { entry ->
        "${strings.prayerLabel(entry.prayer)}: ${entry.formattedTime}"
      }
    val qiblaDeg = todaySchedule.qiblaBearingDegrees.roundToInt()
    val summaryLine = "${todaySchedule.cityName} • ${todaySchedule.hijriDate}"
    val bigBody = buildString {
      append("$nextLabel • ${nextEntry.formattedTime} ($remaining)\n")
      append("$summaryLine\n")
      append(fardLines)
      append("\n")
      append(if (isAr) "اتجاه القبلة: $qiblaDeg°" else "Qibla: $qiblaDeg°")
    }

    val openPending = PendingIntent.getActivity(
      appCtx,
      2950,
      Intent(appCtx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val refreshPending = PendingIntent.getBroadcast(
      appCtx,
      2951,
      Intent(appCtx, AzanAlarmReceiver::class.java).apply {
        action = AzanAlarmReceiver.ACTION_SYNC_WATCH_CARD
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val wearableExtender = NotificationCompat.WearableExtender()
      .setBridgeTag("taha_watch_schedule")

    val notification = NotificationCompat.Builder(appCtx, CHANNEL_WATCH_SCHEDULE)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("🕌 $nextLabel • ${nextEntry.formattedTime} ($remaining)")
      .setContentText(summaryLine)
      .setStyle(NotificationCompat.BigTextStyle().bigText(bigBody))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .setOngoing(false)
      .setAutoCancel(true)
      .setOnlyAlertOnce(!forceNotify)
      .setContentIntent(openPending)
      .addAction(
        android.R.drawable.ic_popup_sync,
        if (isAr) "تحديث الساعة" else "Refresh Watch",
        refreshPending,
      )
      .extend(wearableExtender)
      .build()

    val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
    return runCatching {
      nm.notify(NOTIFICATION_ID_WATCH_SCHEDULE, notification)
      true
    }.getOrDefault(false)
  }

  fun postAzanWatchMirrorAlertIfEnabled(
    context: Context,
    prayerDisplay: String,
    formattedTime: String,
    cityName: String,
    language: AppLanguage,
    prayerEnum: PrayerName?,
    requireSmartFajrChallenge: Boolean,
  ) {
    val appCtx = context.applicationContext
    if (!shouldAutoMirrorAzan(appCtx)) return
    if (!canPostNotifications(appCtx)) return
    ensureChannels(appCtx)

    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    val title = if (isAr) "🕌 حان وقت صلاة $prayerDisplay" else "🕌 $prayerDisplay Prayer Time"
    val body = if (isAr) {
      "الأذان الآن ($formattedTime) • $cityName"
    } else {
      "Adhan now ($formattedTime) • $cityName"
    }

    val openPending = PendingIntent.getActivity(
      appCtx,
      2955,
      Intent(appCtx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val stopPending = PendingIntent.getBroadcast(
      appCtx,
      2956,
      Intent(appCtx, AzanAlarmReceiver::class.java).apply {
        action = AzanAlarmReceiver.ACTION_SILENCE_AZAN_FROM_WEAR
        putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, prayerDisplay)
        putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, formattedTime)
        putExtra(AzanAlarmReceiver.EXTRA_NOTIFICATION_ID, NOTIFICATION_ID_AZAN_MIRROR)
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(appCtx, CHANNEL_WATCH_AZAN_MIRROR)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setOngoing(false)
      .setAutoCancel(true)
      .setTimeoutAfter(5L * 60L * 1000L)
      .setContentIntent(openPending)
      .extend(
        NotificationCompat.WearableExtender()
          .setBridgeTag("taha_watch_azan_mirror")
      )

    if (!requireSmartFajrChallenge) {
      builder.addAction(
        android.R.drawable.ic_lock_silent_mode,
        if (isAr) "كتم الأذان" else "Silence Azan",
        stopPending,
      )
    }

    if (prayerEnum != null && prayerEnum.isFard) {
      val markPending = PendingIntent.getBroadcast(
        appCtx,
        2957 + prayerEnum.ordinal,
        Intent(appCtx, AzanAlarmReceiver::class.java).apply {
          action = AzanAlarmReceiver.ACTION_MARK_PRAYER_DONE
          putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, prayerEnum.name)
          putExtra(AzanAlarmReceiver.EXTRA_NOTIFICATION_ID, NOTIFICATION_ID_AZAN_MIRROR)
          putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, language.code)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      builder.addAction(
        android.R.drawable.checkbox_on_background,
        if (isAr) "صليت ✓" else "Prayed ✓",
        markPending,
      )
    }

    val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    runCatching { nm.notify(NOTIFICATION_ID_AZAN_MIRROR, builder.build()) }
  }

  fun cancelAzanWatchMirrorAlert(context: Context) {
    val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      ?: return
    runCatching {
      nm.cancel(NOTIFICATION_ID_AZAN_MIRROR)
      nm.cancel(AzanPlaybackForegroundService.NOTIFICATION_ID)
    }
  }

  suspend fun syncAllConnectedSmartwatches(
    context: Context,
    settings: UserAppSettings,
    pushWatchCard: Boolean = true,
    nowMillis: Long = System.currentTimeMillis(),
  ): UniversalWatchSyncResult {
    val appCtx = context.applicationContext
    val wearStatus = WearOsSyncManager.syncFullSchedule(appCtx, settings, nowMillis)
    val env = detectEnvironment(appCtx)

    if (pushWatchCard && settings.smartwatchMirrorEnabled && !canPostNotifications(appCtx)) {
      return UniversalWatchSyncResult.NotificationPermissionMissing(
        wearStatus = wearStatus,
        environment = env,
      )
    }

    val bridged = if (pushWatchCard && settings.smartwatchMirrorEnabled) {
      pushWatchScheduleNotification(appCtx, settings, forceNotify = true, nowMillis = nowMillis)
    } else {
      false
    }

    return UniversalWatchSyncResult.SyncedAll(
      wearStatus = wearStatus,
      environment = env,
      notificationBridged = bridged,
    )
  }

  fun openCompanionApp(context: Context, packageName: String): Boolean {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
      context.startActivity(launchIntent)
      true
    }.getOrDefault(false)
  }
}
