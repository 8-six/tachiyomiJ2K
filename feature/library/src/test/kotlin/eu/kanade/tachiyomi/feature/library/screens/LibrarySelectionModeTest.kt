package eu.kanade.tachiyomi.feature.library.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryActivity
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_TOP_BAR_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryChange
import eu.kanade.tachiyomi.feature.library.state.LibraryContentData
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloadAmount
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryNotice
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// The library's own menu stays in the tree, folded away over the selection.
private val actionsMenu =
    hasContentDescription("More options") and !hasAnyAncestor(hasTestTag(LIBRARY_TOP_BAR_TAG))

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibrarySelectionModeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reading = LibraryCategory(id = 4L, name = "Reading")
    private val planned = LibraryCategory(id = 5L, name = "Planned")

    private val loaded =
        LibraryUiState(
            isLoading = false,
            grouping = LibraryGrouping.CATEGORY,
            sections =
                listOf(
                    LibrarySection(
                        key = LibraryGroupKey.Category(reading),
                        title = reading.name,
                        collapseKey = "4",
                        entries = listOf("Blue Period", "Frieren", "Dandadan").map(::entry),
                    ),
                    LibrarySection(
                        key = LibraryGroupKey.Category(planned),
                        title = planned.name,
                        collapseKey = "5",
                        entries = listOf(entry("Dungeon Meshi")),
                    ),
                ),
        )

    private val selecting =
        loaded.copy(
            content = library(frieren()),
            selectedKeys = setOf(key("Frieren")),
            selectionAnchor = key("Frieren"),
        )

    @Test
    fun `a long press on a cover picks the work`() {
        val events = mutableListOf<LibraryEvent>()
        val opened = mutableListOf<WorkKey>()

        show(state = loaded.copy(grouping = LibraryGrouping.UNGROUPED), onEvent = events::add, onOpen = opened::add)
        composeRule.onNodeWithContentDescription("Dandadan", substring = true).performTouchInput { longClick() }
        composeRule.waitForIdle()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.EntrySelectionToggled(key("Dandadan"))), events)
        assertEquals(emptyList<WorkKey>(), opened)
    }

    @Test
    fun `picking a work leaves the grid where it was`() {
        var state by mutableStateOf(loaded)
        val cover = composeRule.onNodeWithContentDescription("Blue Period", substring = true)

        show(state = { state })

        val before = cover.getUnclippedBoundsInRoot().top

        state = selecting
        composeRule.waitForIdle()

        // The heights above the grid round to whole pixels apart, which leaves up to one of difference.
        cover.assertTopPositionInRootIsEqualTo(before)
    }

    @Test
    fun `while selecting a tap picks an entry and a long press picks the range`() {
        val events = mutableListOf<LibraryEvent>()
        val opened = mutableListOf<WorkKey>()

        show(state = selecting, onEvent = events::add, onOpen = opened::add)
        composeRule.onNodeWithContentDescription("Blue Period", substring = true).performClick()
        composeRule.onNodeWithContentDescription("Dandadan", substring = true).performTouchInput { longClick() }
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                LibraryEvent.EntrySelectionToggled(key("Blue Period")),
                LibraryEvent.EntryRangeSelected(key("Dandadan")),
            ),
            events,
        )
        assertEquals(emptyList<WorkKey>(), opened)
    }

    @Test
    fun `the bars of the selection count the picks, select, invert and mark`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting, onEvent = events::add)
        composeRule.onNodeWithText("1 selected").assertExists()
        composeRule.onRoot().captureRoboImage()

        for (item in listOf("Select all", "Invert selection")) {
            composeRule.onNodeWithContentDescription(item).performClick()
        }

        for (item in listOf("Select unread", "Select novels")) {
            composeRule.onNode(actionsMenu).performClick()
            composeRule.onNodeWithText(item).performClick()
        }

        composeRule.onNodeWithContentDescription("Mark as read").performClick()
        composeRule.onNodeWithText("Download").performClick()
        composeRule.onNodeWithText("Next 5").performClick()
        composeRule.onNodeWithContentDescription("Close selection").performClick()

        assertEquals(
            listOf(
                LibraryEvent.AllSelected,
                LibraryEvent.SelectionInverted,
                LibraryEvent.UnreadSelected,
                LibraryEvent.NovelsSelected,
                LibraryEvent.SelectionMarkedRead(isRead = true),
                LibraryEvent.SelectionDownloaded(LibraryDownloadAmount.NEXT_FIVE),
                LibraryEvent.SelectionCleared,
            ),
            events,
        )
    }

    @Test
    fun `the same buttons undo what every picked work already has`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting.copy(content = library(frieren(read = 2, downloaded = 2))), onEvent = events::add)
        composeRule.onRoot().captureRoboImage()
        composeRule.onNodeWithContentDescription("Mark as unread").performClick()
        composeRule.onNodeWithContentDescription("Delete downloads").performClick()
        composeRule.onNodeWithText("Delete the downloads of 1 series?").assertExists()
        composeRule.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(
            listOf(
                LibraryEvent.SelectionMarkedRead(isRead = false),
                LibraryEvent.SelectionRemoved(isFromLibrary = false),
            ),
            events,
        )
    }

    @Test
    fun `picks that differ find the way back in the menu`() {
        show(state = selecting.copy(content = library(frieren(read = 1, downloaded = 1))))

        composeRule.onNodeWithContentDescription("Mark as read").assertExists()
        composeRule.onNodeWithText("Download").assertExists()
        composeRule.onNode(actionsMenu).performClick()
        composeRule.onNodeWithText("Mark as unread").assertExists()
        composeRule.onNodeWithText("Delete downloads").assertExists()
    }

    @Test
    fun `move to categories checks the picked works' categories and sends only the changed rows`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting, onEvent = events::add)
        // A click without a touch: the ripple would be drawn at a random moment of the capture.
        composeRule.onNodeWithContentDescription("Move to categories").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNode(isDialog()).captureRoboImage()
        composeRule.onNode(hasText("Reading") and isToggleable()).performClick()
        composeRule.onNode(hasText("Planned") and isToggleable()).performClick()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                LibraryEvent.SelectionCategoriesSet(
                    change =
                        LibraryCategoryChange(
                            added = setOf("Planned"),
                            removed = setOf("Reading"),
                        ),
                    movedTo = "Planned",
                ),
            ),
            events,
        )
    }

    @Test
    fun `remove from library asks first and says the downloads go too`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting, onEvent = events::add)
        // Clicks without a touch: the ripple would be drawn at a random moment of the capture.
        composeRule.onNode(actionsMenu).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Remove from library").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Remove 1 series?").assertExists()
        composeRule.onNodeWithText("The downloads are deleted too.").assertExists()
        composeRule.onNode(isDialog()).captureRoboImage()
        composeRule.onNode(hasText("Remove") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf(LibraryEvent.SelectionRemoved(isFromLibrary = true)), events)
    }

    @Test
    fun `migrate sends the one picked online work`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting, onEvent = events::add)
        composeRule.onNode(actionsMenu).performClick()
        composeRule.onNodeWithText("Migrate").performClick()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.MigrateClicked(listOf(key("Frieren")))), events)
    }

    @Test
    fun `migrate sends every picked online work for the batch`() {
        val events = mutableListOf<LibraryEvent>()
        val picks = listOf("Frieren", "Dandadan")
        val content =
            LibraryContentData(
                entries =
                    picks.map { title ->
                        LibraryEntry(
                            work = Work(key = key(title), title = title, kind = MediaKind.MANGA, isFavorite = true),
                            chapters = emptyList(),
                            details = LibraryDetails(category = reading),
                        )
                    },
            )

        show(
            state = selecting.copy(content = content, selectedKeys = picks.mapTo(LinkedHashSet(), ::key)),
            onEvent = events::add,
        )
        composeRule.onNode(actionsMenu).performClick()
        composeRule.onNodeWithText("Migrate").performClick()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.MigrateClicked(picks.map(::key))), events)
    }

    @Test
    fun `migrate is hidden while no picked work is in an online source`() {
        show(state = selecting.copy(content = null))

        composeRule.onNode(actionsMenu).performClick()
        composeRule.onNodeWithText("Migrate").assertDoesNotExist()
    }

    @Test
    fun `the section circle picks the whole section`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting, onEvent = events::add)
        composeRule
            .onAllNodesWithContentDescription("Select every entry in this section", useUnmergedTree = true)[0]
            .performClick()

        assertEquals(
            listOf<LibraryEvent>(LibraryEvent.SectionSelectionToggled(LibraryGroupKey.Category(reading))),
            events,
        )
    }

    @Test
    fun `while picking, the section title picks the section`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting, onEvent = events::add)
        composeRule.onNode(hasText(reading.name) and hasClickAction()).performClick()

        assertEquals(
            listOf<LibraryEvent>(LibraryEvent.SectionSelectionToggled(LibraryGroupKey.Category(reading))),
            events,
        )
    }

    @Test
    fun `a read mark shows its snackbar and undo sends it back`() {
        val events = mutableListOf<LibraryEvent>()
        val notice = LibraryNotice.ReadMarked(id = 1L, isRead = true)

        show(state = loaded.copy(notice = notice), onEvent = events::add)
        composeRule.onNodeWithText("Marked as read").assertExists()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.NoticeUndone(notice)), events)
    }

    @Test
    fun `picked entries read in the dark theme`() {
        show(state = selecting.copy(selectedKeys = setOf(key("Frieren"), key("Dandadan"))), isDark = true)

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `picked entries at compact density`() {
        show(
            state = selecting.copy(selectedKeys = setOf(key("Frieren"), key("Dandadan"))),
            density = ThemeDensity.COMPACT,
        )

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `picked entries at spacious density`() {
        show(
            state = selecting.copy(selectedKeys = setOf(key("Frieren"), key("Dandadan"))),
            density = ThemeDensity.SPACIOUS,
        )

        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: LibraryUiState,
        onEvent: (LibraryEvent) -> Unit = {},
        onOpen: (WorkKey) -> Unit = {},
        isDark: Boolean = false,
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
    ) = show(state = { state }, onEvent = onEvent, onOpen = onOpen, isDark = isDark, density = density)

    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: () -> LibraryUiState,
        onEvent: (LibraryEvent) -> Unit = {},
        onOpen: (WorkKey) -> Unit = {},
        isDark: Boolean = false,
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = isDark, dynamicColor = false, density = density) {
                    LibraryContent(state = state(), onEvent = onEvent, onEntryClick = onOpen, onImportClick = {})
                }
            }
        }
    }

    private fun library(vararg entries: LibraryEntry): LibraryContentData =
        LibraryContentData(entries = entries.toList(), categories = listOf(reading, planned))

    // Two chapters, of which [read] and [downloaded].
    private fun frieren(
        read: Int = 0,
        downloaded: Int = 0,
    ): LibraryEntry =
        LibraryEntry(
            work = Work(key = key("Frieren"), title = "Frieren", kind = MediaKind.MANGA, isFavorite = true),
            chapters =
                List(2) { index ->
                    Chapter(
                        path = "/$index",
                        title = "Chapter $index",
                        sourceOrder = index.toLong(),
                        position = ReadingPosition.Page(0L),
                        isRead = index < read,
                        isBookmarked = false,
                    )
                },
            details = LibraryDetails(category = reading, activity = LibraryActivity(downloadedChapters = downloaded)),
        )

    private fun key(title: String): WorkKey = WorkKey(sourceId = 1L, path = "/$title")

    private fun entry(title: String): LibraryEntryItem =
        LibraryEntryItem(
            id = title.hashCode().toLong(),
            key = key(title),
            title = title,
            kind = MediaKind.MANGA,
            coverUrl = "cover://$title",
        )

    private companion object {
        const val COVER_COLOR = 0xFF3F6FB5.toInt()
    }
}
