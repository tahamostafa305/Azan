package com.taha.azanquran.location

import android.content.Context
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

enum class NearbyPlaceCategory(val key: String) {
  MOSQUES("mosques"),
  HALAL_FOOD("halal_food"),
}

data class NearbyMosquePin(
  val id: String,
  val name: String,
  val address: String,
  val latitude: Double,
  val longitude: Double,
  val distanceMeters: Double,
  val bearingDegrees: Double,
  val isSaved: Boolean = false,
)

data class NearbyMosquesSearchResult(
  val mosques: List<NearbyMosquePin>,
  val centerLatitude: Double,
  val centerLongitude: Double,
  val radiusMeters: Int,
  val isFromNetwork: Boolean,
  val errorMessage: String? = null,
)

fun interface OverpassQueryExecutor {
  suspend fun execute(endpointUrl: String, overpassQuery: String): String
}

fun interface HttpGetExecutor {
  suspend fun get(url: String): String
}

object GeoMath {
  private const val EARTH_RADIUS_METERS = 6_371_000.0

  fun distanceMetersBetween(
    lat1Deg: Double,
    lng1Deg: Double,
    lat2Deg: Double,
    lng2Deg: Double,
  ): Double {
    val dLat = Math.toRadians(lat2Deg - lat1Deg)
    val dLng = Math.toRadians(lng2Deg - lng1Deg)
    val lat1Rad = Math.toRadians(lat1Deg)
    val lat2Rad = Math.toRadians(lat2Deg)

    val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
      cos(lat1Rad) * cos(lat2Rad) * sin(dLng / 2.0) * sin(dLng / 2.0)
    val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
    return EARTH_RADIUS_METERS * c
  }

  fun bearingDegreesBetween(
    lat1Deg: Double,
    lng1Deg: Double,
    lat2Deg: Double,
    lng2Deg: Double,
  ): Double {
    val lat1 = Math.toRadians(lat1Deg)
    val lat2 = Math.toRadians(lat2Deg)
    val dLng = Math.toRadians(lng2Deg - lng1Deg)
    val y = sin(dLng) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
    val rawDeg = Math.toDegrees(atan2(y, x))
    return (rawDeg + 360.0) % 360.0
  }

  fun cardinalLabel(bearingDeg: Double, isArabic: Boolean): String {
    val normalized = ((bearingDeg % 360.0) + 360.0) % 360.0
    val idx = (((normalized + 22.5) / 45.0).toInt()) % 8
    return if (isArabic) {
      when (idx) {
        0 -> "ش"
        1 -> "ش ق"
        2 -> "ق"
        3 -> "ج ق"
        4 -> "ج"
        5 -> "ج غ"
        6 -> "غ"
        else -> "ش غ"
      }
    } else {
      when (idx) {
        0 -> "N"
        1 -> "NE"
        2 -> "E"
        3 -> "SE"
        4 -> "S"
        5 -> "SW"
        6 -> "W"
        else -> "NW"
      }
    }
  }

  fun formatDistance(distanceMeters: Double, isArabic: Boolean): String {
    return if (distanceMeters < 1000.0) {
      val meters = distanceMeters.roundToInt().coerceAtLeast(1)
      if (isArabic) "$meters م" else "$meters m"
    } else {
      val km = String.format(Locale.US, "%.1f", distanceMeters / 1000.0)
      if (isArabic) "$km كم" else "$km km"
    }
  }
}

/**
 * Fetches real nearby mosques via parallel multi-source lookup:
 * 1) OpenStreetMap Overpass API mirrors (node/way/relation),
 * 2) Photon Komoot OSM search,
 * 3) ArcGIS World Geosearch (live interactive geosearch without API key),
 * 4) OpenStreetMap Nominatim failover,
 * with Haversine distance/bearing ranking, in-memory TTL cache, and OSM disk snapshot fallback.
 */
