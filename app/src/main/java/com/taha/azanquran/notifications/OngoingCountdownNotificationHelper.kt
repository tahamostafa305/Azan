package com.taha.azanquran.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.stringsFor

/**
 * Manages the optional persistent ongoing status-bar countdown notification ("Sticky Bar")
 * showing the upcoming prayer, scheduled time, and live countdown chronometer.
 */
object OngoingCountdownNotificationHelper {

  const val CHANNEL_ONGOING_COUNTDOWN = "yaqeen_ongoing_countdown"
  const val ONGOING_NOTIFICATION_ID = 2901

  private val TWELVE_HOUR_REGEX = Regex("""^0?(\d{1,2}:\d{2})\s*(AM|PM)$""", RegexOption.IGNORE_CASE)

  internal fun formatDisplayTime(formattedTime: String, language: AppLanguage): String {
    val trimmed = formattedTime.trim()
    if (language != AppLanguage.AR && language != AppLanguage.UR) return trimmed
    val match = TWELVE_HOUR_REGEX.matchEntire(trimmed) ?: return trimmed
    val hhMm = match.groupValues[1]
    val meridiem = if (match.groupValues[2].equals("PM", ignoreCase = true)) "م" else "ص"
    return "$hhMm $meridiem"
  }

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channel = NotificationChannel(
      CHANNEL_ONGOING_COUNTDOWN,
      "Live Prayer Countdown Bar",
      NotificationManager.IMPORTANCE_LOW,
    ).apply {
      description = "Persistent status bar countdown to the next prayer"
      setSound(null, null)
      enableVibration(false)
      setShowBadge(false)
    }
    nm.createNotificationChannel(channel)
  }

  fun updateOngoingNotification(
    context: Context,
    settings: UserAppSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    if (!settings.ongoingCountdownEnabled) {
      cancelOngoingNotification(context)
      return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
      PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    ensureChannel(context)
    val (today, nextEntry) = PrayerTimesCalculator.findNextFardPrayer(settings, nowMillis)

    val strings = stringsFor(settings.language)
    val prayerLabel = strings.prayerLabel(nextEntry.prayer)
    val appBrand = strings.appName
    val displayTime = formatDisplayTime(nextEntry.formattedTime, settings.language)
    val title = "$appBrand • $prayerLabel ($displayTime)"
    val subtitle = "${settings.activeCity.name} • ${today.hijriDate}"

    val openIntent = PendingIntent.getActivity(
      context,
      2901,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val wearableExtender = NotificationCompat.WearableExtender()
      .setBridgeTag("taha_ongoing_countdown")

    val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING_COUNTDOWN)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setWhen(nextEntry.epochMillis)
      .setUsesChronometer(true)
      .setChronometerCountDown(true)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .setContentIntent(openIntent)
      .extend(wearableExtender)
      .build()

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    runCatching { nm.notify(ONGOING_NOTIFICATION_ID, notification) }
  }

  fun cancelOngoingNotification(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    runCatching { nm.cancel(ONGOING_NOTIFICATION_ID) }
  }
}
