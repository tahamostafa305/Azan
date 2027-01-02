package com.taha.azanquran.widget

import android.app.AlarmManager
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Looper
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.notifications.BootCompletedReceiver
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BigNextPrayerWidgetTest {

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun clampRefreshDelayMillis_enforcesAtLeastOneMinute() {
    val minInterval = 60_000L
    assertEquals(minInterval, BigNextPrayerWidget4x4Provider.MIN_REFRESH_INTERVAL_MS)

    listOf(-10_000L, 0L, 1_000L, 5_000L, 59_999L, 60_000L).forEach { raw ->
      assertEquals(minInterval, BigNextPrayerWidget4x4Provider.clampRefreshDelayMillis(raw))
    }

    assertEquals(900_000L, BigNextPrayerWidget4x4Provider.clampRefreshDelayMillis(900_000L))
  }

  @Test
  fun manifest_noLongerRegistersTheFixedSizeCountdownProviders() {
    val pm = app.packageManager
    val flags = PackageManager.ResolveInfoFlags.of(0)
    val updateReceivers = pm.queryBroadcastReceivers(
      Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(app.packageName),
      flags,
    ).map { it.activityInfo.name }.toSet()

    val bootReceivers = pm.queryBroadcastReceivers(
      Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(app.packageName),
      flags,
    ).map { it.activityInfo.name }.toSet()

    assertFalse(
      "The fixed-size countdown providers must not be offered to the launcher any more; " +
        "NoorAzanWidgetProvider is the single adaptive one",
      updateReceivers.contains(BigNextPrayerWidget4x4Provider::class.java.name),
    )
    assertFalse(
      "Expected BigNextPrayerWidget4x4Provider NOT to duplicate BOOT_COMPLETED",
      bootReceivers.contains(BigNextPrayerWidget4x4Provider::class.java.name),
    )
    assertTrue(
      "Expected the adaptive countdown widget to be registered for APPWIDGET_UPDATE",
      updateReceivers.contains(NoorAzanWidgetProvider::class.java.name),
    )
    assertTrue(
      "Expected BootCompletedReceiver to be registered for BOOT_COMPLETED",
      bootReceivers.contains(BootCompletedReceiver::class.java.name),
    )
  }

  @Test
  fun requestUpdateAfterReboot_updates4x4WidgetCleanly() = runBlocking {
    val widgetManager = AppWidgetManager.getInstance(app)
    val shadowWidgetManager = Shadows.shadowOf(widgetManager)
    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)

    val id4x4 = shadowWidgetManager.createWidget(
      BigNextPrayerWidget4x4Provider::class.java,
      R.layout.widget_big_next_prayer_4x4,
    )

    NoorAzanWidgetProvider.requestUpdate(app)

    var attempts = 0
    while (attempts < 80 && shadowAlarm.scheduledAlarms.isEmpty()) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      delay(50L)
      attempts++
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertNotNull("Expected 4x4 widget view to be updated", shadowWidgetManager.getViewFor(id4x4))
    assertTrue(
      "Expected 4x4 refresh alarm scheduled after reboot update",
      shadowAlarm.scheduledAlarms.isNotEmpty(),
    )

    BigNextPrayerWidget4x4Provider().onDisabled(app)
  }

  @Test
  fun buildRemoteViews_4x4_rendersHeroAndFivePrayersForArabicAndEnglish() {
    val cairo = OfflineCities.findById("cairo")
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    listOf(AppLanguage.AR to "طه أذان", AppLanguage.EN to "Taha Azan").forEach { (lang, expectedBrand) ->
      val settings = UserAppSettings(activeCity = cairo, language = lang)
      val (remoteViews, rawDelay) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
        context = app,
        settings = settings,
        nowMillis = now,
        elapsedRealtimeMillis = elapsed,
      )
      assertTrue(rawDelay > 0L)
      assertTrue(BigNextPrayerWidget4x4Provider.clampRefreshDelayMillis(rawDelay) >= 60_000L)

      val inflated = remoteViews.apply(app, FrameLayout(app))
      val brandView = inflated.findViewById<TextView>(R.id.big4x4_brand)
      val cityHijriView = inflated.findViewById<TextView>(R.id.big4x4_city_hijri)
      val nextNameView = inflated.findViewById<TextView>(R.id.big4x4_next_prayer_name)
      val nextTimeView = inflated.findViewById<TextView>(R.id.big4x4_next_prayer_time)
      val chronometer = inflated.findViewById<Chronometer>(R.id.big4x4_countdown)

      assertEquals(expectedBrand, brandView.text.toString())
      assertTrue(cityHijriView.text.toString().isNotBlank())
      assertTrue(nextNameView.text.toString().isNotBlank())
      assertTrue(nextTimeView.text.toString().isNotBlank())
      assertTrue(chronometer.isCountDown)

      listOf(
        R.id.big4x4_fajr_name,
        R.id.big4x4_fajr_time,
        R.id.big4x4_dhuhr_name,
        R.id.big4x4_dhuhr_time,
        R.id.big4x4_asr_name,
        R.id.big4x4_asr_time,
        R.id.big4x4_maghrib_name,
        R.id.big4x4_maghrib_time,
        R.id.big4x4_isha_name,
        R.id.big4x4_isha_time,
      ).forEach { viewId ->
        val tv = inflated.findViewById<TextView>(viewId)
        assertNotNull(tv)
        assertTrue("Expected non-blank text for view $viewId", tv.text.toString().isNotBlank())
      }
    }
  }

  @Test
  fun updateWidgets_schedulesAndCancelsPeriodicAlarmFor4x4Widget() = runBlocking {
    val widgetManager = AppWidgetManager.getInstance(app)
    val shadowWidgetManager = Shadows.shadowOf(widgetManager)
    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)

    val id4x4 = shadowWidgetManager.createWidget(
      BigNextPrayerWidget4x4Provider::class.java,
      R.layout.widget_big_next_prayer_4x4,
    )
    BigNextPrayerWidget4x4Provider.updateWidgets(app, widgetManager, intArrayOf(id4x4))
    assertNotNull("Expected 4x4 refresh alarm", shadowAlarm.peekNextScheduledAlarm())
    BigNextPrayerWidget4x4Provider().onDisabled(app)
    assertNull("Expected 4x4 refresh alarm cancelled", shadowAlarm.peekNextScheduledAlarm())
  }
}
