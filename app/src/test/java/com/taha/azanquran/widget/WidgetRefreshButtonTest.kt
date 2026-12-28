package com.taha.azanquran.widget

import android.app.Application
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.R
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.OfflineCities
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetRefreshButtonTest {

  private val app: Application
    get() = ApplicationProvider.getApplicationContext()

  private val settings = UserAppSettings(
    activeCity = OfflineCities.findById("cairo"),
    language = AppLanguage.AR,
  )

  private fun hasClickPendingIntent(rv: RemoteViews, targetViewId: Int): Boolean {
    val actionsField = RemoteViews::class.java.getDeclaredField("mActions").apply {
      isAccessible = true
    }
    val actions = actionsField.get(rv) as? List<*> ?: return false
    return actions.any { action ->
      if (action == null) return@any false
      val viewIdField = generateSequence<Class<*>>(action.javaClass) { it.superclass }
        .firstNotNullOfOrNull { cls ->
          runCatching { cls.getDeclaredField("viewId") }.getOrNull()
        } ?: return@any false
      viewIdField.isAccessible = true
      val isMatchingView = viewIdField.getInt(action) == targetViewId
      val isPendingIntentAction = action.javaClass.simpleName.contains("OnClick", ignoreCase = true) ||
        action.javaClass.simpleName.contains("PendingIntent", ignoreCase = true)
      isMatchingView && isPendingIntentAction
    }
  }

  @Test
  fun big4x2_wiresRefreshPendingIntent() {
    val (rv, _) = BigNextPrayerWidget4x2Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
    )
    assertTrue(
      "Expected click PendingIntent on R.id.big4x2_refresh",
      hasClickPendingIntent(rv, R.id.big4x2_refresh),
    )
  }

  @Test
  fun big4x4_wiresRefreshPendingIntent() {
    val (rv, _) = BigNextPrayerWidget4x4Provider.buildRemoteViews(
      context = app,
      settings = settings,
      nowMillis = 1_700_000_000_000L,
      elapsedRealtimeMillis = 100_000L,
    )
    assertTrue(
      "Expected click PendingIntent on R.id.big4x4_refresh",
      hasClickPendingIntent(rv, R.id.big4x4_refresh),
    )
  }
}
