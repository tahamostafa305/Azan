package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.location.GeoMath
import com.taha.azanquran.location.MapTileKey
import com.taha.azanquran.location.MapTileLoader
import com.taha.azanquran.location.NearbyMosquePin
import com.taha.azanquran.location.NearbyPlaceCategory
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class NearbyMosquesMapState(
  val isOpen: Boolean = false,
  val isLoading: Boolean = false,
  val centerLatitude: Double = 31.2653,
  val centerLongitude: Double = 32.3019,
  val cityName: String = "",
  val radiusMeters: Int = 5000,
  val category: NearbyPlaceCategory = NearbyPlaceCategory.MOSQUES,
  val mosques: List<NearbyMosquePin> = emptyList(),
  val isFromNetwork: Boolean = false,
  val errorMessage: String? = null,
  val externalLaunchMessage: String? = null,
)

internal object WebMercatorMath {
  private const val EARTH_CIRCUMFERENCE_M = 40_075_016.686

  fun lngToPixelX(lng: Double, zoom: Int, tileSize: Double = 256.0): Double =
    (lng + 180.0) / 360.0 * tileSize * 2.0.pow(zoom)

  fun latToPixelY(lat: Double, zoom: Int, tileSize: Double = 256.0): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * tileSize * 2.0.pow(zoom)
  }

  fun pixelXToLng(px: Double, zoom: Int, tileSize: Double = 256.0): Double =
    px / (tileSize * 2.0.pow(zoom)) * 360.0 - 180.0

  fun pixelYToLat(py: Double, zoom: Int, tileSize: Double = 256.0): Double {
    val n = PI - 2.0 * PI * py / (tileSize * 2.0.pow(zoom))
    return Math.toDegrees(atan(0.5 * (exp(n) - exp(-n)))).coerceIn(-85.0511, 85.0511)
  }

  fun metersPerPixel(lat: Double, zoom: Int, tileSize: Double = 256.0): Double {
    val cosLat = cos(Math.toRadians(lat.coerceIn(-85.0, 85.0))).coerceAtLeast(0.05)
    return (EARTH_CIRCUMFERENCE_M * cosLat) / (tileSize * 2.0.pow(zoom))
  }

  fun defaultZoomForRadius(radiusMeters: Int): Int = when {
    radiusMeters <= 2500 -> 14
    radiusMeters <= 6000 -> 13
    else -> 12
  }
}

