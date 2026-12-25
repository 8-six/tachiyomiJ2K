package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_STRIP_TAG
import eu.kanade.tachiyomi.feature.reader.manga.state.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.TransitionSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class ShortStripTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a chapter shorter than the screen does not report its end before the reader scrolls`() {
        val events = show(width = 800, height = 500)

        assertFalse("$events", MangaReaderEvent.TransitionShown(TransitionSide.NEXT) in events)

        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        assertTrue("$events", MangaReaderEvent.TransitionShown(TransitionSide.NEXT) in events)
    }

    @Test
    fun `a sliver far taller than wide does not pass the tallest layout`() {
        show(width = 2, height = 600)

        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).assertExists()
    }

    @Test
    fun `the text between chapters is white on the strip's black`() {
        show(width = 800, height = 500)
        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput { swipeUp() }

        val layouts = mutableListOf<TextLayoutResult>()
        val text = composeRule.onNodeWithText("Chapter 2", useUnmergedTree = true)

        text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read ->
            assertTrue(read(layouts))
        }

        val style = layouts.single().layoutInput.style

        assertEquals(Color.White, style.color)
    }

    private fun show(
        width: Int,
        height: Int,
    ): List<MangaReaderEvent> {
        val events = mutableListOf<MangaReaderEvent>()
        val image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
        val state =
            MangaReaderUiState(
                isLoading = false,
                title = "Work",
                chapterTitle = "Notice",
                pages = listOf("0"),
                pageImages = mapOf(0 to image),
                currentPage = 0,
                hasNextChapter = true,
                viewerFlags = ReadingMode.WEBTOON.flagValue,
                nextTransition =
                    ChapterTransition(
                        side = TransitionSide.NEXT,
                        fromTitle = "Notice",
                        toTitle = "Chapter 2",
                        missingChapters = 0,
                    ),
                settings = MangaReaderSettings(isTransitionAlwaysShown = false),
            )

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = events::add, onBack = {})
            }
        }

        composeRule.waitForIdle()

        return events
    }
}
