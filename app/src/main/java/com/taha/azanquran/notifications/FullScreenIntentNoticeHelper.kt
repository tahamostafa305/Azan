package com.taha.azanquran.notifications

import android.content.Context
import android.content.pm.PackageInfo
import com.taha.azanquran.BuildConfig

/**
 * Tracks the last opened app `versionCode` in SharedPreferences so users on Android 14+
 * receive a single, non-repeating notice after an app update when the system resets
 * `USE_FULL_SCREEN_INTENT` back to denied.
 *
 * The first build that ships this helper has no stored version code for existing users, so a
 * missing `last_seen_version_code` on its own cannot tell a first install apart from an update.
 * [InstallTimes] closes that hole: when nothing is stored we ask the PackageManager whether the
 * package has actually been updated since it was installed.
 */
object FullScreenIntentNoticeHelper {

  const val PREFS_NAME = "taha_fsi_notice_prefs"
  const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
  const val KEY_PROMPTED_VERSION_CODE = "prompted_version_code"

  /**
   * How much newer `lastUpdateTime` has to be than `firstInstallTime` before the package counts as
   * updated rather than freshly installed. A fresh install has the two stamps within seconds of
   * each other.
   */
  const val UPGRADE_MIN_GAP_MILLIS = 60L * 60L * 1000L

  /** Install/update timestamps of this package, as reported by the PackageManager. */
  data class InstallTimes(
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
  ) {
    val isUpgrade: Boolean
      get() = firstInstallTime > 0L &&
        lastUpdateTime > 0L &&
        lastUpdateTime - firstInstallTime >= UPGRADE_MIN_GAP_MILLIS
  }

  /**
   * Evaluates whether the one-time full-screen intent notice should be shown on launch.
   *
   * Shows when either the stored version code says the app was updated, or nothing is stored yet
   * but the package itself has been updated since it was installed. Uses
   * [NotificationManager.canUseFullScreenIntent] via [DeviceCompatibilityHelper] rather than
   * `checkSelfPermission`.
   */
  fun evaluateOnLaunch(
    context: Context,
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
    canUseFullScreenIntent: () -> Boolean = {
      DeviceCompatibilityHelper.canUseFullScreenIntent(context)
    },
    installTimes: () -> InstallTimes? = { readInstallTimes(context) },
  ): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val lastSeen = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)
    val promptedFor = prefs.getInt(KEY_PROMPTED_VERSION_CODE, 0)

    val knownUpgrade = lastSeen > 0 && currentVersionCode > lastSeen
    val unknownVersionUpgrade = lastSeen <= 0 && installTimes()?.isUpgrade == true

    if (!knownUpgrade && !unknownVersionUpgrade) {
      if (lastSeen <= 0) {
        // First run of a build that carries this helper: remember it and stay quiet.
        prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode).apply()
      }
      return false
    }

    val notify = !canUseFullScreenIntent() && promptedFor != currentVersionCode
    val editor = prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode)
    if (notify) {
      editor.putInt(KEY_PROMPTED_VERSION_CODE, currentVersionCode)
    }
    editor.apply()
    return notify
  }

  @Suppress("DEPRECATION")
  fun readInstallTimes(context: Context): InstallTimes? = runCatching {
    val info: PackageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    InstallTimes(firstInstallTime = info.firstInstallTime, lastUpdateTime = info.lastUpdateTime)
  }.getOrNull()
}
