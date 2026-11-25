package com.gaja.app

import com.gaja.app.data.PathParser
import com.gaja.app.domain.BusType
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop
import org.junit.Assert.assertEquals
import org.junit.Test

class FareTest {
    @Test fun classifiesBuses() {
        assertEquals(BusType.SEOUL_CITY, BusType.of("146", "100100023"))
        assertEquals(BusType.SEOUL_CITY, BusType.of("3412", "100100500"))
        assertEquals(BusType.SEOUL_EXPRESS, BusType.of("9401", "100100400"))
        assertEquals(BusType.SEOUL_VILLAGE, BusType.of("강남01", "120900001"))
        assertEquals(BusType.NIGHT, BusType.of("N26", "100100600"))
        assertEquals(BusType.METRO_EXPRESS, BusType.of("M5107", "234000875"))
        assertEquals(BusType.GYEONGGI_EXPRESS, BusType.of("P9601퇴양주", "233000372"))
        assertEquals(BusType.GYEONGGI_EXPRESS, BusType.of("1550-1", "234000016"))
        assertEquals(BusType.GYEONGGI_CITY, BusType.of("11-3", "234000100"))
        assertEquals(BusType.GYEONGGI_CITY, BusType.of("6800", "234000200"))
        // Mock data has no route IDs: treat as Seoul.
        assertEquals(BusType.SEOUL_CITY, BusType.of("146", ""))
    }

    @Test fun parserCleansLabels() {
        assertEquals("P9601", PathParser.lineOf("P9601퇴양주", "233000372").label)
        assertEquals("Gangnam 01", PathParser.lineOf("강남01").label) // village bus, romanized
        assertEquals(Mode.SUBWAY, PathParser.lineOf("2호선").mode)
    }

    private val a = Stop("A", LatLng(37.50, 127.02))
    private val b = Stop("B", LatLng(37.51, 127.06))
    private fun bus(name: String, id: String, m: Int) = PathParser.lineOf(name, id).let { Leg(Mode.BUS, it, a, b, listOf(a, b), m, 10) }
    private fun subway(m: Int) = PathParser.lineOf("2호선").let { Leg(Mode.SUBWAY, it, a, b, listOf(a, b), m, 10) }
    private fun fare(vararg legs: Leg) = Route("r", 30, 0, legs.toList()).estimatedFareWon

    @Test fun fares() {
        assertEquals(1500, fare(bus("146", "100100023", 4000)))
        assertEquals(1550, fare(bus("146", "100100023", 2000), subway(3000)))
        assertEquals(3200, fare(bus("P9601퇴양주", "233000372", 3700)))
        // Express trips get 30 km before the distance surcharge; regular trips 10 km.
        assertEquals(3000, fare(bus("9401", "100100400", 25000)))
        assertEquals(1500 + 300, fare(bus("146", "100100023", 25000)))
        assertEquals(3300, fare(bus("M5107", "234000875", 20000), bus("P9601", "233000372", 12000)))
    }
}
