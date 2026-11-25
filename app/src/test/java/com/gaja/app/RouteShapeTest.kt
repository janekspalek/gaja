package com.gaja.app

import com.gaja.app.data.remote.RouteShape
import com.gaja.app.data.remote.RouteShapeRepository
import com.gaja.app.data.remote.RouteStation
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Stop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteShapeTest {
    // Five stops heading east along one street, with path points every ~100 m.
    private val stations = (0..4).map { RouteStation("n$it", "Stop $it", 37.50, 127.00 + it * 0.005) }
    private val path = (0..20).map { LatLng(37.50, 127.00 + it * 0.001) }
    private val shape = RouteShape(stations, path)
    private val line = Line(Mode.BUS, "146", "146")

    private fun leg(fromId: String?, toId: String?, from: Int, to: Int) = Leg(
        Mode.BUS, line, Stop("A", stations[from].location), Stop("B", stations[to].location),
        listOf(Stop("A", stations[from].location), Stop("B", stations[to].location)), 0, 10,
        routeId = "100100025", fromId = fromId, toId = toId,
    )

    @Test fun slicesStopsAndPathByStopId() {
        val out = RouteShapeRepository.sliceLeg(leg("n1", "n3", 1, 3), shape)
        assertEquals(listOf("Stop 1", "Stop 2", "Stop 3"), out.stops.map { it.name })
        assertTrue(out.stopsKnown)
        // Path runs from stop 1 (lng 127.005) to stop 3 (127.015), not the whole route.
        assertEquals(127.005, out.path.first().lng, 1e-9)
        assertEquals(127.015, out.path.last().lng, 1e-9)
        assertTrue(out.distanceMeters in 800..1000)
    }

    @Test fun fallsBackToNearestStops() {
        val out = RouteShapeRepository.sliceLeg(leg(null, null, 0, 2), shape)
        assertEquals(3, out.stops.size)
    }

    @Test fun keepsLegWhenDataDoesNotFit() {
        val far = leg(null, null, 0, 2).copy(from = Stop("X", LatLng(37.60, 127.10)), to = Stop("Y", LatLng(37.61, 127.11)))
        assertEquals(far, RouteShapeRepository.sliceLeg(far, shape))
    }
}
