package com.taha.azanquran.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.taha.azanquran.R
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.EnhancementCopy
import com.taha.azanquran.localization.EnhancementScreenCopy
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.location.MapTileKey
import com.taha.azanquran.location.MapTileLoader
import com.taha.azanquran.sensors.CompassReading
import com.taha.azanquran.ui.components.ArQiblaCameraOverlay
import com.taha.azanquran.ui.components.MultiPaneLayout
import com.taha.azanquran.ui.components.PermissionRationaleDialog
import com.taha.azanquran.ui.components.PermissionRationaleType
import com.taha.azanquran.ui.components.QiblaCompass
import com.taha.azanquran.ui.components.WebMercatorMath
import com.taha.azanquran.ui.components.localizedCardinalDirection
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import com.taha.azanquran.ui.viewmodel.PrayerDashboardUiState
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

private enum class QiblaViewMode { COMPASS_2D, CAMERA_AR, MAP }

private val QiblaScreenBackdropBrush = Brush.verticalGradient(
  colors = listOf(
    Color(0xFF050505),
    Color(0xFF160D06),
    Color(0xFF080706),
    Color(0xFF050505),
  ),
)

@Composable
fun QiblaCompassScreen(
  uiState: PrayerDashboardUiState,
  compass: CompassReading,
  hasLocationPermission: Boolean,
  onRequestLocation: () -> Unit,
  onRefreshGps: () -> Unit,
  hasCameraPermissionOverride: Boolean? = null,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val isAr = uiState.settings.language == AppLanguage.AR || uiState.settings.language == AppLanguage.UR
  val enhancementCopy = remember(uiState.settings.language) {
    EnhancementCopy.forLanguage(uiState.settings.language)
  }

  val schedule = uiState.schedule
  val latitude = schedule?.latitude ?: uiState.settings.activeCity.latitude
  val longitude = schedule?.longitude ?: uiState.settings.activeCity.longitude
  val qiblaBearing = schedule?.qiblaBearingDegrees
    ?: PrayerTimesCalculator.qiblaBearing(latitude, longitude)
  val distanceKm = schedule?.distanceToMakkahKm
    ?: PrayerTimesCalculator.distanceToKaabaKm(latitude, longitude)
  val locationTitle = schedule?.let { "${it.cityName}, ${it.country}" }
    ?: "${uiState.settings.activeCity.name}, ${uiState.settings.activeCity.country}"

  var viewMode by rememberSaveable { mutableStateOf(QiblaViewMode.COMPASS_2D) }
  var systemCameraGranted by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        systemCameraGranted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }
  val hasCameraPermission = hasCameraPermissionOverride ?: systemCameraGranted

  val cameraLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    systemCameraGranted = granted
  }

  var showCameraRationale by remember { mutableStateOf(false) }

  // Isolate rapidly changing sensor reads behind a stable provider so static panes skip recomposition.
  val latestCompass by rememberUpdatedState(compass)
  val compassProvider = remember { { latestCompass } }
  val needsCalibration = compass.needsCalibration

  val onSelect2d = remember { { viewMode = QiblaViewMode.COMPASS_2D } }
  val onSelectMap = remember { { viewMode = QiblaViewMode.MAP } }
  val onSelectArMode = remember(hasCameraPermissionOverride, systemCameraGranted) {
    {
      viewMode = QiblaViewMode.CAMERA_AR
      if (hasCameraPermissionOverride == null && !systemCameraGranted) {
        showCameraRationale = true
      }
    }
  }
  val requestCameraWithRationale = remember(hasCameraPermissionOverride, systemCameraGranted) {
    {
      if (hasCameraPermissionOverride == null && !systemCameraGranted) {
        showCameraRationale = true
      }
    }
  }
  val onGpsAction = remember(hasLocationPermission, onRefreshGps, onRequestLocation) {
    { if (hasLocationPermission) onRefreshGps() else onRequestLocation() }
  }

  val cardinalDir = remember(qiblaBearing, isAr) {
    localizedCardinalDirection(qiblaBearing, isAr)
  }
  val formattedDistance = remember(distanceKm) {
    java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(distanceKm)
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(QiblaScreenBackdropBrush),
  ) {
    QiblaArabesqueDecor()
    MultiPaneLayout(
      maxTwoPaneWidth = 980.dp,
      maxSingleColumnWidth = 620.dp,
      primaryWeight = 0.5f,
      secondaryWeight = 0.5f,
      paneSpacing = 24.dp,
      twoPaneHorizontalPadding = 24.dp,
      twoPaneVerticalPadding = 18.dp,
      twoPaneVerticalAlignment = Alignment.CenterVertically,
      primaryPane = { paneModifier ->
        Box(
          modifier = paneModifier.testTag("qibla_compass_pane"),
          contentAlignment = Alignment.Center,
        ) {
          QiblaVisualizationContent(
            viewMode = viewMode,
            hasCameraPermission = hasCameraPermission,
            latitude = latitude,
            longitude = longitude,
            qiblaBearing = qiblaBearing,
            distanceKm = distanceKm,
            compassProvider = compassProvider,
            copy = enhancementCopy,
            isAr = isAr,
            onRequestCameraPermission = requestCameraWithRationale,
            onFallbackTo2d = onSelect2d,
          )
        }
      },
      secondaryPane = { paneModifier ->
        QiblaTwoPaneDetails(
          modifier = paneModifier,
          strings = strings,
          locationTitle = locationTitle,
          viewMode = viewMode,
          copy = enhancementCopy,
          isAr = isAr,
          formattedDistance = formattedDistance,
          qiblaBearing = qiblaBearing,
          cardinalDir = cardinalDir,
          needsCalibration = needsCalibration,
          hasLocationPermission = hasLocationPermission,
          onSelect2d = onSelect2d,
          onSelectAr = onSelectArMode,
          onSelectMap = onSelectMap,
          onGpsAction = onGpsAction,
        )
      },
      singleColumnContent = { singleModifier ->
        Column(
          modifier = singleModifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          QiblaModeToggleRow(
            viewMode = viewMode,
            copy = enhancementCopy,
            isAr = isAr,
            onSelect2d = onSelect2d,
            onSelectAr = onSelectArMode,
            onSelectMap = onSelectMap,
          )

          Spacer(Modifier.height(20.dp))

          QiblaVisualizationContent(
            viewMode = viewMode,
            hasCameraPermission = hasCameraPermission,
            latitude = latitude,
            longitude = longitude,
            qiblaBearing = qiblaBearing,
            distanceKm = distanceKm,
            compassProvider = compassProvider,
            copy = enhancementCopy,
            isAr = isAr,
            onRequestCameraPermission = requestCameraWithRationale,
            onFallbackTo2d = onSelect2d,
          )

          Spacer(Modifier.height(18.dp))

          QiblaSingleColumnDetails(
            strings = strings,
            locationTitle = locationTitle,
            isAr = isAr,
            formattedDistance = formattedDistance,
            qiblaBearing = qiblaBearing,
            cardinalDir = cardinalDir,
            needsCalibration = needsCalibration,
            hasLocationPermission = hasLocationPermission,
            onGpsAction = onGpsAction,
          )
        }
      },
    )
  }

  if (showCameraRationale) {
    PermissionRationaleDialog(
      type = PermissionRationaleType.CAMERA_AR,
      language = uiState.settings.language,
      onConfirm = {
        showCameraRationale = false
        cameraLauncher.launch(Manifest.permission.CAMERA)
      },
      onDismiss = { showCameraRationale = false },
    )
  }
}

