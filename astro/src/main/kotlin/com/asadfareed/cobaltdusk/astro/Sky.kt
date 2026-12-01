package com.asadfareed.cobaltdusk.astro

import java.time.Duration
import java.time.Instant
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

enum class ObjectKind { STAR, PLANET, SUN, MOON }

/** Anything drawable on the sky. */
data class SkyObject(
    val id: String,
    val name: String,
    val kind: ObjectKind,
    val equatorial: Equatorial,
    val horizontal: Horizontal,
    val magnitude: Double,
    val color: Long,
    val constellation: String? = null,
    /** Distance in AU (planets, Sun) or km (Moon); null for stars. */
    val distance: Double? = null,
)

data class SkySnapshot(
    val instant: Instant,
    val location: GeoLocation,
    val objects: List<SkyObject>,
    val moonPhase: MoonPhase,
) {
    private val byId = objects.associateBy { it.id }
    fun find(id: String): SkyObject? = byId[id]
}

/** Computes every catalogue object's position for an observer and moment. */
object Sky {

    fun snapshot(instant: Instant, location: GeoLocation): SkySnapshot {
        val jd = AstroTime.julianDay(instant)
        fun hor(eq: Equatorial) = Transforms.equatorialToHorizontal(eq, location, jd)

        val stars = StarCatalog.stars.map { star ->
            val eq = star.equatorial
            SkyObject(star.id, star.name, ObjectKind.STAR, eq, hor(eq), star.magnitude, starColor(star), star.constellation)
        }
        val planets = Planet.entries.map { planet ->
            val ecl = SolarSystem.planetEcliptic(planet, jd)
            val eq = Transforms.eclipticToEquatorial(ecl, AstroTime.centuries(jd))
            SkyObject(planet.name.lowercase(), planet.displayName, ObjectKind.PLANET, eq, hor(eq), planet.magnitude,
                planet.color, distance = ecl.distance)
        }
        val sunEcl = SolarSystem.sunEcliptic(jd)
        val sunEq = SolarSystem.sunPosition(jd)
        val sun = SkyObject("sun", "Sun", ObjectKind.SUN, sunEq, hor(sunEq), -26.7, 0xFFFFD34D, distance = sunEcl.distance)
        val moonEcl = SolarSystem.moonEcliptic(jd)
        val moonEq = SolarSystem.moonPosition(jd)
        val moon = SkyObject("moon", "Moon", ObjectKind.MOON, moonEq, hor(moonEq), -12.0, 0xFFE8ECF2, distance = moonEcl.distance)

        return SkySnapshot(instant, location, stars + planets + sun + moon, SolarSystem.moonPhase(jd))
    }

    private fun starColor(star: Star): Long = when (star.id) {
        "betelgeuse", "antares", "aldebaran", "arcturus", "pollux", "mirach", "kochab", "dubhe" -> 0xFFFFC38A
        "rigel", "spica", "vega", "sirius", "regulus", "achernar", "bellatrix", "alnilam" -> 0xFFBFD8FF
        else -> 0xFFF4F6FF
    }

    /**
     * Next rise and set within 24 h, found by sampling altitude every 10 minutes and
     * refining the crossing by bisection. [horizon] is −0.833° for the Sun (refraction + radius).
     */
    fun riseSet(
        from: Instant,
        location: GeoLocation,
        horizon: Double = -0.5667,
        position: (jd: Double) -> Equatorial,
    ): RiseSet {
        fun altitude(t: Instant): Double {
            val jd = AstroTime.julianDay(t)
            return Transforms.equatorialToHorizontal(position(jd), location, jd).altitude - horizon
        }
        val step = Duration.ofMinutes(10)
        var rise: Instant? = null
        var set: Instant? = null
        var t0 = from
        var a0 = altitude(t0)
        val aboveAtStart = a0 > 0
        repeat(24 * 6) {
            val t1 = t0.plus(step)
            val a1 = altitude(t1)
            if (a0 <= 0 && a1 > 0 && rise == null) rise = refine(t0, t1, ::altitude)
            if (a0 > 0 && a1 <= 0 && set == null) set = refine(t0, t1, ::altitude)
            t0 = t1
            a0 = a1
        }
        return RiseSet(rise, set, aboveAtStart)
    }

    private fun refine(a: Instant, b: Instant, f: (Instant) -> Double): Instant {
        var lo = a
        var hi = b
        val rising = f(a) <= 0
        repeat(20) {
            val mid = lo.plusMillis(Duration.between(lo, hi).toMillis() / 2)
            if ((f(mid) > 0) == rising) hi = mid else lo = mid
        }
        return lo
    }
}

data class RiseSet(val rise: Instant?, val set: Instant?, val upAtStart: Boolean)

/** A 2D screen point. */
data class ScreenPoint(val x: Float, val y: Float)

/**
 * Stereographic projection of the horizontal sky onto the screen, centred on the
 * direction the phone camera is pointing ([centerAz], [centerAlt]) and rotated by [roll].
 * Stereographic keeps constellation shapes undistorted even near the edges.
 */
class SkyProjector(
    private val centerAz: Double,
    private val centerAlt: Double,
    private val roll: Double,
    fieldOfView: Double,
    private val width: Float,
    private val height: Float,
) {
    private val scale = (minOf(width, height) / 2.0) / (2 * tan((fieldOfView / 2).toRad() / 2))
    private val sinAlt0 = sin(centerAlt.toRad())
    private val cosAlt0 = cos(centerAlt.toRad())
    private val cosRoll = cos(roll.toRad())
    private val sinRoll = sin(roll.toRad())

    /** Returns null for points more than ~110° from the view centre. */
    fun project(h: Horizontal): ScreenPoint? {
        val alt = h.altitude.toRad()
        val dAz = (h.azimuth - centerAz).toRad()
        val cosC = sinAlt0 * sin(alt) + cosAlt0 * cos(alt) * cos(dAz)
        if (cosC < -0.35) return null
        val k = 2 / (1 + cosC)
        val x = k * cos(alt) * sin(dAz)
        val y = k * (cosAlt0 * sin(alt) - sinAlt0 * cos(alt) * cos(dAz))
        val rx = x * cosRoll - y * sinRoll
        val ry = x * sinRoll + y * cosRoll
        return ScreenPoint((width / 2 + rx * scale).toFloat(), (height / 2 - ry * scale).toFloat())
    }

    fun isOnScreen(p: ScreenPoint, margin: Float = 40f): Boolean =
        p.x in -margin..(width + margin) && p.y in -margin..(height + margin)
}
