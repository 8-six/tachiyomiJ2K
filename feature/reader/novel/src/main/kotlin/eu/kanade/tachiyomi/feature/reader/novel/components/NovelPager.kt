package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPage
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPaginator
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.marksOf
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.components.ChapterTransitionPage
import eu.kanade.tachiyomi.feature.reader.shared.components.rememberSwipeThrough
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

const val NOVEL_READER_PAGER_TAG = "novel_reader_pager"

private const val EDGE_ZONE = 1f / 3f
private const val END_KEY = "end"

/** The pages of [paged] in a pager that turns, taps and swipes on to the neighbour chapters. */
@Composable
internal fun NovelPager(
    state: NovelReaderUiState,
    chapter: NovelChapterText,
    paged: PagedLayout,
    appearance: PagedAppearance,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val pages = paged.pages
    val end = state.pagedEnd
    val pagerState = rememberPagerState { pages.size + if (end == null) 0 else 1 }
    val scope = rememberCoroutineScope()
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentState by rememberUpdatedState(state)
    val currentChapter by rememberUpdatedState(chapter)
    val currentLayout by rememberUpdatedState(paged.text)
    val marks = rememberChapterMarks(state = state, chapter = chapter)
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text }

    PagerJumps(state = state, paged = paged, pagerState = pagerState, onEvent = onEvent)

    NovelPagerMotion(pagerState = pagerState, state = state, onEvent = onEvent)

    // J2K's pager never mirrors: a swipe to the left turns forward. The page's words keep the system's direction.
    val textDirection = LocalLayoutDirection.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        HorizontalPager(
            state = pagerState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .nestedScroll(rememberPagerSwipe(state = state, onEvent = onEvent))
                    .testTag(NOVEL_READER_PAGER_TAG)
                    .pointerInput(pages) {
                        detectTapGestures { position ->
                            val offset = currentLayout.offsetOnPage(pages.getOrNull(pagerState.currentPage), position)

                            pagerState.onTap(
                                x = position.x / size.width,
                                event = tapEvent(state = currentState, chapter = currentChapter, offset = offset),
                                state = currentState,
                                scope = scope,
                                onEvent = currentOnEvent,
                            )
                        }
                    },
            key = { index -> pages.getOrNull(index)?.let { page -> "${page.start}:${page.top.toBits()}" } ?: END_KEY },
        ) { index ->
            val page = pages.getOrNull(index)

            CompositionLocalProvider(LocalLayoutDirection provides textDirection) {
                if (page == null) {
                    end?.let { transition -> PagedEnd(transition = transition, onEvent = onEvent) }
                } else {
                    PageText(
                        paged = paged,
                        page = page,
                        marks = remember(marks, page) { marks.onPage(page) },
                        appearance = appearance,
                        modifier =
                            Modifier.selectingOnPage(
                                chapterPath = chapter.path,
                                page = page,
                                layout = { currentLayout },
                                isInTable = { offset -> document.hasTableAt(offset) },
                                onEvent = { currentOnEvent(it) },
                            ),
                    )
                }
            }
        }
    }
}

// Moves the pager to a jump's offset, keeps the shown offset on a new layout, and reports each settled page.
@Composable
private fun PagerJumps(
    state: NovelReaderUiState,
    paged: PagedLayout,
    pagerState: PagerState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val pages = paged.pages
    val currentStateValue by rememberUpdatedState(state)
    val currentOnEventValue by rememberUpdatedState(onEvent)
    var appliedJump by remember { mutableStateOf<Long?>(null) }
    // Outlives a rotation, which must not replay a jump already made.
    var seenJump by rememberSaveable { mutableStateOf<Long?>(null) }

    // A new layout keeps the shown offset; a new jump moves to its own offset.
    LaunchedEffect(state.jump?.id, pages) {
        if (pages.isNotEmpty()) {
            val jump = state.jump
            val offset = if (jump == null || seenJump == jump.id) currentStateValue.offset else jump.offset

            pagerState.scrollToPage(NovelPaginator.pageOf(pages = pages, offset = offset))
            appliedJump = jump?.id ?: -1L
            seenJump = jump?.id
        }
    }

    LaunchedEffect(pagerState, pages) {
        if (pages.isNotEmpty()) {
            snapshotFlow { appliedJump?.let { pagerState.settledPage } }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { index -> onPageShown(pages = pages, index = index, onEvent = currentOnEventValue) }
        }
    }
}

