package com.taha.azanquran.location

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.taha.azanquran.R
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.SavedMosqueEntity
import com.taha.azanquran.notifications.AutoSilentDndManager
import com.taha.azanquran.notifications.AzanNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Proximity utility to detect whether the user is currently inside (within 50 meters of)
 * any saved mosque and automatically silence the ringer when prayer time arrives.
 */
object MosqueProximityChecker {

  const val DEFAULT_MOSQUE_RADIUS_METERS = 50f
  private const val MOSQUE_SILENT_NOTIFICATION_ID = 2945

  /**
   * Returns true if [userLocation] is within [radiusMeters] (default 50 m) of any mosque in [savedMosques].
   */
  fun checkIfInsideMosque(
    userLocation: Location,
    savedMosques: List<SavedMosqueEntity>,
    radiusMeters: Float = DEFAULT_MOSQUE_RADIUS_METERS,
  ): Boolean {
    for (mosque in savedMosques) {
      val lat = mosque.latitude ?: continue
      val lng = mosque.longitude ?: continue
      if (lat == 0.0 && lng == 0.0) continue
      val mosqueLocation = Location("saved_mosque").apply {
        latitude = lat
        longitude = lng
      }
      if (userLocation.distanceTo(mosqueLocation) < radiusMeters) {
        return true
      }
    }
    return false
  }

  /**
   * Finds the nearest saved mosque within [radiusMeters], or null if the user is outside all saved mosques.
   */
  fun findCurrentMosque(
    userLocation: Location,
    savedMosques: List<SavedMosqueEntity>,
    radiusMeters: Float = DEFAULT_MOSQUE_RADIUS_METERS,
  ): SavedMosqueEntity? {
    var bestMosque: SavedMosqueEntity? = null
    var bestDistance = Float.MAX_VALUE
    for (mosque in savedMosques) {
      val lat = mosque.latitude ?: continue
      val lng = mosque.longitude ?: continue
      if (lat == 0.0 && lng == 0.0) continue
      val mosqueLocation = Location("saved_mosque").apply {
        latitude = lat
        longitude = lng
      }
      val dist = userLocation.distanceTo(mosqueLocation)
      if (dist < radiusMeters && dist < bestDistance) {
        bestDistance = dist
        bestMosque = mosque
      }
    }
    return bestMosque
  }

  /**
   * Invoked when prayer time arrives: checks if [location] is inside any saved mosque (< 50 m).
   * If so, safely silences the ringer (respecting DND policy access on Android 7+), schedules
   * automatic ringer restoration, and notifies the user.
   *
   * Returns true if the user was inside a saved mosque and silent mode was activated.
   */
  suspend fun onPrayerTimeDetected(
    context: Context,
    location: Location,
    durationMinutes: Int = 20,
  ): Boolean = withContext(Dispatchers.IO) {
    val db = NoorAzanDatabase.getInstance(context.applicationContext)
    val mosques = db.islamicToolsDao().getSavedMosquesOnce()
    val matchedMosque = findCurrentMosque(location, mosques) ?: return@withContext false

    val hasPolicyAccess = AutoSilentDndManager.hasNotificationPolicyAccess(context)
    AutoSilentDndManager.activatePrayerSilentMode(
      context = context,
      durationMinutes = durationMinutes,
      preferDndSilent = hasPolicyAccess,
    )

    postMosqueSilentNotification(context, matchedMosque.name, durationMinutes)
    true
  }

  /**
   * Zero-battery passive check using the last known cached system location (never wakes GPS).
   */
  suspend fun checkPassiveLocationOnPrayerTime(
    context: Context,
    durationMinutes: Int = 20,
  ): Boolean {
    val hasFine = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return false

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    val lastLocation = runCatching {
      @Suppress("MissingPermission")
      lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
    }.getOrNull() ?: return false

    return onPrayerTimeDetected(context, lastLocation, durationMinutes)
  }

  private fun postMosqueSilentNotification(
    context: Context,
    mosqueName: String,
    durationMinutes: Int,
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
      PackageManager.PERMISSION_GRANTED
    ) {
      return
    }
    AzanNotificationHelper.ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val body = "تم تفعيل الوضع الصامت تلقائياً لوجودك داخل $mosqueName لمدة $durationMinutes دقيقة."
    val notification = NotificationCompat.Builder(context, AzanNotificationHelper.CHANNEL_SPIRITUAL)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("وضع المسجد الصامت نشط")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setSilent(true)
      .setAutoCancel(true)
      .build()
    runCatching { nm.notify(MOSQUE_SILENT_NOTIFICATION_ID, notification) }
  }
}
