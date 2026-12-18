package com.gaja.app.map

import com.gaja.app.domain.LatLng
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sqrt

/** Smooths a polyline of stations into a flowing curve. */
object Curve {
    /**
     * A centripetal Catmull-Rom spline through every point of [points], [steps] samples per span. The
     * curve passes exactly through each input point, so station dots stay on their line, and the
     * centripetal form never loops or overshoots on uneven station spacing. Fewer than three points are
     * returned as they are.
     */
    fun smooth(points: List<LatLng>, steps: Int = 8): List<LatLng> {
        val pts = points.filterIndexed { i, p -> i == 0 || p != points[i - 1] }
        if (pts.size < 3 || steps < 2) return pts
        // Spacing is measured in a flat local frame, so east-west and north-south distances compare fairly.
        val k = cos(Math.toRadians(pts.first().lat))
        fun x(p: LatLng) = p.lng * k
        fun y(p: LatLng) = p.lat
        // Mirror the neighbours at the two ends so the curve leaves them in the line's own direction.
        val first = LatLng(2 * pts[0].lat - pts[1].lat, 2 * pts[0].lng - pts[1].lng)
        val last = LatLng(2 * pts.last().lat - pts[pts.size - 2].lat, 2 * pts.last().lng - pts[pts.size - 2].lng)
        val all = listOf(first) + pts + last

        val out = ArrayList<LatLng>((pts.size - 1) * steps + 1)
        out += pts[0]
        for (i in 1 until all.size - 2) {
            val p0 = all[i - 1]; val p1 = all[i]; val p2 = all[i + 1]; val p3 = all[i + 2]
            fun knot(a: LatLng, b: LatLng) = sqrt(hypot(x(b) - x(a), y(b) - y(a))).coerceAtLeast(1e-9)
            val t0 = 0.0
            val t1 = t0 + knot(p0, p1)
            val t2 = t1 + knot(p1, p2)
            val t3 = t2 + knot(p2, p3)
            for (s in 1..steps) {
                val t = t1 + (t2 - t1) * s / steps
                fun mix(a: Double, b: Double, ta: Double, tb: Double) = (tb - t) / (tb - ta) * a + (t - ta) / (tb - ta) * b
                fun axis(v0: Double, v1: Double, v2: Double, v3: Double): Double {
                    val a1 = mix(v0, v1, t0, t1); val a2 = mix(v1, v2, t1, t2); val a3 = mix(v2, v3, t2, t3)
                    val b1 = mix(a1, a2, t0, t2); val b2 = mix(a2, a3, t1, t3)
                    return mix(b1, b2, t1, t2)
                }
                out += if (s == steps) p2 else LatLng(axis(p0.lat, p1.lat, p2.lat, p3.lat), axis(p0.lng, p1.lng, p2.lng, p3.lng))
            }
        }
        return out
    }
}
