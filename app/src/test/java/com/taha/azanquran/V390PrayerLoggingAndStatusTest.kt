package com.taha.azanquran

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.domain.worship.PrayerLogStatus
import com.taha.azanquran.domain.worship.PrayerLogStatusStore
import com.taha.azanquran.widget.BigNextPrayerWidget4x4Provider
import com.taha.azanquran.widget.CountdownWidgetTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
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
class V390PrayerLoggingAndStatusTest {

  private lateinit var app: Application

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    app.getSharedPreferences("taha_prayer_log_status", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @After
  fun teardown() {
    app.getSharedPreferences("taha_prayer_log_status", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @Test
  fun prayerLogStatusStore_roundTripsAllStatusesClearAndStatusesForDate() {
    val dateKey = "2026-12-19"
    val otherDateKey = "2026-12-18"

    assertEquals("on_time", PrayerLogStatus.ON_TIME.storageKey)
    assertEquals("في وقتها", PrayerLogStatus.ON_TIME.labelAr)
    assertEquals("On Time", PrayerLogStatus.ON_TIME.labelEn)

    assertEquals("jama_ah", PrayerLogStatus.JAMA_AH.storageKey)
    assertEquals("في جماعة", PrayerLogStatus.JAMA_AH.labelAr)
    assertEquals("In Jama'ah", PrayerLogStatus.JAMA_AH.labelEn)

    assertEquals("late_qada", PrayerLogStatus.LATE_QADA.storageKey)
    assertEquals("قضاء", PrayerLogStatus.LATE_QADA.labelAr)
    assertEquals("Make-up", PrayerLogStatus.LATE_QADA.labelEn)

    assertNull(PrayerLogStatusStore.getStatus(app, dateKey, PrayerName.FAJR))
    assertTrue(PrayerLogStatusStore.statusesForDate(app, dateKey).isEmpty())

    PrayerLogStatusStore.setStatus(app, dateKey, PrayerName.FAJR, PrayerLogStatus.ON_TIME)
    PrayerLogStatusStore.setStatus(app, dateKey, PrayerName.DHUHR, PrayerLogStatus.JAMA_AH)
    PrayerLogStatusStore.setStatus(app, dateKey, PrayerName.ASR, PrayerLogStatus.LATE_QADA)
    PrayerLogStatusStore.setStatus(app, otherDateKey, PrayerName.ISHA, PrayerLogStatus.ON_TIME)

    assertEquals(PrayerLogStatus.ON_TIME, PrayerLogStatusStore.getStatus(app, dateKey, PrayerName.FAJR))
    assertEquals(PrayerLogStatus.JAMA_AH, PrayerLogStatusStore.getStatus(app, dateKey, PrayerName.DHUHR))
    assertEquals(PrayerLogStatus.LATE_QADA, PrayerLogStatusStore.getStatus(app, dateKey, PrayerName.ASR))
    assertNull(PrayerLogStatusStore.getStatus(app, dateKey, PrayerName.MAGHRIB))

    val statuses = PrayerLogStatusStore.statusesForDate(app, dateKey)
    assertEquals(
      mapOf(
        PrayerName.FAJR to PrayerLogStatus.ON_TIME,
        PrayerName.DHUHR to PrayerLogStatus.JAMA_AH,
        PrayerName.ASR to PrayerLogStatus.LATE_QADA,
      ),
      statuses,
    )

    PrayerLogStatusStore.clearStatus(app, dateKey, PrayerName.DHUHR)
    assertNull(PrayerLogStatusStore.getStatus(app, dateKey, PrayerName.DHUHR))
    assertEquals(
      mapOf(
        PrayerName.FAJR to PrayerLogStatus.ON_TIME,
        PrayerName.ASR to PrayerLogStatus.LATE_QADA,
      ),
      PrayerLogStatusStore.statusesForDate(app, dateKey),
    )
    assertEquals(
      mapOf(PrayerName.ISHA to PrayerLogStatus.ON_TIME),
      PrayerLogStatusStore.statusesForDate(app, otherDateKey),
    )
  }

  @Test
  fun bigNextPrayerWidget4x4_actionToggleNextPrayerLogged_isDefinedAndNonBlank() {
    assertTrue(BigNextPrayerWidget4x4Provider.ACTION_TOGGLE_NEXT_PRAYER_LOGGED.isNotBlank())
    assertEquals(
      "com.taha.azanquran.widget.ACTION_TOGGLE_NEXT_PRAYER_LOGGED",
      BigNextPrayerWidget4x4Provider.ACTION_TOGGLE_NEXT_PRAYER_LOGGED,
    )
  }

  @Test
  fun bigNextPrayerWidget4x4_togglePrayerUpdatesRoomAndStatusStoreAndRefreshesWidget() = runBlocking {
    val dateKey = "2026-12-19"
    val dao = NoorAzanDatabase.getInstance(app).worshipDao()
    val widgetManager = AppWidgetManager.getInstance(app)
    val shadowWidgetManager = Shadows.shadowOf(widgetManager)
    val widgetId = shadowWidgetManager.createWidget(
      BigNextPrayerWidget4x4Provider::class.java,
      R.layout.widget_big_next_prayer_4x4,
    )

    BigNextPrayerWidget4x4Provider.handleTogglePrayerLogged(
      context = app,
      prayerKey = PrayerName.ASR.key,
      dateKey = dateKey,
    )

    val afterCheck = dao.getWorshipLogForDate(dateKey)
    assertNotNull(afterCheck)
    assertTrue(afterCheck!!.asrDone)
    assertEquals(PrayerLogStatus.ON_TIME, PrayerLogStatusStore.getStatus(app, dateKey, PrayerName.ASR))
    assertNotNull(shadowWidgetManager.getViewFor(widgetId))

    BigNextPrayerWidget4x4Provider.handleTogglePrayerLogged(
      context = app,
      prayerKey = PrayerName.ASR.key,
      dateKey = dateKey,
    )

    val afterUncheck = dao.getWorshipLogForDate(dateKey)
    assertNotNull(afterUncheck)
    assertFalse(afterUncheck!!.asrDone)
    assertNull(PrayerLogStatusStore.getStatus(app, dateKey, PrayerName.ASR))

    val cairo = OfflineCities.findById("cairo")
    val settings = UserAppSettings(activeCity = cairo, language = AppLanguage.EN)
    val (rv, _) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = System.currentTimeMillis(),
      elapsedRealtimeMillis = 100_000L,
      theme = CountdownWidgetTheme.EMERALD_GOLD,
      loggedPrayers = setOf(PrayerName.ASR),
    )
    val inflated = rv.apply(app, FrameLayout(app))
    val asrText = inflated.findViewById<TextView>(R.id.big4x4_asr_name).text.toString()
    assertTrue("Expected logged prayer label to include checkmark, got '$asrText'", asrText.contains("✓"))

    BigNextPrayerWidget4x4Provider().onDisabled(app)
  }
}
