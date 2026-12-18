package com.gaja.app.data

import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Place
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Station order and coordinates for lines 1–9 with their Korail sections, Shinbundang, AREX,
 * Ui-Sinseol, Sillim, Suin–Bundang, Gyeongui–Jungang, Gyeongchun, Gyeonggang and Seohae
 * (assets/subway/stations.json, made by tools/gensubway.py from Seoul Metro's and the Korea Rail
 * Information Center's open files). Fills subway legs with the stations between boarding and
 * alighting, which the routing API leaves out. Express trains are filled with every stop.
 */
class SubwayNetwork(private val data: Data) {

    @Serializable
    data class StationDto(val name: String, val line: String, val lat: Double, val lng: Double, val en: String? = null)

    @Serializable
    data class Data(val stations: Map<String, StationDto>, val chains: Map<String, List<List<String>>>)

    /** line → code → neighbouring codes */
    private val graph: Map<String, Map<String, Set<String>>> = data.chains.mapValues { (_, chains) ->
        val adj = mutableMapOf<String, MutableSet<String>>()
        chains.forEach { c ->
            c.zipWithNext { a, b ->
                adj.getOrPut(a) { mutableSetOf() }.add(b)
                adj.getOrPut(b) { mutableSetOf() }.add(a)
            }
        }
        adj
    }

    /** Korean station name → official English name. */
    val englishNames: Map<String, String> by lazy {
        data.stations.values.mapNotNull { s -> s.en?.let { bareName(s.name) to it } }.toMap()
    }

    /**
     * Stations whose English name matches [query] ("gangnam", "hongik", "seoul stat"), one place per
     * station however many lines stop there, best matches first.
     */
    fun searchEnglish(query: String, limit: Int = 4): List<Place> {
        val q = norm(query)
        if (q.length < 2) return emptyList()
        return data.stations.entries.filter { it.value.en != null }
            .groupBy { it.value.en!! }
            .mapNotNull { (en, list) ->
                val n = norm(en)
                val rank = when {
                    n == q || n == q.removeSuffix("station") -> 0
                    n.startsWith(q) -> 1
                    en.split(' ', '-').any { norm(it).startsWith(q) } -> 2
                    q.length >= 4 && q in n -> 3
                    else -> return@mapNotNull null
                }
                Triple(rank, en, list)
            }
            .sortedWith(compareBy({ it.first }, { it.second.length }))
            .take(limit)
            .map { (_, en, list) ->
                val s = list.first().value
                val lines = list.map { it.value.line }.distinct().joinToString(" · ") { PathParser.lineOf(lineQuery(it)).label.let { l -> if (l.length <= 2) "Line $l" else l } }
                Place("station:$en", if (en.endsWith("Station")) en else "$en Station", lines,
                    LatLng(s.lat, s.lng), local = bareName(s.name) + "역")
            }
    }

    /**
     * One direction from a platform: the next station, the one after it, the end of the line that way
     * (null on a loop) and a heading riders know it by ("Northbound", "Inner circle").
     */
    data class Direction(val next: String, val nextKo: String, val end: String?, val after: String? = null, val heading: String? = null)

    /** A station as one place, however many lines stop there. [key] is its bare Korean name. */
    data class NetworkStation(
        val key: String, val name: String, val nameKo: String, val location: LatLng,
        val codes: List<String>, val lines: List<String>, val directions: Map<String, List<Direction>>,
    )

    private val byKey: Map<String, List<String>> by lazy {
        data.stations.entries.groupBy({ bareName(it.value.name) }, { it.key })
    }

    /** One drawn stretch of a line, station to station in order. */
    data class MapLine(val line: String, val points: List<LatLng>)
    /** A station dot on the map; [lines] has more than one entry at transfer stations. */
    data class MapStation(val name: String, val location: LatLng, val lines: List<String>)
    data class MapData(val lines: List<MapLine>, val stations: List<MapStation>)

    /** The whole network for drawing over the base map. */
    val mapData: MapData by lazy {
        // Same name, same place: one dot. Some names repeat far apart (양평 on Line 5 and on the
        // Gyeongui–Jungang line), so codes only merge within 600 m.
        val at = mutableMapOf<String, LatLng>() // code → its station's dot
        val stations = byKey.values.flatMap { codes ->
            val groups = mutableListOf<MutableList<String>>()
            codes.forEach { c ->
                val s = data.stations.getValue(c)
                groups.firstOrNull { g -> data.stations.getValue(g[0]).let { Geo.distanceMeters(LatLng(it.lat, it.lng), LatLng(s.lat, s.lng)) } < 600 }
                    ?.add(c) ?: groups.add(mutableListOf(c))
            }
            groups.map { g ->
                val ss = g.map { data.stations.getValue(it) }
                val dot = LatLng(ss.map { it.lat }.average(), ss.map { it.lng }.average())
                g.forEach { at[it] = dot }
                MapStation((ss.firstNotNullOfOrNull { it.en } ?: bareName(ss[0].name)).removeSuffix(" Station"), dot, ss.map { it.line }.distinct())
            }
        }
        // Every line passes through the shared dot, so lines meet at transfer stations.
        val lines = data.chains.flatMap { (line, chains) ->
            chains.mapNotNull { c -> c.mapNotNull { at[it] }.takeIf { it.size >= 2 }?.let { MapLine(line, it) } }
        }
        MapData(lines, stations)
    }

    /** Every station by its bare Korean name ("강남"), or null if no line stops there. */
    fun station(key: String): NetworkStation? {
        val codes = byKey[bareName(key)] ?: return null
        val first = data.stations.getValue(codes.first())
        val lines = codes.map { data.stations.getValue(it).line }.distinct()
        val dirs = lines.associateWith { line ->
            codes.filter { data.stations.getValue(it).line == line }.flatMap { directions(line, it) }
                .distinctBy { it.next }
        }
        return NetworkStation(
            bareName(first.name), first.en ?: first.name, bareName(first.name),
            LatLng(codes.map { data.stations.getValue(it).lat }.average(), codes.map { data.stations.getValue(it).lng }.average()),
            codes, lines, dirs,
        )
    }

    /** The station a stop is: by Korean name ("강남역", "양재(서초구청)"), else the nearest within [maxMeters]. */
    fun find(name: String?, location: LatLng?, maxMeters: Double = 400.0): NetworkStation? {
        name?.let { n -> station(n)?.let { return it } }
        val at = location ?: return null
        val nearest = data.stations.values.minByOrNull { Geo.distanceMeters(LatLng(it.lat, it.lng), at) } ?: return null
        return if (Geo.distanceMeters(LatLng(nearest.lat, nearest.lng), at) <= maxMeters) station(nearest.name) else null
    }

    /** From [code] on [line]: each neighbour, and the station the line ends at going that way. */
    private fun directions(line: String, code: String): List<Direction> {
        val adj = graph[line] ?: return emptyList()
        val here = data.stations.getValue(code)
        return adj[code].orEmpty().map { n ->
            val next = data.stations.getValue(n)
            val e = end(adj, code, n)
            Direction(
                next.en ?: next.name, bareName(next.name), e?.let { data.stations.getValue(it).let { s -> s.en ?: s.name } },
                after = adj[n].orEmpty().firstOrNull { it != code }?.let { data.stations.getValue(it).let { s -> s.en ?: s.name } },
                heading = if (e == null) loopSide(code, n) else bound(here, data.stations.getValue(e)),
            )
        }
    }

    /** Line 2's loop: codes rise clockwise (City Hall 201 → Euljiro → ... → Gangnam 222), the outer circle. */
    private fun loopSide(from: String, next: String): String? {
        val x = from.toIntOrNull() ?: return null
        val y = next.toIntOrNull() ?: return null
        return if (y - x == 1 || (x == 243 && y == 201)) "Outer circle" else "Inner circle"
    }

    /** "Northbound" etc., by where the line's end lies from here. */
    private fun bound(from: StationDto, to: StationDto): String {
        val dLat = to.lat - from.lat
        val dLng = (to.lng - from.lng) * Math.cos(Math.toRadians(from.lat))
        return if (Math.abs(dLat) >= Math.abs(dLng)) (if (dLat > 0) "Northbound" else "Southbound")
        else (if (dLng > 0) "Eastbound" else "Westbound")
    }

    /**
     * Where the line ends heading from [from] through [via]: the farthest station reachable without
     * turning back. Null when [from] can be reached again, i.e. on Line 2's loop.
     */
    private fun end(adj: Map<String, Set<String>>, from: String, via: String): String? {
        val dist = mutableMapOf(via to 0)
        val queue = ArrayDeque(listOf(via))
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (n in adj[cur].orEmpty()) {
                if (n == from) { if (cur != via) return null else continue }
                if (n !in dist) { dist[n] = dist.getValue(cur) + 1; queue.addLast(n) }
            }
        }
        return dist.maxByOrNull { it.value }?.key
    }

    /** Where a subway [leg]'s train is heading, by the station at the end of the line ("Sinsa"); null on Line 2's loop. */
    fun toward(leg: Leg): String? {
        if (leg.mode != Mode.SUBWAY) return null
        val line = leg.line?.key ?: return null
        val adj = graph[line] ?: return null
        val a = resolve(leg.fromId, leg.from.local ?: leg.from.name, line) ?: return null
        val b = resolve(leg.toId, leg.to.local ?: leg.to.name, line) ?: return null
        val next = shortestPath(adj, a, b)?.getOrNull(1) ?: return null
        end(adj, a, next)?.let { e -> return data.stations.getValue(e).let { it.en ?: bareName(it.name) }.removeSuffix(" Station") }
        return loopSide(a, next)
    }

    fun fill(routes: List<Route>): List<Route> =routes.map { r -> r.copy(legs = r.legs.map(::fill)) }

    fun fill(leg: Leg): Leg {
        if (leg.mode != Mode.SUBWAY || leg.stopsKnown) return leg
        val line = leg.line?.key ?: return leg
        val adj = graph[line] ?: return leg
        val a = resolve(leg.fromId, leg.from.name, line) ?: return leg
        val b = resolve(leg.toId, leg.to.name, line) ?: return leg
        val codes = shortestPath(adj, a, b) ?: return leg
        if (codes.size < 2) return leg
        val stops = codes.map { c -> data.stations.getValue(c).let { Stop(it.name, LatLng(it.lat, it.lng)) } }
        val meters = stops.zipWithNext { x, y -> Geo.distanceMeters(x.location, y.location) }.sum().toInt()
        return leg.copy(stops = stops, distanceMeters = meters)
    }

    /**
     * The routing API sends "02220" for code 222 (and "25270" for 2527); fall back to the name.
     * Korail stations are stored as "<line>:<code>", since one code can serve two lines.
     */
    private fun resolve(id: String?, name: String, line: String): String? {
        val fromId = id?.takeIf { it.length >= 4 }?.dropLast(1)?.trimStart('0')
        if (fromId != null) {
            if (data.stations[fromId]?.line == line) return fromId
            "$line:$fromId".let { if (it in data.stations) return it }
        }
        val bare = bareName(name)
        return data.stations.entries.firstOrNull { it.value.line == line && bareName(it.value.name) == bare }?.key
    }

    private fun shortestPath(adj: Map<String, Set<String>>, from: String, to: String): List<String>? {
        if (from == to) return listOf(from)
        val prev = mutableMapOf(from to from)
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (n in adj[cur].orEmpty()) {
                if (n in prev) continue
                prev[n] = cur
                if (n == to) return generateSequence(to) { c -> prev[c]?.takeIf { c != from } }.toList().reversed()
                queue.addLast(n)
            }
        }
        return null
    }

    companion object {
        /** "양재(서초구청)역" and "양재" name the same station. */
        private fun bareName(name: String) = name.replace(Regex("\\(.*?\\)"), "").trim().removeSuffix("역")
        private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
        /** The routing API's name for a line key, so [PathParser.lineOf] gives its label. */
        private fun lineQuery(key: String) = if (key.length == 1) "${key}호선" else "${key}선"

        fun load(text: String, json: Json) = SubwayNetwork(json.decodeFromString(Data.serializer(), text))
    }
}
