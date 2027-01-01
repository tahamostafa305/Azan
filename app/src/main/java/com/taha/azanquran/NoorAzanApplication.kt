package com.taha.azanquran

import android.app.Application
import android.os.StrictMode
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics
import com.taha.azanquran.ai.FirebaseAppCheckConfig
import com.taha.azanquran.data.local.TelemetryConsentPrefs
import com.taha.azanquran.diagnostics.AppCrashReporter

/**
 * Application entrypoint for Taha Azan & Quran.
 *
 * Enforces user privacy consent (Firebase Analytics & Crashlytics disabled by default)
 * and initializes Firebase App Check (Play Integrity in release / Debug provider in debug)
 * before any Activity, WorkManager worker, or background service runs.
 */
class NoorAzanApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    if (BuildConfig.DEBUG) {
      StrictMode.setThreadPolicy(
        StrictMode.ThreadPolicy.Builder()
          .detectAll()
          .penaltyLog()
          .build()
      )
      StrictMode.setVmPolicy(
        StrictMode.VmPolicy.Builder()
          .detectAll()
          .penaltyLog()
          .build()
      )
    }
    val analyticsAllowed = TelemetryConsentPrefs.isAnalyticsEnabled(this)
    val crashlyticsAllowed = TelemetryConsentPrefs.isCrashlyticsEnabled(this)
    runCatching {
      Firebase.analytics.setAnalyticsCollectionEnabled(analyticsAllowed)
    }
    runCatching {
      AppCrashReporter.applyConsent(crashlyticsAllowed)
    }
    runCatching {
      FirebaseAppCheckConfig.initialize(this)
    }
  }
}
