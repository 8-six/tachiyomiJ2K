package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_SELECTION_TOOLBAR_TAG
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntrySelection
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EntrySelectionContentTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val downloaded = ChapterDownload(ChapterDownloadStatus.DOWNLOADED)
    private val notDownloaded = ChapterDownload(ChapterDownloadStatus.NOT_DOWNLOADED)

    private val loaded =
        EntryUiState(
            isLoading = false,
            title = "Blue Period",
            kind = MediaKind.MANGA,
            isFavorite = true,
            readingTarget = EntryReadingTarget(chapterPath = "/2", number = "2", isResume = true),
            chapters =
                listOf(
                    EntryChapterRow(
                        path = "/3",
                        title = "Chapter 3",
                        isRead = false,
                        position = 0,
                        isBookmarked = true,
                        download = notDownloaded,
                    ),
                    EntryChapterRow(
                        path = "/2",
                        title = "Chapter 2",
                        isRead = false,
                        position = 4,
                        download = downloaded,
                    ),
                    EntryChapterRow(
                        path = "/1",
                        title = "Chapter 1",
                        isRead = true,
                        position = 0,
                        download = downloaded,
                    ),
                ),
        )

    private val selecting = loaded.copy(selection = EntrySelection(paths = setOf("/3", "/2"), anchor = "/2"))

    private val novelSelecting = selecting.copy(title = "Omniscient Reader", kind = MediaKind.NOVEL)

    @Test
    fun aLongPressStartsTheSelection() {
        val events = mutableListOf<EntrySelectionEvent>()
        val opened = mutableListOf<String>()

        show(loaded, actions = EntryActions(onChapterClick = { opened += it }, onSelectionEvent = { events += it }))
        composeRule.onNodeWithText("Chapter 3").performTouchInput { longClick() }

        assertEquals(listOf(EntrySelectionEvent.LongPressed("/3")), events)
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun whileSelectingATapPicksTheChapterInsteadOfOpeningIt() {
        val events = mutableListOf<EntrySelectionEvent>()
        val opened = mutableListOf<String>()

        show(selecting, actions = EntryActions(onChapterClick = { opened += it }, onSelectionEvent = { events += it }))
        composeRule.onAllNodes(isSelectable()).assertCountEquals(3)
        composeRule.onAllNodes(isSelected()).assertCountEquals(2)
        composeRule.onAllNodesWithContentDescription("Chapter options").assertCountEquals(0)
        composeRule.onNodeWithText("Chapter 1").performClick()

        assertEquals(listOf(EntrySelectionEvent.Toggled("/1")), events)
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun theSelectionBarShowsTheCountAndSendsItsEvents() {
        val events = mutableListOf<EntrySelectionEvent>()

        show(selecting, actions = EntryActions(onSelectionEvent = { events += it }))
        composeRule.onNodeWithText("2 selected").assertExists()
        composeRule.onNodeWithContentDescription("Select all").performClick()
        composeRule.onNodeWithContentDescription("Invert selection").performClick()
        composeRule.onNodeWithContentDescription("Close selection").performClick()

        assertEquals(
            listOf(EntrySelectionEvent.AllSelected, EntrySelectionEvent.Inverted, EntrySelectionEvent.Cleared),
            events,
        )
    }

    @Test
    fun aNovelWithADownloadedPickOffersTheEpubExport() {
        val events = mutableListOf<EntryWorkEvent>()

        show(novelSelecting, actions = EntryActions(onWorkEvent = { events += it }))
        openMenu()
        composeRule.onNodeWithText("Export as EPUB").performClick()

        assertEquals(listOf<EntryWorkEvent>(EntryEpubEvent.Opened), events)
    }

    @Test
    fun theEpubExportHidesForMangaUndownloadedPicksAndWhileExporting() {
        var state by mutableStateOf(selecting)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(state = state, actions = EntryActions())
            }
        }

        openMenu()
        composeRule.onNodeWithText("Export as EPUB").assertDoesNotExist()

        state = novelSelecting.copy(selection = EntrySelection(paths = setOf("/3"), anchor = "/3"))
        composeRule.onNodeWithText("Export as EPUB").assertDoesNotExist()

        state = novelSelecting.copy(isExportingEpub = true)
        composeRule.onNodeWithText("Export as EPUB").assertDoesNotExist()

        state = novelSelecting
        composeRule.onNodeWithText("Export as EPUB").assertExists()
    }

    @Test
    fun backEndsTheSelection() {
        val events = mutableListOf<EntrySelectionEvent>()

        show(selecting, actions = EntryActions(onSelectionEvent = { events += it }))
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertEquals(listOf(EntrySelectionEvent.Cleared), events)
    }

    @Test
    fun theSelectionReplacesTheArrowThatLeavesThePage() {
        val events = mutableListOf<EntrySelectionEvent>()
        var backs = 0

        show(selecting, actions = EntryActions(onBack = { backs++ }, onSelectionEvent = { events += it }))
        composeRule.onNodeWithContentDescription("Back").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Close selection").performClick()

        assertEquals(listOf(EntrySelectionEvent.Cleared), events)
        assertEquals(0, backs)
    }

    @Test
    fun theLastChapterScrollsClearOfTheBar() {
        val many =
            (1..30).map { number ->
                EntryChapterRow(path = "/$number", title = "Chapter $number", isRead = false, position = 0)
            }

        show(loaded.copy(chapters = many, selection = EntrySelection(paths = setOf("/1"), anchor = "/1")))
        // The bar covers the end of the list, so the finger starts above it.
        repeat(FLINGS) {
            composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performTouchInput { swipeUp(startY = centerY) }
        }

        val row = composeRule.onNodeWithText("Chapter 30").getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag(ENTRY_SELECTION_TOOLBAR_TAG).getUnclippedBoundsInRoot()

        assertTrue(row.bottom < bar.top)
    }

    @Test
    fun theToolbarOffersWhatChangesThePicksAndAsksBeforeDeleting() {
        val actions = mutableListOf<EntryBulkAction>()

        show(selecting, actions = EntryActions(onBulkAction = { actions += it }))
        composeRule.onNodeWithContentDescription("Mark as unread").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Mark as read").performClick()
        composeRule.onNodeWithText("Bookmark").performClick()
        openMenu()
        composeRule.onNodeWithText("Remove bookmark").performClick()
        composeRule.onNodeWithText("Download").performClick()
        openMenu()
        composeRule.onNodeWithText("Delete downloads").performClick()
        composeRule.onNodeWithText("Delete the download of 1 chapter?").assertExists()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(
            listOf(
                EntryBulkAction.MARK_READ,
                EntryBulkAction.BOOKMARK,
                EntryBulkAction.REMOVE_BOOKMARK,
                EntryBulkAction.DOWNLOAD,
                EntryBulkAction.DELETE_DOWNLOAD,
            ),
            actions,
        )
    }

    @Test
    fun aCustomRangeSaysWhatToTapNextAndOffersNoActions() {
        var state by
            mutableStateOf(loaded.copy(selection = EntrySelection(rangeAction = EntryBulkAction.MARK_READ)))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) { EntryContent(state = state, actions = EntryActions()) }
        }

        composeRule.onNodeWithText("Select starting chapter").assertExists()
        composeRule.onNodeWithTag(ENTRY_SELECTION_TOOLBAR_TAG).assertDoesNotExist()

        state =
            loaded.copy(selection = EntrySelection(paths = setOf("/3"), rangeAction = EntryBulkAction.MARK_READ))

        composeRule.onNodeWithText("Select ending chapter").assertExists()
        composeRule.onNodeWithTag(ENTRY_SELECTION_TOOLBAR_TAG).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun chapterMenuPtBr() {
        captureChapterMenu()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 1.3f)
    fun chapterMenuDarkFontScale() {
        captureChapterMenu(darkTheme = true)
    }

    @Test
    fun entrySelectionOverTheBackdrop() {
        composeRule.setContent {
            EntryWithCover(
                state =
                    loaded.copy(
                        header = sampleHeader(),
                        selection = EntrySelection(paths = setOf("/3")),
                    ),
            )
        }

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entrySelectionLight() {
        show(selecting)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entrySelectionDark() {
        show(selecting, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun entrySelectionPtBr() {
        show(selecting)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun entrySelectionFontScale() {
        show(selecting.copy(selection = EntrySelection(paths = setOf("/2"), anchor = "/2")))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entrySelectionNovelLight() {
        show(novelSelecting)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entrySelectionNovelDark() {
        show(novelSelecting, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun entrySelectionNovelPtBr() {
        show(novelSelecting)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun entrySelectionNovelFontScale() {
        show(novelSelecting)
        composeRule.onRoot().captureRoboImage()
    }

    // The menu shows in a window of its own, so the whole screen is captured.
    private fun captureChapterMenu(darkTheme: Boolean = false) {
        val page = fullPage()
        val chapters = page.chapters.map { row -> row.copy(readAt = 0L) }

        show(
            page.copy(chapters = chapters, selection = EntrySelection(paths = setOf("/41"), anchor = "/41")),
            darkTheme = darkTheme,
        )
        composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performScrollToIndex(FIRST_CHAPTERS)
        openMenu()
        captureScreenRoboImage()
    }

    private fun openMenu() {
        composeRule
            .onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(ENTRY_SELECTION_TOOLBAR_TAG)))
            .onLast()
            // A touch leaves a ripple, which runs on the real clock and changes the images.
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
    }

    private fun show(
        state: EntryUiState,
        darkTheme: Boolean = false,
        actions: EntryActions = EntryActions(),
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                EntryContent(state = state, actions = actions)
            }
        }
    }

    private companion object {
        const val FLINGS = 8
        const val FIRST_CHAPTERS = 2
    }
}
