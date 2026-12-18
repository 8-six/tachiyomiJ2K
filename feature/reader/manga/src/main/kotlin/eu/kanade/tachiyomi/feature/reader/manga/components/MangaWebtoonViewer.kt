package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderMove
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.itemShownEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.visiblePagesEvent
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

const val MANGA_READER_STRIP_TAG = "manga_reader_strip"

private const val TAP_SCROLL_SCREEN_FRACTION = 0.75f
private const val PERCENT = 100

private val LongStripWithGapsPageMargin = 15.dp

@Immutable
private data class StripPosition(
    val currentItem: Int,
    val firstItem: Int,
    val lastItem: Int,
)

/** J2K's long strip: pages stacked edge to edge, or with gaps, with the configured side padding. */
@Composable
internal fun MangaWebtoonViewer(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.currentItem)
    // Page heights stay known after their images are released, so pages above the screen keep their size.
    val ratios = remember { mutableStateMapOf<Int, Float>() }
    val hideOnScroll = rememberMenuHidingScroll(state = state, onEvent = onEvent)
    val colorFilter = state.settings.pageColorFilter()
    val drawing =
        remember(colorFilter) { PageDrawing(contentScale = ContentScale.FillWidth, colorFilter = colorFilter) }

    StripPositionEffect(listState = listState, state = state, onEvent = onEvent)
    ReaderAutomationEffect(state = state, onEvent = onEvent, strip = listState)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val sidePadding = maxWidth * state.settings.webtoonSidePadding / PERCENT
        val gap =
            state.settings.webtoonPageGap.dp +
                if (state.readingMode == ReadingMode.CONTINUOUS_VERTICAL) LongStripWithGapsPageMargin else 0.dp
        val stepPixels = constraints.maxHeight * TAP_SCROLL_SCREEN_FRACTION
        val initialMoveId = remember { state.move?.id }

        LaunchedEffect(state.move) {
            val move = state.move

            if (move != null && move.id != initialMoveId) listState.moveTo(move = move, stepPixels = stepPixels)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().nestedScroll(hideOnScroll).testTag(MANGA_READER_STRIP_TAG),
            contentPadding = PaddingValues(horizontal = sidePadding),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            items(count = state.lastItem + 1) { item ->
                when (item) {
                    0 -> {
                        StripTransition(
                            transition = state.previousTransition,
                            minHeight = maxHeight / 2,
                            onOpenChapter = { onEvent(MangaReaderEvent.PreviousChapterRequested) },
                        )
                    }

                    state.lastItem -> {
                        StripTransition(
                            transition = state.nextTransition,
                            minHeight = maxHeight / 2,
                            onOpenChapter = { onEvent(MangaReaderEvent.NextChapterRequested) },
                        )
                    }

                    else -> {
                        StripPage(
                            image = state.pageImages[item - 1],
                            knownRatio = ratios[item - 1],
                            contentDescription = stringResource(R.string.manga_reader_page, item, state.pages.size),
                            drawing = drawing,
                            onRatioChange = { ratio -> ratios[item - 1] = ratio },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StripPositionEffect(
    listState: LazyListState,
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.stripPosition() }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { position ->
                currentOnEvent(currentState.itemShownEvent(position.currentItem))
                currentState
                    .visiblePagesEvent(firstItem = position.firstItem, lastItem = position.lastItem)
                    ?.let(currentOnEvent)
            }
    }
}

// J2K hides the menu once the strip scrolls past a small threshold.
@Composable
private fun rememberMenuHidingScroll(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
): NestedScrollConnection {
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)

    return remember {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (currentState.isMenuVisible) currentOnEvent(MangaReaderEvent.Scrolled(available.y))

                return Offset.Zero
            }
        }
    }
}

private suspend fun LazyListState.moveTo(
    move: ReaderMove,
    stepPixels: Float,
) {
    when (move) {
        is ReaderMove.ToItem -> {
            scrollToItem(move.item)
        }

        is ReaderMove.Scroll -> {
            val delta = stepPixels * move.direction

            if (move.isAnimated) animateScrollBy(delta) else scrollBy(delta)
        }
    }
}

private fun LazyListLayoutInfo.stripPosition(): StripPosition? {
    // J2K's current page in a long strip is the last one whose bottom edge is on screen.
    val visible = visibleItemsInfo
    val first = visible.firstOrNull() ?: return null
    val ended = visible.lastOrNull { item -> item.offset + item.size <= viewportEndOffset }

    return StripPosition(currentItem = (ended ?: first).index, firstItem = first.index, lastItem = visible.last().index)
}

@Composable
private fun StripTransition(
    transition: ChapterTransition?,
    minHeight: Dp,
    onOpenChapter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().heightIn(min = minHeight), contentAlignment = Alignment.Center) {
        transition?.let { shown -> ChapterTransitionPage(transition = shown, onOpenChapter = onOpenChapter) }
    }
}

@Composable
private fun LazyItemScope.StripPage(
    image: ImageBitmap?,
    knownRatio: Float?,
    contentDescription: String,
    drawing: PageDrawing,
    onRatioChange: (Float) -> Unit,
) {
    val ratio = image?.let { decoded -> decoded.width.toFloat() / decoded.height } ?: knownRatio

    if (image != null && ratio != null) SideEffect { onRatioChange(ratio) }

    MangaPage(
        image = image,
        contentDescription = contentDescription,
        drawing = drawing,
        modifier =
            if (ratio == null) {
                Modifier.fillParentMaxWidth().fillParentMaxHeight()
            } else {
                Modifier.fillMaxWidth().aspectRatio(ratio)
            },
    )
}
