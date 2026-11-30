package com.taha.azanquran.location

import android.content.Context
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.diagnostics.AppCrashReporter
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.PrayerNotificationService
import com.taha.azanquran.widget.NoorAzanWidgetProvider
import kotlinx.coroutines.flow.first
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Battery-friendly, Play-policy-compliant travel location auto-updater.
 *
 * Uses ONLY already-cached passive OS locations (never wakes GPS hardware and never requests
 * `ACCESS_BACKGROUND_LOCATION`). When the user has moved >= 25 km from their active city,
 * updates stored prayer coordinates, applies regional calculation method when crossing borders,
 * reschedules all prayer alarms, refreshes home widgets, and notifies the user cleanly.
 */
object TravelLocationAutoUpdater {

  private const val PREFS_NAME = "taha_travel_auto_sync"
  private const val KEY_LAST_CHECK_MILLIS = "last_check_millis"
  private const val MIN_CHECK_INTERVAL_MILLIS = 30L * 60L * 1000L // 30 min throttle
  const val TRAVEL_THRESHOLD_KM = 25.0
  private const val EARTH_RADIUS_KM = 6371.0

  suspend fun checkAndUpdateIfTraveled(
    context: Context,
    forceCheck: Boolean = false,
  ): Boolean {
    val appCtx = context.applicationContext
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val now = System.currentTimeMillis()
    if (!forceCheck) {
      val lastCheck = prefs.getLong(KEY_LAST_CHECK_MILLIS, 0L)
      if (now - lastCheck in 0L until MIN_CHECK_INTERVAL_MILLIS) {
        return false
      }
    }
    prefs.edit().putLong(KEY_LAST_CHECK_MILLIS, now).apply()

    return runCatching {
      val settingsRepo = SettingsRepository(appCtx)
      val settings = settingsRepo.settingsFlow.first()
      if (!settings.autoTravelLocationSyncEnabled || !settings.useGpsLocation) {
        return false
      }

      val locationService = LocationService(appCtx)
      if (!locationService.hasAnyLocationPermission()) {
        return false
      }

      val cached = locationService.fetchPassiveLastKnownCoordinates() ?: return false
      val distanceKm = haversineKm(
        lat1 = settings.activeCity.latitude,
        lng1 = settings.activeCity.longitude,
        lat2 = cached.latitude,
        lng2 = cached.longitude,
      )
      if (distanceKm < TRAVEL_THRESHOLD_KM) {
        return false
      }

      val oldCountry = settings.activeCity.country
      settingsRepo.updateGpsCoordinates(
        lat = cached.latitude,
        lng = cached.longitude,
        cityName = cached.cityName,
        country = cached.country,
      )
      if (cached.country.isNotBlank() && !cached.country.equals(oldCountry, ignoreCase = true)) {
        val recommended = CalculationMethod.recommendedForCountry(cached.country)
        settingsRepo.setCalculationMethod(recommended)
      }

      PrayerNotificationService.scheduleFromStoredSettings(appCtx)
      NoorAzanWidgetProvider.requestUpdate(appCtx)
      AzanNotificationHelper.showTravelCityUpdatedNotification(
        context = appCtx,
        cityName = cached.cityName,
        country = cached.country,
        language = settings.language,
      )
      true
    }.onFailure { err ->
      AppCrashReporter.recordNonFatal(appCtx, "TravelLocationAutoUpdater", err)
    }.getOrDefault(false)
  }

  fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val rLat1 = Math.toRadians(lat1)
    val rLat2 = Math.toRadians(lat2)
    val a = sin(dLat / 2) * sin(dLat / 2) +
      cos(rLat1) * cos(rLat2) * sin(dLng / 2) * sin(dLng / 2)
    val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
    return EARTH_RADIUS_KM * c
  }
}
