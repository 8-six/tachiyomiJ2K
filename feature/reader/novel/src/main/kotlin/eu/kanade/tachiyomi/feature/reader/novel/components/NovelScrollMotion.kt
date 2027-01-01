package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalDensity
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelAutoScroll
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlin.math.floor

// J2K's webtoon viewer moves three quarters of the screen per key, so a line stays in view across the move.
private const val TURN_FRACTION = 0.75f

/**
 * Hands-free scrolling and volume-key moves of the scroll modes. Auto-scroll moves the list every frame once
 * [isPositioned]; at the bottom it opens the next chapter in the chapter mode, waits for the next one in the continuous
 * mode, and stops at the end of the book.
 */
@Composable
internal fun NovelScrollMotion(
    listState: LazyListState,
    state: NovelReaderUiState,
    isPositioned: () -> Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val density = LocalDensity.current.density
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentIsPositioned by rememberUpdatedState(isPositioned)
    // A turn asked before this viewer opened belongs to the viewer it replaced.
    var handledTurn by remember { mutableLongStateOf(state.pageTurn?.id ?: 0L) }

    LaunchedEffect(state.isAutoScrolling, listState) {
        if (state.isAutoScrolling) {
            listState
                .autoScroll(state = { currentState }, isPositioned = { currentIsPositioned() }, density = density)
                ?.let { event ->
                    if (event == NovelReaderEvent.NextChapterRequested) {
                        currentOnEvent.openNextChapter()
                    } else {
                        currentOnEvent(event)
                    }
                }
        }
    }

    LaunchedEffect(state.pageTurn?.id, listState) {
        val turn = state.pageTurn

        if (turn != null && turn.id > handledTurn) {
            handledTurn = turn.id
            listState.turn(isForward = turn.isForward, state = currentState, onEvent = currentOnEvent)
        }
    }
}

// Scrolls every frame until the bottom asks for an event, which it returns; fractions of a pixel carry over.
private suspend fun LazyListState.autoScroll(
    state: () -> NovelReaderUiState,
    isPositioned: () -> Boolean,
    density: Float,
): NovelReaderEvent? {
    var last = withFrameMillis { frame -> frame }
    var pending = 0f
    var end: NovelReaderEvent? = null

    while (currentCoroutineContext().isActive && end == null) {
        val now = withFrameMillis { frame -> frame }
        val shown = state()

        pending += NovelAutoScroll.pixelsPerMilli(shown.settings.autoScrollSpeed, density) * (now - last)
        last = now

        if (!canScrollForward && isPositioned()) {
            end = shown.scrollEnd()
        } else if (pending >= 1f && isPositioned()) {
            val whole = floor(pending)

            scrollBy(whole)
            pending -= whole
        }
    }

    return end
}

// At the bottom the chapter mode opens the next chapter, the continuous mode waits (null) while the window loads the
// next one, and the end of the book stops auto-scroll.
private fun NovelReaderUiState.scrollEnd(): NovelReaderEvent? {
    val isLastLoaded = chapters.lastOrNull()?.path == currentChapterPath
    val isBookEnd = isLastLoaded && !hasNextChapter

    return when {
        settings.readingMode == NovelReadingMode.CHAPTER && hasNextChapter -> NovelReaderEvent.NextChapterRequested
        settings.readingMode == NovelReadingMode.CHAPTER -> NovelReaderEvent.AutoScrollStopped
        isAppending -> null
        appendError != null || isBookEnd -> NovelReaderEvent.AutoScrollStopped
        else -> null
    }
}

private suspend fun LazyListState.turn(
    isForward: Boolean,
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val isChapterMode = state.settings.readingMode == NovelReadingMode.CHAPTER
    val viewport = layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset
    val distance = viewport * TURN_FRACTION * if (isForward) 1f else -1f

    when {
        isChapterMode && isForward && !canScrollForward && state.hasNextChapter -> {
            onEvent.openNextChapter()
        }

        isChapterMode && !isForward && !canScrollBackward && state.hasPreviousChapter -> {
            onEvent(NovelReaderEvent.PreviousChapterEndRequested)
        }

        state.settings.isPageMotionOn -> {
            animateScrollBy(distance)
        }

        else -> {
            scrollBy(distance)
        }
    }
}
