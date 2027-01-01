package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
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

        composeRule.onNodeWithText("Reading").performTouchInput { longClick() }

        assertTrue(events.none { event -> event is LibraryEvent.UpdateEvent })
    }

    @Test
    fun `a long press on a header updates that section by the name it shows`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNode(hasText("Reading") and isHeading()).performTouchInput { longClick() }
        composeRule.onNode(hasText("Default") and isHeading()).performTouchInput { longClick() }

        assertEquals(
            listOf(
                LibraryEvent.SectionUpdateRequested(section = reading, name = "Reading"),
                LibraryEvent.SectionUpdateRequested(section = LibraryGroupKey.Category(null), name = "Default"),
            ),
            events,
        )
    }

    @Test
    fun `a lone section updates with a long press too`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded.copy(sections = loaded.sections.take(1)), onEvent = { events += it })
        composeRule.onNode(hasText("Reading") and isHeading()).performTouchInput { longClick() }

        assertEquals(listOf(LibraryEvent.SectionUpdateRequested(section = reading, name = "Reading")), events)
    }

    @Test
    fun `an update that already waits says so`() {
        show(loaded.copy(notice = LibraryNotice.UpdateQueued(id = 1L, name = null)))

        composeRule.onNodeWithText("The library update is already in queue").assertExists()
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
