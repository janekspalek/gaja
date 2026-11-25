package com.gaja.app.data

import com.gaja.app.domain.Leg
import com.gaja.app.domain.Place
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop

/**
 * English for the Korean names the transit APIs return. Subway stations get their official English
 * names (from the station file); other names (bus stops, landmarks) have common place words
 * translated ("병원" → Hospital, "앞" dropped) and the rest romanized with the Revised Romanization
 * of Korean. Bus stop names join two landmarks with "." ("명동성당.남대문세무서"), shown as " / ".
 *
 * Translated stops and places keep the Korean in [Stop.local] / [Place.local], to match signs.
 */
class PlaceNames(private val stations: Map<String, String>) {

    fun english(name: String): String {
        if (!hasHangul(name)) return name
        val main = name.replace(Regex("\\((.*?)\\)"), "").trim()
        // "강변(동서울터미널)" keeps its translated note; one-syllable notes like "(중)" (median lane) are dropped.
        val notes = Regex("\\((.*?)\\)").findAll(name).map { it.groupValues[1].trim() }
            .filter { it.length > 1 }.map { english(it) }.toList()
        val parts = main.split('.', '·', '/', ',').map { it.trim() }.filter { it.isNotEmpty() }
        val text = parts.joinToString(" / ") { segment(it, top = true) }.ifBlank { romanize(main) }
        return if (notes.isEmpty()) text else "$text (${notes.joinToString(", ")})"
    }

    fun stop(s: Stop): Stop = if (hasHangul(s.name)) s.copy(name = english(s.name), local = s.name) else s

    fun leg(l: Leg): Leg = l.copy(from = stop(l.from), to = stop(l.to), stops = l.stops.map(::stop))

    fun route(r: Route): Route = r.copy(legs = r.legs.map(::leg))

    fun place(p: Place): Place {
        if (!hasHangul(p.name) && !hasHangul(p.address)) return p
        return p.copy(
            name = english(p.name),
            local = p.local ?: p.name.takeIf { hasHangul(it) },
            address = address(p.address),
        )
    }

    /** "서울특별시 중구 세종대로 110" → "Seoul Jung-gu Sejong-daero 110". */
    fun address(a: String): String = a.split(' ').filter { it.isNotBlank() }.joinToString(" ") { w ->
        if (!hasHangul(w)) return@joinToString w
        when {
            w == "서울특별시" || w == "서울시" || w == "서울" -> "Seoul"
            w.endsWith("특별시") || w.endsWith("광역시") -> romanize(w.dropLast(3))
            w.endsWith("특별자치도") -> romanize(w.dropLast(5))
            w == "경기도" -> "Gyeonggi"
            w.endsWith("도") && w.length <= 4 -> romanize(w.dropLast(1)) + "-do"
            else -> ADMIN.entries.firstOrNull { w.length > it.key.length && w.endsWith(it.key) }?.let {
                romanize(w.dropLast(it.key.length)) + it.value
            } ?: romanize(w)
        }.replaceFirstChar { it.uppercase() }
    }

    private fun segment(seg: String, top: Boolean): String {
        if (!hasHangul(seg)) return seg
        // Inside a longer name "서울" is the city: "서울시청" is Seoul City Hall, not Seoul Station City Hall.
        stations[seg]?.let { return if (top) it else it.removeSuffix(" Station") }
        if (seg.endsWith("역") && seg.length > 1) {
            stations[seg.dropLast(1)]?.let { return if (it.endsWith("Station")) it else "$it Station" }
        }
        Regex("^(.*?)(\\d+)번\\s*출구$").find(seg)?.let { m ->
            return listOf(word(m.groupValues[1]), "Exit ${m.groupValues[2]}").filter { it.isNotBlank() }.joinToString(" ")
        }
        Regex("^(.*?)(\\d+)호선$").find(seg)?.let { m ->  // "시청역1호선": the Line 1 entrance
            return listOf(word(m.groupValues[1]), "Line ${m.groupValues[2]}").filter { it.isNotBlank() }.joinToString(" ")
        }
        Regex("^(.*?)(\\d+)호\\s*터널$").find(seg)?.let { m ->
            return listOf(word(m.groupValues[1]), "Tunnel ${m.groupValues[2]}").filter { it.isNotBlank() }.joinToString(" ")
        }
        SUFFIXES.firstOrNull { seg.endsWith(it.first) }?.let { (ko, en) ->
            val stem = seg.dropLast(ko.length).trim()
            return listOf(word(stem), en).filter { it.isNotBlank() }.joinToString(" ")
        }
        return romanizeWords(seg)
    }

