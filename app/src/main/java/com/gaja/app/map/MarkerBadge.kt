package com.gaja.app.map

import com.gaja.app.ui.components.glow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/** "You are here": glowing accent dot with a white ring inside a soft translucent halo. */
@androidx.compose.runtime.Composable
fun UserPuck() {
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier.size(64.dp).clip(CircleShape)
            .background(com.gaja.app.ui.theme.Accent.copy(alpha = 0.16f)),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.size(20.dp)
                .glow(com.gaja.app.ui.theme.Accent, radius = 8.dp, cornerRadius = 10.dp, alpha = 0.8f)
                .clip(CircleShape).background(androidx.compose.ui.graphics.Color.White).padding(3.dp)
                .clip(CircleShape).background(com.gaja.app.ui.theme.Accent),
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
