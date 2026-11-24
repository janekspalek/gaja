package com.gaja.app.domain

/** A WGS84 coordinate. */
data class LatLng(val lat: Double, val lng: Double)

data class Place(
    val id: String,
    val name: String,
    val address: String = "",
    val location: LatLng,
)

data class Stop(val name: String, val location: LatLng)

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
