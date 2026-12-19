package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelAutoScroll
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Hands-free reading and volume-key moves of the paged mode: auto-scroll turns a page on the speed's interval, opens
 * the next chapter after the last page and stops at the end of the book; a volume key turns one page.
 */
@Composable
internal fun NovelPagerMotion(
    pagerState: PagerState,
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    // A turn asked before this pager opened belongs to the viewer it replaced.
    var handledTurn by remember { mutableLongStateOf(state.pageTurn?.id ?: 0L) }

    LaunchedEffect(state.isAutoScrolling, pagerState) {
        var isRunning = state.isAutoScrolling

        while (isRunning && currentCoroutineContext().isActive) {
            delay(NovelAutoScroll.pageMillis(currentState.settings.autoScrollSpeed))
            val shown = currentState
            val isLastPage = pagerState.currentPage >= pagerState.pageCount - 1

            isRunning = !isLastPage

            when {
                !isLastPage -> pagerState.turn(step = 1, state = shown, onEvent = currentOnEvent)
                shown.hasNextChapter -> currentOnEvent(NovelReaderEvent.NextChapterRequested)
                else -> currentOnEvent(NovelReaderEvent.AutoScrollStopped)
            }
        }
    }

    LaunchedEffect(state.pageTurn?.id, pagerState) {
        val turn = state.pageTurn

        if (turn != null && turn.id > handledTurn) {
            handledTurn = turn.id
            pagerState.turn(
                step = if (turn.isForward) 1 else -1,
                state = currentState,
                onEvent = currentOnEvent,
            )
        }
    }
}
