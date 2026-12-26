package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import eu.kanade.tachiyomi.core.ui.components.LocalFoldSides
import eu.kanade.tachiyomi.core.ui.components.rememberFold
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.LongPressedPages
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.PageZoomState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderMove
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ViewerPage
import eu.kanade.tachiyomi.feature.reader.manga.state.itemShownEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.landscapeZoom
import eu.kanade.tachiyomi.feature.reader.manga.state.smartFitZoom
import eu.kanade.tachiyomi.feature.reader.shared.ReaderErrorContent
import eu.kanade.tachiyomi.feature.reader.shared.components.ChapterTransitionPage
import kotlinx.coroutines.flow.distinctUntilChanged

const val MANGA_READER_PAGER_TAG = "manga_reader_pager"

/** J2K's pager viewers: left to right, right to left (a reversed pager) and vertical, one page per screen. */
@Composable
internal fun MangaPagedViewer(
    state: MangaReaderUiState,
    pageColorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = state.currentItem) { state.lastItem + 1 }
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    // A move made before this pager existed is already reflected in its initial page.
    val initialMoveId = remember { state.move?.id }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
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
    // Measured on the pager, which stays put while its pages slide.
    val fold = rememberFold(direction = LayoutDirection.Ltr)
    val pageModifier =
        Modifier
            .fillMaxSize()
            .then(fold.modifier)
            .nestedScroll(swipeThrough)
            .testTag(MANGA_READER_PAGER_TAG)

    CompositionLocalProvider(LocalFoldSides provides fold.sides) {
        PagerPages(
            state = state,
            pagerState = pagerState,
            pageColorFilter = pageColorFilter,
            onEvent = onEvent,
            modifier = modifier.then(pageModifier),
        )
    }
}

