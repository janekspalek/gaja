package com.gaja.app.ui.trip

import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop
import java.time.LocalTime

/** One position in the simulated trip: a stop on a leg, with the time we reach it. */
data class TripStep(val legIndex: Int, val stopIndex: Int, val stop: Stop, val time: LocalTime)

/**
 * The routing API has no live vehicle data, so the trip is simulated: the rider
 * advances stop by stop, on a timer or with "Next".
 */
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

    fun minutesLeft(step: Int): Long =
        java.time.Duration.between(steps[step].time, arrival).toMinutes().coerceAtLeast(0)
}
