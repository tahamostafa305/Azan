package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.TravelerCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OngoingCountdownNotificationTest {

  private lateinit var context: Context
  private lateinit var nm: NotificationManager

  private val makkahSettings = UserAppSettings(
    language = AppLanguage.EN,
    calculationMethod = CalculationMethod.MAKKAH,
    ongoingCountdownEnabled = true,
    activeCity = TravelerCity(
      id = "makkah",
      name = "Makkah",
      country = "Saudi Arabia",
      latitude = 21.4225,
      longitude = 39.8262,
      timeZoneId = "Asia/Riyadh",
    ),
  )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    OngoingCountdownNotificationHelper.cancelOngoingNotification(context)
  }

  @Test
  fun updateOngoingNotification_postsChronometerInboxStyleAndQiblaAction() {
    val nowMillis = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
      set(2026, Calendar.NOVEMBER, 14, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    OngoingCountdownNotificationHelper.updateOngoingNotification(
      context = context,
      settings = makkahSettings,
      nowMillis = nowMillis,
    )

    val notification = Shadows.shadowOf(nm)
      .getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID)
    assertNotNull("Expected ongoing countdown notification to be posted", notification)

    // Ongoing & live chronometer countdown
    assertTrue(
      "Notification should be ongoing",
      (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0,
    )
    assertTrue(
      "Notification should enable chronometer",
      notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER),
    )
    assertTrue(
      "Notification should enable countdown chronometer",
      notification.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN),
    )
    assertTrue(
      "Notification target timestamp should be in the future",
      notification.`when` > nowMillis,
    )

    // Expanded InboxStyle with 5 daily Fard prayer lines and next-prayer highlight
    val lines = notification.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
      ?.map { it.toString() }
      .orEmpty()
    assertEquals("Expected 5 Fard prayer summary lines", 5, lines.size)
    assertTrue(lines.any { it.contains("Fajr") })
    assertTrue(lines.any { it.contains("Dhuhr") })
    assertTrue(lines.any { it.contains("Asr") })
    assertTrue(lines.any { it.contains("Maghrib") })
    assertTrue(lines.any { it.contains("Isha") })
    val highlightedLines = lines.filter { it.contains("●") && it.contains("◀") }
    assertEquals("Exactly one upcoming prayer should be highlighted", 1, highlightedLines.size)
    assertTrue("At 10:00 AM, Dhuhr should be highlighted", highlightedLines.first().contains("Dhuhr"))

    // Quick Qibla action
    val actions = notification.actions
    assertNotNull("Expected notification actions", actions)
    assertEquals(1, actions.size)
    val qiblaAction = actions[0]
    assertTrue(
      "Action title should reference Qibla",
      qiblaAction.title.toString().contains("Qibla", ignoreCase = true),
    )
    val savedIntent = Shadows.shadowOf(qiblaAction.actionIntent).savedIntent
    assertEquals(Intent.ACTION_VIEW, savedIntent.action)
    assertEquals(Uri.parse("taha://qibla"), savedIntent.data)
  }

  @Test
  fun cancelOngoingNotification_andDisabledSetting_removeNotification() {
    val nowMillis = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
      set(2026, Calendar.NOVEMBER, 14, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    OngoingCountdownNotificationHelper.updateOngoingNotification(context, makkahSettings, nowMillis)
    assertNotNull(
      Shadows.shadowOf(nm).getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID),
    )

    OngoingCountdownNotificationHelper.cancelOngoingNotification(context)
    assertNull(
      Shadows.shadowOf(nm).getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID),
    )

    // Re-post then verify disabling the setting cancels automatically
    OngoingCountdownNotificationHelper.updateOngoingNotification(context, makkahSettings, nowMillis)
    assertNotNull(
      Shadows.shadowOf(nm).getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID),
    )

    OngoingCountdownNotificationHelper.updateOngoingNotification(
      context = context,
      settings = makkahSettings.copy(ongoingCountdownEnabled = false),
      nowMillis = nowMillis,
    )
    assertNull(
      Shadows.shadowOf(nm).getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID),
    )
  }
}
