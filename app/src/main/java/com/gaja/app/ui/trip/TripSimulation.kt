package com.gaja.app.ui.trip

import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop
import java.time.LocalTime

data class TripAlert(val key: String, val title: String, val text: String)

/** One position in the simulated trip: a stop on a leg, with the time we reach it. */
data class TripStep(val legIndex: Int, val stopIndex: Int, val stop: Stop, val time: LocalTime)

/**
 * The trip as a list of stops with scheduled times. The rider advances either
 * from GPS fixes ([stepFor]) or, without a usable fix, on a timer.
 */
private const val ARRIVE_METERS = 60.0
private const val SNAP_METERS = 400.0
private const val NEAR_ROUTE_METERS = 1_500.0
private const val LOOKAHEAD = 8
private const val GET_OFF_ALERT_METERS = 500.0

class TripSimulation(val route: Route, start: LocalTime) {
    val steps: List<TripStep>
    val arrival: LocalTime = start.plusMinutes(route.totalMinutes.toLong())

    init {
        var t = start
        val list = mutableListOf<TripStep>()
        route.legs.forEachIndexed { li, leg ->
            if (leg.mode == Mode.WALK) {
                list += TripStep(li, 0, leg.from, t)
                t = t.plusMinutes(leg.minutes.toLong())
            } else {
                val per = leg.minutes.toDouble() / leg.stopCount.coerceAtLeast(1)
                leg.stops.dropLast(1).forEachIndexed { si, stop ->
                    list += TripStep(li, si, stop, t.plusSeconds((per * si * 60).toLong()))
                }
                t = t.plusMinutes(leg.minutes.toLong())
            }
        }
        val last = route.legs.last()
        list += TripStep(route.legs.lastIndex, last.stops.lastIndex, last.to, arrival)
        steps = list
    }

    val lastIndex get() = steps.lastIndex

    fun leg(step: Int): Leg = route.legs[steps[step].legIndex]

    fun isArrived(step: Int) = step >= lastIndex

    /**
     * Where a GPS fix puts the rider: the stop nearest to [pos] among the next few
     * steps, never going backwards. Returns [from] when nothing is close enough
     * (GPS noise, tunnels), and the last step once at the destination.
     */
    fun stepFor(pos: LatLng, from: Int, destination: LatLng): Int {
        if (Geo.distanceMeters(pos, destination) <= ARRIVE_METERS) return lastIndex
        var best = from
        var bestDist = Double.MAX_VALUE
        for (i in from..minOf(lastIndex - 1, from + LOOKAHEAD)) {
            val d = Geo.distanceMeters(pos, steps[i].stop.location)
            if (d < bestDist) { bestDist = d; best = i }
        }
        return if (bestDist <= SNAP_METERS) best else from
    }

    /** The step nearest to [pos] anywhere on the trip, for the first fix after simulating or starting. */
    fun locate(pos: LatLng, destination: LatLng): Int {
        if (Geo.distanceMeters(pos, destination) <= ARRIVE_METERS) return lastIndex
        return (0 until lastIndex).minBy { Geo.distanceMeters(pos, steps[it].stop.location) }
    }

    /** True when [pos] is close enough to some stop of the trip to track it live. */
    fun isNearRoute(pos: LatLng): Boolean =
        steps.any { Geo.distanceMeters(pos, it.stop.location) <= NEAR_ROUTE_METERS }

    /**
     * The alert due at [step], if any: one stop before each place to get off, and
     * on arrival. When a leg lists only its two ends, "one stop before" is unknowable,
     * so the alert waits for a GPS fix [pos] near the stop instead.
     * [TripAlert.key] is stable so each alert fires once.
     */
    fun alertFor(step: Int, destinationName: String, pos: LatLng? = null): TripAlert? {
        if (isArrived(step)) return TripAlert("arrived", "You've arrived", destinationName)
        val cur = steps[step]
        val leg = leg(step)
        if (leg.mode == Mode.WALK) return null
        val due = if (leg.stopsKnown) leg.stopCount - cur.stopIndex == 1
            else pos != null && Geo.distanceMeters(pos, leg.to.location) <= GET_OFF_ALERT_METERS
        if (!due) return null
        val line = leg.line?.label?.let { if (leg.mode == Mode.SUBWAY && it.length == 1) "Line $it" else it }
        return TripAlert("getoff-${cur.legIndex}", "Get off at the next stop", listOfNotNull(leg.to.name, line).joinToString(" · "))
    }

    fun minutesLeft(step: Int): Long =
        java.time.Duration.between(steps[step].time, arrival).toMinutes().coerceAtLeast(0)
}
