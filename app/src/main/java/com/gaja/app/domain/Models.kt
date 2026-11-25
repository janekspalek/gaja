package com.gaja.app.domain

import kotlinx.serialization.Serializable

/** A WGS84 coordinate. */
@Serializable
data class LatLng(val lat: Double, val lng: Double)

@Serializable
data class Place(
    val id: String,
    val name: String,
    val address: String = "",
    val location: LatLng,
)

data class Stop(val name: String, val location: LatLng)

@Serializable
enum class Mode { WALK, SUBWAY, BUS }

/** One line in the official colour scheme. [key] is "2", "신분당", "146"... [bus] is set for buses. */
data class Line(val mode: Mode, val key: String, val label: String, val bus: BusType? = null)

/**
 * Bus fare classes, adult T-money card fares. Seoul: city 1,500, village 1,200, night 2,500,
 * red express 3,000 (Aug 2023). Gyeonggi: city 1,650, red express 3,200 (Oct 2025).
 * [baseKm] is the distance covered by the base fare before the 100-won-per-5-km surcharge.
 */
enum class BusType(val baseFareWon: Int, val baseKm: Double) {
    SEOUL_CITY(1500, 10.0),
    SEOUL_VILLAGE(1200, 10.0),
    NIGHT(2500, 10.0),
    SEOUL_EXPRESS(3000, 30.0),
    GYEONGGI_CITY(1650, 10.0),
    GYEONGGI_EXPRESS(3200, 30.0),
    METRO_EXPRESS(3000, 30.0), // M buses
    ;

    val isExpress get() = baseKm > 10.0

    companion object {
        /**
         * Classifies a bus from its route name ("146", "강남01", "N26", "M5107", "P9601퇴양주") and
         * route ID (Seoul IDs start with 1, Gyeonggi with 2).
         */
        fun of(routeNm: String, routeId: String?): BusType {
            val name = routeNm.trim()
            val gyeonggi = routeId?.startsWith("2") == true
            val number = Regex("^[A-Z]?(\\d+)").find(name)?.groupValues?.get(1).orEmpty()
            return when {
                Regex("^[가-힣]+\\d{1,2}(-\\d+)?$").matches(name) -> SEOUL_VILLAGE
                name.startsWith("N") -> NIGHT
                name.startsWith("M") -> METRO_EXPRESS
                name.startsWith("P") -> GYEONGGI_EXPRESS
                number.length == 4 && gyeonggi && number[0] in "134589" -> GYEONGGI_EXPRESS
                number.length == 4 && !gyeonggi && number[0] == '9' -> SEOUL_EXPRESS
                gyeonggi -> GYEONGGI_CITY
                else -> SEOUL_CITY
            }
        }
    }
}

data class Leg(
    val mode: Mode,
    val line: Line?,          // null for walking legs
    val from: Stop,
    val to: Stop,
    /** Every stop on the leg including [from] and [to]. Walking legs have just the two ends. */
    val stops: List<Stop>,
    val distanceMeters: Int,
    val minutes: Int,
    /** Live API ids: the bus route and the boarding / alighting stop nodes. */
    val routeId: String? = null,
    val fromId: String? = null,
    val toId: String? = null,
    /** Street geometry of the ride when known; otherwise the map joins [stops]. */
    val path: List<LatLng> = emptyList(),
) {
    val drawPath: List<LatLng> get() = path.ifEmpty { stops.map { it.location } }
    val stopCount: Int get() = (stops.size - 1).coerceAtLeast(0)
    /** False when only the boarding and alighting stops are known (the live API omits the rest). */
    val stopsKnown: Boolean get() = stops.size > 2
}

enum class RouteTag { FASTEST, FEWEST_TRANSFERS, LEAST_WALKING }

