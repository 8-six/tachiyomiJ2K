package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

// How far a slow pull goes, and how fast a short one is, to move a sheet of Material to its other place.
private val PullDistance = 56.dp
private val FlingVelocity = 125.dp

/**
 * How a [TachiDrawer] follows the finger, on its strip and on the list inside: the list moves the drawer before it
 * scrolls up, and after it reached its first row on the way down.
 */
internal class DrawerGesture(
    private val state: TachiDrawerState,
    private val spec: AnimationSpec<Float>,
    private val density: Density,
) : NestedScrollConnection,
    FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        animate(
            initialValue = state.offset,
            targetValue = state.positionOf(restAfter(initialVelocity)),
            initialVelocity = initialVelocity,
            animationSpec = spec,
        ) { value, _ -> scrollBy(value - state.offset) }

        return 0f
    }

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (available.y < 0f && source == NestedScrollSource.UserInput) drag(available.y) else Offset.Zero

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (source == NestedScrollSource.UserInput) drag(available.y) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity =
        if (available.y < 0f) settle(available) else Velocity.Zero

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity = settle(available)

    private fun drag(delta: Float): Offset = Offset(x = 0f, y = state.drag.dispatchRawDelta(delta))

    // A drawer that the list did not move leaves the fling to it.
    private suspend fun settle(velocity: Velocity): Velocity {
        if (state.offset <= 0f) return Velocity.Zero

        state.moveTo(stage = restAfter(velocity.y), spec = spec)

        return velocity
    }

    private fun restAfter(velocity: Float): TachiDrawerStage {
        val from = state.drag.settledValue
        val isFar = abs(state.offset - state.positionOf(from)) >= with(density) { PullDistance.toPx() }
        val isFast = abs(velocity) >= with(density) { FlingVelocity.toPx() }

        return when {
            isFast -> if (velocity < 0f) TachiDrawerStage.OPEN else TachiDrawerStage.STRIP
            isFar -> if (from == TachiDrawerStage.OPEN) TachiDrawerStage.STRIP else TachiDrawerStage.OPEN
            else -> from
        }
    }
}
