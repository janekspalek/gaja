package com.gaja.app.data.remote

import com.gaja.app.data.PathParser
import com.gaja.app.data.PlaceNames
import com.gaja.app.domain.Departure
import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * 서울특별시_정류소정보조회 서비스 and 서울특별시_버스도착정보조회 서비스 (ws.bus.go.kr/api/rest).
 * Live positions of Seoul's buses, as shown on the stop displays.
 */
interface SeoulBusLiveApi {
    /** Stops within [radius] m. tmX/tmY are WGS84 longitude/latitude despite the names. */
    @GET("stationinfo/getStationByPos")
    suspend fun stopsNear(
        @Query("tmX") lng: Double,
        @Query("tmY") lat: Double,
        @Query("radius") radius: Int,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody

    /** The next two buses of every route at one stop, by its 5-digit stop number. */
    @GET("stationinfo/getStationByUid")
    suspend fun arrivalsAtStop(
        @Query("arsId") arsId: String,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody

    /** The next two buses at every stop of one route. */
    @GET("arrive/getArrInfoByRouteAll")
    suspend fun arrivalsOnRoute(
        @Query("busRouteId") routeId: String,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody
}

data class BusStop(val id: String, val arsId: String, val name: String, val location: LatLng, val distanceMeters: Int)

/** The closest stops and their live departures, soonest first. */
data class NearbyBuses(val stops: List<BusStop>, val departures: List<Departure>)

/**
 * Live bus arrivals. Responses are cached briefly: the development key allows 1,000 calls a day
 * per operation, and a stop display only changes every few tens of seconds anyway.
 */
class LiveBusRepository(
    private val api: SeoulBusLiveApi, private val apiKey: String, private val json: Json,
    private val names: Lazy<PlaceNames> = lazyOf(PlaceNames.EMPTY),
) {

    private class Cached<T>(val at: Long, val value: T)

    private val lock = Mutex()
    private var stopsCache: Pair<LatLng, Cached<List<BusStop>>>? = null
    private val stopArrivals = mutableMapOf<String, Cached<List<JsonObject>>>()
    private val routeArrivals = mutableMapOf<String, Cached<List<JsonObject>>>()

    /**
     * Live departures from the three closest stops (both sides of the road, plus one more at a
     * junction). Three stops refreshed once a minute stays within the daily quota for a day's use.
     */
    suspend fun nearby(at: LatLng, radius: Int = 350): NearbyBuses {
        val stops = stopsNear(at, radius).take(3)
        val rows = coroutineScope {
            stops.map { s -> async { s to runCatching { arrivalsAt(s.arsId) }.getOrDefault(emptyList()) } }.awaitAll()
        }
        val departures = rows.flatMap { (stop, items) -> items.mapNotNull { departure(stop, it) } }
            .distinctBy { it.line.key to it.headsign }
            .sortedBy { it.minutes }
        return NearbyBuses(stops, departures)
    }

    /**
     * Minutes until the bus each route starts with reaches its boarding stop, for Seoul routes,
     * keyed by route id. The first bus the rider can still reach on foot is used.
     */
    suspend fun waits(routes: List<Route>): Map<String, Int> {
        val firsts = routes.mapNotNull { r ->
            val i = r.legs.indexOfFirst { it.mode != Mode.WALK }
            val leg = r.legs.getOrNull(i)?.takeIf { it.mode == Mode.BUS } ?: return@mapNotNull null
            val routeId = leg.routeId?.takeIf { it.startsWith("1") } ?: return@mapNotNull null
            val stopId = leg.fromId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Triple(r.id, routeId to stopId, r.legs.take(i).sumOf { it.minutes })
        }
        val byRoute = coroutineScope {
            firsts.map { it.second.first }.distinct().map { id ->
                async { id to withTimeoutOrNull(8_000) { runCatching { arrivalsOn(id) }.getOrNull() } }
            }.awaitAll().toMap()
        }
        return firsts.mapNotNull { (routeKey, ids, walk) ->
            val item = byRoute[ids.first]?.firstOrNull { it.str("stId") == ids.second } ?: return@mapNotNull null
            val next = listOfNotNull(arrivalMinutes(item.str("arrmsg1")), arrivalMinutes(item.str("arrmsg2")))
            next.firstOrNull { it >= walk }?.let { routeKey to it }
        }.toMap()
    }

    private suspend fun stopsNear(at: LatLng, radius: Int): List<BusStop> {
        lock.withLock {
            stopsCache?.let { (where, c) ->
                if (Geo.distanceMeters(where, at) < 100 && fresh(c, STOPS_TTL)) return c.value
            }
        }
        val stops = withContext(Dispatchers.IO) {
            items(api.stopsNear(at.lng, at.lat, radius, apiKey).string()).mapNotNull {
                val ars = it.str("arsId").takeIf { a -> a.isNotBlank() && a != "0" } ?: return@mapNotNull null
                BusStop(it.str("stationId"), ars, names.value.english(it.str("stationNm")),
                    LatLng(it.str("gpsY").toDoubleOrNull() ?: return@mapNotNull null, it.str("gpsX").toDoubleOrNull() ?: return@mapNotNull null),
                    it.str("dist").toDoubleOrNull()?.toInt() ?: 0)
            }.sortedBy { it.distanceMeters }
        }
        lock.withLock { stopsCache = at to Cached(now(), stops) }
        return stops
    }

    private suspend fun arrivalsAt(arsId: String) = cachedItems(stopArrivals, arsId) { api.arrivalsAtStop(arsId, apiKey) }
    private suspend fun arrivalsOn(routeId: String) = cachedItems(routeArrivals, routeId) { api.arrivalsOnRoute(routeId, apiKey) }

    private suspend fun cachedItems(
        cache: MutableMap<String, Cached<List<JsonObject>>>, key: String, fetch: suspend () -> ResponseBody,
    ): List<JsonObject> {
        lock.withLock { cache[key]?.takeIf { fresh(it, ARRIVALS_TTL) }?.let { return it.value } }
        val list = withContext(Dispatchers.IO) { items(fetch().string()) }
        lock.withLock { cache[key] = Cached(now(), list) }
        return list
    }

    private fun departure(stop: BusStop, it: JsonObject): Departure? {
        val minutes = arrivalMinutes(it.str("arrmsg1")) ?: return null
        val name = it.str("rtNm").ifBlank { return null }
        val line = PathParser.lineOf(name, it.str("busRouteId"))
        val toward = names.value.english(it.str("adirection").ifBlank { it.str("nxtStn") })
        val crowd = when (it.str("congestion1")) { "3" -> "Seats free"; "4" -> "Standing room"; "5", "6" -> "Crowded"; else -> null }
        return Departure(
            line, if (toward.isBlank()) stop.name else "toward $toward",
            listOfNotNull(stop.name, crowd).joinToString(" · "),
            minutes, listOfNotNull(arrivalMinutes(it.str("arrmsg2"))), live = true,
        )
    }

    /** The response's itemList; a single result may come back as an object instead of a list. */
    private fun items(body: String): List<JsonObject> {
        var el: JsonElement? = json.parseToJsonElement(body)
        for (k in listOf("msgBody", "itemList")) el = (el as? JsonObject)?.get(k)
        return when (el) {
            is JsonArray -> el.mapNotNull { it as? JsonObject }
            is JsonObject -> listOf(el)
            else -> emptyList()
        }
    }

    private fun JsonObject.str(key: String) = this[key]?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }.orEmpty().let {
        if (it == "null") "" else it
    }

    private fun now() = System.currentTimeMillis()
    private fun <T> fresh(c: Cached<T>, ttl: Long) = now() - c.at < ttl

    companion object {
        private const val STOPS_TTL = 10 * 60_000L
        private const val ARRIVALS_TTL = 30_000L

        /**
         * Minutes from a stop-display message: "곧 도착" (arriving) → 0, "3분44초후[1번째 전]" → 3,
         * "5분후[0번째 전]" → 5. Null for "운행종료" (finished for the day), "출발대기" (waiting at
         * the depot) and anything else without a time.
         */
        fun arrivalMinutes(msg: String?): Int? {
            val m = msg?.trim().orEmpty()
            if (m.startsWith("곧 도착")) return 0
            Regex("(\\d+)분").find(m)?.let { return it.groupValues[1].toInt() }
            if (Regex("^\\d+초").containsMatchIn(m)) return 0
            return null
        }

        fun create(json: Json, apiKey: String, debug: Boolean, names: Lazy<PlaceNames>): LiveBusRepository {
            val client = OkHttpClient.Builder().apply {
                if (debug) addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactQueryParams("serviceKey")
                })
            }.build()
            val api = Retrofit.Builder().baseUrl("http://ws.bus.go.kr/api/rest/").client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
                .create(SeoulBusLiveApi::class.java)
            return LiveBusRepository(api, apiKey, json, names)
        }
    }
}
