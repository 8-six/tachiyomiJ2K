package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus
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

// Only the first opening is staged: the stage reached is kept on the back stack, so a list that comes back from the
// reader has its rows in the first frame and its position holds. While the work loads only the header shows, and the
// stages start once it is read.
@Composable
internal fun rememberRevealStage(
    listState: LazyListState,
    isLoading: Boolean,
): Int {
    var stage by rememberSaveable { mutableIntStateOf(if (listState.isScrolledPast()) REVEAL_ALL else 0) }

    LaunchedEffect(isLoading) {
        while (!isLoading && stage < REVEAL_ALL) {
            withFrameNanos { }
            stage++
        }
    }

    return stage
}

// The chapter rows and the dividers that mark the chapters missing around them, in J2K's list order.
internal fun LazyListScope.chapterRows(
    state: EntryUiState,
    actions: EntryActions,
    chapters: List<EntryChapterRow>,
) {
    val isSelecting = state.selection.isActive

    chapters.forEachIndexed { index, chapter ->
        // A card group ends at the list's ends and at each missing-chapters divider, as J2K's groups do.
        val previous = chapters.getOrNull(index - 1)
        val next = chapters.getOrNull(index + 1)
        val isFirst = previous == null || chapter.missingBefore > 0 || previous.missingAfter > 0
        val isLast = next == null || chapter.missingAfter > 0 || next.missingBefore > 0

        if (chapter.missingBefore > 0) {
            item(key = missingKey(chapter, isAfter = false), contentType = "missing") {
                MissingChaptersDivider(count = chapter.missingBefore)
            }
        }

        item(key = chapter.path, contentType = "chapter") {
            val side = TachiTokens.ListHorizontalMargin
            val gap = LocalTachiSpacing.current.scaled(CardGap)

            SwipeableChapterRow(
                chapter = chapter,
                isEnabled = !isSelecting,
                onEvent = actions.onChapterEvent,
                modifier =
                    Modifier
                        // Rows only fade: a placement animation of their own would lag the header as its
                        // description unfolds, and they would cross the count row above them.
                        .animateItem(placementSpec = null)
                        .padding(start = side, end = side, bottom = gap)
                        .clip(chapterShape(isFirst = isFirst, isLast = isLast)),
            ) {
                ChapterItem(
                    chapter = chapter,
                    kind = state.kind,
                    isTitleHidden = state.listSettings.shown.isTitleHidden,
                    isSelecting = isSelecting,
                    isSelected = chapter.path in state.selection.paths,
                    isDownloadable =
                        !state.header.isLocal && (!state.header.isSourceMissing || chapter.isDownloadTouched),
                    onClick = { actions.onChapterTap(chapter.path, isSelecting) },
                    onLongClick = { actions.onSelectionEvent(EntrySelectionEvent.LongPressed(chapter.path)) },
                    onEvent = actions.onChapterEvent,
                )
            }
        }

        if (chapter.missingAfter > 0) {
            item(key = missingKey(chapter, isAfter = true), contentType = "missing") {
                MissingChaptersDivider(count = chapter.missingAfter)
            }
        }
    }
}

private val CardGap = 2.dp
private val OuterCorner = 16.dp
private val InnerCorner = 3.dp

private fun chapterShape(
    isFirst: Boolean,
    isLast: Boolean,
): Shape {
    val top = if (isFirst) OuterCorner else InnerCorner
    val bottom = if (isLast) OuterCorner else InnerCorner

    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

private fun missingKey(
    chapter: EntryChapterRow,
    isAfter: Boolean,
): String = "missing-${if (isAfter) "after" else "before"}-${chapter.path}"

// Queued, saved or failed: a state still worth showing when nothing more can be fetched.
private val EntryChapterRow.isDownloadTouched: Boolean
    get() = download != null && download.status != EntryDownloadStatus.NOT_DOWNLOADED