data class Route(
    val id: String,
    val totalMinutes: Int,
    val distanceMeters: Int,
    val legs: List<Leg>,
    val tags: Set<RouteTag> = emptySet(),
) {
    val transitLegs: List<Leg> get() = legs.filter { it.mode != Mode.WALK }
    val transfers: Int get() = (transitLegs.size - 1).coerceAtLeast(0)
    val walkMinutes: Int get() = legs.filter { it.mode == Mode.WALK }.sumOf { it.minutes }

    /**
     * Estimated adult T-money fare in won under the capital area's integrated transfer system: the
     * highest base fare of the vehicles used (subway 1,550; buses by [BusType]), plus 100 won for
     * every started 5 km of ride distance beyond the base distance (10 km, or 30 km when a red
     * express bus is part of the trip). Walking is free and does not count.
     */
    val estimatedFareWon: Int get() {
        if (transitLegs.isEmpty()) return 0
        val buses = transitLegs.mapNotNull { if (it.mode == Mode.BUS) it.line?.bus ?: BusType.SEOUL_CITY else null }
        val base = maxOf(buses.maxOfOrNull { it.baseFareWon } ?: 0, if (transitLegs.any { it.mode == Mode.SUBWAY }) 1550 else 0)
        val baseKm = if (buses.any { it.isExpress }) 30.0 else 10.0
        val rideKm = transitLegs.sumOf { it.distanceMeters } / 1000.0
        val extra = if (rideKm <= baseKm) 0 else kotlin.math.ceil((rideKm - baseKm) / 5.0).toInt() * 100
        return base + extra
    }
}

/** Which of the three path operations to call. */
enum class RoutePreference { BEST, SUBWAY, BUS }

/** Sample departure for the Explore "Nearby" panel (mock only; the routing API has no live data). */
data class Departure(
    val line: Line,
    val headsign: String,
    val detail: String,
    val minutes: Int,
    val nextMinutes: List<Int>,
)

sealed interface TransitError {
    data object NoRoute : TransitError
    data object OutsideSeoul : TransitError
    data object Offline : TransitError
    data object QuotaExceeded : TransitError
    data class Unknown(val message: String) : TransitError
}

class TransitException(val error: TransitError) : Exception(error.toString())

// ---- Stations (sample data: the routing API has no station details or live arrivals) ----

enum class Crowding { QUIET, MODERATE, BUSY }

enum class Facility { ELEVATOR, RESTROOM, LOCKERS, WIFI }

data class StationExit(val number: String, val location: LatLng, val landmark: String)

data class StationDeparture(
    val line: Line,
    val headsign: String,
    val direction: String,
    val crowding: Crowding,
    val minutes: Int,
    val nextMinutes: List<Int>,
)

data class Station(
    val id: String,
    val name: String,
    val nameKo: String,
    /** "Station 222 · D07" */
    val code: String,
    val lines: List<Line>,
    val location: LatLng,
    val exits: List<StationExit>,
    val facilities: List<Facility>,
    val departures: List<StationDeparture>,
) {
    fun asPlace() = Place("station_$id", "$name Stn.", nameKo, location)
}

// ---- Saved places ----

@Serializable
enum class SavedKind { HOME, WORK, FAVORITE, STATION }

@Serializable
data class SavedPlace(
    val id: String,
    val kind: SavedKind,
    /** Shown name; the user can rename favourites. */
    val label: String,
    val place: Place,
    /** Set for saved stations so the row opens the Station screen. */
    val stationId: String? = null,
)

// ---- Rides (trips the user started; feeds the Tickets tab) ----

@Serializable
data class RideLine(val mode: Mode, val key: String)

@Serializable
data class Ride(
    val id: String,
    val startedAtMillis: Long,
    val from: String,
    val to: String,
    val minutes: Int,
    val fareWon: Int,
    val lines: List<RideLine>,
)

/**
 * Minutes until the first vehicle of [route] leaves (sample: the routing API has no live data).
 * Uses the Nearby board when it has the same line, otherwise a stable 2–7 minute guess.
 */
fun sampleWaitMinutes(route: Route, nearby: List<Departure>): Int? {
    val first = route.transitLegs.firstOrNull() ?: return null
    val line = first.line ?: return null
    nearby.firstOrNull { it.line.key == line.key }?.let { return it.minutes.coerceAtLeast(1) }
    return Math.floorMod((line.key + first.from.name).hashCode(), 6) + 2
}
