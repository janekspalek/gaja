package com.gaja.app.data

import com.gaja.app.data.mock.SampleStations
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Platform
import com.gaja.app.domain.PlatformDirection
import com.gaja.app.domain.Station
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A Station page for every station in the station file: names, lines and each platform's
 * directions. The few stations in the sample file also get its exits, facilities and train times,
 * which stay labelled as sample data.
 *
 * Ids are "net:<Korean name>" ("net:강남"); older sample ids ("gangnam", in saved places) still work.
 */
class StationDirectory(private val network: Lazy<SubwayNetwork>, val samples: SampleStations) {

    suspend fun byId(id: String): Station? = withContext(Dispatchers.IO) {
        if (id.startsWith(PREFIX)) build(network.value.station(id.removePrefix(PREFIX)))
        else samples.byId(id)?.let { s -> build(network.value.station(s.nameKo)) ?: s }
    }

    /** The station a stop on a route is, by its Korean name, else the nearest one within 400 m. */
    suspend fun forStop(name: String?, location: LatLng): Station? = withContext(Dispatchers.IO) {
        build(network.value.find(name?.trim(), location))
    }

    private suspend fun build(n: SubwayNetwork.NetworkStation?): Station? {
        n ?: return null
        val sample = samples.near(n.location, n.nameKo, maxMeters = 0.0)?.takeIf { it.nameKo == n.nameKo }
        val lines = n.lines.map(::line)
        return Station(
            id = PREFIX + n.key,
            name = n.name.removeSuffix(" Station"),
            nameKo = n.nameKo,
            // The station file's codes are internal (Line 1's Seoul Station is 150, signed 133), so only
            // the sample file's sign numbers are shown.
            code = sample?.code.orEmpty(),
            lines = lines,
            location = n.location,
            exits = sample?.exits.orEmpty(),
            facilities = sample?.facilities.orEmpty(),
            departures = sample?.departures.orEmpty(),
            platforms = lines.map { l ->
                Platform(l, n.directions[l.key].orEmpty().map { 
                    PlatformDirection(it.next.removeSuffix(" Station"), it.nextKo, it.end?.removeSuffix(" Station"),
                        it.after?.removeSuffix(" Station"), it.heading)
                })
            },
            sample = sample != null,
        )
    }

    companion object {
        const val PREFIX = "net:"

        private fun line(key: String): Line =
            PathParser.lineOf(if (key.length == 1) "${key}호선" else "${key}선").let { if (it.mode == Mode.SUBWAY) it else Line(Mode.SUBWAY, key, key) }
    }
}
