package com.gaja.app.data

import com.gaja.app.data.remote.ApiEnvelope
import com.gaja.app.data.remote.LocationDto
import com.gaja.app.data.remote.PathItemDto
import com.gaja.app.data.remote.PathLegDto
import com.gaja.app.data.remote.itemsOf
import com.gaja.app.domain.BusType
import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Place
import com.gaja.app.domain.Route
import com.gaja.app.domain.RouteTag
import com.gaja.app.domain.Stop
import com.gaja.app.domain.TransitError
import com.gaja.app.domain.TransitException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Turns raw API JSON (live or mock) into domain objects.
 * Mock and remote repositories both go through here, so the mock exercises the real code path.
 */
class PathParser(private val json: Json) {

    fun parseLocations(raw: String): List<Place> {
        val envelope = decodeEnvelope(raw)
        return itemsOf(envelope.msgBody).mapNotNull { el ->
            val dto = json.decodeFromJsonElement(LocationDto.serializer(), el)
            val lat = dto.gpsY.toDoubleOrNull() ?: return@mapNotNull null
            val lng = dto.gpsX.toDoubleOrNull() ?: return@mapNotNull null
            Place(id = dto.poiId, name = dto.poiNm, address = dto.addr.orEmpty(), location = LatLng(lat, lng))
        }
    }

    fun parseRoutes(raw: String, origin: Place, destination: Place): List<Route> {
        val envelope = decodeEnvelope(raw)
        val items = itemsOf(envelope.msgBody)
        if (items.isEmpty()) throw TransitException(TransitError.NoRoute)
        val routes = items.mapIndexed { i, el ->
            toRoute("r$i", json.decodeFromJsonElement(PathItemDto.serializer(), el), origin, destination)
        }
        return tag(routes.sortedBy { it.totalMinutes })
    }

    private fun decodeEnvelope(raw: String): ApiEnvelope {
        val trimmed = raw.trimStart()
        // data.go.kr gateway errors (bad key, quota) come back as XML even when JSON is asked for.
        if (trimmed.startsWith("<")) throw TransitException(gatewayError(trimmed))
        val envelope = json.decodeFromString(ApiEnvelope.serializer(), raw)
        when (envelope.msgHeader.headerCd) {
            "0", "" -> Unit
            "4" -> throw TransitException(TransitError.NoRoute) // 결과가 없습니다
            "22" -> throw TransitException(TransitError.QuotaExceeded)
            else -> throw TransitException(TransitError.Unknown(envelope.msgHeader.headerMsg))
        }
        return envelope
    }

    private fun gatewayError(xml: String): TransitError = when {
        "LIMITED_NUMBER_OF_SERVICE_REQUESTS" in xml || "<returnReasonCode>22<" in xml -> TransitError.QuotaExceeded
        "NODATA" in xml -> TransitError.NoRoute
        else -> TransitError.Unknown(Regex("<returnAuthMsg>(.*?)</returnAuthMsg>").find(xml)?.groupValues?.get(1) ?: "Service error")
    }

    private fun toRoute(id: String, item: PathItemDto, origin: Place, destination: Place): Route {
        val rides = when (val pl = item.pathList) {
            is JsonArray -> pl.map { decodeLeg(it) }
            is JsonObject -> listOf(decodeLeg(pl))
            else -> emptyList()
        }
        val legs = mutableListOf<Leg>()
        var here = Stop(origin.name, origin.location)
        for (ride in rides) {
            val board = Stop(ride.fname, LatLng(ride.fy.toDouble(), ride.fx.toDouble()))
            val alight = Stop(ride.tname, LatLng(ride.ty.toDouble(), ride.tx.toDouble()))
            walk(here, board)?.let(legs::add)
            val stops = ride.stops?.map { Stop(it.name, LatLng(it.y.toDouble(), it.x.toDouble())) }
                ?.takeIf { it.size >= 2 } ?: listOf(board, alight)
            val line = lineOf(ride.routeNm, ride.routeId)
            legs += Leg(line.mode, line, board, alight, stops, pathLength(stops).toInt(), minutes = 0,
                routeId = ride.routeId, fromId = ride.fid, toId = ride.tid)
            here = alight
        }
        walk(here, Stop(destination.name, destination.location))?.let(legs::add)

        val total = item.time.toIntOrNull() ?: 0
        return Route(id, total, item.distance.toIntOrNull() ?: 0, distributeMinutes(legs, total))
    }