@Composable
private fun QiblaArabesqueDecor() {
  Box(modifier = Modifier.fillMaxSize()) {
    Image(
      painter = painterResource(id = R.drawable.bg_arabesque_pattern),
      contentDescription = null,
      alpha = 0.18f,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .size(160.dp),
    )
    Image(
      painter = painterResource(id = R.drawable.bg_arabesque_pattern),
      contentDescription = null,
      alpha = 0.14f,
      modifier = Modifier
        .align(Alignment.BottomStart)
        .size(160.dp),
    )
  }
}

@Composable
private fun QiblaTwoPaneDetails(
  modifier: Modifier,
  strings: AppStrings,
  locationTitle: String,
  viewMode: QiblaViewMode,
  copy: EnhancementScreenCopy,
  isAr: Boolean,
  formattedDistance: String,
  qiblaBearing: Double,
  cardinalDir: String,
  needsCalibration: Boolean,
  hasLocationPermission: Boolean,
  onSelect2d: () -> Unit,
  onSelectAr: () -> Unit,
  onSelectMap: () -> Unit,
  onGpsAction: () -> Unit,
) {
  Column(
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .testTag("qibla_details_pane"),
    horizontalAlignment = Alignment.Start,
  ) {
    Text(
      text = strings.qiblaDirection,
      style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
      color = Color(0xFFFCD34D),
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = locationTitle,
      style = MaterialTheme.typography.titleMedium,
      color = Color(0xFFA8A29E),
    )
    Spacer(Modifier.height(14.dp))
    QiblaModeToggleRow(
      viewMode = viewMode,
      copy = copy,
      isAr = isAr,
      onSelect2d = onSelect2d,
      onSelectAr = onSelectAr,
      onSelectMap = onSelectMap,
    )
    Spacer(Modifier.height(16.dp))
    Text(
      text = if (isAr) "المسافة: $formattedDistance كم" else "${strings.distanceToMakkah}: $formattedDistance km",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
      color = Color(0xFFFAF7F2),
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = if (isAr) "الدرجة: ${qiblaBearing.roundToInt()}° $cardinalDir" else "Degree: ${qiblaBearing.roundToInt()}° $cardinalDir",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
      color = Color(0xFFE7DFD5),
    )
    if (needsCalibration) {
      Spacer(Modifier.height(14.dp))
      Text(
        text = strings.compassCalibrationHint,
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFFA8A29E),
      )
    }
    Spacer(Modifier.height(18.dp))
    FilledTonalButton(
      onClick = onGpsAction,
      colors = ButtonDefaults.filledTonalButtonColors(
        containerColor = Color(0x33F59E0B),
        contentColor = Color(0xFFFCD34D),
      ),
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("qibla_gps_button"),
    ) {
      Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(if (hasLocationPermission) strings.refreshLocation else strings.grantLocation)
    }
  }
}

