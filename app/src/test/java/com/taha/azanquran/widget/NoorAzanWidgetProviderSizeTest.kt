package com.taha.azanquran.widget

import android.app.Application
import android.view.View
import android.widget.FrameLayout
import android.widget.ProgressBar
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorAzanWidgetProviderSizeTest {

  private val app: Application
    get() = ApplicationProvider.getApplicationContext()

  private val settings = UserAppSettings(
    activeCity = OfflineCities.findById("cairo"),
    language = AppLanguage.AR,
  )

  @Test
  fun buildRemoteViews_at110dp_uses4x2LayoutWithRingAndNoLegacyProgress() {
    val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
      minHeightDp = 110,
    )
    assertEquals(R.layout.widget_big_next_prayer_4x2, rv.layoutId)
    val inflated = rv.apply(app, FrameLayout(app))
    assertNotNull(inflated.findViewById<ProgressBar>(R.id.big4x2_ring_progress))
    assertNull(inflated.findViewById<View>(R.id.widget_progress_percent))
    assertNull(inflated.findViewById<View>(R.id.widget_prayer_progress))
  }

  @Test
  fun buildRemoteViews_at180dp_uses4x3LayoutWithRingAndNoLegacyProgress() {
    val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
      minHeightDp = 180,
    )
    assertEquals(R.layout.widget_big_next_prayer_4x3, rv.layoutId)
    val inflated = rv.apply(app, FrameLayout(app))
    assertNotNull(inflated.findViewById<ProgressBar>(R.id.big4x3_ring_progress))
    assertNull(inflated.findViewById<View>(R.id.widget_progress_percent))
    assertNull(inflated.findViewById<View>(R.id.widget_prayer_progress))
  }

  @Test
  fun buildRemoteViews_at250dp_usesBigRingWithRadioAndNoLegacyProgress() {
    val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
      minHeightDp = 250,
    )
    assertEquals(R.layout.widget_big_next_prayer_4x4, rv.layoutId)
    val inflated = rv.apply(app, FrameLayout(app))
    assertNotNull(inflated.findViewById<ProgressBar>(R.id.big4x4_ring_progress))
    assertEquals(View.VISIBLE, inflated.findViewById<View>(R.id.big4x4_radio_row).visibility)
    assertNull(inflated.findViewById<View>(R.id.widget_progress_percent))
    assertNull(inflated.findViewById<View>(R.id.widget_prayer_progress))
  }

  @Test
  fun buildRemoteViews_at320dp_usesMidRingWithHeaderGridAndRadio() {
    val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
      minHeightDp = 320,
    )
    assertEquals(R.layout.widget_big_next_prayer_4x4_mid, rv.layoutId)
    val inflated = rv.apply(app, FrameLayout(app))
    assertNotNull(inflated.findViewById<ProgressBar>(R.id.big4x4_ring_progress))
    assertEquals(View.VISIBLE, inflated.findViewById<View>(R.id.big4x4_radio_row).visibility)
    assertNull(inflated.findViewById<View>(R.id.widget_progress_percent))
    assertNull(inflated.findViewById<View>(R.id.widget_prayer_progress))
  }

  @Test
  fun buildRemoteViews_at400dp_usesTheBigRingLayoutWithRingAndNoLegacyProgress() {
    val (rv, _) = NoorAzanWidgetProvider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
      minHeightDp = 400,
    )
    assertEquals(R.layout.widget_big_next_prayer_4x4, rv.layoutId)
    val inflated = rv.apply(app, FrameLayout(app))
    assertNotNull(inflated.findViewById<ProgressBar>(R.id.big4x4_ring_progress))
    assertNull(inflated.findViewById<View>(R.id.widget_progress_percent))
    assertNull(inflated.findViewById<View>(R.id.widget_prayer_progress))
  }
}
