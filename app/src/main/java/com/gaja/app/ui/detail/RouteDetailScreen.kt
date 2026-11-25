package com.gaja.app.ui.detail

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.gaja.app.domain.BusArrival
import com.gaja.app.domain.BusType
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Place
import com.gaja.app.domain.Route
import com.gaja.app.domain.Stop
import com.gaja.app.map.GajaMap
import com.gaja.app.map.MapCamera
import com.gaja.app.map.MapContent
import com.gaja.app.map.ZoomControls
import com.gaja.app.map.color
import com.gaja.app.map.rememberMapController
import com.gaja.app.ui.components.GajaSheet
import com.gaja.app.ui.components.LineChip
import com.gaja.app.ui.components.PrimaryButton
import com.gaja.app.ui.components.TopFog
import com.gaja.app.ui.components.fadeAbove
import com.gaja.app.ui.components.glow
import com.gaja.app.ui.components.rememberGajaSheetState
import com.gaja.app.ui.hm
import com.gaja.app.ui.meters
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.DisplayFamily
import com.gaja.app.ui.theme.GajaIcons
import com.gaja.app.ui.theme.Sheet
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary
import com.gaja.app.ui.theme.Warning
import kotlinx.coroutines.delay
import java.time.LocalTime

private val Hairline = Color.White.copy(alpha = 0.08f)
private val WalkRail = Color(0xFF6B7484)
private val ChipBg = Color(0xFF232935)
private val MeterTrack = Color(0xFF3A4150)
private val Bad = Color(0xFFF0605D)

/**
 * Route details (designs 08 and 08b): the route on the map above a sheet with the whole trip as a
 * timeline, stop by stop: where to walk, where to board, the ride with its live buses, transfers,
 * and the destination. Times are worked out from the departure time and each leg's duration.
 */
@Composable
fun RouteDetailScreen(
    route: Route, destination: Place, departAt: LocalTime, onBack: () -> Unit, onStart: () -> Unit,
    onStation: (Stop) -> Unit = {},
    /** Live next buses for a bus leg, reachable after the given minutes of trip; null if unknown. */
    loadArrivals: (suspend (Leg, Int) -> List<BusArrival>?)? = null,
    /** The end of the line a subway leg's train is heading to ("Sinsa"). */
    toward: (Leg) -> String? = { null },
) {
    val sheet = rememberGajaSheetState(initialStop = 1)
    // Live buses per leg index, refreshed while the screen is open (the stop displays update by the minute).
    var arrivals by remember(route) { mutableStateOf<Map<Int, List<BusArrival>>>(emptyMap()) }
    if (loadArrivals != null) LaunchedEffect(route) {
        while (true) {
            arrivals = route.legs.mapIndexedNotNull { i, leg ->
                if (leg.mode != Mode.BUS) return@mapIndexedNotNull null
                loadArrivals(leg, route.legs.take(i).sumOf { it.minutes })?.takeIf { it.isNotEmpty() }?.let { i to it }
            }.toMap()
            delay(45_000)
        }
    }
    val steps = remember(route, departAt, destination) { steps(route, destination, departAt) }
    val towards = remember(route) { route.legs.map(toward) }
    val map = rememberMapController()
    val context = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxSize().background(Background)) {
        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        // As in the design, the sheet opens a little over a third of the way down, under the map.
        val stops = listOf(250.dp + nav, maxHeight * 0.64f, maxHeight - status - 72.dp)
        GajaMap(
            content = MapContent(legs = route.legs, destination = destination.location),
            camera = MapCamera.Fit(emptyList(), pitch = 55.0, bearing = -20.0),
            modifier = Modifier.fillMaxSize(),
            padding = PaddingValues(top = status + 64.dp, bottom = stops[sheet.stop.coerceAtMost(1)]),
            controller = map,
        )
        TopFog(status + 72.dp)
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
            GlassButton(GajaIcons.ArrowBack, "Back to route options", onBack)
            Spacer(Modifier.weight(1f))
            GlassButton(GajaIcons.Share, "Share route", {
                val text = shareText(route, destination, departAt)
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
            })
        }

        Column(Modifier.align(Alignment.BottomCenter)) {
            val (midPx, topPx) = with(LocalDensity.current) { stops[1].toPx() to stops[2].toPx() }
            val showControls by remember(midPx, topPx) { derivedStateOf { fadeAbove(sheet.heightPx, midPx, topPx) > 0.02f } }
            if (showControls) ZoomControls(map, Modifier.align(Alignment.End).padding(16.dp)
                .graphicsLayer { alpha = fadeAbove(sheet.heightPx, midPx, topPx) })
            GajaSheet(sheet, stops) {
                Summary(route, departAt)
                HorizontalDivider(color = Hairline)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 8.dp)) {
                    items(steps) { step ->
                        when (step) {
                            is Step.Node -> NodeRow(step, onStation)
                            is Step.Walk -> WalkRow(step)
                            is Step.Ride -> RideRow(step.leg, towards[step.index], arrivals[step.index])
                        }
                    }
                }
                HorizontalDivider(color = Hairline)
                PrimaryButton("Start trip", onStart, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
    }
}

