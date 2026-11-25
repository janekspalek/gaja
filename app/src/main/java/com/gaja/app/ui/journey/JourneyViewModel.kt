package com.gaja.app.ui.journey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gaja.app.AppContainer
import com.gaja.app.data.RouteResult
import com.gaja.app.domain.Departure
import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Place
import com.gaja.app.domain.Route
import com.gaja.app.domain.Ride
import com.gaja.app.domain.RideLine
import com.gaja.app.domain.RoutePreference
import com.gaja.app.domain.TransitError
import com.gaja.app.domain.TransitException
import com.gaja.app.domain.SavedKind
import com.gaja.app.domain.SavedPlace
import com.gaja.app.data.saved.StoredTrip
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime

sealed interface RoutesState {
    data object Idle : RoutesState
    data object Loading : RoutesState
    data class Loaded(val result: RouteResult) : RoutesState
    data class Failed(val error: TransitError) : RoutesState
}

data class RecentTrip(val from: Place, val to: Place)

data class JourneyState(
    val userLocation: LatLng? = null,
    val locationPermission: Boolean = false,
    /** null = "Current location". */
    val from: Place? = null,
    val to: Place? = null,
    val preference: RoutePreference = RoutePreference.BEST,
    val routes: RoutesState = RoutesState.Idle,
    val selected: Route? = null,
    val departAt: LocalTime = LocalTime.now(),
    val recents: List<RecentTrip> = emptyList(),
    val nearby: List<Departure> = emptyList(),
    val saved: List<SavedPlace> = emptyList(),
    /** Travel time from the user to Home / Work, once known. */
    val homeMinutes: Int? = null,
    val workMinutes: Int? = null,
    val rides: List<Ride> = emptyList(),
    /** Sample station the Nearby panel links to: within walking distance when live data is on. */
    val nearbyStation: com.gaja.app.domain.Station? = null,
    val nearbyDistanceMeters: Double? = null,
    /** Closest bus stop with live arrivals, when the live feed answered. */
    val nearbyStop: com.gaja.app.data.remote.BusStop? = null,
    /** Live minutes until each route's first bus reaches its stop, by route id (Seoul buses only). */
    val liveWaits: Map<String, List<com.gaja.app.domain.BusArrival>> = emptyMap(),
) {
    fun waits(route: Route): List<com.gaja.app.domain.BusArrival>? = liveWaits[route.id]

    val home: SavedPlace? get() = saved.firstOrNull { it.kind == SavedKind.HOME }
    val work: SavedPlace? get() = saved.firstOrNull { it.kind == SavedKind.WORK }
    fun isStationSaved(id: String) = saved.any { it.stationId == id }
    fun isPlaceSaved(placeId: String) = saved.any { it.place.id == placeId }

    /** The app only covers Seoul: a fix elsewhere (or abroad) is not used as a trip start. */
    val outsideSeoul: Boolean get() = userLocation?.let { !Geo.isInSeoul(it) } ?: false
    /** The user's location when it is inside Seoul, for drawing "you are here". */
    val seoulUser: LatLng? get() = userLocation?.takeIf { Geo.isInSeoul(it) }

    /** Where the map centres and trips start: the user in Seoul, else Seoul City Hall. */
    val mapCenter: LatLng get() = seoulUser ?: Geo.SeoulCityHall
}

/**
 * Shared across the journey screens (activity scoped): Explore → Search → Options → Detail → Trip.
 */
class JourneyViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.transit
    private val _state = MutableStateFlow(JourneyState(locationPermission = container.location.hasPermission()))
    val state: StateFlow<JourneyState> = _state.asStateFlow()

    private var routesJob: Job? = null
    private var commuteJob: Job? = null
    private var commuteKey: Any? = null
    private var nearbyJob: Job? = null
    private var waitsJob: Job? = null

    val usingMock get() = container.usingMock

    private val store = container.saved

    init {
        refreshLocation()
        viewModelScope.launch { store.saved.collect { list -> _state.update { it.copy(saved = list) }; refreshCommutes() } }
        viewModelScope.launch { store.rides.collect { r -> _state.update { it.copy(rides = r) } } }
        viewModelScope.launch {
            // Recents load once; after that the in-memory list is the source and is written back on change.
            store.recents.first().let { trips ->
                _state.update { st -> st.copy(recents = (st.recents + trips.map { RecentTrip(it.from, it.to) }).distinct().take(10)) }
            }
        }
        refreshNearby()
    }

    fun refreshLocation() {
        _state.update { it.copy(locationPermission = container.location.hasPermission()) }
        viewModelScope.launch {
            container.location.current()?.let { loc -> _state.update { it.copy(userLocation = loc) }; refreshCommutes(); refreshNearby() }
        }
    }

    suspend fun search(query: String): Result<List<Place>> = runCatching { repo.searchPlaces(query) }

    fun setFrom(place: Place?) { _state.update { it.copy(from = place) }; reloadIfReady() }

    fun setTo(place: Place) { _state.update { it.copy(to = place) }; reloadIfReady() }

    /** Start a trip from the current location to [place]. */
    fun planTo(place: Place) {
        _state.update { it.copy(from = null, to = place) }
        loadRoutes()
    }

    fun planTrip(from: Place, to: Place) {
        _state.update { it.copy(from = from, to = to) }
        loadRoutes()
    }

    fun swap() {
        val s = _state.value
        val to = s.to ?: return
        val currentFrom = s.from ?: currentLocationPlace()
        _state.update { it.copy(from = to, to = currentFrom) }
        loadRoutes()
    }

    fun setPreference(p: RoutePreference) {
        if (p == _state.value.preference) return
        _state.update { it.copy(preference = p) }
        loadRoutes()
    }

    fun select(route: Route) = _state.update { it.copy(selected = route) }

    fun retry() = loadRoutes()

    /** The prepared sample trips, for when the live route service has used its daily requests. */
    fun useDemoData() = loadRoutes(container.mock)

    // ---- Saved places ----
    fun setSlot(kind: SavedKind, place: Place) { viewModelScope.launch { store.setSlot(kind, place) } }
    fun savePlace(place: Place) { viewModelScope.launch { store.add(place) } }
    fun rename(id: String, label: String) { viewModelScope.launch { store.rename(id, label) } }
    fun removeSaved(id: String) { viewModelScope.launch { store.remove(id) } }
    fun togglePlace(place: Place) {
        val existing = _state.value.saved.firstOrNull { it.place.id == place.id && it.kind == SavedKind.FAVORITE }
        viewModelScope.launch { if (existing != null) store.remove(existing.id) else store.add(place) }
    }
    fun toggleStation(station: com.gaja.app.domain.Station) {
        viewModelScope.launch {
            if (_state.value.isStationSaved(station.id)) store.removeStation(station.id)
            else store.add(station.asPlace(), station.id)
        }
    }
    // ---- Nearby ----
    /**
     * Fills the Nearby panel: live arrivals at the closest bus stops, plus sample train times for a
     * sample station within walking distance. Without the live feed (mock mode, offline, quota
     * used up) it falls back to the closest sample station's board. Explore calls this once a minute.
     */
    fun refreshNearby() {
        val loc = _state.value.mapCenter
        nearbyJob?.cancel()
        nearbyJob = viewModelScope.launch {
            val live = container.liveBus?.let { runCatching { it.nearby(loc) }.getOrNull() }
            if (live != null && live.departures.isNotEmpty()) {
                val st = container.stations.samples.near(loc, maxMeters = 700.0)
                _state.update {
                    it.copy(
                        nearbyStop = live.stops.first(), nearbyStation = st,
                        nearbyDistanceMeters = st?.let { s -> Geo.distanceMeters(loc, s.location) },
                        nearby = live.departures + st?.departures?.map(::sampleDeparture).orEmpty(),
                    )
                }
                return@launch
            }
            val st = container.stations.samples.near(loc, maxMeters = Double.MAX_VALUE) ?: return@launch
            // Gangnam has a richer board with bus stops; other stations list their own trains.
            val deps = if (st.id == "gangnam") runCatching { repo.nearbyDepartures() }.getOrDefault(emptyList()) else emptyList()
            val board = deps.ifEmpty { st.departures.map(::sampleDeparture) }
            _state.update { it.copy(nearbyStop = null, nearbyStation = st, nearbyDistanceMeters = Geo.distanceMeters(loc, st.location), nearby = board) }
        }
    }

    private fun sampleDeparture(d: com.gaja.app.domain.StationDeparture) =
        Departure(d.line, d.headsign, "${d.direction} · sample times", d.minutes, d.nextMinutes)

    /** Live waits for the loaded routes' first buses. The options screen calls this every 45 s. */
    fun refreshWaits() {
        val routes = (_state.value.routes as? RoutesState.Loaded)?.result?.routes ?: return
        val bus = container.liveBus ?: return
        if (waitsJob?.isActive == true) return
        waitsJob = viewModelScope.launch {
            val waits = runCatching { bus.waits(routes) }.getOrNull() ?: return@launch
            // Only if the same routes are still showing.
            _state.update { st -> if ((st.routes as? RoutesState.Loaded)?.result?.routes === routes) st.copy(liveWaits = waits) else st }
        }
    }

    // ---- Commute times ----
    /** Looks up the fastest trip to Home and Work from where the user is now. */
    private fun refreshCommutes() {
        val s = _state.value
        val key = Triple(s.mapCenter, s.home?.place?.id, s.work?.place?.id)
        if (key == commuteKey) return
        commuteKey = key
        commuteJob?.cancel()
        _state.update { it.copy(homeMinutes = null, workMinutes = null) }
        commuteJob = viewModelScope.launch {
            suspend fun fastest(p: Place?): Int? = p?.let {
                runCatching { repo.findRoutes(currentLocationPlace(), it, RoutePreference.BEST).routes.minOfOrNull { r -> r.totalMinutes } }.getOrNull()
            }
            val home = fastest(s.home?.place)
            _state.update { it.copy(homeMinutes = home) }
            val work = fastest(s.work?.place)
            _state.update { it.copy(workMinutes = work) }
        }
    }

    // ---- Rides ----
    /** Called when the user starts a trip; the Tickets tab lists these with their fares. */
    fun recordRide(route: Route, to: Place) {
        val from = (_state.value.routes as? RoutesState.Loaded)?.result?.from?.name ?: "Current location"
        val ride = Ride(
            id = java.util.UUID.randomUUID().toString(),
            startedAtMillis = System.currentTimeMillis(),
            from = from, to = to.name, minutes = route.totalMinutes, fareWon = route.estimatedFareWon,
            lines = route.transitLegs.mapNotNull { l -> l.line?.let { RideLine(it.mode, it.key) } },
        )
        viewModelScope.launch { store.addRide(ride) }
    }
    fun clearRides() { viewModelScope.launch { store.clearRides() } }

    fun clearRecents() { _state.update { it.copy(recents = emptyList()) }; viewModelScope.launch { store.setRecents(emptyList()) } }

    private fun reloadIfReady() { if (_state.value.to != null) loadRoutes() }

    fun currentLocationPlace(): Place =
        Place("current", if (_state.value.outsideSeoul) "Seoul City Hall" else "Current location", location = _state.value.mapCenter)

    private fun loadRoutes(source: com.gaja.app.data.TransitRepository = repo) {
        val s = _state.value
        val to = s.to ?: return
        val from = s.from ?: currentLocationPlace()
        routesJob?.cancel()
        waitsJob?.cancel()
        _state.update { it.copy(routes = RoutesState.Loading, selected = null, departAt = LocalTime.now(), liveWaits = emptyMap()) }
        routesJob = viewModelScope.launch {
            try {
                val result = source.findRoutes(from, to, s.preference)
                _state.update { st ->
                    val trip = RecentTrip(result.from, result.to)
                    st.copy(
                        routes = RoutesState.Loaded(result),
                        recents = (listOf(trip) + st.recents.filterNot { it.to.id == trip.to.id && it.from.id == trip.from.id }).take(10),
                    )
                }
                refreshWaits()
                store.setRecents(_state.value.recents.map { StoredTrip(it.from, it.to) })
            } catch (e: TransitException) {
                _state.update { it.copy(routes = RoutesState.Failed(e.error)) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(routes = RoutesState.Failed(TransitError.Unknown(e.message ?: ""))) }
            }
        }
    }
}
