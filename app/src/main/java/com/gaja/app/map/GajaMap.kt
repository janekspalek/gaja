package com.gaja.app.map

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gaja.app.LocalAppContainer

/**
 * The one map composable every screen uses. Mapbox when a token is configured,
 * otherwise a schematic Canvas map so the app still demos with zero setup.
 * Swapping to MapLibre means changing only this package.
 */
@Composable
fun GajaMap(
    content: MapContent,
    camera: MapCamera,
    modifier: Modifier = Modifier,
    /** Screen area covered by overlays (search bar, sheets); the camera keeps content clear of it. */
    padding: PaddingValues = PaddingValues(),
    interactive: Boolean = true,
    /** Receives zoom requests from [ZoomControls]. */
    controller: MapController? = null,
) {
    if (LocalAppContainer.current.mapboxConfigured) {
        MapboxGajaMap(content, camera, modifier, padding, interactive, controller)
    } else {
        SchematicMap(content, camera, modifier, padding)
    }
}
