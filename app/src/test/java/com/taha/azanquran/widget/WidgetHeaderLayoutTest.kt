package com.taha.azanquran.widget

import android.app.Application
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetHeaderLayoutTest {

  private val app: Application
    get() = ApplicationProvider.getApplicationContext()

  private val settings = UserAppSettings(
    activeCity = OfflineCities.findById("cairo"),
    language = AppLanguage.AR,
  )

  private fun hasSetGravityAction(rv: RemoteViews, targetViewId: Int): Boolean {
    val actionsField = RemoteViews::class.java.getDeclaredField("mActions").apply {
      isAccessible = true
    }
    val actions = actionsField.get(rv) as? List<*> ?: return false
    return actions.any { action ->
      if (action == null) return@any false
      val viewIdField = generateSequence<Class<*>>(action.javaClass) { it.superclass }
        .firstNotNullOfOrNull { cls -> runCatching { cls.getDeclaredField("viewId") }.getOrNull() }
        ?: return@any false
      val methodField = generateSequence<Class<*>>(action.javaClass) { it.superclass }
        .firstNotNullOfOrNull { cls -> runCatching { cls.getDeclaredField("methodName") }.getOrNull() }
        ?: return@any false
      viewIdField.isAccessible = true
      methodField.isAccessible = true
      viewIdField.getInt(action) == targetViewId && methodField.get(action) == "setGravity"
    }
  }

  @Test
  fun big4x2Header_hasCityEndMarginAndSetGravityAction() {
    val (rv, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      app, settings, 1_700_000_000_000L, 100_000L,
    )
    val inflated = rv.apply(app, FrameLayout(app))
    val cityView = inflated.findViewById<View>(R.id.big4x2_city)
    val hijriView = inflated.findViewById<View>(R.id.big4x2_hijri)
    val lp = cityView.layoutParams as ViewGroup.MarginLayoutParams
    assertTrue("Expected positive marginEnd on big4x2_city", lp.marginEnd > 0)
    assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, cityView.textDirection)
    assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, hijriView.textDirection)
    assertTrue("Expected setGravity action on big4x2_city", hasSetGravityAction(rv, R.id.big4x2_city))
  }

  @Test
  fun big4x4Header_hasCityEndMarginAndSetGravityAction() {
    val (rv, _) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      app, settings, 1_700_000_000_000L, 100_000L,
    )
    val inflated = rv.apply(app, FrameLayout(app))
    val cityView = inflated.findViewById<View>(R.id.big4x4_city_hijri)
    val hijriView = inflated.findViewById<View>(R.id.big4x4_hijri)
    val lp = cityView.layoutParams as ViewGroup.MarginLayoutParams
    assertTrue("Expected positive marginEnd on big4x4_city_hijri", lp.marginEnd > 0)
    assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, cityView.textDirection)
    assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, hijriView.textDirection)
    assertTrue("Expected setGravity action on big4x4_city_hijri", hasSetGravityAction(rv, R.id.big4x4_city_hijri))
  }
}
