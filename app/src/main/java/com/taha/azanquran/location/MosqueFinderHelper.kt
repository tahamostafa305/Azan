package com.taha.azanquran.location

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import java.util.Locale

/**
 * Helper to launch external map or navigation intents for nearby mosques or specific mosque coordinates.
 */
object MosqueFinderHelper {

  fun buildMosqueSearchIntents(
    context: Context,
    latitude: Double,
    longitude: Double,
    cityName: String = "",
  ): List<Intent> {
    val addNewTask = context !is Activity
    fun Intent.withSafeFlags(): Intent = apply {
      if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val latStr = String.format(Locale.US, "%.6f", latitude)
    val lngStr = String.format(Locale.US, "%.6f", longitude)
    val labelQuery = if (cityName.isNotBlank()) "mosque $cityName" else "mosque"

    val geoUri = "geo:$latStr,$lngStr?q=${Uri.encode("mosque")}".toUri()
    val googleMapsWebUri =
      "https://www.google.com/maps/search/mosque/@$latStr,$lngStr,15z".toUri()
    val osmUri =
      "https://www.openstreetmap.org/search?query=${Uri.encode(labelQuery)}#map=15/$latStr/$lngStr".toUri()

    return listOf(
      Intent(Intent.ACTION_VIEW, geoUri).withSafeFlags(),
      Intent(Intent.ACTION_VIEW, googleMapsWebUri).withSafeFlags(),
      Intent(Intent.ACTION_VIEW, osmUri).withSafeFlags(),
    )
  }

  fun buildMosqueDirectionsIntents(
    context: Context,
    latitude: Double,
    longitude: Double,
    mosqueName: String = "",
  ): List<Intent> {
    val addNewTask = context !is Activity
    fun Intent.withSafeFlags(): Intent = apply {
      if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val latStr = String.format(Locale.US, "%.6f", latitude)
    val lngStr = String.format(Locale.US, "%.6f", longitude)
    val label = mosqueName.trim().ifBlank { "Mosque" }

    val geoPinUri = "geo:$latStr,$lngStr?q=$latStr,$lngStr(${Uri.encode(label)})".toUri()
    val googleNavUri = "google.navigation:q=$latStr,$lngStr".toUri()
    val googleDirWebUri =
      "https://www.google.com/maps/dir/?api=1&destination=$latStr,$lngStr".toUri()
    val osmDirUri =
      "https://www.openstreetmap.org/directions?to=$latStr,$lngStr#map=16/$latStr/$lngStr".toUri()

    return listOf(
      Intent(Intent.ACTION_VIEW, geoPinUri).withSafeFlags(),
      Intent(Intent.ACTION_VIEW, googleNavUri).withSafeFlags(),
      Intent(Intent.ACTION_VIEW, googleDirWebUri).withSafeFlags(),
      Intent(Intent.ACTION_VIEW, osmDirUri).withSafeFlags(),
    )
  }

  fun openNearbyMosques(
    context: Context,
    latitude: Double,
    longitude: Double,
    cityName: String = "",
  ): Boolean {
    val candidates = buildMosqueSearchIntents(context, latitude, longitude, cityName)
    return tryLaunchAnyIntent(context, candidates)
  }

  fun openMosqueDirections(
    context: Context,
    latitude: Double,
    longitude: Double,
    mosqueName: String = "",
  ): Boolean {
    val candidates = buildMosqueDirectionsIntents(context, latitude, longitude, mosqueName)
    return tryLaunchAnyIntent(context, candidates)
  }

  private fun tryLaunchAnyIntent(context: Context, candidates: List<Intent>): Boolean {
    val pm = context.packageManager
    // Pass 1: Prefer explicit resolvable handlers (geo map app first, then browser)
    for (intent in candidates) {
      val canResolve = runCatching { intent.resolveActivity(pm) != null }.getOrDefault(false)
      if (canResolve) {
        val started = runCatching { context.startActivity(intent) }.isSuccess
        if (started) return true
      }
    }
    // Pass 2: Fallback direct launch attempt in case package visibility hid an implicit handler
    for (intent in candidates) {
      val started = runCatching { context.startActivity(intent) }.isSuccess
      if (started) return true
    }
    return false
  }
}
