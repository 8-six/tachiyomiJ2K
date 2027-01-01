package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.snapshotFlow
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState

/** Turns the pages of [pagerState], each turn counting from the page the one still running goes to. */
internal class NovelPageTurner(
    private val pagerState: PagerState,
) {
    private var turningTo: Int? = null

    /** Once the pager comes to rest, a turn that a finger took back no longer counts. */
    suspend fun followRests() {
        snapshotFlow { pagerState.isScrollInProgress }.collect { isMoving -> if (!isMoving) turningTo = null }
    }

    /** Moves [step] pages, past either end to the chapter there. */
    suspend fun turn(
        step: Int,
        state: NovelReaderUiState,
        onEvent: (NovelReaderEvent) -> Unit,
    ) {
        val target = (turningTo ?: pagerState.currentPage) + step

        when {
            target < 0 -> if (state.hasPreviousChapter) onEvent(NovelReaderEvent.PreviousChapterEndRequested)
            target >= pagerState.pageCount -> if (state.hasNextChapter) onEvent.openNextChapter()
            else -> moveTo(page = target, isAnimated = state.settings.isPageMotionOn)
        }
    }

    private suspend fun moveTo(
        page: Int,
        isAnimated: Boolean,
    ) {
        turningTo = page

        if (isAnimated) pagerState.animateScrollToPage(page) else pagerState.scrollToPage(page)

        turningTo = null
    }
}
