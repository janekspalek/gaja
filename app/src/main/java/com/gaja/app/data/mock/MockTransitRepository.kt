package com.gaja.app.data.mock

import android.content.Context
import com.gaja.app.data.PathParser
import com.gaja.app.data.RouteResult
import com.gaja.app.data.TransitRepository
import com.gaja.app.domain.Departure
import com.gaja.app.domain.Geo
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Place
import com.gaja.app.domain.RoutePreference
import com.gaja.app.domain.TransitError
import com.gaja.app.domain.TransitException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Reads raw API responses from assets/mock and feeds them through the real [PathParser].
 * Trips not prepared fall back to the nearest prepared pair.
 */
class MockTransitRepository(
    private val context: Context,
    private val parser: PathParser,
    private val json: Json,
) : TransitRepository {

    private val allPlaces: List<Place> by lazy { parser.parseLocations(asset("locations.json")) }

    /** Prepared trips: file key → (origin poiId, destination poiId). */
    private val pairs = listOf(
        Pair("gangnam_coex", "gangnam" to "coex"),
        Pair("hongdae_gyeongbokgung", "hongdae" to "gyeongbokgung"),
        Pair("seoulstn_myeongdong", "seoulstn" to "myeongdong"),
        Pair("yeouido_jamsil", "yeouido" to "jamsil"),
    )

    override suspend fun searchPlaces(query: String): List<Place> = withContext(Dispatchers.IO) {
        delay(150)
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        // Real API: getLocationInfo?stSrch=q. Mock: filter the one prepared response.
        allPlaces.filter {
            it.name.contains(q, ignoreCase = true) || it.address.contains(q, ignoreCase = true) ||
                it.id.contains(q, ignoreCase = true)
        }
    }

    override suspend fun findRoutes(from: Place, to: Place, preference: RoutePreference): RouteResult =
        withContext(Dispatchers.IO) {
            delay(500) // let the loading skeleton show
            if (!Geo.isInSeoul(to.location)) throw TransitException(TransitError.OutsideSeoul)

            val (key, ids) = pairs.minBy { (_, ids) ->
                val o = place(ids.first); val d = place(ids.second)
                Geo.distanceMeters(from.location, o.location) + Geo.distanceMeters(to.location, d.location)
            }
            val prepOrigin = place(ids.first)
            val prepDest = place(ids.second)
            // Keep the user's own places when they are close to the prepared ones.
            val origin = if (Geo.distanceMeters(from.location, prepOrigin.location) < 1500) from else prepOrigin
            val dest = if (Geo.distanceMeters(to.location, prepDest.location) < 1500) to else prepDest

            val suffix = when (preference) {
                RoutePreference.BEST -> "busnsub"
                RoutePreference.SUBWAY -> "subway"
                RoutePreference.BUS -> "bus"
            }
            val routes = parser.parseRoutes(asset("path_${key}_$suffix.json"), origin, dest)
            RouteResult(origin, dest, routes, isSample = origin !== from || dest !== to)
        }

    override suspend fun nearbyDepartures(): List<Departure> = withContext(Dispatchers.IO) {
        json.decodeFromString<List<NearbyDto>>(asset("nearby.json")).map {
            val mode = if (it.mode == "bus") Mode.BUS else Mode.SUBWAY
            Departure(Line(mode, it.line, it.line), it.headsign, it.detail, it.minutes, it.next)
        }
    }

    private fun place(id: String) = allPlaces.first { it.id == id }

    private fun asset(name: String): String =
        context.assets.open("mock/$name").bufferedReader().use { it.readText() }

    @Serializable
    private data class NearbyDto(
        val mode: String, val line: String, val headsign: String, val detail: String,
        val minutes: Int, val next: List<Int>,
    )
}
