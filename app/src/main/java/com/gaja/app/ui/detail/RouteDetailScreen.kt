package com.gaja.app.ui.detail

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.gaja.app.map.ZoomControls
import com.gaja.app.map.rememberMapController
import com.gaja.app.ui.components.GajaSheet
import com.gaja.app.ui.components.fadeAbove
import com.gaja.app.ui.components.rememberGajaSheetState
import com.gaja.app.ui.theme.GajaIcons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaja.app.ui.theme.Numbers
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Place
import com.gaja.app.domain.Route
import com.gaja.app.map.GajaMap
import com.gaja.app.map.MapCamera
import com.gaja.app.map.MapContent
import com.gaja.app.map.color
import com.gaja.app.ui.components.BackButton
import com.gaja.app.ui.components.LineChip
import com.gaja.app.ui.components.MetaText
import com.gaja.app.ui.components.PrimaryButton
import com.gaja.app.ui.components.SheetHandle
import com.gaja.app.ui.components.modeIcon
import com.gaja.app.ui.hm
import com.gaja.app.ui.meters
import com.gaja.app.ui.options.LegBar
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.Sheet
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary
import java.time.LocalTime

@Composable
fun RouteDetailScreen(
    route: Route, destination: Place, departAt: LocalTime, onBack: () -> Unit, onStart: () -> Unit,
    onStation: (com.gaja.app.domain.Stop) -> Unit = {},
) {
    val sheet = rememberGajaSheetState(initialStop = 1)
    val map = rememberMapController()
    BoxWithConstraints(Modifier.fillMaxSize().background(Background)) {
        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        // Peek keeps the summary, leg bar and Start button; the top stop leaves the back button clear.
        val stops = listOf(236.dp + nav, maxHeight * 0.56f, maxHeight - status - 72.dp)
        GajaMap(
            content = MapContent(legs = route.legs, destination = destination.location),
            camera = MapCamera.Fit(emptyList(), pitch = 62.0, bearing = -28.0),
            modifier = Modifier.fillMaxSize(),
            padding = PaddingValues(top = 56.dp, bottom = stops[sheet.stop.coerceAtMost(1)]),
            controller = map,
        )
        BackButton(onBack, Modifier.statusBarsPadding().padding(16.dp))

        Column(Modifier.align(Alignment.BottomCenter)) {
            val (midPx, topPx) = with(LocalDensity.current) { stops[1].toPx() to stops[2].toPx() }
            val showControls by remember(midPx, topPx) { derivedStateOf { fadeAbove(sheet.heightPx, midPx, topPx) > 0.02f } }
            if (showControls) ZoomControls(map, Modifier.align(Alignment.End).padding(16.dp)
                .graphicsLayer { alpha = fadeAbove(sheet.heightPx, midPx, topPx) })
            GajaSheet(sheet, stops) {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(buildAnnotatedString {
                            withStyle(MaterialTheme.typography.headlineLarge.toSpanStyle()) { append("${route.totalMinutes}") }
                            withStyle(Numbers.CardUnit.toSpanStyle()) { append(" min") }
                        })
                        Spacer(Modifier.width(12.dp))
                        MetaText("${departAt.hm()} – ${departAt.plusMinutes(route.totalMinutes.toLong()).hm()} · " +
                            "${route.transfers} transfer${if (route.transfers == 1) "" else "s"} · ${meters(route.distanceMeters)}",
                            Modifier.padding(bottom = 6.dp), color = TextTertiary)
                    }
                    Spacer(Modifier.height(12.dp))
                    LegBar(route)
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp)) {
                    itemsIndexed(route.legs) { _, leg -> LegRow(leg, onStation) }
                    item { ArriveRow(destination.name) }
                }
                PrimaryButton("Start trip", onStart, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp))
            }
        }
    }
}

@Composable
private fun LegRow(leg: Leg, onStation: (com.gaja.app.domain.Stop) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // Timeline rail
        Column(Modifier.width(40.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(if (leg.mode == Mode.WALK) Stroke else leg.color()),
                contentAlignment = Alignment.Center) {
                Icon(modeIcon(leg.mode), null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
            }
            Box(Modifier.width(if (leg.mode == Mode.WALK) 2.dp else 4.dp).weight(1f)
                .background(if (leg.mode == Mode.WALK) Stroke else leg.color()))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(bottom = 20.dp)) {
            if (leg.mode == Mode.WALK) {
                Text("Walk to ${leg.to.name}", style = MaterialTheme.typography.titleMedium)
                MetaText(listOfNotNull("${leg.minutes} min", meters(leg.distanceMeters), leg.to.local).joinToString(" · "), color = TextTertiary)
            } else {
                val stationLink = if (leg.mode == Mode.SUBWAY) Modifier.clickable { onStation(leg.from) } else Modifier
                Row(stationLink, verticalAlignment = Alignment.CenterVertically) {
                    LineChip(leg.line!!, size = 26.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f, fill = false)) {
                        Text("Board at ${leg.from.name}", style = MaterialTheme.typography.titleMedium)
                        // The Korean name, as on the stop's sign.
                        leg.from.local?.let { MetaText(it, color = TextSecondary) }
                    }
                    if (leg.mode == Mode.SUBWAY) Icon(GajaIcons.ChevronRight, "Station info", tint = TextTertiary, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(4.dp))
                val next = leg.stops.getOrNull(1)?.name
                MetaText(buildString {
                    append(if (leg.stopsKnown) "${leg.stopCount} stop${if (leg.stopCount == 1) "" else "s"} · ${leg.minutes} min" else "${leg.minutes} min")
                    if (next != null && leg.stops.size > 2) append(" · toward $next")
                }, color = TextTertiary)
                if (leg.stops.size > 2) {
                    MetaText(leg.stops.drop(1).dropLast(1).joinToString(" · ") { it.name }, color = TextSecondary,
                        modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text("Get off at ${leg.to.name}", color = Accent, fontWeight = FontWeight.SemiBold,
                    modifier = if (leg.mode == Mode.SUBWAY) Modifier.clickable { onStation(leg.to) } else Modifier)
                leg.to.local?.let { MetaText(it, color = TextSecondary) }
            }
        }
    }
}

@Composable
private fun ArriveRow(name: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Flag, null, tint = Background, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        Text("Arrive at $name", style = MaterialTheme.typography.titleMedium)
    }
}
