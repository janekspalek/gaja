package com.gaja.app.data.remote

import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.File

/** 서울특별시_노선정보조회 서비스 (ws.bus.go.kr/api/rest/busRouteInfo). Route ids start with 1. */
interface SeoulBusRouteApi {
    @GET("getStaionByRoute") // sic: the API's own spelling
    suspend fun stations(
        @Query("busRouteId") routeId: String,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody

    @GET("getRoutePath")
    suspend fun path(
        @Query("busRouteId") routeId: String,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody
}

/** 경기도_버스노선 조회 (apis.data.go.kr/6410000/busrouteservice/v2). Route ids start with 2. */
interface GyeonggiBusRouteApi {
    @GET("getBusRouteStationListv2")
    suspend fun stations(
        @Query("routeId") routeId: String,
        @Query("serviceKey", encoded = true) key: String,
        @Query("format") format: String = "json",
    ): ResponseBody

    @GET("getBusRouteLineListv2")
    suspend fun line(
        @Query("routeId") routeId: String,
        @Query("serviceKey", encoded = true) key: String,
        @Query("format") format: String = "json",
    ): ResponseBody
}

@Serializable
data class RouteStation(val id: String, val name: String, val lat: Double, val lng: Double) {
    val location get() = LatLng(lat, lng)
}

/** Every stop of a bus route in order, and its street geometry in the direction of travel. */
@Serializable
data class RouteShape(val stations: List<RouteStation>, val path: List<LatLng>)

/**
 * Fills bus legs with every stop between boarding and alighting and the real street path.
 * The routing API only returns the two ends. Shapes are cached on disk for a week because the
 * route APIs allow 1,000 calls a day.
 */
class RouteShapeRepository(
    private val seoul: SeoulBusRouteApi,
    private val gyeonggi: GyeonggiBusRouteApi,
    private val apiKey: String,
    private val cacheDir: File,
    private val json: Json,
) {
    private val memory = mutableMapOf<String, RouteShape?>()
    private val lock = Mutex()

    suspend fun enrich(routes: List<Route>): List<Route> = coroutineScope {
        val ids = routes.flatMap { r -> r.legs.filter { it.mode == Mode.BUS }.mapNotNull { it.routeId } }.distinct()
        val shapes = ids.map { id -> async { id to withTimeoutOrNull(8_000) { shape(id) } } }.awaitAll().toMap()
        routes.map { r ->
            r.copy(legs = r.legs.map { leg -> leg.routeId?.let { shapes[it] }?.let { sliceLeg(leg, it) } ?: leg })
        }
    }

    private suspend fun shape(routeId: String): RouteShape? {
        lock.withLock { if (memory.containsKey(routeId)) return memory[routeId] }
        val file = File(cacheDir, "route_shapes/$routeId.json")
        val cached = withContext(Dispatchers.IO) {
            file.takeIf { it.exists() && System.currentTimeMillis() - it.lastModified() < WEEK_MS }
                ?.let { runCatching { json.decodeFromString(RouteShape.serializer(), it.readText()) }.getOrNull() }
        }
        val shape = cached ?: runCatching { fetch(routeId) }.getOrNull()?.also { s ->
            withContext(Dispatchers.IO) {
                runCatching { file.parentFile?.mkdirs(); file.writeText(json.encodeToString(RouteShape.serializer(), s)) }
            }
        }
        lock.withLock { memory[routeId] = shape }
        return shape
    }

    private suspend fun fetch(routeId: String): RouteShape? = withContext(Dispatchers.IO) {
        when {
            routeId.startsWith("1") -> {
                val st = items(seoul.stations(routeId, apiKey).string(), "msgBody", "itemList").map {
                    RouteStation(it.str("station"), it.str("stationNm"), it.str("gpsY").toDouble(), it.str("gpsX").toDouble())
                }
                val path = items(seoul.path(routeId, apiKey).string(), "msgBody", "itemList").map {
                    LatLng(it.str("gpsY").toDouble(), it.str("gpsX").toDouble())
                }
                RouteShape(st, path)
            }
            routeId.startsWith("2") -> {
                val st = items(gyeonggi.stations(routeId, apiKey).string(), "response", "msgBody", "busRouteStationList").map {
                    RouteStation(it.str("stationId"), it.str("stationName"), it.str("y").toDouble(), it.str("x").toDouble())
                }
                val path = items(gyeonggi.line(routeId, apiKey).string(), "response", "msgBody", "busRouteLineList").map {
                    LatLng(it.str("y").toDouble(), it.str("x").toDouble())
                }
                RouteShape(st, path)
            }
            else -> null // e.g. Incheon routes: no lookup service yet
        }?.takeIf { it.stations.size >= 2 }
    }

    /** Walks [path] keys into the response; a single result may come back as an object, not a list. */
    private fun items(body: String, vararg path: String): List<JsonObject> {
        var el: JsonElement? = json.parseToJsonElement(body)
        for (k in path) el = (el as? JsonObject)?.get(k)
        return when (el) {
            is JsonArray -> el.mapNotNull { it as? JsonObject }
            is JsonObject -> listOf(el)
            else -> emptyList()
        }
    }

    private fun JsonObject.str(key: String) = this[key]?.jsonPrimitive?.content.orEmpty()

    companion object {
        private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

        fun create(json: Json, apiKey: String, cacheDir: File, debug: Boolean): RouteShapeRepository {
            val client = OkHttpClient.Builder().apply {
                if (debug) addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactQueryParams("serviceKey")
                })
            }.build()
            fun retrofit(base: String) = Retrofit.Builder().baseUrl(base).client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
            return RouteShapeRepository(
                retrofit("http://ws.bus.go.kr/api/rest/busRouteInfo/").create(SeoulBusRouteApi::class.java),
                retrofit("https://apis.data.go.kr/6410000/busrouteservice/v2/").create(GyeonggiBusRouteApi::class.java),
                apiKey, cacheDir, json,
            )
        }

        /**
         * Cuts the ridden part out of a whole route: stops from boarding to alighting (matched by
         * stop id, else nearest), and the street path between them. Returns [leg] unchanged when
         * the stops cannot be placed in order.
         */
        fun sliceLeg(leg: Leg, shape: RouteShape): Leg {
            val st = shape.stations
            if (st.size < 2) return leg
            val i = st.indexOfFirst { it.id == leg.fromId }.takeIf { it >= 0 }
                ?: st.indices.minBy { Geo.distanceMeters(st[it].location, leg.from.location) }
            val after = (i + 1 until st.size)
            if (after.isEmpty()) return leg
            val j = after.firstOrNull { st[it].id == leg.toId }
                ?: after.minBy { Geo.distanceMeters(st[it].location, leg.to.location) }
            // A nearest-stop guess more than 400 m off means the route data does not fit this leg.
            if (Geo.distanceMeters(st[i].location, leg.from.location) > 400 ||
                Geo.distanceMeters(st[j].location, leg.to.location) > 400) return leg
            val stops = st.subList(i, j + 1).map { Stop(it.name, it.location) }

            val p = shape.path
            val path = if (p.size >= 2) {
                val a = p.indices.minBy { Geo.distanceMeters(p[it], stops.first().location) }
                val b = (a until p.size).minBy { Geo.distanceMeters(p[it], stops.last().location) }
                if (b > a) listOf(stops.first().location) + p.subList(a, b + 1) + stops.last().location else emptyList()
            } else emptyList()
            val geometry = path.ifEmpty { stops.map { it.location } }
            val meters = geometry.zipWithNext { x, y -> Geo.distanceMeters(x, y) }.sum().toInt()
            return leg.copy(stops = stops, path = path, distanceMeters = meters)
        }
    }
}
