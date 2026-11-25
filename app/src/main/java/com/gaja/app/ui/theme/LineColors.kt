package com.gaja.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Official Seoul line colours, shared by route chips and map lines. */
object LineColors {
    private val subway = mapOf(
        "1" to Color(0xFF0052A4),
        "2" to Color(0xFF00A84D),
        "3" to Color(0xFFEF7C1C),
        "4" to Color(0xFF00A5DE),
        "5" to Color(0xFF996CAC),
        "6" to Color(0xFFCD7C2F),
        "7" to Color(0xFF747F00),
        "8" to Color(0xFFE6186C),
        "9" to Color(0xFFBDB092),
        "신분당" to Color(0xFFD4003B),
        "수인분당" to Color(0xFFFABE00),
        "경의중앙" to Color(0xFF77C4A3),
        "공항철도" to Color(0xFF0090D2),
        "경춘" to Color(0xFF0C8E72),
        "경강" to Color(0xFF003DA5),
        "서해" to Color(0xFF8FC31F),
        "우이신설" to Color(0xFFB0CE18),
        "신림" to Color(0xFF6789CA),
    )

    val BusTrunk = Color(0xFF3D5BAB)    // 간선 (blue)
    val BusBranch = Color(0xFF5BB025)   // 지선 (green)
    val BusExpress = Color(0xFFE60012)  // 광역 (red)
    val BusCircular = Color(0xFFF2B70A) // 순환 (yellow)
    val Walk = Color(0xFF3A4150)

    fun subway(key: String): Color = subway[key] ?: Color(0xFF8B94A3)

    /** Seoul bus colour by route number pattern. */
    fun bus(number: String): Color {
        val digits = number.filter { it.isDigit() }
        return when {
            number.startsWith("M") || number.startsWith("N") -> BusExpress
            digits.length == 4 && digits.startsWith("9") -> BusExpress
            digits.length == 4 -> BusBranch
            digits.length == 2 -> BusCircular
            else -> BusTrunk
        }
    }
}
