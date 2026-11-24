package com.gaja.app.data

import com.gaja.app.domain.Departure
import com.gaja.app.domain.Place
import com.gaja.app.domain.Route
import com.gaja.app.domain.RoutePreference

data class RouteResult(
    val from: Place,
    val to: Place,
    val routes: List<Route>,
    /** True when the mock substituted the nearest prepared trip for the one asked. */
    val isSample: Boolean = false,
)

/** Every screen talks to this. [MockTransitRepository] and [RemoteTransitRepository] implement it. */
interface TransitRepository {
    suspend fun searchPlaces(query: String): List<Place>
    suspend fun findRoutes(from: Place, to: Place, preference: RoutePreference): RouteResult
    /** Sample data only: the routing API has no live departures. */
    suspend fun nearbyDepartures(): List<Departure>
}
