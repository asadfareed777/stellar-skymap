package com.asadfareed.cobaltdusk.astro

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class Planet(
    val displayName: String,
    /** Typical visual magnitude, used for symbol size. */
    val magnitude: Double,
    val color: Long,
) {
    MERCURY("Mercury", 0.0, 0xFFB8B2A7),
    VENUS("Venus", -4.2, 0xFFFFF1C1),
    MARS("Mars", 0.7, 0xFFFF7A45),
    JUPITER("Jupiter", -2.3, 0xFFF2D3A2),
    SATURN("Saturn", 0.6, 0xFFE8D38B),
    URANUS("Uranus", 5.7, 0xFF9FE6EA),
    NEPTUNE("Neptune", 7.8, 0xFF6C8CFF),
}

/**
 * Keplerian elements from JPL's "Approximate Positions of the Planets"
 * (E.M. Standish, valid 1800–2050), public domain:
 * a (AU), e, I, L, ϖ (long. of perihelion), Ω, each with a rate per Julian century.
 */
internal data class Elements(
    val a: Double, val aDot: Double,
    val e: Double, val eDot: Double,
    val i: Double, val iDot: Double,
    val l: Double, val lDot: Double,
    val w: Double, val wDot: Double,
    val node: Double, val nodeDot: Double,
)

internal object JplElements {
    val earth = Elements(1.00000261, 0.00000562, 0.01671123, -0.00004392, -0.00001531, -0.01294668,
        100.46457166, 35999.37244981, 102.93768193, 0.32327364, 0.0, 0.0)

    val planets = mapOf(
        Planet.MERCURY to Elements(0.38709927, 0.00000037, 0.20563593, 0.00001906, 7.00497902, -0.00594749,
            252.25032350, 149472.67411175, 77.45779628, 0.16047689, 48.33076593, -0.12534081),
        Planet.VENUS to Elements(0.72333566, 0.00000390, 0.00677672, -0.00004107, 3.39467605, -0.00078890,
            181.97909950, 58517.81538729, 131.60246718, 0.00268329, 76.67984255, -0.27769418),
        Planet.MARS to Elements(1.52371034, 0.00001847, 0.09339410, 0.00007882, 1.84969142, -0.00813131,
            -4.55343205, 19140.30268499, -23.94362959, 0.44441088, 49.55953891, -0.29257343),
        Planet.JUPITER to Elements(5.20288700, -0.00011607, 0.04838624, -0.00013253, 1.30439695, -0.00183714,
            34.39644051, 3034.74612775, 14.72847983, 0.21252668, 100.47390909, 0.20469106),
        Planet.SATURN to Elements(9.53667594, -0.00125060, 0.05386179, -0.00050991, 2.48599187, 0.00193609,
            49.95424423, 1222.49362201, 92.59887831, -0.41897216, 113.66242448, -0.28867794),
        Planet.URANUS to Elements(19.18916464, -0.00196176, 0.04725744, -0.00004397, 0.77263783, -0.00242939,
            313.23810451, 428.48202785, 170.95427630, 0.40805281, 74.01692503, 0.04240589),
        Planet.NEPTUNE to Elements(30.06992276, 0.00026291, 0.00859048, 0.00005105, 1.77004347, 0.00035372,
            -55.12002969, 218.45945325, 44.96476227, -0.32241464, 131.78422574, -0.00508664),
    )
}

internal data class Vec3(val x: Double, val y: Double, val z: Double) {
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    val length: Double get() = sqrt(x * x + y * y + z * z)
}

object SolarSystem {

    /** Heliocentric ecliptic position (AU, J2000 ecliptic) from Keplerian elements. */
    internal fun heliocentric(el: Elements, t: Double): Vec3 {
        val a = el.a + el.aDot * t
        val e = el.e + el.eDot * t
        val i = (el.i + el.iDot * t).toRad()
        val l = el.l + el.lDot * t
        val w = el.w + el.wDot * t
        val node = el.node + el.nodeDot * t

        val argPeri = (w - node).toRad()
        val meanAnomaly = normalizeDegrees(l - w).let { if (it > 180) it - 360 else it }.toRad()
        val ecc = solveKepler(meanAnomaly, e)

        val xOrb = a * (cos(ecc) - e)
        val yOrb = a * sqrt(1 - e * e) * sin(ecc)

        val cw = cos(argPeri); val sw = sin(argPeri)
        val cn = cos(node.toRad()); val sn = sin(node.toRad())
        val ci = cos(i); val si = sin(i)
        return Vec3(
            (cw * cn - sw * sn * ci) * xOrb + (-sw * cn - cw * sn * ci) * yOrb,
            (cw * sn + sw * cn * ci) * xOrb + (-sw * sn + cw * cn * ci) * yOrb,
            (sw * si) * xOrb + (cw * si) * yOrb,
        )
    }

