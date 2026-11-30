package com.taha.azanquran.ui.components

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.taha.azanquran.localization.EnhancementScreenCopy
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import kotlin.math.abs
import kotlin.math.roundToInt

object ArQiblaMath {
  /**
   * Shortest signed angle from device heading [azimuthDegrees] to [qiblaBearingDegrees],
   * normalized into (-180f, +180f]. Negative means turn left; positive means turn right.
   */
  fun signedAzimuthDelta(azimuthDegrees: Float, qiblaBearingDegrees: Double): Float {
    val raw = ((qiblaBearingDegrees.toFloat() - azimuthDegrees) % 360f + 540f) % 360f - 180f
    return if (raw <= -180f) raw + 360f else raw
  }

  fun isAligned(deltaDegrees: Float, thresholdDegrees: Float = 5f): Boolean =
    abs(deltaDegrees) <= thresholdDegrees
}

@Composable
fun ArQiblaCameraOverlay(
  azimuthDegrees: Float,
  qiblaBearingDegrees: Double,
  hasSensor: Boolean,
  copy: EnhancementScreenCopy,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val density = LocalDensity.current

  var cameraPreviewReady by remember { mutableStateOf(false) }
  var cameraFallbackNoteVisible by remember { mutableStateOf(false) }

  val previewView = remember(context) {
    runCatching {
      PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
      }
    }.getOrNull()
  }

  DisposableEffect(lifecycleOwner, previewView) {
    var boundProvider: ProcessCameraProvider? = null
    var isDisposed = false
    if (previewView != null) {
      val future = runCatching { ProcessCameraProvider.getInstance(context) }.getOrNull()
      if (future != null) {
        val listener = Runnable {
          if (isDisposed) return@Runnable
          runCatching {
            val provider = future.get()
            if (isDisposed) return@Runnable
            boundProvider = provider
            val preview = Preview.Builder().build().apply {
              surfaceProvider = previewView.surfaceProvider
            }
            provider.unbindAll()
            provider.bindToLifecycle(
              lifecycleOwner,
              CameraSelector.DEFAULT_BACK_CAMERA,
              preview,
            )
            cameraPreviewReady = true
            cameraFallbackNoteVisible = false
          }.onFailure {
            if (!isDisposed) {
              cameraPreviewReady = false
              cameraFallbackNoteVisible = true
            }
          }
        }
        runCatching {
          future.addListener(listener, ContextCompat.getMainExecutor(context))
        }.onFailure {
          cameraPreviewReady = false
          cameraFallbackNoteVisible = true
        }
      } else {
        cameraFallbackNoteVisible = true
      }
    } else {
      cameraFallbackNoteVisible = true
    }

    onDispose {
      isDisposed = true
      runCatching { boundProvider?.unbindAll() }
    }
  }

  val deltaDegrees = ArQiblaMath.signedAzimuthDelta(azimuthDegrees, qiblaBearingDegrees)
  val isAligned = hasSensor && ArQiblaMath.isAligned(deltaDegrees, thresholdDegrees = 5f)
  val clampedNormalized = (deltaDegrees.coerceIn(-45f, 45f) / 45f)
  val animatedNormalized by animateFloatAsState(
    targetValue = clampedNormalized,
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
    label = "arKaabaHorizontal",
  )

  val goldAccent = MaterialTheme.colorScheme.secondary
  val primaryAccent = MaterialTheme.colorScheme.primary
  val paletteAccents = LocalTahaPaletteColors.current

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(356.dp)
      .clip(RoundedCornerShape(24.dp))
      .background(
        Brush.verticalGradient(colors = paletteAccents.cardGradient)
      )
      .testTag("ar_qibla_overlay_container"),
  ) {
    if (previewView != null && cameraPreviewReady) {
      AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Subtle dark scrim so reticle and badges remain legible over bright outdoor scenes
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = if (cameraPreviewReady) 0.24f else 0.12f)),
    )

    // AR Horizon line + Center Target Reticle
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      drawLine(
        color = Color.White.copy(alpha = 0.28f),
        start = Offset(24f, cy),
        end = Offset(size.width - 24f, cy),
        strokeWidth = 2f,
      )
      drawCircle(
        color = if (isAligned) goldAccent else Color.White.copy(alpha = 0.72f),
        radius = 44.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = if (isAligned) 5f else 2.5f),
      )
      drawCircle(
        color = if (isAligned) goldAccent.copy(alpha = 0.28f) else Color.Transparent,
        radius = 44.dp.toPx(),
        center = Offset(cx, cy),
      )
    }

    // Top telemetry strip: Qibla Bearing & Current Azimuth
    Surface(
      shape = RoundedCornerShape(50),
      color = Color.Black.copy(alpha = 0.62f),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 14.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Explore,
          contentDescription = null,
          tint = goldAccent,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "Qibla ${qiblaBearingDegrees.roundToInt()}° • Heading ${((azimuthDegrees % 360f + 360f) % 360f).roundToInt()}°",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
        )
      }
    }

    // Moving Kaaba Beacon Indicator synchronized horizontally with deltaDegrees
    val maxTravelPx = with(density) { (maxWidth / 2f - 48.dp).toPx().coerceAtLeast(1f) }
    val xOffsetPx = (animatedNormalized * maxTravelPx).roundToInt()

    Surface(
      shape = RoundedCornerShape(18.dp),
      color = if (isAligned) goldAccent else primaryAccent.copy(alpha = 0.94f),
      border = BorderStroke(2.dp, if (isAligned) Color.White else goldAccent),
      shadowElevation = 8.dp,
      modifier = Modifier
        .align(Alignment.Center)
        .offset { IntOffset(x = xOffsetPx, y = 0) }
        .semantics {
          contentDescription = "${copy.arKaabaAligned}: ${qiblaBearingDegrees.roundToInt()}°"
        }
        .testTag("ar_qibla_kaaba_indicator"),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF141414)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Mosque,
            contentDescription = null,
            tint = goldAccent,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(Modifier.height(3.dp))
        Text(
          text = if (isAligned) "QIBLA" else "${abs(deltaDegrees).roundToInt()}°",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
      }
    }

    // Bottom status / guidance stack
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (isAligned) {
        Surface(
          shape = RoundedCornerShape(50),
          color = goldAccent,
          modifier = Modifier.testTag("ar_qibla_aligned_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = Color(0xFF1A1405),
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = copy.arKaabaAligned,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = Color(0xFF1A1405),
            )
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Black.copy(alpha = 0.68f),
          modifier = Modifier.testTag("ar_qibla_turn_hint"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (deltaDegrees < 0f) {
                Icons.AutoMirrored.Filled.ArrowBack
              } else {
                Icons.AutoMirrored.Filled.ArrowForward
              },
              contentDescription = null,
              tint = goldAccent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "${if (deltaDegrees < 0f) copy.arTurnLeft else copy.arTurnRight} (${abs(deltaDegrees).roundToInt()}°)",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
            )
          }
        }
      }

      Text(
        text = if (cameraFallbackNoteVisible && !cameraPreviewReady) {
          copy.arCameraPreviewFallbackNote
        } else {
          copy.arPointCameraHint
        },
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.85f),
        textAlign = TextAlign.Center,
      )
    }
  }
}