@Composable
private fun QiblaSingleColumnDetails(
  strings: AppStrings,
  locationTitle: String,
  isAr: Boolean,
  formattedDistance: String,
  qiblaBearing: Double,
  cardinalDir: String,
  needsCalibration: Boolean,
  hasLocationPermission: Boolean,
  onGpsAction: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = strings.qiblaDirection,
      style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
      color = Color(0xFFFCD34D),
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = if (isAr) "المسافة: $formattedDistance كم" else "${strings.distanceToMakkah}: $formattedDistance km",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
      color = Color(0xFFFAF7F2),
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = if (isAr) "الدرجة: ${qiblaBearing.roundToInt()}° $cardinalDir" else "Degree: ${qiblaBearing.roundToInt()}° $cardinalDir",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
      color = Color(0xFFE7DFD5),
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = locationTitle,
      style = MaterialTheme.typography.bodyMedium,
      color = Color(0xFFA8A29E),
      textAlign = TextAlign.Center,
    )

    if (needsCalibration) {
      Spacer(Modifier.height(12.dp))
      Text(
        text = strings.compassCalibrationHint,
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFFA8A29E),
        textAlign = TextAlign.Center,
      )
    }

    Spacer(Modifier.height(18.dp))
    FilledTonalButton(
      onClick = onGpsAction,
      colors = ButtonDefaults.filledTonalButtonColors(
        containerColor = Color(0x33F59E0B),
        contentColor = Color(0xFFFCD34D),
      ),
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("qibla_gps_button"),
    ) {
      Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(if (hasLocationPermission) strings.refreshLocation else strings.grantLocation)
    }
    Spacer(Modifier.height(24.dp))
  }
}

