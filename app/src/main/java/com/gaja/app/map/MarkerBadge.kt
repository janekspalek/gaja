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
    val size = if (m.highlighted) 34.dp else 28.dp
    Box(
        Modifier.size(size)
            .then(if (m.highlighted) Modifier.glow(Accent, radius = 10.dp, cornerRadius = 100.dp, alpha = 0.6f) else Modifier)
            .clip(CircleShape)
            .background(if (m.highlighted) Accent else Background.copy(alpha = 0.85f))
            .border(2.dp, if (m.highlighted) Accent else TextPrimary.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(m.label, color = if (m.highlighted) OnAccent else TextPrimary, fontWeight = FontWeight.Bold,
            fontSize = if (m.label.length > 1) 12.sp else 13.sp)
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
