package com.gaja.app

import com.gaja.app.data.remote.LiveBusRepository.Companion.arrivalMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Stop-display messages from 서울특별시_버스도착정보조회 서비스. */
class WaitMinutesTest {
    @Test fun arrivingNow() = assertEquals(0, arrivalMinutes("곧 도착"))
    @Test fun minutesAndSeconds() = assertEquals(3, arrivalMinutes("3분44초후[1번째 전]"))
    @Test fun minutesOnly() = assertEquals(18, arrivalMinutes("18분후[3번째 전]"))
    @Test fun secondsOnly() = assertEquals(0, arrivalMinutes("45초후[0번째 전]"))
    @Test fun finishedForTheDay() = assertNull(arrivalMinutes("운행종료"))
    @Test fun waitingAtDepot() = assertNull(arrivalMinutes("출발대기"))
    @Test fun missing() = assertNull(arrivalMinutes(null))
}
