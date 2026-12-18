package com.gaja.app.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Mode
import com.gaja.app.ui.theme.Accent
import com.mapbox.bindgen.Value
import com.mapbox.geojson.Feature
import com.mapbox.geojson.FeatureCollection
import com.mapbox.geojson.LineString
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.MapView
import com.mapbox.maps.Style
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.viewannotation.viewAnnotationOptions
import com.mapbox.maps.viewannotation.geometry
import com.mapbox.maps.viewannotation.annotationAnchor
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.extension.style.expressions.generated.Expression
import com.mapbox.maps.extension.style.layers.addLayer
import com.mapbox.maps.extension.style.layers.generated.circleLayer
import com.mapbox.maps.extension.style.layers.generated.lineLayer
import com.mapbox.maps.extension.style.layers.properties.generated.LineCap
import com.mapbox.maps.extension.style.layers.properties.generated.LineJoin
import com.mapbox.maps.extension.style.sources.addSource
import com.mapbox.maps.extension.style.sources.generated.GeoJsonSource
import com.mapbox.maps.extension.style.sources.generated.geoJsonSource
import com.mapbox.maps.extension.style.sources.getSourceAs
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mapbox.maps.plugin.animation.camera
import com.mapbox.maps.plugin.gestures.gestures

/** Replace with the published Mapbox Studio style URL once it exists. */
const val GAJA_STYLE_URL = Style.STANDARD

private const val LINES = "gaja-lines"
private const val POINTS = "gaja-points"

/**
 * Where our lines sit in the Standard style: above the roads, below the place icons and labels, so a
 * route or subway line never draws over a shop pin. Dots and station names stay on top (no slot).
 */
internal const val LINE_SLOT = "middle"

