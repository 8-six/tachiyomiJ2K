package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState

// The first frame of a navigation also measures and composes the whole screen, about 55 ms on a mid-range phone.
// The list shows its parts over the next frames instead: the header, a few rows, then the rest.
private fun LazyListState.isScrolledPast(): Boolean = firstVisibleItemIndex > 0

internal const val REVEAL_ROWS = 1
internal const val REVEAL_ALL = 2
internal const val FIRST_ROWS = 4

internal fun List<EntryChapterRow>.revealedAt(stage: Int): List<EntryChapterRow> =
    when {
        stage >= REVEAL_ALL -> this
        stage >= REVEAL_ROWS -> take(FIRST_ROWS)
        else -> emptyList()
    }

// A list that comes back scrolled, from the reader, has everything at once so its position holds.
@Composable
internal fun rememberRevealStage(listState: LazyListState): Int {
    var stage by remember { mutableIntStateOf(if (listState.isScrolledPast()) REVEAL_ALL else 0) }

    LaunchedEffect(Unit) {
        while (stage < REVEAL_ALL) {
            withFrameNanos { }
            stage++
        }
    }

    return stage
}

// The chapter rows, each with the divider that marks the chapters missing before it.
internal fun LazyListScope.chapterRows(
    state: EntryUiState,
    actions: EntryActions,
    chapters: List<EntryChapterRow>,
) {
    val isSelecting = state.selection.isActive

    items(chapters, key = { it.path }, contentType = { "chapter" }) { chapter ->
        Column {
            if (chapter.missingBefore > 0) MissingChaptersDivider(count = chapter.missingBefore)

            SwipeableChapterRow(chapter = chapter, isEnabled = !isSelecting, onEvent = actions.onChapterEvent) {
                ChapterItem(
                    chapter = chapter,
                    kind = state.kind,
                    isTitleHidden = state.listSettings.shown.isTitleHidden,
                    isSelecting = isSelecting,
                    isSelected = chapter.path in state.selection.paths,
                    onClick = { actions.onChapterTap(chapter.path, isSelecting) },
                    onLongClick = { actions.onSelectionEvent(EntrySelectionEvent.LongPressed(chapter.path)) },
                    onEvent = actions.onChapterEvent,
                )
            }

            if (chapter.missingAfter > 0) MissingChaptersDivider(count = chapter.missingAfter)
        }
    }
}
