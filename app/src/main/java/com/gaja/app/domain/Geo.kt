package com.gaja.app.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    /** Seoul City Hall: map fallback when location is unavailable. */
    val SeoulCityHall = LatLng(37.5663, 126.9779)

    /** Rough bounding box of Seoul + immediate surroundings. */
    fun isInSeoul(p: LatLng) = p.lat in 37.40..37.72 && p.lng in 126.76..127.20

    fun distanceMeters(a: LatLng, b: LatLng): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }

    /** Walking time at ~75 m/min with a 1.3 detour factor, at least 1 minute. */
    fun walkMinutes(meters: Double): Int = ((meters * 1.3) / 75.0).toInt().coerceAtLeast(1)
}
