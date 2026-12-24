package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.components.MERGED_SOURCE_HANDLE_TAG
import eu.kanade.tachiyomi.feature.manga.state.MergedSourceRow
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesEvent
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 0.85f)
class MergedSourcesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val first = WorkKey(sourceId = 1L, path = "/a")
    private val second = WorkKey(sourceId = 2L, path = "/b")

    @Test
    fun `the menu of a source changes what it does in the merge`() {
        val events = mutableListOf<MergedSourcesEvent>()

        show(state(), onEvent = events::add)
        openMenu("Comick")
        composeRule.onNodeWithText("Use details from here").performClick()
        openMenu("Comick")
        composeRule.onNodeWithText("Get new chapters").performClick()
        openMenu("MangaDex")
        // It gives the details already.
        composeRule.onNodeWithText("Use details from here").assertDoesNotExist()
        composeRule.onNodeWithText("Stop new chapters").performClick()
        openMenu("MangaDex")
        composeRule.onNodeWithText("Remove").performClick()
        composeRule.onNodeWithText("Unmerge").performClick()

        assertEquals(
            listOf(
                MergedSourcesEvent.InfoPicked(second),
                MergedSourcesEvent.UpdatesToggled(second),
                MergedSourcesEvent.UpdatesToggled(first),
                MergedSourcesEvent.RemoveAsked(first),
                MergedSourcesEvent.UnmergeAsked,
            ),
            events,
        )
    }

    @Test
    fun `a dragged source moves as it passes the next one and is saved when the finger lifts`() {
        val events = mutableListOf<MergedSourcesEvent>()

        show(state(), onEvent = events::add)

        // The row a tap opens takes its handle in.
        val handle =
            composeRule.onNodeWithTag(testTag = MERGED_SOURCE_HANDLE_TAG + second.sourceId, useUnmergedTree = true)

        handle.performTouchInput {
            down(center)
            moveBy(Offset(x = 0f, y = -viewConfiguration.touchSlop - 1f))
            moveBy(Offset(x = 0f, y = -height.toFloat()))
        }

        assertEquals(listOf(MergedSourcesEvent.Moved(key = second, by = -1)), events)

        handle.performTouchInput { up() }

        assertEquals(MergedSourcesEvent.OrderSettled, events.last())
    }

    @Test
    fun `a screen reader moves a source by its actions, and only where it can go`() {
        val events = mutableListOf<MergedSourcesEvent>()

        show(state(), onEvent = events::add)

        val actions =
            composeRule
                .onNodeWithTag(MERGED_SOURCES_TAG + second.sourceId)
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]

        assertEquals(listOf("Move up"), actions.map { action -> action.label })
        composeRule.runOnIdle { actions.single().action() }

        assertEquals(
            listOf(MergedSourcesEvent.Moved(key = second, by = -1), MergedSourcesEvent.OrderSettled),
            events,
        )
    }

    @Test
    fun `a tap opens the source's own work, and the last row the search`() {
        val opened = mutableListOf<WorkKey>()
        var searches = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MergedSourcesContent(
                    state = state(),
                    onEvent = {},
                    onAddSource = { searches++ },
                    onOpen = opened::add,
                )
            }
        }

        composeRule.onNodeWithText("Comick").performClick()
        composeRule.onNodeWithText("Add source").performClick()

        assertEquals(listOf(second), opened)
        assertEquals(1, searches)
    }

    @Test
    fun `the last source can be neither removed nor moved`() {
        show(state().copy(rows = state().rows.take(1)))

        composeRule
            .onNodeWithTag(testTag = MERGED_SOURCE_HANDLE_TAG + first.sourceId, useUnmergedTree = true)
            .assertDoesNotExist()
        composeRule.onNodeWithText("A merge keeps at least one source. Unmerge to end it.").assertExists()
        openMenu("MangaDex")
        composeRule.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun `unmerging can put every source back in the library`() {
        val events = mutableListOf<MergedSourcesEvent>()

        show(state().copy(isUnmergeAsked = true), onEvent = events::add)
        composeRule.onNodeWithText("Put the other sources in the library too").performClick()
        composeRule.onAllNodesWithText("Unmerge").onLast().performClick()

        assertEquals(listOf(MergedSourcesEvent.UnmergeConfirmed(isKeepingAll = true)), events)
    }

    @Test
    fun mergedSourcesLight() {
        capture(state())
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mergedSourcesDark() {
        capture(state(), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 1.3f)
    fun mergedSourcesFontScale() {
        capture(state())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h800dp-450dpi", fontScale = 0.85f)
    fun mergedSourcesPtBr() {
        capture(state().copy(rows = state().rows.take(1)))
    }

    private fun openMenu(source: String) {
        composeRule.onNodeWithContentDescription("Options of $source").performClick()
    }

    private fun capture(
        state: MergedSourcesUiState,
        darkTheme: Boolean = false,
    ) {
        show(state, darkTheme = darkTheme)
        composeRule.onNodeWithTag(MERGED_SOURCES_TAG).assertExists()
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: MergedSourcesUiState,
        darkTheme: Boolean = false,
        onEvent: (MergedSourcesEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface {
                    MergedSourcesContent(state = state, onEvent = onEvent)
                }
            }
        }
    }

    private fun state(): MergedSourcesUiState =
        MergedSourcesUiState(
            isLoading = false,
            rows =
                listOf(
                    MergedSourceRow(
                        key = first,
                        title = "Blue Period",
                        sourceName = "MangaDex",
                        isInfo = true,
                        hasChapterUpdates = true,
                        chapterCount = 70,
                        usedCount = 70,
                    ),
                    MergedSourceRow(
                        key = second,
                        title = "Blue Period (Official)",
                        sourceName = "Comick",
                        isInfo = false,
                        hasChapterUpdates = false,
                        chapterCount = 82,
                        usedCount = 12,
                    ),
                ),
        )
}
