package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private data object FirstKey : NavKey

private data object SecondKey : NavKey

@RunWith(RobolectricTestRunner::class)
class PageMotionDisplayTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the page that leaves stays until the motion ends`() {
        val backStack = mutableStateListOf<NavKey>(FirstKey)
        val motion = PageMotionState()

        composeRule.setContent {
            NavDisplay(
                backStack = backStack,
                onBack = {},
                transitionSpec = { motion.onPush(isRoot = false) },
                entryDecorators = tachiEntryDecorators(motion),
                entryProvider =
                    entryProvider {
                        entry<FirstKey> { Text(text = "first") }
                        entry<SecondKey> { Text(text = "second") }
                    },
            )
        }

        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { backStack.add(SecondKey) }
        composeRule.mainClock.advanceTimeBy(150)

        composeRule.onNodeWithText("first").assertExists()
        composeRule.onNodeWithText("second").assertExists()

        composeRule.mainClock.advanceTimeBy(1_000)

        composeRule.onNodeWithText("first").assertDoesNotExist()
        composeRule.onNodeWithText("second").assertExists()
    }
}
