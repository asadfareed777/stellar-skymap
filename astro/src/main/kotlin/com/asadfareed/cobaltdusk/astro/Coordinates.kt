package com.asadfareed.cobaltdusk.astro

import java.time.Instant
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

internal const val DEG = PI / 180.0
internal const val RAD = 180.0 / PI

internal fun Double.toRad() = this * DEG
internal fun Double.toDeg() = this * RAD

/** Normalises an angle to [0, 360). */
fun normalizeDegrees(angle: Double): Double {
    val a = angle - 360.0 * floor(angle / 360.0)
    return if (a >= 360.0) a - 360.0 else a
}

/** Observer on Earth. Longitude is positive east. */
data class GeoLocation(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "Latitude out of range" }
        require(longitude in -180.0..180.0) { "Longitude out of range" }
    }
}

/** Right ascension (degrees, 0..360) and declination (degrees), J2000 frame. */
data class Equatorial(val ra: Double, val dec: Double) {
    val raHours: Double get() = ra / 15.0
}

/** Azimuth measured from north through east (0..360); altitude above the horizon. */
data class Horizontal(val azimuth: Double, val altitude: Double) {
    val isAboveHorizon: Boolean get() = altitude > 0.0
}

/** Ecliptic longitude/latitude in degrees plus distance (AU, or km for the Moon). */
data class Ecliptic(val longitude: Double, val latitude: Double, val distance: Double = 1.0)

object AstroTime {
    /** Julian Day from a UTC instant (Unix epoch = JD 2440587.5). */
    fun julianDay(instant: Instant): Double = instant.toEpochMilli() / 86_400_000.0 + 2_440_587.5

    /** Julian centuries since J2000.0. */
    fun centuries(jd: Double): Double = (jd - 2_451_545.0) / 36_525.0

    /** Greenwich mean sidereal time in degrees (Meeus eq. 12.4). */
    fun gmst(jd: Double): Double {
        val t = centuries(jd)
        return normalizeDegrees(
            280.46061837 + 360.98564736629 * (jd - 2_451_545.0) + 0.000387933 * t * t - t * t * t / 38_710_000.0,
        )
    }

    /** Local sidereal time in degrees. */
    fun lst(jd: Double, longitude: Double): Double = normalizeDegrees(gmst(jd) + longitude)
}

object Transforms {
    /** Mean obliquity of the ecliptic (degrees). */
    fun obliquity(t: Double): Double = 23.439291 - 0.0130042 * t

    fun eclipticToEquatorial(ecl: Ecliptic, t: Double): Equatorial {
        val e = obliquity(t).toRad()
        val l = ecl.longitude.toRad()
        val b = ecl.latitude.toRad()
        val ra = atan2(sin(l) * cos(e) - kotlin.math.tan(b) * sin(e), cos(l))
        val dec = asin(sin(b) * cos(e) + cos(b) * sin(e) * sin(l))
        return Equatorial(normalizeDegrees(ra.toDeg()), dec.toDeg())
    }

    fun equatorialToHorizontal(eq: Equatorial, location: GeoLocation, jd: Double): Horizontal {
        val h = (AstroTime.lst(jd, location.longitude) - eq.ra).toRad()
        val phi = location.latitude.toRad()
        val dec = eq.dec.toRad()
        val alt = asin(sin(phi) * sin(dec) + cos(phi) * cos(dec) * cos(h))
        val az = atan2(-cos(dec) * sin(h), sin(dec) * cos(phi) - cos(dec) * sin(phi) * cos(h))
        return Horizontal(normalizeDegrees(az.toDeg()), alt.toDeg())
    }

    /** Great-circle separation between two horizontal positions, in degrees. */
    fun separation(a: Horizontal, b: Horizontal): Double {
        val a1 = a.altitude.toRad()
        val a2 = b.altitude.toRad()
        val dAz = (a.azimuth - b.azimuth).toRad()
        val x = cos(a1) * sin(dAz)
        val y = cos(a2) * sin(a1) - sin(a2) * cos(a1) * cos(dAz)
        val z = sin(a2) * sin(a1) + cos(a2) * cos(a1) * cos(dAz)
        return atan2(sqrt(x * x + y * y), z).toDeg()
    }
}
