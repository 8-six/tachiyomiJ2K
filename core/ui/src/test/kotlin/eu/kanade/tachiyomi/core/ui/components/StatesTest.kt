package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class StatesTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val resources = RuntimeEnvironment.getApplication().resources

    @Test
    fun `empty state shows its text and runs the action`() {
        var isClicked = false

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                EmptyState(
                    title = "Nothing here",
                    message = "Add works to see them",
                    actionLabel = "Browse",
                    onAction = { isClicked = true },
                    icon = Icons.Default.Info,
                )
            }
        }

        composeRule.onNodeWithText("Nothing here").assertExists()
        composeRule.onNodeWithText("Add works to see them").assertExists()
        composeRule.onNodeWithText("Browse").performClick()
        assertTrue(isClicked)
    }

    @Test
    fun `the empty and error titles share the title medium weight`() {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                Column {
                    EmptyState(title = "Nothing here")
                    ErrorState(title = "Could not load")
                }
            }
        }

        listOf("Nothing here", "Could not load").forEach { title ->
            val layouts = mutableListOf<TextLayoutResult>()

            composeRule
                .onNodeWithText(title, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(layouts)) }

            val layout = layouts.single()

            assertEquals(FontWeight.Medium, layout.layoutInput.style.fontWeight)
        }
    }

    @Test
    fun `error state shows the retry label and calls retry`() {
        var isRetried = false
        val retryLabel = resources.getString(R.string.ui_retry)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                ErrorState(
                    title = "Could not load",
                    message = "Check your connection",
                    onRetry = { isRetried = true },
                )
            }
        }

        composeRule.onNodeWithText("Could not load").assertExists()
        composeRule.onNodeWithText("Check your connection").assertExists()
        composeRule.onNodeWithText(retryLabel).performClick()
        assertTrue(isRetried)
    }

    @Test
    fun `error state caps its message lines with an ellipsis`() {
        val message = (1..20).joinToString("\n") { "Source line $it" }

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                ErrorState(
                    title = "Could not load",
                    message = message,
                    messageMaxLines = 2,
                    onRetry = {},
                )
            }
        }

        val layouts = mutableListOf<TextLayoutResult>()

        composeRule
            .onNodeWithText(message, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(layouts)) }

        val layout = layouts.single()

        assertEquals(2, layout.lineCount)
        assertTrue(layout.isLineEllipsized(1))
    }

    @Test
    fun `loading state exposes the loading label as content description`() {
        val loadingLabel = resources.getString(R.string.ui_loading)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                LoadingState()
            }
        }

        composeRule.onNodeWithContentDescription(loadingLabel).assertExists()
    }

    @Test
    fun `a custom loading label is announced`() {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                LoadingState(label = "Fetching chapters")
            }
        }

        composeRule.onNodeWithContentDescription("Fetching chapters").assertExists()
    }

    @Test
    fun `loading label resource matches the J2K copy`() {
        assertEquals("Loading…", resources.getString(R.string.ui_loading))
    }
}