@Composable
private fun GlassButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Sheet.copy(alpha = 0.78f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = TextPrimary, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun Summary(route: Route, departAt: LocalTime) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(buildAnnotatedString {
                withStyle(SpanStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.03).em)) { append("${route.totalMinutes}") }
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp)) { append(" min") }
            }, color = TextPrimary)
            Spacer(Modifier.width(10.dp))
            Text("${departAt.hm()} – ${departAt.plusMinutes(route.totalMinutes.toLong()).hm()}", color = TextSecondary,
                fontSize = 13.5.sp, modifier = Modifier.padding(bottom = 3.dp))
        }
        Text(listOfNotNull(
            when (route.transfers) { 0 -> "No transfers"; 1 -> "1 transfer"; else -> "${route.transfers} transfers" },
            route.walkMinutes.takeIf { it > 0 }?.let { "$it min walking" },
            route.estimatedFareWon.takeIf { it > 0 }?.let { "₩" + "%,d".format(it) + " with a transit card" },
        ).joinToString(" · "), color = TextTertiary, fontSize = 13.sp)
    }
}

// ---- The timeline ----

/** What the rail looks like above or below a row's marker. */
private sealed interface Rail {
    data object None : Rail
    data object Dotted : Rail
    data class Solid(val color: Color) : Rail
}

private enum class Marker { START, STATION, BUS_STOP, TRANSFER, END }

private sealed interface Step {
    data class Node(
        val marker: Marker, val color: Color, val title: String, val time: String?, val subtitle: String?,
        val top: Rail, val bottom: Rail, val tag: String? = null, val stop: Stop? = null,
    ) : Step
    data class Walk(val minutes: Int, val meters: Int, val subtitle: String?) : Step
    data class Ride(val leg: Leg, val index: Int) : Step
}

private fun Leg.isRide() = mode != Mode.WALK

private fun busStopName(name: String) = if (name.endsWith("bus stop", ignoreCase = true)) name else "$name bus stop"

