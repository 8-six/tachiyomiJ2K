package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.TACHI_SMALL_TITLE_TAG
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_LARGE_TITLE_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FRAMES = 30

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class LibrarySearchBackTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `leaving the search brings the large title back without passing by the small one`() {
        val entries =
            (1..3).map { index ->
                LibraryEntryItem(
                    id = index.toLong(),
                    key = WorkKey(sourceId = 1L, path = "/$index"),
                    title = "Work $index",
                    kind = MediaKind.MANGA,
                )
            }

        val state =
            LibraryUiState(
                isLoading = false,
                sections = listOf(LibrarySection(key = LibraryGroupKey.All, entries = entries)),
            )

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LibraryContent(state = state, onEvent = {}, onEntryClick = {}, onImportClick = {})
            }
        }

        composeRule.onNodeWithText("Search title, tags, source").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        val framesWithSmallTitle =
            (0 until FRAMES).filter {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.onAllNodesWithTag(TACHI_SMALL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty()
            }

        assertEquals(emptyList<Int>(), framesWithSmallTitle)
        composeRule.onNodeWithTag(LIBRARY_LARGE_TITLE_TAG).assertExists()
    }
}
