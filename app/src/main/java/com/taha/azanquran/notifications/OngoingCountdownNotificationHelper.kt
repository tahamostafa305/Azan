package com.taha.azanquran.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
  private const val QIBLA_ACTION_REQUEST_CODE = 2902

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
    val title = "$appBrand • $prayerLabel (${nextEntry.formattedTime})"
    val subtitle = if (settings.language == AppLanguage.AR || settings.language == AppLanguage.UR) {
      "${settings.activeCity.name} • ${today.hijriDate}"
    } else {
      "${settings.activeCity.name} • ${today.hijriDate}"
    }

    val openIntent = PendingIntent.getActivity(
      context,
      2901,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val qiblaPendingIntent = PendingIntent.getActivity(
      context,
      QIBLA_ACTION_REQUEST_CODE,
      Intent(Intent.ACTION_VIEW, Uri.parse("taha://qibla")).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val inboxStyle = NotificationCompat.InboxStyle()
      .setBigContentTitle(title)
      .setSummaryText(subtitle)
    today.entries
      .filter { it.prayer.isFard }
      .forEach { entry ->
        val label = strings.prayerLabel(entry.prayer)
        val line = if (entry.prayer == nextEntry.prayer) {
          "● $label — ${entry.formattedTime} ◀"
        } else {
          "○ $label — ${entry.formattedTime}"
        }
        inboxStyle.addLine(line)
      }

    val wearableExtender = NotificationCompat.WearableExtender()
      .setBridgeTag("taha_ongoing_countdown")

    val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING_COUNTDOWN)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setStyle(inboxStyle)
      .setWhen(nextEntry.epochMillis)
      .setUsesChronometer(true)
      .setChronometerCountDown(true)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .setContentIntent(openIntent)
      .addAction(R.drawable.ic_launcher_foreground, strings.navQibla, qiblaPendingIntent)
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
