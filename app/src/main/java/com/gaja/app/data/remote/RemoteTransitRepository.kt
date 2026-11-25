package com.gaja.app.data.remote

import com.gaja.app.data.PathParser
import com.gaja.app.data.PlaceNames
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
    private val names: Lazy<PlaceNames>? = null, // English names for what the API returns in Korean
    private val englishSearch: MapboxPlaceSearch? = null, // places from English text
) : TransitRepository {

    private val routeCache = mutableMapOf<String, RouteResult>()
    private val placeCache = mutableMapOf<String, List<Place>>()

    /**
     * Korean text goes to Seoul's place search, which only understands Korean. Anything else is
     * matched against the English station names, then Mapbox's search. Results are in English, with
     * the Korean name kept in [Place.local].
     */
    override suspend fun searchPlaces(query: String): List<Place> = call {
        val q = query.trim()
        if (q.length < 2) return@call emptyList()
        placeCache.getOrPut(q) {
            val found = if (PlaceNames.hasHangul(q)) korean(q) else english(q)
            val named = names?.value?.let { n -> found.map(n::place) } ?: found
            if (PlaceNames.hasHangul(q)) named else landmarksFirst(named)
        }
    }

    /**
     * Shops borrow landmark names ("Gyeongbokgung" restaurants). Of results with the same English
     * name within 3 km, keep the most landmark-like: one listed under its Korean name, then one with
     * an area rather than a street address. It takes the place of the first of them.
     */
    private fun landmarksFirst(places: List<Place>): List<Place> {
        fun score(p: Place) = when {
            p.id.startsWith("station:") || p.local != null -> 0
            p.address.firstOrNull()?.isDigit() == true -> 2
            else -> 1
        }
        val out = mutableListOf<Place>()
        for (p in places) {
            val i = out.indexOfFirst { it.name.equals(p.name, true) && Geo.distanceMeters(it.location, p.location) < 3_000 }
            if (i < 0) out += p else if (score(p) < score(out[i])) out[i] = p
        }
        return out
    }

    private suspend fun korean(q: String): List<Place> =
        // The API answers "no results" with an error code; for a search that is just an empty list.
        try { parser.parseLocations(api.locations(q, apiKey).string()) }
        catch (e: TransitException) { if (e.error == TransitError.NoRoute) emptyList() else throw e }

    private suspend fun english(q: String): List<Place> {
        val stations = subway?.value?.searchEnglish(q).orEmpty()
        val places = englishSearch?.let { s -> runCatching { s.search(q) }.getOrElse { if (stations.isEmpty() && it is IOException) throw it else emptyList() } }.orEmpty()
        // Mapbox often lists the same station again ("Gangnam Station"); keep the station entry. The
        // landmark a station is named after (Gyeongbokgung palace) stays.
        return stations + places.filter { p ->
            !p.name.contains("station", ignoreCase = true) || stations.none { Geo.distanceMeters(it.location, p.location) < 400 }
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
            val filled = subway?.value?.fill(withBuses) ?: withBuses
            val named = names?.value?.let { n -> filled.map(n::route) } ?: filled
            RouteResult(from, to, named).also { routeCache[key] = it }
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
