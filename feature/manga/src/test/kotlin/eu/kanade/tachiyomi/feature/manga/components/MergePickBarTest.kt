package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.state.MergePickUiState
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
class MergePickBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val done = mutableListOf<String>()
    private val picked = MergePickUiState(picked = listOf(1L, 2L).map { id -> WorkKey(sourceId = id, path = "/$id") })

    @Test
    fun `without picks it says what to do and closing leaves`() {
        composeRule.setContent { TachiTheme(dynamicColor = false) { Bar(MergePickUiState()) } }

        composeRule.onNodeWithText("Tap the entries to merge").assertExists()
        composeRule.onNodeWithText("Merge").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cancel").performClick()

        assertEquals(listOf("leave"), done)
    }

    @Test
    fun `the picks merge together, and closing drops them first`() {
        composeRule.setContent { TachiTheme(dynamicColor = false) { Bar(picked) } }

        composeRule.onNodeWithText("2 selected").assertExists()
        composeRule.onNodeWithText("Merge").performClick()
        composeRule.onNodeWithContentDescription("Close selection").performClick()

        assertEquals(listOf("merge", "clear"), done)
    }

    @Test
    fun mergePickBar() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Column {
                    Bar(MergePickUiState())
                    Bar(picked)
                }
            }
        }

        composeRule.onRoot().captureRoboImage()
    }

    @Composable
    private fun Bar(state: MergePickUiState) {
        MergePickBar(
            state = state,
            onMerge = { done += "merge" },
            onClear = { done += "clear" },
            onLeave = { done += "leave" },
        )
    }
}
