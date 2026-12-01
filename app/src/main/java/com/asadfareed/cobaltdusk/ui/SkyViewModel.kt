package com.asadfareed.cobaltdusk.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.asadfareed.cobaltdusk.astro.AstroTime
import com.asadfareed.cobaltdusk.astro.ObjectKind
import com.asadfareed.cobaltdusk.astro.Planet
import com.asadfareed.cobaltdusk.astro.RiseSet
import com.asadfareed.cobaltdusk.astro.Sky
import com.asadfareed.cobaltdusk.astro.SkyObject
import com.asadfareed.cobaltdusk.astro.SkySnapshot
import com.asadfareed.cobaltdusk.astro.SolarSystem
import com.asadfareed.cobaltdusk.astro.StarCatalog
import com.asadfareed.cobaltdusk.sensors.LocationProvider
import com.asadfareed.cobaltdusk.sensors.ObserverLocation
import com.asadfareed.cobaltdusk.sensors.OrientationSensor
import com.asadfareed.cobaltdusk.sensors.Pointing
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

enum class ViewMode { SENSOR, MANUAL }

data class ViewState(
    val mode: ViewMode,
    val pointing: Pointing,
    val fieldOfView: Double,
)

data class PlanetTonight(val obj: SkyObject, val riseSet: RiseSet)

data class TonightState(
    val snapshot: SkySnapshot,
    val sun: RiseSet,
    val moon: RiseSet,
    val planets: List<PlanetTonight>,
    val brightStarsUp: List<SkyObject>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SkyViewModel @Inject constructor(
    private val orientation: OrientationSensor,
    private val locations: LocationProvider,
) : ViewModel() {

    val sensorAvailable: Boolean = orientation.isAvailable

    private val _location = MutableStateFlow(locations.lastKnown())
    val location: StateFlow<ObserverLocation> = _location.asStateFlow()

    /** Minutes added to "now": the time-travel slider. */
    private val _offset = MutableStateFlow(0)
    val offsetMinutes: StateFlow<Int> = _offset.asStateFlow()

    private val mode = MutableStateFlow(if (sensorAvailable) ViewMode.SENSOR else ViewMode.MANUAL)
    private val manual = MutableStateFlow(Pointing(azimuth = 180.0, altitude = 35.0, roll = 0.0))
    private val fov = MutableStateFlow(75.0)

    private val _selected = MutableStateFlow<String?>(null)
    val selectedId: StateFlow<String?> = _selected.asStateFlow()

    private val ticker: Flow<Instant> = flow {
        while (true) {
            emit(Instant.now())
            delay(1_000)
        }
    }

    val snapshot: StateFlow<SkySnapshot?> =
        combine(ticker, _offset, _location) { now, offset, loc ->
            Sky.snapshot(now.plus(Duration.ofMinutes(offset.toLong())), loc.geo)
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val pointing: Flow<Pointing> = mode.flatMapLatest { m ->
        if (m == ViewMode.SENSOR) orientation.pointing() else manual
    }

    val view: StateFlow<ViewState> =
        combine(mode, pointing, fov) { m, p, f -> ViewState(m, p, f) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ViewState(mode.value, manual.value, fov.value))

    /** Heavier rise/set search runs only when location or time-travel offset changes. */
    val tonight: StateFlow<TonightState?> =
        combine(_offset, _location) { offset, loc -> offset to loc }
            .map { (offset, loc) -> computeTonight(Instant.now().plus(Duration.ofMinutes(offset.toLong())), loc) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---- intents -----------------------------------------------------------

    fun toggleMode() {
        if (!sensorAvailable) return
        mode.update { if (it == ViewMode.SENSOR) ViewMode.MANUAL else ViewMode.SENSOR }
        if (mode.value == ViewMode.MANUAL) manual.value = view.value.pointing.copy(roll = 0.0)
    }

    /** Drag to look around. Switches to manual mode so the gesture wins over the sensor. */
    fun pan(deltaAzimuth: Double, deltaAltitude: Double) {
        if (mode.value == ViewMode.SENSOR) {
            manual.value = view.value.pointing.copy(roll = 0.0)
            mode.value = ViewMode.MANUAL
        }
        manual.update {
            it.copy(
                azimuth = (it.azimuth + deltaAzimuth + 360.0) % 360.0,
                altitude = (it.altitude + deltaAltitude).coerceIn(-30.0, 90.0),
            )
        }
    }

    fun zoom(factor: Float) = fov.update { (it / factor).coerceIn(25.0, 120.0) }

    fun setOffset(minutes: Int) {
        _offset.value = minutes.coerceIn(-12 * 60, 12 * 60)
    }

    fun select(id: String?) {
        _selected.value = id
    }

    /** Points the view at an object (used from the Tonight list). */
    fun focusOn(id: String) {
        val target = snapshot.value?.find(id) ?: return
        mode.value = ViewMode.MANUAL
        manual.value = Pointing(target.horizontal.azimuth, target.horizontal.altitude.coerceAtLeast(5.0), 0.0)
        _selected.value = id
    }

    fun refreshLocation() {
        _location.value = locations.lastKnown()
    }

    fun riseSetFor(obj: SkyObject): RiseSet? {
        val loc = _location.value.geo
        val start = snapshot.value?.instant ?: Instant.now()
        return when (obj.kind) {
            ObjectKind.SUN -> Sky.riseSet(start, loc, -0.833) { SolarSystem.sunPosition(it) }
            ObjectKind.MOON -> Sky.riseSet(start, loc, 0.125) { SolarSystem.moonPosition(it) }
            ObjectKind.PLANET -> Planet.entries.firstOrNull { it.name.lowercase() == obj.id }
                ?.let { p -> Sky.riseSet(start, loc) { SolarSystem.planetPosition(p, it) } }
            ObjectKind.STAR -> {
                val eq = StarCatalog.star(obj.id).equatorial
                Sky.riseSet(start, loc) { eq }
            }
        }
    }

    private fun computeTonight(at: Instant, loc: ObserverLocation): TonightState {
        val snap = Sky.snapshot(at, loc.geo)
        val geo = loc.geo
        val sun = Sky.riseSet(at, geo, -0.833) { SolarSystem.sunPosition(it) }
        val moon = Sky.riseSet(at, geo, 0.125) { SolarSystem.moonPosition(it) }
        val planets = Planet.entries.filter { it.magnitude < 6.0 }.map { p ->
            PlanetTonight(
                snap.find(p.name.lowercase())!!,
                Sky.riseSet(at, geo) { SolarSystem.planetPosition(p, it) },
            )
        }
        val stars = snap.objects
            .filter { it.kind == ObjectKind.STAR && it.horizontal.altitude > 10 && it.magnitude < 1.6 }
            .sortedBy { it.magnitude }
        return TonightState(snap, sun, moon, planets, stars)
    }

    companion object {
        /** Julian Day helper exposed for previews. */
        fun jdNow(): Double = AstroTime.julianDay(Instant.now())
    }
}
