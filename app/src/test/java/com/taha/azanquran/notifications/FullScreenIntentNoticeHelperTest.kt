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

  private val dayMillis = 24L * 60L * 60L * 1000L
  private val freshInstallTimes = FullScreenIntentNoticeHelper.InstallTimes(
    firstInstallTime = 1_700_000_000_000L,
    lastUpdateTime = 1_700_000_000_000L,
  )
  private val updatedInstallTimes = FullScreenIntentNoticeHelper.InstallTimes(
    firstInstallTime = 1_700_000_000_000L,
    lastUpdateTime = 1_700_000_000_000L + 10 * dayMillis,
  )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences(FullScreenIntentNoticeHelper.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  private fun prefs() =
    context.getSharedPreferences(FullScreenIntentNoticeHelper.PREFS_NAME, Context.MODE_PRIVATE)

  @Test
  fun firstInstall_doesNotShowNotice_andPersistsCurrentVersionCode() {
    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { false },
      installTimes = { freshInstallTimes },
    )
    assertFalse(shown)
    assertEquals(51, prefs().getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
    assertEquals(0, prefs().getInt(FullScreenIntentNoticeHelper.KEY_PROMPTED_VERSION_CODE, 0))
  }

  @Test
  fun updateWithPermissionDenied_showsNoticeOnce() {
    prefs().edit().putInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 50).commit()

    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { false },
      installTimes = { freshInstallTimes },
    )
    assertTrue(shown)
    assertEquals(51, prefs().getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
    assertEquals(51, prefs().getInt(FullScreenIntentNoticeHelper.KEY_PROMPTED_VERSION_CODE, 0))
  }

  @Test
  fun updateWithPermissionGranted_doesNotShowNotice() {
    prefs().edit().putInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 50).commit()

    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { true },
      installTimes = { freshInstallTimes },
    )
    assertFalse(shown)
    assertEquals(51, prefs().getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
  }

  @Test
  fun sameVersionOpenedTwice_doesNotShowNoticeAgain() {
    prefs().edit().putInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 50).commit()

    val firstAfterUpdate = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { false },
      installTimes = { freshInstallTimes },
    )
    val secondSameVersion = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 51,
      canUseFullScreenIntent = { false },
      installTimes = { freshInstallTimes },
    )
    assertTrue(firstAfterUpdate)
    assertFalse(secondSameVersion)
  }

  @Test
  fun noStoredVersion_butPackageWasUpdated_showsNotice() {
    // The build that ships this helper finds no stored version code for an existing user.
    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 55,
      canUseFullScreenIntent = { false },
      installTimes = { updatedInstallTimes },
    )
    assertTrue("An update with no stored version code must still show the notice", shown)
    assertEquals(55, prefs().getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
    assertEquals(55, prefs().getInt(FullScreenIntentNoticeHelper.KEY_PROMPTED_VERSION_CODE, 0))

    val secondLaunch = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 55,
      canUseFullScreenIntent = { false },
      installTimes = { updatedInstallTimes },
    )
    assertFalse("The notice must stay one per version code", secondLaunch)
  }

  @Test
  fun noStoredVersion_andPackageWasUpdated_butPermissionGranted_staysQuiet() {
    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 55,
      canUseFullScreenIntent = { true },
      installTimes = { updatedInstallTimes },
    )
    assertFalse(shown)
    assertEquals(55, prefs().getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
    assertEquals(0, prefs().getInt(FullScreenIntentNoticeHelper.KEY_PROMPTED_VERSION_CODE, 0))
  }

  @Test
  fun noStoredVersion_andUpdateStampsAreUnknown_staysQuiet() {
    val shown = FullScreenIntentNoticeHelper.evaluateOnLaunch(
      context = context,
      currentVersionCode = 55,
      canUseFullScreenIntent = { false },
      installTimes = { FullScreenIntentNoticeHelper.InstallTimes(0L, 0L) },
    )
    assertFalse(shown)
    assertEquals(55, prefs().getInt(FullScreenIntentNoticeHelper.KEY_LAST_SEEN_VERSION_CODE, 0))
  }

  @Test
  fun installTimes_treatsShortGapAsFreshInstall_andLongGapAsUpgrade() {
    assertFalse(freshInstallTimes.isUpgrade)
    assertTrue(updatedInstallTimes.isUpgrade)
    assertFalse(
      FullScreenIntentNoticeHelper.InstallTimes(
        firstInstallTime = 1_700_000_000_000L,
        lastUpdateTime = 1_700_000_000_000L + 60_000L,
      ).isUpgrade,
    )
    assertFalse(FullScreenIntentNoticeHelper.InstallTimes(0L, 0L).isUpgrade)
  }
}
