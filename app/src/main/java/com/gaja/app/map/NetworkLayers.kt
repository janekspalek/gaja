package com.gaja.app.map

import com.gaja.app.data.SubwayNetwork
import com.gaja.app.ui.theme.LineColors
import com.mapbox.geojson.Feature
import com.mapbox.geojson.FeatureCollection
import com.mapbox.geojson.LineString
import com.mapbox.geojson.Point
import com.mapbox.maps.MapView
import com.mapbox.maps.extension.style.expressions.generated.Expression
import com.mapbox.maps.extension.style.layers.addLayer
import com.mapbox.maps.extension.style.layers.generated.CircleLayer
import com.mapbox.maps.extension.style.layers.generated.LineLayer
import com.mapbox.maps.extension.style.layers.generated.SymbolLayer
import com.mapbox.maps.extension.style.layers.generated.circleLayer
import com.mapbox.maps.extension.style.layers.generated.lineLayer
import com.mapbox.maps.extension.style.layers.generated.symbolLayer
import com.mapbox.maps.extension.style.layers.getLayerAs
import com.mapbox.maps.extension.style.layers.properties.generated.CirclePitchAlignment
import com.mapbox.maps.extension.style.layers.properties.generated.LineCap
import com.mapbox.maps.extension.style.layers.properties.generated.LineJoin
import com.mapbox.maps.extension.style.layers.properties.generated.TextAnchor
import com.mapbox.maps.extension.style.sources.addSource
import com.mapbox.maps.extension.style.sources.generated.GeoJsonSource
import com.mapbox.maps.extension.style.sources.generated.geoJsonSource
import com.mapbox.maps.extension.style.sources.getSourceAs

/**
 * The subway network drawn over the base map, as in the night map style: every line in its colour
 * with a soft glow, small dots at stations, white rings at transfers, and English names that appear
 * as you zoom in (transfers first). Drawn under routes, and dimmed while a route is shown.
 */
internal object NetworkLayers {
    private const val LINES = "gaja-net-lines"
    private const val STATIONS = "gaja-net-stations"
    private val STATION_LAYERS = listOf("gaja-net-stop", "gaja-net-transfer")
    private val LABEL_LAYERS = listOf("gaja-net-label", "gaja-net-label-transfer")

    class Features(val lines: FeatureCollection, val stations: FeatureCollection)

    fun features(data: SubwayNetwork.MapData) = Features(
        FeatureCollection.fromFeatures(data.lines.map { l ->
            Feature.fromGeometry(LineString.fromLngLats(Curve.smooth(l.points).map { Point.fromLngLat(it.lng, it.lat) })).apply {
                addStringProperty("color", LineColors.subway(l.line).hex())
            }
        }),
        FeatureCollection.fromFeatures(data.stations.map { s ->
            Feature.fromGeometry(Point.fromLngLat(s.location.lng, s.location.lat)).apply {
                addStringProperty("name", s.name)
                addStringProperty("color", LineColors.subway(s.lines.first()).hex())
                addBooleanProperty("transfer", s.lines.size > 1)
            }
        }),
    )

    private fun byZoom(vararg stops: Pair<Double, Double>) = Expression.interpolate {
        exponential { literal(1.5) }; zoom()
        stops.forEach { (z, w) -> stop { literal(z); literal(w) } }
    }

    /** Adds the sources and layers once per style, before the route layers so routes draw on top. */
    fun ensure(mapView: MapView) {
        val style = mapView.mapboxMap.style ?: return
        if (style.styleSourceExists(LINES)) return
        style.addSource(geoJsonSource(LINES) { featureCollection(FeatureCollection.fromFeatures(emptyList())) })
        style.addSource(geoJsonSource(STATIONS) { featureCollection(FeatureCollection.fromFeatures(emptyList())) })
        val color = Expression.toColor(Expression.get("color"))
        val transfer = Expression.get("transfer")

        // "Line colour + 45% glow" from the night map style.
        style.addLayer(lineLayer("gaja-net-halo", LINES) {
            slot(LINE_SLOT)
            lineColor(color); lineWidth(byZoom(9.0 to 6.0, 13.0 to 13.0, 16.0 to 28.0)); lineBlur(byZoom(9.0 to 4.0, 13.0 to 9.0, 16.0 to 18.0))
            lineOpacity(0.45); lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
        })
        style.addLayer(lineLayer("gaja-net-line", LINES) {
            slot(LINE_SLOT)
            lineColor(color); lineWidth(byZoom(9.0 to 1.6, 13.0 to 3.6, 16.0 to 7.0))
            lineCap(LineCap.ROUND); lineJoin(LineJoin.ROUND); lineEmissiveStrength(1.0)
        })
        style.addLayer(circleLayer("gaja-net-stop", STATIONS) {
            filter(Expression.not(transfer)); minZoom(11.5)
            circleColor(color); circleRadius(byZoom(11.5 to 1.5, 14.0 to 3.5, 17.0 to 5.0))
            circleStrokeColor("#0A0C10"); circleStrokeWidth(1.5)
            circlePitchAlignment(CirclePitchAlignment.VIEWPORT); circleEmissiveStrength(1.0)
        })
        style.addLayer(circleLayer("gaja-net-transfer", STATIONS) {
            filter(transfer); minZoom(10.0)
            circleColor("#F3F5F8"); circleRadius(byZoom(10.0 to 2.5, 13.0 to 4.5, 16.0 to 7.0))
            circleStrokeColor("#0A0C10"); circleStrokeWidth(byZoom(10.0 to 1.5, 16.0 to 3.0))
            circlePitchAlignment(CirclePitchAlignment.VIEWPORT); circleEmissiveStrength(1.0)
        })
        fun label(id: String, filter: Expression, min: Double) = symbolLayer(id, STATIONS) {
            filter(filter); minZoom(min)
            textField(Expression.get("name")); textFont(listOf("DIN Pro Medium", "Arial Unicode MS Regular"))
            textSize(byZoom(12.0 to 11.0, 16.0 to 14.0)); textColor("#F3F5F8")
            textHaloColor("#0A0C10"); textHaloWidth(1.6); textHaloBlur(0.5)
            textAnchor(TextAnchor.LEFT); textOffset(listOf(0.8, 0.0)); textOptional(false)
            textEmissiveStrength(1.0)
        }
        style.addLayer(label("gaja-net-label", Expression.not(transfer), 14.0))
        // Added last so transfer names win the placement where labels collide.
        style.addLayer(label("gaja-net-label-transfer", transfer, 12.0))
    }

    fun push(mapView: MapView, features: Features?) {
        val style = mapView.mapboxMap.style ?: return
        features ?: return
        style.getSourceAs<GeoJsonSource>(LINES)?.featureCollection(features.lines)
        style.getSourceAs<GeoJsonSource>(STATIONS)?.featureCollection(features.stations)
    }

    /** Full strength on the explore map; faded behind a route so the route reads first. */
    fun dim(mapView: MapView, dimmed: Boolean) {
        val style = mapView.mapboxMap.style ?: return
        val k = if (dimmed) 0.3 else 1.0
        style.getLayerAs<LineLayer>("gaja-net-halo")?.lineOpacity(0.45 * k)
        style.getLayerAs<LineLayer>("gaja-net-line")?.lineOpacity(k)
        STATION_LAYERS.forEach { style.getLayerAs<CircleLayer>(it)?.circleOpacity(k); style.getLayerAs<CircleLayer>(it)?.circleStrokeOpacity(k) }
        LABEL_LAYERS.forEach { style.getLayerAs<SymbolLayer>(it)?.textOpacity(if (dimmed) 0.0 else 1.0) }
    }
}
