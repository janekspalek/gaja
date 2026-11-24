package com.gaja.app.data.mock

import android.content.Context
import com.gaja.app.data.PathParser
import com.gaja.app.domain.Crowding
import com.gaja.app.domain.Facility
import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Station
import com.gaja.app.domain.StationDeparture
import com.gaja.app.domain.StationExit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Station details from assets/mock/stations.json. Seoul's routing API has no station
 * exits, facilities or live arrivals, so these are labelled sample data in the UI.
 */
class SampleStations(private val context: Context, private val json: Json) {

    private val all: List<Station> by lazy {
        val raw = context.assets.open("mock/stations.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<StationDto>>(raw).map { it.toStation() }
    }

    suspend fun byId(id: String): Station? = withContext(Dispatchers.IO) { all.firstOrNull { it.id == id } }

    /**
     * The station for a stop on a route: matched by Korean name ("강남", "강남역"),
     * else the nearest station within [maxMeters].
     */
    suspend fun near(location: LatLng, name: String? = null, maxMeters: Double = 700.0): Station? = withContext(Dispatchers.IO) {
        val key = name?.removeSuffix("역")?.trim()
        all.firstOrNull { key != null && it.nameKo == key }
            ?: all.minByOrNull { Geo.distanceMeters(it.location, location) }
                ?.takeIf { Geo.distanceMeters(it.location, location) <= maxMeters }
    }

    @Serializable
    private data class ExitDto(val number: String, val lat: Double, val lng: Double, val landmark: String = "")

    @Serializable
    private data class DepDto(
        val line: String, val headsign: String, val direction: String, val crowding: String,
        val minutes: Int, val next: List<Int> = emptyList(),
    )

    @Serializable
    private data class StationDto(
        val id: String, val name: String, val nameKo: String, val code: String, val lines: List<String>,
        val lat: Double, val lng: Double, val exits: List<ExitDto>, val facilities: List<String>,
        val departures: List<DepDto>,
    ) {
        fun toStation() = Station(
            id, name, nameKo, code, lines.map(::line), LatLng(lat, lng),
            exits.map { StationExit(it.number, LatLng(it.lat, it.lng), it.landmark) },
            facilities.mapNotNull { f -> Facility.entries.firstOrNull { it.name.equals(f, ignoreCase = true) } },
            departures.map {
                StationDeparture(line(it.line), it.headsign, it.direction,
                    Crowding.entries.firstOrNull { c -> c.name.equals(it.crowding, ignoreCase = true) } ?: Crowding.MODERATE,
                    it.minutes, it.next)
            },
        )
    }

    private companion object {
        fun line(key: String): Line = PathParser.lineOf(key).let { l ->
            val sub = if (l.mode == Mode.SUBWAY) l else Line(Mode.SUBWAY, key, key)
            // Short chip labels for long line names, as on Seoul signage.
            when (sub.key) { "공항철도" -> sub.copy(label = "공항"); "경의중앙" -> sub.copy(label = "경의"); else -> sub }
        }
    }
}
