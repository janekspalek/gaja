package com.gaja.app.ui.explore

import com.gaja.app.ui.components.glow
import androidx.compose.foundation.background
import com.gaja.app.ui.theme.GajaIcons
import com.gaja.app.domain.SavedKind
import com.gaja.app.domain.SavedPlace
import com.gaja.app.ui.saved.SavedTab
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.gaja.app.map.ZoomControls
import com.gaja.app.map.rememberMapController
import com.gaja.app.ui.components.GajaSheet
import com.gaja.app.ui.components.GajaSheetState
import com.gaja.app.ui.components.fadeAbove
import com.gaja.app.ui.components.rememberGajaSheetState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaja.app.ui.theme.Numbers
import com.gaja.app.domain.Departure
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Place
import com.gaja.app.map.GajaMap
import com.gaja.app.map.MapCamera
import com.gaja.app.map.MapContent
import com.gaja.app.ui.components.ClickableRow
import com.gaja.app.ui.components.EmptyState
import com.gaja.app.ui.components.FilterPill
import com.gaja.app.ui.components.LineChip
import com.gaja.app.ui.components.MetaText
import com.gaja.app.ui.components.RoundIconButton
import com.gaja.app.ui.components.SheetHandle
import com.gaja.app.ui.journey.JourneyState
import com.gaja.app.ui.journey.RecentTrip
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.OnAccent
import com.gaja.app.ui.theme.Sheet
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary

enum class HomeTab(val label: String, val iconRes: Int) {
    EXPLORE("Explore", com.gaja.app.R.drawable.ic_map),
    ROUTES("Routes", com.gaja.app.R.drawable.ic_route),
    TICKETS("Tickets", com.gaja.app.R.drawable.ic_ticket),
    SAVED("Saved", com.gaja.app.R.drawable.ic_star),
    ;
    val icon: ImageVector @Composable get() = ImageVector.vectorResource(iconRes)
}

/** Quick destinations on Explore. They match prepared mock trips so the demo always has routes. */
private val shortcuts = listOf(
    Place("coex", "COEX Mall", "Samseong-dong", LatLng(37.5116, 127.0595)),
    Place("gyeongbokgung", "Gyeongbokgung", "Jongno-gu", LatLng(37.5796, 126.9770)),
    Place("myeongdong", "Myeongdong", "Jung-gu", LatLng(37.5636, 126.9850)),
    Place("jamsil", "Jamsil Stn.", "Songpa-gu", LatLng(37.5133, 127.1001)),
)

@Composable
fun HomeScreen(
    state: JourneyState,
    usingMock: Boolean,
    onSearch: () -> Unit,
    onPlace: (Place) -> Unit,
    onRecent: (RecentTrip) -> Unit,
    onProfile: () -> Unit,
    onStation: (String) -> Unit,
    onOpenSaved: (SavedPlace) -> Unit,
    onSetSlot: (SavedKind) -> Unit,
    onAddPlace: () -> Unit,
    onRename: (SavedPlace, String) -> Unit,
    onRemove: (SavedPlace) -> Unit,
    onClearRecents: () -> Unit,
    onClearRides: () -> Unit,
    onRefreshNearby: () -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.EXPLORE) }
    Column(Modifier.fillMaxSize().background(Background)) {
        Box(Modifier.weight(1f)) {
            when (tab) {
                HomeTab.EXPLORE -> Explore(state, usingMock, onSearch, onPlace, onProfile, onStation, onOpenSaved, onSetSlot, onRefreshNearby)
                HomeTab.ROUTES -> RecentRoutes(state.recents, onRecent, onSearch, onClearRecents)
                HomeTab.TICKETS -> com.gaja.app.ui.tickets.TicketsTab(state.rides, onSearch, onClearRides)
                HomeTab.SAVED -> SavedTab(state.saved, shortcuts, onOpenSaved, onSetSlot, onAddPlace, onRename, onRemove, onPlace)
            }
        }
        TabBar(tab) { tab = it }
    }
}

