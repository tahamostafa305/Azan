package com.taha.azanquran.notifications

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FullScreenIntentNoticeHelperTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences(FullScreenIntentNoticeHelper.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @Test
  fun firstInstall_doesNotShowNotice_andPersistsCurrentVersionCode() {
    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { false },
    )
    assertFalse(shown)
    val prefs = context.getSharedPreferences(FullScreenIntentNoticeHelper.PREFS_NAME, Context.MODE_PRIVATE)
    assertEquals(51, prefs.getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
  }

  @Test
  fun updateWithPermissionDenied_showsNoticeOnce() {
    val prefs = context.getSharedPreferences(FullScreenIntentNoticeHelper.PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 50).commit()

    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { false },
    )
    assertTrue(shown)
    assertEquals(51, prefs.getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
    assertEquals(51, prefs.getInt(FullScreenIntentNoticeHelper.KEY_PROMPTED_VERSION_CODE, 0))
  }

  @Test
  fun updateWithPermissionGranted_doesNotShowNotice() {
    val prefs = context.getSharedPreferences(FullScreenIntentNoticeHelper.PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 50).commit()

    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { true },
    )
    assertFalse(shown)
    assertEquals(51, prefs.getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
  }

  @Test
  fun sameVersionOpenedTwice_doesNotShowNoticeAgain() {
    val prefs = context.getSharedPreferences(FullScreenIntentNoticeHelper.PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 50).commit()

    val firstAfterUpdate = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { false },
    )
    val secondSameVersion = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { false },
    )
    assertTrue(firstAfterUpdate)
    assertFalse(secondSameVersion)
  }
}
