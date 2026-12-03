package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.TravelerCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
  fun formatDisplayTime_formatsArabicMeridiemCleanlyWithoutAmPmMixing() {
    assertEquals("2:29 م", OngoingCountdownNotificationHelper.formatDisplayTime("02:29 PM", AppLanguage.AR))
    assertEquals("5:10 ص", OngoingCountdownNotificationHelper.formatDisplayTime("05:10 AM", AppLanguage.AR))
    assertEquals("14:29", OngoingCountdownNotificationHelper.formatDisplayTime("14:29", AppLanguage.AR))
    assertEquals("02:29 PM", OngoingCountdownNotificationHelper.formatDisplayTime("02:29 PM", AppLanguage.EN))
  }

  @Test
  fun updateOngoingNotification_postsSimpleNextPrayerCountdownOnly() {
    val nowMillis = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
      set(2026, Calendar.NOVEMBER, 14, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    OngoingCountdownNotificationHelper.updateOngoingNotification(
      context = context,
      settings = makkahSettings.copy(language = AppLanguage.AR),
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
    assertEquals(OngoingCountdownNotificationHelper.CHANNEL_ONGOING_COUNTDOWN, notification.channelId)

    // Simple v3.1.1 layout: no expanded InboxStyle lines, no action buttons, Arabic ص/م time
    assertNull(
      "Should not attach InboxStyle lines",
      notification.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES),
    )
    assertTrue(
      "Should not attach extra action buttons",
      notification.actions == null || notification.actions.isEmpty(),
    )
    val title = notification.extras.getString(Notification.EXTRA_TITLE).orEmpty()
    assertTrue("Expected Arabic brand & prayer title, got: $title", title.startsWith("طه أذان •"))
    assertFalse("Arabic title must not contain raw AM/PM: $title", title.contains("AM") || title.contains("PM"))
    assertTrue("Arabic title should use ص or م: $title", title.contains("م") || title.contains("ص"))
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
