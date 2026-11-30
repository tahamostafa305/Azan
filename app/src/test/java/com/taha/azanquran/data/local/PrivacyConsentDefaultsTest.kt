package com.taha.azanquran.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.diagnostics.AppCrashReporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies privacy-first telemetry defaults:
 * - Both Firebase Analytics and Firebase Crashlytics are disabled by default.
 * - Analytics and Crashlytics are stored and toggled independently in DataStore & TelemetryConsentPrefs.
 * - AppCrashReporter enforces opt-in consent and sanitizes diagnostic strings against PII leakage.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrivacyConsentDefaultsTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    TelemetryConsentPrefs.setAnalyticsEnabled(context, false)
    TelemetryConsentPrefs.setCrashlyticsEnabled(context, false)
    AppCrashReporter.applyConsent(false)
  }

  @Test
  fun defaultSettings_haveAnalyticsAndCrashlyticsDisabledByDefault() = runBlocking {
    val defaults = UserAppSettings()
    assertFalse("Analytics must default to false", defaults.analyticsEnabled)
    assertFalse("Crashlytics must default to false", defaults.crashlyticsEnabled)

    assertFalse(TelemetryConsentPrefs.isAnalyticsEnabled(context))
    assertFalse(TelemetryConsentPrefs.isCrashlyticsEnabled(context))
    assertFalse(AppCrashReporter.isCrashlyticsEnabled)

    val repo = SettingsRepository(context)
    val initial = repo.settingsFlow.first()
    assertFalse("DataStore initial analyticsEnabled must be false", initial.analyticsEnabled)
    assertFalse("DataStore initial crashlyticsEnabled must be false", initial.crashlyticsEnabled)
  }

  @Test
  fun analyticsAndCrashlytics_toggleIndependentlyAndPersistImmediately() = runBlocking {
    val repo = SettingsRepository(context)

    // Enable ONLY Analytics -> Crashlytics must stay OFF
    repo.toggleAnalytics(true)
    val afterAnalyticsOn = repo.settingsFlow.first()
    assertTrue(afterAnalyticsOn.analyticsEnabled)
    assertFalse("Enabling Analytics must not enable Crashlytics", afterAnalyticsOn.crashlyticsEnabled)
    assertTrue(TelemetryConsentPrefs.isAnalyticsEnabled(context))
    assertFalse(TelemetryConsentPrefs.isCrashlyticsEnabled(context))
    assertFalse(AppCrashReporter.isCrashlyticsEnabled)

    // Enable ONLY Crashlytics and disable Analytics
    repo.toggleAnalytics(false)
    repo.toggleCrashlytics(true)
    val afterCrashlyticsOn = repo.settingsFlow.first()
    assertFalse(afterCrashlyticsOn.analyticsEnabled)
    assertTrue(afterCrashlyticsOn.crashlyticsEnabled)
    assertFalse(TelemetryConsentPrefs.isAnalyticsEnabled(context))
    assertTrue(TelemetryConsentPrefs.isCrashlyticsEnabled(context))
    assertTrue(AppCrashReporter.isCrashlyticsEnabled)

    // Turn Crashlytics back OFF -> applied immediately
    repo.toggleCrashlytics(false)
    val afterAllOff = repo.settingsFlow.first()
    assertFalse(afterAllOff.analyticsEnabled)
    assertFalse(afterAllOff.crashlyticsEnabled)
    assertFalse(AppCrashReporter.isCrashlyticsEnabled)
  }

  @Test
  fun appCrashReporter_sanitizesPiiEmailsUrlsAndCoordinates() {
    val raw = "User user.name@example.com visited https://secret.example/path at 31.2653, 32.3019\nwith note"
    val sanitized = AppCrashReporter.sanitizeDiagnosticText(raw)
    assertFalse("Email must be redacted", sanitized.contains("user.name@example.com"))
    assertFalse("URL must be redacted", sanitized.contains("https://secret.example"))
    assertFalse("Latitude must be redacted", sanitized.contains("31.2653"))
    assertFalse("Longitude must be redacted", sanitized.contains("32.3019"))
    assertTrue(sanitized.contains("[redacted-email]"))
    assertTrue(sanitized.contains("[redacted-url]"))
    assertTrue(sanitized.contains("[redacted-coord]"))
    assertEquals("", AppCrashReporter.sanitizeDiagnosticText("   "))
  }
}
