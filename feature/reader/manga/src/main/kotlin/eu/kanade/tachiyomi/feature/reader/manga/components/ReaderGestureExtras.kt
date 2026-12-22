package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.TransitionSide
import kotlin.math.abs

// J2K's zoom step per notch of the mouse wheel.
private const val WHEEL_ZOOM_STEP = 1.25f
private val SwipeThroughDistance = 72.dp

/** J2K's Ctrl + mouse wheel: zooms a step per notch instead of turning or scrolling. */
internal fun Modifier.ctrlWheelZoom(
    key: Any,
    onZoom: (factor: Float, width: Float, height: Float) -> Unit,
): Modifier =
    pointerInput(key) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val delta =
                    event.changes
                        .firstOrNull()
                        ?.run { scrollDelta.y }
                        ?: 0f
                val isZoom = event.type == PointerEventType.Scroll && event.keyboardModifiers.isCtrlPressed

                if (isZoom && delta != 0f) {
                    val factor = if (delta < 0f) WHEEL_ZOOM_STEP else 1f / WHEEL_ZOOM_STEP

                    onZoom(factor, size.width.toFloat(), size.height.toFloat())
                    event.changes.forEach { change -> change.consume() }
                }
            }
        }
    }

/**
 * J2K's swipe past a chapter transition into that chapter: a drag that keeps going outward on the transition, where
 * nothing is left to scroll, opens it.
 */
@Composable
internal fun rememberSwipeThrough(
    shownTransition: TransitionSide?,
    onEvent: (MangaReaderEvent) -> Unit,
): NestedScrollConnection {
    val side by rememberUpdatedState(shownTransition)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val threshold = with(LocalDensity.current) { SwipeThroughDistance.toPx() }

    return remember(threshold) {
        object : NestedScrollConnection {
            private var dragged = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val target = side

                if (target != null && source == NestedScrollSource.UserInput) {
                    val before = dragged

                    dragged += abs(available.x) + abs(available.y)

                    if (before < threshold && dragged >= threshold) {
                        currentOnEvent(
                            if (target == TransitionSide.NEXT) {
                                MangaReaderEvent.NextChapterRequested
                            } else {
                                MangaReaderEvent.PreviousChapterRequested
                            },
                        )
                    }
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
