package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.downloads.components.DOWNLOADS_FOLDER_TAG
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
    private val second =
        chapter(number = "5", status = DownloadItemStatus.QUEUED, workPath = "/naruto", workTitle = "Naruto")
    private val third = chapter("6", DownloadItemStatus.QUEUED)
    private val other = chapter(number = "7", status = DownloadItemStatus.QUEUED, sourceId = 2L, sourceName = "Bato.to")
    private val loaded =
        DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(downloading, queued, failed, completed)))

    @Test
    fun `a queue waiting for Wi-Fi says there is none`() {
        show(DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(queued), isWaitingForWifi = true)))

        composeRule.onNodeWithText("No Wi-Fi connection available").assertExists()
    }

    @Test
    fun `a row at rest draws nothing behind it until it is swiped`() {
        show(DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(queued))))

        composeRule.onNodeWithTag(DOWNLOADS_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Chapter 2").performTouchInput {
            down(center)
            moveBy(Offset(x = -width / 3f, y = 0f))
        }

        composeRule.onAllNodesWithTag(DOWNLOADS_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).onFirst().assertExists()
    }

    @Test
    fun `sections, source headers and chapter states are shown`() {
        show(loaded)

        composeRule.onNodeWithText("Downloading (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Queued (1)").assertIsDisplayed()
        composeRule.onNodeWithText("3 of 12 pages").assertIsDisplayed()
        composeRule.onAllNodesWithText("MangaDex (1)").assertCountEquals(4)
        composeRule.onNode(hasStateDescription("Waiting to download")).assertIsDisplayed()
        scrollTo("HTTP 404")
        composeRule.onNodeWithText("HTTP 404").assertIsDisplayed()
        scrollTo("Chapter 4")
        composeRule.onNodeWithText("Recently completed (1)").assertIsDisplayed()
        composeRule.onNode(hasStateDescription("Downloaded")).assertExists()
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
        composeRule.onNodeWithContentDescription("Resume").assertIsDisplayed()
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
        composeRule.onNodeWithContentDescription("Actions for Chapter 2").performClick()
        composeRule.onNodeWithText("Move series to top").performClick()
        composeRule.onNodeWithContentDescription("Actions for Chapter 2").performClick()
        composeRule.onNodeWithText("Cancel all for this series").performClick()

        assertEquals(
            listOf(DownloadsEvent.WorkMovedToTop(queued.key.group), DownloadsEvent.WorkCanceled(queued.key.group)),
            events,
        )
    }

    @Test
    fun `dragging a handle moves the chapter inside its source`() {
        show(DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(queued, second, third, other))))
        drag(handle = 1, by = 80.dp)

        assertEquals(DownloadsEvent.Rearranged(listOf(second.key, queued.key, third.key)), events.single())
    }

    @Test
    fun `a chapter dragged past its source stays the last one of it`() {
        show(DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(queued, second, third, other))))
        drag(handle = 1, by = 280.dp)

        assertEquals(DownloadsEvent.Rearranged(listOf(second.key, third.key, queued.key)), events.single())
    }

    @Test
    fun `dragging a source header moves its chapters`() {
        show(DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(queued, second, third, other))))
        drag(handle = 0, by = 80.dp)

        assertEquals(
            DownloadsEvent.Rearranged(listOf(other.key, queued.key, second.key, third.key)),
            events.single(),
        )
    }

    @Test
    fun `a screen reader moves chapters and sources one place`() {
        show(DownloadsUiState().withSnapshot(DownloadsSnapshot(listOf(queued, second, other))))
        composeRule.onNode(hasMoveActions("Move down") and hasAnyDescendant(hasText("Chapter 2"))).move("Move down")
        composeRule.onNode(hasMoveActions("Move up") and hasAnyDescendant(hasText("Bato.to (1)"))).move("Move up")

        assertEquals(
            listOf(
                DownloadsEvent.Rearranged(listOf(second.key, queued.key)),
                DownloadsEvent.Rearranged(listOf(other.key, queued.key, second.key)),
            ),
            events,
        )
    }

    @Test
    fun `the queue menu reorders, retries what failed, clears completed and cancels all`() {
        show(loaded)

        for (label in listOf("Oldest chapters first", "Retry all", "Clear completed", "Cancel all")) {
            composeRule.onNodeWithTag(DOWNLOADS_MORE_TAG).performClick()
            composeRule.onNodeWithText(label).performClick()
        }

        assertEquals(
            listOf(
                DownloadsEvent.Reorder(DownloadChapterOrder.OLDEST_FIRST),
                DownloadsEvent.RetryAll,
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
                    onFolderChoose = {},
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
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(DownloadsEvent.Reloaded, events.single())
    }

    // The handles in screen order: a source header, its chapters, then the next source. The list settles after each
    // step, as it does between the frames of a real drag.
    private fun drag(
        handle: Int,
        by: Dp,
    ) {
        val start = composeRule.onAllNodesWithContentDescription("Drag to reorder")[handle].fetchSemanticsNode()
        val root = composeRule.onRoot()
        val step = Offset(x = 0f, y = with(composeRule.density) { by.toPx() } / DRAG_STEPS)

        root.performTouchInput { down(start.boundsInRoot.center) }

        repeat(DRAG_STEPS) {
            root.performTouchInput { moveBy(step) }
            composeRule.waitForIdle()
        }

        root.performTouchInput { up() }
        composeRule.waitForIdle()
    }

    private fun hasMoveActions(label: String): SemanticsMatcher =
        SemanticsMatcher("has the action $label") { node ->
            node.config.getOrElse(SemanticsActions.CustomActions) { emptyList() }.any { action ->
                action.label == label
            }
        }

    private fun SemanticsNodeInteraction.move(label: String) {
        val actions = fetchSemanticsNode().config[SemanticsActions.CustomActions]

        composeRule.runOnUiThread { actions.first { action -> action.label == label }.action() }
    }

    private fun scrollTo(text: String) {
        composeRule.onNodeWithTag(DOWNLOADS_LIST_TAG).performScrollToNode(hasText(text))
    }

    @Test
    fun `an error of the whole source is said once, with the way to another folder`() {
        var folderAsks = 0
        val items =
            listOf("7", "8").map { number ->
                chapter(number = number, status = DownloadItemStatus.ERROR, error = "No folder")
                    .copy(isFolderMissing = true)
            }

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                DownloadsContent(
                    state = DownloadsUiState().withSnapshot(DownloadsSnapshot(items)),
                    onEvent = {},
                    onBack = {},
                    onStorageClick = {},
                    onFolderChoose = { folderAsks++ },
                )
            }
        }

        composeRule.onAllNodesWithText("No folder").assertCountEquals(1)
        composeRule.onNodeWithTag(DOWNLOADS_FOLDER_TAG).performClick()

        assertEquals(1, folderAsks)
    }

    private fun show(state: DownloadsUiState) {
        events.clear()
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                DownloadsContent(
                    state = state,
                    onEvent = events::add,
                    onBack = {},
                    onStorageClick = {},
                    onFolderChoose = {},
                )
            }
        }
    }

    private companion object {
        const val DRAG_STEPS = 20
    }
}
