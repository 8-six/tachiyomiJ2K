package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class NovelReaderContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val text = "The first paragraph.\n\nThe second paragraph."

    private val longText = "Long paragraph line.\n".repeat(200)

    private val loaded =
        NovelReaderUiState(
            isLoading = false,
            title = "Book",
            chapterTitle = "Chapter 1",
            text = text,
            hasPreviousChapter = false,
            hasNextChapter = true,
        )

    @Test
    fun textShowsWithTheChapterTitle() {
        show(loaded)

        composeRule.onNodeWithText("Chapter 1").assertExists()
        composeRule.onNodeWithText(text, substring = true).assertExists()
    }

    @Test
    fun enabledChapterButtonsSendEvents() {
        val events = mutableListOf<NovelReaderEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithText("Next chapter").performClick()
        composeRule.onNodeWithText("Previous chapter").assertIsNotEnabled()

        assertEquals(
            listOf(NovelReaderEvent.NextChapterRequested),
            events.filterIsInstance<NovelReaderEvent.NextChapterRequested>(),
        )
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
    fun changingTextToAnotherShortTextReportsViewportFitAgain() {
        val events = mutableListOf<NovelReaderEvent>()

        val textState = showText(initialText = text, onEvent = { events += it })

        composeRule.waitForIdle()
        assertEquals(1, events.count { it == NovelReaderEvent.ContentFitsViewport })

        composeRule.runOnIdle { textState.value = "Another short chapter." }
        composeRule.waitForIdle()

        assertEquals(2, events.count { it == NovelReaderEvent.ContentFitsViewport })
    }

    @Test
    fun errorShowsItsMessage() {
        show(NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_EMPTY))

        composeRule.onNodeWithText("This chapter has no readable content.").assertExists()
    }

    @Test
    fun novelReaderLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun novelReaderDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelReaderLoading() {
        show(NovelReaderUiState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelReaderError() {
        show(NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_EMPTY))
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: NovelReaderUiState,
        darkTheme: Boolean = false,
        onEvent: (NovelReaderEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                NovelReaderContent(state = state, onEvent = onEvent)
            }
        }
    }

    private fun showText(
        initialText: String,
        onEvent: (NovelReaderEvent) -> Unit = {},
    ): MutableState<String> {
        val textState = mutableStateOf(initialText)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                NovelReaderContent(state = loaded.copy(text = textState.value), onEvent = onEvent)
            }
        }

        return textState
    }
}
