package com.taha.azanquran.ai

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.taha.azanquran.BuildConfig
import com.taha.azanquran.R
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "FirebaseAppCheckConfig"
private const val DEBUG_APPCHECK_SECRET_KEY =
  "com.google.firebase.appcheck.debug.DEBUG_SECRET"

object FirebaseAppCheckConfig {
  private val initialized = AtomicBoolean(false)

  fun initialize(context: Context, intent: Intent? = null) {
    val hasIntentDebugToken = BuildConfig.DEBUG &&
      !intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN").isNullOrBlank()
    if (!hasIntentDebugToken && !initialized.compareAndSet(false, true)) {
      return
    }
    val success = configureAppCheckInternal(context.applicationContext, intent)
    if (!success && !hasIntentDebugToken) {
      initialized.set(false)
    } else if (success) {
      initialized.set(true)
    }
  }
}

/**
 * Configures Firebase App Check once per process before any Firebase AI Logic / Firestore calls.
 * Safe to invoke from both Application.onCreate() and MainActivity.onCreate() (the latter only
 * re-runs in debug builds if a launch intent carries an explicit debug App Check token).
 */
fun configureAppCheck(context: Context, intent: Intent? = null) {
  FirebaseAppCheckConfig.initialize(context, intent)
}

private fun configureAppCheckInternal(context: Context, intent: Intent? = null): Boolean {
  return runCatching {
    val app = FirebaseApp.initializeApp(context) ?: FirebaseApp.getInstance()
    if (BuildConfig.DEBUG) {
      val token = intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")
        ?.takeIf { it.isNotBlank() }
        ?: runCatching {
          BuildConfig::class.java
            .getDeclaredField("FIREBASE_APPCHECK_DEBUG_TOKEN")
            .get(null) as? String
        }.getOrNull()?.takeIf { it.isNotBlank() }

      if (token != null) {
        val prefsName = "com.google.firebase.appcheck.debug.store.${app.persistenceKey}"
        // Synchronous commit() ensures DebugAppCheckProvider reads the token immediately.
        @SuppressLint("ApplySharedPref")
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit(commit = true) {
          putString(DEBUG_APPCHECK_SECRET_KEY, token)
        }
      }
      val debugFactoryClass = Class.forName(
        "com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory"
      )
      val debugFactory = debugFactoryClass
        .getMethod("getInstance")
        .invoke(null) as AppCheckProviderFactory
      Firebase.appCheck.installAppCheckProviderFactory(debugFactory)
      Log.d(TAG, "Installed DebugAppCheckProviderFactory")
    } else {
      // Never allow external intents to downgrade Play Integrity to reCAPTCHA in release builds.
      val forceRecaptcha = BuildConfig.DEBUG &&
        intent?.getBooleanExtra("FORCE_RECAPTCHA_APPCHECK", false) == true
      val playServicesAvailable = runCatching {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) ==
          ConnectionResult.SUCCESS
      }.getOrDefault(true)
      val installedFromPlay = isInstalledFromGooglePlay(context)
      val siteKey = runCatching { context.getString(R.string.recaptcha_site_key) }
        .getOrDefault("")
        .trim()
      if ((forceRecaptcha || !playServicesAvailable || !installedFromPlay) && siteKey.isNotBlank()) {
        Firebase.appCheck.installAppCheckProviderFactory(
          RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        )
        Log.d(
          TAG,
          "Installed RecaptchaAppCheckProviderFactory (playServices=$playServicesAvailable, fromPlay=$installedFromPlay)"
        )
      } else {
        // Always enforce Google Play Integrity verification on Play-installed Android release builds
        Firebase.appCheck.installAppCheckProviderFactory(
          PlayIntegrityAppCheckProviderFactory.getInstance()
        )
        Log.d(TAG, "Installed PlayIntegrityAppCheckProviderFactory")
      }
    }
    true
  }.onFailure { error ->
    Log.e(TAG, "Failed to initialize Firebase App Check", error)
  }.getOrDefault(false)
}

private fun isInstalledFromGooglePlay(context: Context): Boolean {
  return runCatching {
    val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
    } else {
      @Suppress("DEPRECATION")
      context.packageManager.getInstallerPackageName(context.packageName)
    }
    installer == "com.android.vending"
  }.getOrDefault(false)
}
