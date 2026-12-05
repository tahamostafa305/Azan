package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.localization.stringsFor
import org.junit.After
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwoTakbeersAzanOptionTest {

  private lateinit var app: Application
  private lateinit var notificationManager: NotificationManager

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    notificationManager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    AzanNotificationHelper.clearDedupStateForTests(app)
  }

  @After
  fun teardown() {
    AzanNotificationHelper.stopPreview()
    AzanNotificationHelper.stopPeriodicReminderAudio()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun twoTakbeersSound_mapsToBundledRawResourceAndStableUri() {
    assertEquals("TWO_TAKBEERS", AdhanSound.TWO_TAKBEERS.key)
    assertEquals("azan_two_takbeers", AdhanSound.TWO_TAKBEERS.rawResName)
    assertEquals(R.raw.azan_two_takbeers, AzanNotificationHelper.rawResIdFor(AdhanSound.TWO_TAKBEERS))
    assertTrue(
      AzanNotificationHelper.soundUri(app, AdhanSound.TWO_TAKBEERS)
        .toString()
        .endsWith("/raw/azan_two_takbeers"),
    )
  }

  @Test
  fun softChimeAlertMode_mapsToTwoTakbeersChannelWithConfiguredAudio() {
    assertEquals(
      "taha_azan_v3_two_takbeers",
      AzanNotificationHelper.channelIdFor(AlertMode.SOFT_CHIME, AdhanSound.MAKKAH),
    )

    AzanNotificationHelper.ensureChannels(app)
    val channel = notificationManager.getNotificationChannel("taha_azan_v3_two_takbeers")
    assertNotNull("Expected taha_azan_v3_two_takbeers channel to be registered", channel)
    assertEquals("تكبيرتان فقط / Two Takbeers Only", channel.name.toString())
    assertTrue(
      "Expected channel sound to point to azan_two_takbeers",
      channel.sound?.toString()?.endsWith("/raw/azan_two_takbeers") == true,
    )
  }

  @Test
  fun defaultPrayerReminderConfig_keepsFullAdhanAndLocalizedModeLabels() {
    PrayerName.entries.filter { it.isFard }.forEach { prayer ->
      val config = PrayerReminderConfig(prayer)
      assertEquals(
        "Default alertMode for $prayer should remain FULL_ADHAN",
        AlertMode.FULL_ADHAN,
        config.alertMode,
      )
    }

    val ar = stringsFor(AppLanguage.AR)
    assertEquals("الأذان كامل", ar.modeFullAdhan)
    assertEquals("تكبيرتان فقط", ar.modeSoftChime)
    assertEquals("تكبيرتان فقط", ar.soundLabel(AdhanSound.TWO_TAKBEERS))

    val en = stringsFor(AppLanguage.EN)
    assertEquals("Full Adhan", en.modeFullAdhan)
    assertEquals("Two Takbeers Only", en.modeSoftChime)
    assertEquals("Two Takbeers Only", en.soundLabel(AdhanSound.TWO_TAKBEERS))
  }

  @Test
  fun showPeriodicSalawatNotification_respectsVolumePercentZeroAndFifty() {
    val shadowNm = Shadows.shadowOf(notificationManager)

    AzanNotificationHelper.showPeriodicSalawatNotification(
      context = app,
      language = AppLanguage.AR,
      cursor = 0,
      notificationId = 2901,
      forcePlayAudio = false,
      volumePercent = 0,
    )
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    val silentNotif = shadowNm.getNotification(2901)
    assertNotNull("Expected silent Salawat notification to be posted", silentNotif)
    assertNull("Expected 0% Salawat notification to have no sound", silentNotif.sound)

    AzanNotificationHelper.showPeriodicSalawatNotification(
      context = app,
      language = AppLanguage.AR,
      cursor = 1,
      notificationId = 2902,
      forcePlayAudio = false,
      volumePercent = 50,
    )
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    val scaledNotif = shadowNm.getNotification(2902)
    assertNotNull("Expected 50% Salawat notification to be posted", scaledNotif)
    assertEquals(
      "Expected 50% Salawat notification to post on CHANNEL_VIBRATE to avoid 100% channel echo",
      AzanNotificationHelper.CHANNEL_VIBRATE,
      scaledNotif.channelId,
    )
    assertNull("Expected 50% Salawat notification to silence channel sound", scaledNotif.sound)
  }
}
