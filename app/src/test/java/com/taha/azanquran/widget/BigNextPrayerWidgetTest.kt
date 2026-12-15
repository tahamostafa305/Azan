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
  fun clampRefreshDelayMillis_enforcesAtLeastOneMinuteForBothProviders() {
    val minInterval = 60_000L
    assertEquals(minInterval, BigNextPrayerWidget4x2Provider.MIN_REFRESH_INTERVAL_MS)
    assertEquals(minInterval, BigNextPrayerWidget4x4Provider.MIN_REFRESH_INTERVAL_MS)

    listOf(-10_000L, 0L, 1_000L, 5_000L, 59_999L, 60_000L).forEach { raw ->
      assertEquals(minInterval, BigNextPrayerWidget4x2Provider.clampRefreshDelayMillis(raw))
      assertEquals(minInterval, BigNextPrayerWidget4x4Provider.clampRefreshDelayMillis(raw))
    }

    assertEquals(120_000L, BigNextPrayerWidget4x2Provider.clampRefreshDelayMillis(120_000L))
    assertEquals(900_000L, BigNextPrayerWidget4x4Provider.clampRefreshDelayMillis(900_000L))
  }

  @Test
  fun manifest_registersBothBigWidgetProvidersForUpdateWithoutDuplicateBootCompleted() {
    val pm = app.packageManager
    val flags = PackageManager.ResolveInfoFlags.of(0)
    val expectedProviders = listOf(
      BigNextPrayerWidget4x2Provider::class.java.name,
      BigNextPrayerWidget4x4Provider::class.java.name,
    )

    val updateReceivers = pm.queryBroadcastReceivers(
      Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(app.packageName),
      flags,
    ).map { it.activityInfo.name }.toSet()

    val bootReceivers = pm.queryBroadcastReceivers(
      Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(app.packageName),
      flags,
    ).map { it.activityInfo.name }.toSet()

    expectedProviders.forEach { providerName ->
      assertTrue(
        "Expected $providerName to be registered for APPWIDGET_UPDATE",
        updateReceivers.contains(providerName),
      )
      assertFalse(
        "Expected $providerName NOT to duplicate BOOT_COMPLETED (handled by BootCompletedReceiver)",
        bootReceivers.contains(providerName),
      )
    }

    assertTrue(
      "Expected BootCompletedReceiver to be registered for BOOT_COMPLETED",
      bootReceivers.contains(BootCompletedReceiver::class.java.name),
    )
  }

  @Test
  fun requestUpdateAfterReboot_updatesBothBigWidgetsCleanly() = runBlocking {
    val widgetManager = AppWidgetManager.getInstance(app)
    val shadowWidgetManager = Shadows.shadowOf(widgetManager)
    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)

    val id4x2 = shadowWidgetManager.createWidget(
      BigNextPrayerWidget4x2Provider::class.java,
      R.layout.widget_big_next_prayer_4x2,
    )
    val id4x4 = shadowWidgetManager.createWidget(
      BigNextPrayerWidget4x4Provider::class.java,
      R.layout.widget_big_next_prayer_4x4,
    )

    NoorAzanWidgetProvider.requestUpdate(app)

    // Pump main looper while IO coroutines launched by updateAllWidgets complete and schedule refresh alarms
    var attempts = 0
    while (attempts < 80 && shadowAlarm.scheduledAlarms.size < 2) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      delay(50L)
      attempts++
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertNotNull("Expected 4x2 widget view to be updated via NoorAzanWidgetProvider.requestUpdate", shadowWidgetManager.getViewFor(id4x2))
    assertNotNull("Expected 4x4 widget view to be updated via NoorAzanWidgetProvider.requestUpdate", shadowWidgetManager.getViewFor(id4x4))
    assertTrue(
      "Expected both 4x2 and 4x4 refresh alarms scheduled after reboot update (found ${shadowAlarm.scheduledAlarms.size})",
      shadowAlarm.scheduledAlarms.size >= 2,
    )

    BigNextPrayerWidget4x2Provider().onDisabled(app)
    BigNextPrayerWidget4x4Provider().onDisabled(app)
  }

  @Test
  fun buildRemoteViews_4x2_rendersCleanlyForArabicAndEnglish() {
    val cairo = OfflineCities.findById("cairo")
    val now = System.currentTimeMillis()
    val elapsed = 100_000L

    listOf(AppLanguage.AR to "طه أذان", AppLanguage.EN to "Taha Azan").forEach { (lang, expectedBrand) ->
      val settings = UserAppSettings(activeCity = cairo, language = lang)
      val (remoteViews, rawDelay) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
        context = app,
        settings = settings,
        nowMillis = now,
        elapsedRealtimeMillis = elapsed,
      )
      assertTrue(rawDelay > 0L)
      assertTrue(BigNextPrayerWidget4x2Provider.clampRefreshDelayMillis(rawDelay) >= 60_000L)

      val inflated = remoteViews.apply(app, FrameLayout(app))
      val brandView = inflated.findViewById<TextView>(R.id.big4x2_brand)
      val cityView = inflated.findViewById<TextView>(R.id.big4x2_city)
      val nameView = inflated.findViewById<TextView>(R.id.big4x2_next_prayer_name)
      val timeView = inflated.findViewById<TextView>(R.id.big4x2_next_prayer_time)
      val chronometer = inflated.findViewById<Chronometer>(R.id.big4x2_countdown)

      assertNotNull(brandView)
      assertEquals(expectedBrand, brandView.text.toString())
      assertTrue(cityView.text.toString().isNotBlank())
      assertTrue(nameView.text.toString().isNotBlank())
      assertTrue(timeView.text.toString().isNotBlank())
      assertNotNull(chronometer)
      assertTrue(chronometer.isCountDown)
    }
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
  fun updateWidgets_schedulesAndCancelsPeriodicAlarmsForBothBigWidgets() = runBlocking {
    val widgetManager = AppWidgetManager.getInstance(app)
    val shadowWidgetManager = Shadows.shadowOf(widgetManager)
    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)

    val id4x2 = shadowWidgetManager.createWidget(
      BigNextPrayerWidget4x2Provider::class.java,
      R.layout.widget_big_next_prayer_4x2,
    )
    BigNextPrayerWidget4x2Provider.updateWidgets(app, widgetManager, intArrayOf(id4x2))
    assertNotNull("Expected 4x2 refresh alarm", shadowAlarm.peekNextScheduledAlarm())
    BigNextPrayerWidget4x2Provider().onDisabled(app)
    assertNull("Expected 4x2 refresh alarm cancelled", shadowAlarm.peekNextScheduledAlarm())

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
