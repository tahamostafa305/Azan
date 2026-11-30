package com.taha.azanquran.domain.prayer

import com.taha.azanquran.data.local.PrayerSettingsEntity
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.TravelerCity
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive prayer time accuracy, DST, calculation method, and polar/high-latitude tests
 * covering Port Said, Cairo, London, Reykjavik, Tromso, and Longyearbyen across all seasons.
 */
class PrayerTimesGlobalAccuracyTest {

  private data class TestCity(
    val name: String,
    val country: String,
    val lat: Double,
    val lng: Double,
    val tzId: String,
    val method: CalculationMethod,
  )

  private val cities = listOf(
    TestCity("Port Said", "Egypt", 31.2653, 32.3019, "Africa/Cairo", CalculationMethod.EGYPT),
    TestCity("Cairo", "Egypt", 30.0444, 31.2357, "Africa/Cairo", CalculationMethod.EGYPT),
    TestCity("London", "United Kingdom", 51.5074, -0.1278, "Europe/London", CalculationMethod.MWL),
    TestCity("Reykjavik", "Iceland", 64.1466, -21.9426, "Atlantic/Reykjavik", CalculationMethod.MWL),
    TestCity("Tromso", "Norway", 69.6492, 18.9553, "Europe/Oslo", CalculationMethod.MWL),
    TestCity("Longyearbyen", "Norway", 78.2232, 15.6267, "Arctic/Longyearbyen", CalculationMethod.MWL),
  )

  private val seasonalDates = listOf(
    Triple(2026, 1, 15),   // Mid-winter
    Triple(2026, 3, 21),   // Spring equinox
    Triple(2026, 6, 21),   // Summer solstice (midnight sun in Arctic)
    Triple(2026, 9, 22),   // Autumn equinox
    Triple(2026, 12, 21),  // Winter solstice (polar night in Arctic)
  )