@Composable
private fun Explore(
    state: JourneyState, usingMock: Boolean, onSearch: () -> Unit, onPlace: (Place) -> Unit, onProfile: () -> Unit,
    onStation: (String) -> Unit, onOpenSaved: (SavedPlace) -> Unit, onSetSlot: (SavedKind) -> Unit,
    onRefreshNearby: () -> Unit,
) {
    var recenter by remember { mutableIntStateOf(0) }
    // Refresh live arrivals once a minute while Explore is on screen.
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(60_000); onRefreshNearby() } }
    val sheet = rememberGajaSheetState(initialStop = 1)
    val map = rememberMapController()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Peek shows the header; the top stop leaves the search bar and chips in view.
        val stops = listOf(112.dp, 340.dp, (maxHeight - if (state.outsideSeoul) 262.dp else 196.dp).coerceAtLeast(400.dp))
        GajaMap(
            content = MapContent(user = state.seoulUser),
            camera = MapCamera.Center(state.mapCenter, zoom = 15.2, pitch = 55.0, token = recenter),
            modifier = Modifier.fillMaxSize(),
            padding = PaddingValues(top = 180.dp, bottom = stops[sheet.stop.coerceAtMost(1)] + 20.dp),
            controller = map,
        )
        Column(Modifier.statusBarsPadding().padding(top = 12.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                SearchBar(onSearch, Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(54.dp).clip(CircleShape).background(Card).border(1.dp, Stroke, CircleShape).clickable(onClick = onProfile),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                        Text("가", color = OnAccent, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val homeIcon = ImageVector.vectorResource(com.gaja.app.R.drawable.ic_home)
                val workIcon = ImageVector.vectorResource(com.gaja.app.R.drawable.ic_work)
                state.home?.let { h -> ShortcutChip("Home", homeIcon, state.homeMinutes?.let { "$it min" }) { onOpenSaved(h) } }
                    ?: ShortcutChip("Home", homeIcon, "Set", trailingAccent = true) { onSetSlot(SavedKind.HOME) }
                state.work?.let { w -> ShortcutChip("Work", workIcon, state.workMinutes?.let { "$it min" }) { onOpenSaved(w) } }
                    ?: ShortcutChip("Work", workIcon, "Set", trailingAccent = true) { onSetSlot(SavedKind.WORK) }
                shortcuts.forEach { p -> ShortcutChip(p.name, GajaIcons.Place) { onPlace(p) } }
            }
            if (state.outsideSeoul) {
                Spacer(Modifier.height(10.dp))
                OutsideSeoulNote(Modifier.padding(horizontal = 16.dp))
            }
        }
        Column(Modifier.align(Alignment.BottomCenter)) {
            val density = LocalDensity.current
            val (midPx, topPx) = with(density) { stops[1].toPx() to stops[2].toPx() }
            // Gone once faded out, so the hidden buttons can't catch taps meant for the chips.
            val showControls by remember(midPx, topPx) { derivedStateOf { fadeAbove(sheet.heightPx, midPx, topPx) > 0.02f } }
            if (showControls) Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                    .graphicsLayer { alpha = fadeAbove(sheet.heightPx, midPx, topPx) },
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(Modifier.weight(1f)) { if (state.nearby.any { it.live }) LivePill(liveVehicleCount(state.nearby)) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    ZoomControls(map)
                    RoundIconButton(GajaIcons.MyLocation, "My location", { recenter++ }, tint = Accent)
                }
            }
            NearbySheet(sheet, stops, state.nearby, nearbySubtitle(state), linked = state.nearbyStation != null) { state.nearbyStation?.let { onStation(it.id) } }
        }
    }
}

