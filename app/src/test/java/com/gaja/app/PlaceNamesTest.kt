package com.gaja.app

import com.gaja.app.data.PlaceNames
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceNamesTest {
    private val names = PlaceNames(mapOf("시청" to "City Hall", "서울" to "Seoul Station", "을지로입구" to "Euljiro 1-ga",
        "신사" to "Sinsa", "강남" to "Gangnam", "덕수궁" to "Deoksugung"))

    @Test fun romanizesWithSoundChanges() {
        assertEquals("gwangnim", PlaceNames.romanize("광림"))   // ㅇ+ㄹ → n
        assertEquals("jongno", PlaceNames.romanize("종로"))
        assertEquals("sillim", PlaceNames.romanize("신림"))     // ㄴ+ㄹ → ll
        assertEquals("hangugeo", PlaceNames.romanize("한국어")) // liaison
        assertEquals("dongnip", PlaceNames.romanize("독립"))    // ㄱ+ㄹ → ng n
        assertEquals("apgujeong", PlaceNames.romanize("압구정"))
        assertEquals("seollal", PlaceNames.romanize("설날"))
        assertEquals("royal", PlaceNames.romanize("로얄"))
    }

    @Test fun stationsUseOfficialNames() {
        assertEquals("City Hall", names.english("시청"))
        assertEquals("Seoul Station", names.english("서울역"))
        assertEquals("Gangnam Station", names.english("강남역"))
        assertEquals("Euljiro 1-ga", names.english("을지로입구"))
    }

    @Test fun busStopsTranslatePlaceWords() {
        assertEquals("Myeongdong Cathedral / Namdaemun Tax Office", names.english("명동성당.남대문세무서"))
        assertEquals("Sinsa Middle School", names.english("신사중학교"))
        assertEquals("Hyeondae Apt.", names.english("현대아파트"))
        assertEquals("Jangji Bus Depot", names.english("장지공영차고지"))
        assertEquals("City Hall / Deoksugung", names.english("시청앞.덕수궁"))
        assertEquals("Namsan Tunnel 1", names.english("남산1호터널"))
        assertEquals("Gangnam Station Exit 2", names.english("강남역2번출구"))
        assertEquals("Seoul City Hall", names.english("서울시청"))
        assertEquals("Seoul Plaza", names.english("서울광장"))
        assertEquals("City Hall Station Line 1 / Seoul City Hall", names.english("시청역1호선.서울시청"))
        assertEquals("Euljiro 1-ga / Royal Hotel", names.english("을지로입구.로얄호텔"))
    }

    @Test fun notesAndLatinPassThrough() {
        assertEquals("COEX Mall", names.english("COEX Mall"))
        assertEquals("City Hall / Deoksugung", names.english("시청앞.덕수궁(중)"))
        assertEquals("Seoul Jung-gu Sejong-daero 110", names.address("서울특별시 중구 세종대로 110"))
    }
}
