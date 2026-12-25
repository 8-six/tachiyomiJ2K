package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageMotionDisplayTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the page that leaves stays until the motion ends`() {
        val backStack = mutableStateListOf<NavKey>(HistoryRoute)
        val motion = PageMotionState()

        composeRule.setContent {
            NavDisplay(
                backStack = backStack,
                onBack = {},
                transitionSpec = { motion.onPush(isRoot = false) },
                entryDecorators = tachiEntryDecorators(motion = motion, tabs = rememberKeptTabs()),
                entryProvider =
                    entryProvider {
                        entry<HistoryRoute> { Text(text = "first") }
                        entry<UpdatesRoute> { Text(text = "second") }
                    },
            )
        }

        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { backStack.add(UpdatesRoute) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(150)

        composeRule.onNodeWithText("first").assertExists()
        composeRule.onNodeWithText("second").assertExists()

        composeRule.mainClock.advanceTimeBy(1_000)

        composeRule.onNodeWithText("first").assertDoesNotExist()
        composeRule.onNodeWithText("second").assertExists()
    }

    @Test
    fun `a page moves in its drawing alone, so nothing on it gets a new place`() {
        val backStack = mutableStateListOf<NavKey>(HistoryRoute)
        val motion = PageMotionState()

        composeRule.setContent {
            NavDisplay(
                backStack = backStack,
                onBack = {},
                modifier = Modifier.fillMaxSize().background(Color.White),
                transitionSpec = { motion.onPush(isRoot = false) },
                entryDecorators = tachiEntryDecorators(motion = motion, tabs = rememberKeptTabs()),
                entryProvider =
                    entryProvider {
                        entry<HistoryRoute> { Text(text = "first") }
                        entry<UpdatesRoute> {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) { Text(text = "second") }
                        }
                    },
            )
        }

        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { backStack.add(UpdatesRoute) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(FADE_OUT_MILLIS.toLong())

        val places = mutableSetOf<Offset>()
        val edges = mutableListOf<Boolean>()

        repeat(FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            val pixels = composeRule.onRoot().captureToImage().toPixelMap()

            places += composeRule.onNodeWithText("second").fetchSemanticsNode().positionInRoot
            edges += pixels[0, pixels.height / 2] == Color.White &&
                pixels[pixels.width / 2, pixels.height / 2] != Color.White
        }

        assertEquals(setOf(Offset.Zero), places)
        assertTrue("$edges", edges.any { isAside -> isAside })
        assertFalse("$edges", edges.last())
    }

    @Test
    fun `routes with one content key swap inside one page`() {
        val backStack = mutableStateListOf<NavKey>(HistoryRoute)
        val motion = PageMotionState()
        var pages = 0
        val page: @Composable (NavKey) -> Unit = { route ->
            val id = remember { ++pages }

            Text(text = "page $id shows $route")
        }

        composeRule.setContent {
            NavDisplay(
                backStack = backStack,
                onBack = {},
                transitionSpec = { motion.onPush(isRoot = true) },
                entryDecorators = tachiEntryDecorators(motion = motion, tabs = rememberKeptTabs()),
                entryProvider =
                    entryProvider {
                        entry<HistoryRoute>(clazzContentKey = { "recents" }, content = page)
                        entry<UpdatesRoute>(clazzContentKey = { "recents" }, content = page)
                    },
            )
        }

        composeRule.onNodeWithText("page 1 shows $HistoryRoute").assertExists()
        composeRule.runOnUiThread { backStack[0] = UpdatesRoute }

        composeRule.onNodeWithText("page 1 shows $UpdatesRoute").assertExists()
    }

    private companion object {
        const val FRAMES = 20
    }
}
