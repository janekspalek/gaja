package com.gaja.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.gaja.app.R

/** Brand warning colour: location off, offline, limits, demo badge. */
val Warning = Color(0xFFF2B441)

/**
 * Gaja's own stroke icons (brand pack, 24dp, 1.8 stroke) as ImageVectors, so they drop in
 * wherever a Material icon went and take the tint they are given.
 */
object GajaIcons {
    private val v: @Composable (Int) -> ImageVector = { ImageVector.vectorResource(it) }
    val Search @Composable get() = v(R.drawable.ic_search)
    val Place @Composable get() = v(R.drawable.ic_place)
    val MyLocation @Composable get() = v(R.drawable.ic_my_location)
    val LocationOff @Composable get() = v(R.drawable.ic_location_off)
    val WifiOff @Composable get() = v(R.drawable.ic_wifi_off)
    val Swap @Composable get() = v(R.drawable.ic_swap)
    val Train @Composable get() = v(R.drawable.ic_train)
    val Bus @Composable get() = v(R.drawable.ic_bus)
    val Walk @Composable get() = v(R.drawable.ic_walk)
    val Star @Composable get() = v(R.drawable.ic_star)
    val Schedule @Composable get() = v(R.drawable.ic_schedule)
    val Route @Composable get() = v(R.drawable.ic_route)
    val Map @Composable get() = v(R.drawable.ic_map)
    val ChevronDown @Composable get() = v(R.drawable.ic_chevron_down)
    val ChevronRight @Composable get() = v(R.drawable.ic_chevron_right)
    val Close @Composable get() = v(R.drawable.ic_close)
    val ArrowBack @Composable get() = v(R.drawable.ic_arrow_back)
    val Mark @Composable get() = v(R.drawable.gaja_mark)
    val Live @Composable get() = v(R.drawable.ic_live)
    val Layers @Composable get() = v(R.drawable.ic_layers)
    val Share @Composable get() = v(R.drawable.ic_share)
    val Bookmark @Composable get() = v(R.drawable.ic_bookmark)
    val Gauge @Composable get() = v(R.drawable.ic_gauge)
    val Globe @Composable get() = v(R.drawable.ic_globe)
    val Moon @Composable get() = v(R.drawable.ic_dark_mode)
    val Crowding @Composable get() = v(R.drawable.ic_crowding)
}