    private fun decodeLeg(el: JsonElement) = json.decodeFromJsonElement(PathLegDto.serializer(), el)

    /** The API only lists rides; walks between them are implied. Skip walks under 40 m. */
    private fun walk(from: Stop, to: Stop): Leg? {
        val m = Geo.distanceMeters(from.location, to.location)
        if (m < 40) return null
        return Leg(Mode.WALK, null, from, to, listOf(from, to), m.toInt(), Geo.walkMinutes(m))
    }

    /** The API gives one total time; split what is left after walking across rides by distance. */
    private fun distributeMinutes(legs: List<Leg>, total: Int): List<Leg> {
        val rides = legs.filter { it.mode != Mode.WALK }
        if (rides.isEmpty()) return legs
        val walking = legs.filter { it.mode == Mode.WALK }.sumOf { it.minutes }
        val rideBudget = (total - walking).coerceAtLeast(rides.size * 2)
        val rideDistance = rides.sumOf { it.distanceMeters }.coerceAtLeast(1)
        var left = rideBudget
        return legs.map { leg ->
            if (leg.mode == Mode.WALK) leg else {
                val isLast = leg === rides.last()
                val m = if (isLast) left else (rideBudget * leg.distanceMeters / rideDistance).coerceAtLeast(1)
                left -= m
                leg.copy(minutes = m.coerceAtLeast(1))
            }
        }
    }

    private fun pathLength(stops: List<Stop>) =
        stops.zipWithNext { a, b -> Geo.distanceMeters(a.location, b.location) }.sum()

    private fun tag(routes: List<Route>): List<Route> {
        if (routes.isEmpty()) return routes
        val fastest = routes.minBy { it.totalMinutes }.id
        val fewest = routes.minBy { it.transfers }.takeIf { r -> routes.count { it.transfers == r.transfers } == 1 }?.id
        val leastWalk = routes.minBy { it.walkMinutes }.takeIf { r -> routes.count { it.walkMinutes == r.walkMinutes } == 1 }?.id
        return routes.map { r ->
            r.copy(tags = buildSet {
                if (r.id == fastest) add(RouteTag.FASTEST)
                if (r.id == fewest && r.id != fastest) add(RouteTag.FEWEST_TRANSFERS)
                if (r.id == leastWalk && r.id != fastest) add(RouteTag.LEAST_WALKING)
            })
        }
    }

    companion object {
        private val lineAliases = mapOf("분당" to "수인분당", "수인" to "수인분당", "경의" to "경의중앙", "중앙" to "경의중앙")
        private val subwayNames = listOf("신분당", "수인분당", "경의중앙", "공항철도", "경춘", "경강", "서해", "우이신설", "신림")
        /** English line names, as on Seoul's English subway map. */
        val subwayLabels = mapOf(
            "신분당" to "Shinbundang", "수인분당" to "Suin-Bundang", "경의중앙" to "Gyeongui-Jungang", "공항철도" to "AREX",
            "경춘" to "Gyeongchun", "경강" to "Gyeonggang", "서해" to "Seohae", "우이신설" to "Ui-Sinseol", "신림" to "Sillim",
        )

        /** "2호선", "수도권2호선", "신분당선" → subway line; anything else → bus number. */
        fun lineOf(routeNm: String, routeId: String? = null): Line {
            val name = routeNm.removePrefix("수도권").trim()
            subwayNames.firstOrNull { name.startsWith(it) }?.let { return Line(Mode.SUBWAY, it, subwayLabels.getValue(it)) }
            // Older names the API still uses for merged lines: "분당선", "수인선", "경의선", "중앙선".
            if (name.endsWith("선")) lineAliases.entries.firstOrNull { name.startsWith(it.key) }?.let {
                return Line(Mode.SUBWAY, it.value, subwayLabels.getValue(it.value))
            }
            Regex("^(\\d)호선").find(name)?.let {
                val n = it.groupValues[1]
                return Line(Mode.SUBWAY, n, n)
            }
            // "P9601퇴양주" (evening run to Yangju) shows as "P9601"; "강남01" keeps its district name, romanized.
            val label = if (name.firstOrNull()?.isLetterOrDigit() == true && name.first() !in '가'..'힣')
                name.replace(Regex("[가-힣]+$"), "").ifBlank { name } else PlaceNames.romanizeWords(name)
            return Line(Mode.BUS, name, label, BusType.of(name, routeId))
        }
    }
}
