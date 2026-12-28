package com.taha.azanquran.widget

import android.app.Application
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class WidgetStringsResourceTest {

  private val app: Application
    get() = ApplicationProvider.getApplicationContext()

  @Test
  fun big4x4NextPrayerLabel_usesArabicAppLanguageEvenUnderEnglishSystemLocale() {
    val settings = UserAppSettings(
      activeCity = OfflineCities.findById("cairo"),
      language = AppLanguage.AR,
    )
    val (rv, _) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
    )
    val inflated = rv.apply(app, FrameLayout(app))
    val actual = inflated.findViewById<TextView>(R.id.big4x4_next_prayer_label).text.toString()
    assertEquals(widgetString(app, R.string.widget_next_prayer_title, AppLanguage.AR), actual)
    assertEquals("الصلاة القادمة", actual)
  }

  @Test
  fun big4x4NextPrayerLabel_usesEnglishAppLanguage() {
    val settings = UserAppSettings(
      activeCity = OfflineCities.findById("cairo"),
      language = AppLanguage.EN,
    )
    val (rv, _) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
    )
    val inflated = rv.apply(app, FrameLayout(app))
    val actual = inflated.findViewById<TextView>(R.id.big4x4_next_prayer_label).text.toString()
    assertEquals(widgetString(app, R.string.widget_next_prayer_title, AppLanguage.EN), actual)
    assertEquals("Next prayer", actual)
  }
}
