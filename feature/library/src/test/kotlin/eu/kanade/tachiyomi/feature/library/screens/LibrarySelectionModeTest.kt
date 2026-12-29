package eu.kanade.tachiyomi.feature.library.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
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
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.components.LibraryMarkReadDialog
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryChange
import eu.kanade.tachiyomi.feature.library.state.LibraryContentData
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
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

    private val selecting = loaded.copy(selectedKeys = setOf(key("Frieren")), selectionAnchor = key("Frieren"))

    @Test
    fun `a long press on an entry starts the selection without opening it`() {
        val events = mutableListOf<LibraryEvent>()
        val opened = mutableListOf<WorkKey>()

        show(state = loaded.copy(grouping = LibraryGrouping.UNGROUPED), onEvent = events::add, onOpen = opened::add)
        composeRule.onNodeWithContentDescription("Dandadan", substring = true).performTouchInput { longClick() }
        composeRule.waitForIdle()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.EntrySelectionToggled(key("Dandadan"))), events)
        assertEquals(emptyList<WorkKey>(), opened)
    }

    @Test
    fun `while selecting a tap picks an entry and a long press picks the range`() {
        val events = mutableListOf<LibraryEvent>()
        val opened = mutableListOf<WorkKey>()

        show(state = selecting, onEvent = events::add, onOpen = opened::add)
        composeRule.onNodeWithContentDescription("Blue Period", substring = true).performClick()
        composeRule.onNodeWithContentDescription("Dungeon Meshi", substring = true).performTouchInput { longClick() }
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                LibraryEvent.EntrySelectionToggled(key("Blue Period")),
                LibraryEvent.EntryRangeSelected(key("Dungeon Meshi")),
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

        composeRule.onNodeWithContentDescription("Select all").performClick()
        composeRule.onNodeWithContentDescription("Invert selection").performClick()

        for (item in listOf("Download unread", "Mark as read", "Mark as unread")) {
            composeRule.onNodeWithContentDescription("More options").performClick()
            composeRule.onNodeWithText(item).performClick()

            // J2K asks before a read mark; the dialog's button repeats the menu item.
            if (item.startsWith("Mark")) composeRule.onNode(hasText(item) and hasClickAction()).performClick()
        }

        composeRule.onNodeWithContentDescription("Close selection").performClick()

        assertEquals(
            listOf(
                LibraryEvent.AllSelected,
                LibraryEvent.SelectionInverted,
                LibraryEvent.SelectionDownloaded,
                LibraryEvent.SelectionMarkedRead(isRead = true),
                LibraryEvent.SelectionMarkedRead(isRead = false),
                LibraryEvent.SelectionCleared,
            ),
            events,
        )
    }

    @Test
    fun `move to categories checks the picked works' categories and sends only the changed rows`() {
        val events = mutableListOf<LibraryEvent>()
        val content =
            LibraryContentData(
                entries =
                    listOf(
                        LibraryEntry(
                            work =
                                Work(
                                    key = key("Frieren"),
                                    title = "Frieren",
                                    kind = MediaKind.MANGA,
                                    isFavorite = true,
                                ),
                            chapters = emptyList(),
                            details = LibraryDetails(category = reading),
                        ),
                    ),
                mangaCategories = listOf(reading, planned),
            )

        show(state = selecting.copy(content = content), onEvent = events::add)
        // A click without a touch: the ripple would be drawn at a random moment of the capture.
        composeRule.onNodeWithContentDescription("Move to categories").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNode(isDialog()).captureRoboImage()
        composeRule.onNode(hasText("Reading") and isToggleable()).performClick()
        composeRule.onNode(hasText("Planned") and isToggleable()).performClick()
        composeRule.onNodeWithText("Move").performClick()

        assertEquals(
            listOf(
                LibraryEvent.SelectionCategoriesSet(
                    change =
                        LibraryCategoryChange(
                            added = setOf(CategoryKey(kind = MediaKind.MANGA, name = "Planned")),
                            removed = setOf(CategoryKey(kind = MediaKind.MANGA, name = "Reading")),
                        ),
                    movedTo = "Planned",
                ),
            ),
            events,
        )
    }

    @Test
    fun `remove always clears the downloads and can keep the works in the library`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting, onEvent = events::add)
        // A click without a touch: the ripple would be drawn at a random moment of the capture.
        composeRule.onNodeWithText("Remove").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Remove ${selecting.selectedKeys.size} series?").assertExists()
        composeRule.onNode(isDialog()).captureRoboImage()
        composeRule.onNode(hasText("Remove downloads") and isToggleable()).assertIsOn().assertIsNotEnabled()
        composeRule.onNode(hasText("Remove from library") and isToggleable()).performClick()
        composeRule
            .onNode(hasText("Remove") and hasClickAction() and hasAnyAncestor(isDialog()) and !isToggleable())
            .performClick()

        assertEquals(listOf(LibraryEvent.SelectionRemoved(isFromLibrary = false)), events)
    }

    @Test
    fun `a read mark asks first over the picked covers and cancel sends nothing`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = selecting.copy(selectedKeys = setOf(key("Frieren"), key("Dandadan"))), onEvent = events::add)
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Mark as unread").performClick()
        composeRule.onNodeWithText("Mark 2 series as unread?").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Mark 2 series as unread?").assertDoesNotExist()
        assertEquals(emptyList<LibraryEvent>(), events)
    }

    // Rendered on its own: over the screen, the overflow button's ripple would make the capture flaky.
    @OptIn(ExperimentalCoilApi::class)
    @Test
    fun `the read mark dialog stacks the picked covers`() {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(dynamicColor = false) {
                    LibraryMarkReadDialog(
                        isRead = true,
                        covers = LibraryCovers(listOf("Blue Period", "Frieren", "Dandadan").map(::entry)),
                        count = 3,
                        onConfirm = {},
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Mark 3 series as read?").assertExists()
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `migrate sends the one picked online work`() {
        val events = mutableListOf<LibraryEvent>()
        val content =
            LibraryContentData(
                entries =
                    listOf(
                        LibraryEntry(
                            work =
                                Work(
                                    key = key("Frieren"),
                                    title = "Frieren",
                                    kind = MediaKind.MANGA,
                                    isFavorite = true,
                                ),
                            chapters = emptyList(),
                            details = LibraryDetails(category = reading),
                        ),
                    ),
            )

        show(state = selecting.copy(content = content), onEvent = events::add)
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
        composeRule.onNodeWithText("Migrate").performClick()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.MigrateClicked(picks.map(::key))), events)
    }

    @Test
    fun `migrate is hidden while no picked work is in an online source`() {
        show(state = selecting.copy(selectedKeys = setOf(key("Frieren"), key("Dandadan"))))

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

    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: LibraryUiState,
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
                    LibraryContent(state = state, onEvent = onEvent, onEntryClick = onOpen, onImportClick = {})
                }
            }
        }
    }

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
