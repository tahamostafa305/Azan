package com.taha.azanquran.location

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocationServiceTest {

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun fetchCurrentCoordinates_withoutPermissions_returnsPermissionDenied() = runBlocking {
    val shadowApp = Shadows.shadowOf(app)
    shadowApp.denyPermissions(
      Manifest.permission.ACCESS_FINE_LOCATION,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    )
    val client = fakeFusedClient(currentLocation = null, lastLocation = null)
    val service = LocationService(app, client)

    val result = service.fetchCurrentCoordinates()
    assertTrue(result is LocationFetchResult.PermissionDenied)
  }

  @Test
  fun fetchCurrentCoordinates_withFinePermission_usesHighAccuracyAndReturnsCoordinates() = runBlocking {
    val shadowApp = Shadows.shadowOf(app)
    shadowApp.grantPermissions(
      Manifest.permission.ACCESS_FINE_LOCATION,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    val capturedRequests = mutableListOf<CurrentLocationRequest>()
    val makkahFix = Location(LocationManager.GPS_PROVIDER).apply {
      latitude = 21.4225
      longitude = 39.8262
      accuracy = 8.5f
      time = System.currentTimeMillis()
    }

    val client = fakeFusedClient(
      currentLocation = makkahFix,
      lastLocation = null,
      onCurrentLocationRequest = { capturedRequests.add(it) },
    )
    val service = LocationService(app, client)

    val result = service.fetchCurrentCoordinates()
    assertTrue("Expected Success, got $result", result is LocationFetchResult.Success)
    val coords = (result as LocationFetchResult.Success).coordinates
    assertEquals(21.4225, coords.latitude, 0.0001)
    assertEquals(39.8262, coords.longitude, 0.0001)
    assertEquals(8.5f, coords.accuracyMeters, 0.01f)
    assertTrue(coords.isHighAccuracy)
    assertEquals(Priority.PRIORITY_HIGH_ACCURACY, capturedRequests.single().priority)
  }

  @Test
  fun fetchCurrentCoordinates_withCoarseOnly_fallsBackToLastLocationAndBalancedPriority() = runBlocking {
    val shadowApp = Shadows.shadowOf(app)
    shadowApp.denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
    shadowApp.grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)

    val capturedRequests = mutableListOf<CurrentLocationRequest>()
    val londonFix = Location(LocationManager.NETWORK_PROVIDER).apply {
      latitude = 51.5074
      longitude = -0.1278
      accuracy = 150f
      time = System.currentTimeMillis()
    }

    val client = fakeFusedClient(
      currentLocation = null,
      lastLocation = londonFix,
      onCurrentLocationRequest = { capturedRequests.add(it) },
    )
    val service = LocationService(app, client)

    val result = service.fetchCurrentCoordinates()
    assertTrue("Expected Success, got $result", result is LocationFetchResult.Success)
    val coords = (result as LocationFetchResult.Success).coordinates
    assertEquals(51.5074, coords.latitude, 0.0001)
    assertEquals(-0.1278, coords.longitude, 0.0001)
    assertFalse(coords.isHighAccuracy)
    assertEquals(Priority.PRIORITY_BALANCED_POWER_ACCURACY, capturedRequests.single().priority)
  }

  @Test
  fun fetchCurrentCoordinates_withoutPlayServices_fallsBackToPlatformLocationManager() = runBlocking {
    val shadowApp = Shadows.shadowOf(app)
    shadowApp.grantPermissions(
      Manifest.permission.ACCESS_FINE_LOCATION,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    val lm = app.getSystemService(android.content.Context.LOCATION_SERVICE) as LocationManager
    val shadowLm = Shadows.shadowOf(lm)
    shadowLm.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
    val alexandriaFix = Location(LocationManager.GPS_PROVIDER).apply {
      latitude = 31.2001
      longitude = 29.9187
      accuracy = 12.0f
      time = System.currentTimeMillis()
    }
    @Suppress("DEPRECATION")
    shadowLm.setLastKnownLocation(LocationManager.GPS_PROVIDER, alexandriaFix)

    val service = LocationService(
      context = app,
      fusedClient = null,
      isPlayServicesAvailable = { false },
    )

    val result = service.fetchCurrentCoordinates()
    assertTrue("Expected native LocationManager fallback Success, got $result", result is LocationFetchResult.Success)
    val coords = (result as LocationFetchResult.Success).coordinates
    assertEquals(31.2001, coords.latitude, 0.0001)
    assertEquals(29.9187, coords.longitude, 0.0001)
    assertEquals(12.0f, coords.accuracyMeters, 0.01f)
  }

  private fun fakeFusedClient(
    currentLocation: Location?,
    lastLocation: Location?,
    onCurrentLocationRequest: (CurrentLocationRequest) -> Unit = {},
  ): FusedLocationProviderClient {
    return Proxy.newProxyInstance(
      FusedLocationProviderClient::class.java.classLoader,
      arrayOf(FusedLocationProviderClient::class.java),
    ) { _, method, args ->
      when (method.name) {
        "getCurrentLocation" -> {
          val firstArg = args?.firstOrNull()
          if (firstArg is CurrentLocationRequest) {
            onCurrentLocationRequest(firstArg)
          }
          Tasks.forResult(currentLocation)
        }
        "getLastLocation" -> Tasks.forResult(lastLocation)
        "removeLocationUpdates" -> Tasks.forResult(null)
        else -> throw UnsupportedOperationException("Unexpected call: ${method.name}")
      }
    } as FusedLocationProviderClient
  }
}
