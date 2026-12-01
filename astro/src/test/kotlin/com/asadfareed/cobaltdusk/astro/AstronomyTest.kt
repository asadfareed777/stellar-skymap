package com.asadfareed.cobaltdusk.astro

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.math.abs

/** Reference values from Jean Meeus, "Astronomical Algorithms" (2nd ed.) worked examples. */
class AstronomyTest {

    private fun jd(iso: String) = AstroTime.julianDay(Instant.parse(iso))

    private fun assertNear(actual: Double, expected: Double, tolerance: Double) {
        assertThat(abs(actual - expected) <= tolerance).isTrue()
    }

    @Test
    fun `julian day and sidereal time match Meeus example 12a`() {
        val jd = jd("1987-04-10T00:00:00Z")
        assertThat(jd).isEqualTo(2_446_895.5)
        assertNear(AstroTime.gmst(jd), 197.693195, 1e-4) // 13h10m46.3668s
    }

    @Test
    fun `sun position matches Meeus example 25a`() {
        val sun = SolarSystem.sunPosition(jd("1992-10-13T00:00:00Z"))
        assertNear(sun.ra, 198.38083, 0.05)
        assertNear(sun.dec, -7.78507, 0.05)
    }

    @Test
    fun `moon position matches Meeus example 47a`() {
        val moon = SolarSystem.moonEcliptic(jd("1992-04-12T00:00:00Z"))
        assertNear(moon.longitude, 133.162655, 0.3)
        assertNear(moon.latitude, -3.229126, 0.3)
        assertNear(moon.distance, 368_409.7, 1_500.0)
    }

    @Test
    fun `venus position matches Meeus example 33a`() {
        val venus = SolarSystem.planetPosition(Planet.VENUS, jd("1992-12-20T00:00:00Z"))
        assertNear(venus.ra, 316.1727, 0.5)  // 21h04m41.5s
        assertNear(venus.dec, -18.8880, 0.5) // −18°53′17″
    }

    @Test
    fun `inner planets never stray far from the sun`() {
        var maxVenus = 0.0
        var maxMercury = 0.0
        var t = Instant.parse("2020-01-01T00:00:00Z")
        val end = Instant.parse("2030-01-01T00:00:00Z")
        while (t.isBefore(end)) {
            val jd = AstroTime.julianDay(t)
            val sun = SolarSystem.sunEcliptic(jd).longitude
            fun elongation(p: Planet): Double {
                val d = abs(normalizeDegrees(SolarSystem.planetEcliptic(p, jd).longitude - sun))
                return minOf(d, 360 - d)
            }
            maxVenus = maxOf(maxVenus, elongation(Planet.VENUS))
            maxMercury = maxOf(maxMercury, elongation(Planet.MERCURY))
            t = t.plus(Duration.ofDays(2))
        }
        assertThat(maxVenus).isAtLeast(44.0)
        assertThat(maxVenus < 48.5).isTrue()
        assertThat(maxMercury).isAtLeast(17.0)
        assertThat(maxMercury < 28.5).isTrue()
    }

    @Test
    fun `earth-sun distance stays within the orbit's perihelion and aphelion`() {
        listOf("2026-01-03T00:00:00Z", "2026-04-01T00:00:00Z", "2026-07-04T00:00:00Z", "2026-10-01T00:00:00Z")
            .forEach { iso ->
                val r = SolarSystem.sunEcliptic(jd(iso)).distance
                assertThat(r in 0.982..1.018).isTrue()
            }
    }

    @Test
    fun `moon phase is full and new on known dates`() {
        assertThat(SolarSystem.moonPhase(jd("2024-04-23T23:49:00Z")).illumination > 0.98).isTrue()
        assertThat(SolarSystem.moonPhase(jd("2024-04-08T18:21:00Z")).illumination < 0.02).isTrue()
        assertThat(SolarSystem.moonPhase(jd("2024-04-15T19:13:00Z")).name).isEqualTo("First Quarter")
    }

