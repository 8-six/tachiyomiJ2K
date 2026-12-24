package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterDownload
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EntrySelectionContentTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val downloaded = EntryChapterDownload(EntryDownloadStatus.DOWNLOADED)
    private val notDownloaded = EntryChapterDownload(EntryDownloadStatus.NOT_DOWNLOADED)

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
        composeRule
            .onNodeWithContentDescription("Export as EPUB")
            .assertTouchWidthIsEqualTo(48.dp)
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()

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

        composeRule.onNodeWithContentDescription("Export as EPUB").assertDoesNotExist()

        state = novelSelecting.copy(selection = EntrySelection(paths = setOf("/3"), anchor = "/3"))
        composeRule.onNodeWithContentDescription("Export as EPUB").assertDoesNotExist()

        state = novelSelecting.copy(isExportingEpub = true)
        composeRule.onNodeWithContentDescription("Export as EPUB").assertDoesNotExist()

        state = novelSelecting
        composeRule.onNodeWithContentDescription("Export as EPUB").assertExists()
    }

    @Test
    fun backEndsTheSelection() {
        val events = mutableListOf<EntrySelectionEvent>()

        show(selecting, actions = EntryActions(onSelectionEvent = { events += it }))
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertEquals(listOf(EntrySelectionEvent.Cleared), events)
    }

    @Test
    fun theArrowEndsTheSelectionBeforeItLeavesThePage() {
        val events = mutableListOf<EntrySelectionEvent>()
        var backs = 0

        show(selecting, actions = EntryActions(onBack = { backs++ }, onSelectionEvent = { events += it }))
        composeRule.onNodeWithContentDescription("Back").performClick()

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
        repeat(FLINGS) { composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performTouchInput { swipeUp() } }

        val row = composeRule.onNodeWithText("Chapter 30").getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithText("1 selected").getUnclippedBoundsInRoot()

        assertTrue(row.bottom < bar.top)
    }

    @Test
    fun theToolbarOffersWhatChangesThePicksAndAsksBeforeDeleting() {
        val actions = mutableListOf<EntryBulkAction>()

        show(selecting, actions = EntryActions(onBulkAction = { actions += it }))
        composeRule.onNodeWithContentDescription("Mark as unread").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Mark previous as read").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Mark as read").performClick()
        composeRule.onNodeWithText("Bookmark").performClick()
        composeRule.onNodeWithContentDescription("Remove bookmark").performClick()
        composeRule.onNodeWithText("Download").performClick()
        composeRule.onNodeWithContentDescription("Delete downloads").performClick()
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
    }
}
