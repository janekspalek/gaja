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
import com.gaja.app.domain.RoutePreference
import com.gaja.app.domain.TransitError
import com.gaja.app.domain.TransitException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
) {
    /** Where the map centres when idle. */
    val mapCenter: LatLng get() = userLocation ?: Geo.SeoulCityHall
}

/**
 * Shared across the journey screens (activity scoped): Explore → Search → Options → Detail → Trip.
 */
class JourneyViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.transit
    private val _state = MutableStateFlow(JourneyState(locationPermission = container.location.hasPermission()))
    val state: StateFlow<JourneyState> = _state.asStateFlow()

    private var routesJob: Job? = null

    val usingMock get() = container.usingMock

    init {
        refreshLocation()
        viewModelScope.launch {
            runCatching { repo.nearbyDepartures() }.onSuccess { d -> _state.update { it.copy(nearby = d) } }
        }
    }

    fun refreshLocation() {
        _state.update { it.copy(locationPermission = container.location.hasPermission()) }
        viewModelScope.launch {
            container.location.current()?.let { loc -> _state.update { it.copy(userLocation = loc) } }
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

    private fun reloadIfReady() { if (_state.value.to != null) loadRoutes() }

    fun currentLocationPlace(): Place =
        Place("current", "Current location", location = _state.value.mapCenter)

    private fun loadRoutes() {
        val s = _state.value
        val to = s.to ?: return
        val from = s.from ?: currentLocationPlace()
        routesJob?.cancel()
        _state.update { it.copy(routes = RoutesState.Loading, selected = null, departAt = LocalTime.now()) }
        routesJob = viewModelScope.launch {
            try {
                val result = repo.findRoutes(from, to, s.preference)
                _state.update { st ->
                    val trip = RecentTrip(result.from, result.to)
                    st.copy(
                        routes = RoutesState.Loaded(result),
                        recents = (listOf(trip) + st.recents.filterNot { it.to.id == trip.to.id && it.from.id == trip.from.id }).take(10),
                    )
                }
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
