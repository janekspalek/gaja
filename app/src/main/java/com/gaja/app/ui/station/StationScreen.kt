package com.gaja.app.ui.station

import com.gaja.app.ui.components.glow
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import com.gaja.app.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import com.gaja.app.domain.Departure
import com.gaja.app.ui.components.DepartureRow
import com.gaja.app.ui.components.SkeletonCard
import com.gaja.app.ui.components.color
import kotlinx.coroutines.delay
import com.gaja.app.domain.Crowding
import com.gaja.app.domain.Facility
import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Line
import com.gaja.app.domain.Station
import com.gaja.app.domain.StationExit
import com.gaja.app.map.GajaMap
import com.gaja.app.map.MapCamera
import com.gaja.app.map.MapContent
import com.gaja.app.map.MapMarker
import com.gaja.app.ui.components.BackButton
import com.gaja.app.ui.components.LineChip
import com.gaja.app.ui.components.MetaText
import com.gaja.app.ui.components.RoundIconButton
import com.gaja.app.ui.meters
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.Numbers
import com.gaja.app.ui.theme.OnAccent
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary
import com.gaja.app.ui.theme.Warning
import kotlin.math.roundToInt

private enum class StationTab(val label: String) { DEPARTURES("Departures"), EXITS("Exits") }

/** Buses outside the station: null while loading, [BusBoard.Unavailable] without the live feed. */
sealed interface BusBoard {
    data object Unavailable : BusBoard
    data class Live(val departures: List<Departure>) : BusBoard
}

private val Hairline = Color.White.copy(alpha = 0.07f)
private val MeterOff = Color(0xFF3A4150)

@Composable
fun StationScreen(
    station: Station,
    user: LatLng?,
    saved: Boolean,
    onBack: () -> Unit,
    onToggleSaved: () -> Unit,
    onDirections: () -> Unit,
    /** Live buses at the stops by the station; null when there is no live feed. */
    loadBuses: (suspend () -> List<Departure>?)? = null,
) {
    val context = LocalContext.current
    val tabs = StationTab.entries.filter { it != StationTab.EXITS || station.exits.isNotEmpty() }
    var tab by rememberSaveable { mutableStateOf(StationTab.DEPARTURES) }
    if (tab !in tabs) tab = StationTab.DEPARTURES
    // Stop displays change every few tens of seconds; refreshed once a minute while open.
    var buses by remember(station.id) { mutableStateOf<BusBoard?>(null) }
    LaunchedEffect(station.id) {
        while (true) {
            val got = loadBuses?.let { runCatching { it() }.getOrNull() }
            buses = if (got == null) (buses as? BusBoard.Live ?: BusBoard.Unavailable) else BusBoard.Live(got)
            delay(60_000)
        }
    }
    // Default highlight: the exit closest to the user (else exit 1).
    val nearestExit = remember(station, user) {
        user?.let { u -> station.exits.minByOrNull { Geo.distanceMeters(it.location, u) } } ?: station.exits.firstOrNull()
    }
    var selectedExit by rememberSaveable(station.id) { mutableStateOf(nearestExit?.number) }
    // Walking time only when it's a sensible walk; otherwise how far away it is.
    val away = user?.let { Geo.distanceMeters(it, station.location) }?.let { m ->
        val min = Geo.walkMinutes(m)
        if (min <= 20) "$min min walk" else "${meters(m.roundToInt())} away"
    }

    Column(
        Modifier.fillMaxSize().background(Background).verticalScroll(rememberScrollState())
            .statusBarsPadding().padding(horizontal = 16.dp).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Spacer(Modifier.weight(1f))
            RoundIconButton(vector(R.drawable.ic_share), "Share", {
                val text = "${station.name} Station (${station.nameKo}) · ${station.lines.joinToString(", ") { lineName(it) }}\n" +
                    "https://maps.google.com/?q=${station.location.lat},${station.location.lng}"
                context.startActivity(Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
            }, bordered = false)
            Spacer(Modifier.width(8.dp))
            RoundIconButton(vector(R.drawable.ic_bookmark), if (saved) "Remove from saved" else "Save station",
                onToggleSaved, tint = if (saved) Accent else TextPrimary, bordered = false)
        }

        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(buildAnnotatedString {
                withStyle(SpanStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.03).em, color = TextPrimary)) { append(station.name) }
                withStyle(SpanStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium, color = TextTertiary)) { append("  ${station.nameKo}") }
            })
            Row(verticalAlignment = Alignment.CenterVertically) {
                station.lines.forEach { LineChip(it, size = 22.dp, text = chipText(it)); Spacer(Modifier.width(6.dp)) }
                Spacer(Modifier.width(4.dp))
                Text(listOfNotNull(station.code.ifBlank { null }, away).joinToString(" · "), color = TextTertiary, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        ExitMap(station, user, selectedExit)

        Segmented(tabs, tab) { tab = it }

        when (tab) {
            StationTab.DEPARTURES -> Departures(station, buses)
            StationTab.EXITS -> Exits(station, user, selectedExit, nearestExit?.number) { selectedExit = it.number }
        }

        Text(
            when (tab) {
                StationTab.EXITS -> "Sample exits · not every exit may be listed"
                StationTab.DEPARTURES -> (if (station.departures.isNotEmpty()) "Train times are sample data" else "Live train times aren't available yet") +
                    if ((buses as? BusBoard.Live)?.departures?.isNotEmpty() == true) " · buses are live" else ""
            },
            color = TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp),
        )

        if (station.facilities.isNotEmpty()) Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            station.facilities.forEach { FacilityChip(it) }
        }
        com.gaja.app.ui.components.PrimaryButton("Directions to ${station.name}", onDirections, Modifier.fillMaxWidth())
        Spacer(Modifier.navigationBarsPadding().height(10.dp))
    }
}