/** The trip as timeline rows; a walk between two rides becomes part of the transfer row. */
private fun steps(route: Route, destination: Place, departAt: LocalTime): List<Step> {
    val legs = route.legs
    val out = mutableListOf<Step>()
    var t = departAt
    var transfer = 0
    fun railOf(leg: Leg?) = if (leg == null) Rail.None else if (leg.isRide()) Rail.Solid(leg.color()) else Rail.Dotted
    fun rideAfter(i: Int): Leg? = legs.getOrNull(i + 1)?.let { n -> if (n.isRide()) n else legs.getOrNull(i + 2)?.takeIf { it.isRide() } }
    fun rideBefore(i: Int): Leg? = legs.getOrNull(i - 1)?.let { p -> if (p.isRide()) p else legs.getOrNull(i - 2)?.takeIf { it.isRide() } }

    // A trip that starts on a platform begins with its boarding row.
    legs.firstOrNull()?.takeIf { !it.isRide() }?.let { first ->
        out += Step.Node(Marker.START, TextPrimary, first.from.name, t.hm(), first.from.local?.takeIf { it != first.from.name },
            Rail.None, railOf(first))
    }
    legs.forEachIndexed { i, leg ->
        if (!leg.isRide()) {
            // Walks between two rides are told in the transfer row.
            val between = legs.getOrNull(i - 1)?.isRide() == true && legs.getOrNull(i + 1)?.isRide() == true
            if (!between) out += Step.Walk(leg.minutes, leg.distanceMeters, if (i == legs.lastIndex) null else "To ${leg.to.name}")
            t = t.plusMinutes(leg.minutes.toLong())
            return@forEachIndexed
        }
        val c = leg.color()
        val bus = leg.mode == Mode.BUS
        val afterTransfer = rideBefore(i) != null
        out += Step.Node(
            if (bus) Marker.BUS_STOP else Marker.STATION, c, if (bus) busStopName(leg.from.name) else leg.from.name, t.hm(),
            when {
                bus -> "Board at the front door, tap your transit card"
                afterTransfer -> "${lineName(leg.line!!)} platform"
                else -> leg.from.local?.takeIf { it != leg.from.name }
            },
            if (i == 0) Rail.None else Rail.Dotted, Rail.Solid(c), stop = if (bus) null else leg.from,
        )
        out += Step.Ride(leg, i)
        t = t.plusMinutes(leg.minutes.toLong())
        val next = rideAfter(i)
        if (next != null) {
            transfer++
            val walk = legs.getOrNull(i + 1)?.takeIf { it.mode == Mode.WALK }
            val where = if (next.mode == Mode.BUS) "stop" else "platform"
            out += Step.Node(
                Marker.TRANSFER, TextPrimary, "Transfer at ${leg.to.name}", t.hm(),
                if (walk != null && walk.minutes > 0) "Walk ${walk.minutes} min to the ${lineName(next.line!!)} $where."
                else "Change to the ${lineName(next.line!!)}.",
                Rail.Solid(c), Rail.Dotted,
                tag = if (route.transfers == 1) "1 transfer" else "Transfer $transfer of ${route.transfers}",
                stop = if (bus) null else leg.to,
            )
        } else {
            out += Step.Node(
                if (bus) Marker.BUS_STOP else Marker.STATION, c, if (bus) busStopName(leg.to.name) else leg.to.name, t.hm(),
                if (bus) "Get off · tap your card on the way out" else "Get off",
                Rail.Solid(c), Rail.Dotted, stop = if (bus) null else leg.to,
            )
        }
    }
    out += Step.Node(Marker.END, Accent, destination.name, t.hm(), destination.address.takeIf { it.isNotBlank() && it != destination.name },
        Rail.Dotted, Rail.None)
    return out
}

/** "Line 2", "Shinbundang Line", "AREX", "Bus 146". */
private fun lineName(line: Line): String = when {
    line.mode == Mode.BUS -> "Bus ${line.label}"
    line.label.all { it.isDigit() } -> "Line ${line.label}"
    line.label == "AREX" -> "AREX"
    else -> "${line.label} Line"
}

/** "Blue · trunk bus" from the route number, as Seoul colours its buses. */
private fun busKind(line: Line): String? {
    val n = line.label
    return when (line.bus ?: BusType.of(n, null)) {
        BusType.SEOUL_VILLAGE -> "Village bus"
        BusType.NIGHT -> "Night bus"
        BusType.SEOUL_EXPRESS, BusType.GYEONGGI_EXPRESS -> "Red · express bus"
        BusType.METRO_EXPRESS -> "Metropolitan express"
        BusType.GYEONGGI_CITY -> "Gyeonggi bus"
        BusType.SEOUL_CITY -> when {
            Regex("^\\d{3}$").matches(n) -> "Blue · trunk bus"
            Regex("^\\d{4}$").matches(n) -> "Green · branch bus"
            Regex("^\\d{2}$").matches(n) -> "Yellow · circular bus"
            else -> null
        }
    }
}

/** The 28 dp rail column: the line above and below the marker, and the marker itself. */
@Composable
private fun RailColumn(top: Rail, bottom: Rail, marker: @Composable () -> Unit) {
    Box(Modifier.width(28.dp).fillMaxHeight()) {
        Column(Modifier.fillMaxHeight().align(Alignment.Center)) {
            RailPiece(top, Modifier.weight(1f))
            RailPiece(bottom, Modifier.weight(1f))
        }
        Box(Modifier.align(Alignment.Center)) { marker() }
    }
}

@Composable
private fun RailPiece(rail: Rail, modifier: Modifier) {
    when (rail) {
        Rail.None -> Spacer(modifier.width(4.dp))
        Rail.Dotted -> androidx.compose.foundation.Canvas(modifier.width(4.dp)) {
            val w = 3.dp.toPx()
            drawLine(WalkRail, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth = w,
                cap = androidx.compose.ui.graphics.StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, w * 2.2f)))
        }
        is Rail.Solid -> Box(modifier.width(4.dp).glow(rail.color, radius = 8.dp, alpha = 0.7f).background(rail.color))
    }
}

