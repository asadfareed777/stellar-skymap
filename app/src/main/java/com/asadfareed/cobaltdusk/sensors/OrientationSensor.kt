package com.asadfareed.cobaltdusk.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

/** Where the back camera is pointing in the sky, plus how the phone is rotated around that axis. */
data class Pointing(val azimuth: Double, val altitude: Double, val roll: Double)

/**
 * Converts the fused rotation-vector sensor into a sky pointing direction.
 *
 * The rotation matrix R maps device axes to world axes (East, North, Up). The back camera
 * looks along device −Z, so the view vector is −(third column of R); the phone's "up"
 * is the second column. Vectors are low-pass filtered before converting to angles so
 * the sky glides instead of jittering, with no wrap-around artefacts at north.
 */
@Singleton
class OrientationSensor @Inject constructor(@ApplicationContext context: Context) {

    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val isAvailable: Boolean get() = sensor != null

    fun pointing(smoothing: Float = 0.15f): Flow<Pointing> = callbackFlow {
        val rotation = FloatArray(9)
        var view: FloatArray? = null
        var up: FloatArray? = null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotation, event.values)
                val v = floatArrayOf(-rotation[2], -rotation[5], -rotation[8])
                val u = floatArrayOf(rotation[1], rotation[4], rotation[7])
                view = view?.let { lerp(it, v, smoothing) } ?: v
                up = up?.let { lerp(it, u, smoothing) } ?: u
                trySend(toPointing(view!!, up!!))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        awaitClose { manager.unregisterListener(listener) }
    }

    companion object {
        private fun lerp(a: FloatArray, b: FloatArray, t: Float) =
            FloatArray(3) { i -> a[i] + (b[i] - a[i]) * t }

        /** Pure maths, exposed for unit tests. Vectors are in (East, North, Up). */
        fun toPointing(view: FloatArray, up: FloatArray): Pointing {
            val v = normalize(view.map(Float::toDouble).toDoubleArray())
            val azimuth = Math.toDegrees(atan2(v[0], v[1])).let { if (it < 0) it + 360 else it }
            val altitude = Math.toDegrees(asin(v[2].coerceIn(-1.0, 1.0)))

            // Sky "up" at the view centre (towards the zenith) and sky "right" (increasing azimuth).
            val zenith = doubleArrayOf(0.0, 0.0, 1.0)
            val skyUp = normalize(sub(zenith, scale(v, dot(zenith, v))))
            val skyRight = cross(v, skyUp)
            val u = up.map(Float::toDouble).toDoubleArray()
            val roll = Math.toDegrees(atan2(dot(u, skyRight), dot(u, skyUp)))
            return Pointing(azimuth, altitude, roll)
        }

        private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
        private fun sub(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[0] - b[0], a[1] - b[1], a[2] - b[2])
        private fun scale(a: DoubleArray, s: Double) = doubleArrayOf(a[0] * s, a[1] * s, a[2] * s)
        private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(
            a[1] * b[2] - a[2] * b[1],
            a[2] * b[0] - a[0] * b[2],
            a[0] * b[1] - a[1] * b[0],
        )
        private fun normalize(a: DoubleArray): DoubleArray {
            val n = sqrt(dot(a, a)).takeIf { it > 1e-9 } ?: return doubleArrayOf(0.0, 1.0, 0.0)
            return scale(a, 1 / n)
        }
    }
}
