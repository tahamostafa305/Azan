package com.taha.azanquran.location

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import android.os.Looper
import com.taha.azanquran.data.local.NoorAzanDatabase
import com.taha.azanquran.data.local.OfflineScheduleRepository
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.ui.components.NearbyMosquesMapBottomSheet
import com.taha.azanquran.ui.components.NearbyMosquesMapState
import com.taha.azanquran.ui.components.localizedNearbySearchError
import com.taha.azanquran.ui.theme.NoorAzanTheme
import com.taha.azanquran.ui.viewmodel.PrayerDashboardViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NearbyMosquesMapTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun mosqueFinderHelper_buildsCoordinateUrlsAndDirectionsIntents() {
    val searchIntents = MosqueFinderHelper.buildMosqueSearchIntents(
      context = context,
      latitude = 30.0444,
      longitude = 31.2357,
      cityName = "Cairo",
    )
    assertEquals(3, searchIntents.size)
    assertEquals(
      "https://www.google.com/maps/search/mosque/@30.044400,31.235700,15z",
      searchIntents[1].data.toString(),
    )
    assertTrue(searchIntents[2].data.toString().contains("Cairo"))
    assertTrue(searchIntents[2].data.toString().endsWith("#map=15/30.044400/31.235700"))

    val directionIntents = MosqueFinderHelper.buildMosqueDirectionsIntents(
      context = context,
      latitude = 30.0444,
      longitude = 31.2357,
      mosqueName = "Al-Azhar Mosque",
    )
    assertEquals(4, directionIntents.size)
    assertTrue(directionIntents.all { it.action == Intent.ACTION_VIEW })
    assertTrue(directionIntents[0].data.toString().startsWith("geo:30.044400,31.235700"))
    assertEquals("google.navigation:q=30.044400,31.235700", directionIntents[1].data.toString())
    assertEquals(
      "https://www.google.com/maps/dir/?api=1&destination=30.044400,31.235700",
      directionIntents[2].data.toString(),
    )
    assertTrue(directionIntents[3].data.toString().startsWith("https://www.openstreetmap.org/directions?to=30.044400,31.235700"))
  }

  @Test
  fun geoMath_calculatesDistanceBearingAndLocalizedLabels() {
    val dist = GeoMath.distanceMetersBetween(31.2653, 32.3019, 31.2743, 32.3019)
    // ~1 km north
    assertTrue(dist in 950.0..1050.0)

    val bearing = GeoMath.bearingDegreesBetween(31.2653, 32.3019, 31.2743, 32.3019)
    assertTrue(bearing < 5.0 || bearing > 355.0)
    assertEquals("N", GeoMath.cardinalLabel(bearing, isArabic = false))
    assertEquals("ش", GeoMath.cardinalLabel(bearing, isArabic = true))

    assertEquals("450 m", GeoMath.formatDistance(450.0, isArabic = false))
    assertEquals("450 م", GeoMath.formatDistance(450.0, isArabic = true))
    assertEquals("1.5 km", GeoMath.formatDistance(1500.0, isArabic = false))
    assertEquals("1.5 كم", GeoMath.formatDistance(1500.0, isArabic = true))
  }

  @Test
  fun nearbyMosqueRepository_parsesDeduplicatesFailsOverAndCaches() = runBlocking {
    val sampleJson = """
      {
        "elements": [
          {
            "type": "node",
            "id": 101,
            "lat": 31.2680,
            "lon": 32.3050,
            "tags": {
              "name": "Masjid Al-Noor",
              "name:ar": "مسجد النور",
              "name:en": "Al-Noor Mosque",
              "addr:street": "El Gomhoria St",
              "addr:city": "Port Said"
            }
          },
          {
            "type": "way",
            "id": 102,
            "center": { "lat": 31.2681, "lon": 32.30505 },
            "tags": {
              "name:en": "Al-Noor Mosque",
              "name:ar": "مسجد النور"
            }
          },
          {
            "type": "relation",
            "id": 103,
            "center": { "lat": 31.2660, "lon": 32.3022 },
            "tags": {
              "name": "Masjid Al-Rahman",
              "name:ar": "مسجد الرحمن",
              "addr:suburb": "Al-Sharq"
            }
          }
        ]
      }
    """.trimIndent()

    var callCount = 0
    val repo = NearbyMosqueRepository { endpoint, _ ->
      callCount++
      if (endpoint.contains("overpass-api.de")) {
        error("Primary Overpass timeout")
      }
      sampleJson
    }

    // 1. Primary fails -> mirror succeeds; node+way duplicate deduped; sorted nearest first
    val first = repo.searchNearbyMosques(
      latitude = 31.2653,
      longitude = 32.3019,
      radiusMeters = 5000,
      preferArabicNames = false,
    )
    assertTrue(first.isFromNetwork)
    assertEquals(2, callCount) // primary + mirror
    assertEquals(2, first.mosques.size)
    assertEquals("Masjid Al-Rahman", first.mosques[0].name)
    assertEquals("Al-Noor Mosque", first.mosques[1].name)
    assertEquals("El Gomhoria St, Port Said", first.mosques[1].address)
    assertTrue(first.mosques[0].distanceMeters < first.mosques[1].distanceMeters)

    // 2. Subsequent call hits cache without extra HTTP calls
    val cached = repo.searchNearbyMosques(
      latitude = 31.2653,
      longitude = 32.3019,
      radiusMeters = 5000,
      preferArabicNames = false,
    )
    assertEquals(2, callCount)
    assertEquals(2, cached.mosques.size)

    // 3. Arabic preference resolves name:ar
    val arabicResult = repo.searchNearbyMosques(
      latitude = 31.2653,
      longitude = 32.3019,
      radiusMeters = 5000,
      preferArabicNames = true,
    )
    assertEquals("مسجد الرحمن", arabicResult.mosques[0].name)
    assertEquals("مسجد النور", arabicResult.mosques[1].name)

    // 4. All endpoints failing returns error result gracefully
    val offlineRepo = NearbyMosqueRepository { _, _ -> error("No internet") }
    val offlineResult = offlineRepo.searchNearbyMosques(31.2653, 32.3019)
    assertFalse(offlineResult.isFromNetwork)
    assertTrue(offlineResult.mosques.isEmpty())
    assertNotNull(offlineResult.errorMessage)
  }

  @Test
  fun nearbyMosquesMapSheet_supportsFilteringRadiusSaveDirectionsAndInlineBanner() {
    val pins = listOf(
      NearbyMosquePin(
        id = "node:1",
        name = "Masjid Al-Rahman",
        address = "Corniche Rd",
        latitude = 31.2660,
        longitude = 32.3022,
        distanceMeters = 120.0,
        bearingDegrees = 20.0,
      ),
      NearbyMosquePin(
        id = "node:2",
        name = "Quba Grand Mosque",
        address = "23 July St",
        latitude = 31.2700,
        longitude = 32.3100,
        distanceMeters = 980.0,
        bearingDegrees = 65.0,
      ),
    )

    var selectedRadius = 5000
    var savedPin: NearbyMosquePin? = null
    var directedPin: NearbyMosquePin? = null
    var externalClicked = false
    var gpsRefreshed = false

    composeRule.setContent {
      NoorAzanTheme {
        NearbyMosquesMapBottomSheet(
          mapState = NearbyMosquesMapState(
            isOpen = true,
            centerLatitude = 31.2653,
            centerLongitude = 32.3019,
            cityName = "Port Said",
            radiusMeters = 5000,
            mosques = pins,
            isFromNetwork = true,
            externalLaunchMessage = "External maps app unavailable",
          ),
          savedMosqueNames = setOf("Masjid Al-Rahman"),
          qiblaBearingDegrees = 136.0,
          hasLocationPermission = true,
          language = AppLanguage.EN,
          onSelectRadius = { selectedRadius = it },
          onRetrySearch = {},
          onRefreshGps = { gpsRefreshed = true },
          onRequestLocationPermission = {},
          onSaveMosque = { savedPin = it },
          onOpenDirections = { directedPin = it },
          onOpenExternalMap = { externalClicked = true },
          onDismissStatusBanner = {},
          onDismiss = {},
          enableWebView = false,
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("nearby_mosques_map_sheet").assertIsDisplayed()

    composeRule.onNodeWithTag("map_refresh_gps_button").performScrollTo().performClick()
    assertTrue(gpsRefreshed)

    composeRule.onNodeWithTag("map_radius_10000").performScrollTo().performClick()
    assertEquals(10_000, selectedRadius)

    composeRule.onNodeWithTag("map_inline_status_banner").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("map_radar_canvas").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("map_mosque_card_0").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Saved").assertIsDisplayed()

    composeRule.onNodeWithTag("map_search_input").performScrollTo().performTextInput("Quba")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("map_mosque_card_0").performScrollTo().assertTextContains("Quba Grand Mosque", substring = true)

    composeRule.onNodeWithTag("map_save_0").performScrollTo().performClick()
    assertEquals("Quba Grand Mosque", savedPin?.name)

    composeRule.onNodeWithTag("map_directions_0").performScrollTo().performClick()
    assertEquals("Quba Grand Mosque", directedPin?.name)

    composeRule.onNodeWithTag("map_open_external_button").performScrollTo().performClick()
    assertTrue(externalClicked)
  }

  @Test
  fun nearbyMosqueRepository_failsOverToNominatimAndPhotonAndFiltersNonMosques() = runBlocking {
    val nominatimJson = """
      [
        {
          "place_id": 11,
          "osm_type": "node",
          "osm_id": 5001,
          "lat": "30.0455",
          "lon": "31.2365",
          "category": "amenity",
          "type": "place_of_worship",
          "name": "Omar Makram Mosque",
          "display_name": "Omar Makram Mosque, Tahrir, Cairo",
          "namedetails": { "name:ar": "مسجد عمر مكرم", "name:en": "Omar Makram Mosque" },
          "extratags": { "religion": "muslim" },
          "address": { "road": "Tahrir Sq", "city": "Cairo" }
        },
        {
          "place_id": 12,
          "osm_type": "node",
          "osm_id": 5002,
          "lat": "30.0460",
          "lon": "31.2370",
          "category": "amenity",
          "type": "place_of_worship",
          "name": "St. Mark Cathedral",
          "display_name": "St. Mark Cathedral, Cairo",
          "extratags": { "religion": "christian" }
        }
      ]
    """.trimIndent()

    val photonJson = """
      {
        "features": [
          {
            "geometry": { "coordinates": [31.2625, 30.0457] },
            "properties": {
              "osm_type": "W",
              "osm_id": 9001,
              "osm_key": "amenity",
              "osm_value": "place_of_worship",
              "name": "الجامع الأزهر",
              "street": "El Azhar St",
              "city": "Cairo"
            }
          },
          {
            "geometry": { "coordinates": [31.2400, 30.0500] },
            "properties": {
              "osm_type": "N",
              "osm_id": 9002,
              "osm_key": "leisure",
              "osm_value": "park",
              "name": "City Park"
            }
          }
        ]
      }
    """.trimIndent()

    // 1. Overpass fails -> Nominatim succeeds and filters out Christian cathedral
    val nomRepo = NearbyMosqueRepository(
      executor = OverpassQueryExecutor { _, _ -> error("Overpass 429") },
      getExecutor = HttpGetExecutor { url ->
        if (url.contains("nominatim")) nominatimJson else error("Unexpected URL")
      },
      appContext = context,
    )
    val nomResult = nomRepo.searchNearbyMosques(
      latitude = 30.0444,
      longitude = 31.2357,
      radiusMeters = 5000,
      preferArabicNames = true,
    )
    assertTrue(nomResult.isFromNetwork)
    assertNull(nomResult.errorMessage)
    assertEquals(1, nomResult.mosques.size)
    assertEquals("مسجد عمر مكرم", nomResult.mosques[0].name)
    assertEquals("Tahrir Sq, Cairo", nomResult.mosques[0].address)

    // 2. Subsequent completely offline query uses saved disk snapshot gracefully without error
    val offlineWithDiskRepo = NearbyMosqueRepository(
      executor = OverpassQueryExecutor { _, _ -> error("Offline") },
      getExecutor = HttpGetExecutor { _ -> error("Offline") },
      appContext = context,
    )
    val diskResult = offlineWithDiskRepo.searchNearbyMosques(
      latitude = 30.0444,
      longitude = 31.2357,
      radiusMeters = 5000,
      preferArabicNames = true,
    )
    assertFalse(diskResult.isFromNetwork)
    assertNull(diskResult.errorMessage)
    assertEquals(1, diskResult.mosques.size)
    assertEquals("مسجد عمر مكرم", diskResult.mosques[0].name)

    // 3. Overpass + Nominatim fail -> Photon succeeds and extracts Arabic mosque while ignoring park
    val photonRepo = NearbyMosqueRepository(
      executor = OverpassQueryExecutor { _, _ -> error("Overpass 504") },
      getExecutor = HttpGetExecutor { url ->
        if (url.contains("photon.komoot.io")) photonJson else error("Nominatim 429")
      },
    )
    val photonResult = photonRepo.searchNearbyMosques(
      latitude = 30.0450,
      longitude = 31.2500,
      radiusMeters = 5000,
      preferArabicNames = true,
    )
    assertTrue(photonResult.isFromNetwork)
    assertEquals(1, photonResult.mosques.size)
    assertEquals("الجامع الأزهر", photonResult.mosques[0].name)
  }

  @Test
  fun prayerDashboardViewModel_usesFreshArabicLanguageAndCityWhenOpeningNearbyMap() = runBlocking {
    val db = NoorAzanDatabase.getInstance(context)
    val settingsRepo = SettingsRepository(context, db.prayerSettingsDao())
    settingsRepo.ensureDefaultsSeeded()
    val cairo = TravelerCity(
      id = "cairo_eg",
      name = "القاهرة",
      country = "مصر",
      latitude = 30.0444,
      longitude = 31.2357,
      timeZoneId = "Africa/Cairo",
    )
    settingsRepo.selectCity(cairo, fromGps = false)
    settingsRepo.setLanguage(AppLanguage.AR)

    val failingRepo = NearbyMosqueRepository(
      executor = OverpassQueryExecutor { _, _ -> error("No internet") },
      getExecutor = null,
    )
    val viewModel = PrayerDashboardViewModel(
      appContext = context,
      settingsRepository = settingsRepo,
      offlineRepository = OfflineScheduleRepository(db.offlineScheduleDao()),
      nearbyMosqueRepository = failingRepo,
    )

    val collectJob = launch { viewModel.uiState.collect {} }

    // Even without an external collector on viewModel.settings, opening Nearby Mosques must use Arabic & Cairo
    viewModel.openNearbyMosquesMap()
    repeat(20) {
      shadowOf(Looper.getMainLooper()).idle()
      delay(40)
      val state = viewModel.uiState.value.nearbyMosquesMap
      if (state.isOpen && !state.isLoading && state.errorMessage != null) return@repeat
    }

    val mapState = viewModel.uiState.value.nearbyMosquesMap
    collectJob.cancel()
    viewModel.awaitInitForTests()
    com.taha.azanquran.notifications.PrayerNotificationService.cancelAll(context)
    assertTrue(mapState.isOpen)
    assertEquals("القاهرة", mapState.cityName)
    assertEquals(30.0444, mapState.centerLatitude, 0.001)
    assertEquals(localizedNearbySearchError(AppLanguage.AR), mapState.errorMessage)
  }

  @Test
  fun nearbyMosqueRepository_failsOverToArcGisGeosearchAndHandlesOverpassTimeoutRemark() = runBlocking {
    val arcgisJson = """
      {
        "candidates": [
          {
            "address": "Al-Salam Mosque, El Gomhoria St, Port Said",
            "location": { "x": 32.3035, "y": 31.2665 },
            "attributes": {
              "PlaceName": "مسجد السلام",
              "Place_addr": "شارع الجمهورية، بورسعيد",
              "Type": "Mosque"
            }
          },
          {
            "address": "St. Eugenia Church, Port Said",
            "location": { "x": 32.3040, "y": 31.2670 },
            "attributes": {
              "PlaceName": "St. Eugenia Church",
              "Place_addr": "Port Said",
              "Type": "Church"
            }
          }
        ]
      }
    """.trimIndent()

    val remarkTimeoutJson = """{"elements": [], "remark": "runtime error: Query timed out in query at line 3"}"""
    val validMirrorJson = """
      {
        "elements": [
          {
            "type": "node",
            "id": 777,
            "lat": 31.2661,
            "lon": 32.3025,
            "tags": { "name:ar": "مسجد التوفيقي", "name:en": "Al-Tawfiqi Mosque" }
          }
        ]
      }
    """.trimIndent()

    // 1. Overpass soft-timeout remark fails over cleanly to the next mirror
    var mirrorCalls = 0
    val remarkRepo = NearbyMosqueRepository { endpoint, _ ->
      mirrorCalls++
      if (endpoint.contains("overpass-api.de")) remarkTimeoutJson else validMirrorJson
    }
    val remarkRes = remarkRepo.searchNearbyMosques(31.2653, 32.3019, 5000, preferArabicNames = true)
    assertTrue(remarkRes.isFromNetwork)
    assertEquals(2, mirrorCalls)
    assertEquals(1, remarkRes.mosques.size)
    assertEquals("مسجد التوفيقي", remarkRes.mosques[0].name)

    // 2. Overpass + Photon + Nominatim fail -> ArcGIS Geosearch succeeds and filters out churches
    val arcgisRepo = NearbyMosqueRepository(
      executor = OverpassQueryExecutor { _, _ -> error("Overpass down") },
      getExecutor = HttpGetExecutor { url ->
        if (url.contains("geocode.arcgis.com")) arcgisJson else error("Other provider down")
      },
    )
    val arcgisRes = arcgisRepo.searchNearbyMosques(31.2653, 32.3019, 5000, preferArabicNames = true)
    assertTrue(arcgisRes.isFromNetwork)
    assertNull(arcgisRes.errorMessage)
    assertEquals(1, arcgisRes.mosques.size)
    assertEquals("مسجد السلام", arcgisRes.mosques[0].name)
    assertEquals("شارع الجمهورية، بورسعيد", arcgisRes.mosques[0].address)
  }

  @Test
  fun nativeSlippyMap_projectionAndInteractiveControlsWorkCleanly() {
    val lat = 31.2653
    val lng = 32.3019
    val px = com.taha.azanquran.ui.components.WebMercatorMath.lngToPixelX(lng, 14, 256.0)
    val py = com.taha.azanquran.ui.components.WebMercatorMath.latToPixelY(lat, 14, 256.0)
    assertEquals(lng, com.taha.azanquran.ui.components.WebMercatorMath.pixelXToLng(px, 14, 256.0), 0.0001)
    assertEquals(lat, com.taha.azanquran.ui.components.WebMercatorMath.pixelYToLat(py, 14, 256.0), 0.0001)
    assertTrue(com.taha.azanquran.ui.components.WebMercatorMath.metersPerPixel(lat, 14, 256.0) in 5.0..12.0)

    composeRule.setContent {
      NoorAzanTheme {
        NearbyMosquesMapBottomSheet(
          mapState = NearbyMosquesMapState(
            isOpen = true,
            centerLatitude = lat,
            centerLongitude = lng,
            cityName = "بورسعيد",
            radiusMeters = 5000,
            mosques = listOf(
              NearbyMosquePin(
                id = "node:10",
                name = "مسجد السلام",
                address = "بورسعيد",
                latitude = 31.2665,
                longitude = 32.3035,
                distanceMeters = 200.0,
                bearingDegrees = 45.0,
              )
            ),
            isFromNetwork = true,
          ),
          savedMosqueNames = emptySet(),
          qiblaBearingDegrees = 144.0,
          hasLocationPermission = true,
          language = AppLanguage.AR,
          onSelectRadius = {},
          onRetrySearch = {},
          onRefreshGps = {},
          onRequestLocationPermission = {},
          onSaveMosque = {},
          onOpenDirections = {},
          onOpenExternalMap = {},
          onDismissStatusBanner = {},
          onDismiss = {},
          enableWebView = false,
        )
      }
    }

    composeRule.waitForIdle()
    // Switch from Radar to Native Interactive Map mode and verify zoom/recenter controls
    composeRule.onNodeWithTag("map_mode_osm_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("map_native_tile_canvas").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("map_zoom_in_button").performClick()
    composeRule.onNodeWithTag("map_zoom_out_button").performClick()
    composeRule.onNodeWithTag("map_recenter_button").performClick()
  }
}