@Composable
private fun QiblaModeToggleRow(
  viewMode: QiblaViewMode,
  copy: EnhancementScreenCopy,
  isAr: Boolean,
  onSelect2d: () -> Unit,
  onSelectAr: () -> Unit,
  onSelectMap: () -> Unit,
) {
  val chipColors = FilterChipDefaults.filterChipColors(
    containerColor = Color(0xFF141414),
    labelColor = Color(0xFFA8A29E),
    iconColor = Color(0xFFA8A29E),
    selectedContainerColor = Color(0x38F59E0B),
    selectedLabelColor = Color(0xFFFCD34D),
    selectedLeadingIconColor = Color(0xFFFCD34D),
  )
  val chipBorder = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = false,
    borderColor = Color(0xFF2D2418),
    selectedBorderColor = Color(0xCCF59E0B),
  )

  Row(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    FilterChip(
      selected = viewMode == QiblaViewMode.COMPASS_2D,
      onClick = onSelect2d,
      colors = chipColors,
      border = chipBorder,
      leadingIcon = {
        Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
      },
      label = { Text(copy.mode2dCompass) },
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("qibla_mode_2d_button"),
    )
    FilterChip(
      selected = viewMode == QiblaViewMode.CAMERA_AR,
      onClick = onSelectAr,
      colors = chipColors,
      border = chipBorder,
      leadingIcon = {
        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
      },
      label = { Text(copy.modeCameraAr) },
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("qibla_mode_ar_button"),
    )
    FilterChip(
      selected = viewMode == QiblaViewMode.MAP,
      onClick = onSelectMap,
      colors = chipColors,
      border = chipBorder,
      leadingIcon = {
        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
      },
      label = { Text(if (isAr) "الخريطة" else "Map") },
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("qibla_mode_map_button"),
    )
  }
}