@Composable
private fun Ring(size: Dp, stroke: Dp, color: Color, shape: androidx.compose.ui.graphics.Shape = CircleShape) =
    Box(Modifier.size(size).clip(shape).background(Background).border(stroke, color, shape))

@Composable
private fun NodeRow(step: Step.Node, onStation: (Stop) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 46.dp)
            .then(if (step.stop != null) Modifier.clickable { onStation(step.stop) } else Modifier),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RailColumn(step.top, step.bottom) {
            when (step.marker) {
                Marker.START, Marker.TRANSFER -> Ring(14.dp, 3.dp, TextPrimary)
                Marker.STATION -> Ring(12.dp, 3.dp, step.color)
                Marker.BUS_STOP -> Ring(14.dp, 3.dp, step.color, RoundedCornerShape(4.dp))
                Marker.END -> Icon(GajaIcons.Place, null, tint = Accent, modifier = Modifier.size(22.dp).background(Sheet))
            }
        }
        Column(Modifier.weight(1f).padding(vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(step.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                    if (step.stop != null) Icon(GajaIcons.ChevronRight, "Station info", tint = TextTertiary, modifier = Modifier.size(16.dp))
                }
                step.time?.let { Text(it, color = TextTertiary, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp)) }
            }
            step.subtitle?.let { Text(it, color = TextTertiary, fontSize = 13.sp, lineHeight = 19.sp) }
            step.tag?.let {
                Text(it, color = Background, fontWeight = FontWeight.Bold, fontSize = 11.5.sp,
                    modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(7.dp)).background(Accent).padding(horizontal = 8.dp, vertical = 3.dp))
            }
        }
    }
}

