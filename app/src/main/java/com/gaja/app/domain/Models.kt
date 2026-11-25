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

/** One line in the official colour scheme. [key] is "2", "신분당", "146"... */
data class Line(val mode: Mode, val key: String, val label: String)

data class Leg(
    val mode: Mode,
    val line: Line?,          // null for walking legs
    val from: Stop,
    val to: Stop,
    /** Every stop on the leg including [from] and [to]. Walking legs have just the two ends. */
    val stops: List<Stop>,
    val distanceMeters: Int,
    val minutes: Int,
) {
    val stopCount: Int get() = (stops.size - 1).coerceAtLeast(0)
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
     * Estimated adult T-money fare in won under Seoul's integrated transfer system: the highest
     * base fare of the modes used (subway 1,550, city bus 1,500), plus 100 won for every started
     * 5 km of ride distance beyond the first 10 km. Walking is free and does not count.
     */
    val estimatedFareWon: Int get() {
        if (transitLegs.isEmpty()) return 0
        val base = if (transitLegs.any { it.mode == Mode.SUBWAY }) 1550 else 1500
        val rideKm = transitLegs.sumOf { it.distanceMeters } / 1000.0
        val extra = if (rideKm <= 10.0) 0 else kotlin.math.ceil((rideKm - 10.0) / 5.0).toInt() * 100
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
