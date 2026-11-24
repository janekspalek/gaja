package com.gaja.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GajaColors = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentDim,
    onPrimaryContainer = Accent,
    background = Background,
    onBackground = TextPrimary,
    surface = Sheet,
    onSurface = TextPrimary,
    surfaceVariant = Card,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = Card,
    surfaceContainerHigh = Card,
    outline = Stroke,
    outlineVariant = Stroke,
    error = Danger,
)

/** The app is night-edition only, so there is no light scheme. */
@Composable
fun GajaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GajaColors, typography = Typography, content = content)
}
