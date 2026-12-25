package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import eu.kanade.tachiyomi.core.ui.cover.LocalSharedCoverPage
import eu.kanade.tachiyomi.core.ui.cover.SharedCoverPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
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
    fun `a page tells its parts how much of it shows`() {
        val backStack = mutableStateListOf<NavKey>(HistoryRoute)
        val motion = PageMotionState()
        var first: SharedCoverPage? = null

        composeRule.setContent {
            NavDisplay(
                backStack = backStack,
                onBack = {},
                transitionSpec = { motion.onPush(isRoot = false) },
                entryDecorators = tachiEntryDecorators(motion = motion, tabs = rememberKeptTabs()),
                entryProvider =
                    entryProvider {
                        entry<HistoryRoute> { first = LocalSharedCoverPage.current }
                        entry<UpdatesRoute> { Text(text = "second") }
                    },
            )
        }

        composeRule.waitForIdle()
        val page = checkNotNull(first)

        assertEquals(1f, page.opacity())

        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { backStack.add(UpdatesRoute) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(150)

        assertTrue(page.opacity() < 1f)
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
}
