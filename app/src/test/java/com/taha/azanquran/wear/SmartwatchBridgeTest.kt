package com.taha.azanquran.wear

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.SmartwatchMirrorPrefs
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.ui.components.SmartwatchBridgeSheet
import com.taha.azanquran.ui.theme.NoorAzanTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartwatchBridgeTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var context: Context

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    context = app
    Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    SmartwatchBridgeManager.resetTestHooks()
    SmartwatchMirrorPrefs.setMirrorEnabled(context, true)
    SmartwatchMirrorPrefs.setForceAllWatches(context, false)
  }

  @After
  fun tearDown() {
    SmartwatchBridgeManager.resetTestHooks()
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun detectEnvironment_recognizesWearOsAndThirdPartyWatchCompanionsAndBluetooth() = runBlocking {
    SmartwatchBridgeManager.wearOsNodesProvider = { listOf("Galaxy Watch6") }
    SmartwatchBridgeManager.installedPackagesProvider = {
      setOf("com.samsung.android.app.watchmanager", "com.huawei.health", "com.huami.watch.hmwatchmanager")
    }
    SmartwatchBridgeManager.bluetoothDeviceNamesProvider = { listOf("Amazfit GTR 4") }

    val env = SmartwatchBridgeManager.detectEnvironment(context)

    assertTrue(env.hasWearOsNodes)
    assertTrue(env.hasCompanionApps)
    assertTrue(env.hasBluetoothDevice)
    assertEquals(3, env.installedCompanions.size)
    assertTrue(SmartwatchBridgeManager.shouldAutoMirrorAzan(context))
  }

  @Test
  fun pushWatchScheduleNotification_postsNonOngoingBridgedCardForAnySmartwatch() {
    val settings = UserAppSettings(language = AppLanguage.AR)
    val posted = SmartwatchBridgeManager.pushWatchScheduleNotification(
      context = context,
      settings = settings,
      forceNotify = true,
      nowMillis = 1_735_689_600_000L,
    )
    assertTrue(posted)

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)
    val watchNotif = shadowNm.getNotification(SmartwatchBridgeManager.NOTIFICATION_ID_WATCH_SCHEDULE)
    assertNotNull("Expected universal smartwatch schedule notification", watchNotif)
    assertEquals(
      "Watch schedule card MUST NOT be ongoing so third-party watches mirror it",
      0,
      watchNotif.flags and Notification.FLAG_ONGOING_EVENT,
    )
    val extras = watchNotif.extras
    val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
    assertTrue("Schedule card should include Qibla angle", bigText.contains("القبلة"))
  }

  @Test
  fun postAndCancelAzanWatchMirrorAlert_mirrorsWhenForceAllEnabledAndClearsCleanly() {
    SmartwatchBridgeManager.installedPackagesProvider = { emptySet() }
    SmartwatchBridgeManager.bluetoothDeviceNamesProvider = { emptyList() }
    SmartwatchMirrorPrefs.setForceAllWatches(context, true)

    SmartwatchBridgeManager.postAzanWatchMirrorAlertIfEnabled(
      context = context,
      prayerDisplay = "الفجر",
      formattedTime = "05:00",
      cityName = "القاهرة",
      language = AppLanguage.AR,
      prayerEnum = PrayerName.FAJR,
      requireSmartFajrChallenge = false,
    )

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)
    val alertNotif = shadowNm.getNotification(SmartwatchBridgeManager.NOTIFICATION_ID_AZAN_MIRROR)
    assertNotNull("Expected non-ongoing watch Azan mirror notification", alertNotif)
    assertEquals(0, alertNotif.flags and Notification.FLAG_ONGOING_EVENT)

    SmartwatchBridgeManager.cancelAzanWatchMirrorAlert(context)
    assertNull(shadowNm.getNotification(SmartwatchBridgeManager.NOTIFICATION_ID_AZAN_MIRROR))
  }

  @Test
  fun smartwatchBridgeSheet_displaysDetectedCompanionAndSyncsToAnyWatch() {
    SmartwatchBridgeManager.wearOsNodesProvider = { emptyList() }
    SmartwatchBridgeManager.installedPackagesProvider = { setOf("com.huawei.health") }
    SmartwatchBridgeManager.bluetoothDeviceNamesProvider = { listOf("HUAWEI WATCH GT 4") }

    var mirrorEnabled = true
    var forceAll = false
    var callbackMessage: String? = null

    composeRule.setContent {
      NoorAzanTheme {
        SmartwatchBridgeSheet(
          settings = UserAppSettings(
            language = AppLanguage.AR,
            smartwatchMirrorEnabled = mirrorEnabled,
            smartwatchForceAllWatches = forceAll,
          ),
          onMirrorToggle = { mirrorEnabled = it },
          onForceAllToggle = { forceAll = it },
          onSyncAllResult = { callbackMessage = it },
          onDismiss = {},
        )
      }
    }

    composeRule.waitUntil(timeoutMillis = 3_000L) {
      composeRule.onAllNodesWithTag("smartwatch_open_companion_0").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("smartwatch_bridge_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("smartwatch_open_companion_0")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("Huawei Health (هواوي)", substring = true)

    composeRule.onNodeWithTag("settings_smartwatch_force_all_switch").performScrollTo().performClick()
    assertTrue(forceAll)

    composeRule.onNodeWithTag("smartwatch_sync_now_button").performScrollTo().performClick()
    composeRule.waitUntil(timeoutMillis = 3_000L) {
      callbackMessage != null
    }
    composeRule.onNodeWithTag("smartwatch_sync_result_banner").performScrollTo().assertIsDisplayed()
    assertFalse(callbackMessage.isNullOrBlank())
  }
}
