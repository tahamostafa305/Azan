package com.taha.azanquran.diagnostics

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.taha.azanquran.notifications.DeviceCompatibilityHelper

/**
 * Privacy-first crash and non-fatal diagnostics helper backed by Firebase Crashlytics.
 *
 * Crashlytics collection is strictly DISABLED by default and only activated after
 * explicit user opt-in via [applyConsent]. No personal data, email addresses,
 * coordinates, or user-authored text are ever attached to Crashlytics logs.
 *
 * All calls are guarded with `runCatching` so Robolectric tests, offline devices,
 * or devices without Google Play Services never fail or crash.
 */
object AppCrashReporter {

  private const val TAG = "TahaDiagnostics"
  private const val PREFS_NAME = "taha_crash_diagnostics"
  private const val KEY_LAST_NON_FATAL = "last_non_fatal_summary"

  private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
  private val urlRegex = Regex("https?://\\S+")
  private val coordinateRegex = Regex("-?\\d{1,3}\\.\\d{3,}")

  @Volatile
  var isCrashlyticsEnabled: Boolean = false
    private set

  fun applyConsent(enabled: Boolean) {
    isCrashlyticsEnabled = enabled
    runCatching {
      FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(enabled)
    }
  }

  fun initialize(context: Context, languageCode: String) {
    if (!isCrashlyticsEnabled) return
    runCatching {
      val crashlytics = FirebaseCrashlytics.getInstance()
      crashlytics.setCrashlyticsCollectionEnabled(true)
      val diagnostics = DeviceCompatibilityHelper.inspectBatteryDiagnostics(context)
      crashlytics.setCustomKey("oem_group", diagnostics.oemGroup.name)
      crashlytics.setCustomKey("android_sdk", Build.VERSION.SDK_INT)
      crashlytics.setCustomKey("can_exact_alarm", diagnostics.canScheduleExactAlarms)
      crashlytics.setCustomKey("battery_ignored", diagnostics.isIgnoringBatteryOptimizations)
      crashlytics.setCustomKey("notifications_enabled", diagnostics.areNotificationsEnabled)
      crashlytics.setCustomKey("app_language", languageCode.take(8))
    }
  }

  fun logBreadcrumb(message: String) {
    if (!isCrashlyticsEnabled) return
    val safeMessage = sanitizeDiagnosticText(message)
    if (safeMessage.isBlank()) return
    runCatching {
      FirebaseCrashlytics.getInstance().log(safeMessage)
    }
  }

  fun recordNonFatal(
    context: Context?,
    tag: String,
    throwable: Throwable,
  ) {
    val safeTag = sanitizeDiagnosticText(tag).ifBlank { "unknown" }
    val exceptionType = throwable.javaClass.simpleName.ifBlank { "Exception" }
    Log.w(TAG, "[$safeTag] $exceptionType")
    if (isCrashlyticsEnabled) {
      runCatching {
        val crashlytics = FirebaseCrashlytics.getInstance()
        // Never send raw exception messages that might contain user text, file paths, or PII.
        crashlytics.log("[$safeTag] $exceptionType")
        val sanitizedThrowable = RuntimeException("[$safeTag] $exceptionType").apply {
          stackTrace = throwable.stackTrace
        }
        crashlytics.recordException(sanitizedThrowable)
      }
    }
    if (context != null) {
      runCatching {
        context.applicationContext
          .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          .edit()
          .putString(
            KEY_LAST_NON_FATAL,
            "${System.currentTimeMillis()}|$safeTag|$exceptionType",
          )
          .apply()
      }
    }
  }

  internal fun sanitizeDiagnosticText(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw
      .replace(emailRegex, "[redacted-email]")
      .replace(urlRegex, "[redacted-url]")
      .replace(coordinateRegex, "[redacted-coord]")
      .replace(Regex("[\\r\\n]+"), " ")
      .trim()
      .take(120)
  }
}
