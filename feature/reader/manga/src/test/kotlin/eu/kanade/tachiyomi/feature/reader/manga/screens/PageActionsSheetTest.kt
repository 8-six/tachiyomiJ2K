package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.graphics.Bitmap
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_PAGER_TAG
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_STRIP_TAG
import eu.kanade.tachiyomi.feature.reader.manga.overlays.MANGA_READER_PAGE_ACTIONS_TAG
import eu.kanade.tachiyomi.feature.reader.manga.overlays.PageActionsSheetContent
import eu.kanade.tachiyomi.feature.reader.manga.state.LongPressedPages
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderPageEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageAction
import eu.kanade.tachiyomi.feature.reader.manga.state.PageActionMessage
import eu.kanade.tachiyomi.feature.reader.manga.state.PageActionsState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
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
class PageActionsSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val spread = LongPressedPages(page = 2, second = 3)
    private val loaded =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = listOf("1", "2", "3"),
            pageImages = mapOf(1 to page()),
            currentPage = 1,
        )

    @Test
    fun aSinglePageOffersShareSaveAndCover() {
        val events = showSheet(LongPressedPages(page = 1))

        composeRule.onNodeWithText("Share").performClick()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.onNodeWithText("Set as cover").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(
            listOf(PageAction.SHARE, PageAction.SAVE, PageAction.SET_COVER).map(MangaReaderEvent::PageActionChosen),
            events,
        )
    }

    @Test
    fun aSpreadOffersEachPageAndTheCombinedImage() {
        val events = showSheet(spread)

        composeRule.onNodeWithText("Set second page as cover").performClick()
        composeRule.onNodeWithText("Save first page").performClick()
        composeRule.onNodeWithText("Share combined pages").performClick()

        assertEquals(
            listOf(PageAction.SET_SECOND_AS_COVER, PageAction.SAVE_FIRST, PageAction.SHARE_COMBINED)
                .map(MangaReaderEvent::PageActionChosen),
            events,
        )
    }

    @Test
    fun aLongPressOnAPagedPageReportsIt() {
        val events = mutableListOf<MangaReaderEvent>()

        showReader(loaded, onEvent = { events += it })
        composeRule.onNodeWithTag(MANGA_READER_PAGER_TAG).performTouchInput { longClick(center) }
        composeRule.waitForIdle()

        assertEquals(
            listOf(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 1))),
            events.filterIsInstance<MangaReaderEvent.PageLongPressed>(),
        )
        assertTrue(events.none { event -> event is MangaReaderEvent.Tapped })
    }

    @Test
    fun aLongPressOnTheStripReportsThePageUnderTheFinger() {
        val events = mutableListOf<MangaReaderEvent>()

        showReader(loaded.copy(viewerFlags = ReadingMode.WEBTOON.flagValue), onEvent = { events += it })
        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput { longClick(center) }
        composeRule.waitForIdle()

        assertEquals(
            listOf(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 1))),
            events.filterIsInstance<MangaReaderEvent.PageLongPressed>(),
        )
        assertTrue(events.none { event -> event is MangaReaderEvent.Tapped })
    }

    @Test
    fun theCoverQuestionConfirmsOrCancels() {
        val events = mutableListOf<MangaReaderEvent>()

        showReader(loaded.copy(pageActions = PageActionsState(coverPage = 1)), onEvent = { events += it })
        composeRule.onNodeWithText("Use this image as cover art?").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("OK").performClick()

        assertEquals(
            listOf(MangaReaderEvent.CoverPromptDismissed, MangaReaderEvent.CoverConfirmed),
            events.filterIsInstance<MangaReaderPageEvent>(),
        )
    }

    @Test
    fun anActionResultShowsItsMessageOnce() {
        val events = mutableListOf<MangaReaderEvent>()

        showReader(
            loaded.copy(pageActions = PageActionsState(message = PageActionMessage.SAVED)),
            onEvent = { events += it },
        )

        composeRule.onAllNodesWithText("Picture saved").fetchSemanticsNodes().let { nodes ->
            assertEquals(1, nodes.size)
        }

        assertEquals(listOf(MangaReaderEvent.PageActionMessageShown), events.filterIsInstance<MangaReaderPageEvent>())
    }

    @Test
    fun pageActionsSheetLight() {
        showSheet(spread)
        composeRule.onNodeWithTag(MANGA_READER_PAGE_ACTIONS_TAG).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun pageActionsSheetDark() {
        showSheet(spread)
        composeRule.onNodeWithTag(MANGA_READER_PAGE_ACTIONS_TAG).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun pageActionsSheetFontScale() {
        showSheet(spread)
        composeRule.onNodeWithTag(MANGA_READER_PAGE_ACTIONS_TAG).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun pageActionsSheetPortuguese() {
        showSheet(spread)
        composeRule.onNodeWithTag(MANGA_READER_PAGE_ACTIONS_TAG).captureRoboImage()
    }

    @Test
    fun pageActionsSheetSinglePage() {
        showSheet(LongPressedPages(page = 1))
        composeRule.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun showSheet(pages: LongPressedPages): List<MangaReaderEvent> {
        val events = mutableListOf<MangaReaderEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                // The sheet's own surface, so the capture shows the colours the sheet is drawn on.
                Surface(color = BottomSheetDefaults.ContainerColor) {
                    PageActionsSheetContent(pages = pages, onEvent = { events += it })
                }
            }
        }

        return events
    }

    private fun showReader(
        state: MangaReaderUiState,
        onEvent: (MangaReaderEvent) -> Unit,
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = onEvent, onBack = {})
            }
        }
    }

    private fun page(): ImageBitmap {
        val bitmap = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)

        bitmap.eraseColor(PAGE_COLOR)

        return bitmap.asImageBitmap()
    }

    private companion object {
        const val PAGE_WIDTH = 120
        const val PAGE_HEIGHT = 180
        const val PAGE_COLOR = 0xFF336699.toInt()
    }
}
