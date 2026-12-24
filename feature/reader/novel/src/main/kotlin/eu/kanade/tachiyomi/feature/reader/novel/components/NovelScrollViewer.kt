package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelJump
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.readerErrorMessage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

const val NOVEL_READER_LIST_TAG = "novel_reader_list"

private const val HEADER_KEY_PREFIX = "header:"
private const val FOOTER_KEY = "footer:"
private const val TYPE_BODY = 0
private const val TYPE_HEADER = 1
private const val TYPE_FOOTER = 2
private const val NO_JUMP = -1L

/**
 * The continuous and chapter modes: the loaded chapters one after another in a list, each laid out as one text. The
 * list reports the first visible character, the ends of the window and a chapter that fits on screen.
 */
@Composable
internal fun NovelScrollViewer(
    state: NovelReaderUiState,
    style: TextStyle,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    insets: PaddingValues = PaddingValues(),
) {
    val listState = rememberLazyListState()
    // A new style makes every stored layout stale, so the map starts over with it.
    val layouts = remember(style) { mutableStateMapOf<String, TextLayoutResult>() }
    var appliedJump by remember { mutableLongStateOf(NO_JUMP) }
    val place = rememberSaveable(saver = NovelReadingPlace.Saver) { NovelReadingPlace() }
    val currentOnEvent by rememberUpdatedState(onEvent)
    val chapters by rememberUpdatedState(state.chapters)
    val jumpId by rememberUpdatedState(state.jump?.id ?: NO_JUMP)
    val hasHeaders = state.settings.readingMode == NovelReadingMode.CONTINUOUS
    val isPositioned by remember { derivedStateOf { appliedJump == jumpId } }

    LaunchedEffect(state.jump?.id, layouts) {
        val jump = state.jump

        if (jump != null) {
            val target = place.resume(jump = jump, chapters = chapters)
            val index = itemIndexOf(chapters = chapters, path = target.chapterPath, hasHeaders = hasHeaders)

            if (index != null) listState.scrollToJump(index = index, jump = target, layouts = layouts)

            appliedJump = jump.id
        }
    }

    ReportShownPosition(listState = listState, layouts = layouts, isPositioned = { isPositioned }) { shown ->
        place.show(chapterPath = shown.chapterPath, offset = shown.offset)
        currentOnEvent(NovelReaderEvent.OffsetShown(shown.offset, shown.chapterPath))
    }

    NovelScrollMotion(
        listState = listState,
        state = state,
        isPositioned = { isPositioned },
        onEvent = { currentOnEvent(it) },
    )
    ReportWindowEdges(listState = listState, isPositioned = { isPositioned }, onEvent = { currentOnEvent(it) })
    ReportSingleChapterFit(
        listState = listState,
        text = state.chapters.singleOrNull()?.text,
        isPositioned = { isPositioned },
        onEvent = { currentOnEvent(it) },
    )

    LazyColumn(
        state = listState,
        modifier =
            modifier
                .testTag(NOVEL_READER_LIST_TAG)
                .pointerInput(Unit) { detectTapGestures { currentOnEvent(NovelReaderEvent.MenuToggled) } },
        contentPadding = insets.plusVertical(state.settings.verticalMargin.dp),
    ) {
        chapterItems(
            state = state,
            style = style,
            hasHeaders = hasHeaders,
            layouts = layouts,
            onEvent = { currentOnEvent(it) },
        )

        if (state.isAppending || state.appendError != null) {
            item(key = FOOTER_KEY, contentType = TYPE_FOOTER) {
                WindowFooter(state = state, onRetry = { currentOnEvent(NovelReaderEvent.AppendRetried) })
            }
        }
    }
}

@Composable
private fun ReportShownPosition(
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
private fun ReportWindowEdges(
    listState: LazyListState,
    isPositioned: () -> Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val currentIsPositioned by rememberUpdatedState(isPositioned)
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(listState) {
        snapshotFlow { currentIsPositioned() && !listState.canScrollForward && listState.canScrollBackward }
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
private fun ReportSingleChapterFit(
    listState: LazyListState,
    text: String?,
    isPositioned: () -> Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val currentIsPositioned by rememberUpdatedState(isPositioned)
    val currentOnEvent by rememberUpdatedState(onEvent)

    // Reported once per text: a chapter that never scrolls cannot reach its end, yet it is not read either.
    LaunchedEffect(listState, text) {
        if (text != null) {
            snapshotFlow { currentIsPositioned() && !listState.canScrollForward && !listState.canScrollBackward }
                .first { fits -> fits }

            currentOnEvent(NovelReaderEvent.ContentFitsViewport)
        }
    }
}

@Composable
private fun ChapterHeader(
    title: String,
    style: TextStyle,
    margin: Int,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = margin.dp, vertical = spacing.large),
        verticalArrangement = Arrangement.spacedBy(spacing.medium),
    ) {
        TachiDivider(color = style.color.copy(alpha = DIVIDER_ALPHA))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.fontFamily, color = style.color),
        )
    }
}

@Composable
private fun WindowFooter(
    state: NovelReaderUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val error = state.appendError

    Box(modifier = modifier.fillMaxWidth().padding(spacing.large), contentAlignment = Alignment.Center) {
        if (error == null) {
            TachiLoadingIndicator()
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                Text(text = readerErrorMessage(error = error), textAlign = TextAlign.Center)
                TachiTextButton(onClick = onRetry) { Text(text = stringResource(R.string.novel_reader_retry)) }
            }
        }
    }
}

private const val DIVIDER_ALPHA = 0.3f

private fun LazyListScope.chapterItems(
    state: NovelReaderUiState,
    style: TextStyle,
    hasHeaders: Boolean,
    layouts: SnapshotStateMap<String, TextLayoutResult>,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    state.chapters.forEachIndexed { index, chapter ->
        if (hasHeaders && index > 0) {
            item(key = HEADER_KEY_PREFIX + chapter.path, contentType = TYPE_HEADER) {
                ChapterHeader(title = chapter.title, style = style, margin = state.settings.horizontalMargin)
            }
        }

        item(key = chapter.path, contentType = TYPE_BODY) {
            NovelChapterBody(chapter = chapter, state = state, style = style, layouts = layouts, onEvent = onEvent)
        }
    }
}

private fun PaddingValues.plusVertical(margin: Dp) =
    PaddingValues(top = calculateTopPadding() + margin, bottom = calculateBottomPadding() + margin)

private suspend fun LazyListState.scrollToJump(
    index: Int,
    jump: NovelJump,
    layouts: SnapshotStateMap<String, TextLayoutResult>,
) {
    scrollToItem(index)

    // The line position is known only once the chapter item has been laid out.
    val layout = snapshotFlow { layouts[jump.chapterPath] }.filterNotNull().first()
    val offset =
        jump.offset.coerceIn(
            minimumValue = 0L,
            maximumValue =
                layout.layoutInput.text.length
                    .toLong(),
        )

    scrollToItem(index = index, scrollOffset = layout.getLineTop(layout.getLineForOffset(offset.toInt())).toInt())
}

private data class ShownPosition(
    val chapterPath: String,
    val offset: Long,
)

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

private fun itemIndexOf(
    chapters: List<NovelChapterText>,
    path: String,
    hasHeaders: Boolean,
): Int? {
    val index = chapters.indexOfFirst { chapter -> chapter.path == path }

    return when {
        index < 0 -> null
        hasHeaders -> index * 2
        else -> index
    }
}
