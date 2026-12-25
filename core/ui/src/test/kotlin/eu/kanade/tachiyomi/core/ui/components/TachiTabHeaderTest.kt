package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val CardHeight = 48.dp

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class TachiTabHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the title keeps J2K's distances and the card the margin of the list`() {
        show()

        assertDistances(titleTop = 108.dp)
    }

    @Test
    @Config(qualifiers = "w800dp-h400dp-xhdpi")
    fun `a short window starts the title under the toolbar, as J2K does`() {
        show()

        assertDistances(titleTop = 68.dp)
    }

    // Under the title: its 12 dp, then the card frame's 4 dp. At the sides it stands over the cards of the list.
    private fun assertDistances(titleTop: Dp) {
        val title = composeRule.onNodeWithText("Library").getBoundsInRoot()
        val card = composeRule.onNodeWithTag("card").getBoundsInRoot()

        assertEquals(titleTop.value, title.top.value, 0.5f)
        assertEquals((title.bottom + 16.dp).value, card.top.value, 0.5f)
        assertEquals(16f, card.left.value, 0.5f)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiTabHeader(
                    title = "Library",
                    scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
                ) { place ->
                    TachiSearchCard(modifier = place.height(CardHeight).testTag("card")) { Text("Search") }
                }
            }
        }
    }
}
