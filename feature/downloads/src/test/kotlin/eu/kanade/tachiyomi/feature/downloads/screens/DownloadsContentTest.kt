package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.downloads.components.DOWNLOADS_MORE_TAG
import eu.kanade.tachiyomi.feature.downloads.components.DOWNLOADS_STORAGE_TAG
import eu.kanade.tachiyomi.feature.downloads.components.DOWNLOADS_TUTORIAL_TAG
import eu.kanade.tachiyomi.feature.downloads.state.DownloadChapterOrder
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemStatus
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsSnapshot
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsUiState
import eu.kanade.tachiyomi.feature.downloads.state.withSnapshot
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
class DownloadsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<DownloadsEvent>()
    private val downloading = chapter(number = "1", status = DownloadItemStatus.DOWNLOADING, downloaded = 3, total = 12)
    private val queued = chapter("2", DownloadItemStatus.QUEUED)
    private val failed = chapter("3", DownloadItemStatus.ERROR, error = "HTTP 404")
    private val completed = chapter("4", DownloadItemStatus.DOWNLOADED)
    private val loaded =
        DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(downloading, queued, failed, completed)))

    @Test
    fun `sections, work header and chapter states are shown`() {
        show(loaded)

        composeRule.onNodeWithText("Downloading (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Queued (1)").assertIsDisplayed()
        composeRule.onNodeWithText("3 of 12 pages").assertIsDisplayed()
        composeRule.onNodeWithText("Waiting to download").assertIsDisplayed()
        scrollTo("HTTP 404")
        composeRule.onNodeWithText("HTTP 404").assertIsDisplayed()
        scrollTo("Chapter 4")
        composeRule.onNodeWithText("Recently completed (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Downloaded").assertExists()
    }

    @Test
    fun `the pause button pauses the queue`() {
        show(loaded)
        composeRule.onNodeWithTag(DOWNLOADS_PAUSE_TAG).performClick()

        assertEquals(DownloadsEvent.PauseToggled, events.single())
    }

    @Test
    fun `a paused queue says so and offers resume`() {
        show(loaded.copy(isPaused = true))
        composeRule.onNodeWithText("Resume", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag(DOWNLOADS_PAUSE_TAG).performClick()

        composeRule.onNodeWithText("Downloads paused").assertIsDisplayed()
        assertEquals(DownloadsEvent.PauseToggled, events.single())
    }

    @Test
    fun `a queued chapter menu moves and cancels it`() {
        show(loaded)
        composeRule.onNodeWithContentDescription("Actions for Chapter 2").performClick()
        composeRule.onNodeWithText("Move to top").performClick()
        composeRule.onNodeWithContentDescription("Actions for Chapter 2").performClick()
        composeRule.onNodeWithText("Move to bottom").performClick()
        composeRule.onNodeWithContentDescription("Actions for Chapter 2").performClick()
        composeRule.onNodeWithText("Cancel download").performClick()

        assertEquals(
            listOf(
                DownloadsEvent.MoveToTop(queued.key),
                DownloadsEvent.MoveToBottom(queued.key),
                DownloadsEvent.Cancel(queued.key),
            ),
            events,
        )
    }

    @Test
    fun `a failed chapter retries and a completed chapter deletes`() {
        show(loaded)
        scrollTo("Chapter 4")
        composeRule.onNodeWithContentDescription("Actions for Chapter 3").performClick()
        composeRule.onNodeWithText("Retry").performClick()
        composeRule.onNodeWithContentDescription("Actions for Chapter 4").performClick()
        composeRule.onNodeWithText("Delete download").performClick()

        assertEquals(listOf(DownloadsEvent.Retry(failed.key), DownloadsEvent.Delete(completed.key)), events)
    }

    @Test
    fun `a series menu acts on the work`() {
        show(DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(queued))))
        composeRule.onNodeWithContentDescription("Actions for One Piece").performClick()
        composeRule.onNodeWithText("Move series to top").performClick()
        composeRule.onNodeWithContentDescription("Actions for One Piece").performClick()
        composeRule.onNodeWithText("Cancel all for this series").performClick()

        assertEquals(
            listOf(DownloadsEvent.WorkMovedToTop(queued.key.group), DownloadsEvent.WorkCanceled(queued.key.group)),
            events,
        )
    }

    @Test
    fun `the queue menu reorders, clears completed and cancels all`() {
        show(loaded)

        for (label in listOf("Oldest chapters first", "Clear completed", "Cancel all")) {
            composeRule.onNodeWithTag(DOWNLOADS_MORE_TAG).performClick()
            composeRule.onNodeWithText(label).performClick()
        }

        assertEquals(
            listOf(
                DownloadsEvent.Reorder(DownloadChapterOrder.OLDEST_FIRST),
                DownloadsEvent.ClearCompleted,
                DownloadsEvent.CancelAll,
            ),
            events,
        )
    }

    @Test
    fun `the queue menu sorts by upload date and chapter number`() {
        show(loaded)
        composeRule.onNodeWithTag(DOWNLOADS_MORE_TAG).performClick()
        composeRule.onNodeWithText("By upload date").assertIsDisplayed()
        composeRule.onNodeWithText("Newest").performClick()
        composeRule.onNodeWithTag(DOWNLOADS_MORE_TAG).performClick()
        composeRule.onNodeWithText("By chapter number").assertIsDisplayed()
        composeRule.onNodeWithText("Ascending").performClick()

        assertEquals(
            listOf(
                DownloadsEvent.Reorder(DownloadChapterOrder.UPLOAD_DATE_NEWEST),
                DownloadsEvent.Reorder(DownloadChapterOrder.CHAPTER_NUMBER_ASCENDING),
            ),
            events,
        )
    }

    @Test
    fun `swiping a queued chapter cancels it`() {
        show(DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(queued))))
        composeRule.onNodeWithText("Chapter 2").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(DownloadsEvent.Cancel(queued.key), events.single())
    }

    @Test
    fun `the swipe tip dismisses when swiped`() {
        show(loaded.copy(isSwipeTutorialPending = true))
        composeRule.onNodeWithTag(DOWNLOADS_TUTORIAL_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(DownloadsEvent.SwipeTutorialDismissed, events.single())
    }

    @Test
    fun `the storage button and back are reachable`() {
        var isStorageOpened = false
        var isBack = false

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                DownloadsContent(
                    state = loaded,
                    onEvent = events::add,
                    onBack = { isBack = true },
                    onStorageClick = { isStorageOpened = true },
                )
            }
        }

        composeRule.onNodeWithTag(DOWNLOADS_STORAGE_TAG).performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertTrue(isStorageOpened)
        assertTrue(isBack)
    }

    @Test
    fun `an empty queue explains where downloads come from`() {
        show(DownloadsUiState(isLoading = false))

        composeRule.onNodeWithText("Nothing is downloading").assertIsDisplayed()
    }

    @Test
    fun `a queue that cannot be read offers to try again`() {
        show(DownloadsUiState(isLoading = false, isLoadFailed = true))
        composeRule.onNodeWithText("Try again").performClick()

        assertEquals(DownloadsEvent.Reloaded, events.single())
    }

    private fun scrollTo(text: String) {
        composeRule.onNodeWithTag(DOWNLOADS_LIST_TAG).performScrollToNode(hasText(text))
    }

    private fun show(state: DownloadsUiState) {
        events.clear()
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                DownloadsContent(state = state, onEvent = events::add, onBack = {}, onStorageClick = {})
            }
        }
    }
}