// J2K's ViewPager never mirrors: the reading mode alone decides which way the pages turn. Only the words of a
// transition follow the system's direction.
@Composable
private fun PagerPages(
    state: MangaReaderUiState,
    pagerState: PagerState,
    pageColorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val systemDirection = LocalLayoutDirection.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (state.readingMode == ReadingMode.VERTICAL) {
            VerticalPager(state = pagerState, modifier = modifier) { item ->
                PagerItem(
                    state = state,
                    item = item,
                    pageColorFilter = pageColorFilter,
                    onEvent = onEvent,
                    textDirection = systemDirection,
                )
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = modifier,
                reverseLayout = state.readingMode == ReadingMode.RIGHT_TO_LEFT,
            ) { item ->
                PagerItem(
                    state = state,
                    item = item,
                    pageColorFilter = pageColorFilter,
                    onEvent = onEvent,
                    textDirection = systemDirection,
                )
            }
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
    pageColorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
    textDirection: LayoutDirection,
) {
    val backdrop = rememberPageBackdrop(state = state, item = item)

    CompositionLocalProvider(LocalContentColor provides backdrop.content) {
        Box(
            // A plain background is the root's alone, outside the pages' filters.
            modifier = Modifier.fillMaxSize().background(if (backdrop.isSmart) backdrop.color else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            when (item) {
                0 -> {
                    state.previousTransition?.let { transition ->
                        CompositionLocalProvider(LocalLayoutDirection provides textDirection) {
                            ChapterTransitionPage(
                                transition = transition,
                                onOpenChapter = { onEvent(MangaReaderEvent.PreviousChapterEndRequested) },
                            )
                        }
                    }
                }

                state.lastItem -> {
                    state.nextTransition?.let { transition ->
                        CompositionLocalProvider(LocalLayoutDirection provides textDirection) {
                            ChapterTransitionPage(
                                transition = transition,
                                onOpenChapter = { onEvent(MangaReaderEvent.NextChapterRequested) },
                            )
                        }
                    }
                }

                else -> {
                    state.viewerPages.getOrNull(item - 1)?.let { page ->
                        ViewerPageContent(state = state, page = page, colorFilter = pageColorFilter, onEvent = onEvent)
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerPageContent(
    state: MangaReaderUiState,
    page: ViewerPage,
    colorFilter: ColorFilter?,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zoom = remember { PageZoomState() }
    var viewerSize by remember { mutableStateOf(IntSize.Zero) }
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentItem by rememberUpdatedState(page)
    val zoomModifier =
        Modifier
            .fillMaxSize()
            .onSizeChanged { size -> viewerSize = size }
            .pageZoom(
                zoom = zoom,
                doubleTapMillis = state.settings.doubleTapMillis,
                isPanNavigated = state.settings.isPanNavigated,
                onTap = { x, y -> currentOnEvent(MangaReaderEvent.Tapped(x = x, y = y)) },
                onLongPress = { currentOnEvent(MangaReaderEvent.PageLongPressed(LongPressedPages.from(currentItem))) },
            )

    val drawing =
        PageDrawing(
            contentScale = state.settings.pageScale.contentScale(),
            alignment = state.startAlignment(),
            isBorderCropped = state.settings.isBorderCropped,
            colorFilter = colorFilter,
        )

    ApplyLandscapeZoom(
        state = state,
        page = page,
        image = (page as? ViewerPage.Single)?.let { single -> state.pageImages[single.page] },
        viewerSize = viewerSize,
        zoom = zoom,
    )

    Box(
        modifier =
            modifier
                .ctrlWheelZoom(zoom) { factor, width, height -> zoom.zoomBy(factor, width, height) }
                .then(zoomModifier),
    ) {
        PageBody(
            state = state,
            page = page,
            drawing = drawing,
            onRetry = { failed -> onEvent(MangaReaderEvent.PageRetryRequested(failed)) },
        )
    }
}

@Composable
private fun ApplyLandscapeZoom(
    state: MangaReaderUiState,
    page: ViewerPage,
    image: ImageBitmap?,
    viewerSize: IntSize,
    zoom: PageZoomState,
) {
    val scale = state.settings.pageScale
    val isSmartFit = scale == PageScale.SMART_FIT
    val isWideZoomed = state.settings.isLandscapeZoomed && scale == PageScale.FIT_SCREEN
    val isEnabled = isSmartFit || isWideZoomed
    val bias = state.settings.zoomStart.bias(isRightToLeft = state.readingMode == ReadingMode.RIGHT_TO_LEFT)
    val target =
        if (isEnabled && image != null && viewerSize != IntSize.Zero) {
            val compute = if (isSmartFit) ::smartFitZoom else ::landscapeZoom

            compute(viewerSize.width.toFloat(), viewerSize.height.toFloat(), image.width, image.height, bias)
        } else {
            null
        }

    // Only a change of page, image, size or setting resets the zoom; the user's own pinch stays otherwise.
    LaunchedEffect(page, image, viewerSize, isEnabled, bias) {
        withFrameNanos { }
        zoom.applyLandscapeZoom(target)
    }
}

@Composable
private fun PageBody(
    state: MangaReaderUiState,
    page: ViewerPage,
    drawing: PageDrawing,
    onRetry: (page: Int) -> Unit,
) {
    when (page) {
        is ViewerPage.Single -> {
            ReaderPage(
                state = state,
                page = page.page,
                drawing = drawing,
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize(),
            )
        }

        is ViewerPage.Half -> {
            ReaderPage(
                state = state,
                page = page.page,
                drawing = drawing.copy(side = page.side),
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize(),
            )
        }

        is ViewerPage.Double -> {
            // The two pages meet at the spine, J2K's look for a spread; a fold there is the spine.
            val fold = LocalFoldSides.current

            Row(modifier = Modifier.fillMaxSize()) {
                ReaderPage(
                    state = state,
                    page = page.left,
                    drawing = drawing.copy(contentScale = ContentScale.Fit, alignment = Alignment.CenterEnd),
                    onRetry = onRetry,
                    modifier = (fold?.let { Modifier.width(it.first) } ?: Modifier.weight(1f)).fillMaxHeight(),
                )
                fold?.let { Spacer(modifier = Modifier.width(it.gap)) }
                ReaderPage(
                    state = state,
                    page = page.right,
                    drawing = drawing.copy(contentScale = ContentScale.Fit, alignment = Alignment.CenterStart),
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun ReaderPage(
    state: MangaReaderUiState,
    page: Int,
    drawing: PageDrawing,
    onRetry: (page: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.pageErrors[page]

    if (error == null) {
        MangaPage(
            image = state.pageImages[page],
            contentDescription = stringResource(R.string.manga_reader_page, page + 1, state.pages.size),
            drawing = drawing,
            modifier = modifier,
        )
    } else {
        ReaderErrorContent(error = error, onRetry = { onRetry(page) }, modifier = modifier)
    }
}

private fun MangaReaderUiState.startAlignment(): Alignment =
    zoomStartAlignment(bias = settings.zoomStart.bias(isRightToLeft = readingMode == ReadingMode.RIGHT_TO_LEFT))

/**
 * Where a page starts across the screen for a zoom start of [bias]. Only a page wider than the screen has a side to
 * start from; one that fits, a tall slice of a long strip included, is centred, as in J2K.
 */
internal fun zoomStartAlignment(bias: Int): Alignment =
    when (bias) {
        -1 -> FromStart
        1 -> FromEnd
        else -> Alignment.Center
    }

private val FromStart = whenWider(Alignment.CenterStart)

private val FromEnd = whenWider(Alignment.CenterEnd)

private fun whenWider(side: Alignment) =
    Alignment { size, space, layoutDirection ->
        val alignment = if (size.width > space.width) side else Alignment.Center

        alignment.align(size = size, space = space, layoutDirection = layoutDirection)
    }
