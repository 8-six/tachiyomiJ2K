package eu.kanade.tachiyomi.ui.main.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.ui.main.MainContent
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class BottomBarIconsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the tabs keep their icons when the novels tab joins them`() {
        var isNovelAvailable by mutableStateOf(false)
        var round by mutableIntStateOf(0)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                key(round) {
                    MainContent(
                        state = MainUiState(isNovelAvailable = isNovelAvailable),
                        destination = MainDestination.LIBRARY,
                        onEvent = {},
                        onDestinationSelect = {},
                    ) {}
                }
            }
        }

        isNovelAvailable = true
        composeRule.waitForIdle()
        val joined = bar()

        round++
        composeRule.waitForIdle()

        assertTrue("the bar is the one drawn from the start", joined == bar())
    }

    private fun bar(): List<Int> {
        val map = composeRule.onNodeWithTag(BOTTOM_NAV_TAG).captureToImage().toPixelMap()

        return (0 until map.width).flatMap { x -> (0 until map.height).map { y -> map[x, y].hashCode() } }
    }
}
