package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelLayoutCache
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelLayoutKey
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelLine
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPage
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPaginator
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelParagraphBreaks
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.marksOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

const val NOVEL_READER_PAGER_TAG = "novel_reader_pager"

private const val EDGE_ZONE = 1f / 3f

/** The paged mode's measured chapters, kept by the screen so coming back to a chapter does not measure it again. */
internal typealias NovelPagedLayouts = NovelLayoutCache<NovelLayoutKey, TextLayoutResult>

internal fun novelPagedLayouts(): NovelPagedLayouts =
    NovelLayoutCache(
        maxEntries = NovelLayoutKey.MAX_ENTRIES,
        maxWeight = NovelLayoutKey.MAX_CHARACTERS,
        weightOf = { key -> key.textLength.toLong() },
    )

/** One chapter layout and the pages cut from it, kept together so the pager redraws only when both change. */
@Immutable
private data class PagedLayout(
    val text: TextLayoutResult,
    val pages: List<NovelPage>,
    val color: Color,
)

/**
 * The paged mode: the open chapter laid out once at the page width and cut into pages of whole lines, which the
 * pager draws from that one layout. Layouts come from [layouts] when the chapter was measured before with the same
 * width and style. Taps on the side thirds turn pages, past the ends to the next chapters. A long press selects text
 * on the page; highlights, matches and the selection are painted behind the lines of each page.
 */
@Composable
internal fun NovelPagedViewer(
    state: NovelReaderUiState,
    style: TextStyle,
    layouts: NovelPagedLayouts,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chapter = state.currentChapter ?: return
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // The color is drawn, not measured, so a theme change keeps the layout.
    val measured = remember(style) { style.copy(color = Color.Unspecified) }

    BoxWithConstraints(modifier = modifier) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val settings = state.settings
        val layout =
            remember(chapter, measured, width, density, settings.isBionic, settings.paragraphSpacingTenths) {
                val key =
                    NovelLayoutKey(
                        chapterPath = chapter.path,
                        textLength = chapter.text.length,
                        textHash = chapter.text.hashCode(),
                        width = width,
                        style = measured,
                        density = density.density,
                        fontScale = density.fontScale,
                        isBionic = settings.isBionic,
                        paragraphSpacingTenths = settings.paragraphSpacingTenths,
                    )

                layouts.getOrPut(key) {
                    measurer.measure(
                        text = chapter.pagedText(settings),
                        style = measured,
                        constraints = Constraints(maxWidth = width),
                    )
                }
            }

        val paged =
            remember(layout, height, style.color) {
                PagedLayout(
                    text = layout,
                    pages = NovelPaginator.paginate(lines = layout.novelLines(), pageHeight = height.toFloat()),
                    color = style.color,
                )
            }

        NovelPager(state = state, chapter = chapter, paged = paged, onEvent = onEvent)
    }
}

private fun NovelChapterText.pagedText(settings: NovelReaderSettings): AnnotatedString =
    AnnotatedString(text)
        .withBionic(settings.isBionic)
        .withParagraphSpacing(
            breaks = NovelParagraphBreaks.find(text = text, document = document),
            spacingTenths = settings.paragraphSpacingTenths,
            lineHeightTenths = settings.lineHeightTenths,
        )

