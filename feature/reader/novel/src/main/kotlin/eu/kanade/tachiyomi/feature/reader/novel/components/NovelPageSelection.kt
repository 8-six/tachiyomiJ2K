package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPage
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.clippedTo

/**
 * The character of [page] under [position], a point of the page. It stays on the page, so a finger below the last
 * line or above the first one picks the nearest word of this page and never one of the next.
 */
internal fun TextLayoutResult.offsetOnPage(
    page: NovelPage,
    position: Offset,
): Int {
    val last = (page.end - 1).coerceAtLeast(page.start)

    return getOffsetForPosition(Offset(x = position.x, y = position.y + page.top))
        .coerceIn(minimumValue = page.start, maximumValue = last)
}

/** [offsetOnPage] of the shown [page], or null while no page is shown. */
internal fun TextLayoutResult.offsetOnPage(
    page: NovelPage?,
    position: Offset,
): Int? = page?.let { shown -> offsetOnPage(page = shown, position = position) }

/**
 * The parts of these marks on [page]. Only the pages a mark reaches get new marks, so the other pages skip their
 * redraw when the selection or a highlight changes.
 */
internal fun NovelMarks.onPage(page: NovelPage): NovelMarks =
    copy(marks = marks.clippedTo(start = page.start, end = page.end))

/**
 * A long press on [page] selects the word under it and dragging extends the selection over the page, as in the
 * scrolling modes. A long press on a table is left to the table's own handler, which knows the cell under it.
 * [layout] is read at each touch, so a new layout of the same pages is used at once.
 */
internal fun Modifier.selectingOnPage(
    chapterPath: String,
    page: NovelPage,
    layout: () -> TextLayoutResult,
    isInTable: (Int) -> Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
): Modifier =
    pointerInput(chapterPath, page) {
        detectDragGesturesAfterLongPress(
            onDragStart = { position ->
                val offset = layout().offsetOnPage(page, position)

                if (!isInTable(offset)) {
                    onEvent(NovelReaderToolEvent.SelectionStarted(chapterPath, offset))
                }
            },
            onDrag = { change, _ ->
                onEvent(NovelReaderToolEvent.SelectionExtended(layout().offsetOnPage(page, change.position)))
            },
        )
    }

/**
 * What a tap at [offset] of [chapter] does to the text tools before anything else: it edits the highlight under it,
 * or closes the selection. Null leaves the tap to the reader (links, pages, the menu).
 */
internal fun textToolTap(
    state: NovelReaderUiState,
    chapter: NovelChapterText,
    offset: Int?,
): NovelReaderToolEvent? {
    val highlightId = offset?.let { at -> state.tools.highlightAt(chapter = chapter, offset = at)?.id }

    return when {
        highlightId != null -> NovelReaderToolEvent.HighlightTapped(highlightId)
        state.tools.selection != null -> NovelReaderToolEvent.SelectionCleared
        else -> null
    }
}
