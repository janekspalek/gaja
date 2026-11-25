package com.gaja.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** Width of the phone the reference designs were drawn for, in dp. */
const val DesignWidthDp = 390f

/**
 * Scales every dp and sp in [content] so the layout fills the screen the way the
 * reference design fills a 390dp-wide phone. On a 427dp Pixel 9 Pro everything
 * grows about 9%. The factor is clamped so tablets and tiny phones stay sensible.
 */
@Composable
fun DesignScale(content: @Composable () -> Unit) {
    val widthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val scale = (widthDp / DesignWidthDp).coerceIn(0.85f, 1.2f)
    val base = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(base.density * scale, base.fontScale),
        content = content,
    )
}
