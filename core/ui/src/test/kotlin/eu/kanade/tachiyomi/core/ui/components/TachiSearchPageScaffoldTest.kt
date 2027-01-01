package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiSearchPageScaffoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the actions stand beside the big title and end beside the way back`() {
        show()

        assertTrue("under the toolbar at rest", centerOf(ACTION) > centerOf(BACK))

        composeRule.onNodeWithTag(LIST).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        assertEquals(centerOf(BACK), centerOf(ACTION), 1f)
    }

    private fun centerOf(tag: String): Float {
        val bounds = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

        return (bounds.top.value + bounds.bottom.value) / 2
    }

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiSearchPageScaffold(
                    title = "Title",
                    navigationIcon = { Box(modifier = Modifier.size(48.dp).testTag(BACK)) },
                    card = { place -> Box(modifier = place.size(48.dp)) },
                    actions = { Box(modifier = Modifier.size(48.dp).testTag(ACTION)) },
                ) { padding ->
                    LazyColumn(modifier = Modifier.padding(padding).fillMaxSize().testTag(LIST)) {
                        items(100) { row -> Text("Row $row") }
                    }
                }
            }
        }
    }

    private companion object {
        const val LIST = "list"
        const val BACK = "back"
        const val ACTION = "action"
    }
}
