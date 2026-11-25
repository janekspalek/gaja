package com.gaja.app.ui.options

import com.gaja.app.ui.components.glow
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.Stroke2
import androidx.compose.ui.unit.em
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import com.gaja.app.ui.theme.GajaIcons
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaja.app.ui.theme.Numbers
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Route
import com.gaja.app.domain.RoutePreference
import com.gaja.app.domain.RouteTag
import com.gaja.app.map.GajaMap
import com.gaja.app.map.MapCamera
import com.gaja.app.map.MapContent
import com.gaja.app.map.color
import com.gaja.app.ui.components.BackButton
import com.gaja.app.ui.components.ErrorState
import com.gaja.app.ui.components.FilterPill
import com.gaja.app.ui.components.LineChip
import com.gaja.app.ui.components.RoundIconButton
import com.gaja.app.ui.components.SkeletonCard
import com.gaja.app.ui.components.Tag
import com.gaja.app.ui.components.modeIcon
import com.gaja.app.ui.hm
import com.gaja.app.ui.journey.JourneyState
import com.gaja.app.ui.journey.RoutesState
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary

@Composable
fun RouteOptionsScreen(
    state: JourneyState,
    onBack: () -> Unit,
    onEditFrom: () -> Unit,
    onEditTo: () -> Unit,
    onSwap: () -> Unit,
    onPreference: (RoutePreference) -> Unit,
    onRetry: () -> Unit,
    onOpen: (Route) -> Unit,
    onRefreshWaits: () -> Unit = {},
    onDemo: (() -> Unit)? = null,
    onSaved: (() -> Unit)? = null,
) {
    // Live bus waits change by the minute; refresh while the list is on screen.
    androidx.compose.runtime.LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(45_000); onRefreshWaits() } }
    val routes = state.routes
    val loaded = routes as? RoutesState.Loaded
    val fromName = loaded?.result?.from?.name ?: state.from?.name ?: if (state.outsideSeoul) "Seoul City Hall" else "Current location"
    val toName = loaded?.result?.to?.name ?: state.to?.name ?: ""
    val preview = loaded?.result?.routes?.firstOrNull()

    LazyColumn(
        Modifier.fillMaxSize().background(Background).statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                Spacer(Modifier.width(10.dp))
                Text("Plan trip", style = MaterialTheme.typography.titleLarge)
            }
        }
        item { FromToCard(fromName, toName, onEditFrom, onEditTo, onSwap) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // TODO(later): time picker; the API support for depart/arrive times is unconfirmed.
                Row(
                    Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(Card)
                        .border(1.5.dp, Stroke, RoundedCornerShape(18.dp)).padding(start = 14.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Leave now", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(2.dp))
                    Icon(GajaIcons.ChevronDown, null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                }
                RoutePreference.entries.forEach { p ->
                    FilterPill(p.label(), state.preference == p, { onPreference(p) })
                }
            }
        }
        if (loaded?.result?.isSample == true) {
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Info, null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sample data: showing the nearest prepared trip.", color = TextTertiary, fontSize = 13.sp)
                }
            }
        }
        if (routes is RoutesState.Failed) {
            // Errors take the page, as in the E1–E4 designs; there is no route to preview.
            item {
                Box(Modifier.fillParentMaxHeight(0.72f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ErrorState(routes.error, onRetry, destination = toName, onEditTo = onEditTo, onDemo = onDemo, onSaved = onSaved)
                }
            }
            return@LazyColumn
        }
        item {
            val shape = RoundedCornerShape(22.dp)
            if (loaded == null) Box(Modifier.fillMaxWidth().height(142.dp).clip(shape).background(com.gaja.app.ui.components.shimmer()))
            else Box(Modifier.fillMaxWidth().height(142.dp).clip(shape).border(1.dp, Stroke, shape)) {
                GajaMap(
                    content = MapContent(
                        legs = preview?.legs.orEmpty(), destination = loaded.result.to.location,
                        // Show "you are here" at the start when the trip begins at the current location.
                        user = if (state.from == null && !state.outsideSeoul) loaded.result.from.location else null,
                    ),
                    camera = MapCamera.Fit(emptyList(), pitch = 45.0, bearing = -15.0, token = preview.hashCode()),
                    modifier = Modifier.fillMaxSize(),
                    interactive = false,
                )
            }
        }
        when (routes) {
            RoutesState.Idle, RoutesState.Loading -> {
                item {
                    Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.CircularProgressIndicator(Modifier.size(16.dp), color = Accent, trackColor = Stroke2, strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Finding routes…", color = TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
                items(3) { SkeletonCard() }
            }
            is RoutesState.Failed -> Unit
            is RoutesState.Loaded -> items(routes.result.routes, key = { it.id }) { r ->
                RouteCard(r, state.departAt, state.waits(r), highlighted = r === routes.result.routes.first()) { onOpen(r) }
            }
        }
    }
}

private fun RoutePreference.label() = when (this) {
    RoutePreference.BEST -> "Best"
    RoutePreference.SUBWAY -> "Subway"
    RoutePreference.BUS -> "Bus"
}

@Composable
private fun FromToCard(from: String, to: String, onFrom: () -> Unit, onTo: () -> Unit, onSwap: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(111.dp).clip(RoundedCornerShape(22.dp)).background(Card)
            .border(1.dp, Stroke, RoundedCornerShape(22.dp)).padding(end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
            // Dotted connector between the two pins, centred 24dp in from the card edge.
            Canvas(Modifier.padding(start = 23.dp).width(2.dp).fillMaxHeight().padding(vertical = 38.dp)) {
                val dot = 2.dp.toPx(); var y = 0f
                while (y < size.height) { drawCircle(TextTertiary, dot / 2, Offset(size.width / 2, y + dot / 2)); y += dot * 2.5f }
            }
            Column(Modifier.fillMaxSize()) {
                Endpoint(true, "From", from, onFrom, Modifier.weight(1f))
                HorizontalDivider(color = Stroke, modifier = Modifier.padding(start = 45.dp))
                Endpoint(false, "To", to, onTo, Modifier.weight(1f))
            }
        }
        RoundIconButton(GajaIcons.Swap, "Swap", onSwap, background = Stroke2, bordered = false)
    }
}

