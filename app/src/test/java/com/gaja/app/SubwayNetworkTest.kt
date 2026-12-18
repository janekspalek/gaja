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
        Mode.SUBWAY, PathParser.lineOf(if (line.length == 1) "${line}호선" else line), Stop(from, LatLng(0.0, 0.0)), Stop(to, LatLng(0.0, 0.0)),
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

    @Test fun line9() {
        val stops = names(leg("9", "", "여의도역", "", "종합운동장역"))
        assertEquals(16, stops.size) // 15 hops on the local line
        assertEquals(listOf("여의도", "샛강"), stops.take(2))
        assertEquals("종합운동장", stops.last())
    }

    @Test fun shinbundangMatchesNamesWithoutTheParenthetical() =
        assertEquals(listOf("강남", "양재", "양재시민의숲", "청계산입구", "판교"), names(leg("신분당선", "", "강남역", "", "판교역")))

    @Test fun airportRailroad() =
        assertEquals(listOf("서울", "공덕", "홍대입구"), names(leg("공항철도", "", "서울역", "", "홍대입구역")))

    @Test fun line1BeyondSeoulStation() {
        val stops = names(leg("1", "", "서울역", "", "수원역"))
        assertEquals(listOf("서울", "남영", "용산"), stops.take(3))
        assertEquals(listOf("화서", "수원"), stops.takeLast(2))
        assertEquals(true, "금정" in stops && "구로" in stops)
    }

    @Test fun line1GyeonginBranchAndNorth() {
        assertEquals(listOf("구로", "구일", "개봉"), names(leg("1", "", "구로역", "", "개봉역")))
        assertEquals(listOf("종로5가", "동대문", "동묘앞", "신설동", "제기동", "청량리", "회기"),
            names(leg("1", "", "종로5가역", "", "회기역")))
    }

    @Test fun line4ToAnsan() {
        val stops = names(leg("4", "", "사당역", "", "금정역"))
        assertEquals(listOf("사당", "남태령", "선바위"), stops.take(3))
        assertEquals(listOf("범계", "금정"), stops.takeLast(2))
    }

    @Test fun suinBundang() {
        assertEquals(listOf("선릉", "선정릉", "강남구청", "압구정로데오"), names(leg("수인분당선", "", "선릉역", "", "압구정로데오역")))
        assertEquals(listOf("야탑", "이매", "서현"), names(leg("분당선", "", "야탑역", "", "서현역")))
    }

    @Test fun gyeonguiJungangThroughYongsan() =
        assertEquals(listOf("공덕", "효창공원앞", "용산", "이촌"), names(leg("경의중앙선", "", "공덕역", "", "이촌역")))

    @Test fun seohaeAndGyeonggangAreSubway() {
        assertEquals("서해", PathParser.lineOf("서해선").key)
        assertEquals(listOf("판교", "성남", "이매"), names(leg("경강선", "", "판교역", "", "이매역")))
    }

    @Test fun searchesStationsInEnglish() {
        val gangnam = net.searchEnglish("gangnam")
        assertEquals("Gangnam Station", gangnam.first().name)
        assertEquals("Line 2 · Shinbundang", gangnam.first().address)
        assertEquals("강남역", gangnam.first().local)
        assertEquals("Seoul Station", net.searchEnglish("Seoul Station").first().name)
        assertEquals("Hongik Univ. Station", net.searchEnglish("hongik").first().name)
    }

    @Test fun englishNamesForTranslation() {
        assertEquals("City Hall", net.englishNames["시청"])
        assertEquals("Euljiro 1-ga", net.englishNames["을지로입구"])
    }

    @Test fun stationGroupsItsLines() {
        val s = net.station("강남역")!!
        assertEquals("Gangnam", s.name)
        assertEquals(listOf("2", "신분당"), s.lines)
    }

    @Test fun directionsGiveNextStationAndLineEnd() {
        val s = net.station("강남")!!
        // Line 2 is a loop: no end either way.
        assertEquals(setOf("Yeoksam", "Seoul Nat'l Univ. of Education"), s.directions.getValue("2").map { it.next }.toSet())
        assertEquals(listOf(null, null), s.directions.getValue("2").map { it.end })
        val shin = s.directions.getValue("신분당").associate { it.next to it.end }
        assertEquals("Gwanggyo", shin["Yangjae"])
        assertEquals("Sinsa", shin["Sinnonhyeon"])
    }

    @Test fun directionsNameTheStationAfterAndTheHeading() {
        val s = net.station("강남")!!
        // Line 2's loop: codes rise clockwise, so Gyodae (223) is the outer circle and Yeoksam (221) the inner.
        val loop = s.directions.getValue("2").associateBy { it.next }
        assertEquals("Outer circle", loop.getValue("Seoul Nat'l Univ. of Education").heading)
        assertEquals("Seocho", loop.getValue("Seoul Nat'l Univ. of Education").after)
        assertEquals("Inner circle", loop.getValue("Yeoksam").heading)
        assertEquals("Seolleung", loop.getValue("Yeoksam").after)
        // Anywhere else the heading is the compass side of the line's end.
        val shin = s.directions.getValue("신분당").associateBy { it.next }
        assertEquals("Southbound", shin.getValue("Yangjae").heading)
        assertEquals("Yangjae Citizen's Forest", shin.getValue("Yangjae").after)
        assertEquals("Northbound", shin.getValue("Sinnonhyeon").heading)
        assertEquals("Nonhyeon", shin.getValue("Sinnonhyeon").after)
    }

    @Test fun terminusHasOneDirection() {
        val s = net.station("오이도")!!
        assertEquals(true, s.directions.getValue("4").size == 1)
    }

    @Test fun findsStationsByNameOrNearby() {
        assertEquals("시청", net.find("시청역", null)?.key)
        assertEquals("강남", net.find(null, com.gaja.app.domain.LatLng(37.4981, 127.0280))?.key)
        assertEquals(null, net.find(null, com.gaja.app.domain.LatLng(37.60, 126.90)))
    }

    @Test fun sillimLineIsSubway() = assertEquals(Mode.SUBWAY, PathParser.lineOf("신림선").mode)

    @Test fun oldLineNamesAreSubway() {
        assertEquals("수인분당", PathParser.lineOf("분당선").key)
        assertEquals("경의중앙", PathParser.lineOf("중앙선").key)
        assertEquals(Mode.BUS, PathParser.lineOf("중앙01").mode)
    }

    @Test fun mapDataDrawsEveryLineAndMergesTransfers() {
        val m = net.mapData
        assertEquals(18, m.lines.map { it.line }.distinct().size)
        val gangnam = m.stations.single { it.name == "Gangnam" }
        assertEquals(setOf("2", "신분당"), gangnam.lines.toSet())
        // Yangpyeong on Line 5 (Seoul) and on the Gyeongui-Jungang line (Gyeonggi) are different places.
        assertEquals(2, m.stations.count { it.name.startsWith("Yangpyeong") })
    }

    @Test fun towardGivesLineEndOrLoopDirection() {
        assertEquals("Inner circle", net.toward(leg("2", "02220", "강남역", "02190", "삼성역")))
        assertEquals("Outer circle", net.toward(leg("2", "02190", "삼성역", "02220", "강남역")))
        assertEquals(true, net.toward(leg("신분당선", "", "강남역", "", "판교역"))?.contains("Gwanggyo"))
    }
}
