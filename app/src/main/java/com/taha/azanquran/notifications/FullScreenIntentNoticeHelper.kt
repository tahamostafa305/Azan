package com.taha.azanquran.notifications

import android.content.Context
import com.taha.azanquran.BuildConfig

/**
 * Tracks the last opened app `versionCode` in SharedPreferences so users on Android 14+
 * receive a single, non-repeating notice after an app update when the system resets
 * `USE_FULL_SCREEN_INTENT` back to denied.
 */
object FullScreenIntentNoticeHelper {

  const val PREFS_NAME = "taha_fsi_notice_prefs"
  const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
  const val KEY_PROMPTED_VERSION_CODE = "prompted_version_code"

  /**
   * Evaluates whether the one-time full-screen intent notice should be shown on launch.
   * Uses [NotificationManager.canUseFullScreenIntent] via [DeviceCompatibilityHelper]
   * rather than `checkSelfPermission`.
   */
  fun evaluateOnLaunch(
    context: Context,
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
    canUseFullScreenIntent: () -> Boolean = {
      DeviceCompatibilityHelper.canUseFullScreenIntent(context)
    },
  ): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val lastSeen = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)
    val promptedFor = prefs.getInt(KEY_PROMPTED_VERSION_CODE, 0)

    val isFirstInstall = lastSeen <= 0
    val isSameOrOlderVersion = currentVersionCode <= lastSeen

    val shouldShow = when {
      isFirstInstall -> {
        prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode).apply()
        false
      }
      isSameOrOlderVersion -> false
      else -> {
        val allowed = canUseFullScreenIntent()
        val editor = prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode)
        val notify = !allowed && promptedFor != currentVersionCode
        if (notify) {
          editor.putInt(KEY_PROMPTED_VERSION_CODE, currentVersionCode)
        }
        editor.apply()
        notify
      }
    }
    return shouldShow
  }
}
