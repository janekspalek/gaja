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
import com.gaja.app.R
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

private enum class StationTab { DEPARTURES, EXITS }

@Composable
fun StationScreen(
    station: Station,
    user: LatLng?,
    saved: Boolean,
    onBack: () -> Unit,
    onToggleSaved: () -> Unit,
    onDirections: () -> Unit,
) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(StationTab.DEPARTURES) }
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

    Column(Modifier.fillMaxSize().background(Background).verticalScroll(rememberScrollState())) {
        Row(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Spacer(Modifier.weight(1f))
            RoundIconButton(vector(R.drawable.ic_share), "Share", {
                val text = "${station.name} Station (${station.nameKo}) · ${station.lines.joinToString(", ") { lineName(it) }}\n" +
                    "https://maps.google.com/?q=${station.location.lat},${station.location.lng}"
                context.startActivity(Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
            })
            Spacer(Modifier.width(10.dp))
            RoundIconButton(vector(R.drawable.ic_bookmark), if (saved) "Remove from saved" else "Save station",
                onToggleSaved, tint = if (saved) Accent else TextPrimary)
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(buildAnnotatedString {
                withStyle(MaterialTheme.typography.displayLarge.toSpanStyle().copy(color = TextPrimary)) { append(station.name) }
                withStyle(SpanStyle(fontSize = 18.sp, color = TextTertiary, fontWeight = FontWeight.Bold)) { append("  ${station.nameKo}") }
            })
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                station.lines.forEach { LineChip(it, size = 22.dp); Spacer(Modifier.width(6.dp)) }
                Spacer(Modifier.width(6.dp))
                MetaText(listOfNotNull(station.code, away).joinToString(" · "))
            }
        }

        Spacer(Modifier.height(16.dp))
        val markers = station.exits.map { MapMarker(it.location, it.number, highlighted = it.number == selectedExit) }
        val focus = station.exits.firstOrNull { it.number == selectedExit }
        val map = com.gaja.app.map.rememberMapController()
        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(174.dp)
            .clip(RoundedCornerShape(22.dp)).border(1.dp, Stroke, RoundedCornerShape(22.dp))) {
            GajaMap(
                content = MapContent(user = user, markers = markers),
                camera = MapCamera.Center(focus?.location?.let { midpoint(it, station.location) } ?: station.location,
                    zoom = 16.1, pitch = 45.0, token = selectedExit.hashCode()),
                modifier = Modifier.fillMaxSize(),
                controller = map,
            )
            com.gaja.app.map.ZoomControls(map, Modifier.align(Alignment.BottomEnd).padding(8.dp), size = 34.dp)
        }

        Spacer(Modifier.height(16.dp))
        Segmented(tab) { tab = it }
        Spacer(Modifier.height(8.dp))

        when (tab) {
            StationTab.DEPARTURES -> Departures(station)
            StationTab.EXITS -> Exits(station, user, selectedExit) { selectedExit = it.number }
        }

        MetaText("Sample data · the Seoul routing API has no live arrivals or exit info",
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = TextTertiary)

        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            station.facilities.forEach { FacilityChip(it) }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            com.gaja.app.ui.components.PrimaryButton("Directions to ${station.name}", onDirections, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.navigationBarsPadding().height(16.dp))
    }
}

@Composable
private fun vector(id: Int): ImageVector = ImageVector.vectorResource(id)

/** Centre between the station and the chosen exit, so both stay in view. */
private fun midpoint(a: LatLng, b: LatLng) = LatLng((a.lat * 2 + b.lat) / 3, (a.lng * 2 + b.lng) / 3)

private fun lineName(l: Line): String = when {
    l.key.length == 1 && l.key[0].isDigit() -> "Line ${l.key}"
    l.key == "신분당" -> "Shinbundang Line"
    l.key == "수인분당" -> "Suin-Bundang Line"
    l.key == "경의중앙" -> "Gyeongui-Jungang Line"
    l.key == "공항철도" -> "AREX"
    else -> l.label
}

@Composable
private fun Segmented(tab: StationTab, onSelect: (StationTab) -> Unit) {
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(Card).padding(4.dp),
    ) {
        listOf(StationTab.DEPARTURES to "Departures", StationTab.EXITS to "Exits").forEach { (t, label) ->
            val sel = t == tab
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .then(if (sel) Modifier.glow(Accent, radius = 14.dp, cornerRadius = 11.dp, alpha = 0.35f) else Modifier)
                    .clip(RoundedCornerShape(11.dp)).background(if (sel) Accent else Card).clickable { onSelect(t) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (sel) OnAccent else TextSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun Departures(station: Station) {
    val byLine = station.departures.groupBy { it.line.key }
    Column(Modifier.padding(horizontal = 20.dp)) {
        byLine.forEach { (_, deps) ->
            val line = deps.first().line
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LineChip(line, size = 24.dp)
                Spacer(Modifier.width(10.dp))
                Text(lineName(line), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            deps.forEach { d ->
                HorizontalDivider(color = Stroke)
                Row(Modifier.fillMaxWidth().height(51.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d.headsign, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MetaText("${d.direction} · ", color = TextTertiary, style = MaterialTheme.typography.bodySmall)
                            CrowdingBars(d.crowding)
                            Spacer(Modifier.width(6.dp))
                            MetaText(d.crowding.label(), color = TextTertiary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Icon(vector(R.drawable.ic_live), "Live", tint = Accent.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(buildAnnotatedString {
                        withStyle(Numbers.List.toSpanStyle()) { append("${d.minutes}") }
                        withStyle(Numbers.ListUnit.toSpanStyle()) { append(" min") }
                    }, color = Accent)
                    if (d.nextMinutes.isNotEmpty()) {
                        Spacer(Modifier.width(16.dp))
                        Text("${d.nextMinutes.first()} min", color = TextSecondary, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp))
                    }
                }
            }
        }
    }
}

private fun Crowding.label() = when (this) {
    Crowding.QUIET -> "Quiet"
    Crowding.MODERATE -> "Moderate"
    Crowding.BUSY -> "Busy"
}

/** Three rising bars; filled up to the crowding level. */
@Composable
private fun CrowdingBars(c: Crowding) {
    val level = c.ordinal + 1
    val color = when (c) { Crowding.BUSY -> Warning; else -> TextSecondary }
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(5, 8, 11).forEachIndexed { i, h ->
            Box(Modifier.width(3.dp).height(h.dp).clip(RoundedCornerShape(2.dp))
                .background(if (i < level) color else Stroke))
        }
    }
}

@Composable
private fun Exits(station: Station, user: LatLng?, selected: String?, onSelect: (StationExit) -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        station.exits.forEach { e ->
            val sel = e.number == selected
            HorizontalDivider(color = Stroke)
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(e) }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(if (sel) Accent else Background)
                        .border(2.dp, if (sel) Accent else TextPrimary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text(e.number, color = if (sel) OnAccent else TextPrimary, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Exit ${e.number}", style = MaterialTheme.typography.titleMedium)
                    if (e.landmark.isNotBlank()) MetaText(e.landmark, color = TextTertiary)
                }
                user?.let {
                    val m = Geo.distanceMeters(it, e.location)
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${Geo.walkMinutes(m)} min", color = if (sel) Accent else TextPrimary, fontWeight = FontWeight.SemiBold)
                        MetaText(meters(m.roundToInt()), color = TextTertiary)
                    }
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
        Modifier.height(34.dp).clip(RoundedCornerShape(12.dp)).background(Card).border(1.dp, Stroke, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(vector(icon), null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
    }
}