@Composable
private fun rememberChapterMarks(
    state: NovelReaderUiState,
    chapter: NovelChapterText,
): NovelMarks {
    val tools = state.tools
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text }
    val accent = MaterialTheme.colorScheme.primary

    return remember(tools, chapter.path, document, chapter.text, accent) {
        NovelMarks(
            marks = tools.marksOf(chapterPath = chapter.path, document = document, length = chapter.text.length),
            colors = NovelMarkColors(accent = accent),
        )
    }
}

private fun onPageShown(
    pages: List<NovelPage>,
    index: Int,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    onEvent(NovelReaderEvent.PageShown(index = index, count = pages.size))

    val page = pages.getOrNull(index) ?: return

    onEvent(NovelReaderEvent.OffsetShown(page.start.toLong()))

    when {
        pages.size == 1 -> onEvent(NovelReaderEvent.ContentFitsViewport)
        index == pages.lastIndex -> onEvent(NovelReaderEvent.EndReached)
    }
}

// The text tools take a tap first (a highlight opens, a selection closes), then the side thirds turn pages.
private fun PagerState.onTap(
    x: Float,
    event: NovelReaderEvent,
    state: NovelReaderUiState,
    scope: CoroutineScope,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val step =
        when {
            state.isMenuVisible -> 0
            x < EDGE_ZONE -> -1
            x > 1f - EDGE_ZONE -> 1
            else -> 0
        }

    when {
        event != NovelReaderEvent.MenuToggled -> onEvent(event)
        step == 0 -> onEvent(NovelReaderEvent.MenuToggled)
        else -> scope.launch { turn(step = step, state = state, onEvent = onEvent) }
    }
}

// J2K's transition page after the last one. Its text is the reader's, over the page's own paper.
@Composable
private fun PagedEnd(
    transition: ChapterTransition,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ChapterTransitionPage(transition = transition, onOpenChapter = { onEvent.openNextChapter() })
    }
}

@Composable
private fun rememberPagerSwipe(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
): NestedScrollConnection =
    rememberSwipeThrough(
        sideOf = { drag -> state.sideOf(drag) },
        onOpen = { side ->
            if (side == TransitionSide.NEXT) {
                onEvent.openNextChapter()
            } else {
                onEvent(NovelReaderEvent.PreviousChapterEndRequested)
            }
        },
    )

// The chapter a drag past the first or the last page leads to: the pager runs left to right.
private fun NovelReaderUiState.sideOf(drag: Offset): TransitionSide? =
    when {
        drag.x < 0f && hasNextChapter -> TransitionSide.NEXT
        drag.x > 0f && hasPreviousChapter -> TransitionSide.PREVIOUS
        else -> null
    }

/** Goes on from the end of the chapter, which counts it as read even when it had a single page. */
internal fun ((NovelReaderEvent) -> Unit).openNextChapter() {
    this(NovelReaderEvent.EndReached)
    this(NovelReaderEvent.NextChapterRequested)
}

/** Moves [step] pages, past either end to the chapter there. */
internal suspend fun PagerState.turn(
    step: Int,
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val target = currentPage + step

    when {
        target < 0 -> if (state.hasPreviousChapter) onEvent(NovelReaderEvent.PreviousChapterEndRequested)
        target >= pageCount -> if (state.hasNextChapter) onEvent.openNextChapter()
        state.settings.isPageMotionOn -> animateScrollToPage(target)
        else -> scrollToPage(target)
    }
}
