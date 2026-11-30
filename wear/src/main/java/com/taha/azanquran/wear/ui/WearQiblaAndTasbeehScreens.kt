package com.taha.azanquran.wear.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.CompactButton
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import com.taha.azanquran.wear.R
import com.taha.azanquran.wear.theme.TahaWearColors
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun WearQiblaPage(
  qiblaBearingDegrees: Double,
  isActive: Boolean = true,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var azimuthDeg by remember { mutableFloatStateOf(0f) }
  var hasCompassSensor by remember { mutableStateOf(false) }
  var wasAligned by remember { mutableStateOf(false) }

  DisposableEffect(context, lifecycleOwner, isActive) {
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    if (sensorManager == null || (rotationSensor == null && (accelSensor == null || magSensor == null))) {
      hasCompassSensor = false
      return@DisposableEffect onDispose {}
    }

    hasCompassSensor = true
    if (!isActive) {
      return@DisposableEffect onDispose {}
    }

    val rotMatrix = FloatArray(9)
    val orientation = FloatArray(3)
    var lastGravity: FloatArray? = null
    var lastGeomagnetic: FloatArray? = null

    fun applySmoothedAzimuth(rawDeg: Float) {
      val normalized = ((rawDeg % 360f) + 360f) % 360f
      var delta = normalized - azimuthDeg
      if (delta > 180f) delta -= 360f
      if (delta < -180f) delta += 360f
      azimuthDeg = ((azimuthDeg + delta * 0.22f) % 360f + 360f) % 360f
    }

    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
          Sensor.TYPE_ROTATION_VECTOR -> {
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
            SensorManager.getOrientation(rotMatrix, orientation)
            applySmoothedAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
          }
          Sensor.TYPE_ACCELEROMETER -> {
            lastGravity = event.values.clone()
          }
          Sensor.TYPE_MAGNETIC_FIELD -> {
            lastGeomagnetic = event.values.clone()
          }
        }
        val g = lastGravity
        val m = lastGeomagnetic
        if (rotationSensor == null && g != null && m != null) {
          if (SensorManager.getRotationMatrix(rotMatrix, null, g, m)) {
            SensorManager.getOrientation(rotMatrix, orientation)
            applySmoothedAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    var registered = false
    fun registerSensors() {
      if (registered) return
      if (rotationSensor != null) {
        sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
      } else {
        accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        magSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
      }
      registered = true
    }

    fun unregisterSensors() {
      if (!registered) return
      sensorManager.unregisterListener(listener)
      registered = false
    }

    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
      registerSensors()
    }

    val lifecycleObserver = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> registerSensors()
        Lifecycle.Event.ON_PAUSE -> unregisterSensors()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
      unregisterSensors()
    }
  }

  val relativeQibla = if (hasCompassSensor) {
    (((qiblaBearingDegrees.toFloat() - azimuthDeg) % 360f) + 360f) % 360f
  } else {
    qiblaBearingDegrees.toFloat()
  }
  val signedDiff = if (relativeQibla > 180f) relativeQibla - 360f else relativeQibla
  val isAligned = hasCompassSensor && abs(signedDiff) <= 8f

  LaunchedEffect(isAligned) {
    if (isAligned && !wasAligned) {
      triggerWearHaptic(context, durationMs = 28L, amplitude = 160)
    }
    wasAligned = isAligned
  }

  val accentColor = if (isAligned) TahaWearColors.EmeraldAligned else TahaWearColors.AmberPrimary

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(TahaWearColors.OledBlack)
      .testTag("wear_qibla_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
      val radius = size.minDimension / 2f
      val center = Offset(size.width / 2f, size.height / 2f)

      // Outer compass ring
      drawCircle(
        color = accentColor.copy(alpha = if (isAligned) 0.55f else 0.25f),
        radius = radius,
        center = center,
        style = Stroke(width = 3.dp.toPx()),
      )

      // Tick marks every 30 degrees
      for (deg in 0 until 360 step 30) {
        rotate(degrees = deg.toFloat(), pivot = center) {
          val tickLen = if (deg % 90 == 0) 9.dp.toPx() else 5.dp.toPx()
          drawLine(
            color = if (deg == 0) TahaWearColors.SoftGold else Color(0x44FFFFFF),
            start = Offset(center.x, center.y - radius + 2.dp.toPx()),
            end = Offset(center.x, center.y - radius + 2.dp.toPx() + tickLen),
            strokeWidth = if (deg % 90 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }

      // Rotating Qibla directional arrow
      rotate(degrees = relativeQibla, pivot = center) {
        val tipY = center.y - radius + 14.dp.toPx()
        val arrowPath = Path().apply {
          moveTo(center.x, tipY)
          lineTo(center.x - 9.dp.toPx(), tipY + 18.dp.toPx())
          lineTo(center.x, tipY + 13.dp.toPx())
          lineTo(center.x + 9.dp.toPx(), tipY + 18.dp.toPx())
          close()
        }
        drawPath(path = arrowPath, color = accentColor)
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 24.dp),
    ) {
      Text(
        text = stringResource(R.string.wear_qibla_title),
        color = TahaWearColors.MutedSand,
        fontSize = 11.sp,
      )
      Text(
        text = "${qiblaBearingDegrees.roundToInt()}°",
        color = accentColor,
        fontSize = 26.sp,
        fontWeight = FontWeight.ExtraBold,
      )
      Text(
        text = when {
          isAligned -> stringResource(R.string.wear_qibla_aligned)
          !hasCompassSensor -> stringResource(R.string.wear_qibla_no_sensor)
          else -> "${abs(signedDiff.roundToInt())}° ${if (signedDiff > 0f) "→" else "←"}"
        },
        color = if (isAligned) TahaWearColors.EmeraldAligned else TahaWearColors.WarmCream,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun WearTasbeehPage(
  uiState: WearUiState,
  onTapCount: () -> Boolean,
  onCyclePhrase: () -> Unit,
  onReset: () -> Unit,
) {
  val context = LocalContext.current
  val phrase = uiState.currentPhrase
  val progress = (uiState.tasbeehCount.toFloat() / phrase.target.toFloat()).coerceIn(0f, 1f)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(TahaWearColors.OledBlack),
    contentAlignment = Alignment.Center,
  ) {
    // Circular 33-bead progress arc around the round screen
    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
      val strokePx = 5.dp.toPx()
      val arcSize = Size(size.width - strokePx, size.height - strokePx)
      val topLeft = Offset(strokePx / 2f, strokePx / 2f)
      drawArc(
        color = Color(0x26F59E0B),
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      if (progress > 0f) {
        drawArc(
          color = TahaWearColors.AmberPrimary,
          startAngle = -90f,
          sweepAngle = 360f * progress,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }

    // Main circular tap zone
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(18.dp)
        .clip(CircleShape)
        .clickable {
          val completedCycle = onTapCount()
          if (completedCycle) {
            triggerWearHaptic(context, durationMs = 65L, amplitude = 240)
          } else {
            triggerWearHaptic(context, durationMs = 16L, amplitude = 110)
          }
        }
        .testTag("wear_tasbeeh_tap_area"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      CompactChip(
        onClick = onCyclePhrase,
        modifier = Modifier.testTag("wear_tasbeeh_phrase_chip"),
        colors = ChipDefaults.chipColors(
          backgroundColor = TahaWearColors.ObsidianElevated,
          contentColor = TahaWearColors.SoftGold,
        ),
        label = {
          Text(
            text = phrase.arabic,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "${uiState.tasbeehCount}",
        color = TahaWearColors.WarmCream,
        fontSize = 36.sp,
        fontWeight = FontWeight.ExtraBold,
      )
      Text(
        text = "${uiState.tasbeehCount} / ${phrase.target}  •  Σ ${uiState.tasbeehTotal}",
        color = TahaWearColors.MutedSand,
        fontSize = 10.sp,
      )
      Spacer(Modifier.height(4.dp))
      CompactButton(
        onClick = onReset,
        modifier = Modifier.testTag("wear_tasbeeh_reset_button"),
      ) {
        Icon(
          imageVector = Icons.Default.RestartAlt,
          contentDescription = stringResource(R.string.wear_tasbeeh_reset),
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

private fun triggerWearHaptic(context: Context, durationMs: Long, amplitude: Int) {
  runCatching {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      mgr?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    } ?: return
    if (!vibrator.hasVibrator()) return
    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
  }
}
