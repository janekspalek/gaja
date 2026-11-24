package com.gaja.app.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Mode
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.TextTertiary
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow

private val GridColor = Color(0xFF151A22)

/** Token-free fallback: draws the route over a dark grid, styled like the splash line art. */
@Composable
fun SchematicMap(content: MapContent, camera: MapCamera, modifier: Modifier, padding: PaddingValues) {
    val density = LocalDensity.current
    val dir = LocalLayoutDirection.current
    Box(modifier.background(Background)) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = with(density) {
                floatArrayOf(
                    padding.calculateStartPadding(dir).toPx() + 32.dp.toPx(),
                    padding.calculateTopPadding().toPx() + 32.dp.toPx(),
                    padding.calculateEndPadding(dir).toPx() + 32.dp.toPx(),
                    padding.calculateBottomPadding().toPx() + 32.dp.toPx(),
                )
            }
            drawGrid()
            val project = projection(content, camera, pad) ?: return@Canvas
            drawRoute(content, project)
        }
        Text(
            "Schematic map · add MAPBOX_ACCESS_TOKEN for the real map",
            color = TextTertiary, fontSize = 10.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = padding.calculateTopPadding() + 4.dp),
        )
    }
}

private fun DrawScope.drawGrid() {
    val step = 48.dp.toPx()
    var x = 0f
    while (x < size.width) { drawLine(GridColor, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
    var y = 0f
    while (y < size.height) { drawLine(GridColor, Offset(0f, y), Offset(size.width, y), 1f); y += step }
}

/** Equirectangular projection fitted to the camera's area of interest. */
private fun DrawScope.projection(content: MapContent, camera: MapCamera, pad: FloatArray): ((LatLng) -> Offset)? {
    val pts = when (camera) {
        is MapCamera.Fit -> camera.points.ifEmpty { content.allPoints() }
        is MapCamera.Center -> {
            // Span in degrees for the zoom level (≈ what a 400 dp wide map shows).
            val span = 360.0 / 2.0.pow(camera.zoom) * 1.5
            listOf(
                LatLng(camera.point.lat - span / 2, camera.point.lng - span / 2),
                LatLng(camera.point.lat + span / 2, camera.point.lng + span / 2),
            )
        }
    }
    if (pts.isEmpty()) return null
    val k = cos(Math.toRadians(pts.first().lat))
    val minX = pts.minOf { it.lng } * k; val maxX = pts.maxOf { it.lng } * k
    val minY = pts.minOf { it.lat }; val maxY = pts.maxOf { it.lat }
    val w = size.width - pad[0] - pad[2]; val h = size.height - pad[1] - pad[3]
    val scale = minOf(w / max(maxX - minX, 1e-4), h / max(maxY - minY, 1e-4)).toFloat()
    val cx = (minX + maxX) / 2; val cy = (minY + maxY) / 2
    val ox = pad[0] + w / 2; val oy = pad[1] + h / 2
    return { p -> Offset(ox + ((p.lng * k - cx) * scale).toFloat(), oy - ((p.lat - cy) * scale).toFloat()) }
}

private fun DrawScope.drawRoute(content: MapContent, project: (LatLng) -> Offset) {
    content.legs.forEachIndexed { i, leg ->
        val pts = leg.stops.map { project(it.location) }
        if (pts.size < 2) return@forEachIndexed
        val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
        val dim = content.activeLeg >= 0 && i < content.activeLeg
        val c = leg.color().copy(alpha = if (dim) 0.35f else 1f)
        if (leg.mode == Mode.WALK) {
            drawPath(path, Color.White.copy(alpha = 0.8f), style = Stroke(
                3.dp.toPx(), cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 9.dp.toPx())),
            ))
        } else {
            drawPath(path, c.copy(alpha = c.alpha * 0.35f), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, c, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            pts.forEachIndexed { j, p ->
                val end = j == 0 || j == pts.lastIndex
                drawCircle(if (end) Color.White else Background, if (end) 6.dp.toPx() else 4.dp.toPx(), p)
                drawCircle(if (end) Background else c, if (end) 3.5.dp.toPx() else 2.dp.toPx(), p)
            }
        }
    }
    content.markers.forEach { m ->
        val p = project(m.location)
        drawCircle(if (m.highlighted) Accent else Background, 13.dp.toPx(), p)
        drawCircle(if (m.highlighted) Accent else Color.White, 13.dp.toPx(), p, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = 12.dp.toPx()
            isFakeBoldText = true; color = if (m.highlighted) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        drawContext.canvas.nativeCanvas.drawText(m.label, p.x, p.y + 4.dp.toPx(), paint)
    }
    content.destination?.let {
        val p = project(it)
        drawCircle(Accent.copy(alpha = 0.25f), 16.dp.toPx(), p)
        drawCircle(Accent, 8.dp.toPx(), p)
        drawCircle(Background, 3.dp.toPx(), p)
    }
    content.user?.let {
        val p = project(it)
        drawCircle(Accent.copy(alpha = 0.18f), 28.dp.toPx(), p)
        drawCircle(Color.White, 10.dp.toPx(), p)
        drawCircle(Accent, 7.dp.toPx(), p)
    }
    content.vehicle?.let {
        val p = project(it)
        drawCircle(Color.White, 13.dp.toPx(), p)
        drawCircle(content.legs.getOrNull(content.activeLeg)?.color() ?: Accent, 10.dp.toPx(), p)
    }
}