@Composable
fun MapboxGajaMap(
    content: MapContent,
    camera: MapCamera,
    modifier: Modifier,
    padding: PaddingValues,
    interactive: Boolean,
    controller: MapController?,
) {
    val density = LocalDensity.current
    val dir = LocalLayoutDirection.current
    val top = padding.calculateTopPadding(); val bottom = padding.calculateBottomPadding()
    val start = padding.calculateStartPadding(dir); val end = padding.calculateEndPadding(dir)
    // Remembered so the same insets compare equal across recompositions: a new instance would
    // re-run the camera effect and throw away the user's own pan and zoom.
    val insets = remember(top, bottom, start, end, density) {
        with(density) { EdgeInsets(top.toPx() + 48.0, start.toPx() + 48.0, bottom.toPx() + 48.0, end.toPx() + 48.0) }
    }
    val latestInsets by androidx.compose.runtime.rememberUpdatedState(insets)
    val latestCamera by androidx.compose.runtime.rememberUpdatedState(camera)
    var appliedInsets by remember { mutableStateOf<EdgeInsets?>(null) }
    var mapBearing by remember { mutableFloatStateOf(0f) }
    // The style-loaded callback is registered once; read the latest content through this,
    // otherwise it draws whatever was passed on first composition (often still empty).
    val latestContent by androidx.compose.runtime.rememberUpdatedState(content)
    val subway = com.gaja.app.LocalAppContainer.current.subway
    val network by androidx.compose.runtime.produceState<NetworkLayers.Features?>(null, subway) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching { NetworkLayers.features(subway.value.mapData) }.getOrNull()
        }
    }
    val latestNetwork by androidx.compose.runtime.rememberUpdatedState(network)
    val dimmed = content.legs.isNotEmpty()
    val latestDimmed by androidx.compose.runtime.rememberUpdatedState(dimmed)
    val viewport = rememberMapViewportState {
        setCameraOptions {
            val c = (camera as? MapCamera.Center)?.point ?: content.allPoints().firstOrNull()
            c?.let { center(it.point()) }
            zoom(14.5)
            pitch(55.0)
        }
    }

    MapboxMap(
        modifier = modifier,
        mapViewportState = viewport,
        compass = {},
        scaleBar = {},
        style = { MapStyle(style = GAJA_STYLE_URL) },
    ) {
        MapEffect(Unit) { mapView ->
            mapView.mapboxMap.subscribeStyleLoaded {
                mapView.mapboxMap.style?.let { style ->
                    // Standard style night preset matches the night edition.
                    runCatching {
                        style.setStyleImportConfigProperty("basemap", "lightPreset", Value.valueOf("night"))
                        style.setStyleImportConfigProperty("basemap", "show3dObjects", Value.valueOf(true))
                        // Our own station dots and names replace the base map's transit labels.
                        style.setStyleImportConfigProperty("basemap", "showTransitLabels", Value.valueOf(false))
                        if (latestContent.quietLabels) style.setStyleImportConfigProperty("basemap", "showPointOfInterestLabels", Value.valueOf(false))
                    }
                    runCatching {
                        NetworkLayers.ensure(mapView); NetworkLayers.push(mapView, latestNetwork); NetworkLayers.dim(mapView, latestDimmed)
                    }.onFailure { android.util.Log.e("GajaMap", "network", it) }
                    runCatching { ensureLayers(mapView); pushData(mapView, latestContent) }
                        .onFailure { android.util.Log.e("GajaMap", "layers", it) }
                }
            }
        }
        // The marker stays upright on screen, so its beam needs the map's rotation to keep pointing
        // at the real-world heading.
        MapEffect(Unit) { mapView ->
            mapView.mapboxMap.subscribeCameraChanged { mapBearing = mapView.mapboxMap.cameraState.bearing.toFloat() }
        }
        content.user?.let { u ->
            ViewAnnotation(
                options = viewAnnotationOptions { geometry(u.point()); allowOverlap(true) },
            ) { UserPuck(rememberCompassHeading(u), mapBearing) }
        }
        content.destination?.let { d ->
            ViewAnnotation(
                options = viewAnnotationOptions {
                    geometry(d.point()); allowOverlap(true)
                    annotationAnchor { anchor(com.mapbox.maps.ViewAnnotationAnchor.BOTTOM) }
                },
            ) { DestinationPin() }
        }
        content.markers.forEach { m ->
            ViewAnnotation(
                options = viewAnnotationOptions { geometry(m.location.point()); allowOverlap(true) },
            ) { MarkerBadge(m) }
        }
        MapEffect(interactive) { mapView ->
            mapView.gestures.updateSettings {
                scrollEnabled = interactive; pinchToZoomEnabled = interactive
                rotateEnabled = interactive; pitchEnabled = interactive
            }
        }
        MapEffect(network) { mapView ->
            if (mapView.mapboxMap.style?.isStyleLoaded() == true) {
                NetworkLayers.ensure(mapView); NetworkLayers.push(mapView, network)
            }
        }
        MapEffect(dimmed) { mapView ->
            if (mapView.mapboxMap.style?.isStyleLoaded() == true) { NetworkLayers.ensure(mapView); NetworkLayers.dim(mapView, dimmed) }
        }
        MapEffect(content) { mapView ->
            if (mapView.mapboxMap.style?.isStyleLoaded() == true) {
                NetworkLayers.ensure(mapView)
                ensureLayers(mapView)
                pushData(mapView, content)
            }
        }
        controller?.let { c ->
            MapEffect(c) { mapView ->
                c.zoom.collect { delta ->
                    val z = mapView.mapboxMap.cameraState.zoom
                    mapView.camera.easeTo(
                        CameraOptions.Builder().zoom((z + delta).coerceIn(3.0, 20.0)).build(),
                        MapAnimationOptions.mapAnimationOptions { duration(250) },
                    )
                }
            }
        }
        // A sheet moved: refit routes to the new free area; a centred map just slides over,
        // keeping the user's zoom.
        MapEffect(insets) { mapView ->
            val before = appliedInsets
            appliedInsets = insets
            if (before == null || before === insets) return@MapEffect
            when (latestCamera) {
                is MapCamera.Fit -> moveCamera(mapView, latestCamera, insets, latestContent)
                is MapCamera.Center -> mapView.camera.easeTo(
                    CameraOptions.Builder().padding(insets).build(),
                    MapAnimationOptions.mapAnimationOptions { duration(400) },
                )
            }
        }
        var lastCamera by remember { mutableStateOf<MapCamera?>(null) }
        MapEffect(camera) { mapView ->
            val panOnly = camera is MapCamera.Center && camera.follow && (lastCamera as? MapCamera.Center)?.follow == true
            lastCamera = camera
            if (panOnly) mapView.camera.easeTo(
                CameraOptions.Builder().center((camera as MapCamera.Center).point.point()).padding(latestInsets).build(),
                MapAnimationOptions.mapAnimationOptions { duration(900) },
            ) else moveCamera(mapView, camera, latestInsets, latestContent)
        }
    }
}