  @Test
  fun allSixGlobalCities_produceValidStrictlyOrderedTimesAcrossAllSeasonsAndPreserveCoordinates() {
    for (city in cities) {
      for ((year, month, day) in seasonalDates) {
        val schedule = PrayerTimesCalculator.calculateDay(
          year = year,
          month = month,
          day = day,
          latitude = city.lat,
          longitude = city.lng,
          timeZoneId = city.tzId,
          cityName = city.name,
          country = city.country,
          method = city.method,
          asrJuristic = AsrJuristic.STANDARD,
          use24Hour = true,
          highLatitudeRule = HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT,
        )

        // Original coordinates must ALWAYS be preserved (never silently overwritten)
        assertEquals("Latitude mutated for ${city.name}", city.lat, schedule.latitude, 0.0001)
        assertEquals("Longitude mutated for ${city.name}", city.lng, schedule.longitude, 0.0001)
        assertEquals(6, schedule.entries.size)

        // Strict monotonic chronological order across Fajr -> Sunrise -> Dhuhr -> Asr -> Maghrib -> Isha
        for (i in 0 until schedule.entries.lastIndex) {
          val cur = schedule.entries[i]
          val next = schedule.entries[i + 1]
          assertTrue(
            "${city.name} $year-$month-$day: ${cur.prayer} (${cur.formattedTime}) must be before ${next.prayer} (${next.formattedTime})",
            cur.epochMillis < next.epochMillis,
          )
        }

        // Verify night milestones and Room getPrayersForDate also succeed without throwing
        val cal = Calendar.getInstance(TimeZone.getTimeZone(city.tzId)).apply {
          set(year, month - 1, day, 12, 0, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val settings = UserAppSettings(
          calculationMethod = city.method,
          activeCity = TravelerCity(
            id = city.name.lowercase(),
            name = city.name,
            country = city.country,
            latitude = city.lat,
            longitude = city.lng,
            timeZoneId = city.tzId,
          ),
        )
        val milestones = PrayerTimesCalculator.calculateNightMilestones(settings, cal.time)
        assertTrue(milestones.imsakMillis < milestones.duhaMillis)
        assertTrue(milestones.midnightMillis < milestones.lastThirdMillis)

        val entity = PrayerSettingsEntity(
          cityName = city.name,
          countryName = city.country,
          latitude = city.lat,
          longitude = city.lng,
          timeZoneId = city.tzId,
        )
        val scheduled = PrayerTimesCalculator.getPrayersForDate(entity, cal.time)
        assertEquals(5, scheduled.size)
        assertTrue(scheduled[0].triggerAtMillis < scheduled[4].triggerAtMillis)
      }
    }
  }

  @Test
  fun normalLatitudeCities_neverTriggerPolarApproximationAndMatchAstronomicalWindows() {
    val portSaid = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 3,
      day = 21,
      latitude = 31.2653,
      longitude = 32.3019,
      timeZoneId = "Africa/Cairo",
      cityName = "Port Said",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
    )
    assertFalse(portSaid.isPolarApproximation)
    assertEquals(null, portSaid.polarApproximationLatitude)
    val psFajr = portSaid.entries.first { it.prayer == PrayerName.FAJR }
    val psDhuhr = portSaid.entries.first { it.prayer == PrayerName.DHUHR }
    val psMaghrib = portSaid.entries.first { it.prayer == PrayerName.MAGHRIB }
    assertTrue("Port Said Fajr around 04:20-04:50, was ${psFajr.formattedTime}", psFajr.hour24 == 4)
    assertTrue("Port Said Dhuhr around 11:50-12:15, was ${psDhuhr.formattedTime}", psDhuhr.hour24 in 11..12)
    assertTrue("Port Said Maghrib around 17:55-18:20, was ${psMaghrib.formattedTime}", psMaghrib.hour24 in 17..18)

    val cairo = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 3,
      day = 21,
      latitude = 30.0444,
      longitude = 31.2357,
      timeZoneId = "Africa/Cairo",
      cityName = "Cairo",
      country = "Egypt",
      method = CalculationMethod.EGYPT,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
    )
    assertFalse(cairo.isPolarApproximation)
    val cairoDhuhr = cairo.entries.first { it.prayer == PrayerName.DHUHR }
    // Cairo is ~1.07° west of Port Said -> Dhuhr is ~4 minutes later
    val dhuhrDiffMin = (cairoDhuhr.epochMillis - psDhuhr.epochMillis) / 60_000L
    assertTrue("Expected Cairo Dhuhr 2..6 min after Port Said, got $dhuhrDiffMin min", dhuhrDiffMin in 2L..6L)

    val london = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 6,
      day = 21,
      latitude = 51.5074,
      longitude = -0.1278,
      timeZoneId = "Europe/London",
      cityName = "London",
      country = "United Kingdom",
      method = CalculationMethod.MWL,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
    )
    assertFalse(london.isPolarApproximation)
    val londonDhuhr = london.entries.first { it.prayer == PrayerName.DHUHR }
    // London in June is BST (UTC+1) -> solar noon around 13:02
    assertEquals(13, londonDhuhr.hour24)
  }

  @Test
  fun arcticCities_useExactCoordinatesAtEquinoxAndTransparentApproximationDuringPolarDayOrNight() {
    // Tromso (69.65° N) at Spring Equinox HAS natural sunrise & sunset -> MUST NOT silently clamp!
    val tromsoEquinox = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 3,
      day = 21,
      latitude = 69.6492,
      longitude = 18.9553,
      timeZoneId = "Europe/Oslo",
      cityName = "Tromso",
      country = "Norway",
      method = CalculationMethod.MWL,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
    )
    assertFalse(
      "Tromso at equinox has natural sunrise/sunset and must not be silently clamped",
      tromsoEquinox.isPolarApproximation,
    )
    assertEquals(69.6492, tromsoEquinox.latitude, 0.0001)

    // Tromso & Longyearbyen during Summer Solstice (midnight sun) & Winter Solstice (polar night)
    // have no natural sunrise/sunset -> must transparently report isPolarApproximation = true
    val longyearbyenSummer = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 6,
      day = 21,
      latitude = 78.2232,
      longitude = 15.6267,
      timeZoneId = "Arctic/Longyearbyen",
      cityName = "Longyearbyen",
      country = "Norway",
      method = CalculationMethod.MWL,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
    )
    assertTrue(longyearbyenSummer.isPolarApproximation)
    assertNotNull(longyearbyenSummer.polarApproximationLatitude)
    assertEquals(78.2232, longyearbyenSummer.latitude, 0.0001)
    assertEquals(15.6267, longyearbyenSummer.longitude, 0.0001)

    val longyearbyenWinter = PrayerTimesCalculator.calculateDay(
      year = 2026,
      month = 12,
      day = 21,
      latitude = 78.2232,
      longitude = 15.6267,
      timeZoneId = "Arctic/Longyearbyen",
      cityName = "Longyearbyen",
      country = "Norway",
      method = CalculationMethod.MWL,
      asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true,
    )
    assertTrue(longyearbyenWinter.isPolarApproximation)
    assertNotNull(longyearbyenWinter.polarApproximationLatitude)
  }

  @Test
  fun allCalculationMethods_asrJuristic_highLatitudeRules_andDstWorkAccurately() {
    for (method in CalculationMethod.entries) {
      val s = PrayerTimesCalculator.calculateDay(
        year = 2026,
        month = 5,
        day = 10,
        latitude = 30.0444,
        longitude = 31.2357,
        timeZoneId = "Africa/Cairo",
        cityName = "Cairo",
        country = "Egypt",
        method = method,
        asrJuristic = AsrJuristic.STANDARD,
        use24Hour = true,
      )
      assertEquals(method, s.method)
      assertEquals(6, s.entries.size)
    }

    // Hanafi Asr is strictly later than Shafi/Standard Asr
    val shafi = PrayerTimesCalculator.calculateDay(
      year = 2026, month = 5, day = 10, latitude = 30.0444, longitude = 31.2357,
      timeZoneId = "Africa/Cairo", cityName = "Cairo", country = "Egypt",
      method = CalculationMethod.EGYPT, asrJuristic = AsrJuristic.STANDARD,
    )
    val hanafi = PrayerTimesCalculator.calculateDay(
      year = 2026, month = 5, day = 10, latitude = 30.0444, longitude = 31.2357,
      timeZoneId = "Africa/Cairo", cityName = "Cairo", country = "Egypt",
      method = CalculationMethod.EGYPT, asrJuristic = AsrJuristic.HANAFI,
    )
    val shafiAsr = shafi.entries.first { it.prayer == PrayerName.ASR }.epochMillis
    val hanafiAsr = hanafi.entries.first { it.prayer == PrayerName.ASR }.epochMillis
    assertTrue("Hanafi Asr must be later than Shafi Asr", hanafiAsr > shafiAsr + 20 * 60_000L)

    // All 3 high latitude rules work cleanly on Reykjavik summer
    for (rule in HighLatitudeRuleOption.entries) {
      val reyk = PrayerTimesCalculator.calculateDay(
        year = 2026, month = 6, day = 21, latitude = 64.1466, longitude = -21.9426,
        timeZoneId = "Atlantic/Reykjavik", cityName = "Reykjavik", country = "Iceland",
        method = CalculationMethod.MWL, asrJuristic = AsrJuristic.STANDARD,
        highLatitudeRule = rule,
      )
      assertEquals(6, reyk.entries.size)
      assertTrue(reyk.entries.first().epochMillis < reyk.entries.last().epochMillis)
    }

    // Manual Summer Time / DST shifts display hour by +1 when OS TZ is NOT in DST,
    // without corrupting astronomical UTC epochMillis
    val standardWinter = PrayerTimesCalculator.calculateDay(
      year = 2026, month = 1, day = 15, latitude = 30.0444, longitude = 31.2357,
      timeZoneId = "Africa/Cairo", cityName = "Cairo", country = "Egypt",
      method = CalculationMethod.EGYPT, asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true, isSummerTimeActive = false,
    )
    val manualDstWinter = PrayerTimesCalculator.calculateDay(
      year = 2026, month = 1, day = 15, latitude = 30.0444, longitude = 31.2357,
      timeZoneId = "Africa/Cairo", cityName = "Cairo", country = "Egypt",
      method = CalculationMethod.EGYPT, asrJuristic = AsrJuristic.STANDARD,
      use24Hour = true, isSummerTimeActive = true,
    )
    val dhuhrStd = standardWinter.entries.first { it.prayer == PrayerName.DHUHR }
    val dhuhrDst = manualDstWinter.entries.first { it.prayer == PrayerName.DHUHR }
    assertEquals(dhuhrStd.epochMillis, dhuhrDst.epochMillis)
    assertEquals((dhuhrStd.hour24 + 1) % 24, dhuhrDst.hour24)
  }
}
