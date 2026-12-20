package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryNotice
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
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
class LibraryUpdateTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reading = LibraryGroupKey.Category(LibraryCategory(id = 4L, name = "Reading"))

    private val loaded =
        LibraryUiState(
            isLoading = false,
            display = LibraryDisplaySettings(isCategoryUpdateButtonHidden = false),
            sections =
                listOf(
                    LibrarySection(
                        key = reading,
                        title = "Reading",
                        collapseKey = "4",
                        entries = listOf(entry("Frieren")),
                    ),
                    LibrarySection(
                        key = LibraryGroupKey.Category(null),
                        collapseKey = "0",
                        entries = listOf(entry("Dungeon Meshi")),
                    ),
                ),
        )

    @Test
    fun `pulling the library down asks for an update once`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertEquals(1, events.count { event -> event == LibraryEvent.UpdateRequested })
    }

    @Test
    fun `the pull does nothing while works are picked`() {
        val events = mutableListOf<LibraryEvent>()
        val picked = loaded.copy(selectedKeys = setOf(WorkKey(sourceId = 1L, path = "/Frieren")))

        show(picked, onEvent = { events += it })
        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertTrue(LibraryEvent.UpdateRequested !in events)
        composeRule.onNodeWithContentDescription("Update Reading").assertDoesNotExist()
    }

    @Test
    fun `a header's refresh updates that section by the name it shows`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Update Reading").performClick()
        composeRule.onNodeWithContentDescription("Update Default").performClick()

        assertEquals(
            listOf(
                LibraryEvent.SectionUpdateRequested(section = reading, name = "Reading"),
                LibraryEvent.SectionUpdateRequested(section = LibraryGroupKey.Category(null), name = "Default"),
            ),
            events,
        )
    }

    @Test
    fun `the refresh buttons are hidden by default`() {
        show(loaded.copy(display = LibraryDisplaySettings()))

        composeRule.onNodeWithContentDescription("Update Reading").assertDoesNotExist()
    }

    @Test
    fun `a lone section has no refresh button`() {
        show(loaded.copy(sections = loaded.sections.take(1)))

        composeRule.onNodeWithContentDescription("Update Reading").assertDoesNotExist()
    }

    @Test
    fun `the update snackbar names the category and cancel stops the update`() {
        val events = mutableListOf<LibraryEvent>()
        val notice = LibraryNotice.UpdateStarted(id = 1L, name = "Reading", isQueued = true)

        show(loaded.copy(notice = notice), onEvent = { events += it })
        composeRule.onNodeWithText("Updating Reading").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.NoticeUndone(notice)), events)
    }

    @Test
    fun `an update that already waits says so without cancel`() {
        show(loaded.copy(notice = LibraryNotice.UpdateStarted(id = 1L, name = null, isQueued = false)))

        composeRule.onNodeWithText("The library update is already in queue").assertExists()
        composeRule.onNodeWithText("Cancel").assertDoesNotExist()
    }

    @Test
    fun libraryPulling() {
        show(loaded)
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput {
            down(topCenter)
            moveBy(Offset(x = 0f, y = PULL_DISTANCE))
        }

        composeRule.mainClock.advanceTimeBy(FRAME_MILLIS)

        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: LibraryUiState,
        onEvent: (LibraryEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LibraryContent(state = state, onEvent = onEvent, onEntryClick = {}, onImportClick = {})
            }
        }
    }

    private fun entry(title: String): LibraryEntryItem =
        LibraryEntryItem(
            id = title.hashCode().toLong(),
            key = WorkKey(sourceId = 1L, path = "/$title"),
            title = title,
            kind = MediaKind.MANGA,
        )

    private companion object {
        // Past the pull's threshold once its drag damping halves the distance.
        const val PULL_DISTANCE = 400f
        const val FRAME_MILLIS = 100L
    }
}
