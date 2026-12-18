package com.gaja.app.map

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gaja.app.domain.LatLng
import kotlin.math.abs

/** Compass angles in degrees, clockwise from north. */
object Heading {
    fun normalize(angle: Float): Float = ((angle % 360f) + 360f) % 360f

    /** The signed shortest turn from [from] to [to], in (-180, 180]. */
    fun delta(from: Float, to: Float): Float {
        var d = (to - from) % 360f
        if (d > 180f) d -= 360f
        if (d <= -180f) d += 360f
        return d
    }

    /** Moves [previous] a fraction [alpha] of the way to [next], taking the short way round north. */
    fun smooth(previous: Float, next: Float, alpha: Float): Float =
        normalize(previous + delta(previous, next) * alpha)

    /** Where the direction beam points on screen: the compass heading minus the map's own rotation. */
    fun onScreen(heading: Float, mapBearing: Float): Float = normalize(heading - mapBearing)
}

/**
 * Which way the phone faces, in degrees clockwise from true north, or null while the device has no
 * compass or hasn't reported yet. Listens only while the screen is resumed.
 *
 * Held flat, the heading is where the top edge points; held upright, where the back camera looks,
 * as in other map apps. [at] gives the magnetic declination so the result is true north (about 8°
 * off magnetic in Seoul).
 */
@Composable
fun rememberCompassHeading(at: LatLng?): Float? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var heading by remember { mutableStateOf<Float?>(null) }
    val declination by rememberUpdatedState(
        remember(at?.lat?.toFloat(), at?.lng?.toFloat()) {
            at?.let { GeomagneticField(it.lat.toFloat(), it.lng.toFloat(), 0f, System.currentTimeMillis()).declination } ?: 0f
        },
    )

    DisposableEffect(lifecycle, context) {
        val sensors = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationVector = sensors?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensors == null || rotationVector == null) return@DisposableEffect onDispose {}

        val matrix = FloatArray(9); val upright = FloatArray(9); val angles = FloatArray(3)
        var smoothed: Float? = null
        var shown = Float.NaN
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                // matrix[8] is how much the screen faces the sky: near ±1 flat, near 0 upright.
                val source = if (abs(matrix[8]) > 0.6f) matrix else {
                    SensorManager.remapCoordinateSystem(matrix, SensorManager.AXIS_X, SensorManager.AXIS_Z, upright)
                    upright
                }
                SensorManager.getOrientation(source, angles)
                val raw = Heading.normalize(Math.toDegrees(angles[0].toDouble()).toFloat() + declination)
                val value = smoothed?.let { Heading.smooth(it, raw, 0.25f) } ?: raw
                smoothed = value
                // Publish only visible changes, so the map isn't recomposed on every sensor tick.
                if (shown.isNaN() || abs(Heading.delta(shown, value)) >= 1.5f) { shown = value; heading = value }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sensors.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
                Lifecycle.Event.ON_PAUSE -> sensors.unregisterListener(listener)
                else -> {}
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); sensors.unregisterListener(listener) }
    }
    return heading
}
