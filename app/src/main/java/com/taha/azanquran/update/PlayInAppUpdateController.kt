package com.taha.azanquran.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * UI state for official Google Play In-App Updates.
 */
sealed class PlayUpdateState {
  data object Idle : PlayUpdateState()
  data object Checking : PlayUpdateState()
  data object UpToDate : PlayUpdateState()
  data class UpdateAvailable(
    val availableVersionCode: Int,
    val isMandatory: Boolean,
  ) : PlayUpdateState()
  data class Downloading(val progressPercent: Int) : PlayUpdateState()
  data object ReadyToInstall : PlayUpdateState()
}

/**
 * Official Google Play In-App Updates controller (Flexible + Immediate).
 * Strictly compliant with Google Play Developer Policies — zero external APK sideloading.
 */
class PlayInAppUpdateController(
  context: Context,
  private val onStatusUpdate: (PlayUpdateState) -> Unit,
) {
  private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context.applicationContext)
  private var cachedUpdateInfo: AppUpdateInfo? = null
  private var listenerRegistered = false

  private val installStateListener = InstallStateUpdatedListener { state ->
    when (state.installStatus()) {
      InstallStatus.DOWNLOADING -> {
        val total = state.totalBytesToDownload()
        val downloaded = state.bytesDownloaded()
        val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
        onStatusUpdate(PlayUpdateState.Downloading(pct))
      }
      InstallStatus.DOWNLOADED -> {
        onStatusUpdate(PlayUpdateState.ReadyToInstall)
      }
      InstallStatus.FAILED, InstallStatus.CANCELED -> {
        onStatusUpdate(PlayUpdateState.Idle)
      }
      else -> Unit
    }
  }

  fun registerListener() {
    if (!listenerRegistered) {
      runCatching {
        appUpdateManager.registerListener(installStateListener)
        listenerRegistered = true
      }
    }
  }

  fun unregisterListener() {
    if (listenerRegistered) {
      runCatching {
        appUpdateManager.unregisterListener(installStateListener)
      }
      listenerRegistered = false
    }
  }

  /**
   * Checks Google Play for an available official in-app update.
   */
  fun checkForPlayUpdate(
    onResult: (available: Boolean, versionCode: Int?, isMandatory: Boolean) -> Unit,
  ) {
    runCatching {
      appUpdateManager.appUpdateInfo
        .addOnSuccessListener { info ->
          cachedUpdateInfo = info
          if (info.installStatus() == InstallStatus.DOWNLOADED) {
            onStatusUpdate(PlayUpdateState.ReadyToInstall)
            onResult(true, info.availableVersionCode(), false)
            return@addOnSuccessListener
          }

          val isAvailable = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
          val isHighPriority = info.updatePriority() >= HIGH_PRIORITY_THRESHOLD &&
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
          val canFlexible = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
          val canImmediate = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)

          if (isAvailable && (canFlexible || canImmediate)) {
            onResult(true, info.availableVersionCode(), isHighPriority)
          } else {
            onResult(false, null, false)
          }
        }
        .addOnFailureListener { err ->
          Log.d(TAG, "Play In-App Updates unavailable on this build/device: ${err.message}")
          onResult(false, null, false)
        }
    }.onFailure { err ->
      Log.d(TAG, "Play In-App Updates check skipped: ${err.message}")
      onResult(false, null, false)
    }
  }

  /**
   * Starts either Immediate (for high priority / mandatory) or Flexible Play In-App Update flow.
   */
  fun startPlayUpdateFlow(
    launcher: ActivityResultLauncher<IntentSenderRequest>,
    preferImmediate: Boolean = false,
  ): Boolean {
    val info = cachedUpdateInfo ?: return false
    val updateType = when {
      preferImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
      info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
      info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
      else -> return false
    }

    registerListener()
    return runCatching {
      appUpdateManager.startUpdateFlowForResult(
        info,
        launcher,
        AppUpdateOptions.newBuilder(updateType).build(),
      )
    }.getOrDefault(false)
  }

  /**
   * Checks for stalled Immediate updates or downloaded Flexible updates when Activity resumes.
   */
  fun resumeStalledUpdateIfNeeded(launcher: ActivityResultLauncher<IntentSenderRequest>) {
    runCatching {
      appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
        cachedUpdateInfo = info
        when {
          info.installStatus() == InstallStatus.DOWNLOADED -> {
            onStatusUpdate(PlayUpdateState.ReadyToInstall)
          }
          info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
            runCatching {
              appUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build(),
              )
            }
          }
        }
      }
    }
  }

  /**
   * Completes and restarts the app to apply a downloaded Flexible Play update.
   */
  fun completeFlexibleUpdate() {
    runCatching {
      appUpdateManager.completeUpdate()
    }
  }

  companion object {
    private const val TAG = "PlayInAppUpdate"
    private const val HIGH_PRIORITY_THRESHOLD = 4

    /**
     * Opens the official Google Play Store listing for this app as a fallback.
     */
    fun openPlayStoreListing(context: Context) {
      val pkg = context.packageName
      val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=$pkg"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      runCatching {
        context.startActivity(marketIntent)
      }.onFailure {
        runCatching { context.startActivity(webIntent) }
      }
    }
  }
}
