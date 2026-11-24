package com.gaja.app.ui.explore

import androidx.compose.foundation.background
import com.gaja.app.ui.theme.GajaIcons
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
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
import com.gaja.app.ui.theme.DisplayFamily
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
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.EXPLORE) }
    Column(Modifier.fillMaxSize().background(Background)) {
        Box(Modifier.weight(1f)) {
            when (tab) {
                HomeTab.EXPLORE -> Explore(state, usingMock, onSearch, onPlace, onProfile)
                HomeTab.ROUTES -> RecentRoutes(state.recents, onRecent, onSearch)
                HomeTab.SAVED -> Saved(onPlace)
            }
        }
        TabBar(tab) { tab = it }
    }
}

@Composable
private fun Explore(state: JourneyState, usingMock: Boolean, onSearch: () -> Unit, onPlace: (Place) -> Unit, onProfile: () -> Unit) {
    var recenter by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        GajaMap(
            content = MapContent(user = state.userLocation),
            camera = MapCamera.Center(state.mapCenter, zoom = 15.2, pitch = 55.0, token = recenter),
            modifier = Modifier.fillMaxSize(),
            padding = PaddingValues(top = 180.dp, bottom = 360.dp),
        )
        Column(Modifier.statusBarsPadding().padding(top = 12.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                SearchBar(onSearch, Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(Card).border(1.dp, Stroke, CircleShape).clickable(onClick = onProfile),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                        Text("가", color = OnAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shortcuts.forEach { p -> ShortcutChip(p.name, GajaIcons.Place) { onPlace(p) } }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
                RoundIconButton(GajaIcons.MyLocation, "My location", { recenter++ }, tint = Accent, size = 56.dp)
            }
            NearbySheet(state.nearby, usingMock)
        }
    }
}

@Composable
private fun SearchBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.height(64.dp).clip(RoundedCornerShape(24.dp)).background(Card.copy(alpha = 0.96f))
            .border(1.dp, Stroke, RoundedCornerShape(24.dp)).clickable(onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(GajaIcons.Mark, contentDescription = null, tint = Accent, modifier = Modifier.size(36.dp).offset(x = (-4).dp))
        Spacer(Modifier.width(6.dp))
        Text("Where to?", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Row(
            Modifier.clip(RoundedCornerShape(14.dp)).background(Stroke).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(GajaIcons.Schedule, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Now", color = TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ShortcutChip(text: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(Card.copy(alpha = 0.96f))
            .border(1.dp, Stroke, RoundedCornerShape(22.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
private fun NearbySheet(departures: List<Departure>, usingMock: Boolean) {
    var filter by remember { mutableStateOf<Mode?>(null) }
    Column(
        Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Sheet),
    ) {
        SheetHandle(Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Nearby", style = MaterialTheme.typography.headlineMedium)
                MetaText("Gangnam Station · sample data", color = TextTertiary)
            }
            Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Card).padding(4.dp)) {
                listOf(null to "All", Mode.SUBWAY to "Subway", Mode.BUS to "Bus").forEach { (m, label) ->
                    val sel = filter == m
                    Text(
                        label, color = if (sel) OnAccent else TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (sel) Accent else Card)
                            .clickable { filter = m }.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(departures.filter { filter == null || it.line.mode == filter }) { d ->
                HorizontalDivider(color = Stroke)
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LineChip(d.line, size = 34.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.headsign, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        MetaText(d.detail, color = TextTertiary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFamily)) { append("${d.minutes}") }
                            withStyle(SpanStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)) { append(" min") }
                        }, color = Accent)
                        MetaText("then " + d.nextMinutes.joinToString(" · ") + " min", color = TextTertiary)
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
                    Icon(t.icon, null, tint = if (sel) Accent else TextTertiary)
                    Spacer(Modifier.height(2.dp))
                    Text(t.label, color = if (sel) TextPrimary else TextTertiary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun RecentRoutes(recents: List<RecentTrip>, onRecent: (RecentTrip) -> Unit, onSearch: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Routes", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(20.dp))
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

@Composable
private fun Saved(onPlace: (Place) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Saved", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(20.dp))
        // TODO(milestone: saved places): Home / Work and favourites in DataStore.
        MetaText("Saving your own places is coming soon. Popular places:", modifier = Modifier.padding(horizontal = 20.dp), color = TextTertiary)
        Spacer(Modifier.height(8.dp))
        shortcuts.forEach { p ->
            ClickableRow({ onPlace(p) }) {
                Icon(GajaIcons.Place, null, tint = Accent)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                    MetaText(p.address, color = TextTertiary)
                }
            }
        }
    }
}
