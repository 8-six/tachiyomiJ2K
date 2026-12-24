package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiLargeScaffoldFoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a page that fits keeps its large title`() {
        val (before, after) = swipeUp(rows = 2)

        assertEquals(before, after, 0f)
    }

    @Test
    fun `a page that scrolls folds its title`() {
        val (before, after) = swipeUp(rows = 100)

        assertTrue("$before to $after", after < before)
    }

    @Test
    fun `the folded title sits beside the way back`() {
        swipeUp(rows = 100)
        val title = composeRule.onAllNodesWithText("Title")[0].getUnclippedBoundsInRoot()

        assertEquals(TITLE_START, title.left.value, 1f)
    }

    // The top of the list's box before and after a drag up: it rises as the bar folds.
    private fun swipeUp(rows: Int): Pair<Float, Float> {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiLargeScaffold(title = "Title", navigationIcon = {}) { padding ->
                    LazyColumn(modifier = Modifier.padding(padding).fillMaxSize().testTag(LIST)) {
                        items(rows) { row -> Text("Row $row") }
                    }
                }
            }
        }

        val list = composeRule.onNodeWithTag(LIST)
        val before = list.getUnclippedBoundsInRoot().top.value

        list.performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        return before to list.getUnclippedBoundsInRoot().top.value
    }

    private companion object {
        const val LIST = "list"
        const val TITLE_START = 56f
    }
}
