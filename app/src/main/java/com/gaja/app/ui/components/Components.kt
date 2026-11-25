package com.gaja.app.ui.components

import androidx.compose.animation.core.RepeatMode
import com.gaja.app.ui.theme.GajaIcons
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Subway
import androidx.compose.material.icons.rounded.WrongLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.gaja.app.domain.Line
import com.gaja.app.domain.Mode
import com.gaja.app.domain.TransitError
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.AccentDim
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.LineColors
import com.gaja.app.ui.theme.OnAccent
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.Stroke2
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary

fun Line.color(): Color = when (mode) {
    Mode.SUBWAY -> LineColors.subway(key)
    Mode.BUS -> LineColors.bus(key)
    Mode.WALK -> LineColors.Walk
}

/**
 * Line badge as in the designs: subway lines are round ("2") or, in departure lists, a short
 * pill ([wide]); named subway lines are pills ("Shinbundang"); buses are rounded rectangles ("146").
 */
@Composable
fun LineChip(line: Line, modifier: Modifier = Modifier, size: Dp = 24.dp, wide: Boolean = false) {
    val single = line.mode == Mode.SUBWAY && line.label.length == 1
    val shape = when {
        line.mode == Mode.BUS -> RoundedCornerShape(size * 0.28f)
        else -> CircleShape
    }
    Box(
        modifier
            .height(size)
            .then(if (single && !wide) Modifier.width(size) else Modifier.widthIn(min = size * 1.45f))
            .clip(shape)
            .background(line.color())
            .padding(horizontal = if (single && !wide) 0.dp else size * 0.3f),
        contentAlignment = Alignment.Center,
    ) {
        Text(line.label, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.55f).sp,
            letterSpacing = (-0.02).em, maxLines = 1)
    }
}

@Composable
fun modeIcon(mode: Mode): ImageVector = when (mode) {
    Mode.WALK -> GajaIcons.Walk
    Mode.SUBWAY -> GajaIcons.Train
    Mode.BUS -> GajaIcons.Bus
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.then(if (enabled) Modifier.glow(Accent, radius = 18.dp, cornerRadius = 28.dp, alpha = 0.3f) else Modifier).height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
    ) { Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = (-0.2).sp) }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.height(44.dp), shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, Stroke2), contentPadding = PaddingValues(horizontal = 20.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = (-0.1).sp) }
}

/** Circular icon button on a card background (back, swap, locate...). */
@Composable
fun RoundIconButton(
    icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    tint: Color = TextPrimary, size: Dp = 44.dp, background: Color = Card, bordered: Boolean = true,
) {
    Box(
        modifier.size(size).clip(CircleShape).background(background)
            .then(if (bordered) Modifier.border(1.dp, Stroke, CircleShape) else Modifier).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}

@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) =
    RoundIconButton(GajaIcons.ArrowBack, "Back", onClick, modifier)

/** Selectable filter pill (Best / Subway / Bus, All / Subway / Bus). */
@Composable
fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) AccentDim else Card)
            .border(1.5.dp, if (selected) Accent else Stroke, RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Accent else TextPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Tag(text: String, modifier: Modifier = Modifier, color: Color = Accent, background: Color = AccentDim) {
    Text(
        text, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(background).padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
fun SheetHandle(modifier: Modifier = Modifier) {
    Box(modifier.padding(vertical = 10.dp).width(38.dp).height(4.dp).clip(CircleShape).background(Stroke2))
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(16.dp), content: @Composable () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(24.dp)).background(Card).border(1.dp, Stroke, RoundedCornerShape(24.dp)).padding(padding),
    ) { content() }
}

/** Pulsing placeholder used for loading route cards. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(0.4f, 0.9f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "alpha")
    SectionCard(modifier.fillMaxWidth()) {
        Column(Modifier.alpha(a), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.width(120.dp).height(28.dp).clip(RoundedCornerShape(8.dp)).background(Stroke))
            Box(Modifier.width(220.dp).height(20.dp).clip(RoundedCornerShape(8.dp)).background(Stroke))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Stroke))
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(Card), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(body, color = TextTertiary, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        if (action != null) { Spacer(Modifier.height(20.dp)); action() }
    }
}

@Composable
fun ErrorState(error: TransitError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val (icon, title, body) = when (error) {
        TransitError.NoRoute -> Triple(Icons.Rounded.SearchOff, "No route found", "Try a nearby place or another transport type.")
        TransitError.OutsideSeoul -> Triple(GajaIcons.LocationOff, "Outside Seoul", "Gaja covers trips within Seoul for now.")
        TransitError.Offline -> Triple(GajaIcons.WifiOff, "No internet", "Check your connection and try again.")
        TransitError.QuotaExceeded -> Triple(Icons.Rounded.HourglassEmpty, "Daily limit reached", "The route service hit today's request limit. Try again tomorrow.")
        is TransitError.Unknown -> Triple(GajaIcons.WifiOff, "Something went wrong", error.message.ifBlank { "Please try again." })
    }
    EmptyState(icon, title, body, modifier) { SecondaryButton("Try again", onRetry) }
}

@Composable
fun MetaText(text: String, modifier: Modifier = Modifier, color: Color = TextSecondary, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium) {
    Text(text, color = color, style = style, modifier = modifier)
}

@Composable
fun ClickableRow(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
