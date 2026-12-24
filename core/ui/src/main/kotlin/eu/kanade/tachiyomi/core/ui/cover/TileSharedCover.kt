package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import eu.kanade.tachiyomi.core.domain.WorkKey

/** Goes on a tile's whole touch area: a finger on it picks the tile whose cover will move, before the click lands. */
@Composable
fun Modifier.touchesSharedCover(
    work: WorkKey,
    origin: String,
): Modifier {
    val selection = LocalSharedCoverSelection.current ?: return this

    return pointerInput(selection, work, origin) {
        awaitEachGesture {
            // Watched on the way down and never consumed, so the tile's own gestures are unchanged.
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            selection.touched = SharedCoverKey(work = work, origin = origin)
        }
    }
}

/**
 * [sharedCover] for a cover in a list: it takes part only while its tile is the touched one, and then keeps [shape]
 * while it moves over the pages.
 */
@Composable
fun Modifier.tileSharedCover(
    work: WorkKey,
    origin: String,
    shape: Shape,
): Modifier {
    val selection = LocalSharedCoverSelection.current ?: return this
    val isTouched by
        remember(selection, work, origin) {
            derivedStateOf { selection.touched == SharedCoverKey(work = work, origin = origin) }
        }

    return if (isTouched) sharedCover(work = work, origin = origin, shape = shape).clip(shape) else this
}
