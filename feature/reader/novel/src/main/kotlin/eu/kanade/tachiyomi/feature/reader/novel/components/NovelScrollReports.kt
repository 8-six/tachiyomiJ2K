package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.text.TextLayoutResult
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

@Composable
internal fun ReportShownPosition(
    listState: LazyListState,
    layouts: SnapshotStateMap<String, TextLayoutResult>,
    isPositioned: () -> Boolean,
    onShow: (ShownPosition) -> Unit,
) {
    val currentIsPositioned by rememberUpdatedState(isPositioned)
    val currentOnShow by rememberUpdatedState(onShow)

    LaunchedEffect(listState, layouts) {
        snapshotFlow { if (currentIsPositioned()) shownPosition(listState = listState, layouts = layouts) else null }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { shown -> currentOnShow(shown) }
    }
}

@Composable
internal fun ReportWindowEdges(
    listState: LazyListState,
    isTextEnded: () -> Boolean,
    isPositioned: () -> Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val currentIsPositioned by rememberUpdatedState(isPositioned)
    val currentIsTextEnded by rememberUpdatedState(isTextEnded)
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(listState) {
        snapshotFlow { currentIsPositioned() && listState.canScrollBackward && currentIsTextEnded() }
            .distinctUntilChanged()
            .filter { isAtEnd -> isAtEnd }
            .collect { currentOnEvent(NovelReaderEvent.EndReached) }
    }

    // Coming back to the top after leaving it loads the chapter above; the first frame at the top does not.
    LaunchedEffect(listState) {
        var hasLeftTop = false

        snapshotFlow { if (currentIsPositioned()) listState.canScrollBackward else null }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { canScrollBack ->
                if (canScrollBack) {
                    hasLeftTop = true
                } else if (hasLeftTop) {
                    hasLeftTop = false
                    currentOnEvent(NovelReaderEvent.StartReached)
                }
            }
    }
}

@Composable
internal fun ReportSingleChapterFit(
    listState: LazyListState,
    chapterPath: String?,
    text: String?,
    isPositioned: () -> Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val currentIsPositioned by rememberUpdatedState(isPositioned)
    val currentOnEvent by rememberUpdatedState(onEvent)

    // Reported once per text: a chapter that never scrolls cannot reach its end, yet it is not read either.
    LaunchedEffect(key1 = listState, key2 = chapterPath, key3 = text) {
        if (text != null) {
            snapshotFlow {
                currentIsPositioned() && !listState.canScrollBackward && listState.isTextEnded(chapterPath)
            }.first { fits -> fits }

            currentOnEvent(NovelReaderEvent.ContentFitsViewport)
        }
    }
}

private fun shownPosition(
    listState: LazyListState,
    layouts: SnapshotStateMap<String, TextLayoutResult>,
): ShownPosition? {
    val item =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
            info.contentType == TYPE_BODY && info.offset + info.size > 0
        } ?: return null
    val path = item.key as String

    return layouts[path]?.let { layout ->
        val line = layout.getLineForVerticalPosition((-item.offset).coerceAtLeast(0).toFloat())

        ShownPosition(chapterPath = path, offset = layout.getLineStart(line).toLong())
    }
}

// Whether the last line of the last loaded chapter is on screen; what comes under it is not text.
internal fun LazyListState.isTextEnded(lastPath: String?): Boolean {
    val info = layoutInfo
    val last = info.visibleItemsInfo.lastOrNull { item -> item.contentType == TYPE_BODY }

    return last != null && last.key == lastPath &&
        last.offset + last.size <= info.viewportEndOffset - info.afterContentPadding
}