/**
 * Reusable CameraX preview composable bound to the current Compose [LocalLifecycleOwner].
 */
@Composable
fun CameraPreview(
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val previewView = remember(context) {
    runCatching {
      PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
      }
    }.getOrNull()
  }

  DisposableEffect(lifecycleOwner, previewView) {
    var boundProvider: ProcessCameraProvider? = null
    var isDisposed = false
    if (previewView != null) {
      val future = runCatching { ProcessCameraProvider.getInstance(context) }.getOrNull()
      future?.addListener(
        {
          if (isDisposed) return@addListener
          runCatching {
            val provider = future.get()
            if (isDisposed) return@addListener
            boundProvider = provider
            val preview = Preview.Builder().build().apply {
              surfaceProvider = previewView.surfaceProvider
            }
            provider.unbindAll()
            provider.bindToLifecycle(
              lifecycleOwner,
              CameraSelector.DEFAULT_BACK_CAMERA,
              preview,
            )
          }
        },
        ContextCompat.getMainExecutor(context),
      )
    }
    onDispose {
      isDisposed = true
      runCatching { boundProvider?.unbindAll() }
    }
  }

  if (previewView != null) {
    AndroidView(
      factory = { previewView },
      modifier = modifier,
    )
  }
}

/**
 * Compact AR Qibla camera view overlaying a golden directional arrow rotated by [qiblaDirection]
 * over a live CameraX preview.
 */
@Composable
fun QiblaARCamera(
  qiblaDirection: Float,
  modifier: Modifier = Modifier,
) {
  val animatedDirection by animateFloatAsState(
    targetValue = qiblaDirection,
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
    label = "qiblaArArrowRotation",
  )
  val kaabaGold = Color(0xFFFFD700)

  Box(
    modifier = modifier
      .fillMaxSize()
      .testTag("qibla_ar_camera_box"),
  ) {
    CameraPreview(modifier = Modifier.fillMaxSize())
    Icon(
      imageVector = Icons.Default.Navigation,
      contentDescription = "Kaaba Direction",
      modifier = Modifier
        .align(Alignment.Center)
        .rotate(animatedDirection)
        .size(100.dp)
        .testTag("qibla_ar_direction_arrow"),
      tint = kaabaGold,
    )
  }
}

