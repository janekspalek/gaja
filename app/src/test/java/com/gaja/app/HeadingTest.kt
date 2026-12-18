package com.gaja.app

import com.gaja.app.map.Heading
import org.junit.Assert.assertEquals
import org.junit.Test

class HeadingTest {
    @Test fun normalizeWrapsIntoOneTurn() {
        assertEquals(350f, Heading.normalize(-10f), 0.001f)
        assertEquals(10f, Heading.normalize(370f), 0.001f)
        assertEquals(0f, Heading.normalize(360f), 0.001f)
    }

    @Test fun deltaTakesTheShortWayRoundNorth() {
        assertEquals(20f, Heading.delta(350f, 10f), 0.001f)
        assertEquals(-20f, Heading.delta(10f, 350f), 0.001f)
        assertEquals(90f, Heading.delta(0f, 90f), 0.001f)
        assertEquals(180f, Heading.delta(0f, 180f), 0.001f)
    }

    @Test fun smoothingMovesAPartOfTheWayAcrossNorth() {
        assertEquals(0f, Heading.smooth(350f, 10f, 0.5f), 0.001f)
        assertEquals(355f, Heading.smooth(350f, 10f, 0.25f), 0.001f)
        assertEquals(40f, Heading.smooth(0f, 40f, 1f), 0.001f)
    }

    @Test fun beamFollowsTheHeadingMinusTheMapRotation() {
        assertEquals(0f, Heading.onScreen(90f, 90f), 0.001f)   // map turned to the way you face: beam points up
        assertEquals(20f, Heading.onScreen(10f, 350f), 0.001f)
        assertEquals(90f, Heading.onScreen(90f, 0f), 0.001f)   // north-up map: beam points east
    }
}