@Composable
private fun NovelPager(
    state: NovelReaderUiState,
    chapter: NovelChapterText,
    paged: PagedLayout,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val layout = paged.text
    val pages = paged.pages
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentState by rememberUpdatedState(state)
    val currentChapter by rememberUpdatedState(chapter)
    val currentLayout by rememberUpdatedState(layout)
    val marks = rememberChapterMarks(state = state, chapter = chapter)

    PagerJumps(state = state, paged = paged, pagerState = pagerState, onEvent = onEvent)

    NovelPagerMotion(pagerState = pagerState, state = state, onEvent = onEvent)

    HorizontalPager(
        state = pagerState,
        modifier =
            Modifier
                .fillMaxSize()
                .testTag(NOVEL_READER_PAGER_TAG)
                .pointerInput(pages) {
                    detectTapGestures { position ->
                        val offset = currentLayout.offsetOnPage(pages.getOrNull(pagerState.currentPage), position)

                        pagerState.onTap(
                            x = position.x / size.width,
                            toolTap = textToolTap(state = currentState, chapter = currentChapter, offset = offset),
                            state = currentState,
                            scope = scope,
                            onEvent = currentOnEvent,
                        )
                    }
                },
        key = { index -> pages[index].start },
    ) { index ->
        val page = pages[index]
        val pageMarks = remember(marks, page) { marks.onPage(page) }

        PageText(
            layout = layout,
            page = page,
            marks = pageMarks,
            color = paged.color,
            modifier =
                Modifier.selectingOnPage(
                    chapterPath = chapter.path,
                    page = page,
                    layout = { currentLayout },
                    onEvent = { event -> currentOnEvent(event) },
                ),
        )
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

    // A new layout keeps the shown offset; a new jump moves to its own offset.
    LaunchedEffect(state.jump?.id, pages) {
        val jump = state.jump
        val offset = if (jump == null || appliedJump == jump.id) currentStateValue.offset else jump.offset

        pagerState.scrollToPage(NovelPaginator.pageOf(pages = pages, offset = offset))
        appliedJump = jump?.id ?: -1L
    }

    LaunchedEffect(pagerState, pages) {
        snapshotFlow { appliedJump?.let { pagerState.settledPage } }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { index -> onPageShown(pages = pages, index = index, onEvent = currentOnEventValue) }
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

// One page cut from the chapter layout, with the marks of the page painted behind its lines.
@Composable
private fun PageText(
    layout: TextLayoutResult,
    page: NovelPage,
    marks: NovelMarks,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val text =
        remember(layout, page) {
            AnnotatedString(
                layout.layoutInput.text.text
                    .substring(startIndex = page.start, endIndex = page.end),
            )
        }

    Spacer(
        modifier =
            modifier
                .fillMaxSize()
                .semantics { this.text = text }
                .drawWithCache {
                    val painted = PaintedMarks.outline(layout = layout, marks = marks)

                    onDrawBehind {
                        clipRect(bottom = page.bottom - page.top) {
                            translate(top = -page.top) {
                                with(painted) { paint() }
                                drawText(textLayoutResult = layout, color = color)
                            }
                        }
                    }
                },
    )
}

private fun onPageShown(
    pages: List<NovelPage>,
    index: Int,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val page = pages.getOrNull(index) ?: return

    onEvent(NovelReaderEvent.OffsetShown(page.start.toLong()))

    when {
        pages.size == 1 -> onEvent(NovelReaderEvent.ContentFitsViewport)
        index == pages.lastIndex -> onEvent(NovelReaderEvent.EndReached)
    }
}

// The text tools take a tap first ([toolTap]: a highlight opens, a selection closes), then the side thirds turn pages.
private fun PagerState.onTap(
    x: Float,
    toolTap: NovelReaderEvent?,
    state: NovelReaderUiState,
    scope: CoroutineScope,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val step =
        when {
            toolTap != null -> 0
            state.isMenuVisible -> 0
            x < EDGE_ZONE -> -1
            x > 1f - EDGE_ZONE -> 1
            else -> 0
        }

    when {
        toolTap != null -> onEvent(toolTap)
        step == 0 -> onEvent(NovelReaderEvent.MenuToggled)
        else -> scope.launch { turn(step = step, state = state, onEvent = onEvent) }
    }
}

/** Moves [step] pages, past either end to the chapter there. */
internal suspend fun PagerState.turn(
    step: Int,
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val target = currentPage + step

    when {
        target < 0 -> if (state.hasPreviousChapter) onEvent(NovelReaderEvent.PreviousChapterRequested)
        target >= pageCount -> if (state.hasNextChapter) onEvent(NovelReaderEvent.NextChapterRequested)
        state.settings.isPageAnimated -> animateScrollToPage(target)
        else -> scrollToPage(target)
    }
}

private fun TextLayoutResult.novelLines(): List<NovelLine> {
    val text = layoutInput.text.text

    return List(lineCount) { line ->
        val start = getLineStart(line)
        val end = getLineEnd(line)

        NovelLine(
            start = start,
            end = end,
            top = getLineTop(line),
            bottom = getLineBottom(line),
            isBlank = text.subSequence(startIndex = start, endIndex = end).isBlank(),
        )
    }
}
