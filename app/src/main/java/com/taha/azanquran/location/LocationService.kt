package com.taha.azanquran.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult as GmsLocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.model.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class LocationCoordinates(
  val latitude: Double,
  val longitude: Double,
  val accuracyMeters: Float,
  val cityName: String,
  val country: String,
  val timeZoneId: String = TimeZone.getDefault().id,
  val isHighAccuracy: Boolean,
  val fetchedAtMillis: Long = System.currentTimeMillis(),
)

sealed interface LocationFetchResult {
  data class Success(val coordinates: LocationCoordinates) : LocationFetchResult
  data object PermissionDenied : LocationFetchResult
  data object LocationDisabled : LocationFetchResult
  data class Unavailable(val reason: String? = null) : LocationFetchResult
}

/**
 * Dual-engine LocationService backed by Google Play Services [FusedLocationProviderClient]
 * with automatic fallback to the native Android [LocationManager] on Play-Services-free devices
 * (e.g., Huawei, AOSP, GrapheneOS, Fire OS) or when GMS location fails.
 */
class LocationService internal constructor(
  private val context: Context,
  private val fusedClient: FusedLocationProviderClient?,
  private val isPlayServicesAvailable: () -> Boolean,
) {

  constructor(context: Context) : this(
    context = context,
    fusedClient = Companion.safeFusedClient(context),
    isPlayServicesAvailable = { Companion.checkPlayServicesAvailable(context) },
  )

  constructor(
    context: Context,
    fusedClient: FusedLocationProviderClient,
  ) : this(
    context = context,
    fusedClient = fusedClient,
    isPlayServicesAvailable = { true },
  )

  fun hasFineLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED

  fun hasCoarseLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED

  fun hasAnyLocationPermission(): Boolean =
    hasFineLocationPermission() || hasCoarseLocationPermission()

  fun isDeviceLocationEnabled(): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      lm.isLocationEnabled
    } else {
      @Suppress("DEPRECATION")
      lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
  }

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentCoordinates(): LocationFetchResult {
    val fineGranted = hasFineLocationPermission()
    val coarseGranted = hasCoarseLocationPermission()
    if (!fineGranted && !coarseGranted) {
      return LocationFetchResult.PermissionDenied
    }

    val priority = if (fineGranted) {
      Priority.PRIORITY_HIGH_ACCURACY
    } else {
      Priority.PRIORITY_BALANCED_POWER_ACCURACY
    }

    val locationEnabled = isDeviceLocationEnabled()
    var lastError: Exception? = null
    var location: Location? = null

    if (isPlayServicesAvailable() && fusedClient != null) {
      try {
        location = fetchFromFusedClient(fusedClient, priority, locationEnabled)
      } catch (e: SecurityException) {
        return LocationFetchResult.PermissionDenied
      } catch (e: Exception) {
        lastError = e
      }
    }

    if (location == null) {
      try {
        location = fetchFromPlatformLocationManager(fineGranted, locationEnabled)
      } catch (e: SecurityException) {
        return LocationFetchResult.PermissionDenied
      } catch (e: Exception) {
        if (lastError == null) lastError = e
      }
    }

    if (location == null) {
      return if (!locationEnabled) {
        LocationFetchResult.LocationDisabled
      } else {
        LocationFetchResult.Unavailable(lastError?.localizedMessage ?: "Unable to obtain GPS fix")
      }
    }

    val (city, country) = reverseGeocode(location.latitude, location.longitude)
    return LocationFetchResult.Success(
      LocationCoordinates(
        latitude = location.latitude,
        longitude = location.longitude,
        accuracyMeters = if (location.hasAccuracy()) location.accuracy else 0f,
        cityName = city,
        country = country,
        timeZoneId = TimeZone.getDefault().id,
        isHighAccuracy = fineGranted,
        fetchedAtMillis = location.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
      )
    )
  }

  /**
   * Reads only the OS-cached passive last known location (never activates GPS radio),
   * suitable for zero-battery travel city detection.
   */
  @SuppressLint("MissingPermission")
  suspend fun fetchPassiveLastKnownCoordinates(): LocationCoordinates? {
    if (!hasAnyLocationPermission()) return null
    val fineGranted = hasFineLocationPermission()
    var location: Location? = null

    val client = fusedClient
    if (isPlayServicesAvailable() && client != null) {
      location = runCatching { awaitTask(client.lastLocation) }.getOrNull()
    }
    if (location == null) {
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
      if (lm != null) {
        val providers = buildList {
          add(LocationManager.PASSIVE_PROVIDER)
          add(LocationManager.NETWORK_PROVIDER)
          if (fineGranted) add(LocationManager.GPS_PROVIDER)
        }
        val candidates = providers.mapNotNull { provider ->
          runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }
        location = selectBestLocation(candidates)
      }
    }
    val resolved = location ?: return null
    val (city, country) = reverseGeocode(resolved.latitude, resolved.longitude)
    return LocationCoordinates(
      latitude = resolved.latitude,
      longitude = resolved.longitude,
      accuracyMeters = if (resolved.hasAccuracy()) resolved.accuracy else 0f,
      cityName = city,
      country = country,
      timeZoneId = TimeZone.getDefault().id,
      isHighAccuracy = fineGranted,
      fetchedAtMillis = resolved.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
    )
  }

  @SuppressLint("MissingPermission")
  private suspend fun fetchFromFusedClient(
    client: FusedLocationProviderClient,
    priority: Int,
    locationEnabled: Boolean,
  ): Location? {
    val cancellationToken = CancellationTokenSource()
    val request = CurrentLocationRequest.Builder()
      .setPriority(priority)
      .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
      .setMaxUpdateAgeMillis(MAX_CACHED_AGE_MS)
      .setDurationMillis(CURRENT_LOCATION_TIMEOUT_MS)
      .build()

    var location: Location? = awaitTask(
      client.getCurrentLocation(request, cancellationToken.token),
      cancellationToken,
    )

    if (location == null) {
      location = awaitTask(client.lastLocation)
    }

    // Indoors on Wi-Fi / 4G, HIGH_ACCURACY satellite fix frequently returns null.
    // Immediately fall back to BALANCED_POWER_ACCURACY (Wi-Fi + Cell) which resolves in <1s.
    if (location == null && locationEnabled && priority == Priority.PRIORITY_HIGH_ACCURACY) {
      val balancedToken = CancellationTokenSource()
      val balancedRequest = CurrentLocationRequest.Builder()
        .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
        .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
        .setMaxUpdateAgeMillis(MAX_CACHED_AGE_MS)
        .setDurationMillis(CURRENT_LOCATION_TIMEOUT_MS)
        .build()
      location = runCatching {
        awaitTask(client.getCurrentLocation(balancedRequest, balancedToken.token), balancedToken)
      }.getOrNull()
    }

    if (location == null && locationEnabled) {
      location = requestSingleFreshLocation(client, Priority.PRIORITY_BALANCED_POWER_ACCURACY)
        ?: if (priority == Priority.PRIORITY_HIGH_ACCURACY) {
          requestSingleFreshLocation(client, priority)
        } else {
          null
        }
    }

    return location
  }

  @SuppressLint("MissingPermission")
  private suspend fun fetchFromPlatformLocationManager(
    fineGranted: Boolean,
    locationEnabled: Boolean,
  ): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = buildList {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(LocationManager.FUSED_PROVIDER)
      }
      add(LocationManager.NETWORK_PROVIDER)
      if (fineGranted) add(LocationManager.GPS_PROVIDER)
      add(LocationManager.PASSIVE_PROVIDER)
    }

    // 1. Check freshest cached fix from platform providers first if recent, otherwise keep as fallback
    val lastKnownCandidates = providers.mapNotNull { provider ->
      runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
    }
    val bestCached = selectBestLocation(lastKnownCandidates)
    val now = System.currentTimeMillis()
    if (bestCached != null && bestCached.time > 0L && (now - bestCached.time) <= MAX_CACHED_AGE_MS) {
      return bestCached
    }

    // 2. Request a current fix via LocationManagerCompat on enabled active providers (Fused/Network before GPS for fast indoor lock)
    if (locationEnabled) {
      val activeProviders = providers.filter { provider ->
        provider != LocationManager.PASSIVE_PROVIDER &&
          runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
      }
      for (provider in activeProviders) {
        val fresh = requestPlatformCurrentLocation(lm, provider)
        if (fresh != null) return fresh
      }
    }

    return bestCached
  }

  @SuppressLint("MissingPermission")
  private suspend fun requestPlatformCurrentLocation(
    lm: LocationManager,
    provider: String,
  ): Location? {
    return withTimeoutOrNull(PLATFORM_LOCATION_TIMEOUT_MS) {
      suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        try {
          LocationManagerCompat.getCurrentLocation(
            lm,
            provider,
            signal,
            ContextCompat.getMainExecutor(context),
          ) { loc ->
            if (cont.isActive) cont.resume(loc)
          }
        } catch (_: Exception) {
          if (cont.isActive) cont.resume(null)
        }
      }
    }
  }

  private fun selectBestLocation(candidates: List<Location>): Location? {
    return candidates.maxWithOrNull(
      compareBy<Location> { it.time }.thenBy { if (it.hasAccuracy()) -it.accuracy else -Float.MAX_VALUE }
    )
  }

  @SuppressLint("MissingPermission")
  fun observeLocationUpdates(intervalMillis: Long = 60_000L): Flow<LocationCoordinates> = callbackFlow {
    if (!hasAnyLocationPermission()) {
      close()
      return@callbackFlow
    }
    val fineGranted = hasFineLocationPermission()
    val client = if (isPlayServicesAvailable()) fusedClient else null

    if (client != null) {
      val priority = if (fineGranted) {
        Priority.PRIORITY_HIGH_ACCURACY
      } else {
        Priority.PRIORITY_BALANCED_POWER_ACCURACY
      }

      val request = LocationRequest.Builder(priority, intervalMillis)
        .setMinUpdateIntervalMillis((intervalMillis / 2).coerceAtLeast(5_000L))
        .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
        .build()

      val callback = object : LocationCallback() {
        override fun onLocationResult(result: GmsLocationResult) {
          val loc = result.lastLocation ?: return
          trySend(loc.toCoordinates(fineGranted))
        }
      }

      val gmsStarted = runCatching {
        client.requestLocationUpdates(request, callback, Looper.getMainLooper())
      }.isSuccess

      if (gmsStarted) {
        awaitClose {
          runCatching { client.removeLocationUpdates(callback) }
        }
        return@callbackFlow
      }
    }

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
      close()
      return@callbackFlow
    }

    val provider = if (fineGranted && runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
      LocationManager.GPS_PROVIDER
    } else if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
      LocationManager.NETWORK_PROVIDER
    } else {
      null
    }

    if (provider == null) {
      close()
      return@callbackFlow
    }

    val listener = object : LocationListener {
      override fun onLocationChanged(loc: Location) {
        trySend(loc.toCoordinates(fineGranted))
      }

      @Deprecated("Deprecated in Java")
      override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    runCatching {
      lm.requestLocationUpdates(
        provider,
        intervalMillis,
        50f,
        listener,
        Looper.getMainLooper(),
      )
    }

    awaitClose {
      runCatching { lm.removeUpdates(listener) }
    }
  }

  private fun Location.toCoordinates(fineGranted: Boolean): LocationCoordinates =
    LocationCoordinates(
      latitude = latitude,
      longitude = longitude,
      accuracyMeters = if (hasAccuracy()) accuracy else 0f,
      cityName = "Current Location",
      country = "",
      timeZoneId = TimeZone.getDefault().id,
      isHighAccuracy = fineGranted,
      fetchedAtMillis = time.takeIf { it > 0L } ?: System.currentTimeMillis(),
    )

  @SuppressLint("MissingPermission")
  private suspend fun requestSingleFreshLocation(
    client: FusedLocationProviderClient,
    priority: Int,
  ): Location? {
    return withTimeoutOrNull(SINGLE_UPDATE_TIMEOUT_MS) {
      suspendCancellableCoroutine { cont ->
        val request = LocationRequest.Builder(priority, 1_000L)
          .setMaxUpdates(1)
          .setDurationMillis(SINGLE_UPDATE_TIMEOUT_MS)
          .build()

        val callback = object : LocationCallback() {
          override fun onLocationResult(result: GmsLocationResult) {
            client.removeLocationUpdates(this)
            if (cont.isActive) cont.resume(result.lastLocation)
          }
        }

        cont.invokeOnCancellation {
          client.removeLocationUpdates(callback)
        }

        client.requestLocationUpdates(request, callback, Looper.getMainLooper())
          .addOnFailureListener {
            client.removeLocationUpdates(callback)
            if (cont.isActive) cont.resume(null)
          }
      }
    }
  }

  suspend fun reverseGeocode(lat: Double, lng: Double): Pair<String, String> =
    withContext(Dispatchers.IO) {
      try {
        if (!Geocoder.isPresent()) return@withContext "Current Location" to ""
        val appLanguage = runCatching {
          SettingsRepository(context).settingsFlow.first().language
        }.getOrDefault(AppLanguage.AR)
        val localesToTry = geocodeLocales(appLanguage, Locale.getDefault())
        for (locale in localesToTry) {
          val resolved = reverseGeocodeWithLocale(lat, lng, locale)
          if (resolved != null && resolved.first != "Current Location") {
            return@withContext resolved
          }
        }
        "Current Location" to ""
      } catch (_: Exception) {
        "Current Location" to ""
      }
    }

  private suspend fun reverseGeocodeWithLocale(
    lat: Double,
    lng: Double,
    locale: Locale,
  ): Pair<String, String>? {
    val geocoder = Geocoder(context, locale)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      withTimeoutOrNull(GEOCODE_TIMEOUT_MS) {
        suspendCancellableCoroutine { cont ->
          runCatching {
            geocoder.getFromLocation(lat, lng, 1) { addresses ->
              val addr = addresses.firstOrNull()
              val city = addr?.locality?.takeIf { it.isNotBlank() }
                ?: addr?.subAdminArea?.takeIf { it.isNotBlank() }
                ?: addr?.adminArea?.takeIf { it.isNotBlank() }
                ?: addr?.subLocality?.takeIf { it.isNotBlank() }
                ?: "Current Location"
              val country = addr?.countryName?.takeIf { it.isNotBlank() } ?: ""
              if (cont.isActive) cont.resume(city to country)
            }
          }.onFailure {
            if (cont.isActive) cont.resume(null)
          }
        }
      }
    } else {
      runCatching {
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(lat, lng, 1)
        val addr = addresses?.firstOrNull() ?: return null
        val city = addr.locality?.takeIf { it.isNotBlank() }
          ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
          ?: addr.adminArea?.takeIf { it.isNotBlank() }
          ?: addr.subLocality?.takeIf { it.isNotBlank() }
          ?: "Current Location"
        val country = addr.countryName?.takeIf { it.isNotBlank() } ?: ""
        city to country
      }.getOrNull()
    }
  }

  private suspend fun awaitTask(
    task: Task<Location>,
    cancellationTokenSource: CancellationTokenSource? = null,
  ): Location? = suspendCancellableCoroutine { cont ->
    if (cancellationTokenSource != null) {
      cont.invokeOnCancellation { cancellationTokenSource.cancel() }
    }
    task.addOnSuccessListener(DIRECT_EXECUTOR) { result ->
      if (cont.isActive) cont.resume(result)
    }.addOnFailureListener(DIRECT_EXECUTOR) { e ->
      if (cont.isActive) cont.resumeWithException(e)
    }.addOnCanceledListener(DIRECT_EXECUTOR) {
      if (cont.isActive) cont.cancel()
    }
  }

  companion object {
    private const val MAX_CACHED_AGE_MS = 5 * 60_000L
    private const val CURRENT_LOCATION_TIMEOUT_MS = 10_000L
    private const val SINGLE_UPDATE_TIMEOUT_MS = 8_000L
    private const val PLATFORM_LOCATION_TIMEOUT_MS = 6_000L
    private const val GEOCODE_TIMEOUT_MS = 6_000L
    private val DIRECT_EXECUTOR = Executor { runnable -> runnable.run() }

    fun safeFusedClient(context: Context): FusedLocationProviderClient? =
      try {
        LocationServices.getFusedLocationProviderClient(context)
      } catch (_: Throwable) {
        null
      }

    fun checkPlayServicesAvailable(context: Context): Boolean = try {
      GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    } catch (_: Throwable) {
      false
    }
  }
}

internal fun geocodeLocales(
  appLanguage: AppLanguage,
  systemLocale: Locale,
): List<Locale> = buildList {
  val seenLanguages = mutableSetOf<String>()
  listOf(Locale.forLanguageTag(appLanguage.code), systemLocale, Locale.US).forEach { locale ->
    if (seenLanguages.add(locale.language.lowercase(Locale.ROOT))) {
      add(locale)
    }
  }
}

internal fun needsCityRelocalization(
  name: String,
  language: AppLanguage,
): Boolean {
  val hasArabic = name.any { it in '\u0600'..'\u06FF' }
  return when (language) {
    AppLanguage.AR -> name.isNotBlank() && !hasArabic && name.any { it.isLetter() }
    AppLanguage.EN -> hasArabic
    else -> false
  }
}
