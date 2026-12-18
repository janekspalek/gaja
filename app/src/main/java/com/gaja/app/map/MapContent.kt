package com.gaja.app.map

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Leg
import com.gaja.app.domain.Mode
import com.gaja.app.ui.theme.LineColors

/** Everything the map draws, independent of the map library. */
data class MapContent(
    val legs: List<Leg> = emptyList(),
    val user: LatLng? = null,
    val destination: LatLng? = null,
    /** Simulated vehicle position on a live trip. */
    val vehicle: LatLng? = null,
    /** Index of the leg in progress; earlier legs are drawn dimmed. -1 = none. */
    val activeLeg: Int = -1,
    /** Labelled pins, e.g. station exit numbers. */
    val markers: List<MapMarker> = emptyList(),
    /** Dashed accent outlines, e.g. a station's underground concourse. */
    val outlines: List<List<LatLng>> = emptyList(),
    /** Hide the base map's shop and place labels, for small maps that only show our own pins. */
    val quietLabels: Boolean = false,
)

data class MapMarker(val location: LatLng, val label: String, val highlighted: Boolean = false)

sealed interface MapCamera {
    /** With [follow], later moves only pan, so the user's own zoom and tilt survive (trip tracking). */
    data class Center(
        val point: LatLng, val zoom: Double = 15.0, val pitch: Double = 55.0, val token: Int = 0, val follow: Boolean = false,
    ) : MapCamera
    /** Fit these points; [pitch] tilts after fitting. */
    data class Fit(val points: List<LatLng>, val pitch: Double = 40.0, val bearing: Double = 0.0, val token: Int = 0) : MapCamera
}

fun Leg.color(): Color = when (mode) {
    Mode.WALK -> LineColors.Walk
    Mode.SUBWAY -> LineColors.subway(line?.key.orEmpty())
    Mode.BUS -> LineColors.bus(line?.key.orEmpty())
}

fun Color.hex(): String = String.format("#%06X", toArgb() and 0xFFFFFF)

fun MapContent.allPoints(): List<LatLng> =
    legs.flatMap { leg -> leg.stops.map { it.location } } + markers.map { it.location } + listOfNotNull(user, destination)
