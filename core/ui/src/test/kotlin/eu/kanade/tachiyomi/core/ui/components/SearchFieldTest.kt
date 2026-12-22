package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.R
import org.junit.Assert.assertEquals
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
class SearchFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val resources = RuntimeEnvironment.getApplication().resources
    private val clearDescription = resources.getString(R.string.ui_clear_search)

    @Test
    fun `the clear action is described and clears the query`() {
        var query by mutableStateOf("initial")

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = resources.getString(R.string.ui_search),
                    modifier = Modifier.width(320.dp),
                )
            }
        }

        composeRule.onNodeWithContentDescription(clearDescription).performClick()
        composeRule.runOnIdle {
            assertEquals("", query)
        }

        composeRule.onNodeWithContentDescription(clearDescription).assertDoesNotExist()
    }

    @Test
    fun `typing updates the query`() {
        var query by mutableStateOf("")

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = resources.getString(R.string.ui_search),
                )
            }
        }

        composeRule.onNode(hasSetTextAction()).performTextInput("Blue Period")
        composeRule.runOnIdle {
            assertEquals("Blue Period", query)
        }

        composeRule.onNodeWithContentDescription(clearDescription).assertExists()
    }

    @Test
    fun `the clear action is at least 48 dp`() {
        var query by mutableStateOf("initial")

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = resources.getString(R.string.ui_search),
                )
            }
        }

        composeRule
            .onNodeWithContentDescription(clearDescription)
            .assertTouchHeightIsEqualTo(48.dp)
            .assertTouchWidthIsEqualTo(48.dp)
    }
}
