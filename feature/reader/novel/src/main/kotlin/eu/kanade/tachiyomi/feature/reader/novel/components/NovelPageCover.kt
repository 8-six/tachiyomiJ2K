package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import eu.kanade.tachiyomi.core.novel.text.NovelTextSearch
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState

/** The pixels of a page under the search bar, at its [top], and under the keyboard, at its [bottom]. */
internal data class NovelPageCover(
    val top: Int,
    val bottom: Int,
)

/** What shows of a page [height] pixels tall. */
internal fun NovelPageCover.clearOf(height: Int): IntRange = top..height - bottom

/**
 * Moves the page up or down while the shown match of the search is under the search bar or the keyboard. Cutting the
 * chapter into shorter pages would show it too, but it would lay the chapter out again and change the page being read.
 */
@Composable
internal fun Modifier.keepingMatchInView(
    state: NovelReaderUiState,
    paged: PagedLayout,
    pagerState: PagerState,
    clear: IntRange,
): Modifier {
    val search = state.tools.search
    val match = search.current.takeIf { search.chapterPath == state.currentChapter?.path }
    val currentClear by rememberUpdatedState(clear)
    val target by remember(match, paged, pagerState) {
        derivedStateOf { paged.shiftFor(match, pagerState.currentPage, currentClear) }
    }

    val shift by animateFloatAsState(
        targetValue = target,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "matchShift",
    )

    return graphicsLayer { translationY = shift }
}

internal fun PagedLayout.shiftFor(
    match: NovelTextSearch.Match?,
    pageIndex: Int,
    clear: IntRange,
): Float {
    val page = pages.getOrNull(pageIndex)

    if (match == null || page == null || match.start !in page.start until page.end) return 0f

    val line = text.getLineForOffset(match.start)
    val top = text.getLineTop(line) - page.top
    val bottom = text.getLineBottom(line) - page.top

    return when {
        top < clear.first -> clear.first - top

        // The bar wins where both would cover the line.
        bottom > clear.last -> maxOf(a = clear.last - bottom, b = clear.first - top)

        else -> 0f
    }
}