internal data class NearbyMapStrings(
  val title: String,
  val mapModeLabel: String,
  val radarModeLabel: String,
  val refreshGpsLabel: String,
  val grantGpsLabel: String,
  val searchHint: String,
  val loadingLabel: String,
  val retryLabel: String,
  val directionsLabel: String,
  val saveMosqueLabel: String,
  val savedLabel: String,
  val openExternalLabel: String,
  val noMosquesFound: String,
  val qiblaRayLabel: String,
  val userCenterLabel: String,
  val radiusUnitKm: String,
  val zoomInLabel: String,
  val zoomOutLabel: String,
  val recenterLabel: String,
) {
  companion object {
    fun forLanguage(lang: AppLanguage): NearbyMapStrings = when (lang) {
      AppLanguage.AR -> NearbyMapStrings(
        title = "خريطة المساجد القريبة",
        mapModeLabel = "خريطة تفاعلية",
        radarModeLabel = "رادار القرب",
        refreshGpsLabel = "تحديث الموقع",
        grantGpsLabel = "تفعيل GPS",
        searchHint = "ابحث عن اسم المسجد أو الشارع...",
        loadingLabel = "جارٍ البحث عن المساجد القريبة...",
        retryLabel = "إعادة المحاولة",
        directionsLabel = "الاتجاهات",
        saveMosqueLabel = "حفظ",
        savedLabel = "محفوظ",
        openExternalLabel = "فتح في تطبيق الخرائط",
        noMosquesFound = "لم يتم العثور على مساجد ضمن النطاق المحدد. جرّب توسيع المسافة أو التحقق من الاتصال.",
        qiblaRayLabel = "اتجاه القبلة",
        userCenterLabel = "موقعك",
        radiusUnitKm = "كم",
        zoomInLabel = "تكبير الخريطة",
        zoomOutLabel = "تصغير الخريطة",
        recenterLabel = "العودة لموقعي",
      )
      AppLanguage.UR -> NearbyMapStrings(
        title = "قریبی مساجد کا نقشہ",
        mapModeLabel = "نقشہ",
        radarModeLabel = "ریڈار",
        refreshGpsLabel = "مقام تازہ کریں",
        grantGpsLabel = "GPS فعال کریں",
        searchHint = "مسجد یا گلی تلاش کریں...",
        loadingLabel = "قریبی مساجد تلاش کی جا رہی ہیں...",
        retryLabel = "دوبارہ کوشش",
        directionsLabel = "راستہ",
        saveMosqueLabel = "محفوظ کریں",
        savedLabel = "محفوظ",
        openExternalLabel = "بیرونی نقشہ کھولیں",
        noMosquesFound = "منتخب دائرے میں کوئی مسجد نہیں ملی۔ دائرہ بڑھائیں یا انٹرنیٹ چیک کریں۔",
        qiblaRayLabel = "قبلہ رخ",
        userCenterLabel = "آپ کا مقام",
        radiusUnitKm = "کم",
        zoomInLabel = "زوم ان",
        zoomOutLabel = "زوم آؤٹ",
        recenterLabel = "اپنے مقام پر آئیں",
      )
      AppLanguage.TR -> NearbyMapStrings(
        title = "Yakındaki Camiler Haritası",
        mapModeLabel = "Harita",
        radarModeLabel = "Radar",
        refreshGpsLabel = "GPS Yenile",
        grantGpsLabel = "Konum İzni",
        searchHint = "Cami veya sokak ara...",
        loadingLabel = "Yakındaki camiler aranıyor...",
        retryLabel = "Tekrar Dene",
        directionsLabel = "Yol Tarifi",
        saveMosqueLabel = "Kaydet",
        savedLabel = "Kayıtlı",
        openExternalLabel = "Haritada Aç",
        noMosquesFound = "Bu yarıçapta cami bulunamadı. Mesafeyi artırmayı veya bağlantıyı kontrol etmeyi deneyin.",
        qiblaRayLabel = "Kıble Yönü",
        userCenterLabel = "Konumunuz",
        radiusUnitKm = "km",
        zoomInLabel = "Yakınlaştır",
        zoomOutLabel = "Uzaklaştır",
        recenterLabel = "Konumuma dön",
      )
      AppLanguage.ID -> NearbyMapStrings(
        title = "Peta Masjid Terdekat",
        mapModeLabel = "Peta",
        radarModeLabel = "Radar",
        refreshGpsLabel = "Perbarui GPS",
        grantGpsLabel = "Aktifkan GPS",
        searchHint = "Cari nama masjid atau jalan...",
        loadingLabel = "Mencari masjid terdekat...",
        retryLabel = "Coba Lagi",
        directionsLabel = "Rute",
        saveMosqueLabel = "Simpan",
        savedLabel = "Tersimpan",
        openExternalLabel = "Buka Peta Luar",
        noMosquesFound = "Tidak ada masjid dalam radius ini. Coba perluas radius atau periksa koneksi.",
        qiblaRayLabel = "Arah Kiblat",
        userCenterLabel = "Lokasi Anda",
        radiusUnitKm = "km",
        zoomInLabel = "Perbesar",
        zoomOutLabel = "Perkecil",
        recenterLabel = "Pusatkan lokasi",
      )
      AppLanguage.FR -> NearbyMapStrings(
        title = "Carte des Mosquées Proches",
        mapModeLabel = "Carte",
        radarModeLabel = "Radar",
        refreshGpsLabel = "Actualiser GPS",
        grantGpsLabel = "Activer GPS",
        searchHint = "Rechercher une mosquée ou rue...",
        loadingLabel = "Recherche des mosquées proches...",
        retryLabel = "Réessayer",
        directionsLabel = "Itinéraire",
        saveMosqueLabel = "Enregistrer",
        savedLabel = "Enregistrée",
        openExternalLabel = "Ouvrir Carte Externe",
        noMosquesFound = "Aucune mosquée trouvée dans ce rayon. Élargissez la distance ou vérifiez la connexion.",
        qiblaRayLabel = "Direction Qibla",
        userCenterLabel = "Votre position",
        radiusUnitKm = "km",
        zoomInLabel = "Zoomer",
        zoomOutLabel = "Dézoomer",
        recenterLabel = "Recentrer",
      )
      AppLanguage.MS -> NearbyMapStrings(
        title = "Peta Masjid Berdekatan",
        mapModeLabel = "Paparan Peta",
        radarModeLabel = "Paparan Radar",
        refreshGpsLabel = "Muat Semula GPS",
        grantGpsLabel = "Aktifkan GPS",
        searchHint = "Cari nama masjid atau jalan...",
        loadingLabel = "Mencari masjid berdekatan...",
        retryLabel = "Cuba Semula",
        directionsLabel = "Arah",
        saveMosqueLabel = "Simpan",
        savedLabel = "Disimpan",
        openExternalLabel = "Buka Peta Luar",
        noMosquesFound = "Tiada masjid ditemui dalam radius ini. Cuba luaskan jarak atau periksa sambungan.",
        qiblaRayLabel = "Kiblat",
        userCenterLabel = "Anda",
        radiusUnitKm = "km",
        zoomInLabel = "Zum masuk",
        zoomOutLabel = "Zum keluar",
        recenterLabel = "Pusatkan lokasi",
      )
      AppLanguage.BN -> NearbyMapStrings(
        title = "নিকটস্থ মসজিদের মানচিত্র",
        mapModeLabel = "মানচিত্র",
        radarModeLabel = "রাডার",
        refreshGpsLabel = "GPS রিফ্রেশ",
        grantGpsLabel = "GPS চালু করুন",
        searchHint = "মসজিদ বা সড়কের নাম খুঁজুন...",
        loadingLabel = "নিকটস্থ মসজিদ খোঁজা হচ্ছে...",
        retryLabel = "পুনরায় চেষ্টা",
        directionsLabel = "দিকনির্দেশনা",
        saveMosqueLabel = "সংরক্ষণ",
        savedLabel = "সংরক্ষিত",
        openExternalLabel = "এক্সটার্নাল ম্যাপ খুলুন",
        noMosquesFound = "এই সীমানায় কোনো মসজিদ পাওয়া যায়নি। দূরত্ব বাড়িয়ে বা সংযোগ যাচাই করে আবার চেষ্টা করুন।",
        qiblaRayLabel = "কিবলা",
        userCenterLabel = "আপনি",
        radiusUnitKm = "কিমি",
        zoomInLabel = "জুম ইন",
        zoomOutLabel = "জুম আউট",
        recenterLabel = "অবস্থানে ফিরুন",
      )
      AppLanguage.DE -> NearbyMapStrings(
        title = "Moscheen in der Nähe",
        mapModeLabel = "Kartenansicht",
        radarModeLabel = "Radaransicht",
        refreshGpsLabel = "GPS aktualisieren",
        grantGpsLabel = "GPS aktivieren",
        searchHint = "Moschee oder Straße filtern...",
        loadingLabel = "Suche Moscheen in der Nähe...",
        retryLabel = "Erneut versuchen",
        directionsLabel = "Route",
        saveMosqueLabel = "Speichern",
        savedLabel = "Gespeichert",
        openExternalLabel = "Externe Karte öffnen",
        noMosquesFound = "Keine Moscheen in diesem Umkreis gefunden. Erhöhen Sie den Radius oder prüfen Sie die Verbindung.",
        qiblaRayLabel = "Qibla",
        userCenterLabel = "Sie",
        radiusUnitKm = "km",
        zoomInLabel = "Vergrößern",
        zoomOutLabel = "Verkleinern",
        recenterLabel = "Auf Standort zentrieren",
      )
      AppLanguage.ES -> NearbyMapStrings(
        title = "Mapa de Mezquitas Cercanas",
        mapModeLabel = "Vista Mapa",
        radarModeLabel = "Vista Radar",
        refreshGpsLabel = "Actualizar GPS",
        grantGpsLabel = "Activar GPS",
        searchHint = "Buscar mezquita o calle...",
        loadingLabel = "Buscando mezquitas cercanas...",
        retryLabel = "Reintentar",
        directionsLabel = "Indicaciones",
        saveMosqueLabel = "Guardar",
        savedLabel = "Guardada",
        openExternalLabel = "Abrir Mapa Externo",
        noMosquesFound = "No se encontraron mezquitas en este radio. Amplía la distancia o revisa tu conexión.",
        qiblaRayLabel = "Qibla",
        userCenterLabel = "Tú",
        radiusUnitKm = "km",
        zoomInLabel = "Acercar",
        zoomOutLabel = "Alejar",
        recenterLabel = "Centrar ubicación",
      )
      AppLanguage.EN -> NearbyMapStrings(
        title = "Nearby Mosques Map",
        mapModeLabel = "Map View",
        radarModeLabel = "Radar View",
        refreshGpsLabel = "Refresh GPS",
        grantGpsLabel = "Enable GPS",
        searchHint = "Filter mosque name or street...",
        loadingLabel = "Searching nearby mosques...",
        retryLabel = "Retry",
        directionsLabel = "Directions",
        saveMosqueLabel = "Save",
        savedLabel = "Saved",
        openExternalLabel = "Open External Maps",
        noMosquesFound = "No mosques found within this radius. Try expanding the radius or checking connectivity.",
        qiblaRayLabel = "Qibla",
        userCenterLabel = "You",
        radiusUnitKm = "km",
        zoomInLabel = "Zoom in",
        zoomOutLabel = "Zoom out",
        recenterLabel = "Recenter on location",
      )
    }

    fun searchUnavailableError(lang: AppLanguage): String = when (lang) {
      AppLanguage.AR -> "تعذر جلب المساجد القريبة الآن. تحقق من الاتصال بالإنترنت ثم أعد المحاولة أو افتح تطبيق الخرائط."
      AppLanguage.UR -> "قریبی مساجد لوڈ نہیں ہو سکیں۔ انٹرنیٹ چیک کر کے دوبارہ کوشش کریں یا بیرونی نقشہ کھولیں۔"
      AppLanguage.TR -> "Yakındaki camiler şu anda yüklenemedi. Bağlantıyı kontrol edip tekrar deneyin veya harita uygulamasını açın."
      AppLanguage.ID -> "Gagal memuat masjid terdekat saat ini. Periksa koneksi lalu coba lagi atau buka aplikasi peta."
      AppLanguage.MS -> "Tidak dapat memuatkan masjid berdekatan buat masa ini. Periksa sambungan untuk cuba semula atau buka Peta Luar."
      AppLanguage.BN -> "এই মুহূর্তে নিকটস্থ মসজিদ লোড করা যায়নি। ইন্টারনেট যাচাই করে আবার চেষ্টা করুন বা এক্সটার্নাল ম্যাপ খুলুন।"
      AppLanguage.DE -> "Nahegelegene Moscheen konnten nicht geladen werden. Prüfen Sie Ihre Verbindung oder öffnen Sie eine externe Karte."
      AppLanguage.ES -> "No se pudieron cargar las mezquitas cercanas ahora. Revisa tu conexión o abre el mapa externo."
      AppLanguage.FR -> "Impossible de charger les mosquées proches pour le moment. Vérifiez la connexion ou ouvrez la carte externe."
      AppLanguage.EN -> "Unable to load nearby mosques right now. Check your connection to retry or open External Maps."
    }
  }
}

