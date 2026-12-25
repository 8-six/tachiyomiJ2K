package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import kotlin.math.abs

private val SwipeThroughDistance = 72.dp

/**
 * J2K's swipe past the end of a chapter into the one there: a drag that keeps going where nothing is left to scroll
 * opens the chapter [sideOf] names for it, once per drag.
 */
@Composable
fun rememberSwipeThrough(
    sideOf: (drag: Offset) -> TransitionSide?,
    onOpen: (TransitionSide) -> Unit,
): NestedScrollConnection {
    val currentSideOf by rememberUpdatedState(sideOf)
    val currentOnOpen by rememberUpdatedState(onOpen)
    val threshold = with(LocalDensity.current) { SwipeThroughDistance.toPx() }

    return remember(threshold) {
        object : NestedScrollConnection {
            private var dragged = 0f
            private var side: TransitionSide? = null

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available != Offset.Zero) {
                    val target = currentSideOf(available)

                    // Turning back starts the drag over.
                    if (target != side) dragged = 0f

                    side = target

                    val before = dragged

                    dragged += abs(available.x) + abs(available.y)

                    if (target != null && before < threshold && dragged >= threshold) currentOnOpen(target)
                }

                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                dragged = 0f

                return Velocity.Zero
            }
        }
    }
}
