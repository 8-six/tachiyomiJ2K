package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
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
class MangaReaderContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val loaded =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = listOf("1", "2"),
            bitmap = page(color = 0xFF336699.toInt()),
            currentPage = 0,
            hasPreviousChapter = true,
            hasNextChapter = false,
        )

    @Test
    fun pageShowsChapterTitleAndPageDescription() {
        show(loaded)

        composeRule.onNodeWithText("Chapter 3").assertExists()
        composeRule.onNodeWithContentDescription("Page 1 of 2").assertExists()
    }

    @Test
    fun enabledChapterButtonsSendEvents() {
        val events = mutableListOf<MangaReaderEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithText("Previous chapter").performClick()
        composeRule.onNodeWithText("Next chapter").assertIsNotEnabled()

        assertEquals(
            listOf(MangaReaderEvent.PreviousChapterRequested),
            events.filterIsInstance<MangaReaderEvent.PreviousChapterRequested>(),
        )
    }

    @Test
    fun errorShowsItsMessage() {
        show(MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_FILE_MISSING))

        composeRule
            .onNodeWithText("Chapter file not found. This reader opens local folders, ZIP, CBZ and EPUB files.")
            .assertExists()
    }

    @Test
    fun mangaReaderLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun mangaReaderDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderLoading() {
        show(MangaReaderUiState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderError() {
        show(MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_FILE_MISSING))
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: MangaReaderUiState,
        darkTheme: Boolean = false,
        onEvent: (MangaReaderEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = onEvent)
            }
        }
    }

    private fun page(color: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)

        bitmap.eraseColor(color)

        return bitmap.asImageBitmap()
    }

    private companion object {
        const val PAGE_WIDTH = 120
        const val PAGE_HEIGHT = 180
    }
}