    private fun word(stem: String): String = if (stem.isBlank()) "" else segment(stem, top = false)

    companion object {
        val EMPTY = PlaceNames(emptyMap())

        fun hasHangul(s: String) = s.any { it in '가'..'힣' }

        /** Place words, longest first so "대학병원" wins over "병원". An empty translation drops the word. */
        private val SUFFIXES: List<Pair<String, String>> = listOf(
            "버스환승센터" to "Bus Transfer Center", "환승센터" to "Transfer Center", "환승주차장" to "Park and Ride",
            "고속버스터미널" to "Express Bus Terminal", "버스터미널" to "Bus Terminal", "터미널" to "Terminal",
            "공영차고지" to "Bus Depot", "차고지" to "Bus Depot", "종점" to "Terminus", "회차지" to "Turnaround",
            "대학병원" to "University Hospital", "병원" to "Hospital", "의료원" to "Medical Center", "의원" to "Clinic",
            "보건소" to "Health Center", "대학교" to "University", "대학" to "University",
            "여자고등학교" to "Girls' High School", "여자중학교" to "Girls' Middle School",
            "초등학교" to "Elementary School", "중학교" to "Middle School", "고등학교" to "High School",
            "여고" to "Girls' High School", "여중" to "Girls' Middle School", "고교" to "High School",
            "초교" to "Elementary School", "학교" to "School", "유치원" to "Kindergarten",
            "행정복지센터" to "Community Center", "주민센터" to "Community Center", "동사무소" to "Community Center",
            "구청" to "District Office", "시청" to "City Hall", "군청" to "County Office",
            "경찰서" to "Police Station", "파출소" to "Police Box", "지구대" to "Police Station", "소방서" to "Fire Station",
            "세무서" to "Tax Office", "우체국" to "Post Office", "법원" to "Court", "검찰청" to "Prosecutors' Office",
            "도서관" to "Library", "박물관" to "Museum", "미술관" to "Art Museum", "문화센터" to "Culture Center",
            "복지관" to "Welfare Center", "체육관" to "Gymnasium", "체육센터" to "Sports Center",
            "경기장" to "Stadium", "운동장" to "Sports Ground", "수영장" to "Swimming Pool",
            "공원" to "Park", "광장" to "Plaza", "전통시장" to "Market", "시장" to "Market", "백화점" to "Department Store",
            "아울렛" to "Outlet", "마트" to "Mart", "호텔" to "Hotel", "교회" to "Church", "성당" to "Cathedral",
            "사거리" to "Intersection", "네거리" to "Intersection", "오거리" to "Five-way Junction",
            "삼거리" to "Junction", "교차로" to "Intersection", "입구" to "Entrance", "후문" to "Back Gate",
            "정문" to "Main Gate", "아파트" to "Apt.", "단지" to "Complex", "빌딩" to "Building", "타워" to "Tower",
            "센터" to "Center", "지사" to "Branch", "지점" to "Branch", "터널" to "Tunnel", "대교" to "Bridge", "육교" to "Footbridge", "고가" to "Overpass",
            "공항" to "Airport", "정류장" to "", "정류소" to "", "건너편" to "(opposite)", "맞은편" to "(opposite)",
            "방면" to "", "앞" to "",
        ).sortedByDescending { it.first.length }

        private val ADMIN = linkedMapOf(
            "구" to "-gu", "군" to "-gun", "시" to "-si", "읍" to "-eup", "면" to "-myeon", "동" to "-dong",
            "대로" to "-daero", "로" to "-ro", "길" to "-gil", "리" to "-ri", "가" to "-ga",
        ).entries.sortedByDescending { it.key.length }.associate { it.key to it.value }

        private val CHO = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
        private val JUNG = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
        private val JONG = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")
        /** Before a vowel a final consonant moves over: what stays, and the next syllable's initial. */
        private val LIAISON = mapOf(
            1 to ("" to "g"), 2 to ("" to "kk"), 3 to ("k" to "s"), 4 to ("" to "n"), 5 to ("n" to "j"), 6 to ("" to "n"),
            7 to ("" to "d"), 8 to ("" to "r"), 9 to ("l" to "g"), 10 to ("l" to "m"), 11 to ("l" to "b"), 12 to ("l" to "s"),
            13 to ("l" to "t"), 14 to ("l" to "p"), 15 to ("" to "r"), 16 to ("" to "m"), 17 to ("" to "b"), 18 to ("p" to "s"),
            19 to ("" to "s"), 20 to ("" to "ss"), 22 to ("" to "j"), 23 to ("" to "ch"), 24 to ("" to "k"), 25 to ("" to "t"),
            26 to ("" to "p"), 27 to ("" to ""),
        )
        private val K_FINALS = setOf(1, 2, 3, 9, 24)
        private val T_FINALS = setOf(7, 19, 20, 22, 23, 25, 27)
        private val P_FINALS = setOf(14, 17, 18, 26)

        /** Revised Romanization with the sound changes that matter in names (liaison, nasalization, ㄹ). */
        fun romanize(text: String): String {
            val out = StringBuilder()
            val chars = text.toCharArray()
            var carried: String? = null // initial taken over from the previous syllable's final
            for (i in chars.indices) {
                val c = chars[i]
                if (c !in '가'..'힣') { out.append(c); carried = null; continue }
                val code = c - '가'
                val cho = code / 588
                val jung = (code % 588) / 28
                val jong = code % 28
                out.append(carried ?: CHO[cho]).append(JUNG[jung])
                carried = null
                val next = chars.getOrNull(i + 1)?.takeIf { it in '가'..'힣' }?.let { (it - '가') / 588 }
                when {
                    jong == 0 -> {}
                    next == null -> out.append(JONG[jong])
                    next == 11 && jong != 21 -> LIAISON[jong]?.let { (stay, move) -> out.append(stay); carried = move }
                    next == 2 || next == 6 -> out.append(when (jong) { in K_FINALS -> "ng"; in T_FINALS -> "n"; in P_FINALS -> "m"; 8 -> "l"; else -> JONG[jong] })
                        .also { if (jong == 8 && next == 2) carried = "l" }
                    next == 5 -> when (jong) {
                        8, 4 -> { out.append("l"); carried = "l" }
                        16, 21 -> { out.append(JONG[jong]); carried = "n" }
                        in K_FINALS -> { out.append("ng"); carried = "n" }
                        in P_FINALS -> { out.append("m"); carried = "n" }
                        else -> { out.append(JONG[jong]); carried = "n" }
                    }
                    else -> out.append(JONG[jong])
                }
            }
            return out.toString()
        }

        /** Romanized and capitalized, with digits set apart: "남산1호" → "Namsan 1ho". */
        fun romanizeWords(text: String): String =
            Regex("[가-힣]+|[^가-힣]+").findAll(text).map { m ->
                val v = m.value
                if (hasHangul(v)) romanize(v).replaceFirstChar { it.uppercase() } else v.trim()
            }.filter { it.isNotEmpty() }.joinToString(" ")
    }
}