@Composable
private fun vector(id: Int): ImageVector = ImageVector.vectorResource(id)

/** Short Korean names fit the chip ("신분당"); numbered lines keep their number. */
private fun chipText(l: Line): String =
    if (l.key.length in 2..3 && l.key.none { it.isDigit() } && l.key.any { it in '가'..'힣' }) l.key else l.label

private fun lineName(l: Line): String = when {
    l.key.length == 1 && l.key[0].isDigit() -> "Line ${l.key}"
    l.key == "공항철도" -> "AREX"
    else -> "${l.label} Line"
}

/** Exit badges around the station, with the concourse as a dashed ring just inside them. */
@Composable
private fun ExitMap(station: Station, user: LatLng?, selected: String?) {
    val markers = station.exits.map { MapMarker(it.location, it.number, highlighted = it.number == selected) }
        .ifEmpty { listOf(MapMarker(station.location, "", highlighted = true)) }
    val ring = remember(station) { concourse(station) }
    Box(Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(20.dp)).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))) {
        GajaMap(
            content = MapContent(user = user, markers = markers, outlines = listOfNotNull(ring), quietLabels = true),
            camera = if (station.exits.size >= 2) MapCamera.Fit(station.exits.map { it.location }, pitch = 35.0)
                else MapCamera.Center(station.location, zoom = 15.6, pitch = 35.0),
            modifier = Modifier.fillMaxSize(),
            interactive = true,
        )
    }
}

/** A closed ring through the exits in order around the station, pulled 25% towards its centre. */
private fun concourse(station: Station): List<LatLng>? {
    if (station.exits.size < 3) return null
    val c = station.location
    val pts = station.exits.map { it.location }
        .sortedBy { Math.atan2(it.lat - c.lat, (it.lng - c.lng) * Math.cos(Math.toRadians(c.lat))) }
        .map { LatLng(c.lat + (it.lat - c.lat) * 0.75, c.lng + (it.lng - c.lng) * 0.75) }
    return pts + pts.first()
}

