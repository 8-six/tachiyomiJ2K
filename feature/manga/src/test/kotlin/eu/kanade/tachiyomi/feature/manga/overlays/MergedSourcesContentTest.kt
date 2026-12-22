package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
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
    fun buttonsSendTheirEvents() {
        val events = mutableListOf<MergedSourcesEvent>()

        show(state(), onEvent = events::add)
        composeRule.onNodeWithContentDescription("Move Comick up").performClick()
        composeRule.onNodeWithContentDescription("Remove MangaDex").performClick()
        composeRule.onNodeWithText("Unmerge").performClick()

        assertEquals(
            listOf(
                MergedSourcesEvent.Moved(key = second, isUp = true),
                MergedSourcesEvent.RemoveAsked(first),
                MergedSourcesEvent.UnmergeAsked,
            ),
            events,
        )
        composeRule.onNodeWithContentDescription("Move MangaDex up").assertIsNotEnabled()
    }

    @Test
    fun addSourceOpensTheMergeSearch() {
        var opened = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MergedSourcesContent(state = state(), onEvent = {}, onAddSource = { opened++ })
            }
        }

        composeRule.onNodeWithText("Add source").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun theLastMemberCannotBeRemoved() {
        show(state().copy(rows = state().rows.take(1)))

        composeRule.onNodeWithContentDescription("Remove MangaDex").assertIsNotEnabled()
        composeRule.onNodeWithText("A merge keeps at least one source. Unmerge to end it.").assertExists()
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
                    ),
                    MergedSourceRow(
                        key = second,
                        title = "Blue Period (Official)",
                        sourceName = "Comick",
                        isInfo = false,
                        hasChapterUpdates = false,
                    ),
                ),
        )
}