@Composable
private fun WalkRow(step: Step.Walk) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 46.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RailColumn(Rail.Dotted, Rail.Dotted) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(Sheet), contentAlignment = Alignment.Center) {
                Icon(GajaIcons.Walk, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
        }
        Column(Modifier.weight(1f).padding(vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            Row {
                Text("Walk ${step.minutes} min", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                if (step.meters > 0) Text(meters(step.meters), color = TextTertiary, fontSize = 13.sp)
            }
            step.subtitle?.let { Text(it, color = TextTertiary, fontSize = 13.sp, lineHeight = 19.sp) }
        }
    }
}

@Composable
private fun RideRow(leg: Leg, toward: String?, buses: List<BusArrival>?) {
    val line = leg.line!!
    val c = leg.color()
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 96.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RailColumn(Rail.Solid(c), Rail.Solid(c)) {}
        Column(Modifier.weight(1f).padding(vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LineChip(line, size = 24.dp)
                Text(lineName(line), color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                buses?.firstOrNull { !it.estimated }?.let { first ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(GajaIcons.Live, null, tint = Accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (first.minutes == 0) "now" else "in ${first.minutes} min", color = Accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
            Text(buildString {
                append("${leg.from.name} → ${leg.to.name}")
                append(if (leg.stopsKnown) " · ${leg.stopCount} stop${if (leg.stopCount == 1) "" else "s"}" else " · ${leg.minutes} min")
            }, color = TextSecondary, fontSize = 13.5.sp)
            toward?.let { Text(if (it.endsWith("circle")) it else "Toward $it", color = TextTertiary, fontSize = 12.5.sp) }
            if (leg.mode == Mode.BUS) busKind(line)?.let { Text(it, color = TextTertiary, fontSize = 12.5.sp) }
            if (leg.stops.size > 2) ShowStops(leg)
            if (leg.mode == Mode.BUS && !buses.isNullOrEmpty()) NextBuses(buses)
        }
    }
}

/** "Show stops": the stops between boarding and getting off, closed by default. */
@Composable
private fun ShowStops(leg: Leg) {
    val between = leg.stops.drop(1).dropLast(1)
    var open by rememberSaveable(leg) { mutableStateOf(false) }
    Column(Modifier.padding(top = 2.dp)) {
        Row(Modifier.heightIn(min = 28.dp).clip(RoundedCornerShape(8.dp)).clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Icon(GajaIcons.ChevronDown, null, tint = TextSecondary, modifier = Modifier.size(14.dp).graphicsLayer { rotationZ = if (open) 180f else 0f })
            Spacer(Modifier.width(4.dp))
            Text(if (open) "Hide stops" else "Show stops", color = TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
        }
        if (open) Column(Modifier.padding(start = 4.dp, top = 2.dp, bottom = 4.dp)) {
            between.forEach { stop ->
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(leg.color()))
                    Spacer(Modifier.width(10.dp))
                    Text(stop.name, color = TextTertiary, fontSize = 12.5.sp, maxLines = 1)
                }
            }
        }
    }
}

// ---- Live buses ----

/** The "Next buses" card: each bus on the stop display with its seats or crowding. */
@Composable
private fun NextBuses(buses: List<BusArrival>) {
    val live = buses.filterNot { it.estimated }
    val later = buses.filter { it.estimated }
    Column(
        Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card)
            .border(1.dp, Hairline, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("NEXT BUSES", color = TextTertiary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.06.em, modifier = Modifier.weight(1f))
            Text("live", color = TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
        }
        live.forEachIndexed { i, a ->
            if (i > 0) HorizontalDivider(color = Hairline)
            ArrivalRow(a, first = i == 0)
        }
        if (later.isNotEmpty()) Text("Then about " + later.joinToString(" and ") { "${it.minutes}" } + " min, by the timetable",
            color = TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        if (live.any { it.crowding != null } && live.none { it.seatsLeft != null })
            Text("City buses don’t report free seats, so Gaja shows how full the bus is.",
                color = TextTertiary, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArrivalRow(a: BusArrival, first: Boolean) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.width(84.dp)) {
            Text(buildAnnotatedString {
                if (a.minutes == 0) withStyle(SpanStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = if (first) 20.sp else 17.sp)) { append("Now") }
                else {
                    withStyle(SpanStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = if (first) 24.sp else 19.sp)) { append("${a.minutes}") }
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp)) { append(" min") }
                }
            }, color = if (first) Accent else TextPrimary)
            a.stopsAway?.let { n ->
                Text(when (n) { 0 -> "Next stop"; 1 -> "1 stop away"; else -> "$n stops away" }, color = TextTertiary, fontSize = 12.sp, maxLines = 1)
            }
        }
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (a.lastBus) Chip {
                Icon(GajaIcons.Schedule, null, tint = Warning, modifier = Modifier.size(13.dp))
                Text("Last bus tonight", color = TextPrimary)
            }
            when {
                a.seatsLeft != null -> {
                    val n = a.seatsLeft
                    val tint = when { n <= 0 -> Bad; n < 10 -> Warning; else -> Accent }
                    Chip {
                        Icon(GajaIcons.Crowding, null, tint = tint, modifier = Modifier.size(14.dp))
                        Text(if (n <= 0) "No seats" else "$n seat${if (n == 1) "" else "s"} left", color = TextPrimary)
                        Box(Modifier.width(34.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(MeterTrack)) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth((n.toFloat() / BusArrival.EXPRESS_SEATS).coerceIn(0.04f, 1f)).background(tint))
                        }
                    }
                    if (n <= 0) Chip { Text("Wait for the next one", color = TextSecondary) }
                }
                a.crowding != null -> Chip {
                    CrowdMeter(a.crowding)
                    Text(BusArrival.crowdingLabel(a.crowding)!!, color = TextPrimary)
                }
                else -> Chip { Text("No crowding info", color = TextSecondary) }
            }
            if (a.lowFloor) Chip { Text("Low-floor", color = TextSecondary) }
        }
    }
}

@Composable
private fun Chip(content: @Composable () -> Unit) {
    Row(
        Modifier.height(24.dp).clip(RoundedCornerShape(7.dp)).background(ChipBg).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalTextStyle provides androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
        ) { content() }
    }
}

/** Three rising bars, filled to the crowding level: green, amber, red. */
@Composable
private fun CrowdMeter(level: Int) {
    val fill = when (level) { 1 -> Accent; 2 -> Warning; else -> Bad }
    Row(Modifier.height(12.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(6.dp, 9.dp, 12.dp).forEachIndexed { i, h ->
            Box(Modifier.width(4.dp).height(h).clip(RoundedCornerShape(2.dp)).background(if (i < level) fill else MeterTrack))
        }
    }
}

private fun shareText(route: Route, destination: Place, departAt: LocalTime): String = buildString {
    append("${destination.name}: ${route.totalMinutes} min, ${departAt.hm()} – ${departAt.plusMinutes(route.totalMinutes.toLong()).hm()}\n")
    route.legs.forEach { leg ->
        append(if (leg.mode == Mode.WALK) "• Walk ${leg.minutes} min to ${leg.to.name}\n"
            else "• ${lineName(leg.line!!)}: ${leg.from.name} → ${leg.to.name}\n")
    }
}
