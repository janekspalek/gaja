package com.gaja.app.ui.options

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
import com.gaja.app.ui.theme.DisplayFamily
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
) {
    val routes = state.routes
    val loaded = routes as? RoutesState.Loaded
    val fromName = loaded?.result?.from?.name ?: state.from?.name ?: "Current location"
    val toName = loaded?.result?.to?.name ?: state.to?.name ?: ""
    val preview = loaded?.result?.routes?.firstOrNull()

    LazyColumn(
        Modifier.fillMaxSize().background(Background).statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                Spacer(Modifier.width(16.dp))
                Text("Plan trip", style = MaterialTheme.typography.headlineMedium)
            }
        }
        item { FromToCard(fromName, toName, onEditFrom, onEditTo, onSwap) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // TODO(later): time picker; the API support for depart/arrive times is unconfirmed.
                Row(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(Card)
                        .border(1.dp, Stroke, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Leave now", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Icon(GajaIcons.ChevronDown, null, tint = TextTertiary)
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
        item {
            Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(24.dp)).border(1.dp, Stroke, RoundedCornerShape(24.dp))) {
                GajaMap(
                    content = MapContent(legs = preview?.legs.orEmpty(), destination = loaded?.result?.to?.location),
                    camera = MapCamera.Fit(emptyList(), pitch = 45.0, bearing = -15.0, token = preview.hashCode()),
                    modifier = Modifier.fillMaxSize(),
                    interactive = false,
                )
            }
        }
        when (routes) {
            RoutesState.Idle, RoutesState.Loading -> items(3) { SkeletonCard() }
            is RoutesState.Failed -> item { ErrorState(routes.error, onRetry, Modifier.fillMaxWidth()) }
            is RoutesState.Loaded -> items(routes.result.routes, key = { it.id }) { r ->
                RouteCard(r, state.departAt, highlighted = r === routes.result.routes.first()) { onOpen(r) }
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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Card).border(1.dp, Stroke, RoundedCornerShape(24.dp))
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Endpoint(Icons.Rounded.RadioButtonChecked, Accent, "From", from, onFrom)
            HorizontalDivider(color = Stroke, modifier = Modifier.padding(start = 40.dp, top = 4.dp, bottom = 4.dp))
            Endpoint(GajaIcons.Place, TextSecondary, "To", to, onTo)
        }
        RoundIconButton(GajaIcons.Swap, "Swap", onSwap, size = 52.dp)
    }
}

@Composable
private fun Endpoint(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: androidx.compose.ui.graphics.Color, label: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(label, color = TextTertiary, fontSize = 13.sp)
            Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun RouteCard(route: Route, departAt: java.time.LocalTime, highlighted: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Card)
            .border(if (highlighted) 2.dp else 1.dp, if (highlighted) Accent else Stroke, shape)
            .clickable(onClick = onClick).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(buildAnnotatedString {
                withStyle(SpanStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFamily)) { append("${route.totalMinutes}") }
                withStyle(SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold)) { append(" min") }
            })
            Spacer(Modifier.width(12.dp))
            Text("${departAt.hm()} – ${departAt.plusMinutes(route.totalMinutes.toLong()).hm()}", color = TextTertiary, fontSize = 16.sp,
                modifier = Modifier.weight(1f))
            route.tags.firstOrNull()?.let { Tag(it.label()) }
        }
        LegsSummary(route)
        LegBar(route)
    }
}

private fun RouteTag.label() = when (this) {
    RouteTag.FASTEST -> "Fastest"
    RouteTag.FEWEST_TRANSFERS -> "Fewest transfers"
    RouteTag.LEAST_WALKING -> "Least walking"
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LegsSummary(route: Route) {
    FlowRow(verticalArrangement = Arrangement.Center, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        route.legs.forEachIndexed { i, leg ->
            if (i > 0) Icon(GajaIcons.ChevronRight, null, tint = TextTertiary,
                modifier = Modifier.align(Alignment.CenterVertically))
            Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) {
                if (leg.mode == Mode.WALK) {
                    Icon(modeIcon(Mode.WALK), null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                    Text("${leg.minutes}", fontWeight = FontWeight.SemiBold, color = TextSecondary)
                } else {
                    LineChip(leg.line!!, size = 30.dp)
                    if (route.transitLegs.size == 1) {
                        Spacer(Modifier.width(6.dp))
                        Text("${leg.stopCount} stops", color = TextTertiary)
                    }
                }
            }
        }
    }
}

/** Proportional bar: grey for walking, line colour for rides. */
@Composable
fun LegBar(route: Route) {
    Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        route.legs.forEach { leg ->
            Box(Modifier.weight(leg.minutes.coerceAtLeast(1).toFloat()).height(8.dp).clip(CircleShape).background(leg.color()))
        }
    }
}
