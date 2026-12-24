package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val ROW = "row"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-port-mdpi")
class EdgeFadeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a row with more to show fades at that edge only`() {
        val pixels = draw(content = 400.dp)

        assertEquals(Color.Black, pixels[0, 0])
        assertEquals(Color.Black, pixels[pixels.width / 2, 0])
        assertTrue("the edge is ${pixels[pixels.width - 1, 0]}", pixels[pixels.width - 1, 0].red > 0.9f)
    }

    @Test
    fun `a row that fits is drawn whole`() {
        val pixels = draw(content = 200.dp)

        assertEquals(Color.Black, pixels[0, 0])
        assertEquals(Color.Black, pixels[pixels.width - 1, 0])
    }

    private fun draw(content: Dp): PixelMap {
        composeRule.setContent {
            val scroll = rememberScrollState()

            Box(modifier = Modifier.testTag(ROW).width(200.dp).background(Color.White)) {
                Row(modifier = Modifier.fadesAtEdges(scroll).horizontalScroll(scroll)) {
                    Box(modifier = Modifier.width(content).height(10.dp).background(Color.Black))
                }
            }
        }

        return composeRule.onNodeWithTag(ROW).captureToImage().toPixelMap()
    }
}
