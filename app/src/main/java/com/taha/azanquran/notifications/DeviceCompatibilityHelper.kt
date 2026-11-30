package com.taha.azanquran.notifications

import android.app.Activity
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri

enum class OemManufacturerGroup {
  XIAOMI,
  SAMSUNG,
  HUAWEI_HONOR,
  OPPO_REALME_ONEPLUS,
  VIVO,
  GENERIC,
}

data class BatteryOptimizationDiagnostics(
  val oemGroup: OemManufacturerGroup,
  val manufacturer: String,
  val model: String,
  val androidRelease: String,
  val sdkInt: Int,
  val isIgnoringBatteryOptimizations: Boolean,
  val isPowerSaveModeActive: Boolean,
  val isBackgroundRestricted: Boolean,
  val areNotificationsEnabled: Boolean,
  val canScheduleExactAlarms: Boolean,
  val canUseFullScreenIntent: Boolean = true,
) {
  val hasBatteryRestriction: Boolean
    get() = !isIgnoringBatteryOptimizations || isPowerSaveModeActive || isBackgroundRestricted

  val hasAnyRestriction: Boolean
    get() = hasBatteryRestriction || !areNotificationsEnabled || !canScheduleExactAlarms || !canUseFullScreenIntent

  val checksPassedCount: Int
    get() = listOf(
      isIgnoringBatteryOptimizations,
      !isPowerSaveModeActive,
      !isBackgroundRestricted,
      areNotificationsEnabled,
      canScheduleExactAlarms,
      canUseFullScreenIntent,
    ).count { it }

  val totalChecksCount: Int = 6

  val readinessPercent: Int
    get() = (checksPassedCount * 100) / totalChecksCount

  val deviceDisplayName: String
    get() {
      val cleanMan = manufacturer.trim().replaceFirstChar { it.uppercaseChar() }
      val cleanModel = model.trim()
      return when {
        cleanMan.isEmpty() && cleanModel.isEmpty() -> "Android Device"
        cleanModel.lowercase().startsWith(cleanMan.lowercase()) -> cleanModel
        cleanMan.isEmpty() -> cleanModel
        cleanModel.isEmpty() -> cleanMan
        else -> "$cleanMan $cleanModel"
      }
    }
}

object DeviceCompatibilityHelper {

  fun detectOemGroup(manufacturer: String = Build.MANUFACTURER.orEmpty()): OemManufacturerGroup {
    val normalized = manufacturer.trim().lowercase()
    return when {
      normalized.contains("xiaomi") ||
        normalized.contains("redmi") ||
        normalized.contains("poco") -> OemManufacturerGroup.XIAOMI
      normalized.contains("samsung") -> OemManufacturerGroup.SAMSUNG
      normalized.contains("huawei") ||
        normalized.contains("honor") -> OemManufacturerGroup.HUAWEI_HONOR
      normalized.contains("oppo") ||
        normalized.contains("realme") ||
        normalized.contains("oneplus") -> OemManufacturerGroup.OPPO_REALME_ONEPLUS
      normalized.contains("vivo") ||
        normalized.contains("iqoo") -> OemManufacturerGroup.VIVO
      else -> OemManufacturerGroup.GENERIC
    }
  }

  fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
    return runCatching {
      powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }.getOrDefault(true)
  }

  fun isPowerSaveModeActive(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return runCatching { powerManager.isPowerSaveMode }.getOrDefault(false)
  }

  fun isBackgroundRestricted(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
    return runCatching { activityManager.isBackgroundRestricted }.getOrDefault(false)
  }

  fun areNotificationsEnabled(context: Context): Boolean {
    return runCatching {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }.getOrDefault(true)
  }

  fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return true
    return runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(true)
  }

  fun canUseFullScreenIntent(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
    return runCatching { nm.canUseFullScreenIntent() }.getOrDefault(true)
  }

  fun inspectBatteryDiagnostics(
    context: Context,
    manufacturer: String = Build.MANUFACTURER.orEmpty(),
    model: String = Build.MODEL.orEmpty(),
    androidRelease: String = Build.VERSION.RELEASE.orEmpty(),
    sdkInt: Int = Build.VERSION.SDK_INT,
  ): BatteryOptimizationDiagnostics {
    return BatteryOptimizationDiagnostics(
      oemGroup = detectOemGroup(manufacturer),
      manufacturer = manufacturer,
      model = model,
      androidRelease = androidRelease,
      sdkInt = sdkInt,
      isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations(context),
      isPowerSaveModeActive = isPowerSaveModeActive(context),
      isBackgroundRestricted = isBackgroundRestricted(context),
      areNotificationsEnabled = areNotificationsEnabled(context),
      canScheduleExactAlarms = canScheduleExactAlarms(context),
      canUseFullScreenIntent = canUseFullScreenIntent(context),
    )
  }

  fun buildBatterySettingsCandidateIntents(context: Context): List<Intent> {
    val addNewTask = context !is Activity
    fun Intent.withSafeFlags(): Intent = apply {
      if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return listOf(
      Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).withSafeFlags(),
      Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:${context.packageName}".toUri(),
      ).withSafeFlags(),
      Intent(Settings.ACTION_SETTINGS).withSafeFlags(),
    )
  }

  fun buildOemPowerSettingsCandidateIntents(
    context: Context,
    oemGroup: OemManufacturerGroup = detectOemGroup(),
  ): List<Intent> {
    val addNewTask = context !is Activity
    fun Intent.withSafeFlags(): Intent = apply {
      if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    fun componentIntent(pkg: String, cls: String): Intent = Intent().apply {
      component = ComponentName(pkg, cls)
      putExtra("package_name", context.packageName)
      withSafeFlags()
    }

    val oemSpecific = when (oemGroup) {
      OemManufacturerGroup.XIAOMI -> listOf(
        componentIntent("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        componentIntent("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity").apply {
          putExtra("package_label", "Taha")
        },
      )
      OemManufacturerGroup.SAMSUNG -> listOf(
        componentIntent("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
        componentIntent("com.samsung.android.sm", "com.samsung.android.sm.battery.ui.BatteryActivity"),
      )
      OemManufacturerGroup.HUAWEI_HONOR -> listOf(
        componentIntent("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        componentIntent("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
      )
      OemManufacturerGroup.OPPO_REALME_ONEPLUS -> listOf(
        componentIntent("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
        componentIntent("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerControlActivity"),
        componentIntent("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
      )
      OemManufacturerGroup.VIVO -> listOf(
        componentIntent("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
        componentIntent("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
      )
      OemManufacturerGroup.GENERIC -> emptyList()
    }

    return oemSpecific + buildBatterySettingsCandidateIntents(context)
  }

  fun buildNotificationSettingsCandidateIntents(context: Context): List<Intent> {
    val addNewTask = context !is Activity
    fun Intent.withSafeFlags(): Intent = apply {
      if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val list = mutableListOf<Intent>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      list += Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        withSafeFlags()
      }
    }
    list += Intent(
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
      "package:${context.packageName}".toUri(),
    ).withSafeFlags()
    list += Intent(Settings.ACTION_SETTINGS).withSafeFlags()
    return list
  }

  fun buildExactAlarmSettingsCandidateIntents(context: Context): List<Intent> {
    val addNewTask = context !is Activity
    fun Intent.withSafeFlags(): Intent = apply {
      if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val list = mutableListOf<Intent>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      list += Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = "package:${context.packageName}".toUri()
        withSafeFlags()
      }
    }
    list += buildBatterySettingsCandidateIntents(context)
    return list
  }

  fun buildFullScreenIntentSettingsCandidateIntents(context: Context): List<Intent> {
    val addNewTask = context !is Activity
    fun Intent.withSafeFlags(): Intent = apply {
      if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val list = mutableListOf<Intent>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      list += Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
        data = "package:${context.packageName}".toUri()
        withSafeFlags()
      }
    }
    list += buildNotificationSettingsCandidateIntents(context)
    return list
  }

  fun openBatteryOptimizationSettings(context: Context): Boolean =
    launchFirstResolvableIntent(context, buildBatterySettingsCandidateIntents(context))

  fun openOemPowerSettings(
    context: Context,
    oemGroup: OemManufacturerGroup = detectOemGroup(),
  ): Boolean = launchFirstResolvableIntent(context, buildOemPowerSettingsCandidateIntents(context, oemGroup))

  fun openAppNotificationSettings(context: Context): Boolean =
    launchFirstResolvableIntent(context, buildNotificationSettingsCandidateIntents(context))

  fun openExactAlarmSettings(context: Context): Boolean =
    launchFirstResolvableIntent(context, buildExactAlarmSettingsCandidateIntents(context))

  fun openFullScreenIntentSettings(context: Context): Boolean =
    launchFirstResolvableIntent(context, buildFullScreenIntentSettingsCandidateIntents(context))

  private fun launchFirstResolvableIntent(context: Context, candidates: List<Intent>): Boolean {
    val pm = context.packageManager
    for (intent in candidates) {
      val resolved = runCatching { intent.resolveActivity(pm) != null }.getOrDefault(false)
      if (resolved) {
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (launched) return true
      }
    }
    return false
  }
}
