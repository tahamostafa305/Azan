package com.taha.azanquran.widget

import android.app.AlarmManager
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.widget.Chronometer
import android.widget.ProgressBar
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class NoorAzanWidgetProviderTest {

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun computeState_midday_selectsUpcomingPrayerAndRespectsPeriodicCap() {
    val london = OfflineCities.findById("london")
    val settings = UserAppSettings(activeCity = london)
    val schedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 11,
      day = 14,
      latitude = london.latitude,
      longitude = london.longitude,
      timeZoneId = london.timeZoneId,
      cityName = london.name,
      country = london.country,
      method = settings.calculationMethod,
      asrJuristic = settings.asrJuristic,
    )
    val dhuhr = schedule.entries.first { it.prayer == PrayerName.DHUHR }
    val twoHoursBeforeDhuhr = dhuhr.epochMillis - 2 * 60 * 60 * 1000L
    val elapsedNow = 50_000L

    val snapshot = WidgetPrayerCalculator.computeState(settings, twoHoursBeforeDhuhr, elapsedNow)

    assertEquals(PrayerName.DHUHR, snapshot.nextPrayer.prayer)
    assertEquals(2 * 60 * 60 * 1000L, snapshot.remainingMillis)
    assertEquals("02:00:00", snapshot.formattedCountdown)
    assertEquals(elapsedNow + 2 * 60 * 60 * 1000L, snapshot.chronometerBaseElapsedRealtime)
    assertEquals(WidgetPrayerCalculator.PERIODIC_REFRESH_INTERVAL_MS, snapshot.nextRefreshDelayMillis)
    assertTrue(snapshot.progressPercent in 1..99)
  }

  @Test
  fun computeState_twoMinutesBeforePrayer_schedulesBoundaryRefresh() {
    val london = OfflineCities.findById("london")
    val settings = UserAppSettings(activeCity = london)
    val schedule = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 11,
      day = 14,
      latitude = london.latitude,
      longitude = london.longitude,
      timeZoneId = london.timeZoneId,
      cityName = london.name,
      country = london.country,
      method = settings.calculationMethod,
      asrJuristic = settings.asrJuristic,
    )
    val asr = schedule.entries.first { it.prayer == PrayerName.ASR }
    val twoMinBeforeAsr = asr.epochMillis - 120_000L

    val snapshot = WidgetPrayerCalculator.computeState(settings, twoMinBeforeAsr, 10_000L)

    assertEquals(PrayerName.ASR, snapshot.nextPrayer.prayer)
    assertEquals(121_000L, snapshot.nextRefreshDelayMillis)
  }

  @Test
  fun computeState_afterIsha_rollsOverToTomorrowFajr() {
    val london = OfflineCities.findById("london")
    val settings = UserAppSettings(activeCity = london)
    val cal = Calendar.getInstance(TimeZone.getTimeZone(london.timeZoneId)).apply {
      set(2026, Calendar.NOVEMBER, 14, 23, 55, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val snapshot = WidgetPrayerCalculator.computeState(settings, cal.timeInMillis, 100_000L)

    assertEquals(PrayerName.FAJR, snapshot.nextPrayer.prayer)
    assertTrue(snapshot.nextPrayer.epochMillis > cal.timeInMillis)
    assertTrue(snapshot.remainingMillis > 0L)
    assertTrue(snapshot.progressPercent in 0..100)
  }

  @Test
  fun updateWidgets_bindsChronometerCountdown_andSchedulesPeriodicAlarm() = runBlocking {
    val widgetManager = AppWidgetManager.getInstance(app)
    val shadowWidgetManager = Shadows.shadowOf(widgetManager)
    val widgetId = shadowWidgetManager.createWidget(
      NoorAzanWidgetProvider::class.java,
      R.layout.widget_big_next_prayer_4x4,
    )

    val settings = com.taha.azanquran.data.local.SettingsRepository(app).settingsFlow.first()
    val (rv, delay) = NoorAzanWidgetProvider.buildRemoteViews(
      app,
      settings,
      System.currentTimeMillis(),
      android.os.SystemClock.elapsedRealtime(),
      minHeightDp = 300,
    )
    widgetManager.updateAppWidget(widgetId, rv)
    NoorAzanWidgetProvider.scheduleNextRefresh(app, delay)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val widgetView = shadowWidgetManager.getViewFor(widgetId)
    val expectedStrings = com.taha.azanquran.localization.stringsFor(settings.language)
    val widgetTitle = widgetView.findViewById<TextView>(R.id.big4x4_brand)
    val chronometer = widgetView.findViewById<Chronometer>(R.id.big4x4_countdown)
    val nextLabel = widgetView.findViewById<TextView>(R.id.big4x4_next_prayer_label)
    val nextTime = widgetView.findViewById<TextView>(R.id.big4x4_next_prayer_time)
    val sunriseName = widgetView.findViewById<TextView>(R.id.big4x4_sunrise_name)
    val sunriseTime = widgetView.findViewById<TextView>(R.id.big4x4_sunrise_time)

    assertNotNull(widgetTitle)
    assertEquals(expectedStrings.appName, widgetTitle.text.toString())
    assertNotNull(chronometer)
    assertTrue(chronometer.isCountDown)
    assertTrue(nextLabel.text.toString().isNotBlank())
    assertTrue(nextTime.text.toString().isNotBlank())
    assertNotNull(sunriseName)
    assertEquals(expectedStrings.prayerSunrise, sunriseName.text.toString())
    assertTrue("Expected sunrise time to contain ':' but was '${sunriseTime.text}'", sunriseTime.text.toString().contains(":"))

    val radioStripStation = widgetView.findViewById<TextView>(R.id.big4x4_radio_station)
    assertNotNull(radioStripStation)
    assertTrue(radioStripStation.text.toString().isNotBlank())

    val progressBar = widgetView.findViewById<ProgressBar>(R.id.big4x4_ring_progress)
    assertNotNull(progressBar)

    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)
    val scheduled = shadowAlarm.peekNextScheduledAlarm()
    assertNotNull("Expected periodic refresh alarm to be scheduled", scheduled)

    NoorAzanWidgetProvider().onDisabled(app)
    assertNull("Expected periodic refresh alarm to be cancelled on onDisabled", shadowAlarm.peekNextScheduledAlarm())
  }

  @Test
  fun quranRadioWidget_rendersStationAndCyclesStationsCleanly() = runBlocking {
    QuranRadioPlayer.stop()
    QuranRadioPlayer.networkChecker = { false }
    try {
      val widgetManager = AppWidgetManager.getInstance(app)
      val shadowWidgetManager = Shadows.shadowOf(widgetManager)
      val widgetId = shadowWidgetManager.createWidget(
        QuranRadioWidgetProvider::class.java,
        R.layout.widget_quran_radio,
      )

      QuranRadioWidgetProvider.updateWidgets(app, widgetManager, intArrayOf(widgetId))
      val view = shadowWidgetManager.getViewFor(widgetId)
      val stationNameView = view.findViewById<TextView>(R.id.radio_widget_station_name)
      val statusView = view.findViewById<TextView>(R.id.radio_widget_status)

      assertNotNull(stationNameView)
      assertTrue(stationNameView.text.toString().isNotBlank())
      assertNotNull(statusView)

      // Exported QuranRadioWidgetProvider must ignore custom radio actions from third-party callers
      val initialStation = QuranRadioPlayer.getPersistedStation(app)
      QuranRadioWidgetProvider().onReceive(
        app,
        Intent(app, QuranRadioWidgetProvider::class.java).apply {
          action = QuranRadioWidgetProvider.ACTION_NEXT_STATION
        },
      )
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      assertEquals(
        "Exported widget provider must ignore custom radio broadcasts",
        initialStation.id,
        QuranRadioPlayer.getPersistedStation(app).id,
      )

      // Cycle to next station via internal non-exported WidgetActionReceiver
      WidgetActionReceiver().onReceive(
        app,
        Intent(app, WidgetActionReceiver::class.java).apply {
          action = QuranRadioWidgetProvider.ACTION_NEXT_STATION
        },
      )
      Shadows.shadowOf(Looper.getMainLooper()).idle()

      val nextStation = QuranRadioPlayer.getPersistedStation(app)
      assertTrue(
        "Expected next station broadcast via WidgetActionReceiver to advance persisted station",
        nextStation.id != initialStation.id,
      )
    } finally {
      QuranRadioPlayer.stop()
      QuranRadioPlayer.resetTestHooks()
    }
  }

  @Test
  fun compactWidget_updateWidgetsSchedulesAndCancelsPeriodicAlarm() = runBlocking {
    val widgetManager = AppWidgetManager.getInstance(app)
    val shadowWidgetManager = Shadows.shadowOf(widgetManager)
    val widgetId = shadowWidgetManager.createWidget(
      CompactPrayerWidgetProvider::class.java,
      R.layout.widget_compact_prayer,
    )

    CompactPrayerWidgetProvider.updateWidgets(app, widgetManager, intArrayOf(widgetId))

    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = Shadows.shadowOf(alarmManager)
    val scheduled = shadowAlarm.peekNextScheduledAlarm()
    assertNotNull("Expected compact widget periodic refresh alarm to be scheduled", scheduled)

    CompactPrayerWidgetProvider().onDisabled(app)
    assertNull("Expected compact widget periodic refresh alarm to be cancelled on onDisabled", shadowAlarm.peekNextScheduledAlarm())
  }
}
