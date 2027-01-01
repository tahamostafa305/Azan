package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IqamaLateGuardTest {

  private lateinit var context: Context
  private lateinit var notificationManager: NotificationManager

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.cancelAll()
    context.getSharedPreferences("taha_notification_schedule_registry", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @Test
  fun iqamahTenMinutesLate_isRejectedByGuardAndPostsNoNotification() {
    val now = System.currentTimeMillis()
    val triggerTenMinAgo = now - (10L * 60_000L)
    val slotKey = PrayerNotificationService.prayerSlotKey(PrayerName.DHUHR, PrayerAlertStage.IQAMAH_15_MIN)
    PrayerNotificationService.recordScheduledSlot(context, slotKey, triggerTenMinAgo)

    assertTrue(PrayerNotificationService.isIqamahAlertTooLate(triggerTenMinAgo, nowMillis = now))
    assertFalse(
      PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = slotKey,
        kind = PrayerNotificationService.ScheduleSlotKind.IQAMAH,
        triggerAtMillis = triggerTenMinAgo,
        nowMillis = now,
      ),
    )

    AzanNotificationHelper.showIqamahNotification(
      context = context,
      title = "الإقامة",
      subtitle = "حان وقت إقامة صلاة الظهر",
      notificationId = 2300 + PrayerName.DHUHR.ordinal,
      speakPhrase = false,
      language = AppLanguage.AR,
      scheduledTriggerAtMillis = triggerTenMinAgo,
      prayer = PrayerName.DHUHR,
    )
    assertEquals(0, Shadows.shadowOf(notificationManager).size())
  }

  @Test
  fun iqamahOnTimeWithinWindow_isAllowedAndPostsNotification() {
    val now = System.currentTimeMillis()
    val triggerJustNow = now - 30_000L
    val slotKey = PrayerNotificationService.prayerSlotKey(PrayerName.ASR, PrayerAlertStage.IQAMAH_15_MIN)
    PrayerNotificationService.recordScheduledSlot(context, slotKey, triggerJustNow)

    assertFalse(PrayerNotificationService.isIqamahAlertTooLate(triggerJustNow, nowMillis = now))
    assertTrue(
      PrayerNotificationService.shouldFireScheduledEvent(
        context = context,
        slotKey = slotKey,
        kind = PrayerNotificationService.ScheduleSlotKind.IQAMAH,
        triggerAtMillis = triggerJustNow,
        nowMillis = now,
      ),
    )

    AzanNotificationHelper.showIqamahNotification(
      context = context,
      title = "الإقامة",
      subtitle = "حان وقت إقامة صلاة العصر",
      notificationId = 2300 + PrayerName.ASR.ordinal,
      speakPhrase = false,
      language = AppLanguage.AR,
      scheduledTriggerAtMillis = triggerJustNow,
      prayer = PrayerName.ASR,
    )
    assertEquals(1, Shadows.shadowOf(notificationManager).size())
  }
}
