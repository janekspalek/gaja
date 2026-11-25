package com.gaja.app.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.gaja.app.ui.theme.Sheet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Where a [GajaSheet] rests: an index into the stops passed to it, lowest first. */
@Stable
class GajaSheetState(initialStop: Int) {
    /** The stop the sheet rests at, or is settling towards. Changes only when a drag ends. */
    var stop by mutableIntStateOf(initialStop)
        internal set

    /** Current height in px while dragging or settling; NaN until first laid out. */
    var heightPx by mutableFloatStateOf(Float.NaN)
        internal set

    internal var settle: Job? = null

    companion object {
        val Saver = Saver<GajaSheetState, Int>(save = { it.stop }, restore = { GajaSheetState(it) })
    }
}

@Composable
fun rememberGajaSheetState(initialStop: Int = 1): GajaSheetState =
    rememberSaveable(saver = GajaSheetState.Saver) { GajaSheetState(initialStop) }

/**
 * A bottom sheet that is dragged between [stops] (heights, lowest first), by its handle and header
 * or by scrolling a list inside it past its top. A fling moves to the next stop in that direction;
 * tapping the handle steps up, and back down from the top. The sheet's height changes rather than
 * its position, so whatever sits at the bottom of [content] (a button) stays on screen.
 */
@Composable
fun GajaSheet(
    state: GajaSheetState,
    stops: List<Dp>,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val px = remember(stops, density) { stops.map { with(density) { it.toPx() } } }
    val scope = rememberCoroutineScope()
    val min = px.first()
    val max = px.last()

    LaunchedEffect(px) {
        val target = px[state.stop.coerceIn(px.indices)]
        if (state.heightPx.isNaN()) state.heightPx = target else state.animateTo(scope, state.stop.coerceIn(px.indices), px, 0f)
    }

    fun dragBy(dy: Float): Float {
        val old = state.heightPx
        state.heightPx = (old - dy).coerceIn(min, max)
        return old - state.heightPx
    }

    fun settle(velocity: Float) {
        val h = state.heightPx
        val target = when {
            velocity < -FLING -> px.indexOfFirst { it > h + 1f }.takeIf { it >= 0 } ?: px.lastIndex
            velocity > FLING -> px.indexOfLast { it < h - 1f }.takeIf { it >= 0 } ?: 0
            else -> px.indices.minBy { abs(px[it] - h) }
        }
        state.animateTo(scope, target, px, velocity)
    }

    val nested = remember(px) {
        object : NestedScrollConnection {
            // Scrolling a list up grows the sheet first; scrolling down past the list's top shrinks it.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y >= 0f || state.heightPx >= max) return Offset.Zero
                state.settle?.cancel()
                return Offset(0f, -dragBy(available.y))
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y <= 0f || state.heightPx <= min) return Offset.Zero
                state.settle?.cancel()
                return Offset(0f, -dragBy(available.y))
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val resting = px.any { abs(it - state.heightPx) < 1f }
                if (resting) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }

    Column(
        modifier.fillMaxWidth()
            .layout { m, c ->
                val h = (if (state.heightPx.isNaN()) px[state.stop.coerceIn(px.indices)] else state.heightPx)
                    .roundToInt().coerceAtMost(c.maxHeight)
                val p = m.measure(c.copy(minHeight = h, maxHeight = h))
                layout(p.width, h) { p.place(0, 0) }
            }
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Sheet)
            .nestedScroll(nested)
            .draggable(
                rememberDraggableState { dragBy(it) },
                Orientation.Vertical,
                onDragStarted = { state.settle?.cancel() },
                onDragStopped = { settle(it) },
            ),
    ) {
        Box(
            Modifier.align(Alignment.CenterHorizontally)
                .clickable(remember { MutableInteractionSource() }, indication = null) {
                    state.animateTo(scope, if (state.stop < px.lastIndex) state.stop + 1 else 0, px, 0f)
                },
        ) { SheetHandle(Modifier.padding(horizontal = 24.dp)) }
        content()
    }
}

private fun GajaSheetState.animateTo(scope: CoroutineScope, index: Int, px: List<Float>, velocity: Float) {
    stop = index
    settle?.cancel()
    val from = heightPx.takeUnless { it.isNaN() } ?: px[index]
    settle = scope.launch {
        // Height grows as the finger moves up, so the drag velocity's sign flips.
        animate(from, px[index], initialVelocity = -velocity, animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)) { v, _ ->
            heightPx = v
        }
    }
}

private const val FLING = 900f

/** 1 while [heightPx] is at or below [from], fading to 0 at [to]: for controls that ride on top of a sheet. */
fun fadeAbove(heightPx: Float, from: Float, to: Float): Float =
    if (heightPx.isNaN() || to <= from) 1f else (1f - (heightPx - from) / (to - from) * 1.6f).coerceIn(0f, 1f)
