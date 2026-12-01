package com.asadfareed.cobaltdusk.sensors

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

/** Vectors are (East, North, Up). */
class PointingMathTest {

    private val h = (sqrt(2.0) / 2).toFloat()

    private fun near(a: Double, b: Double) = abs(a - b) < 0.01

    @Test
    fun `upright phone facing the northern horizon`() {
        val p = OrientationSensor.toPointing(floatArrayOf(0f, 1f, 0f), floatArrayOf(0f, 0f, 1f))
        assertThat(near(p.azimuth, 0.0)).isTrue()
        assertThat(near(p.altitude, 0.0)).isTrue()
        assertThat(near(p.roll, 0.0)).isTrue()
    }

    @Test
    fun `facing east and tilted up 45 degrees`() {
        val p = OrientationSensor.toPointing(floatArrayOf(h, 0f, h), floatArrayOf(-h, 0f, h))
        assertThat(near(p.azimuth, 90.0)).isTrue()
        assertThat(near(p.altitude, 45.0)).isTrue()
        assertThat(near(p.roll, 0.0)).isTrue()
    }

    @Test
    fun `phone turned clockwise rolls the sky by plus 90`() {
        val p = OrientationSensor.toPointing(floatArrayOf(0f, 1f, 0f), floatArrayOf(1f, 0f, 0f))
        assertThat(near(p.roll, 90.0)).isTrue()
    }

    @Test
    fun `west is 270 degrees`() {
        val p = OrientationSensor.toPointing(floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 0f, 1f))
        assertThat(near(p.azimuth, 270.0)).isTrue()
    }
}