class NearbyMosqueRepository(
  private val appContext: Context? = null,
  private val getExecutor: HttpGetExecutor? = DefaultHttpGetExecutor,
  private val executor: OverpassQueryExecutor = DefaultOverpassExecutor,
) {

  constructor(executor: OverpassQueryExecutor) : this(
    appContext = null,
    getExecutor = null,
    executor = executor,
  )

  private data class CacheEntry(
    val mosques: List<NearbyMosquePin>,
    val cachedAtMillis: Long,
  )

  private val cache = LinkedHashMap<String, CacheEntry>()

  suspend fun searchNearbyMosques(
    latitude: Double,
    longitude: Double,
    radiusMeters: Int = 5000,
    preferArabicNames: Boolean = false,
    forceRefresh: Boolean = false,
    category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
  ): NearbyMosquesSearchResult {
    val clampedRadius = radiusMeters.coerceIn(500, 25_000)
    val cacheKey = String.format(
      Locale.US,
      "%s:%.3f:%.3f:%d:%b",
      category.key,
      latitude,
      longitude,
      clampedRadius,
      preferArabicNames,
    )
    val now = System.currentTimeMillis()
    if (!forceRefresh) {
      val cached = synchronized(cache) { cache[cacheKey] }
      if (cached != null && (now - cached.cachedAtMillis) <= CACHE_TTL_MS) {
        return NearbyMosquesSearchResult(
          mosques = cached.mosques,
          centerLatitude = latitude,
          centerLongitude = longitude,
          radiusMeters = clampedRadius,
          isFromNetwork = true,
          errorMessage = null,
        )
      }
    }

    val overpassQuery = buildOverpassQuery(latitude, longitude, clampedRadius, category)
    val httpGet = getExecutor

    var lastError: Throwable? = null
    var anyNetworkSuccess = false
    val osmDiscovered = mutableListOf<NearbyMosquePin>()
    val liveGeosearchDiscovered = mutableListOf<NearbyMosquePin>()

    if (httpGet == null) {
      val (ok, pins, err) = executeOverpassMirrors(
        overpassQuery = overpassQuery,
        latitude = latitude,
        longitude = longitude,
        preferArabicNames = preferArabicNames,
        category = category,
      )
      if (ok) {
        anyNetworkSuccess = true
        osmDiscovered += pins
      } else {
        lastError = err
      }
    } else {
      coroutineScope {
        val overpassDeferred = async {
          executeOverpassMirrors(
            overpassQuery = overpassQuery,
            latitude = latitude,
            longitude = longitude,
            preferArabicNames = preferArabicNames,
            category = category,
          )
        }
        val photonDeferred = async {
          runCatching {
            queryPhotonMosques(
              getExecutor = httpGet,
              latitude = latitude,
              longitude = longitude,
              radiusMeters = clampedRadius,
              category = category,
            )
          }
        }
        val arcgisDeferred = async {
          if (category == NearbyPlaceCategory.MOSQUES) {
            runCatching {
              queryArcGisMosques(
                getExecutor = httpGet,
                latitude = latitude,
                longitude = longitude,
                radiusMeters = clampedRadius,
                preferArabicNames = preferArabicNames,
              )
            }
          } else {
            Result.success(emptyList())
          }
        }

        val photonAttempt = photonDeferred.await()
        if (photonAttempt.isSuccess) {
          anyNetworkSuccess = true
          osmDiscovered += photonAttempt.getOrThrow()
        } else {
          lastError = photonAttempt.exceptionOrNull()
        }

        val arcgisAttempt = arcgisDeferred.await()
        if (arcgisAttempt.isSuccess) {
          if (category == NearbyPlaceCategory.MOSQUES) anyNetworkSuccess = true
          liveGeosearchDiscovered += arcgisAttempt.getOrThrow()
        } else if (lastError == null) {
          lastError = arcgisAttempt.exceptionOrNull()
        }

        val fastCount = osmDiscovered.size + liveGeosearchDiscovered.size
        val overpassResult = if (fastCount >= 5) {
          withTimeoutOrNull(5_000L) { overpassDeferred.await() }
        } else {
          overpassDeferred.await()
        }
        if (overpassResult == null) {
          overpassDeferred.cancel()
        } else {
          val (ok, pins, err) = overpassResult
          if (ok) {
            anyNetworkSuccess = true
            osmDiscovered += pins
          } else if (err != null) {
            lastError = err
          }
        }
      }

      if (!anyNetworkSuccess || (osmDiscovered.size + liveGeosearchDiscovered.size) < 3) {
        val nominatimAttempt = runCatching {
          queryNominatimMosques(
            getExecutor = httpGet,
            latitude = latitude,
            longitude = longitude,
            radiusMeters = clampedRadius,
            preferArabicNames = preferArabicNames,
            category = category,
          )
        }
        if (nominatimAttempt.isSuccess) {
          anyNetworkSuccess = true
          osmDiscovered += nominatimAttempt.getOrThrow()
        } else if (lastError == null) {
          lastError = nominatimAttempt.exceptionOrNull()
        }
      }
    }

    val mergedAll = deduplicateAndSort(osmDiscovered + liveGeosearchDiscovered)
    val mergedOsmOnly = deduplicateAndSort(osmDiscovered)

    if (anyNetworkSuccess) {
      if (mergedOsmOnly.isNotEmpty()) {
        // Persist OSM-sourced results to in-memory & disk cache
        synchronized(cache) {
          if (cache.size >= MAX_CACHE_ENTRIES) {
            cache.remove(cache.keys.first())
          }
          cache[cacheKey] = CacheEntry(mosques = mergedOsmOnly, cachedAtMillis = now)
        }
        saveDiskSnapshot(cacheKey, latitude, longitude, mergedOsmOnly, now)
      } else if (mergedAll.isEmpty()) {
        synchronized(cache) {
          if (cache.size >= MAX_CACHE_ENTRIES) {
            cache.remove(cache.keys.first())
          }
          cache[cacheKey] = CacheEntry(mosques = emptyList(), cachedAtMillis = now)
        }
      }
      return NearbyMosquesSearchResult(
        mosques = mergedAll,
        centerLatitude = latitude,
        centerLongitude = longitude,
        radiusMeters = clampedRadius,
        isFromNetwork = true,
        errorMessage = null,
      )
    }

    // Offline fallback: return previously fetched real OSM results near this coordinate if saved on disk
    val diskFallback = loadDiskSnapshot(cacheKey, latitude, longitude, clampedRadius, now)
    if (diskFallback.isNotEmpty()) {
      return NearbyMosquesSearchResult(
        mosques = diskFallback,
        centerLatitude = latitude,
        centerLongitude = longitude,
        radiusMeters = clampedRadius,
        isFromNetwork = false,
        errorMessage = null,
      )
    }

    return NearbyMosquesSearchResult(
      mosques = emptyList(),
      centerLatitude = latitude,
      centerLongitude = longitude,
      radiusMeters = clampedRadius,
      isFromNetwork = false,
      errorMessage = lastError?.localizedMessage ?: "Offline or mosque search service unavailable",
    )
  }

  private suspend fun executeOverpassMirrors(
    overpassQuery: String,
    latitude: Double,
    longitude: Double,
    preferArabicNames: Boolean,
    category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
  ): Triple<Boolean, List<NearbyMosquePin>, Throwable?> {
    var lastError: Throwable? = null
    for (endpoint in OVERPASS_ENDPOINTS) {
      val attempt = runCatching {
        val rawJson = executor.execute(endpoint, overpassQuery)
        parseOverpassResponse(
          rawJson = rawJson,
          centerLat = latitude,
          centerLng = longitude,
          preferArabicNames = preferArabicNames,
          category = category,
        )
      }
      if (attempt.isSuccess) {
        return Triple(true, attempt.getOrThrow(), null)
      } else {
        lastError = attempt.exceptionOrNull()
      }
    }
    return Triple(false, emptyList(), lastError)
  }

  private fun saveDiskSnapshot(
    cacheKey: String,
    centerLat: Double,
    centerLng: Double,
    mosques: List<NearbyMosquePin>,
    nowMillis: Long,
  ) {
    val ctx = appContext ?: return
    runCatching {
      val arr = JSONArray()
      mosques.take(50).forEach { pin ->
        arr.put(
          JSONObject().apply {
            put("id", pin.id)
            put("name", pin.name)
            put("address", pin.address)
            put("lat", pin.latitude)
            put("lng", pin.longitude)
          }
        )
      }
      val payload = JSONObject().apply {
        put("key", cacheKey)
        put("centerLat", centerLat)
        put("centerLng", centerLng)
        put("savedAt", nowMillis)
        put("items", arr)
      }.toString()
      ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(PREF_KEY_LAST_SNAPSHOT, payload)
        .apply()
    }
  }

  private fun loadDiskSnapshot(
    cacheKey: String,
    centerLat: Double,
    centerLng: Double,
    radiusMeters: Int,
    nowMillis: Long,
  ): List<NearbyMosquePin> {
    val ctx = appContext ?: return emptyList()
    return runCatching {
      val raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(PREF_KEY_LAST_SNAPSHOT, null) ?: return emptyList()
      val root = JSONObject(raw)
      val savedAt = root.optLong("savedAt", 0L)
      if (nowMillis - savedAt > DISK_CACHE_TTL_MS) return emptyList()

      val keyMatches = root.optString("key") == cacheKey
      val savedLat = root.optDouble("centerLat", Double.NaN)
      val savedLng = root.optDouble("centerLng", Double.NaN)
      val nearbyCenter = !savedLat.isNaN() && !savedLng.isNaN() &&
        GeoMath.distanceMetersBetween(centerLat, centerLng, savedLat, savedLng) <= 15_000.0
      if (!keyMatches && !nearbyCenter) return emptyList()

      val items = root.optJSONArray("items") ?: return emptyList()
      val maxDist = radiusMeters * 1.35
      val pins = ArrayList<NearbyMosquePin>(items.length())
      for (i in 0 until items.length()) {
        val obj = items.optJSONObject(i) ?: continue
        val lat = obj.optDouble("lat", Double.NaN)
        val lng = obj.optDouble("lng", Double.NaN)
        if (lat.isNaN() || lng.isNaN()) continue
        val distance = GeoMath.distanceMetersBetween(centerLat, centerLng, lat, lng)
        if (!keyMatches && distance > maxDist) continue
        pins.add(
          NearbyMosquePin(
            id = obj.optString("id", "cached:$i"),
            name = obj.optString("name", "Mosque"),
            address = obj.optString("address", ""),
            latitude = lat,
            longitude = lng,
            distanceMeters = distance,
            bearingDegrees = GeoMath.bearingDegreesBetween(centerLat, centerLng, lat, lng),
          )
        )
      }
      pins.sortedBy { it.distanceMeters }
    }.getOrDefault(emptyList())
  }

  companion object {
    private const val CACHE_TTL_MS = 5 * 60_000L
    private const val DISK_CACHE_TTL_MS = 72 * 60 * 60_000L
    private const val MAX_CACHE_ENTRIES = 16
    private const val PREFS_NAME = "yaqeen_nearby_mosques_cache"
    private const val PREF_KEY_LAST_SNAPSHOT = "last_snapshot"
    private const val USER_AGENT = "TahaAzanQuran-Android/3.0 (tahaquran.support@gmail.com)"

    private val OVERPASS_ENDPOINTS = listOf(
      "https://overpass-api.de/api/interpreter",
      "https://overpass.private.coffee/api/interpreter",
      "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
    )

    private val MOSQUE_KEYWORDS = listOf(
      "mosque", "masjid", "jami", "jame", "musalla", "musallah",
      "camii", "cami", "mescit", "mosquée", "mosquee",
      "مسجد", "جامع", "مصلى", "مصلي", "زاوية",
    )

    private val NON_MOSQUE_KEYWORDS = listOf(
      "church", "cathedral", "chapel", "synagogue", "temple", "monastery", "abbey",
      "كنيسة", "كنيسه", "دير", "معبد",
    )

    private val sharedClient by lazy {
      OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()
    }

    val DefaultOverpassExecutor = OverpassQueryExecutor { endpointUrl, overpassQuery ->
      withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
          .add("data", overpassQuery)
          .build()
        val request = Request.Builder()
          .url(endpointUrl)
          .post(body)
          .header("User-Agent", USER_AGENT)
          .header("Accept", "application/json")
          .build()
        sharedClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("HTTP ${response.code}")
          }
          response.body?.string() ?: error("Empty Overpass response")
        }
      }
    }

    val DefaultHttpGetExecutor = HttpGetExecutor { url ->
      withContext(Dispatchers.IO) {
        val request = Request.Builder()
          .url(url)
          .get()
          .header("User-Agent", USER_AGENT)
          .header("Accept", "application/json")
          .build()
        sharedClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("HTTP ${response.code}")
          }
          response.body?.string() ?: error("Empty HTTP response")
        }
      }
    }

    internal fun buildOverpassQuery(
      latitude: Double,
      longitude: Double,
      radiusMeters: Int,
      category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
    ): String {
      val lat = String.format(Locale.US, "%.6f", latitude)
      val lng = String.format(Locale.US, "%.6f", longitude)
      return when (category) {
        NearbyPlaceCategory.MOSQUES -> """
          [out:json][timeout:10];
          (
            nwr["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$lat,$lng);
            nwr["building"="mosque"](around:$radiusMeters,$lat,$lng);
          );
          out center tags 50;
        """.trimIndent()
        NearbyPlaceCategory.HALAL_FOOD -> """
          [out:json][timeout:10];
          (
            nwr["diet:halal"~"yes|only"](around:$radiusMeters,$lat,$lng);
            nwr["shop"="butcher"]["halal"="yes"](around:$radiusMeters,$lat,$lng);
            nwr["amenity"~"restaurant|fast_food|cafe"]["name"~"halal|حلال",i](around:$radiusMeters,$lat,$lng);
          );
          out center tags 50;
        """.trimIndent()
      }
    }

    internal suspend fun queryArcGisMosques(
      getExecutor: HttpGetExecutor,
      latitude: Double,
      longitude: Double,
      radiusMeters: Int,
      preferArabicNames: Boolean,
    ): List<NearbyMosquePin> {
      val latStr = String.format(Locale.US, "%.5f", latitude)
      val lngStr = String.format(Locale.US, "%.5f", longitude)
      val terms = if (preferArabicNames) listOf("مسجد", "mosque") else listOf("mosque", "مسجد")
      val combined = mutableListOf<NearbyMosquePin>()
      var anySucceeded = false
      var lastErr: Throwable? = null

      for (term in terms) {
        val encoded = URLEncoder.encode(term, "UTF-8")
        val url = "https://geocode.arcgis.com/arcgis/rest/services/World/GeocodeServer/findAddressCandidates" +
          "?SingleLine=$encoded&location=$lngStr,$latStr&category=Mosque,Place+of+Worship&maxLocations=40&outFields=PlaceName,Place_addr,Type&f=json"
        val res = runCatching { getExecutor.get(url) }
        if (res.isSuccess) {
          anySucceeded = true
          combined += parseArcGisResponse(
            rawJson = res.getOrThrow(),
            centerLat = latitude,
            centerLng = longitude,
            radiusMeters = radiusMeters,
          )
          if (combined.size >= 10) break
        } else {
          lastErr = res.exceptionOrNull()
        }
      }
      if (!anySucceeded && lastErr != null) throw lastErr
      return deduplicateAndSort(combined)
    }

    internal suspend fun queryNominatimMosques(
      getExecutor: HttpGetExecutor,
      latitude: Double,
      longitude: Double,
      radiusMeters: Int,
      preferArabicNames: Boolean,
      category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
    ): List<NearbyMosquePin> {
      val latDelta = radiusMeters / 111_320.0
      val cosLat = cos(Math.toRadians(latitude)).coerceAtLeast(0.2)
      val lngDelta = radiusMeters / (111_320.0 * cosLat)
      val left = String.format(Locale.US, "%.5f", longitude - lngDelta)
      val right = String.format(Locale.US, "%.5f", longitude + lngDelta)
      val top = String.format(Locale.US, "%.5f", latitude + latDelta)
      val bottom = String.format(Locale.US, "%.5f", latitude - latDelta)
      val viewbox = "$left,$top,$right,$bottom"
      val acceptLang = if (preferArabicNames) "ar,en" else "en,ar"

      val queries = when (category) {
        NearbyPlaceCategory.MOSQUES -> if (preferArabicNames) listOf("مسجد", "mosque") else listOf("mosque", "مسجد")
        NearbyPlaceCategory.HALAL_FOOD -> if (preferArabicNames) listOf("مطعم حلال", "halal restaurant") else listOf("halal restaurant", "halal market")
      }
      val combined = mutableListOf<NearbyMosquePin>()
      var anySucceeded = false
      var lastErr: Throwable? = null

      for ((idx, term) in queries.withIndex()) {
        if (idx > 0) delay(350L)
        val encodedQ = URLEncoder.encode(term, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?q=$encodedQ&format=jsonv2&bounded=1&viewbox=$viewbox&limit=35&addressdetails=1&extratags=1&namedetails=1&accept-language=$acceptLang"
        val res = runCatching { getExecutor.get(url) }
        if (res.isSuccess) {
          anySucceeded = true
          combined += parseNominatimResponse(
            rawJson = res.getOrThrow(),
            centerLat = latitude,
            centerLng = longitude,
            radiusMeters = radiusMeters,
            preferArabicNames = preferArabicNames,
            category = category,
          )
          if (combined.size >= 8) break
        } else {
          lastErr = res.exceptionOrNull()
        }
      }
      if (!anySucceeded && lastErr != null) throw lastErr
      return deduplicateAndSort(combined)
    }

    internal suspend fun queryPhotonMosques(
      getExecutor: HttpGetExecutor,
      latitude: Double,
      longitude: Double,
      radiusMeters: Int,
      category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
    ): List<NearbyMosquePin> {
      val latStr = String.format(Locale.US, "%.5f", latitude)
      val lngStr = String.format(Locale.US, "%.5f", longitude)
      val terms = when (category) {
        NearbyPlaceCategory.MOSQUES -> listOf("mosque", "مسجد")
        NearbyPlaceCategory.HALAL_FOOD -> listOf("halal restaurant", "مطعم حلال")
      }
      val combined = mutableListOf<NearbyMosquePin>()
      var anySucceeded = false
      var lastErr: Throwable? = null

      for (term in terms) {
        val encoded = URLEncoder.encode(term, "UTF-8")
        val url = "https://photon.komoot.io/api/?q=$encoded&lat=$latStr&lon=$lngStr&limit=35"
        val res = runCatching { getExecutor.get(url) }
        if (res.isSuccess) {
          anySucceeded = true
          combined += parsePhotonResponse(
            rawJson = res.getOrThrow(),
            centerLat = latitude,
            centerLng = longitude,
            radiusMeters = radiusMeters,
            category = category,
          )
          if (combined.size >= 15) break
        } else {
          lastErr = res.exceptionOrNull()
        }
      }
      if (!anySucceeded && lastErr != null) throw lastErr
      return deduplicateAndSort(combined)
    }

    internal fun parseOverpassResponse(
      rawJson: String,
      centerLat: Double,
      centerLng: Double,
      preferArabicNames: Boolean,
      category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
    ): List<NearbyMosquePin> {
      val root = JSONObject(rawJson)
      val elements = root.optJSONArray("elements") ?: return emptyList()
      val remark = root.optString("remark", "").lowercase(Locale.US)
      if (elements.length() == 0 && (remark.contains("timeout") || remark.contains("error") || remark.contains("runtime"))) {
        error("Overpass server remark: $remark")
      }
      val results = ArrayList<NearbyMosquePin>(elements.length())
      val fallbackAr = if (category == NearbyPlaceCategory.HALAL_FOOD) "مطعم حلال" else "مسجد"
      val fallbackEn = if (category == NearbyPlaceCategory.HALAL_FOOD) "Halal Place" else "Mosque"

      for (i in 0 until elements.length()) {
        val obj = elements.optJSONObject(i) ?: continue
        val type = obj.optString("type", "node")
        val id = "$type:${obj.optLong("id", i.toLong())}"

        val centerObj = obj.optJSONObject("center")
        val lat = if (obj.has("lat")) obj.optDouble("lat", Double.NaN) else centerObj?.optDouble("lat", Double.NaN) ?: Double.NaN
        val lng = if (obj.has("lon")) obj.optDouble("lon", Double.NaN) else centerObj?.optDouble("lon", Double.NaN) ?: Double.NaN
        if (lat.isNaN() || lng.isNaN()) continue

        val tags = obj.optJSONObject("tags")
        val nameAr = tags?.optString("name:ar")?.trim().orEmpty()
        val nameEn = tags?.optString("name:en")?.trim().orEmpty()
        val nameDefault = tags?.optString("name")?.trim().orEmpty()
        val resolvedName = if (preferArabicNames) {
          nameAr.ifBlank { nameDefault.ifBlank { nameEn.ifBlank { fallbackAr } } }
        } else {
          nameEn.ifBlank { nameDefault.ifBlank { nameAr.ifBlank { fallbackEn } } }
        }

        val street = tags?.optString("addr:street")?.trim().orEmpty()
        val houseNum = tags?.optString("addr:housenumber")?.trim().orEmpty()
        val suburb = tags?.optString("addr:suburb")?.trim().orEmpty()
        val city = tags?.optString("addr:city")?.trim().orEmpty()
        val streetCombined = listOf(houseNum, street).filter { it.isNotBlank() }.joinToString(" ")
        val address = listOf(streetCombined, suburb, city).filter { it.isNotBlank() }.joinToString(", ")

        val distance = GeoMath.distanceMetersBetween(centerLat, centerLng, lat, lng)
        val bearing = GeoMath.bearingDegreesBetween(centerLat, centerLng, lat, lng)

        results.add(
          NearbyMosquePin(
            id = id,
            name = resolvedName,
            address = address,
            latitude = lat,
            longitude = lng,
            distanceMeters = distance,
            bearingDegrees = bearing,
          )
        )
      }

      return deduplicateAndSort(results)
    }

    internal fun parseArcGisResponse(
      rawJson: String,
      centerLat: Double,
      centerLng: Double,
      radiusMeters: Int,
    ): List<NearbyMosquePin> {
      val root = JSONObject(rawJson)
      if (root.has("error")) {
        error("ArcGIS error: ${root.optJSONObject("error")?.optString("message").orEmpty()}")
      }
      val candidates = root.optJSONArray("candidates") ?: return emptyList()
      val results = ArrayList<NearbyMosquePin>(candidates.length())
      val maxAllowedDistance = radiusMeters * 1.25

      for (i in 0 until candidates.length()) {
        val cand = candidates.optJSONObject(i) ?: continue
        val loc = cand.optJSONObject("location") ?: continue
        val lng = loc.optDouble("x", Double.NaN)
        val lat = loc.optDouble("y", Double.NaN)
        if (lat.isNaN() || lng.isNaN()) continue

        val distance = GeoMath.distanceMetersBetween(centerLat, centerLng, lat, lng)
        if (distance > maxAllowedDistance) continue

        val attrs = cand.optJSONObject("attributes")
        val type = attrs?.optString("Type", "")?.trim().orEmpty()
        val placeName = attrs?.optString("PlaceName", "")?.trim().orEmpty()
        val placeAddr = attrs?.optString("Place_addr", "")?.trim().orEmpty()
        val fallbackAddr = cand.optString("address", "").trim()
        val name = placeName.ifBlank { fallbackAddr.substringBefore(",").trim() }
        if (name.isBlank()) continue

        val lowerAll = "$name $type $placeAddr $fallbackAddr".lowercase(Locale.US)
        if (NON_MOSQUE_KEYWORDS.any { lowerAll.contains(it) }) continue
        val looksLikeMosque = type.lowercase(Locale.US).contains("mosque") ||
          MOSQUE_KEYWORDS.any { lowerAll.contains(it) }
        if (!looksLikeMosque) continue

        val cleanAddress = placeAddr.ifBlank {
          fallbackAddr.substringAfter(",", "").trim()
        }
        val id = "arcgis:${String.format(Locale.US, "%.5f_%.5f", lat, lng)}"
        results.add(
          NearbyMosquePin(
            id = id,
            name = name,
            address = cleanAddress,
            latitude = lat,
            longitude = lng,
            distanceMeters = distance,
            bearingDegrees = GeoMath.bearingDegreesBetween(centerLat, centerLng, lat, lng),
          )
        )
      }

      return deduplicateAndSort(results)
    }

    internal fun parseNominatimResponse(
      rawJson: String,
      centerLat: Double,
      centerLng: Double,
      radiusMeters: Int,
      preferArabicNames: Boolean,
      category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
    ): List<NearbyMosquePin> {
      val array = JSONArray(rawJson)
      val results = ArrayList<NearbyMosquePin>(array.length())
      val maxAllowedDistance = radiusMeters * 1.25
      val fallbackAr = if (category == NearbyPlaceCategory.HALAL_FOOD) "مطعم حلال" else "مسجد"
      val fallbackEn = if (category == NearbyPlaceCategory.HALAL_FOOD) "Halal Place" else "Mosque"

      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val lat = obj.optString("lat").toDoubleOrNull() ?: continue
        val lng = obj.optString("lon").toDoubleOrNull() ?: continue
        val distance = GeoMath.distanceMetersBetween(centerLat, centerLng, lat, lng)
        if (distance > maxAllowedDistance) continue

        val osmCategory = obj.optString("category", obj.optString("class", "")).lowercase(Locale.US)
        val type = obj.optString("type", "").lowercase(Locale.US)
        val extra = obj.optJSONObject("extratags")
        val religion = extra?.optString("religion", "")?.lowercase(Locale.US).orEmpty()
        val building = extra?.optString("building", "")?.lowercase(Locale.US).orEmpty()

        val nameDetails = obj.optJSONObject("namedetails")
        val nameAr = nameDetails?.optString("name:ar")?.trim().orEmpty()
        val nameEn = nameDetails?.optString("name:en")?.trim().orEmpty()
        val namePrimary = obj.optString("name").trim()
          .ifBlank { nameDetails?.optString("name")?.trim().orEmpty() }
          .ifBlank { obj.optString("display_name").substringBefore(",").trim() }

        val resolvedName = if (preferArabicNames) {
          nameAr.ifBlank { namePrimary.ifBlank { nameEn.ifBlank { fallbackAr } } }
        } else {
          nameEn.ifBlank { namePrimary.ifBlank { nameAr.ifBlank { fallbackEn } } }
        }

        val combinedText = "$resolvedName $namePrimary $nameAr $nameEn ${obj.optString("display_name")}".lowercase(Locale.US)
        if (category == NearbyPlaceCategory.MOSQUES) {
          if (NON_MOSQUE_KEYWORDS.any { combinedText.contains(it) }) continue
          val looksLikeMosque = religion == "muslim" ||
            building == "mosque" ||
            type == "mosque" ||
            MOSQUE_KEYWORDS.any { combinedText.contains(it) } ||
            (osmCategory == "amenity" && type == "place_of_worship" && religion.isBlank() && MOSQUE_KEYWORDS.any { combinedText.contains(it) })
          if (!looksLikeMosque) continue
        } else {
          val isFoodOrShop = osmCategory == "amenity" && type in setOf("restaurant", "fast_food", "cafe", "food_court") ||
            osmCategory == "shop" ||
            combinedText.contains("halal") || combinedText.contains("حلال")
          if (!isFoodOrShop) continue
        }

        val addrObj = obj.optJSONObject("address")
        val road = addrObj?.optString("road")?.trim().orEmpty()
        val suburb = addrObj?.optString("suburb")?.trim()
          ?: addrObj?.optString("neighbourhood")?.trim().orEmpty()
        val city = addrObj?.optString("city")?.trim()
          ?: addrObj?.optString("town")?.trim()
          ?: addrObj?.optString("state")?.trim().orEmpty()
        val address = listOf(road, suburb, city).filter { it.isNotBlank() }.distinct().joinToString(", ")

        val osmType = obj.optString("osm_type", "nom")
        val osmId = obj.optLong("osm_id", obj.optLong("place_id", i.toLong()))
        results.add(
          NearbyMosquePin(
            id = "nom:$osmType:$osmId",
            name = resolvedName,
            address = address,
            latitude = lat,
            longitude = lng,
            distanceMeters = distance,
            bearingDegrees = GeoMath.bearingDegreesBetween(centerLat, centerLng, lat, lng),
          )
        )
      }

      return deduplicateAndSort(results)
    }

    internal fun parsePhotonResponse(
      rawJson: String,
      centerLat: Double,
      centerLng: Double,
      radiusMeters: Int,
      category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
    ): List<NearbyMosquePin> {
      val root = JSONObject(rawJson)
      val features = root.optJSONArray("features") ?: return emptyList()
      val results = ArrayList<NearbyMosquePin>(features.length())
      val maxAllowedDistance = radiusMeters * 1.25

      for (i in 0 until features.length()) {
        val feat = features.optJSONObject(i) ?: continue
        val geom = feat.optJSONObject("geometry") ?: continue
        val coords = geom.optJSONArray("coordinates") ?: continue
        if (coords.length() < 2) continue
        val lng = coords.optDouble(0, Double.NaN)
        val lat = coords.optDouble(1, Double.NaN)
        if (lat.isNaN() || lng.isNaN()) continue

        val distance = GeoMath.distanceMetersBetween(centerLat, centerLng, lat, lng)
        if (distance > maxAllowedDistance) continue

        val props = feat.optJSONObject("properties") ?: continue
        val name = props.optString("name").trim()
        val osmKey = props.optString("osm_key", "").lowercase(Locale.US)
        val osmValue = props.optString("osm_value", "").lowercase(Locale.US)
        val lowerName = name.lowercase(Locale.US)
        if (name.isBlank()) continue
        if (category == NearbyPlaceCategory.MOSQUES) {
          if (NON_MOSQUE_KEYWORDS.any { lowerName.contains(it) }) continue
          val looksLikeMosque = osmValue == "mosque" ||
            ((osmKey == "amenity" && osmValue == "place_of_worship" || osmKey == "building") &&
              MOSQUE_KEYWORDS.any { lowerName.contains(it) }) ||
            MOSQUE_KEYWORDS.any { lowerName.contains(it) }
          if (!looksLikeMosque) continue
        } else {
          val isHalalOrFood = lowerName.contains("halal") || lowerName.contains("حلال") ||
            (osmKey == "amenity" && osmValue in setOf("restaurant", "fast_food", "cafe")) ||
            osmKey == "shop"
          if (!isHalalOrFood) continue
        }

        val street = props.optString("street").trim()
        val district = props.optString("district").trim()
        val city = props.optString("city").trim()
        val address = listOf(street, district, city).filter { it.isNotBlank() }.distinct().joinToString(", ")

        val osmType = props.optString("osm_type", "p")
        val osmId = props.optLong("osm_id", i.toLong())
        results.add(
          NearbyMosquePin(
            id = "pho:$osmType:$osmId",
            name = name,
            address = address,
            latitude = lat,
            longitude = lng,
            distanceMeters = distance,
            bearingDegrees = GeoMath.bearingDegreesBetween(centerLat, centerLng, lat, lng),
          )
        )
      }

      return deduplicateAndSort(results)
    }

    internal fun deduplicateAndSort(items: List<NearbyMosquePin>): List<NearbyMosquePin> {
      val sorted = items.sortedBy { it.distanceMeters }
      val deduped = mutableListOf<NearbyMosquePin>()
      for (item in sorted) {
        val distBetween = { existing: NearbyMosquePin ->
          GeoMath.distanceMetersBetween(
            existing.latitude,
            existing.longitude,
            item.latitude,
            item.longitude,
          )
        }
        val duplicate = deduped.any { existing ->
          val d = distBetween(existing)
          d < 25.0 || (existing.name.equals(item.name, ignoreCase = true) && d < 120.0)
        }
        if (!duplicate) deduped.add(item)
      }
      return deduped
    }
  }
}
