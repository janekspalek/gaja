package com.gaja.app

import com.gaja.app.data.PathParser
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Place
import com.gaja.app.domain.RouteTag
import com.gaja.app.domain.TransitError
import com.gaja.app.domain.TransitException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Runs the real parser on the mock files. When real API responses are saved into
 * assets/mock, these tests catch field-name mismatches.
 */
class PathParserTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true; explicitNulls = false }
    private val parser = PathParser(json)
    private fun mock(name: String) = File("src/main/assets/mock/$name").readText()

    private val gangnam = Place("gangnam", "강남역", location = LatLng(37.4979, 127.0276))
    private val coex = Place("coex", "코엑스몰", location = LatLng(37.5116, 127.0595))

    @Test fun parsesLocations() {
        val places = parser.parseLocations(mock("locations.json"))
        assertTrue(places.size >= 10)
        assertTrue(places.any { it.name == "코엑스몰" })
    }

    @Test fun parsesRoutesWithWalksAndTags() {
        val routes = parser.parseRoutes(mock("path_gangnam_coex_busnsub.json"), gangnam, coex)
        assertEquals(3, routes.size)
        val fastest = routes.first()
        assertEquals(18, fastest.totalMinutes)
        assertTrue(RouteTag.FASTEST in fastest.tags)
        val ride = fastest.transitLegs.single()
        assertEquals(Mode.SUBWAY, ride.mode)
        assertEquals("2", ride.line?.key)
        assertEquals(3, ride.stopCount)
        assertEquals(Mode.WALK, fastest.legs.last().mode) // 삼성 → COEX walk is implied
        assertEquals(18, fastest.legs.sumOf { it.minutes })
    }

    @Test fun recognisesLineNames() {
        assertEquals("신분당", PathParser.lineOf("신분당선").key)
        assertEquals("9", PathParser.lineOf("수도권9호선").key)
        assertEquals(Mode.BUS, PathParser.lineOf("146").mode)
    }

    @Test fun noDataBecomesNoRoute() {
        try {
            parser.parseRoutes(mock("error_nodata.json"), gangnam, coex); fail()
        } catch (e: TransitException) {
            assertEquals(TransitError.NoRoute, e.error)
        }
    }

    @Test fun gatewayQuotaXmlBecomesQuotaError() {
        val xml = "<OpenAPI_ServiceResponse><cmmMsgHeader><returnReasonCode>22</returnReasonCode></cmmMsgHeader></OpenAPI_ServiceResponse>"
        try {
            parser.parseRoutes(xml, gangnam, coex); fail()
        } catch (e: TransitException) {
            assertEquals(TransitError.QuotaExceeded, e.error)
        }
    }
}
