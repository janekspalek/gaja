package com.gaja.app.ui.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaja.app.domain.Mode
import com.gaja.app.domain.Place
import com.gaja.app.domain.Route
import com.gaja.app.map.GajaMap
import com.gaja.app.map.MapCamera
import com.gaja.app.map.MapContent
import com.gaja.app.map.color
import com.gaja.app.ui.components.MetaText
import com.gaja.app.ui.components.PrimaryButton
import com.gaja.app.ui.components.RoundIconButton
import com.gaja.app.ui.components.SecondaryButton
import com.gaja.app.ui.components.SheetHandle
import com.gaja.app.ui.components.Tag
import com.gaja.app.ui.components.modeIcon
import com.gaja.app.ui.hm
import com.gaja.app.ui.meters
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.OnAccent
import com.gaja.app.ui.theme.Sheet
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary
import kotlinx.coroutines.delay
import java.time.LocalTime

private const val STEP_MILLIS = 3_000L

@Composable
fun TripScreen(route: Route, destination: Place, onEnd: () -> Unit) {
    val sim = remember(route) { TripSimulation(route, LocalTime.now()) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var auto by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(auto, step) {
        if (auto && !sim.isArrived(step)) { delay(STEP_MILLIS); step++ }
    }

    val current = sim.steps[step]
    val leg = sim.leg(step)
    val arrived = sim.isArrived(step)
    val onWalk = leg.mode == Mode.WALK && !arrived

    Box(Modifier.fillMaxSize().background(Background)) {
        GajaMap(
            content = MapContent(
                legs = route.legs,
                destination = destination.location,
                user = if (onWalk || arrived) current.stop.location else null,
                vehicle = if (!onWalk && !arrived) current.stop.location else null,
                activeLeg = current.legIndex,
            ),
            camera = MapCamera.Center(current.stop.location, zoom = 15.5, pitch = 58.0),
            modifier = Modifier.fillMaxSize(),
            padding = PaddingValues(top = 160.dp, bottom = 420.dp),
        )

        InstructionCard(sim, step, destination, Modifier.statusBarsPadding().padding(16.dp))

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = 460.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Sheet).navigationBarsPadding(),
        ) {
            SheetHandle(Modifier.align(Alignment.CenterHorizontally))
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Arrive ${sim.arrival.hm()}", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        if (arrived) "You've arrived" else "Simulated · ${sim.minutesLeft(step)} min left",
                        color = Accent, fontWeight = FontWeight.SemiBold,
                    )
                }
                RoundIconButton(if (auto) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (auto) "Pause" else "Play",
                    { auto = !auto }, size = 52.dp)
                Spacer(Modifier.width(8.dp))
                RoundIconButton(Icons.Rounded.SkipNext, "Next stop", { if (!arrived) step++ }, size = 52.dp)
            }
            Spacer(Modifier.height(8.dp))
            Timeline(sim, step, destination, Modifier.weight(1f, fill = false))
            if (arrived) PrimaryButton("Done", onEnd, Modifier.fillMaxWidth().padding(20.dp))
            else SecondaryButton("End trip", onEnd, Modifier.fillMaxWidth().padding(20.dp))
        }
    }
}

@Composable
private fun InstructionCard(sim: TripSimulation, step: Int, destination: Place, modifier: Modifier) {
    val leg = sim.leg(step)
    val cur = sim.steps[step]
    val arrived = sim.isArrived(step)
    val (badge, kicker, title, sub) = when {
        arrived -> Quad(Accent, "Trip complete", "You've arrived", destination.name)
        leg.mode == Mode.WALK -> Quad(Stroke, "Walk · ${leg.minutes} min", "Walk to ${leg.to.name}", meters(leg.distanceMeters))
        else -> {
            val left = leg.stopCount - cur.stopIndex
            val next = leg.stops.getOrNull(cur.stopIndex + 1)?.name
            Quad(leg.color(), "${leg.line!!.label.let { if (leg.mode == Mode.SUBWAY && it.length == 1) "Line $it" else it }} · $left stop${if (left == 1) "" else "s"} to go",
                "Get off at ${leg.to.name}", if (left == 1) "Next stop — get ready" else "Next: $next")
        }
    }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Card.copy(alpha = 0.97f))
            .border(1.dp, Stroke, RoundedCornerShape(28.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(18.dp)).background(badge), contentAlignment = Alignment.Center) {
            Icon(if (arrived) Icons.Rounded.Flag else modeIcon(leg.mode), null,
                tint = if (arrived) OnAccent else Color.White, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(kicker, color = TextSecondary, fontSize = 14.sp)
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(sub, color = TextSecondary, fontSize = 14.sp)
        }
    }
}

private data class Quad(val a: Color, val b: String, val c: String, val d: String)

/** Stops of the leg in progress, then the remaining legs in one line each. */
@Composable
private fun Timeline(sim: TripSimulation, step: Int, destination: Place, modifier: Modifier) {
    val cur = sim.steps[step]
    val rows = sim.steps.withIndex().filter { (i, s) ->
        s.legIndex == cur.legIndex || (i > step && sim.route.legs[s.legIndex].mode == Mode.WALK) || i == sim.lastIndex
    }
    LazyColumn(modifier, contentPadding = PaddingValues(horizontal = 20.dp)) {
        itemsIndexed(rows) { _, (i, s) ->
            val leg = sim.route.legs[s.legIndex]
            val passed = i < step
            val now = i == step
            val isLast = i == sim.lastIndex
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) {
                    val c = if (leg.mode == Mode.WALK) TextTertiary else leg.color()
                    Box(Modifier.size(if (now) 22.dp else 12.dp).clip(CircleShape)
                        .background(if (passed) c.copy(alpha = 0.4f) else if (now) Background else c)
                        .border(if (now) 3.dp else 0.dp, if (now) Accent else Color.Transparent, CircleShape))
                }
                Spacer(Modifier.width(14.dp))
                val afterRide = s.legIndex > 0 && sim.route.legs[s.legIndex - 1].mode != Mode.WALK
                val name = when {
                    isLast -> destination.name
                    leg.mode == Mode.WALK && afterRide -> "${leg.from.name} · walk ${leg.minutes} min"
                    leg.mode == Mode.WALK -> "Walk to ${leg.to.name}"
                    else -> s.stop.name
                }
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, color = if (passed) TextTertiary else TextPrimary, fontWeight = if (now) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 17.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    when {
                        now -> Tag("Now")
                        leg.mode == Mode.WALK && afterRide && !passed -> Tag("Get off")
                        i == step + 1 && !isLast -> Tag("Next", color = TextSecondary, background = Stroke)
                    }
                }
                Spacer(Modifier.width(8.dp))
                MetaText(s.time.hm(), color = TextTertiary)
            }
        }
    }
}