    @Test
    fun `polaris altitude equals the observer's latitude`() {
        val polaris = StarCatalog.star("polaris").equatorial
        listOf(GeoLocation(31.52, 74.36), GeoLocation(51.48, 0.0), GeoLocation(10.0, -60.0)).forEach { loc ->
            listOf("2026-01-01T00:00:00Z", "2026-01-01T07:00:00Z", "2026-06-15T19:30:00Z").forEach { iso ->
                val alt = Transforms.equatorialToHorizontal(polaris, loc, jd(iso)).altitude
                assertNear(alt, loc.latitude, 0.9)
            }
        }
    }

    @Test
    fun `sunrise and sunset at the equator on the equinox`() {
        val rs = Sky.riseSet(Instant.parse("2024-03-20T00:00:00Z"), GeoLocation(0.0, 0.0), horizon = -0.833) {
            SolarSystem.sunPosition(it)
        }
        val rise = rs.rise!!.atZone(java.time.ZoneOffset.UTC).toLocalTime()
        val set = rs.set!!.atZone(java.time.ZoneOffset.UTC).toLocalTime()
        assertThat(rise.hour * 60 + rise.minute in (5 * 60 + 50)..(6 * 60 + 20)).isTrue()
        assertThat(set.hour * 60 + set.minute in (17 * 60 + 55)..(18 * 60 + 25)).isTrue()
    }

    @Test
    fun `summer solstice day length in Lahore is about 14 hours`() {
        val lahore = GeoLocation(31.52, 74.36)
        val rs = Sky.riseSet(Instant.parse("2026-06-20T19:00:00Z"), lahore, horizon = -0.833) {
            SolarSystem.sunPosition(it)
        }
        val hours = Duration.between(rs.rise, rs.set).toMinutes() / 60.0
        assertThat(hours in 13.8..14.5).isTrue()
    }

    @Test
    fun `snapshot contains every catalogue object once`() {
        val sky = Sky.snapshot(Instant.parse("2026-11-26T18:00:00Z"), GeoLocation(31.52, 74.36))
        assertThat(sky.objects.size).isEqualTo(StarCatalog.stars.size + Planet.entries.size + 2)
        assertThat(sky.objects.map { it.id }.toSet().size).isEqualTo(sky.objects.size)
        assertThat(sky.find("moon")).isNotNull()
    }

    @Test
    fun `constellation figures only reference catalogue stars`() {
        val ids = StarCatalog.stars.map { it.id }.toSet()
        StarCatalog.constellations.flatMap { it.lines }.forEach { (a, b) ->
            assertThat(a in ids && b in ids).isTrue()
        }
        assertThat(StarCatalog.stars.size).isAtLeast(100)
    }
}

class SkyProjectorTest {

    private val projector = SkyProjector(centerAz = 180.0, centerAlt = 30.0, roll = 0.0, fieldOfView = 70.0,
        width = 1080f, height = 2000f)

    @Test
    fun `view centre maps to screen centre`() {
        val p = projector.project(Horizontal(180.0, 30.0))!!
        assertThat(abs(p.x - 540f) < 0.01f).isTrue()
        assertThat(abs(p.y - 1000f) < 0.01f).isTrue()
    }

    @Test
    fun `higher altitude is drawn higher and east is drawn to the left when facing south`() {
        val up = projector.project(Horizontal(180.0, 40.0))!!
        val east = projector.project(Horizontal(170.0, 30.0))!!
        assertThat(up.y < 1000f).isTrue()
        assertThat(east.x < 540f).isTrue()
    }

    @Test
    fun `edge of the field of view lands on the shorter screen edge`() {
        val edge = projector.project(Horizontal(180.0, 65.0))!!
        assertThat(abs(edge.y - (1000f - 540f)) < 1f).isTrue()
    }

    @Test
    fun `points behind the viewer are culled`() {
        assertThat(projector.project(Horizontal(0.0, -30.0))).isNull()
    }
}
