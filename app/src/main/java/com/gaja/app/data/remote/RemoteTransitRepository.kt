package com.gaja.app.data.remote

import com.gaja.app.data.PathParser
import com.gaja.app.data.RouteResult
import com.gaja.app.data.TransitRepository
import com.gaja.app.domain.Departure
import com.gaja.app.domain.Geo
import com.gaja.app.domain.Place
import com.gaja.app.domain.RoutePreference
import com.gaja.app.domain.TransitError
import com.gaja.app.domain.TransitException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Live data from ws.bus.go.kr. Enabled with USE_MOCK=false and SEOUL_API_KEY in local.properties.
 * Results are cached in memory per trip to save the 1,000 calls/day quota.
 */
class RemoteTransitRepository(
    private val api: SeoulPathApi,
    private val parser: PathParser,
    private val apiKey: String,
    private val fallback: TransitRepository, // sample departures still come from the mock
    private val shapes: RouteShapeRepository? = null, // fills bus legs with every stop and the street path
    private val subway: Lazy<com.gaja.app.data.SubwayNetwork>? = null, // fills subway legs with stations
) : TransitRepository {

    private val routeCache = mutableMapOf<String, RouteResult>()
    private val placeCache = mutableMapOf<String, List<Place>>()

    override suspend fun searchPlaces(query: String): List<Place> = call {
        val q = query.trim()
        if (q.length < 2) return@call emptyList()
        placeCache.getOrPut(q) {
            // The API answers "no results" with an error code; for a search that is just an empty list.
            try { parser.parseLocations(api.locations(q, apiKey).string()) }
            catch (e: TransitException) { if (e.error == TransitError.NoRoute) emptyList() else throw e }
        }
    }

    override suspend fun findRoutes(from: Place, to: Place, preference: RoutePreference): RouteResult = call {
        if (!Geo.isInSeoul(from.location) || !Geo.isInSeoul(to.location)) {
            throw TransitException(TransitError.OutsideSeoul)
        }
        val key = "%.4f,%.4f>%.4f,%.4f:%s".format(
            from.location.lat, from.location.lng, to.location.lat, to.location.lng, preference,
        )
        routeCache[key] ?: run {
            val (sx, sy, ex, ey) = listOf(from.location.lng, from.location.lat, to.location.lng, to.location.lat)
            val raw = when (preference) {
                RoutePreference.BEST -> api.pathBusAndSubway(sx, sy, ex, ey, apiKey)
                RoutePreference.SUBWAY -> api.pathSubway(sx, sy, ex, ey, apiKey)
                RoutePreference.BUS -> api.pathBus(sx, sy, ex, ey, apiKey)
            }.string()
            val routes = parser.parseRoutes(raw, from, to)
            val withBuses = shapes?.enrich(routes) ?: routes
            RouteResult(from, to, subway?.value?.fill(withBuses) ?: withBuses).also { routeCache[key] = it }
        }
    }

    override suspend fun nearbyDepartures(): List<Departure> = fallback.nearbyDepartures()

    private suspend fun <T> call(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: IOException) {
            throw TransitException(TransitError.Offline)
        }
    }
}
