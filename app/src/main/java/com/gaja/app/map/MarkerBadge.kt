package com.gaja.app.map

import com.gaja.app.ui.components.glow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.OnAccent
import com.gaja.app.ui.theme.TextPrimary

/** Numbered pin used for station exits (the design's white-ring circles; green when highlighted). */
@Composable
fun MarkerBadge(m: MapMarker) {
    val size = if (m.highlighted) 26.dp else 22.dp
    Box(
        Modifier.size(size)
            .then(if (m.highlighted) Modifier.glow(Accent, radius = 10.dp, cornerRadius = 100.dp, alpha = 0.6f) else Modifier)
            .clip(CircleShape)
            .background(if (m.highlighted) Accent else Background.copy(alpha = 0.85f))
            .border(1.6.dp, if (m.highlighted) Accent else TextPrimary.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(m.label, color = if (m.highlighted) OnAccent else TextPrimary, fontWeight = FontWeight.Bold,
            fontSize = if (m.label.length > 1) 10.sp else 11.sp)
    }
}

/**
 * "You are here", as in the designs: an accent dot with a white ring inside a soft translucent
 * halo. A second ring swells out of the dot and fades, once every 2.4 s, so the marker reads as
 * live. With a [heading] (compass degrees from north) a beam fans out the way the phone faces;
 * [mapBearing] is how far the map itself is rotated, so the beam keeps pointing at the real world.
 */
@Composable
fun UserPuck(heading: Float? = null, mapBearing: Float = 0f) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearOutSlowInEasing), RepeatMode.Restart),
        label = "pulseProgress",
    )

    // The beam's screen angle, kept unwrapped so crossing north turns the short way round.
    val beam = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    val screenAngle = heading?.let { Heading.onScreen(it, mapBearing) }
    LaunchedEffect(screenAngle) {
        if (screenAngle == null) return@LaunchedEffect
        val to = beam.value + Heading.delta(Heading.normalize(beam.value), screenAngle)
        if (placed) beam.animateTo(to, tween(180)) else { beam.snapTo(to); placed = true }
    }

    Box(Modifier.size(112.dp).semantics { contentDescription = "Your location" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val halo = 34.dp.toPx()
            drawCircle(Accent.copy(alpha = 0.16f), halo, c)
            // The pulse: from the dot's edge out past the halo, fading as it goes.
            val from = 10.dp.toPx(); val to = 46.dp.toPx()
            val reach = from + (to - from) * pulse
            drawCircle(Accent.copy(alpha = 0.30f * (1f - pulse)), reach, c)
            drawCircle(Accent.copy(alpha = 0.6f * (1f - pulse)), reach, c, style = Stroke(1.5.dp.toPx()))
            if (heading != null) rotate(beam.value, c) {
                val r = 50.dp.toPx()
                val wedge = Path().apply {
                    moveTo(c.x, c.y)
                    arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), -90f - 34f, 68f, false)
                    close()
                }
                drawPath(wedge, Brush.radialGradient(
                    colorStops = arrayOf(0.1f to Accent.copy(alpha = 0.85f), 0.7f to Accent.copy(alpha = 0.35f), 1f to Accent.copy(alpha = 0f)),
                    center = c, radius = r,
                ))
            }
        }
        Box(
            Modifier.size(20.dp)
                .glow(Accent, radius = 8.dp, cornerRadius = 10.dp, alpha = 0.8f)
                .clip(CircleShape).background(Color.White).padding(3.dp)
                .clip(CircleShape).background(Accent),
        )
    }
}

/** Destination: a glowing accent teardrop pin with a dark centre. Anchor its bottom tip on the point. */
@Composable
fun DestinationPin() {
    androidx.compose.foundation.Canvas(
        Modifier.size(width = 30.dp, height = 40.dp)
            .glow(Accent, radius = 10.dp, cornerRadius = 15.dp, alpha = 0.45f),
    ) {
        val w = size.width; val h = size.height; val r = w / 2f
        val pin = androidx.compose.ui.graphics.Path().apply {
            moveTo(r, h)
            cubicTo(r * 0.55f, h * 0.78f, 0f, h * 0.55f, 0f, r)
            arcTo(androidx.compose.ui.geometry.Rect(0f, 0f, w, w), 180f, 180f, false)
            cubicTo(w, h * 0.55f, r * 1.45f, h * 0.78f, r, h)
            close()
        }
        drawPath(pin, Accent)
        drawCircle(Background, radius = r * 0.36f, center = androidx.compose.ui.geometry.Offset(r, r))
    }
}
