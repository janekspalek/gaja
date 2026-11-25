package com.gaja.app.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gaja.app.LocalAppContainer
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextPrimary
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Lets buttons outside the map move its camera. Pass the same instance to [GajaMap] and [ZoomControls]. */
@Stable
class MapController {
    private val _zoom = MutableSharedFlow<Double>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    internal val zoom: SharedFlow<Double> = _zoom

    fun zoomIn() { _zoom.tryEmit(1.0) }
    fun zoomOut() { _zoom.tryEmit(-1.0) }
}

@Composable
fun rememberMapController() = remember { MapController() }

/** + / − pill. Hidden on the schematic fallback map, which has a fixed scale. */
@Composable
fun ZoomControls(controller: MapController, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    if (!LocalAppContainer.current.mapboxConfigured) return
    val shape = RoundedCornerShape(size / 2)
    Column(modifier.width(size).clip(shape).background(Card).border(1.dp, Stroke, shape)) {
        ZoomButton(Icons.Rounded.Add, "Zoom in", size) { controller.zoomIn() }
        Box(Modifier.width(size * 0.5f).height(1.dp).background(Stroke).align(Alignment.CenterHorizontally))
        ZoomButton(Icons.Rounded.Remove, "Zoom out", size) { controller.zoomOut() }
    }
}

@Composable
private fun ZoomButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, size: Dp, onClick: () -> Unit) {
    Box(Modifier.size(size).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = TextPrimary, modifier = Modifier.size(size * 0.5f))
    }
}
