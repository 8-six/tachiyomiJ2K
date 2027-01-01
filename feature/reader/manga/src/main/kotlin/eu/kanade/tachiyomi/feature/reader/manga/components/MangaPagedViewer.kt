package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.ui.components.LocalFoldSides
import eu.kanade.tachiyomi.core.ui.components.rememberFold
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.LongPressedPages
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageFit
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.PageZoomState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderMove
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ViewerPage
import eu.kanade.tachiyomi.feature.reader.manga.state.itemKey
import eu.kanade.tachiyomi.feature.reader.manga.state.itemShownEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.pageFit
import eu.kanade.tachiyomi.feature.reader.manga.state.tapAction
import eu.kanade.tachiyomi.feature.reader.shared.ReaderErrorContent
import eu.kanade.tachiyomi.feature.reader.shared.components.ChapterTransitionPage
import eu.kanade.tachiyomi.feature.reader.shared.components.tapsDuringScroll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

const val MANGA_READER_PAGER_TAG = "manga_reader_pager"

/** J2K's pager viewers: left to right, right to left (a reversed pager) and vertical, one page per screen. */
@Composable
internal fun MangaPagedViewer(
    state: MangaReaderUiState,
    zoomedPage: ZoomedPage,
    pageColorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = state.currentItem) { state.lastItem + 1 }
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    // A move made before this pager existed is already reflected in its initial page.
    val initialMoveId = remember { state.move?.id }

    // Each stop counts, one back on the same page too: it ends a turn that a finger caught halfway.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage.takeUnless { pagerState.isScrollInProgress } }
            .distinctUntilChanged()
            .filterNotNull()
            .collect { item -> currentOnEvent(currentState.itemShownEvent(item)) }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.targetPage }
            .distinctUntilChanged()
            .collect { item ->
                currentState.viewerPages.getOrNull(item - 1)?.let { page ->
                    currentOnEvent(MangaReaderEvent.PagePrefetchRequested(page.page))
                }
            }
    }

    // Pages found wide after decoding, or a changed layout, move the current page to another item.
    LaunchedEffect(state.currentItem) {
        if (!pagerState.isScrollInProgress && pagerState.currentPage != state.currentItem) {
            pagerState.scrollToPage(state.currentItem)
        }
    }

    LaunchedEffect(state.move) {
        val move = state.move

        if (move is ReaderMove.ToItem && move.id != initialMoveId) pagerState.moveTo(move)
    }

    ReaderAutomationEffect(state = state, onEvent = onEvent)

    val swipeThrough = rememberTransitionSwipe(shownTransition = state.shownTransition, onEvent = onEvent)
    // Measured where a page stands at rest, as the pages themselves slide.
    val fold = rememberFold(direction = LayoutDirection.Ltr)
    val pageModifier =
        Modifier
            .fillMaxSize()
            .tapsDuringScroll(pagerState) { x, y -> currentOnEvent(MangaReaderEvent.Tapped(x = x, y = y)) }
            .nestedScroll(swipeThrough)
            .testTag(MANGA_READER_PAGER_TAG)

    CompositionLocalProvider(LocalFoldSides provides fold.sides) {
        Box(modifier = modifier.then(pageModifier)) {
            Spacer(modifier = Modifier.fillMaxSize().windowInsetsPadding(pagesInsets(state)).then(fold.modifier))
            PagerPages(
                state = state,
                pagerState = pagerState,
                zoomedPage = zoomedPage,
                pageColorFilter = pageColorFilter,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
private fun PagerPages(
    state: MangaReaderUiState,
    pagerState: PagerState,
    zoomedPage: ZoomedPage,
    pageColorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    if (state.readingMode == ReadingMode.VERTICAL) {
        VerticalPager(state = pagerState, key = state.viewerPages::itemKey) { item ->
            PagerItem(
                state = state,
                item = item,
                zoomedPage = zoomedPage,
                pageColorFilter = pageColorFilter,
                onEvent = onEvent,
            )
        }
    } else {
        // J2K's ViewPager never mirrors: the reading mode alone decides which way the pages turn.
        val isMirrored = LocalLayoutDirection.current == LayoutDirection.Rtl

        HorizontalPager(
            state = pagerState,
            reverseLayout = state.readingMode == ReadingMode.RIGHT_TO_LEFT != isMirrored,
            key = state.viewerPages::itemKey,
        ) { item ->
            PagerItem(
                state = state,
                item = item,
                zoomedPage = zoomedPage,
                pageColorFilter = pageColorFilter,
                onEvent = onEvent,
            )
        }
    }
}

private suspend fun PagerState.moveTo(move: ReaderMove.ToItem) {
    if (move.isAnimated) animateScrollToPage(move.item) else scrollToPage(move.item)
}

@Composable
private fun PagerItem(
    state: MangaReaderUiState,
    item: Int,
    zoomedPage: ZoomedPage,
    pageColorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val backdrop = rememberPageBackdrop(state = state, item = item)

    CompositionLocalProvider(LocalContentColor provides backdrop.content) {
        Box(
            // A plain background is the root's alone, outside the pages' filters.
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(if (backdrop.isSmart) backdrop.color else Color.Transparent)
                    .windowInsetsPadding(pagesInsets(state)),
            contentAlignment = Alignment.Center,
        ) {
            when (item) {
                0 -> {
                    state.previousTransition?.let { transition ->
                        ChapterTransitionPage(
                            transition = transition,
                            onOpenChapter = { onEvent(MangaReaderEvent.PreviousChapterEndRequested) },
                        )
                    }
                }

                state.lastItem -> {
                    state.nextTransition?.let { transition ->
                        ChapterTransitionPage(
                            transition = transition,
                            onOpenChapter = { onEvent(MangaReaderEvent.NextChapterRequested) },
                        )
                    }
                }

                else -> {
                    // The sides of a page are the comic's own, whatever the system's direction.
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ViewerPageContent(
                            state = state,
                            item = item,
                            zoomedPage = zoomedPage,
                            colorFilter = pageColorFilter,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerPageContent(
    state: MangaReaderUiState,
    item: Int,
    zoomedPage: ZoomedPage,
    colorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val page = state.viewerPages.getOrNull(item - 1) ?: return
    val art =
        rememberPageArt(image = state.pageImages[page.page], isBorderCropped = state.settings.isBorderCropped)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewer = Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat())
        val fit = state.pageFit(page = page, art = art, viewer = viewer)
        // Only a change of page, image, size or setting resets the zoom; the reader's own pinch stays otherwise.
        val zoom = remember(page, fit) { PageZoomState(fit) }
        val currentState by rememberUpdatedState(state)
        val currentOnEvent by rememberUpdatedState(onEvent)

        ShownPageEffect(zoomedPage = zoomedPage, zoom = zoom, item = item, shownItem = state.currentItem)

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .ctrlWheelZoom(zoom) { factor, _, _ -> zoom.zoomBy(factor) }
                    .pageZoom(
                        zoom = zoom,
                        doubleTapMillis = state.settings.doubleTapMillis,
                        onTap = { x, y ->
                            val isPanned =
                                zoomedPage.panFor(state = currentState, action = currentState.tapAction(x, y))

                            if (!isPanned) currentOnEvent(MangaReaderEvent.Tapped(x = x, y = y))
                        },
                        onLongPress = { currentOnEvent(MangaReaderEvent.PageLongPressed(LongPressedPages.from(page))) },
                        onPinch = {
                            if (currentState.isMenuVisible) {
                                currentOnEvent(MangaReaderEvent.MenuVisibilityChanged(isVisible = false))
                            }
                        },
                    ),
        ) {
            PageBody(
                state = state,
                page = page,
                art = art,
                drawing = PageDrawing(contentScale = state.settings.pageScale.contentScale, colorFilter = colorFilter),
                onRetry = { failed -> onEvent(MangaReaderEvent.PageRetryRequested(failed)) },
            )
        }
    }
}

// Every scale but the stretched one is a zoom over the page fitted to the screen.
private val PageScale.contentScale: ContentScale
    get() = if (this == PageScale.STRETCH) ContentScale.FillBounds else ContentScale.Fit

@Composable
private fun ShownPageEffect(
    zoomedPage: ZoomedPage,
    zoom: PageZoomState,
    item: Int,
    shownItem: Int,
) {
    // A page before the shown one comes into view when the reader turns back.
    val isFromEnd = remember { item < shownItem }

    if (item == shownItem) {
        LandscapeZoomEffect(zoom = zoom, isFromEnd = isFromEnd)
        DisposableEffect(zoomedPage, zoom) {
            zoomedPage.zoom = zoom
            onDispose { if (zoomedPage.zoom == zoom) zoomedPage.zoom = null }
        }
    }
}

// J2K waits this long on a wide page before it zooms in, and then takes as long to do it.
private const val LANDSCAPE_ZOOM_MILLIS = 500

@Composable
private fun LandscapeZoomEffect(
    zoom: PageZoomState,
    isFromEnd: Boolean,
) {
    val isReduced = LocalReduceMotion.current

    LaunchedEffect(zoom) {
        if (!isReduced) delay(LANDSCAPE_ZOOM_MILLIS.toLong())

        zoom.animateLandscapeZoom(
            isFromEnd = isFromEnd,
            spec = zoomSpec(millis = LANDSCAPE_ZOOM_MILLIS, isReduced = isReduced),
        )
    }
}

private fun MangaReaderUiState.pageFit(
    page: ViewerPage,
    art: PageArt?,
    viewer: Size,
): PageFit {
    val image = art?.region(page.side)

    // A spread is two fitted halves of the screen, whatever the scale chosen for a single page.
    return if (image == null || page is ViewerPage.Double) {
        PageFit(viewer = viewer, content = viewer)
    } else {
        pageFit(
            viewer = viewer,
            image = Size(width = image.width.toFloat(), height = image.height.toFloat()),
            scale = settings.pageScale,
            bias = settings.zoomStart.bias(isRightToLeft = readingMode == ReadingMode.RIGHT_TO_LEFT),
            isLandscapeZoomed = settings.isLandscapeZoomed,
        )
    }
}

@Composable
private fun PageBody(
    state: MangaReaderUiState,
    page: ViewerPage,
    art: PageArt?,
    drawing: PageDrawing,
    onRetry: (page: Int) -> Unit,
) {
    if (page is ViewerPage.Double) {
        // The two pages meet at the spine, J2K's look for a spread; a fold there is the spine.
        val fold = LocalFoldSides.current
        val other =
            rememberPageArt(image = state.pageImages[page.second], isBorderCropped = state.settings.isBorderCropped)

        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = (fold?.let { Modifier.width(it.first) } ?: Modifier.weight(1f)).fillMaxHeight()) {
                ReaderPage(
                    state = state,
                    page = page.left,
                    art = if (page.left == page.page) art else other,
                    drawing = drawing.copy(contentScale = ContentScale.Fit, alignment = Alignment.CenterEnd),
                    onRetry = onRetry,
                )
            }

            fold?.let { Spacer(modifier = Modifier.width(it.gap)) }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                ReaderPage(
                    state = state,
                    page = page.right,
                    art = if (page.right == page.page) art else other,
                    drawing = drawing.copy(contentScale = ContentScale.Fit, alignment = Alignment.CenterStart),
                    onRetry = onRetry,
                )
            }
        }
    } else {
        ReaderPage(
            state = state,
            page = page.page,
            art = art,
            drawing = drawing.copy(side = page.side),
            onRetry = onRetry,
        )
    }
}

@Composable
private fun ReaderPage(
    state: MangaReaderUiState,
    page: Int,
    art: PageArt?,
    drawing: PageDrawing,
    onRetry: (page: Int) -> Unit,
) {
    val error = state.pageErrors[page]

    if (error == null) {
        MangaPage(
            art = art,
            contentDescription = stringResource(R.string.manga_reader_page, page + 1, state.pages.size),
            drawing = drawing,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        ReaderErrorContent(error = error, onRetry = { onRetry(page) }, modifier = Modifier.fillMaxSize())
    }
}
