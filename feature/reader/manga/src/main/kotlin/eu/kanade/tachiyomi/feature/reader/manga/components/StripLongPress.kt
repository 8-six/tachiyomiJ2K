package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import eu.kanade.tachiyomi.feature.reader.manga.state.LongPressedPages
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState

/** The strip item a long press lands on opens its page actions, as J2K's webtoon viewer does. */
@Composable
internal fun rememberStripLongPressHandler(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
): (item: Int) -> Unit {
    val currentViewerPages by rememberUpdatedState(state.viewerPages)
    val currentOnEvent by rememberUpdatedState(onEvent)

    return remember {
        { item ->
            currentViewerPages.getOrNull(item - 1)?.let { page ->
                currentOnEvent(MangaReaderEvent.PageLongPressed(LongPressedPages.from(page)))
            }
        }
    }
}

internal fun Modifier.stripLongPress(
    listState: LazyListState,
    onLongPress: (item: Int) -> Unit,
): Modifier =
    pointerInput(listState) {
        // A drag cancels the press, since the list consumes the scroll first, and the release after a long press is
        // consumed so the reader's tap handler does not also see a tap.
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val press = awaitLongPressOrCancellation(down.id)

            if (press != null) {
                val y = press.position.y.toInt()

                listState.layoutInfo.visibleItemsInfo
                    .firstOrNull { item -> y >= item.offset && y < item.offset + item.size }
                    ?.let { item -> onLongPress(item.index) }

                do {
                    val event = awaitPointerEvent()

                    event.changes.forEach { change -> change.consume() }
                } while (event.changes.any { change -> change.pressed })
            }
        }
    }