@Composable
private fun Endpoint(origin: Boolean, label: String, value: String, onClick: () -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            if (origin) Box(Modifier.size(14.dp).clip(CircleShape).border(3.5.dp, Accent, CircleShape))
            else Icon(GajaIcons.Place, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.offset(x = (-3).dp)) {
            Text(label, color = TextTertiary, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun RouteCard(route: Route, departAt: java.time.LocalTime, waits: List<com.gaja.app.domain.BusArrival>?, highlighted: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.fillMaxWidth()
            .then(if (highlighted) Modifier.glow(Accent, radius = 16.dp, cornerRadius = 22.dp, alpha = 0.32f, spread = 2.dp) else Modifier)
            .clip(shape).background(Card)
            .border(if (highlighted) 2.dp else 1.dp, if (highlighted) Accent else Stroke, shape)
            .clickable(onClick = onClick).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(buildAnnotatedString {
                withStyle(Numbers.Card.toSpanStyle()) { append("${route.totalMinutes}") }
                withStyle(Numbers.CardUnit.toSpanStyle()) { append(" min") }
            })
            Spacer(Modifier.width(9.dp))
            Text("${departAt.hm()} – ${departAt.plusMinutes(route.totalMinutes.toLong()).hm()}", color = TextTertiary,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp), modifier = Modifier.weight(1f))
            route.tags.firstOrNull()?.let { Tag(it.label()) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { LegsSummary(route) }
            waits?.firstOrNull()?.let { first ->
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(GajaIcons.Live, null, tint = Accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (first.minutes == 0) "arriving" else "in ${first.minutes} min", color = Accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    // The same bus number's later departures, for riders who can't make the first.
                    laterBuses(waits)?.let { Text(it, color = TextTertiary, fontSize = 12.sp) }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { LegBar(route) }
            if (route.estimatedFareWon > 0) {
                Spacer(Modifier.width(10.dp))
                Text("₩" + "%,d".format(route.estimatedFareWon), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                    color = TextSecondary, letterSpacing = (-0.01).em)
            }
        }
    }
}

/** "then 23 · ~33 min": the buses after the first; "~" marks times projected from the schedule. */
fun laterBuses(waits: List<com.gaja.app.domain.BusArrival>, max: Int = 2): String? =
    waits.drop(1).take(max).takeIf { it.isNotEmpty() }
        ?.joinToString(" · ", prefix = "then ", postfix = " min") { (if (it.estimated) "~" else "") + it.minutes }

private fun RouteTag.label() = when (this) {
    RouteTag.FASTEST -> "Fastest"
    RouteTag.FEWEST_TRANSFERS -> "Fewest transfers"
    RouteTag.LEAST_WALKING -> "Least walking"
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LegsSummary(route: Route) {
    FlowRow(verticalArrangement = Arrangement.Center, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        route.legs.forEachIndexed { i, leg ->
            if (i > 0) Icon(GajaIcons.ChevronRight, null, tint = TextTertiary,
                modifier = Modifier.size(14.dp).align(Alignment.CenterVertically))
            Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) {
                if (leg.mode == Mode.WALK) {
                    Icon(modeIcon(Mode.WALK), null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Text("${leg.minutes}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextSecondary)
                } else {
                    LineChip(leg.line!!, size = 24.dp)
                    if (route.transitLegs.size == 1) {
                        Spacer(Modifier.width(6.dp))
                        Text(if (!leg.stopsKnown) "${leg.minutes} min" else "${leg.stopCount} stops", color = TextTertiary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** Proportional bar: grey for walking, line colour (with a soft glow) for rides. */
@Composable
fun LegBar(route: Route) {
    Row(Modifier.fillMaxWidth().height(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        route.legs.forEach { leg ->
            val c = leg.color()
            Box(
                Modifier.weight(leg.minutes.coerceAtLeast(1).toFloat()).height(5.dp)
                    .then(if (leg.mode != Mode.WALK) Modifier.glow(c, radius = 7.dp, cornerRadius = 3.dp, alpha = 0.75f, spread = 1.dp) else Modifier)
                    .clip(CircleShape).background(c),
            )
        }
    }
}
