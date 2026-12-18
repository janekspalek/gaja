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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
fun LineChip(line: Line, modifier: Modifier = Modifier, size: Dp = 24.dp, wide: Boolean = false, text: String = line.label) {
    val single = line.mode == Mode.SUBWAY && text.length == 1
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
        Text(text, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * (if (text != line.label) 0.52f else 0.55f)).sp,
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

/** Shimmer brush for loading placeholders, as the designs' skeletons. */
@Composable
fun shimmer(): androidx.compose.ui.graphics.Brush {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1500, easing = androidx.compose.animation.core.LinearEasing)), label = "x")
    val w = 600f
    return androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(Card, Color(0xFF262D3A), Card),
        start = androidx.compose.ui.geometry.Offset(x * w - w / 2, 0f), end = androidx.compose.ui.geometry.Offset(x * w + w / 2, 0f),
    )
}

@Composable
private fun Bone(width: Dp?, height: Dp, radius: Dp, brush: androidx.compose.ui.graphics.Brush) =
    Box((if (width == null) Modifier.fillMaxWidth() else Modifier.width(width)).height(height).clip(RoundedCornerShape(radius)).background(brush))

/** Placeholder route card while routes load: time, chips and the leg bar. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    val b = shimmer()
    // Darker than a loaded card so the shimmering shapes show, as in the loading design.
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(com.gaja.app.ui.theme.Sheet)
        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp)).padding(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Bone(64.dp, 26.dp, 8.dp, b); Bone(96.dp, 14.dp, 6.dp, b); Spacer(Modifier.weight(1f)); Bone(54.dp, 22.dp, 7.dp, b)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Bone(34.dp, 22.dp, 11.dp, b); Bone(26.dp, 26.dp, 13.dp, b); Bone(40.dp, 22.dp, 11.dp, b); Spacer(Modifier.weight(1f)); Bone(70.dp, 14.dp, 6.dp, b)
            }
            Bone(null, 6.dp, 3.dp, b)
        }
    }
}

/** Night-map fog behind the controls at the top of a map, as in the designs. */
@Composable
fun TopFog(height: Dp, modifier: Modifier = Modifier) {
    val fog = Color(0xFF0E1117)
    Box(modifier.fillMaxWidth().height(height).background(androidx.compose.ui.graphics.Brush.verticalGradient(
        0f to fog, 0.55f to fog.copy(alpha = 0.85f), 1f to fog.copy(alpha = 0f),
    )))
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

/** Full-width outlined button, the secondary action on state pages. */
@Composable
fun OutlineWideButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
    ) { Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
}

/**
 * An empty or error state as in the designs (E1–E4): a glowing round badge, a title, a short
 * explanation, optional details, and up to two full-width actions.
 */
@Composable
fun StatePage(
    icon: ImageVector, iconTint: Color, title: String, body: String, modifier: Modifier = Modifier,
    details: String? = null,
    primary: Pair<String, () -> Unit>? = null, secondary: Pair<String, () -> Unit>? = null,
) {
    Column(modifier.padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(96.dp).glow(Accent, radius = 30.dp, cornerRadius = 48.dp, alpha = 0.14f)
                .clip(CircleShape).background(com.gaja.app.ui.theme.Sheet).border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = iconTint, modifier = Modifier.size(40.dp)) }
        Spacer(Modifier.height(20.dp))
        Text(title, fontFamily = com.gaja.app.ui.theme.DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp,
            letterSpacing = (-0.02).em, textAlign = TextAlign.Center, color = TextPrimary)
        Spacer(Modifier.height(14.dp))
        Text(body, color = TextSecondary, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 300.dp))
        if (details != null) {
            var open by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.heightIn(min = 32.dp).clip(RoundedCornerShape(8.dp)).clickable { open = !open }.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(GajaIcons.ChevronDown, null, tint = TextSecondary, modifier = Modifier.size(14.dp).then(if (open) Modifier.alpha(1f).rotate180() else Modifier))
                Spacer(Modifier.width(4.dp))
                Text("Details", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            if (open) Text(details, color = TextTertiary, fontSize = 12.sp, lineHeight = 19.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(com.gaja.app.ui.theme.Sheet)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 12.dp))
        }
        if (primary != null || secondary != null) {
            Spacer(Modifier.height(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                primary?.let { (label, go) -> PrimaryButton(label, go, Modifier.fillMaxWidth()) }
                secondary?.let { (label, go) -> OutlineWideButton(label, go) }
            }
        }
    }
}

private fun Modifier.rotate180() = this.then(Modifier.graphicsLayer { rotationZ = 180f })

/**
 * Why routes failed, as in the error designs. [onEditTo] changes the destination; [onDemo] loads
 * the sample trips when the day's live requests are used up; [onSaved] opens saved places.
 */
@Composable
fun ErrorState(
    error: TransitError, onRetry: () -> Unit, modifier: Modifier = Modifier,
    destination: String? = null, onEditTo: (() -> Unit)? = null, onDemo: (() -> Unit)? = null, onSaved: (() -> Unit)? = null,
) {
    val warn = com.gaja.app.ui.theme.Warning
    when (error) {
        TransitError.NoRoute -> {
            val night = java.time.LocalTime.now().hour in 0..4
            if (night) StatePage(GajaIcons.Moon, Accent, "No route right now",
                "The last trains and buses between these places have left. Service starts again around 05:30.", modifier,
                primary = onEditTo?.let { "Change destination" to it }, secondary = "Try again" to onRetry)
            else StatePage(Icons.Rounded.SearchOff, Accent, "No route found",
                "Seoul’s route service has no trip between these places. Try a nearby place or another transport type.", modifier,
                primary = onEditTo?.let { "Change destination" to it }, secondary = "Try again" to onRetry)
        }
        TransitError.OutsideSeoul -> StatePage(GajaIcons.Globe, warn,
            "${destination?.substringBefore(',')?.takeIf { it.isNotBlank() } ?: "That place"} is outside Seoul",
            "Gaja plans trips inside Seoul only, so it can’t route you there.", modifier,
            primary = onEditTo?.let { "Change destination" to it })
        TransitError.Offline -> StatePage(GajaIcons.WifiOff, warn, "You’re offline",
            "Gaja needs the internet for routes and live times. Saved places and trips you’ve already opened still work.", modifier,
            primary = "Try again" to onRetry, secondary = onSaved?.let { "Open saved places" to it })
        TransitError.QuotaExceeded -> StatePage(GajaIcons.Gauge, warn, "Live data is paused",
            "Gaja has used today’s requests to Seoul’s route service. It resets at midnight.", modifier,
            details = "Seoul transfer-route API (data.go.kr)\nDaily request limit reached\nResets at 00:00 KST",
            primary = onDemo?.let { "Use demo data" to it }, secondary = "Try again later" to onRetry)
        is TransitError.Unknown -> StatePage(GajaIcons.WifiOff, warn, "Something went wrong",
            error.message.ifBlank { "Seoul’s route service didn’t answer. Please try again." }, modifier,
            details = error.message.takeIf { it.isNotBlank() }, primary = "Try again" to onRetry)
    }
}

@Composable
fun MetaText(text: String, modifier: Modifier = Modifier, color: Color = TextSecondary, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium, maxLines: Int = Int.MAX_VALUE) {
    Text(text, color = color, style = style, modifier = modifier, maxLines = maxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
}

@Composable
fun ClickableRow(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
