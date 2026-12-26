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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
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
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderMove
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.StripZoomState
import eu.kanade.tachiyomi.feature.reader.manga.state.ViewerPage
import eu.kanade.tachiyomi.feature.reader.manga.state.itemShownEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.pageRegion
import eu.kanade.tachiyomi.feature.reader.manga.state.visiblePagesEvent
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.ReaderErrorContent
import eu.kanade.tachiyomi.feature.reader.shared.components.ChapterTransitionPage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

const val MANGA_READER_STRIP_TAG = "manga_reader_strip"

private const val TAP_SCROLL_SCREEN_FRACTION = 0.75f
private const val PERCENT = 100

private val LongStripWithGapsPageMargin = 15.dp
private const val MIN_STRIP_RATIO = 0.01f

@Immutable
private data class StripPosition(
    val currentItem: Int,
    val firstItem: Int,
    val lastItem: Int,
)

/**
 * J2K's long strip: pages stacked edge to edge, or with gaps, with the configured side padding. [zoom] outlives a
 * chapter change, as J2K's strip keeps its zoom into the next chapter.
 */
@Composable
internal fun MangaWebtoonViewer(
    state: MangaReaderUiState,
    zoom: StripZoomState,
    pageColorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.currentItem)
    // Page heights stay known after their images are released, so pages above the screen keep their size.
    val ratios = remember { mutableStateMapOf<ViewerPage, Float>() }
    val hideOnScroll = rememberMenuHidingScroll(state = state, onEvent = onEvent)
    val zoomScroll = rememberStripZoomScroll(zoom)
    val onLongPress = rememberStripLongPressHandler(state, onEvent)
    val isCropped = state.isStripBorderCropped
    val drawing =
        remember(pageColorFilter, isCropped) {
            PageDrawing(
                contentScale = ContentScale.FillWidth,
                isBorderCropped = isCropped,
                colorFilter = pageColorFilter,
            )
        }

    StripPositionEffect(listState = listState, state = state, onEvent = onEvent)
    ReaderAutomationEffect(state = state, onEvent = onEvent, strip = listState)
    StripZoomOutEffect(zoom = zoom, isEnabled = state.settings.isWebtoonZoomOutEnabled)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val sidePadding = maxWidth * state.settings.webtoonSidePadding / PERCENT
        val gap =
            state.settings.webtoonPageGap.dp +
                if (state.readingMode == ReadingMode.CONTINUOUS_VERTICAL) LongStripWithGapsPageMargin else 0.dp
        val stepPixels = constraints.maxHeight * TAP_SCROLL_SCREEN_FRACTION
        val transitionHeight = maxHeight / 2
        val initialMoveId = remember { state.move?.id }

        LaunchedEffect(state.move) {
            val move = state.move

            if (move != null && move.id != initialMoveId) listState.moveTo(move = move, stepPixels = stepPixels)
        }

        StripZoomBox(
            zoom = zoom,
            settings = state.settings,
            onEvent = onEvent,
        ) {
            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .stripZoomLayer(zoom)
                        .stripLongPress(listState = listState, onLongPress = onLongPress)
                        .nestedScroll(rememberTransitionSwipe(state.shownTransition, onEvent))
                        .nestedScroll(zoomScroll)
                        .nestedScroll(hideOnScroll)
                        .testTag(MANGA_READER_STRIP_TAG),
                contentPadding = PaddingValues(horizontal = sidePadding),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                stripItems(
                    state = state,
                    transitionHeight = transitionHeight,
                    drawing = drawing,
                    ratios = ratios,
                    onEvent = onEvent,
                )
            }
        }
    }
}

