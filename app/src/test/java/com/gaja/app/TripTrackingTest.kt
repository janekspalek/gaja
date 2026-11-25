package com.gaja.app

import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop
import com.gaja.app.ui.trip.TripSimulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class TripTrackingTest {
    private val stops = (0..4).map { Stop("S$it", LatLng(37.50, 127.00 + it * 0.01)) } // ~880 m apart
    private val dest = LatLng(37.505, 127.04)
    private val sim = TripSimulation(route(), LocalTime.of(8, 0))

    private fun route(): Route {
        val ride = Leg(Mode.SUBWAY, Line(Mode.SUBWAY, "2", "2"), stops.first(), stops.last(), stops,
            minutes = 8, distanceMeters = 3500)
        val walk = Leg(Mode.WALK, null, stops.last(), Stop("Dest", dest), listOf(stops.last(), Stop("Dest", dest)),
            minutes = 6, distanceMeters = 500)
        return Route(id = "r", totalMinutes = 14, distanceMeters = 4000, legs = listOf(ride, walk))
    }

    @Test fun snapsToNearestStopAhead() {
        assertEquals(2, sim.stepFor(LatLng(37.5001, 127.0201), 0, dest))
    }

    @Test fun neverGoesBackwards() {
        assertEquals(3, sim.stepFor(stops[1].location, 3, dest))
    }

    @Test fun staysPutWhenFarFromStops() {
        assertEquals(1, sim.stepFor(LatLng(37.5, 127.015), 1, dest))
    }

    @Test fun arrivesNearDestination() {
        assertEquals(sim.lastIndex, sim.stepFor(LatLng(37.5051, 127.0401), 0, dest))
    }

    @Test fun locatesAnywhereOnTheTrip() {
        assertEquals(3, sim.locate(LatLng(37.5002, 127.0298), dest))
        assertEquals(0, sim.locate(LatLng(37.49, 126.99), dest))
        assertEquals(sim.lastIndex, sim.locate(dest, dest))
    }

    @Test fun detectsWhetherRiderIsNearRoute() {
        assertTrue(sim.isNearRoute(LatLng(37.505, 127.0)))
        assertFalse(sim.isNearRoute(LatLng(37.57, 126.97)))
    }

    @Test fun alertsOneStopBeforeGettingOff() {
        // Steps: S0..S3 on the ride, then the walk from S4, then arrival.
        assertEquals(null, sim.alertFor(2, "Dest"))
        val a = sim.alertFor(3, "Dest")!!
        assertEquals("getoff-0", a.key)
        assertEquals("S4 · Line 2", a.text)
        assertEquals(null, sim.alertFor(4, "Dest"))
        assertEquals("arrived", sim.alertFor(sim.lastIndex, "Dest")!!.key)
    }

    @Test fun legWithOnlyEndsAlertsByDistance() {
        val a = Stop("A", LatLng(37.50, 127.00)); val b = Stop("B", LatLng(37.50, 127.05))
        val ride = Leg(Mode.BUS, Line(Mode.BUS, "472", "472"), a, b, listOf(a, b), minutes = 20, distanceMeters = 4500)
        val walk = Leg(Mode.WALK, null, b, Stop("D", dest), listOf(b, Stop("D", dest)), minutes = 3, distanceMeters = 200)
        val s = TripSimulation(Route("r2", 23, 4700, listOf(ride, walk)), LocalTime.of(8, 0))
        assertEquals(null, s.alertFor(0, "D"))                          // simulation: no position
        assertEquals(null, s.alertFor(0, "D", a.location))              // just boarded
        assertEquals("getoff-0", s.alertFor(0, "D", LatLng(37.50, 127.046))!!.key) // ~350 m out
    }
}
