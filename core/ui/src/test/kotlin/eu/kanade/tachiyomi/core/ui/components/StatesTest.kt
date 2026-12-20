package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