fun localizedNearbySearchError(lang: AppLanguage): String =
  NearbyMapStrings.searchUnavailableError(lang)

private enum class MapVisualMode { INTERACTIVE_MAP, RADAR }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NearbyMosquesMapBottomSheet(
  mapState: NearbyMosquesMapState,
  savedMosqueNames: Set<String>,
  qiblaBearingDegrees: Double,
  hasLocationPermission: Boolean,
  language: AppLanguage,
  onSelectRadius: (Int) -> Unit,
  onRetrySearch: () -> Unit,
  onRefreshGps: () -> Unit,
  onRequestLocationPermission: () -> Unit,
  onSaveMosque: (NearbyMosquePin) -> Unit,
  onOpenDirections: (NearbyMosquePin) -> Unit,
  onOpenExternalMap: () -> Unit,
  onDismissStatusBanner: () -> Unit,
  onDismiss: () -> Unit,
  onSelectCategory: (NearbyPlaceCategory) -> Unit = {},
  isMosqueQuietActive: Boolean = false,
  mosqueQuietRemainingMinutes: Int = 0,
  onToggleMosqueQuietMode: () -> Unit = {},
  enableWebView: Boolean = true,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val isHalalMode = mapState.category == NearbyPlaceCategory.HALAL_FOOD
  val copy = remember(language) { NearbyMapStrings.forLanguage(language) }
  val sheetTitle = if (isHalalMode) {
    if (isAr) "مطاعم ومتاجر حلال قريبة" else "Nearby Halal Food & Markets"
  } else {
    copy.title
  }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var visualMode by remember {
    mutableStateOf(if (enableWebView) MapVisualMode.INTERACTIVE_MAP else MapVisualMode.RADAR)
  }
  var searchQuery by remember { mutableStateOf("") }
  var selectedMosqueId by remember { mutableStateOf<String?>(null) }
  var focusTrigger by remember { mutableIntStateOf(0) }

  val filteredMosques = remember(mapState.mosques, searchQuery, savedMosqueNames) {
    val q = searchQuery.trim().lowercase()
    mapState.mosques
      .map { pin ->
        val isSaved = pin.isSaved || savedMosqueNames.any { it.equals(pin.name, ignoreCase = true) }
        if (isSaved == pin.isSaved) pin else pin.copy(isSaved = isSaved)
      }
      .filter { pin ->
        q.isEmpty() || pin.name.lowercase().contains(q) || pin.address.lowercase().contains(q)
      }
  }

  val selectedMosque = remember(filteredMosques, selectedMosqueId) {
    filteredMosques.firstOrNull { it.id == selectedMosqueId } ?: filteredMosques.firstOrNull()
  }

  LaunchedEffect(filteredMosques) {
    if (selectedMosqueId == null && filteredMosques.isNotEmpty()) {
      selectedMosqueId = filteredMosques.first().id
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("nearby_mosques_map_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Map,
                contentDescription = copy.title,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Column {
            Text(
              text = sheetTitle,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = buildString {
                if (mapState.cityName.isNotBlank()) append("${mapState.cityName} • ")
                append(String.format(Locale.US, "%.4f, %.4f", mapState.centerLatitude, mapState.centerLongitude))
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        IconButton(
          onClick = {
            if (hasLocationPermission) onRefreshGps() else onRequestLocationPermission()
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("map_refresh_gps_button"),
        ) {
          Icon(
            imageVector = Icons.Default.MyLocation,
            contentDescription = if (hasLocationPermission) copy.refreshGpsLabel else copy.grantGpsLabel,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      // 1-Tap Mosque Quiet Mode (30m silent/vibrate + auto-restore)
      Surface(
        onClick = onToggleMosqueQuietMode,
        shape = RoundedCornerShape(14.dp),
        color = if (isMosqueQuietActive) {
          MaterialTheme.colorScheme.secondaryContainer
        } else {
          MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
          1.dp,
          if (isMosqueQuietActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("nearby_mosques_quiet_mode_button"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (isMosqueQuietActive) Icons.Default.NotificationsOff else Icons.Default.NotificationsActive,
            contentDescription = if (isAr) "وضع المسجد الصامت" else "Mosque Quiet Mode",
            tint = if (isMosqueQuietActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isMosqueQuietActive) {
                if (isAr) "وضع المسجد الصامت مفعّل • متبقي $mosqueQuietRemainingMinutes د"
                else "Mosque Quiet Mode Active • ${mosqueQuietRemainingMinutes}m left"
              } else {
                if (isAr) "وضع المسجد الصامت (30 دقيقة)"
                else "Mosque Quiet Mode (30 min)"
              },
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (isMosqueQuietActive) {
                if (isAr) "اضغط لإنهاء الصامت واستعادة وضع الصوت السابق"
                else "Tap to end quiet mode & restore normal ringer"
              } else {
                if (isAr) "صامت / اهتزاز بضغطة واحدة ثم عودة تلقائية"
                else "1-tap silent/vibrate with automatic restore"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = if (isMosqueQuietActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
          ) {
            Text(
              text = if (isMosqueQuietActive) {
                if (isAr) "إيقاف" else "End"
              } else {
                if (isAr) "تفعيل" else "Activate"
              },
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = if (isMosqueQuietActive) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Category Switcher: Mosques vs Halal Food & Markets
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = !isHalalMode,
          onClick = { onSelectCategory(NearbyPlaceCategory.MOSQUES) },
          leadingIcon = { Icon(Icons.Default.Mosque, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(if (isAr) "المساجد" else "Mosques", maxLines = 1) },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("map_category_mosques"),
        )
        FilterChip(
          selected = isHalalMode,
          onClick = { onSelectCategory(NearbyPlaceCategory.HALAL_FOOD) },
          leadingIcon = { Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(if (isAr) "مطاعم حلال" else "Halal Food", maxLines = 1) },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("map_category_halal"),
        )
      }

      // Radius + Visual Mode Controls
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FilterChip(
          selected = visualMode == MapVisualMode.INTERACTIVE_MAP,
          onClick = { visualMode = MapVisualMode.INTERACTIVE_MAP },
          leadingIcon = { Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(copy.mapModeLabel, maxLines = 1) },
          modifier = Modifier.testTag("map_mode_osm_button"),
        )
        FilterChip(
          selected = visualMode == MapVisualMode.RADAR,
          onClick = { visualMode = MapVisualMode.RADAR },
          leadingIcon = { Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(copy.radarModeLabel, maxLines = 1) },
          modifier = Modifier.testTag("map_mode_radar_button"),
        )
        listOf(2000, 5000, 10000).forEach { radius ->
          FilterChip(
            selected = mapState.radiusMeters == radius,
            onClick = { onSelectRadius(radius) },
            label = { Text("${radius / 1000} ${copy.radiusUnitKm}", maxLines = 1) },
            modifier = Modifier.testTag("map_radius_$radius"),
          )
        }
      }

      // Inline Status / Error Banner (visible inside modal sheet)
      val bannerMessage = mapState.externalLaunchMessage ?: mapState.errorMessage
      if (!bannerMessage.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("map_inline_status_banner"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = bannerMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            if (mapState.errorMessage != null) {
              OutlinedButton(
                onClick = onRetrySearch,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("map_retry_button"),
              ) {
                Text(copy.retryLabel, style = MaterialTheme.typography.labelSmall)
              }
            }
            IconButton(
              onClick = onDismissStatusBanner,
              modifier = Modifier.size(32.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Dismiss",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // Map Visualization Card (100% Native Compose Interactive Slippy Tile Map or Radar)
      Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A203B)),
        modifier = Modifier
          .fillMaxWidth()
          .height(256.dp)
          .testTag("map_canvas_container"),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          if (visualMode == MapVisualMode.INTERACTIVE_MAP) {
            NativeSlippyMosqueMap(
              centerLatitude = mapState.centerLatitude,
              centerLongitude = mapState.centerLongitude,
              radiusMeters = mapState.radiusMeters,
              qiblaBearingDegrees = qiblaBearingDegrees,
              mosques = filteredMosques,
              selectedMosque = selectedMosque,
              focusTrigger = focusTrigger,
              userLabel = copy.userCenterLabel,
              qiblaLabel = copy.qiblaRayLabel,
              zoomInLabel = copy.zoomInLabel,
              zoomOutLabel = copy.zoomOutLabel,
              recenterLabel = copy.recenterLabel,
              isArabic = isAr,
              enableNetworkTiles = enableWebView,
              onSelectMosque = { selectedMosqueId = it.id },
              modifier = Modifier
                .fillMaxSize()
                .testTag("map_native_tile_canvas"),
            )
          } else {
            MosqueRadarCanvas(
              centerLat = mapState.centerLatitude,
              centerLng = mapState.centerLongitude,
              radiusMeters = mapState.radiusMeters,
              qiblaBearingDegrees = qiblaBearingDegrees,
              mosques = filteredMosques,
              selectedMosque = selectedMosque,
              userLabel = copy.userCenterLabel,
              qiblaLabel = copy.qiblaRayLabel,
              isArabic = isAr,
              onSelectMosque = { selectedMosqueId = it.id },
              modifier = Modifier
                .fillMaxSize()
                .testTag("map_radar_canvas"),
            )
          }

          if (mapState.isLoading) {
            Surface(
              shape = RoundedCornerShape(50),
              color = Color(0xCC061915),
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(14.dp),
                  strokeWidth = 2.dp,
                  color = Color(0xFFF5D77F),
                )
                Text(
                  text = copy.loadingLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                )
              }
            }
          }
        }
      }

      // Filter Search Input
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text(copy.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Default.Close, contentDescription = "Clear")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("map_search_input"),
      )

      // Nearby Mosques List
      if (filteredMosques.isEmpty() && !mapState.isLoading) {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("map_empty_state"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Mosque,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(30.dp),
            )
            Text(
              text = copy.noMosquesFound,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilledTonalButton(onClick = onRetrySearch) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(copy.retryLabel)
              }
            }
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("map_mosques_list"),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          filteredMosques.forEachIndexed { index, mosque ->
            val isSelected = selectedMosque?.id == mosque.id
            val distText = GeoMath.formatDistance(mosque.distanceMeters, isAr)
            val cardinal = GeoMath.cardinalLabel(mosque.bearingDegrees, isAr)
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (isSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                  MaterialTheme.colorScheme.surfaceContainer
                }
              ),
              border = if (isSelected) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  selectedMosqueId = mosque.id
                  focusTrigger++
                }
                .testTag("map_mosque_card_$index"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                  modifier = Modifier.size(38.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = if (isHalalMode) Icons.Default.Restaurant else Icons.Default.Mosque,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = mosque.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val subtitle = buildString {
                    append("$distText • $cardinal (${mosque.bearingDegrees.roundToInt()}°)")
                    if (mosque.address.isNotBlank()) append(" • ${mosque.address}")
                  }
                  Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(
                  onClick = { onSaveMosque(mosque) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("map_save_$index"),
                ) {
                  Icon(
                    imageVector = if (mosque.isSaved) Icons.Filled.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                    contentDescription = if (mosque.isSaved) copy.savedLabel else copy.saveMosqueLabel,
                    tint = if (mosque.isSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                FilledTonalButton(
                  onClick = { onOpenDirections(mosque) },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("map_directions_$index"),
                ) {
                  Icon(Icons.Default.Directions, contentDescription = copy.directionsLabel, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(copy.directionsLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
              }
            }
          }
        }
      }

      // Footer Actions: External Maps + Refresh
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onRetrySearch,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("map_footer_refresh_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(copy.retryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
          onClick = onOpenExternalMap,
          modifier = Modifier
            .weight(1.35f)
            .minimumInteractiveComponentSize()
            .testTag("map_open_external_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(copy.openExternalLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

/**
 * 100% Native Jetpack Compose Interactive Slippy Map powered by OkHttp map tiles
 * (Esri World Street Map, OpenStreetMap, Esri Topo, CARTO failover) with smooth pan,
 * pinch-to-zoom, tap-to-select mosque pins, Qibla ray, and search radius overlay.
 */
@Composable
private fun NativeSlippyMosqueMap(
  centerLatitude: Double,
  centerLongitude: Double,
  radiusMeters: Int,
  qiblaBearingDegrees: Double,
  mosques: List<NearbyMosquePin>,
  selectedMosque: NearbyMosquePin?,
  focusTrigger: Int,
  userLabel: String,
  qiblaLabel: String,
  zoomInLabel: String,
  zoomOutLabel: String,
  recenterLabel: String,
  isArabic: Boolean,
  enableNetworkTiles: Boolean,
  onSelectMosque: (NearbyMosquePin) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val tileSizePx = with(density) { 192.dp.toPx() }
  val tileSizeDouble = tileSizePx.toDouble()

  var zoom by remember { mutableIntStateOf(WebMercatorMath.defaultZoomForRadius(radiusMeters)) }
  var viewLat by remember { mutableDoubleStateOf(centerLatitude) }
  var viewLng by remember { mutableDoubleStateOf(centerLongitude) }
  var pinchScaleAccum by remember { mutableFloatStateOf(1f) }
  var canvasSize by remember { mutableStateOf(IntSize.Zero) }
  var tileRevision by remember { mutableIntStateOf(0) }

  // Reset center when user's GPS / active city changes
  LaunchedEffect(centerLatitude, centerLongitude) {
    viewLat = centerLatitude
    viewLng = centerLongitude
  }

  // Adjust default zoom when radius chip changes
  LaunchedEffect(radiusMeters) {
    zoom = WebMercatorMath.defaultZoomForRadius(radiusMeters)
  }

  // Pan to mosque when user explicitly clicks a mosque card from the list
  LaunchedEffect(focusTrigger) {
    if (focusTrigger > 0 && selectedMosque != null) {
      viewLat = selectedMosque.latitude
      viewLng = selectedMosque.longitude
    }
  }

  // Compute integer tile viewport bounds so sub-tile pan frames don't churn visibleTiles
  val tileBounds = if (canvasSize.width <= 0 || canvasSize.height <= 0) {
    null
  } else {
    val cx = WebMercatorMath.lngToPixelX(viewLng, zoom, tileSizeDouble)
    val cy = WebMercatorMath.latToPixelY(viewLat, zoom, tileSizeDouble)
    val left = cx - canvasSize.width / 2.0
    val top = cy - canvasSize.height / 2.0
    val txMin = floor(left / tileSizeDouble).toInt()
    val txMax = floor((left + canvasSize.width) / tileSizeDouble).toInt()
    val tyMin = floor(top / tileSizeDouble).toInt()
    val tyMax = floor((top + canvasSize.height) / tileSizeDouble).toInt()
    TileViewportBounds(txMin = txMin, txMax = txMax, tyMin = tyMin, tyMax = tyMax, zoom = zoom)
  }

  // Compute visible slippy tile keys keyed on integer tile bounds + zoom
  val visibleTiles = remember(tileBounds) {
    if (tileBounds == null) {
      emptyList()
    } else {
      val worldMax = 1 shl tileBounds.zoom
      buildList {
        for (tx in tileBounds.txMin..tileBounds.txMax) {
          for (ty in tileBounds.tyMin..tileBounds.tyMax) {
            if (ty in 0 until worldMax) {
              val wx = ((tx % worldMax) + worldMax) % worldMax
              add(Triple(tx, ty, MapTileKey(zoom = tileBounds.zoom, x = wx, y = ty)))
            }
          }
        }
      }
    }
  }

  // Debounce network tile fetches during fast panning while cached tiles render immediately
  LaunchedEffect(tileBounds, enableNetworkTiles) {
    if (!enableNetworkTiles || visibleTiles.isEmpty()) return@LaunchedEffect
    delay(120L)
    visibleTiles.forEach { (_, _, key) ->
      if (MapTileLoader.getFromMemory(key) == null) {
        launch {
          val bmp = MapTileLoader.loadTile(context, key)
          if (bmp != null) {
            tileRevision++
          }
        }
      }
    }
  }

  Box(
    modifier = modifier.onSizeChanged { canvasSize = it }
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(tileSizeDouble) {
          detectTransformGestures { _, pan, gestureZoom, _ ->
            if (pan != Offset.Zero) {
              val curX = WebMercatorMath.lngToPixelX(viewLng, zoom, tileSizeDouble) - pan.x
              val curY = WebMercatorMath.latToPixelY(viewLat, zoom, tileSizeDouble) - pan.y
              val newLng = WebMercatorMath.pixelXToLng(curX, zoom, tileSizeDouble)
              val wrappedLng = ((newLng + 540.0) % 360.0) - 180.0
              viewLng = wrappedLng
              viewLat = WebMercatorMath.pixelYToLat(curY, zoom, tileSizeDouble)
            }
            if (gestureZoom != 1f) {
              pinchScaleAccum *= gestureZoom
              if (pinchScaleAccum >= 1.38f && zoom < 18) {
                zoom++
                pinchScaleAccum = 1f
              } else if (pinchScaleAccum <= 0.72f && zoom > 10) {
                zoom--
                pinchScaleAccum = 1f
              }
            }
          }
        }
        .pointerInput(mosques, viewLat, viewLng, zoom, tileSizeDouble) {
          detectTapGestures(
            onDoubleTap = {
              if (zoom < 18) zoom++
            },
            onTap = { tap ->
              val cx = WebMercatorMath.lngToPixelX(viewLng, zoom, tileSizeDouble)
              val cy = WebMercatorMath.latToPixelY(viewLat, zoom, tileSizeDouble)
              val halfW = size.width / 2.0
              val halfH = size.height / 2.0
              val hitRadiusPx = 30.dp.toPx().toDouble()
              val nearest = mosques.minByOrNull { pin ->
                val px = halfW + (WebMercatorMath.lngToPixelX(pin.longitude, zoom, tileSizeDouble) - cx)
                val py = halfH + (WebMercatorMath.latToPixelY(pin.latitude, zoom, tileSizeDouble) - cy)
                hypot(tap.x - px, tap.y - py)
              }
              if (nearest != null) {
                val px = halfW + (WebMercatorMath.lngToPixelX(nearest.longitude, zoom, tileSizeDouble) - cx)
                val py = halfH + (WebMercatorMath.latToPixelY(nearest.latitude, zoom, tileSizeDouble) - cy)
                if (hypot(tap.x - px, tap.y - py) <= hitRadiusPx) {
                  onSelectMosque(nearest)
                }
              }
            },
          )
        }
    ) {
      // Trigger redraw whenever newly loaded tiles enter memory cache
      @Suppress("UNUSED_VARIABLE")
      val rev = tileRevision

      // 1. Cartographic dark emerald backdrop + subtle grid (visible while tiles stream in or offline)
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF133B31), Color(0xFF071B16)),
          center = Offset(size.width / 2f, size.height / 2f),
          radius = maxOf(size.width, size.height) * 0.75f,
        )
      )
      val gridColor = Color(0xFF8BE2CC).copy(alpha = 0.08f)
      val gridStep = 36.dp.toPx()
      var gx = gridStep
      while (gx < size.width) {
        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
        gx += gridStep
      }
      var gy = gridStep
      while (gy < size.height) {
        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        gy += gridStep
      }

      val cx = WebMercatorMath.lngToPixelX(viewLng, zoom, tileSizeDouble)
      val cy = WebMercatorMath.latToPixelY(viewLat, zoom, tileSizeDouble)
      val halfW = size.width / 2.0
      val halfH = size.height / 2.0
      val left = cx - halfW
      val top = cy - halfH
      val tileDrawInt = tileSizePx.roundToInt() + 1

      // 2. Real Slippy Map Raster Tiles
      visibleTiles.forEach { (tx, ty, key) ->
        val bmp = MapTileLoader.getFromMemory(key) ?: return@forEach
        val dstX = (tx * tileSizeDouble - left).roundToInt()
        val dstY = (ty * tileSizeDouble - top).roundToInt()
        drawImage(
          image = bmp,
          dstOffset = IntOffset(dstX, dstY),
          dstSize = IntSize(tileDrawInt, tileDrawInt),
        )
      }

      // 3. Search Radius Overlay Circle centered on user's location
      val userX = (halfW + (WebMercatorMath.lngToPixelX(centerLongitude, zoom, tileSizeDouble) - cx)).toFloat()
      val userY = (halfH + (WebMercatorMath.latToPixelY(centerLatitude, zoom, tileSizeDouble) - cy)).toFloat()
      val mpp = WebMercatorMath.metersPerPixel(centerLatitude, zoom, tileSizeDouble)
      val radiusPx = (radiusMeters / mpp).toFloat().coerceIn(18f, maxOf(size.width, size.height) * 2.5f)

      drawCircle(
        color = Color(0xFF0E7C66).copy(alpha = 0.12f),
        radius = radiusPx,
        center = Offset(userX, userY),
      )
      drawCircle(
        color = Color(0xFF0E7C66).copy(alpha = 0.78f),
        radius = radiusPx,
        center = Offset(userX, userY),
        style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))),
      )

      // 4. Qibla Directional Ray with dark halo for crisp contrast on bright street maps
      val qRad = Math.toRadians(qiblaBearingDegrees)
      val qLen = min(radiusPx, 86.dp.toPx())
      val qEnd = Offset(
        userX + qLen * sin(qRad).toFloat(),
        userY - qLen * cos(qRad).toFloat(),
      )
      drawLine(
        color = Color(0xAA061A15),
        start = Offset(userX, userY),
        end = qEnd,
        strokeWidth = 4.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
      )
      drawLine(
        color = Color(0xFFF5C542),
        start = Offset(userX, userY),
        end = qEnd,
        strokeWidth = 2.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
      )

      // 5. Discovered Mosque Pins (unselected first, selected on top)
      val unselectedPins = mosques.filter { it.id != selectedMosque?.id }
      val orderedPins = if (selectedMosque != null && mosques.any { it.id == selectedMosque.id }) {
        unselectedPins + selectedMosque
      } else {
        unselectedPins
      }

      orderedPins.forEach { pin ->
        val px = (halfW + (WebMercatorMath.lngToPixelX(pin.longitude, zoom, tileSizeDouble) - cx)).toFloat()
        val py = (halfH + (WebMercatorMath.latToPixelY(pin.latitude, zoom, tileSizeDouble) - cy)).toFloat()
        if (px < -36f || px > size.width + 36f || py < -36f || py > size.height + 36f) return@forEach

        val isSel = pin.id == selectedMosque?.id
        if (isSel) {
          drawCircle(
            color = Color(0xFFF5C542).copy(alpha = 0.36f),
            radius = 19.dp.toPx(),
            center = Offset(px, py),
          )
        }
        // Dark drop ring for contrast on both light street tiles and dark backgrounds
        drawCircle(
          color = Color(0xCC061A15),
          radius = if (isSel) 11.5.dp.toPx() else 8.5.dp.toPx(),
          center = Offset(px, py + 1.dp.toPx()),
        )
        drawCircle(
          color = if (isSel) Color.White else Color(0xFF061A15),
          radius = if (isSel) 11.dp.toPx() else 8.dp.toPx(),
          center = Offset(px, py),
        )
        drawCircle(
          color = if (isSel) Color(0xFFE6A817) else Color(0xFF0E9F7F),
          radius = if (isSel) 9.dp.toPx() else 6.5.dp.toPx(),
          center = Offset(px, py),
        )
        drawCircle(
          color = Color.White,
          radius = if (isSel) 3.2.dp.toPx() else 2.2.dp.toPx(),
          center = Offset(px, py),
        )
      }

      // 6. User Center Location Marker
      drawCircle(
        color = Color(0xFF1A73E8).copy(alpha = 0.25f),
        radius = 15.dp.toPx(),
        center = Offset(userX, userY),
      )
      drawCircle(
        color = Color.White,
        radius = 7.5.dp.toPx(),
        center = Offset(userX, userY),
      )
      drawCircle(
        color = Color(0xFF0E7C66),
        radius = 5.dp.toPx(),
        center = Offset(userX, userY),
      )
    }

    // Native Compose Zoom + Recenter Controls
    Column(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      MapControlPillButton(
        icon = Icons.Default.Add,
        contentDescription = zoomInLabel,
        onClick = { if (zoom < 18) zoom++ },
        testTag = "map_zoom_in_button",
      )
      MapControlPillButton(
        icon = Icons.Default.Remove,
        contentDescription = zoomOutLabel,
        onClick = { if (zoom > 10) zoom-- },
        testTag = "map_zoom_out_button",
      )
      MapControlPillButton(
        icon = Icons.Default.GpsFixed,
        contentDescription = recenterLabel,
        onClick = {
          viewLat = centerLatitude
          viewLng = centerLongitude
          zoom = WebMercatorMath.defaultZoomForRadius(radiusMeters)
        },
        testTag = "map_recenter_button",
      )
    }

    // Selected Mosque or Qibla Floating Info Bar
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = Color(0xDF061A15),
      border = BorderStroke(1.dp, Color(0xFFF5D77F).copy(alpha = 0.65f)),
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(start = 8.dp, bottom = 8.dp, end = 96.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = if (selectedMosque != null) Icons.Default.Mosque else Icons.Default.Explore,
          contentDescription = null,
          tint = Color(0xFFF5D77F),
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = if (selectedMosque != null) {
            "${selectedMosque.name} • ${GeoMath.formatDistance(selectedMosque.distanceMeters, isArabic)}"
          } else {
            "$userLabel • $qiblaLabel ${qiblaBearingDegrees.roundToInt()}°"
          },
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    // Attribution badge
    Surface(
      shape = RoundedCornerShape(6.dp),
      color = Color(0xAA061A15),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(6.dp),
    ) {
      Text(
        text = "© Esri • OSM",
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.85f),
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
      )
    }
  }
}

@Composable
private fun MapControlPillButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = Color(0xDF061A15),
    border = BorderStroke(1.dp, Color(0xFF8BE2CC).copy(alpha = 0.45f)),
    modifier = Modifier
      .size(38.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun MosqueRadarCanvas(
  centerLat: Double,
  centerLng: Double,
  radiusMeters: Int,
  qiblaBearingDegrees: Double,
  mosques: List<NearbyMosquePin>,
  selectedMosque: NearbyMosquePin?,
  userLabel: String,
  qiblaLabel: String,
  isArabic: Boolean,
  onSelectMosque: (NearbyMosquePin) -> Unit,
  modifier: Modifier = Modifier,
) {
  val pinPositions = remember(centerLat, centerLng, radiusMeters, mosques) {
    mosques.map { pin ->
      val ratio = (pin.distanceMeters / radiusMeters.coerceAtLeast(500).toDouble()).coerceIn(0.08, 0.92).toFloat()
      val rad = Math.toRadians(pin.bearingDegrees)
      Triple(pin, (ratio * sin(rad).toFloat()), (-ratio * cos(rad).toFloat()))
    }
  }

  Box(modifier = modifier) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(pinPositions) {
          detectTapGestures { tap ->
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = (min(size.width, size.height) / 2f) * 0.84f
            val hit = pinPositions.minByOrNull { (_, nx, ny) ->
              val px = cx + nx * maxR
              val py = cy + ny * maxR
              hypot((tap.x - px).toDouble(), (tap.y - py).toDouble())
            }
            if (hit != null) {
              val px = cx + hit.second * maxR
              val py = cy + hit.third * maxR
              if (hypot((tap.x - px).toDouble(), (tap.y - py).toDouble()) <= 56.0) {
                onSelectMosque(hit.first)
              }
            }
          }
        }
    ) {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF133B31), Color(0xFF071B16)),
          center = Offset(size.width / 2f, size.height / 2f),
          radius = maxOf(size.width, size.height) * 0.7f,
        )
      )

      val cx = size.width / 2f
      val cy = size.height / 2f
      val maxR = (min(size.width, size.height) / 2f) * 0.84f

      // Subtle map grid lines
      val gridColor = Color(0xFF8BE2CC).copy(alpha = 0.08f)
      val step = 36.dp.toPx()
      var gx = step
      while (gx < size.width) {
        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
        gx += step
      }
      var gy = step
      while (gy < size.height) {
        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        gy += step
      }

      // Concentric range circles (50% and 100%)
      drawCircle(
        color = Color(0xFF8BE2CC).copy(alpha = 0.24f),
        radius = maxR * 0.5f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))),
      )
      drawCircle(
        color = Color(0xFF8BE2CC).copy(alpha = 0.34f),
        radius = maxR,
        center = Offset(cx, cy),
        style = Stroke(width = 2f),
      )

      // Qibla directional ray
      val qRad = Math.toRadians(qiblaBearingDegrees)
      val qEnd = Offset(
        cx + maxR * 0.96f * sin(qRad).toFloat(),
        cy - maxR * 0.96f * cos(qRad).toFloat(),
      )
      drawLine(
        color = Color(0xFFF5D77F).copy(alpha = 0.6f),
        start = Offset(cx, cy),
        end = qEnd,
        strokeWidth = 3f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
      )

      // Discovered mosque pins
      pinPositions.forEach { (pin, nx, ny) ->
        val px = cx + nx * maxR
        val py = cy + ny * maxR
        val isSel = selectedMosque?.id == pin.id
        if (isSel) {
          drawCircle(
            color = Color(0xFFF5D77F).copy(alpha = 0.32f),
            radius = 16.dp.toPx(),
            center = Offset(px, py),
          )
        }
        drawCircle(
          color = if (isSel) Color(0xFFF5D77F) else Color(0xFF4CD9B0),
          radius = if (isSel) 8.dp.toPx() else 6.dp.toPx(),
          center = Offset(px, py),
        )
        drawCircle(
          color = Color(0xFF061A15),
          radius = if (isSel) 3.dp.toPx() else 2.2.dp.toPx(),
          center = Offset(px, py),
        )
      }

      // User center marker
      drawCircle(
        color = Color(0xFF8BE2CC).copy(alpha = 0.25f),
        radius = 14.dp.toPx(),
        center = Offset(cx, cy),
      )
      drawCircle(
        color = Color.White,
        radius = 6.dp.toPx(),
        center = Offset(cx, cy),
      )
      drawCircle(
        color = Color(0xFF0E7C66),
        radius = 4.dp.toPx(),
        center = Offset(cx, cy),
      )
    }

    // Compass & legend overlays
    Text(
      text = if (isArabic) "ش" else "N",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color = Color(0xFF8BE2CC),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 6.dp),
    )

    Surface(
      shape = RoundedCornerShape(50),
      color = Color(0xB3061A15),
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(8.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Explore,
          contentDescription = null,
          tint = Color(0xFFF5D77F),
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = "$qiblaLabel ${qiblaBearingDegrees.roundToInt()}° • $userLabel",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
        )
      }
    }

    selectedMosque?.let { sel ->
      Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xCC12382E),
        border = BorderStroke(1.dp, Color(0xFFF5D77F)),
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(8.dp),
      ) {
        Text(
          text = "${sel.name} • ${GeoMath.formatDistance(sel.distanceMeters, isArabic)}",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = Color(0xFFF5D77F),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }
  }
}

private data class TileViewportBounds(
  val txMin: Int,
  val txMax: Int,
  val tyMin: Int,
  val tyMax: Int,
  val zoom: Int,
)
