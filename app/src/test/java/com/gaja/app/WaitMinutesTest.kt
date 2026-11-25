package com.gaja.app

import com.gaja.app.domain.Departure
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop
import com.gaja.app.domain.sampleWaitMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaitMinutesTest {
    private val a = Stop("Gangnam", LatLng(37.4979, 127.0276))
    private val b = Stop("Samseong", LatLng(37.5088, 127.0631))
    private fun route(vararg legs: Leg) = Route("r", 20, 4000, legs.toList())
    private fun ride(key: String) = Leg(Mode.SUBWAY, Line(Mode.SUBWAY, key, key), a, b, listOf(a, b), 3000, 10)
    private val walk = Leg(Mode.WALK, null, a, a, listOf(a, a), 200, 3)

    @Test fun usesNearbyBoardWhenLineMatches() {
        val board = listOf(Departure(Line(Mode.SUBWAY, "2", "2"), "Samseong", "", 4, listOf(9)))
        assertEquals(4, sampleWaitMinutes(route(walk, ride("2")), board))
    }

    @Test fun fallsBackToStableGuess() {
        val w = sampleWaitMinutes(route(ride("9")), emptyList())!!
        assertTrue(w in 2..7)
        assertEquals(w, sampleWaitMinutes(route(ride("9")), emptyList()))
    }

    @Test fun walkOnlyHasNoWait() = assertNull(sampleWaitMinutes(route(walk), emptyList()))
}
