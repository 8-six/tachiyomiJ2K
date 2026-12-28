package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_SHOW_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_MORE_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_QUEUE_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_SWIPE_TIP_TAG
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsLibraryNotice
import eu.kanade.tachiyomi.feature.recents.state.RecentsShown
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.feature.recents.state.TOMORROW_KEY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class RecentsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<RecentsEvent>()
    private val opened = mutableListOf<String>()

    @Test
    fun `a row opens its chapter and its cover opens the work`() {
        show()

        composeRule.onNodeWithText("Blue Period").performClick()
        composeRule.onNodeWithText("Chapter 42").performClick()
        composeRule.onNodeWithContentDescription("Details of Blue Period").performClick()

        assertEquals(listOf("Blue Period/15", "${FRIEREN.title}/42", "Blue Period"), opened)
    }

    @Test
    fun `swiping right downloads the chapter and swiping left marks it read, with an undo`() {
        show()

        composeRule.onNodeWithText("Blue Period").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Blue Period").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        val chapter = RecentsDownloadChapter(work = BLUE.key, chapterPath = "/15")
        val read = RecentsEvent.ReadChanged(work = BLUE.key, chapterPaths = listOf("/15"), isRead = true)

        assertEquals(
            listOf(
                RecentsEvent.DownloadsRequested(
                    listOf(RecentsDownloadRequest(chapter = chapter, action = ChapterDownloadAction.DOWNLOAD)),
                ),
                read,
                read.copy(isRead = false),
            ),
            events,
        )
    }

    @Test
    fun `a screen reader marks a row read without the swipe`() {
        show()

        composeRule.onNodeWithText("Blue Period").performCustomAccessibilityActionWithLabel("Mark as read")

        assertEquals(
            listOf<RecentsEvent>(
                RecentsEvent.ReadChanged(work = BLUE.key, chapterPaths = listOf("/15"), isRead = true),
            ),
            events,
        )
    }

    @Test
    fun `the chapters left out come with a press on how many they are`() {
        show()

        composeRule.onNodeWithText("Show 7 more chapters").performClick()

        assertEquals(listOf<RecentsEvent>(RecentsEvent.ItemToggled(DUNGEON_ITEM.key)), events)
    }

    @Test
    fun `joined chapters stand in one line that opens and marks them all read`() {
        show(RECENTS_STATE.copy(isJoined = true))

        composeRule.onNodeWithText("Chapter 42").assertDoesNotExist()
        composeRule.onNodeWithText("Chapters 41 to 43").assert(has(SemanticsActions.Expand)).performClick()
        composeRule.onNodeWithText("Chapters 41 to 43").performCustomAccessibilityActionWithLabel("Mark as read")

        assertEquals(
            listOf(
                RecentsEvent.ItemToggled(FRIEREN_ITEM.key),
                RecentsEvent.ReadChanged(
                    work = FRIEREN.key,
                    chapterPaths = listOf("/43", "/42", "/41"),
                    isRead = true,
                ),
            ),
            events,
        )
    }

    @Test
    fun `tomorrow opens to its works`() {
        show()
        composeRule.onNodeWithText("3 releases expected").performClick()

        assertEquals(listOf<RecentsEvent>(RecentsEvent.ItemToggled(TOMORROW_KEY)), events)
    }

    @Test
    fun `a single release of tomorrow shows its work, which it opens`() {
        show(RECENTS_STATE.copy(tomorrow = RECENTS_STATE.tomorrow.take(1), days = emptyList()))

        composeRule.onNodeWithText("Lord of Mysteries").performClick()

        assertEquals(listOf("Lord of Mysteries"), opened)
    }

    @Test
    fun `the title's calendar and the menu open the other pages`() {
        show()

        composeRule.onNodeWithContentDescription("Upcoming").performClick()
        composeRule.press(RECENTS_MORE_TAG)
        composeRule.onNodeWithText("History").performClick()
        composeRule.press(RECENTS_MORE_TAG)
        composeRule.onNodeWithText("Download queue").performClick()
        composeRule.press(RECENTS_MORE_TAG)
        composeRule.onNodeWithText("Update library").performClick()

        assertEquals(listOf("upcoming", "history", "downloads"), opened)
        assertEquals(listOf<RecentsEvent>(RecentsEvent.LibraryUpdateRequested), events)
    }

    @Test
    fun `the filter chooses what the list shows and the pill searches it`() {
        show()

        composeRule.press(RECENTS_FILTER_TAG)
        composeRule.onNodeWithText("Chapters already read").performClick()
        composeRule.press(RECENTS_FILTER_SHOW_TAG)
        composeRule.onNodeWithText("Added to the library").performClick()

        assertEquals(
            listOf(RecentsEvent.ReadToggled, RecentsEvent.ShownToggled(RecentsShown.ADDED)),
            events,
        )
    }

    @Test
    fun `pulling down brings the title back before it updates the library`() {
        show()

        val top = composeRule.onNodeWithTag(RECENTS_LIST_TAG).getUnclippedBoundsInRoot().top

        dragList(-600f)
        dragList(700f)

        assertEquals(top, composeRule.onNodeWithTag(RECENTS_LIST_TAG).getUnclippedBoundsInRoot().top)
        assertEquals(emptyList<RecentsEvent>(), events)

        dragList(900f)

        assertEquals(listOf<RecentsEvent>(RecentsEvent.LibraryUpdateRequested), events)
    }

    @Test
    fun `typing in the pill searches`() {
        show()

        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetText)).performTextInput("blue")
        composeRule.waitForIdle()

        assertEquals(listOf<RecentsEvent>(RecentsEvent.QueryChanged("blue")), events)
    }

    @Test
    fun `the strip opens the queue with a press or a pull up, and is gone without one`() {
        show(RECENTS_STATE.copy(queue = QUEUE))

        composeRule.onNodeWithTag(RECENTS_QUEUE_TAG).performClick()
        composeRule.onNodeWithTag(RECENTS_QUEUE_TAG).performTouchInput { swipeUp(endY = -200f) }

        assertEquals(listOf("downloads", "downloads"), opened)
    }

    @Test
    fun `the last row can be scrolled clear of the strip`() {
        show(RECENTS_STATE.copy(queue = QUEUE))

        composeRule.onNodeWithTag(RECENTS_LIST_TAG).performScrollToNode(hasText("Witch Hat Atelier"))
        composeRule.onNodeWithTag(RECENTS_LIST_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy ->
            assertTrue(scrollBy(0f, 10_000f))
        }

        composeRule.waitForIdle()

        val row = composeRule.onNodeWithText("Witch Hat Atelier").fetchSemanticsNode().boundsInRoot
        val strip = composeRule.onNodeWithTag(RECENTS_QUEUE_TAG).fetchSemanticsNode().boundsInRoot

        assert(row.bottom <= strip.top) { "The row ends at ${row.bottom}, under the strip at ${strip.top}" }
    }

    @Test
    fun `without a queue there is no strip`() {
        show()

        composeRule.onNodeWithTag(RECENTS_QUEUE_TAG).assertDoesNotExist()
    }

    @Test
    fun `the tip goes for good when it is dismissed`() {
        show(RECENTS_STATE.copy(isSwipeTipPending = true))

        composeRule.onNode(hasTestTag(RECENTS_SWIPE_TIP_TAG)).assertExists()
        composeRule.onNodeWithContentDescription("Dismiss").performClick()

        assertEquals(listOf<RecentsEvent>(RecentsEvent.SwipeTipDismissed), events)
    }

    @Test
    fun `the updating snackbar shows once and its Cancel stops the update`() {
        show(RECENTS_STATE.copy(libraryUpdateNotice = RecentsLibraryNotice.STARTED))

        composeRule.onNodeWithText("Updating library").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        assertEquals(
            setOf(RecentsEvent.LibraryUpdateNoticeShown, RecentsEvent.LibraryUpdateCancelled),
            events.toSet(),
        )
    }

    @Test
    fun `an empty list that has more reads on`() {
        show(RecentsUiState(today = TODAY, isLoading = false, hasMore = true, query = "zzz", readLimit = 200))
        composeRule.waitForIdle()

        assertEquals(listOf<RecentsEvent>(RecentsEvent.LoadMore), events)
    }

    private fun has(action: SemanticsPropertyKey<*>) = SemanticsMatcher.keyIsDefined(action)

    // A finger that moves slowly and stops, so the list does not fly on when it lifts.
    private fun dragList(distance: Float) {
        composeRule.onNodeWithTag(RECENTS_LIST_TAG).performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(delta = Offset(x = 0f, y = distance / DRAG_STEPS), delayMillis = 32) }
            advanceEventTime(200)
            up()
        }

        composeRule.waitForIdle()
    }

    private fun show(state: RecentsUiState = RECENTS_STATE) {
        val links =
            RecentsLinks(
                onWork = { work -> opened += work.title },
                onChapter = { work, path -> opened += work.title + path },
                onUpcoming = { opened += "upcoming" },
                onHistory = { opened += "history" },
                onDownloads = { opened += "downloads" },
            )

        composeRule.setRecentsContent {
            RecentsContent(state = state, onEvent = { event -> events += event }, links = links)
        }
    }

    private companion object {
        const val DRAG_STEPS = 40
    }
}
