package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TEXT = "Sheet content"
private const val FRAME = 16L

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SheetMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isShown by mutableStateOf(true)

    @Test
    fun `a sheet comes over a fifth of the screen and is there within j2k's time`() {
        composeRule.mainClock.autoAdvance = false
        showSheet()

        val tops = mutableListOf<Float>()

        repeat(times = 40) {
            composeRule.mainClock.advanceTimeBy(FRAME)
            top()?.let(tops::add)
        }

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        val rest = checkNotNull(top())

        assertEquals(rest, tops.last(), 1f)
        assertTrue("$tops", tops.max() - rest in 20f..161f)
    }

    private fun top(): Float? =
        composeRule
            .onAllNodesWithText(TEXT)
            .fetchSemanticsNodes()
            .map { node -> node.boundsInRoot.top }
            .firstOrNull()

    private fun showSheet() {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                if (isShown) {
                    TachiModalBottomSheet(onDismissRequest = { isShown = false }) {
                        Text(text = TEXT, modifier = Modifier.fillMaxWidth().height(300.dp))
                    }
                }
            }
        }
    }
}
