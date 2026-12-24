package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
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
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class TachiLargeScaffoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a page's title starts where the tabs' titles do`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiLargeScaffold(title = "Settings", navigationIcon = {}) { padding ->
                    Text(
                        "First row",
                        modifier = Modifier.padding(padding).size(width = 200.dp, height = 48.dp).testTag("first"),
                    )
                }
            }
        }

        val title = composeRule.onNodeWithText("Settings").getBoundsInRoot()
        val first = composeRule.onNodeWithTag("first").getBoundsInRoot()

        assertEquals(108f, title.top.value, 0.5f)
        assertEquals((title.bottom + 12.dp).value, first.top.value, 0.5f)
    }

    @Test
    fun `a page that fits keeps its big title when dragged up`() {
        setPage(rows = 3)

        composeRule.onNodeWithTag(PAGE).performTouchInput { swipeUp() }

        assertTitleAtRest()
    }

    @Test
    fun `a page longer than the screen folds its title, and unfolds it back at the top`() {
        setPage(rows = 40)

        composeRule.onNodeWithTag(PAGE).performTouchInput { swipeUp() }

        // Folded, the title is the one in the toolbar.
        composeRule.onNodeWithText("Row 0").assertIsNotDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Settings")[0].getBoundsInRoot().bottom <= 56.dp)

        repeat(3) { composeRule.onNodeWithTag(PAGE).performTouchInput { swipeDown() } }

        assertTitleAtRest()
    }

    private fun assertTitleAtRest() {
        val title =
            composeRule
                .onNodeWithText("Settings")
                .getBoundsInRoot()

        assertEquals(108f, title.top.value, 0.5f)
    }

    private fun setPage(rows: Int) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiLargeScaffold(title = "Settings", navigationIcon = {}) { padding ->
                    LazyColumn(modifier = Modifier.fillMaxSize().testTag(PAGE), contentPadding = padding) {
                        items(rows) { row -> Text("Row $row", modifier = Modifier.height(48.dp)) }
                    }
                }
            }
        }
    }

    private companion object {
        const val PAGE = "page"
    }
}
