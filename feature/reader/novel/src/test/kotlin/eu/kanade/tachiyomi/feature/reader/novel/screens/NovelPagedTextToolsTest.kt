package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_PAGER_TAG
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextSelection
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextToolsState
import eu.kanade.tachiyomi.feature.reader.novel.state.reduce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Selection, highlights and the highlight menu in the paged mode. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class NovelPagedTextToolsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<NovelReaderEvent>()
    private val key = WorkKey(sourceId = 1L, path = "/work")

    private val text =
        (1..40).joinToString(separator = "\n\n") { index ->
            "Paragraph $index. The rain kept falling on the old road while the travellers talked about the city."
        }

    // A long yellow highlight with a blue one inside it, and a pink one that runs onto the next page.
    private val highlights =
        listOf(
            highlight(id = 1L, start = 0, end = 160, color = NovelHighlightColor.YELLOW),
            highlight(id = 2L, start = 40, end = 70, color = NovelHighlightColor.BLUE),
            highlight(id = 3L, start = 300, end = 2_000, color = NovelHighlightColor.PINK),
        )

    private val paged =
        NovelReaderUiState(
            isLoading = false,
            title = "Book",
            chapters = listOf(NovelChapterText(path = "/c1", title = "Chapter 1", text = text)),
            currentChapterPath = "/c1",
            hasNextChapter = true,
        ).let { state -> state.copy(settings = state.settings.copy(seriesReadingMode = NovelReadingMode.PAGED)) }

    private val highlighted =
        paged.copy(
            tools =
                NovelTextToolsState(
                    highlights = highlights,
                    selection = NovelTextSelection(chapterPath = "/c1", start = 220, end = 260),
                ),
        )

    @Test
    fun aLongPressOnAPageSelectsAWordAndDraggingExtendsIt() {
        show(paged)
        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput {
            down(Offset(x = 20f, y = 10f))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100L)
            moveBy(Offset(x = 0f, y = 60f))
            moveBy(Offset(x = 0f, y = 60f))
            up()
        }

        composeRule.waitForIdle()

        val started = events.filterIsInstance<NovelReaderToolEvent.SelectionStarted>().single()
        val extended = events.filterIsInstance<NovelReaderToolEvent.SelectionExtended>()

        assertEquals("/c1", started.chapterPath)
        assertTrue(started.offset in 0 until 20)
        assertTrue(extended.isNotEmpty() && extended.last().offset > started.offset)
        assertTrue(NovelReaderEvent.MenuToggled !in events)
    }

    @Test
    fun aLongPressOpensTheHighlightMenuWhichSavesTheSelection() {
        var state by mutableStateOf(paged)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                NovelReaderContent(
                    state = state,
                    onEvent = { event ->
                        events += event
                        state = state.reduce(event)
                    },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput {
            down(Offset(x = 20f, y = 10f))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100L)
            up()
        }

        composeRule.onNodeWithContentDescription("Green highlight").performClick()

        assertEquals(
            "Paragraph",
            state.tools.selection?.let { selected ->
                text.substring(startIndex = selected.start, endIndex = selected.end)
            },
        )
        assertTrue(NovelReaderToolEvent.HighlightRequested(NovelHighlightColor.GREEN) in events)
    }

    @Test
    fun aTapOnAHighlightEditsItInsteadOfTurningThePage() {
        show(highlighted.copy(tools = highlighted.tools.copy(selection = null)))
        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { click(Offset(x = 5f, y = 5f)) }
        composeRule.waitForIdle()

        assertTrue(NovelReaderToolEvent.HighlightTapped(1L) in events)
        assertTrue(NovelReaderEvent.MenuToggled !in events)
        assertTrue(NovelReaderEvent.PreviousChapterEndRequested !in events)
    }

    @Test
    fun aTapWithASelectionClosesItInsteadOfTurningThePage() {
        show(paged.copy(tools = NovelTextToolsState(selection = highlighted.tools.selection)))
        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { click(centerRight) }
        composeRule.waitForIdle()

        assertTrue(NovelReaderToolEvent.SelectionCleared in events)
        val shown = events.filterIsInstance<NovelReaderEvent.OffsetShown>()

        assertTrue(shown.isNotEmpty() && shown.all { event -> event.offset == 0L })
    }

    // J2K's pager never mirrors: a swipe to the left turns forward whatever the system's direction.
    @Test
    fun aSwipeToTheLeftTurnsForwardUnderARightToLeftLayout() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NovelReaderContent(state = paged, onEvent = { events += it }, onBack = {})
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertTrue(events.filterIsInstance<NovelReaderEvent.OffsetShown>().last().offset > 0L)
    }

    @Test
    fun novelPagedHighlightsLight() {
        show(highlighted)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelPagedHighlightsDark() {
        show(highlighted.withTheme(NovelReaderTheme.DARK), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun novelPagedHighlightsFontScale() {
        show(highlighted)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun novelPagedHighlightsPortuguese() {
        show(highlighted.withTheme(NovelReaderTheme.SEPIA))
        composeRule.onRoot().captureRoboImage()
    }

    private fun NovelReaderUiState.withTheme(theme: NovelReaderTheme) = copy(settings = settings.copy(theme = theme))

    private fun show(
        state: NovelReaderUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                NovelReaderContent(state = state, onEvent = { events += it }, onBack = {})
            }
        }
    }

    private fun highlight(
        id: Long,
        start: Int,
        end: Int,
        color: NovelHighlightColor,
    ) = HighlightRecord(
        id = id,
        workKey = key,
        chapterPath = "/c1",
        start = start,
        end = end,
        text = text.substring(startIndex = start, endIndex = end),
        color = color.ordinal,
        dateCreated = id,
    )
}
