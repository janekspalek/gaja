package com.gaja.app.data.remote

import com.gaja.app.data.PathParser
import com.gaja.app.data.PlaceNames
import com.gaja.app.domain.BusArrival
import com.gaja.app.domain.Departure
import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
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
     * The buses each route starts with, for Seoul routes, keyed by route id: the ones the rider can
     * still reach on foot, soonest first.
     */
    suspend fun waits(routes: List<Route>): Map<String, List<BusArrival>> {
        val firsts = routes.mapNotNull { r ->
            val i = r.legs.indexOfFirst { it.mode != Mode.WALK }
            r.legs.getOrNull(i)?.takeIf { it.mode == Mode.BUS }?.let { r.id to (it to r.legs.take(i).sumOf { l -> l.minutes }) }
        }
        val all = coroutineScope {
            firsts.map { (id, lw) -> async { id to arrivals(lw.first, lw.second) } }.awaitAll()
        }
        return all.mapNotNull { (id, a) -> a?.takeIf { it.isNotEmpty() }?.let { id to it } }.toMap()
    }

    /**
     * The next buses of a bus [leg] at its boarding stop, reachable [after] minutes from now (the
     * trip so far), with seats where the feed has them; null when the route isn't a Seoul route.
     */
    suspend fun arrivals(leg: Leg, after: Int = 0): List<BusArrival>? {
        if (leg.mode != Mode.BUS) return null
        val routeId = leg.routeId?.takeIf { it.startsWith("1") } ?: return null
        val stopId = leg.fromId?.takeIf { it.isNotBlank() } ?: return null
        val items = withTimeoutOrNull(8_000) { runCatching { arrivalsOn(routeId) }.getOrNull() } ?: return null
        val item = items.firstOrNull { it.str("stId") == stopId } ?: return emptyList()
        return upcoming(item).filter { it.minutes >= after }
    }

    /** The two buses on the stop display, then two more a scheduled interval apart. */
    private fun upcoming(item: JsonObject): List<BusArrival> {
        val live = (1..2).mapNotNull { n ->
            val msg = item.str("arrmsg$n")
            val m = arrivalMinutes(msg) ?: return@mapNotNull null
            BusArrival(
                m, stopsAway(msg), seatsLeft(item, n), crowding(item, n),
                lowFloor = item.str("busType$n") == "1", lastBus = item.str("isLast$n") == "1",
            )
        }
        val term = item.str("term").toIntOrNull()?.takeIf { it in 2..60 } ?: return live
        val last = live.lastOrNull()?.minutes ?: return live
        return live + (1..2).map { BusArrival(last + it * term, estimated = true) }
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
        val crowd = upcoming(it).firstOrNull()?.seatLabel
        return Departure(
            line, if (toward.isBlank()) stop.name else "toward $toward",
            listOfNotNull(stop.name, crowd).joinToString(" · "),
            minutes, upcoming(it).drop(1).filterNot { a -> a.estimated }.map { a -> a.minutes },
            live = true,
        )
    }

    /**
     * Free seats on the [n]th bus, where the feed counts them: remndrNmpr, or rerdieDiv 1 (red
     * wide-area buses), whose rerideNum is then the seats left. Gyeonggi buses send rerdieDiv 2
     * with 0 when they have no count, so that is left out. City buses send rerdieDiv 4 with the
     * riders on board, which says nothing about seats without the bus's layout: see [crowding].
     */
    private fun seatsLeft(it: JsonObject, n: Int): Int? {
        it.str("remndrNmpr$n").toIntOrNull()?.takeIf { s -> s > 0 }?.let { s -> return s }
        // The stop endpoint names these rerdieDiv/rerideNum; the route endpoint rerdie_Div/reride_Num.
        val div = it.str("rerdieDiv$n").ifBlank { it.str("rerdie_Div$n") }
        val num = it.str("rerideNum$n").ifBlank { it.str("reride_Num$n") }.toIntOrNull() ?: return null
        return when {
            div == "1" -> num
            // On Seoul's own buses div 2 is a rider count; only express and Gyeonggi buses count seats.
            div == "2" && num > 0 && it.str("routeType") in setOf("6", "7", "8") -> num
            it.str("full$n") == "1" -> 0
            else -> null
        }
    }

    /**
     * How full the bus is, 3 roomy / 4 normal / 5 crowded / 6 very crowded → 1, 2, 3. The stop
     * endpoint sends it as congestion; the route endpoint has no such field and sends the level as
     * reride_Num with rerdie_Div 4.
     */
    private fun crowding(it: JsonObject, n: Int): Int? {
        val level = it.str("congestion$n").takeIf { c -> c.isNotBlank() && c != "0" }
            ?: it.str("reride_Num$n").takeIf { _ -> it.str("rerdie_Div$n") == "4" }
        return when (level) { "3" -> 1; "4" -> 2; "5", "6" -> 3; else -> null }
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

        /** Stops still to go from a stop-display message: "6분후[2번째 전]" → 2. */
        fun stopsAway(msg: String?): Int? = Regex("\\[(\\d+)번째 전]").find(msg.orEmpty())?.groupValues?.get(1)?.toInt()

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