private fun moveCamera(mapView: MapView, camera: MapCamera, insets: EdgeInsets, content: MapContent) {
    when (camera) {
        is MapCamera.Center -> mapView.camera.easeTo(
            CameraOptions.Builder().center(camera.point.point()).zoom(camera.zoom).pitch(camera.pitch)
                .padding(insets).build(),
            MapAnimationOptions.mapAnimationOptions { duration(900) },
        )
        is MapCamera.Fit -> {
            val pts = camera.points.ifEmpty { content.allPoints() }.map { it.point() }
            if (pts.isNotEmpty()) {
                mapView.mapboxMap.cameraForCoordinates(
                    // Fit flat, then tilt: fitting at a steep pitch with a tall sheet below lands
                    // the route off-centre and far too small.
                    pts, CameraOptions.Builder().pitch(0.0).bearing(camera.bearing).build(), insets, 16.5, null,
                ) { cam ->
                    mapView.camera.easeTo(cam.toBuilder().pitch(camera.pitch).padding(insets).build(),
                        MapAnimationOptions.mapAnimationOptions { duration(900) })
                }
            }
        }
    }
}

private fun LatLng.point(): Point = Point.fromLngLat(lng, lat)

private fun ensureLayers(mapView: MapView) {
    val style = mapView.mapboxMap.style ?: return
    if (style.styleSourceExists(LINES)) return
    style.addSource(geoJsonSource(LINES) { featureCollection(FeatureCollection.fromFeatures(emptyList())) })
    style.addSource(geoJsonSource(POINTS) { featureCollection(FeatureCollection.fromFeatures(emptyList())) })

    val color = Expression.toColor(Expression.get("color"))
    val isWalk = Expression.eq(Expression.get("mode"), Expression.literal("walk"))
    val isOutline = Expression.eq(Expression.get("mode"), Expression.literal("outline"))
    val ride = Expression.all(Expression.not(isWalk), Expression.not(isOutline))
    val opacity = Expression.get("opacity")
    // Widths grow with zoom so routes read at city scale and street scale alike.
    fun byZoom(vararg stops: Pair<Double, Double>) = Expression.interpolate {
        exponential { literal(1.5) }; zoom()
        stops.forEach { (z, w) -> stop { literal(z); literal(w) } }
    }
    // Wide soft halo, then a tighter bright glow: matches the neon look in the designs.
    style.addLayer(lineLayer("gaja-line-halo", LINES) {
        slot(LINE_SLOT)
        filter(ride)
        lineColor(color); lineWidth(byZoom(11.0 to 30.0, 14.0 to 44.0, 17.0 to 72.0)); lineBlur(byZoom(11.0 to 20.0, 14.0 to 30.0, 17.0 to 48.0))
        lineOpacity(Expression.product(opacity, Expression.literal(0.55)))
        lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
    })
    style.addLayer(lineLayer("gaja-line-glow", LINES) {
        slot(LINE_SLOT)
        filter(ride)
        lineColor(color); lineWidth(byZoom(11.0 to 16.0, 14.0 to 22.0, 17.0 to 34.0)); lineBlur(byZoom(11.0 to 8.0, 14.0 to 11.0, 17.0 to 16.0))
        lineOpacity(opacity)
        lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
    })
    // Dark casing keeps the line edge crisp over bright roads and labels.
    style.addLayer(lineLayer("gaja-line-casing", LINES) {
        slot(LINE_SLOT)
        filter(ride)
        lineColor("#0A0C10"); lineWidth(byZoom(11.0 to 9.0, 14.0 to 12.0, 17.0 to 18.0))
        lineOpacity(Expression.product(opacity, Expression.literal(0.6)))
        lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
    })
    style.addLayer(lineLayer("gaja-line", LINES) {
        slot(LINE_SLOT)
        filter(ride)
        lineColor(color); lineWidth(byZoom(11.0 to 6.0, 14.0 to 8.0, 17.0 to 13.0)); lineOpacity(opacity)
        lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
    })
    // Walking: round dots (zero-length dashes with round caps) on a dark casing, with a faint glow.
    style.addLayer(lineLayer("gaja-walk-casing", LINES) {
        slot(LINE_SLOT)
        filter(isWalk)
        lineColor("#0A0C10"); lineWidth(byZoom(11.0 to 7.0, 14.0 to 9.0, 17.0 to 13.0)); lineOpacity(0.55)
        lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
    })
    style.addLayer(lineLayer("gaja-walk-glow", LINES) {
        slot(LINE_SLOT)
        filter(isWalk)
        lineColor("#FFFFFF"); lineWidth(byZoom(11.0 to 6.0, 14.0 to 10.0, 17.0 to 16.0)); lineBlur(6.0); lineOpacity(0.18)
        lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
    })
    style.addLayer(lineLayer("gaja-walk", LINES) {
        slot(LINE_SLOT)
        filter(isWalk)
        lineColor("#FFFFFF"); lineWidth(byZoom(11.0 to 4.5, 14.0 to 6.0, 17.0 to 9.0)); lineOpacity(Expression.product(opacity, Expression.literal(0.95)))
        lineDasharray(listOf(0.0, 1.8)); lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND)
        lineEmissiveStrength(1.0)
    })
    // Station concourse: a thin dashed accent outline under the exit badges.
    style.addLayer(lineLayer("gaja-outline", LINES) {
        slot(LINE_SLOT)
        filter(isOutline)
        lineColor(Accent.hex()); lineWidth(1.6); lineOpacity(0.75); lineDasharray(listOf(3.0, 2.0))
        lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
    })
    style.addLayer(circleLayer("gaja-glow", POINTS) {
        filter(Expression.has("glow"))
        circleColor(color); circleRadius(Expression.get("glow")); circleOpacity(0.22); circleBlur(0.35)
        circlePitchAlignment(com.mapbox.maps.extension.style.layers.properties.generated.CirclePitchAlignment.VIEWPORT)
        circleEmissiveStrength(1.0)
    })
    style.addLayer(circleLayer("gaja-points", POINTS) {
        circleColor(color); circleRadius(Expression.get("r"))
        circleStrokeColor(Expression.toColor(Expression.get("stroke")))
        circleStrokeWidth(Expression.get("sw"))
        circleEmissiveStrength(1.0)
        // Upright dots, as in the designs (MAP alignment lays them flat into ellipses under pitch).
        circlePitchAlignment(com.mapbox.maps.extension.style.layers.properties.generated.CirclePitchAlignment.VIEWPORT)
    })
}