@Composable
private fun SearchBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.height(56.dp).clip(RoundedCornerShape(22.dp)).background(Card.copy(alpha = 0.96f))
            .border(1.dp, Stroke, RoundedCornerShape(22.dp)).clickable(onClick = onClick).padding(start = 14.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(GajaIcons.Mark, contentDescription = null, tint = Accent, modifier = Modifier.size(30.dp).offset(x = (-2).dp))
        Spacer(Modifier.width(6.dp))
        Text("Where to?", color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, letterSpacing = (-0.3).sp, modifier = Modifier.weight(1f))
        Row(
            Modifier.height(31.dp).clip(RoundedCornerShape(16.dp)).background(Stroke).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(GajaIcons.Schedule, null, tint = TextSecondary, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text("Now", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ShortcutChip(text: String, icon: ImageVector, trailing: String? = null, trailingAccent: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.height(37.dp).clip(RoundedCornerShape(19.dp)).background(Card.copy(alpha = 0.96f))
            .border(1.dp, Stroke, RoundedCornerShape(19.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
        trailing?.let {
            Spacer(Modifier.width(6.dp))
            Text(it, color = if (trailingAccent) Accent else TextTertiary, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun NearbySheet(
    sheet: GajaSheetState, stops: List<androidx.compose.ui.unit.Dp>, departures: List<Departure>, subtitle: String,
    linked: Boolean, onStation: () -> Unit,
) {
    var filter by remember { mutableStateOf<Mode?>(null) }
    GajaSheet(sheet, stops) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(enabled = linked, onClick = onStation)) {
                Text("Nearby", style = MaterialTheme.typography.headlineMedium)
                MetaText(subtitle, color = TextTertiary)
            }
            Row(Modifier.height(35.dp).clip(RoundedCornerShape(12.dp)).background(Card).padding(4.dp)) {
                listOf(null to "All", Mode.SUBWAY to "Subway", Mode.BUS to "Bus").forEach { (m, label) ->
                    val sel = filter == m
                    Text(
                        label, color = if (sel) OnAccent else TextSecondary, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.fillMaxHeight().then(if (sel) Modifier.glow(Accent, radius = 8.dp, cornerRadius = 9.dp, alpha = 0.35f) else Modifier)
                            .clip(RoundedCornerShape(9.dp)).background(if (sel) Accent else Card)
                            .clickable { filter = m }.wrapContentHeight().padding(horizontal = 12.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(departures.filter { filter == null || it.line.mode == filter }) { d ->
                HorizontalDivider(color = Stroke)
                Row(Modifier.fillMaxWidth().height(57.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    LineChip(d.line, size = 23.dp, wide = true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.headsign, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        MetaText(d.detail, color = TextTertiary, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // The live mark only for real stop-display times, never for sample data.
                            if (d.live) {
                                Icon(GajaIcons.Live, null, tint = Accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(buildAnnotatedString {
                                if (d.minutes == 0) withStyle(Numbers.ListUnit.toSpanStyle()) { append("Now") }
                                else {
                                    withStyle(Numbers.List.toSpanStyle()) { append("${d.minutes}") }
                                    withStyle(Numbers.ListUnit.toSpanStyle()) { append(" min") }
                                }
                            }, color = if (d.live) Accent else TextSecondary)
                        }
                        if (d.nextMinutes.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            MetaText("then " + d.nextMinutes.joinToString(" · ") + " min", color = TextTertiary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabBar(selected: HomeTab, onSelect: (HomeTab) -> Unit) {
    Column(Modifier.background(Sheet)) {
        HorizontalDivider(color = Stroke)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 8.dp)) {
            HomeTab.entries.forEach { t ->
                val sel = t == selected
                Column(
                    Modifier.weight(1f).clickable { onSelect(t) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(t.icon, null, tint = if (sel) Accent else TextTertiary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(t.label, color = if (sel) TextPrimary else TextTertiary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun RecentRoutes(recents: List<RecentTrip>, onRecent: (RecentTrip) -> Unit, onSearch: () -> Unit, onClear: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Routes", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).padding(vertical = 20.dp))
            if (recents.isNotEmpty()) androidx.compose.material3.TextButton(onClear) { Text("Clear", color = TextTertiary) }
        }
        if (recents.isEmpty()) {
            EmptyState(Icons.Rounded.History, "No recent routes", "Trips you plan show up here so you can run them again.",
                Modifier.fillMaxWidth()) { com.gaja.app.ui.components.PrimaryButton("Plan a trip", onSearch) }
        } else {
            LazyColumn {
                items(recents) { r ->
                    ClickableRow({ onRecent(r) }) {
                        Icon(Icons.Rounded.History, null, tint = TextTertiary)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.to.name, style = MaterialTheme.typography.titleMedium)
                            MetaText("from ${r.from.name}", color = TextTertiary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = TextTertiary)
                    }
                    HorizontalDivider(color = Stroke, modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }
}

/** Vehicles due within 15 minutes on the Nearby board (sample data). */
private fun liveVehicleCount(departures: List<Departure>) =
    departures.filter { it.live }.sumOf { d -> (listOf(d.minutes) + d.nextMinutes).count { it <= 15 } }

@Composable
private fun LivePill(count: Int) {
    Row(
        Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(Card.copy(alpha = 0.96f))
            .border(1.dp, Stroke, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(GajaIcons.Live, null, tint = Accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text("Live · $count vehicles nearby", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * "서울광장 stop · 2 min walk" for the closest live bus stop, else "Gangnam Station · 2 min walk  ›"
 * (or the distance when the closest sample station is far away). The chevron marks a station link.
 */
private fun nearbySubtitle(state: JourneyState): String {
    // Streets are rarely straight: assume 30% detour at 80 m a minute.
    fun walk(d: Double): String {
        val min = kotlin.math.ceil(d * 1.3 / 80.0).toInt().coerceAtLeast(1)
        return if (min <= 30) "$min min walk" else "%.1f km away".format(d / 1000.0)
    }
    val chevron = if (state.nearbyStation != null) "  ›" else ""
    state.nearbyStop?.let {
        // Stops named after a station read fine without "stop": "City Hall Station · 2 min walk".
        val name = if (it.name.endsWith("Station")) it.name else "${it.name} stop"
        return "$name · ${walk(it.distanceMeters.toDouble())}$chevron"
    }
    val st = state.nearbyStation ?: return ""
    val name = if (st.name.endsWith("Station")) st.name else "${st.name} Station"
    return "$name · ${walk(state.nearbyDistanceMeters ?: 0.0)}$chevron"
}

/** Shown when the location fix is outside Seoul: trips then start at Seoul City Hall. */
@Composable
private fun OutsideSeoulNote(modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Card.copy(alpha = 0.96f))
            .border(1.dp, Stroke, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(GajaIcons.Place, null, tint = Accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text("You're outside Seoul", style = MaterialTheme.typography.labelLarge)
            MetaText("Gaja covers Seoul, so trips start at Seoul City Hall.", color = TextTertiary,
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
