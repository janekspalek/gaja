package com.gaja.app

import com.gaja.app.data.PathParser
import com.gaja.app.data.SubwayNetwork
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Stop
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class SubwayNetworkTest {
    private val net = SubwayNetwork.load(File("src/main/assets/subway/stations.json").readText(), Json { ignoreUnknownKeys = true })

    private fun leg(line: String, fromId: String, from: String, toId: String, to: String) = Leg(
        Mode.SUBWAY, PathParser.lineOf("${line}호선"), Stop(from, LatLng(0.0, 0.0)), Stop(to, LatLng(0.0, 0.0)),
        listOf(Stop(from, LatLng(0.0, 0.0)), Stop(to, LatLng(0.0, 0.0))), 0, 10, fromId = fromId, toId = toId,
    )

    private fun names(l: Leg) = net.fill(l).stops.map { it.name }

    @Test fun fillsStationsById() =
        assertEquals(listOf("강남", "역삼", "선릉", "삼성"), names(leg("2", "02220", "강남역", "02190", "삼성역")))

    @Test fun line2LoopWrapsAroundCityHall() =
        assertEquals(listOf("충정로", "시청", "을지로입구"), names(leg("2", "02430", "충정로역", "02020", "을지로입구역")))

    @Test fun followsBranches() =
        assertEquals(listOf("신도림", "도림천", "양천구청", "신정네거리", "까치산"), names(leg("2", "02340", "신도림역", "02000", "까치산역")))

    @Test fun fourDigitCodes() {
        val stops = names(leg("5", "25270", "여의도역", "25340", "광화문역"))
        assertEquals(8, stops.size) // 7 hops, as the routing API reports
        assertEquals("여의나루", stops[1])
    }

    @Test fun macheonBranch() =
        assertEquals(listOf("강동", "둔촌동", "올림픽공원"), names(leg("5", "25490", "강동역", "25560", "올림픽공원역")))

    @Test fun fallsBackToNames() =
        assertEquals(listOf("강남", "역삼"), names(leg("2", "", "강남역", "", "역삼역")))
}
