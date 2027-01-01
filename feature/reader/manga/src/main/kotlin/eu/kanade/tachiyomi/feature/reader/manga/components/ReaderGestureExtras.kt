package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.components.rememberSwipeThrough

// J2K's zoom step per notch of the mouse wheel.
private const val WHEEL_ZOOM_STEP = 1.25f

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

/** J2K's swipe past a chapter transition into that chapter. */
@Composable
internal fun rememberTransitionSwipe(
    shownTransition: TransitionSide?,
    onEvent: (MangaReaderEvent) -> Unit,
): NestedScrollConnection =
    rememberSwipeThrough(
        // A strip too short to scroll shows its transition at rest, so there a drag back is no way forward.
        sideOf = { drag ->
            shownTransition?.takeIf { side ->
                drag.y == 0f || side == if (drag.y < 0f) TransitionSide.NEXT else TransitionSide.PREVIOUS
            }
        },
        onOpen = { side ->
            onEvent(
                when (side) {
                    TransitionSide.NEXT -> MangaReaderEvent.NextChapterRequested
                    TransitionSide.PREVIOUS -> MangaReaderEvent.PreviousChapterEndRequested
                },
            )
        },
    )