    /** Solves M = E − e·sin E by Newton iteration (radians). */
    internal fun solveKepler(m: Double, e: Double): Double {
        var ecc = if (e < 0.8) m else Math.PI
        repeat(30) {
            val delta = (ecc - e * sin(ecc) - m) / (1 - e * cos(ecc))
            ecc -= delta
            if (abs(delta) < 1e-12) return ecc
        }
        return ecc
    }

    /** Geocentric ecliptic coordinates of a planet (distance in AU). */
    fun planetEcliptic(planet: Planet, jd: Double): Ecliptic {
        val t = AstroTime.centuries(jd)
        val earth = heliocentric(JplElements.earth, t)
        val p = heliocentric(JplElements.planets.getValue(planet), t) - earth
        val lon = normalizeDegrees(atan2(p.y, p.x).toDeg())
        val lat = atan2(p.z, sqrt(p.x * p.x + p.y * p.y)).toDeg()
        return Ecliptic(lon, lat, p.length)
    }

    fun planetPosition(planet: Planet, jd: Double): Equatorial =
        Transforms.eclipticToEquatorial(planetEcliptic(planet, jd), AstroTime.centuries(jd))

    /** Sun's geometric ecliptic longitude (Meeus ch. 25, low precision ≈ 0.01°). */
    fun sunEcliptic(jd: Double): Ecliptic {
        val t = AstroTime.centuries(jd)
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = (357.52911 + 35999.05029 * t - 0.0001537 * t * t).toRad()
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(m) +
            (0.019993 - 0.000101 * t) * sin(2 * m) + 0.000289 * sin(3 * m)
        val e = 0.016708634 - 0.000042037 * t
        val v = m + c.toRad()
        val r = 1.000001018 * (1 - e * e) / (1 + e * cos(v))
        return Ecliptic(normalizeDegrees(l0 + c), 0.0, r)
    }

    fun sunPosition(jd: Double): Equatorial =
        Transforms.eclipticToEquatorial(sunEcliptic(jd), AstroTime.centuries(jd))

    /** Moon's ecliptic position from the principal periodic terms (Meeus ch. 47, ≈ 0.3°). */
    fun moonEcliptic(jd: Double): Ecliptic {
        val t = AstroTime.centuries(jd)
        val lp = 218.3164477 + 481267.88123421 * t
        val d = (297.8501921 + 445267.1114034 * t).toRad()
        val m = (357.5291092 + 35999.0502909 * t).toRad()
        val mp = (134.9633964 + 477198.8675055 * t).toRad()
        val f = (93.2720950 + 483202.0175233 * t).toRad()

        val lon = lp +
            6.288774 * sin(mp) + 1.274027 * sin(2 * d - mp) + 0.658314 * sin(2 * d) +
            0.213618 * sin(2 * mp) - 0.185116 * sin(m) - 0.114332 * sin(2 * f) +
            0.058793 * sin(2 * d - 2 * mp) + 0.057066 * sin(2 * d - m - mp) +
            0.053322 * sin(2 * d + mp) + 0.045758 * sin(2 * d - m) -
            0.040923 * sin(m - mp) - 0.034720 * sin(d) - 0.030383 * sin(m + mp)
        val lat = 5.128122 * sin(f) + 0.280602 * sin(mp + f) + 0.277693 * sin(mp - f) +
            0.173237 * sin(2 * d - f) + 0.055413 * sin(2 * d - mp + f) + 0.046271 * sin(2 * d - mp - f)
        val dist = 385000.56 - 20905.355 * cos(mp) - 3699.111 * cos(2 * d - mp) -
            2955.968 * cos(2 * d) - 569.925 * cos(2 * mp)
        return Ecliptic(normalizeDegrees(lon), lat, dist)
    }

    fun moonPosition(jd: Double): Equatorial =
        Transforms.eclipticToEquatorial(moonEcliptic(jd), AstroTime.centuries(jd))

    /** Fraction of the Moon's disc that is lit (0 = new, 1 = full) and whether it is waxing. */
    fun moonPhase(jd: Double): MoonPhase {
        val moon = moonEcliptic(jd)
        val sun = sunEcliptic(jd)
        val elongation = acos(cos(moon.latitude.toRad()) * cos((moon.longitude - sun.longitude).toRad()))
        val illumination = (1 - cos(elongation)) / 2
        val waxing = normalizeDegrees(moon.longitude - sun.longitude) < 180.0
        return MoonPhase(illumination, waxing)
    }
}

data class MoonPhase(val illumination: Double, val waxing: Boolean) {
    val name: String
        get() = when {
            illumination < 0.03 -> "New Moon"
            illumination > 0.97 -> "Full Moon"
            abs(illumination - 0.5) < 0.06 -> if (waxing) "First Quarter" else "Last Quarter"
            illumination < 0.5 -> if (waxing) "Waxing Crescent" else "Waning Crescent"
            else -> if (waxing) "Waxing Gibbous" else "Waning Gibbous"
        }
}
