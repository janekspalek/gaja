package com.gaja.app

import com.gaja.app.domain.LatLng
import com.gaja.app.map.Curve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveTest {
    private val corner = listOf(LatLng(37.50, 127.00), LatLng(37.50, 127.02), LatLng(37.52, 127.02))

    @Test fun passesThroughEveryStationAndKeepsTheEnds() {
        val out = Curve.smooth(corner, steps = 8)
        assertEquals(corner.first(), out.first())
        assertEquals(corner.last(), out.last())
        corner.forEach { assertTrue("missing $it", it in out) }
        assertEquals((corner.size - 1) * 8 + 1, out.size)
    }

    @Test fun aStraightLineStaysStraight() {
        val line = listOf(LatLng(37.50, 127.00), LatLng(37.51, 127.01), LatLng(37.52, 127.02), LatLng(37.53, 127.03))
        Curve.smooth(line).forEach { assertEquals(it.lng - 127.0, it.lat - 37.50, 1e-9) }
    }

    @Test fun aCornerIsRoundedButStaysNearTheStations() {
        val out = Curve.smooth(corner)
        // Passing through the corner station, the line swings slightly wide of it: it arrives from
        // just south of the first leg (heading into the turn) and leaves just east of the second.
        assertTrue(out.any { it.lat < 37.50 && it.lng < 127.02 })
        assertTrue(out.any { it.lng > 127.02 && it.lat > 37.50 })
        // ...but only slightly: never more than a few hundred metres off the stations' own box.
        assertTrue(out.all { it.lat in 37.498..37.522 && it.lng in 126.998..127.022 })
    }

    @Test fun shortOrRepeatedInputIsLeftAlone() {
        val two = listOf(LatLng(37.5, 127.0), LatLng(37.6, 127.1))
        assertEquals(two, Curve.smooth(two))
        assertEquals(two, Curve.smooth(listOf(two[0], two[0], two[1])))
    }
}