@Composable
private fun QiblaVisualizationContent(
  viewMode: QiblaViewMode,
  hasCameraPermission: Boolean,
  latitude: Double,
  longitude: Double,
  qiblaBearing: Double,
  distanceKm: Int,
  compassProvider: () -> CompassReading,
  copy: EnhancementScreenCopy,
  isAr: Boolean,
  onRequestCameraPermission: () -> Unit,
  onFallbackTo2d: () -> Unit,
) {
  when (viewMode) {
    QiblaViewMode.COMPASS_2D -> {
      Qibla2dCompassHost(
        latitude = latitude,
        longitude = longitude,
        qiblaBearing = qiblaBearing,
        compassProvider = compassProvider,
      )
    }
    QiblaViewMode.MAP -> {
      QiblaKaabaMapCard(
        latitude = latitude,
        longitude = longitude,
        qiblaBearing = qiblaBearing,
        distanceKm = distanceKm,
        isAr = isAr,
      )
    }
    QiblaViewMode.CAMERA_AR -> {
      if (hasCameraPermission) {
        QiblaArCameraHost(
          qiblaBearing = qiblaBearing,
          compassProvider = compassProvider,
          copy = copy,
        )
      } else {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("qibla_camera_permission_fallback"),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          ),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.CameraAlt,
              contentDescription = copy.cameraPermissionTitle,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = copy.cameraPermissionTitle,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              textAlign = TextAlign.Center,
            )
            Text(
              text = copy.cameraPermissionRationale,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = onFallbackTo2d,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("qibla_fallback_2d_button"),
              ) {
                Text(copy.use2dCompassFallback)
              }
              Button(
                onClick = onRequestCameraPermission,
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("qibla_grant_camera_button"),
              ) {
                Text(copy.grantCameraPermission)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun Qibla2dCompassHost(
  latitude: Double,
  longitude: Double,
  qiblaBearing: Double,
  compassProvider: () -> CompassReading,
) {
  QiblaCompass(
    userLatitude = latitude,
    userLongitude = longitude,
    qiblaBearingDegrees = qiblaBearing,
    externalCompassReading = compassProvider(),
  )
}

@Composable
private fun QiblaArCameraHost(
  qiblaBearing: Double,
  compassProvider: () -> CompassReading,
  copy: EnhancementScreenCopy,
) {
  val compass = compassProvider()
  ArQiblaCameraOverlay(
    azimuthDegrees = if (compass.hasSensor) compass.azimuthDegrees else qiblaBearing.toFloat(),
    qiblaBearingDegrees = qiblaBearing,
    hasSensor = compass.hasSensor,
    copy = copy,
  )
}

@Composable
private fun QiblaKaabaMapCard(
  latitude: Double,
  longitude: Double,
  qiblaBearing: Double,
  distanceKm: Int,
  isAr: Boolean,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val tileSizePx = with(density) { 192.dp.toPx() }
  val tileSizeDouble = tileSizePx.toDouble()
  var zoom by remember { mutableIntStateOf(15) }
  var canvasSize by remember { mutableStateOf(IntSize.Zero) }
  var tileRevision by remember { mutableIntStateOf(0) }

  val visibleTiles = remember(latitude, longitude, zoom, canvasSize, tileSizeDouble) {
    if (canvasSize.width <= 0 || canvasSize.height <= 0) {
      emptyList()
    } else {
      val worldMax = 1 shl zoom
      val cx = WebMercatorMath.lngToPixelX(longitude, zoom, tileSizeDouble)
      val cy = WebMercatorMath.latToPixelY(latitude, zoom, tileSizeDouble)
      val left = cx - canvasSize.width / 2.0
      val top = cy - canvasSize.height / 2.0
      val txMin = floor(left / tileSizeDouble).toInt()
      val txMax = floor((left + canvasSize.width) / tileSizeDouble).toInt()
      val tyMin = floor(top / tileSizeDouble).toInt()
      val tyMax = floor((top + canvasSize.height) / tileSizeDouble).toInt()
      buildList {
        for (tx in txMin..txMax) {
          for (ty in tyMin..tyMax) {
            if (ty in 0 until worldMax) {
              val wx = ((tx % worldMax) + worldMax) % worldMax
              add(Triple(tx, ty, MapTileKey(zoom = zoom, x = wx, y = ty)))
            }
          }
        }
      }
    }
  }

  LaunchedEffect(visibleTiles) {
    visibleTiles.forEach { (_, _, key) ->
      if (MapTileLoader.getFromMemory(key) == null) {
        launch {
          val bmp = MapTileLoader.loadTile(context, key)
          if (bmp != null) tileRevision++
        }
      }
    }
  }

  val paletteAccents = LocalTahaPaletteColors.current
  Card(
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    colors = CardDefaults.cardColors(containerColor = paletteAccents.mapBackdropGradient.last()),
    modifier = Modifier
      .fillMaxWidth()
      .height(310.dp)
      .testTag("qibla_map_card"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .onSizeChanged { canvasSize = it },
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val rev = tileRevision
        drawRect(
          brush = Brush.radialGradient(
            colors = paletteAccents.mapBackdropGradient,
            center = Offset(size.width / 2f, size.height / 2f),
            radius = maxOf(size.width, size.height) * 0.75f,
          )
        )
        val cx = WebMercatorMath.lngToPixelX(longitude, zoom, tileSizeDouble)
        val cy = WebMercatorMath.latToPixelY(latitude, zoom, tileSizeDouble)
        val halfW = size.width / 2.0
        val halfH = size.height / 2.0
        val left = cx - halfW
        val top = cy - halfH
        val tileDrawInt = tileSizePx.roundToInt() + 1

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

        val center = Offset(size.width / 2f, size.height / 2f)
        val rad = Math.toRadians(qiblaBearing)
        val rayLen = maxOf(size.width, size.height) * 0.6f
        val qEnd = Offset(
          center.x + rayLen * sin(rad).toFloat(),
          center.y - rayLen * cos(rad).toFloat(),
        )

        // Contrast halo + warm amber geodesic Qibla line toward Kaaba
        drawLine(
          color = Color(0xCC0A0806),
          start = center,
          end = qEnd,
          strokeWidth = 7.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f)),
        )
        drawLine(
          color = Color(0xFFF59E0B),
          start = center,
          end = qEnd,
          strokeWidth = 3.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f)),
        )

        // Kaaba marker badge along the ray
        val badgeDist = minOf(size.width, size.height) * 0.34f
        val kaabaPoint = Offset(
          center.x + badgeDist * sin(rad).toFloat(),
          center.y - badgeDist * cos(rad).toFloat(),
        )
        drawCircle(color = Color(0xFF0A0908), radius = 14.dp.toPx(), center = kaabaPoint)
        drawCircle(color = Color(0xFFFCD34D), radius = 14.dp.toPx(), center = kaabaPoint, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = Color(0xFFF59E0B), radius = 4.dp.toPx(), center = kaabaPoint)

        // User pin at center
        drawCircle(color = Color(0x44F59E0B), radius = 20.dp.toPx(), center = center)
        drawCircle(color = Color(0xFFFAF7F2), radius = 9.dp.toPx(), center = center)
        drawCircle(color = Color(0xFFF59E0B), radius = 6.dp.toPx(), center = center)
      }

      // Top Qibla heading badge
      Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xE6141210),
        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.7f)),
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(12.dp),
      ) {
        Text(
          text = if (isAr) {
            "اتجاه الكعبة ${qiblaBearing.roundToInt()}° • $distanceKm كم"
          } else {
            "Kaaba ${qiblaBearing.roundToInt()}° • $distanceKm km"
          },
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = Color(0xFFFCD34D),
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }

      // Zoom controls on bottom-end
      Column(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(shape = CircleShape, color = Color(0xE6141210), border = BorderStroke(0.8.dp, Color(0xFF2D2418))) {
          IconButton(
            onClick = { if (zoom < 18) zoom++ },
            modifier = Modifier.size(38.dp),
          ) {
            Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = Color(0xFFFAF7F2), modifier = Modifier.size(18.dp))
          }
        }
        Surface(shape = CircleShape, color = Color(0xE6141210), border = BorderStroke(0.8.dp, Color(0xFF2D2418))) {
          IconButton(
            onClick = { if (zoom > 4) zoom-- },
            modifier = Modifier.size(38.dp),
          ) {
            Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = Color(0xFFFAF7F2), modifier = Modifier.size(18.dp))
          }
        }
        Surface(shape = CircleShape, color = Color(0xE6141210), border = BorderStroke(0.8.dp, Color(0xFF2D2418))) {
          IconButton(
            onClick = { zoom = 15 },
            modifier = Modifier.size(38.dp),
          ) {
            Icon(Icons.Default.GpsFixed, contentDescription = "Reset zoom", tint = Color(0xFFFCD34D), modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun QiblaMetricsCardsRow(
  strings: AppStrings,
  qiblaBearing: Double,
  distanceKm: Int,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Card(
      modifier = Modifier.weight(1f),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = strings.qiblaDirection,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "${qiblaBearing.roundToInt()}°",
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    Card(
      modifier = Modifier.weight(1f),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = strings.distanceToMakkah,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "$distanceKm km",
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    }
  }
}
