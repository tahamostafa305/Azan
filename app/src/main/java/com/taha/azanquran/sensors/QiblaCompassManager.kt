package com.taha.azanquran.sensors

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs

data class CompassReading(
  val azimuthDegrees: Float = 0f,
  val magneticAzimuthDegrees: Float = 0f,
  val declinationDegrees: Float = 0f,
  val hasSensor: Boolean = true,
  val needsCalibration: Boolean = false,
)

class QiblaCompassManager(context: Context) {
  private val appContext = context.applicationContext
  private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
  private val displayManager = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

  private fun currentDisplayRotation(): Int =
    runCatching { displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation }
      .getOrNull() ?: Surface.ROTATION_0

  fun observeCompass(
    latitude: Double = 0.0,
    longitude: Double = 0.0,
  ): Flow<CompassReading> = callbackFlow {
    val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val useAccelMag = accelSensor != null && magSensor != null
    if (!useAccelMag && rotationSensor == null) {
      trySend(CompassReading(azimuthDegrees = 0f, hasSensor = false, needsCalibration = false))
      awaitClose { }
      return@callbackFlow
    }

    val declination = computeDeclinationDegrees(latitude, longitude)
    val gravity = FloatArray(3)
    val geomagnetic = FloatArray(3)
    var hasGravity = false
    var hasMag = false
    var smoothAzimuth = 0f
    var hasInitial = false
    var needsCal = false

    fun smoothAngle(prev: Float, target: Float): Float {
      if (!hasInitial) {
        hasInitial = true
        return target
      }
      val diff = ((target - prev + 540f) % 360f) - 180f
      return (prev + diff * AZIMUTH_SMOOTH_ALPHA + 360f) % 360f
    }

    var lastEmittedAzimuth = Float.NaN
    var lastEmittedTimeMs = 0L

    fun shouldEmit(newAzimuth: Float): Boolean {
      val nowMs = android.os.SystemClock.elapsedRealtime()
      if (lastEmittedAzimuth.isNaN()) {
        lastEmittedAzimuth = newAzimuth
        lastEmittedTimeMs = nowMs
        return true
      }
      val deltaTime = nowMs - lastEmittedTimeMs
      val deltaAngle = kotlin.math.abs((((newAzimuth - lastEmittedAzimuth) + 540f) % 360f) - 180f)
      if (deltaTime >= MIN_EMIT_INTERVAL_MS && deltaAngle >= MIN_ANGLE_CHANGE_DEG) {
        lastEmittedAzimuth = newAzimuth
        lastEmittedTimeMs = nowMs
        return true
      }
      return false
    }

    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
          Sensor.TYPE_ACCELEROMETER -> {
            if (!hasGravity) {
              System.arraycopy(event.values, 0, gravity, 0, 3)
              hasGravity = true
            } else {
              lowPass(event.values, gravity, VECTOR_FILTER_ALPHA)
            }
          }
          Sensor.TYPE_MAGNETIC_FIELD -> {
            if (!hasMag) {
              System.arraycopy(event.values, 0, geomagnetic, 0, 3)
              hasMag = true
            } else {
              lowPass(event.values, geomagnetic, VECTOR_FILTER_ALPHA)
            }
          }
          Sensor.TYPE_ROTATION_VECTOR -> {
            if (!useAccelMag) {
              val rotMatrix = FloatArray(9)
              val orientation = FloatArray(3)
              SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
              val remappedMatrix = remapRotationMatrixForDisplayRotation(
                rotationMatrix = rotMatrix,
                displayRotation = currentDisplayRotation(),
              )
              SensorManager.getOrientation(remappedMatrix, orientation)
              val magDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
              val trueDeg = applyDeclination(magDeg, declination)
              smoothAzimuth = smoothAngle(smoothAzimuth, trueDeg)
              if (shouldEmit(smoothAzimuth)) {
                trySend(
                  CompassReading(
                    azimuthDegrees = smoothAzimuth,
                    magneticAzimuthDegrees = magDeg,
                    declinationDegrees = declination,
                    hasSensor = true,
                    needsCalibration = needsCal,
                  ),
                )
              }
            }
            return
          }
        }

        if (useAccelMag && hasGravity && hasMag) {
          val magDeg = computeMagneticAzimuth(
            gravity = gravity,
            geomagnetic = geomagnetic,
            displayRotation = currentDisplayRotation(),
          ) ?: return
          val trueDeg = applyDeclination(magDeg, declination)
          smoothAzimuth = smoothAngle(smoothAzimuth, trueDeg)
          if (shouldEmit(smoothAzimuth)) {
            trySend(
              CompassReading(
                azimuthDegrees = smoothAzimuth,
                magneticAzimuthDegrees = magDeg,
                declinationDegrees = declination,
                hasSensor = true,
                needsCalibration = needsCal,
              ),
            )
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
          needsCal = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
        }
      }
    }

    if (useAccelMag) {
      sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
      sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
    } else if (rotationSensor != null) {
      sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
    }

    awaitClose { sensorManager.unregisterListener(listener) }
  }

  companion object {
    private const val VECTOR_FILTER_ALPHA = 0.16f
    private const val AZIMUTH_SMOOTH_ALPHA = 0.22f
    private const val MIN_EMIT_INTERVAL_MS = 66L
    private const val MIN_ANGLE_CHANGE_DEG = 1.0f

    fun lowPass(input: FloatArray, output: FloatArray, alpha: Float) {
      for (i in 0 until minOf(input.size, output.size)) {
        output[i] = output[i] + alpha * (input[i] - output[i])
      }
    }

    fun remapRotationMatrixForDisplayRotation(
      rotationMatrix: FloatArray,
      displayRotation: Int,
    ): FloatArray {
      val (axisX, axisY) = when (displayRotation) {
        Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
        Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
        Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
        else -> return rotationMatrix
      }
      val remapped = FloatArray(9)
      return if (SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remapped)) {
        remapped
      } else {
        rotationMatrix
      }
    }

    fun computeMagneticAzimuth(
      gravity: FloatArray,
      geomagnetic: FloatArray,
      displayRotation: Int = Surface.ROTATION_0,
    ): Float? {
      val r = FloatArray(9)
      val i = FloatArray(9)
      if (!SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
        return null
      }
      val remapped = remapRotationMatrixForDisplayRotation(r, displayRotation)
      val orientation = FloatArray(3)
      SensorManager.getOrientation(remapped, orientation)
      return ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
    }

    fun computeDeclinationDegrees(latitude: Double, longitude: Double): Float {
      if (abs(latitude) < 1e-6 && abs(longitude) < 1e-6) return 0f
      return runCatching {
        GeomagneticField(
          latitude.toFloat(),
          longitude.toFloat(),
          0f,
          System.currentTimeMillis(),
        ).declination
      }.getOrDefault(0f)
    }

    fun applyDeclination(magneticAzimuth: Float, declinationDegrees: Float): Float =
      ((magneticAzimuth + declinationDegrees) % 360f + 360f) % 360f
  }
}
