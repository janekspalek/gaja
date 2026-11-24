package com.gaja.app.ui.components

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Soft, even halo behind a component, like the neon glow in the designs. Unlike
 * [androidx.compose.ui.draw.shadow] it spreads equally in every direction and keeps the colour.
 *
 * [cornerRadius] follows the component's shape; anything at least half the height gives a pill
 * or circle. Blur needs API 28 (hardware-accelerated BlurMaskFilter); older devices skip the glow.
 */
fun Modifier.glow(
    color: Color,
    radius: Dp = 12.dp,
    cornerRadius: Dp = 0.dp,
    alpha: Float = 0.45f,
    spread: Dp = 0.dp,
): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return this
    return drawBehind {
        val blur = radius.toPx()
        if (blur <= 0f) return@drawBehind
        val s = spread.toPx()
        val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2 + s)
        drawIntoCanvas { canvas ->
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color.copy(alpha = color.alpha * alpha).toArgb()
                maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawRoundRect(-s, -s, size.width + s, size.height + s, r, r, paint)
        }
    }
}
