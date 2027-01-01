package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso.pressBack
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.LOADING_DELAY_MILLIS
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_LIST_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_PAGER_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_POSITION_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_SLIDER_TAG
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelJump
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelSearchState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextToolsState
import eu.kanade.tachiyomi.feature.reader.novel.state.reduce
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.READER_ERROR_RETRY_TAG
import eu.kanade.tachiyomi.feature.reader.shared.READER_ERROR_WEBVIEW_TAG
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class NovelReaderContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val text = "The first paragraph.\n\nThe second paragraph."

    private val longText =
        (1..60).joinToString(separator = "\n\n") { index ->
            "Paragraph $index. The rain kept falling on the old road while the travellers talked about the city."
        }

    private val loaded =
        NovelReaderUiState(
            isLoading = false,
            title = "Book",
            chapters = listOf(NovelChapterText(path = "/c1", title = "Chapter 1", text = text)),
            currentChapterPath = "/c1",
            hasPreviousChapter = false,
            hasNextChapter = true,
        )

    private var live by mutableStateOf(loaded)

    private val oneChapter = NovelReaderSettings(seriesReadingMode = NovelReadingMode.CHAPTER)

    private val continuous = NovelReaderSettings(seriesReadingMode = NovelReadingMode.CONTINUOUS)

    private val transition =
        ChapterTransition(
            side = TransitionSide.NEXT,
            fromTitle = "Chapter 1",
            toTitle = "Chapter 2",
            missingChapters = 0,
        )

    private val reading =
        loaded.copy(
            chapters = listOf(NovelChapterText(path = "/c1", title = "Chapter 1", text = longText)),
            offset = longText.length / 4L,
            jump = NovelJump(chapterPath = "/c1", offset = longText.length / 4L, id = 1L),
            isMenuVisible = true,
        )

    @Test
    fun `back closes the search, not the reader`() {
        val events = mutableListOf<NovelReaderEvent>()

        show(
            loaded.copy(tools = NovelTextToolsState(search = NovelSearchState(isOpen = true, query = "first"))),
            onEvent = { event -> events += event },
        )
        composeRule.waitForIdle()
        pressBack()

        assertEquals(1, events.count { event -> event == NovelReaderToolEvent.SearchVisibilityChanged(isOpen = false) })
    }

    @Test
    fun textShowsWithoutTheChrome() {
        show(loaded)

        composeRule.onNodeWithText(text, substring = true).assertExists()
        composeRule.onNodeWithText("Chapter 1").assertDoesNotExist()
    }

    @Test
    fun tappingTheTextTogglesTheMenu() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_READER_LIST_TAG).performTouchInput { click(center) }

        assertTrue(NovelReaderEvent.MenuToggled in events)
    }

    @Test
    fun chromeShowsTheChapterAndSendsEvents() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded.copy(isMenuVisible = true), onEvent = { events += it })
        composeRule.onNodeWithText("Chapter 1").assertExists()
        composeRule.onNodeWithContentDescription("Next chapter").performClick()
        composeRule.onNodeWithContentDescription("Previous chapter").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Reader settings").performClick()

        assertTrue(NovelReaderEvent.NextChapterRequested in events)
        assertTrue(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = true) in events)
        assertTrue(NovelReaderEvent.PreviousChapterRequested !in events)
    }

    @Test
    fun tappingTheTitleOpensTheDetails() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded.copy(isMenuVisible = true), onEvent = { events += it })
        composeRule.onNodeWithText(loaded.title).performClick()

        assertTrue(NovelReaderEvent.EntryClicked in events)
    }

    @Test
    fun theSliderSelectsAProgress() {
        val events = mutableListOf<NovelReaderEvent>()

        show(reading, onEvent = { events += it })
        composeRule
            .onNodeWithTag(NOVEL_READER_SLIDER_TAG)
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> check(setProgress(0.5f)) }

        assertEquals(
            NovelReaderEvent.ProgressSelected(0.5f),
            events.filterIsInstance<NovelReaderEvent.ProgressSelected>().last(),
        )
    }

    @Test
    fun theReadingModeMenuSelectsAMode() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded.copy(isMenuVisible = true), onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Reading mode").performClick()
        composeRule.onNodeWithText("Paged").performClick()

        assertTrue(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED) in events)
    }

    @Test
    fun thePagedModeTurnsPagesWithTaps() {
        val events = showLive(reading.copy(offset = 0L, jump = null, isMenuVisible = false).paged())

        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { click(centerRight) }
        composeRule.waitForIdle()

        val shown = events.filterIsInstance<NovelReaderEvent.OffsetShown>().map { it.offset }

        assertEquals(0L, shown.first())
        assertTrue(shown.last() > 0L)
        assertTrue(NovelReaderEvent.MenuToggled !in events)
    }

    @Test
    fun tapsFasterThanTheTurnEachTurnAPage() {
        val events = showLive(reading.copy(offset = 0L, jump = null, isMenuVisible = false).paged())

        composeRule.mainClock.autoAdvance = false
        repeat(3) {
            composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { click(centerRight) }
            composeRule.mainClock.advanceTimeBy(60)
        }

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(3, events.filterIsInstance<NovelReaderEvent.PageShown>().last().index)
    }

    @Test
    fun thePagedModeOpensAtItsPlace() {
        val events = mutableListOf<NovelReaderEvent>()

        composeRule.mainClock.autoAdvance = false
        show(reading.copy(isMenuVisible = false).paged(), onEvent = { events += it })
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Paragraph 1.", substring = true).assertDoesNotExist()
    }

    @Test
    fun aKeyPastTheEndOfAChapterThatFitsCountsItAsRead() {
        val events = showLive(loaded.copy(settings = oneChapter))

        composeRule.runOnIdle { live = live.reduce(NovelReaderEvent.PageTurnRequested(isForward = true)) }
        composeRule.waitForIdle()

        assertEquals(
            listOf(NovelReaderEvent.EndReached, NovelReaderEvent.NextChapterRequested),
            events.filter { it == NovelReaderEvent.EndReached || it == NovelReaderEvent.NextChapterRequested },
        )
    }

    @Test
    fun aTapInTheMarginsWorksAsOnThePage() {
        val events = mutableListOf<NovelReaderEvent>()
        val state = reading.copy(offset = 0L, jump = null, isMenuVisible = false).paged()
        val wide = state.settings.copy(horizontalMargin = 40, verticalMargin = 40)

        show(state.copy(settings = wide), onEvent = { events += it })
        composeRule.onRoot().performTouchInput { click(Offset(x = 4f, y = centerY)) }
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.onRoot().performTouchInput { click(Offset(x = centerX, y = 4f)) }
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                NovelReaderEvent.PageTurnRequested(isForward = false),
                NovelReaderEvent.PageTurnRequested(isForward = true),
                NovelReaderEvent.MenuToggled,
            ),
            events.filter { it is NovelReaderEvent.PageTurnRequested || it == NovelReaderEvent.MenuToggled },
        )
    }

    @Test
    fun theSliderSaysThePlaceItStandsAt() {
        show(reading)

        val said =
            composeRule
                .onNodeWithTag(NOVEL_READER_SLIDER_TAG)
                .fetchSemanticsNode()
                .config[SemanticsProperties.StateDescription]

        assertEquals("${reading.progressPercent}% of 100%", said)
    }

    @Test
    fun aSwipePastTheLastPageOpensTheNextChapter() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded.paged(), onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(1, events.count { it == NovelReaderEvent.NextChapterRequested })
        assertTrue(NovelReaderEvent.PreviousChapterEndRequested !in events)
    }

    @Test
    fun aSwipePastTheFirstPageOpensTheEndOfThePreviousChapter() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded.copy(hasPreviousChapter = true).paged(), onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        assertEquals(1, events.count { it == NovelReaderEvent.PreviousChapterEndRequested })
        assertTrue(NovelReaderEvent.NextChapterRequested !in events)
    }

    @Test
    fun theTransitionPageComesAfterTheLastPage() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded.copy(nextTransition = transition).paged(), onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertTrue(NovelReaderEvent.NextChapterRequested !in events)
        assertEquals(NovelReaderEvent.PageShown(index = 1, count = 1), events.last())

        composeRule.onNodeWithText("Next chapter").performClick()

        assertTrue(NovelReaderEvent.NextChapterRequested in events)
    }

    @Test
    fun theOneChapterModeEndsWithTheTransition() {
        val events = mutableListOf<NovelReaderEvent>()
        val state = loaded.copy(nextTransition = transition, settings = oneChapter)

        show(state, onEvent = { events += it })
        composeRule.onNodeWithText("Next chapter").performClick()

        assertTrue(NovelReaderEvent.NextChapterRequested in events)
    }

    @Test
    fun theHiddenChromeLeavesThePlaceInTheText() {
        show(loaded)

        composeRule.onNodeWithTag(NOVEL_READER_POSITION_TAG).assertExists()
    }

    @Test
    fun aShortPagedChapterReportsThatItFits() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded.paged(), onEvent = { events += it })
        composeRule.waitForIdle()

        assertEquals(1, events.count { it == NovelReaderEvent.ContentFitsViewport })
    }

    @Test
    fun shortContentReportsViewportFitOnce() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.waitForIdle()

        assertEquals(1, events.count { it == NovelReaderEvent.ContentFitsViewport })
    }

    @Test
    fun longContentNeverReportsViewportFit() {
        val events = mutableListOf<NovelReaderEvent>()

        showText(initialText = longText, onEvent = { events += it })
        composeRule.waitForIdle()

        assertEquals(0, events.count { it == NovelReaderEvent.ContentFitsViewport })
    }

    @Test
    fun changingTextFromShortToLongReportsViewportFitOnce() {
        val events = mutableListOf<NovelReaderEvent>()
        val textState = showText(initialText = text, onEvent = { events += it })

        composeRule.waitForIdle()
        assertEquals(1, events.count { it == NovelReaderEvent.ContentFitsViewport })

        composeRule.runOnIdle { textState.value = longText }
        composeRule.waitForIdle()

        assertEquals(1, events.count { it == NovelReaderEvent.ContentFitsViewport })
    }

    @Test
    fun errorShowsItsMessage() {
        show(NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_EMPTY))

        composeRule.onNodeWithText("This chapter has no readable content.").assertExists()
    }

    @Test
    fun errorShowsTheDetailTheSourceAnswered() {
        show(
            NovelReaderUiState(
                isLoading = false,
                error = ReaderError.CONTENT_SOURCE_ERROR,
                errorDetail = "HTTP error 500",
            ),
            onEvent = {},
        )

        composeRule
            .onNodeWithText("The source could not load this chapter. Try again later, or update the extension.")
            .assertExists()
        composeRule.onNodeWithText("HTTP error 500").assertExists()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi", fontScale = 2f)
    fun longErrorDetailKeepsBothActionsVisibleAndClickable() {
        val detail = (1..20).joinToString("\n") { "Source line $it" }
        var retries = 0
        var webviews = 0

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                NovelReaderContent(
                    state =
                        NovelReaderUiState(
                            isLoading = false,
                            error = ReaderError.CONTENT_CLOUDFLARE,
                            errorDetail = detail,
                        ),
                    onEvent = { event -> if (event == NovelReaderEvent.RetryRequested) retries++ },
                    onBack = {},
                    onOpenInWebView = { webviews++ },
                )
            }
        }

        composeRule.onNodeWithTag(READER_ERROR_RETRY_TAG).assertIsDisplayed().performClick()
        composeRule.onNodeWithTag(READER_ERROR_WEBVIEW_TAG).assertIsDisplayed().performClick()

        assertEquals(1, retries)
        assertEquals(1, webviews)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi", fontScale = 2f)
    fun novelReaderErrorLongDetail() {
        val detail = (1..20).joinToString("\n") { "Source line $it" }

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                NovelReaderContent(
                    state =
                        NovelReaderUiState(
                            isLoading = false,
                            error = ReaderError.CONTENT_CLOUDFLARE,
                            errorDetail = detail,
                        ),
                    onEvent = {},
                    onBack = {},
                    onOpenInWebView = {},
                )
            }
        }

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun loadingWaitsBeforeShowingItsLabel() {
        composeRule.mainClock.autoAdvance = false
        show(NovelReaderUiState())

        composeRule.mainClock.advanceTimeBy(LOADING_DELAY_MILLIS - 100)
        composeRule.onNodeWithContentDescription("Loading chapter…").assertDoesNotExist()

        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onNodeWithContentDescription("Loading chapter…").assertExists()
    }

    @Test
    fun errorRetryAsksToLoadTheChapterAgain() {
        val events = mutableListOf<NovelReaderEvent>()

        show(NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_TIMEOUT), onEvent = { events += it })
        composeRule.onNodeWithText("The site took too long to answer. Try again.").assertExists()
        composeRule.onNodeWithTag(READER_ERROR_RETRY_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertTrue(NovelReaderEvent.RetryRequested in events)
    }

    @Test
    fun cloudflareErrorOpensTheWebView() {
        var opened = 0

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                NovelReaderContent(
                    state = NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_CLOUDFLARE),
                    onEvent = {},
                    onBack = {},
                    onOpenInWebView = { opened++ },
                )
            }
        }

        composeRule.onNodeWithTag(READER_ERROR_WEBVIEW_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(1, opened)
    }

    @Test
    fun novelReaderLight() {
        show(reading)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelReaderDark() {
        show(reading.withTheme(NovelReaderTheme.DARK), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun novelReaderFontScale() {
        show(reading)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun novelReaderPortuguese() {
        show(reading)
        composeRule.onRoot().captureRoboImage()
    }

    // On its side the phone has no height to spare: the seekbar and the shortcuts share one line.
    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", fontScale = 1f)
    fun novelReaderLandscape() {
        show(reading)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelReaderPagedSepia() {
        show(reading.copy(isMenuVisible = false).withTheme(NovelReaderTheme.SEPIA).paged())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelReaderOneChapterEnd() {
        show(loaded.copy(nextTransition = transition, settings = oneChapter))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun theContinuousTextNamesTheChapterLeftAndTheNextOne() {
        val chapters =
            listOf(1, 2).map { number ->
                NovelChapterText(path = "/c$number", title = "Chapter $number", text = text)
            }

        show(loaded.copy(chapters = chapters, settings = continuous))
        composeRule.onNodeWithText("Finished:").assertExists()
        composeRule.onNodeWithText("Chapter 1").assertExists()
        composeRule.onNodeWithText("Chapter 2").assertExists()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelReaderLoading() {
        show(NovelReaderUiState())
        composeRule.mainClock.advanceTimeBy(LOADING_DELAY_MILLIS + 1)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelReaderError() {
        show(NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_EMPTY))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelReaderErrorDark() {
        show(NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_EMPTY), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun novelReaderErrorFontScale() {
        show(NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_EMPTY))
        composeRule.onRoot().captureRoboImage()
    }

    private fun chapter(text: String) = NovelChapterText(path = "/c1", title = "Chapter 1", text = text)

    private fun NovelReaderUiState.paged() = copy(settings = settings.copy(seriesReadingMode = NovelReadingMode.PAGED))

    private fun NovelReaderUiState.withTheme(theme: NovelReaderTheme) = copy(settings = settings.copy(theme = theme))

    private fun show(
        state: NovelReaderUiState,
        darkTheme: Boolean = false,
        onEvent: (NovelReaderEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                NovelReaderContent(state = state, onEvent = onEvent, onBack = {})
            }
        }
    }

    // The reader with its own events applied, as the view model does; returns them as they come.
    private fun showLive(state: NovelReaderUiState): List<NovelReaderEvent> {
        val events = mutableListOf<NovelReaderEvent>()

        live = state
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                NovelReaderContent(
                    state = live,
                    onEvent = { event ->
                        events += event
                        live = live.reduce(event)
                    },
                    onBack = {},
                )
            }
        }

        composeRule.waitForIdle()

        return events
    }

    private fun showText(
        initialText: String,
        onEvent: (NovelReaderEvent) -> Unit = {},
    ): MutableState<String> {
        val textState = mutableStateOf(initialText)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                NovelReaderContent(
                    state = loaded.copy(chapters = listOf(chapter(textState.value))),
                    onEvent = onEvent,
                    onBack = {},
                )
            }
        }

        return textState
    }
}