@Composable
private fun Segmented(tabs: List<StationTab>, tab: StationTab, onSelect: (StationTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { t ->
            val sel = t == tab
            Box(
                Modifier.weight(1f).height(38.dp)
                    .then(if (sel) Modifier.glow(Accent, radius = 14.dp, cornerRadius = 11.dp, alpha = 0.45f) else Modifier)
                    .clip(RoundedCornerShape(11.dp)).background(if (sel) Accent else Color.Transparent).clickable { onSelect(t) },
                contentAlignment = Alignment.Center,
            ) {
                Text(t.label, color = if (sel) Background else TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

/** One row per direction on each line, then live buses at the stops outside. */
@Composable
private fun Departures(station: Station, buses: BusBoard?) {
    Column(Modifier.padding(horizontal = 4.dp)) {
        val lines = station.platforms.ifEmpty { station.departures.map { it.line }.distinctBy { it.key }.map { com.gaja.app.domain.Platform(it, emptyList()) } }
        lines.forEachIndexed { i, p ->
            if (i > 0) Spacer(Modifier.height(14.dp))
            LineHeader { LineChip(p.line, size = 22.dp, text = chipText(p.line)); Spacer(Modifier.width(8.dp)); Text(lineName(p.line), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            val samples = station.departures.filter { it.line.key == p.line.key }
            if (p.directions.isEmpty()) samples.forEach { d ->
                DirectionRow(d.headsign, d.direction, d.crowding, d.minutes, d.nextMinutes.firstOrNull())
            }
            p.directions.forEach { d ->
                // Sample headsigns use short names ("Gyodae · Seocho"), so match on any station named.
                val sample = samples.firstOrNull { s ->
                    listOfNotNull(d.next, d.after, d.end).any { n -> s.headsign.split(" · ").any { it.equals(n, ignoreCase = true) } }
                }
                val title = sample?.headsign ?: when {
                    d.end == null -> listOfNotNull(d.next, d.after).joinToString(" · ")
                    d.end == d.next -> d.next
                    else -> "${d.next} · ${d.end}"
                }
                val heading = when {
                    d.end == d.next -> "Last stop"
                    else -> d.heading ?: sample?.direction ?: d.end?.let { "towards $it" } ?: "Circle line"
                }
                DirectionRow(title, heading, sample?.crowding, sample?.minutes, sample?.nextMinutes?.firstOrNull())
            }
        }
        when (buses) {
            null -> { Spacer(Modifier.height(14.dp)); SkeletonCard() }
            BusBoard.Unavailable -> {}
            is BusBoard.Live -> if (buses.departures.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                LineHeader {
                    Icon(com.gaja.app.ui.components.modeIcon(com.gaja.app.domain.Mode.BUS), null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp)); Text("Buses outside", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                buses.departures.take(5).forEach { d ->
                    HorizontalDivider(color = Hairline)
                    DepartureRow(d, horizontalPadding = 0.dp)
                }
            }
        }
    }
}

@Composable
private fun LineHeader(content: @Composable () -> Unit) {
    Row(Modifier.padding(top = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
private fun DirectionRow(title: String, heading: String, crowding: Crowding?, minutes: Int?, next: Int?) {
    HorizontalDivider(color = Hairline)
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em, color = TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (crowding != null) "$heading · " else heading, color = TextTertiary, fontSize = 12.5.sp)
                crowding?.let {
                    CrowdingBars(it); Spacer(Modifier.width(6.dp))
                    Text(it.label(), color = TextTertiary, fontSize = 12.5.sp)
                }
            }
        }
        if (minutes != null) {
            Spacer(Modifier.width(12.dp))
            Icon(vector(R.drawable.ic_live), "Live", tint = Accent, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(buildAnnotatedString {
                withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em)) { append("$minutes") }
                withStyle(SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)) { append(" min") }
            }, color = Accent)
            Spacer(Modifier.width(12.dp))
            Text(next?.let { "$it min" }.orEmpty(), color = TextTertiary, fontSize = 13.sp, maxLines = 1,
                textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 44.dp))
        }
    }
}

private fun Crowding.label() = when (this) {
    Crowding.QUIET -> "Quiet"
    Crowding.MODERATE -> "Moderate"
    Crowding.BUSY -> "Busy"
}

/** Three rising bars, filled up to the crowding level. */
@Composable
private fun CrowdingBars(c: Crowding) {
    val level = c.ordinal + 1
    Row(Modifier.height(12.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(6, 9, 12).forEachIndexed { i, h ->
            Box(Modifier.width(4.dp).height(h.dp).clip(RoundedCornerShape(2.dp)).background(if (i < level) TextSecondary else MeterOff))
        }
    }
}

@Composable
private fun Exits(station: Station, user: LatLng?, selected: String?, closest: String?, onSelect: (StationExit) -> Unit) {
    val exits = remember(station, user) {
        user?.let { u -> station.exits.sortedBy { Geo.distanceMeters(it.location, u) } } ?: station.exits
    }
    Column(Modifier.padding(horizontal = 4.dp)) {
        exits.forEach { e ->
            val sel = e.number == selected
            HorizontalDivider(color = Hairline)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 50.dp).clickable { onSelect(e) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(if (sel) Accent else Card)
                        .border(1.6.dp, if (sel) Accent else Color(0xFFC7CDD6), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text(e.number, color = if (sel) Background else TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(e.landmark.ifBlank { "Exit ${e.number}" }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    val walk = user?.let { Geo.distanceMeters(it, e.location) }?.let { m -> "${Geo.walkMinutes(m)} min walk · ${meters(m.roundToInt())}" }
                    val sub = listOfNotNull(if (e.number == closest && user != null) "Closest to you" else null,
                        if (e.landmark.isNotBlank()) "Exit ${e.number}" else null, walk).joinToString(" · ")
                    if (sub.isNotEmpty()) Text(sub, color = if (e.number == closest && user != null) Accent else TextTertiary, fontSize = 12.5.sp)
                }
            }
        }
    }
}

@Composable
private fun FacilityChip(f: Facility) {
    val (icon, label) = when (f) {
        Facility.ELEVATOR -> R.drawable.ic_elevator to "Elevator"
        Facility.RESTROOM -> R.drawable.ic_restroom to "Restroom"
        Facility.LOCKERS -> R.drawable.ic_lockers to "Lockers"
        Facility.WIFI -> R.drawable.ic_wifi to "Free Wi-Fi"
    }
    Row(
        Modifier.height(34.dp).clip(RoundedCornerShape(10.dp)).background(Card).padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(vector(icon), null, tint = TextSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