private fun pushData(mapView: MapView, content: MapContent) {
    val style = mapView.mapboxMap.style ?: return
    val lineFeatures = content.legs.mapIndexed { i, leg ->
        // Subway legs run station to station; curve them like the network lines they sit on.
        val path = if (leg.mode == Mode.SUBWAY) Curve.smooth(leg.drawPath) else leg.drawPath
        Feature.fromGeometry(LineString.fromLngLats(path.map { it.point() })).apply {
            addStringProperty("color", leg.color().hex())
            addStringProperty("mode", if (leg.mode == Mode.WALK) "walk" else "ride")
            addNumberProperty("opacity", if (content.activeLeg >= 0 && i < content.activeLeg) 0.35 else 1.0)
        }
    } + content.outlines.filter { it.size >= 2 }.map { o ->
        Feature.fromGeometry(LineString.fromLngLats(o.map { it.point() })).apply {
            addStringProperty("mode", "outline"); addStringProperty("color", Accent.hex()); addNumberProperty("opacity", 1.0)
        }
    }
    val pointFeatures = buildList {
        content.legs.filter { it.mode != Mode.WALK }.forEach { leg ->
            leg.stops.forEachIndexed { j, stop ->
                val end = j == 0 || j == leg.stops.lastIndex
                add(point(stop.location, if (end) "#0A0C10" else leg.color().hex(), if (end) 5.0 else 3.0,
                    if (end) "#FFFFFF" else "#0A0C10", if (end) 3.0 else 1.5))
            }
        }
        // The destination is a Compose pin ([DestinationPin]), like the user puck.
        // The user location is a Compose overlay ([UserPuck]) so its halo renders on every GPU.
        content.vehicle?.let {
            val c = content.legs.getOrNull(content.activeLeg)?.color() ?: Accent
            add(point(it, c.hex(), 10.0, "#FFFFFF", 3.0, glow = 20.0))
        }
    }
    style.getSourceAs<GeoJsonSource>(LINES)?.featureCollection(FeatureCollection.fromFeatures(lineFeatures))
    style.getSourceAs<GeoJsonSource>(POINTS)?.featureCollection(FeatureCollection.fromFeatures(pointFeatures))
}

private fun point(p: LatLng, color: String, r: Double, stroke: String, sw: Double, glow: Double? = null) =
    Feature.fromGeometry(p.point()).apply {
        addStringProperty("color", color); addNumberProperty("r", r)
        addStringProperty("stroke", stroke); addNumberProperty("sw", sw)
        glow?.let { addNumberProperty("glow", it) }
    }

