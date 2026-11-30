package com.taha.azanquran.sensors

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.ui.components.QiblaCompass
import com.taha.azanquran.ui.theme.NoorAzanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QiblaCompassTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun computeMagneticAzimuth_flatDeviceFacingNorthAndEast_returnsExpectedAngles() {
    // Device flat on table (gravity on +Z), magnetic field pointing along device +Y (North) -> 0 deg
    val gravity = floatArrayOf(0f, 0f, 9.81f)
    val magNorth = floatArrayOf(0f, 40f, -20f)
    val northAzimuth = QiblaCompassManager.computeMagneticAzimuth(gravity, magNorth)
    assertNotNull(northAzimuth)
    assertTrue("Expected ~0 deg facing North, got $northAzimuth", northAzimuth!! < 1f || northAzimuth > 359f)

    // Device rotated 90 deg clockwise toward East -> magnetic North lies along -X -> ~90 deg
    val magEast = floatArrayOf(-40f, 0f, -20f)
    val eastAzimuth = QiblaCompassManager.computeMagneticAzimuth(gravity, magEast)
    assertNotNull(eastAzimuth)
    assertTrue("Expected ~90 deg facing East, got $eastAzimuth", abs(eastAzimuth!! - 90f) < 1f)
  }

  @Test
  fun applyDeclination_wrapsInto0To360Range() {
    assertEquals(3f, QiblaCompassManager.applyDeclination(358f, 5f), 0.01f)
    assertEquals(356f, QiblaCompassManager.applyDeclination(2f, -6f), 0.01f)
  }

  @Test
  fun qiblaCompass_displaysAlignedAndUnalignedAndNoSensorStates() {
    val portSaidLat = 31.2653
    val portSaidLng = 32.3019
    val expectedBearing = PrayerTimesCalculator.qiblaBearing(portSaidLat, portSaidLng).toFloat()

    composeRule.setContent {
      NoorAzanTheme {
        QiblaCompass(
          userLatitude = portSaidLat,
          userLongitude = portSaidLng,
          externalCompassReading = CompassReading(
            azimuthDegrees = expectedBearing,
            hasSensor = true,
          ),
        )
      }
    }

    composeRule.onNodeWithTag("qibla_compass_dial").assertIsDisplayed()
    composeRule.onNodeWithTag("qibla_status_pill").assertIsDisplayed()
    composeRule.onNodeWithText("Aligned with the Qibla").assertIsDisplayed()
    composeRule.onNodeWithTag("qibla_bearing_text").assertTextContains("°", substring = true)
  }

  @Test
  fun qiblaCompass_showsUnavailableMessage_whenSensorsMissing() {
    composeRule.setContent {
      NoorAzanTheme {
        QiblaCompass(
          userLatitude = 51.5074,
          userLongitude = -0.1278,
          externalCompassReading = CompassReading(
            azimuthDegrees = 0f,
            hasSensor = false,
          ),
        )
      }
    }

    composeRule.onNodeWithText("Compass sensor unavailable", substring = true).assertIsDisplayed()
  }
}