private fun LazyListScope.stripItems(
    state: MangaReaderUiState,
    transitionHeight: Dp,
    drawing: PageDrawing,
    ratios: SnapshotStateMap<ViewerPage, Float>,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val viewerPages = state.viewerPages

    // Keys keep the strip on the same page when a page decoded wide is split into two items above it.
    items(count = state.lastItem + 1, key = { item -> stripKey(item = item, viewerPages = viewerPages) }) { item ->
        when (item) {
            0 -> {
                StripTransition(
                    transition = state.previousTransition,
                    minHeight = transitionHeight,
                    onOpenChapter = { onEvent(MangaReaderEvent.PreviousChapterEndRequested) },
                )
            }

            state.lastItem -> {
                StripTransition(
                    transition = state.nextTransition,
                    minHeight = transitionHeight,
                    onOpenChapter = { onEvent(MangaReaderEvent.NextChapterRequested) },
                )
            }

            else -> {
                StripPage(
                    page = viewerPages[item - 1],
                    state = state,
                    drawing = drawing,
                    ratios = ratios,
                    onRetry = { page -> onEvent(MangaReaderEvent.PageRetryRequested(page)) },
                )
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

    var hasMoved by remember(listState) { mutableStateOf(false) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.first { isScrolling -> isScrolling }
        hasMoved = true
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.stripPosition(isEndCounted = hasMoved) }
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

private fun stripKey(
    item: Int,
    viewerPages: List<ViewerPage>,
): String =
    when (val page = viewerPages.getOrNull(item - 1)) {
        null -> if (item == 0) "previous" else "next"
        is ViewerPage.Half -> "${page.page}-${page.side}"
        is ViewerPage.Single, is ViewerPage.Double -> page.page.toString()
    }

// A chapter shorter than the screen opens with its end in view, which is not the reader reaching it: the end counts
// only once the strip has moved.
private fun LazyListLayoutInfo.stripPosition(isEndCounted: Boolean): StripPosition? {
    // J2K's current page in a long strip is the last one whose bottom edge is on screen.
    val visible = visibleItemsInfo
    val first = visible.firstOrNull() ?: return null
    val ended =
        visible.lastOrNull { item ->
            item.offset + item.size <= viewportEndOffset && (isEndCounted || item.index < totalItemsCount - 1)
        }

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
    page: ViewerPage,
    state: MangaReaderUiState,
    drawing: PageDrawing,
    ratios: SnapshotStateMap<ViewerPage, Float>,
    onRetry: (page: Int) -> Unit,
) {
    val error = state.pageErrors[page.page]

    if (error == null) {
        StripPageImage(
            image = state.pageImages[page.page],
            knownRatio = ratios[page],
            contentDescription = stringResource(R.string.manga_reader_page, page.page + 1, state.pages.size),
            drawing = drawing.copy(side = (page as? ViewerPage.Half)?.side),
            onRatioChange = { ratio -> ratios[page] = ratio },
        )
    } else {
        ReaderErrorContent(
            error = error,
            onRetry = { onRetry(page.page) },
            modifier = Modifier.fillParentMaxWidth().fillParentMaxHeight(),
        )
    }
}

@Composable
private fun LazyItemScope.StripPageImage(
    image: ImageBitmap?,
    knownRatio: Float?,
    contentDescription: String,
    drawing: PageDrawing,
    onRatioChange: (Float) -> Unit,
) {
    if (image == null) {
        MangaPage(
            image = null,
            contentDescription = contentDescription,
            drawing = drawing,
            modifier =
                if (knownRatio == null) {
                    Modifier.fillParentMaxWidth().fillParentMaxHeight()
                } else {
                    Modifier.fillMaxWidth().aspectRatio(knownRatio)
                },
        )
    } else {
        // The drawn region, cropped or halved, sets the height, so the strip has no empty bands.
        val bounds by rememberContentBounds(image = image, isEnabled = drawing.isBorderCropped)
        val region =
            remember(image, bounds, drawing.side) {
                pageRegion(width = image.width, height = image.height, bounds = bounds, side = drawing.side)
            }

        // A sliver far taller than wide would pass the tallest height a layout can hold.
        val ratio = (region.width.toFloat() / region.height.coerceAtLeast(1)).coerceAtLeast(MIN_STRIP_RATIO)

        SideEffect { onRatioChange(ratio) }

        PageImage(
            image = image,
            bounds = bounds,
            contentDescription = contentDescription,
            drawing = drawing,
            modifier = Modifier.fillMaxWidth().aspectRatio(ratio),
        )
    }
}
