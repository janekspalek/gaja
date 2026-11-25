package com.gaja.app.data

import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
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
    data class StationDto(val name: String, val line: String, val lat: Double, val lng: Double)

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

    fun fill(routes: List<Route>): List<Route> = routes.map { r -> r.copy(legs = r.legs.map(::fill)) }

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

        fun load(text: String, json: Json) = SubwayNetwork(json.decodeFromString(Data.serializer(), text))
    }
}
