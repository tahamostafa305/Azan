package com.taha.azanquran.domain.prayer

import com.taha.azanquran.domain.model.TravelerCity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object OfflineCities {
  val all: List<TravelerCity> = listOf(
    TravelerCity("makkah", "Makkah", "Saudi Arabia", 21.4225, 39.8262, "Asia/Riyadh"),
    TravelerCity("madinah", "Madinah", "Saudi Arabia", 24.4672, 39.6112, "Asia/Riyadh"),
    TravelerCity("riyadh", "Riyadh", "Saudi Arabia", 24.7136, 46.6753, "Asia/Riyadh"),
    TravelerCity("jeddah", "Jeddah", "Saudi Arabia", 21.4858, 39.1925, "Asia/Riyadh"),
    TravelerCity("dammam", "Dammam", "Saudi Arabia", 26.4207, 50.0888, "Asia/Riyadh"),
    TravelerCity("khobar", "Al Khobar", "Saudi Arabia", 26.2172, 50.1971, "Asia/Riyadh"),
    TravelerCity("taif", "Taif", "Saudi Arabia", 21.2703, 40.4158, "Asia/Riyadh"),
    TravelerCity("tabuk", "Tabuk", "Saudi Arabia", 28.3838, 36.5550, "Asia/Riyadh"),
    TravelerCity("abha", "Abha", "Saudi Arabia", 18.2164, 42.5053, "Asia/Riyadh"),
    TravelerCity("khamis_mushait", "Khamis Mushait", "Saudi Arabia", 18.3061, 42.7292, "Asia/Riyadh"),
    TravelerCity("buraydah", "Buraydah", "Saudi Arabia", 26.3260, 43.9750, "Asia/Riyadh"),
    TravelerCity("hail", "Hail", "Saudi Arabia", 27.5114, 41.7208, "Asia/Riyadh"),
    TravelerCity("jazan", "Jazan", "Saudi Arabia", 16.8892, 42.5511, "Asia/Riyadh"),
    TravelerCity("najran", "Najran", "Saudi Arabia", 17.4933, 44.1277, "Asia/Riyadh"),
    TravelerCity("yanbu", "Yanbu", "Saudi Arabia", 24.0895, 38.0618, "Asia/Riyadh"),
    TravelerCity("hofuf", "Al-Ahsa", "Saudi Arabia", 25.3833, 49.5833, "Asia/Riyadh"),
    TravelerCity("jubail", "Jubail", "Saudi Arabia", 27.0174, 49.6225, "Asia/Riyadh"),
    TravelerCity("arar", "Arar", "Saudi Arabia", 30.9753, 41.0381, "Asia/Riyadh"),
    TravelerCity("sakaka", "Sakaka", "Saudi Arabia", 29.9697, 40.2064, "Asia/Riyadh"),
    TravelerCity("albaha", "Al-Baha", "Saudi Arabia", 20.0129, 41.4677, "Asia/Riyadh"),
    TravelerCity("istanbul", "Istanbul", "Turkey", 41.0082, 28.9784, "Europe/Istanbul"),
    TravelerCity("cairo", "Cairo", "Egypt", 30.0444, 31.2357, "Africa/Cairo"),
    TravelerCity("alexandria", "Alexandria", "Egypt", 31.2001, 29.9187, "Africa/Cairo"),
    TravelerCity("port_said", "Port Said", "Egypt", 31.2653, 32.3019, "Africa/Cairo"),
    TravelerCity("london", "London", "United Kingdom", 51.5074, -0.1278, "Europe/London"),
    TravelerCity("new_york", "New York", "United States", 40.7128, -74.0060, "America/New_York"),
    TravelerCity("dubai", "Dubai", "UAE", 25.2048, 55.2708, "Asia/Dubai"),
    TravelerCity("abu_dhabi", "Abu Dhabi", "UAE", 24.4539, 54.3773, "Asia/Dubai"),
    TravelerCity("kuala_lumpur", "Kuala Lumpur", "Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
    TravelerCity("jakarta", "Jakarta", "Indonesia", -6.2088, 106.8456, "Asia/Jakarta"),
    TravelerCity("paris", "Paris", "France", 48.8566, 2.3522, "Europe/Paris"),
    TravelerCity("toronto", "Toronto", "Canada", 43.6532, -79.3832, "America/Toronto"),
    TravelerCity("amman", "Amman", "Jordan", 31.9454, 35.9284, "Asia/Amman"),
    TravelerCity("casablanca", "Casablanca", "Morocco", 33.5731, -7.5898, "Africa/Casablanca"),
    TravelerCity("karachi", "Karachi", "Pakistan", 24.8607, 67.0011, "Asia/Karachi"),
    TravelerCity("lahore", "Lahore", "Pakistan", 31.5204, 74.3587, "Asia/Karachi"),
    TravelerCity("singapore", "Singapore", "Singapore", 1.3521, 103.8198, "Asia/Singapore"),
    TravelerCity("doha", "Doha", "Qatar", 25.2854, 51.5310, "Asia/Qatar"),
    TravelerCity("manama", "Manama", "Bahrain", 26.2285, 50.5860, "Asia/Bahrain"),
    TravelerCity("tokyo", "Tokyo", "Japan", 35.6762, 139.6503, "Asia/Tokyo"),
    TravelerCity("berlin", "Berlin", "Germany", 52.5200, 13.4050, "Europe/Berlin"),
    TravelerCity("sydney", "Sydney", "Australia", -33.8688, 151.2093, "Australia/Sydney"),
    TravelerCity("chicago", "Chicago", "United States", 41.8781, -87.6298, "America/Chicago"),
    TravelerCity("los_angeles", "Los Angeles", "United States", 34.0522, -118.2437, "America/Los_Angeles"),
    TravelerCity("sarajevo", "Sarajevo", "Bosnia & Herzegovina", 43.8563, 18.4131, "Europe/Sarajevo"),
    TravelerCity("dhaka", "Dhaka", "Bangladesh", 23.8103, 90.4125, "Asia/Dhaka"),
    TravelerCity("muscat", "Muscat", "Oman", 23.5880, 58.3829, "Asia/Muscat"),
    TravelerCity("kuwait", "Kuwait City", "Kuwait", 29.3759, 47.9774, "Asia/Kuwait"),
    TravelerCity("nairobi", "Nairobi", "Kenya", -1.2921, 36.8219, "Africa/Nairobi"),
    TravelerCity("cape_town", "Cape Town", "South Africa", -33.9249, 18.4241, "Africa/Johannesburg"),
    TravelerCity("tashkent", "Tashkent", "Uzbekistan", 41.2995, 69.2401, "Asia/Tashkent"),
  )

  fun findById(id: String?): TravelerCity =
    all.firstOrNull { it.id == id } ?: all.first { it.id == "london" }

  fun nearestCity(lat: Double, lng: Double): TravelerCity =
    all.minByOrNull { city ->
      haversineKm(lat, lng, city.latitude, city.longitude)
    } ?: all.first()

  /**
   * Maps common device IANA time zones to a sensible regional default city so users
   * in Saudi Arabia (`Asia/Riyadh`) or other regions are never left on Egypt's default city
   * before GPS resolves.
   */
  fun nearestCityForTimeZone(timeZoneId: String?): TravelerCity? {
    val tz = timeZoneId?.trim().orEmpty()
    if (tz.isEmpty()) return null
    return when (tz) {
      "Asia/Riyadh" -> findById("riyadh")
      "Asia/Dubai" -> findById("dubai")
      "Asia/Qatar" -> findById("doha")
      "Asia/Kuwait" -> findById("kuwait")
      "Asia/Bahrain" -> findById("manama")
      "Asia/Muscat" -> findById("muscat")
      "Asia/Amman" -> findById("amman")
      "Africa/Cairo" -> findById("cairo")
      "Europe/Istanbul", "Asia/Istanbul" -> findById("istanbul")
      "Europe/London" -> findById("london")
      "Europe/Paris" -> findById("paris")
      "Europe/Berlin" -> findById("berlin")
      "Africa/Casablanca" -> findById("casablanca")
      "Asia/Karachi" -> findById("karachi")
      "Asia/Dhaka" -> findById("dhaka")
      "Asia/Kuala_Lumpur" -> findById("kuala_lumpur")
      "Asia/Jakarta" -> findById("jakarta")
      "Asia/Singapore" -> findById("singapore")
      "America/New_York" -> findById("new_york")
      "America/Chicago" -> findById("chicago")
      "America/Los_Angeles" -> findById("los_angeles")
      "America/Toronto" -> findById("toronto")
      "Australia/Sydney" -> findById("sydney")
      else -> all.firstOrNull { it.timeZoneId.equals(tz, ignoreCase = true) }
    }
  }

  private fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
      sin(dLng / 2) * sin(dLng / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
  }
}
