package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelAutoScroll
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
    val turner = remember(pagerState) { NovelPageTurner(pagerState) }
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(turner) { turner.followRests() }

    LaunchedEffect(state.isAutoScrolling, pagerState) {
        var isRunning = state.isAutoScrolling

        while (isRunning && currentCoroutineContext().isActive) {
            delay(NovelAutoScroll.pageMillis(currentState.settings.autoScrollSpeed))
            val shown = currentState
            val isLastPage = pagerState.currentPage >= pagerState.pageCount - 1

            isRunning = !isLastPage

            when {
                !isLastPage -> turner.turn(step = 1, state = shown, onEvent = currentOnEvent)
                shown.hasNextChapter -> currentOnEvent.openNextChapter()
                else -> currentOnEvent(NovelReaderEvent.AutoScrollStopped)
            }
        }
    }

    LaunchedEffect(turner) {
        snapshotFlow { currentState.pageTurn }
            // A turn asked before this pager opened belongs to the viewer it replaced.
            .drop(1)
            .filterNotNull()
            .collect { turn ->
                // On its own, so the next key finds this turn still running and goes on from its page.
                launch {
                    turner.turn(
                        step = if (turn.isForward) 1 else -1,
                        state = currentState,
                        onEvent = currentOnEvent,
                    )
                }
            }
    }
}
