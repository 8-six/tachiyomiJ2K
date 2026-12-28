package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SheetSceneTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sheet = MigrationRoute(sourceId = 1L, path = "/frieren")

    @Test
    fun `the page stays under a sheet and is there when it closes`() {
        val backStack = mutableStateListOf<NavKey>(HistoryRoute)

        show(backStack)
        composeRule.runOnUiThread { backStack.add(sheet) }

        composeRule.onNodeWithText("page").assertIsDisplayed()
        composeRule.onNodeWithText("sheet").assertIsDisplayed()

        composeRule.runOnUiThread { backStack.removeAt(backStack.lastIndex) }

        composeRule.onNodeWithText("page").assertIsDisplayed()
        composeRule.onNodeWithText("sheet").assertDoesNotExist()
    }

    @Test
    fun `the page a sheet leads to takes the place of both`() {
        val backStack = mutableStateListOf<NavKey>(HistoryRoute, sheet)

        show(backStack)
        composeRule.runOnUiThread {
            backStack.clear()
            backStack.add(UpcomingRoute)
        }

        composeRule.onNodeWithText("next").assertIsDisplayed()
        composeRule.onNodeWithText("page").assertDoesNotExist()
        composeRule.onNodeWithText("sheet").assertDoesNotExist()
    }

    private fun show(backStack: MutableList<NavKey>) {
        val motion = PageMotionState()

        composeRule.setContent {
            NavDisplay(
                backStack = backStack,
                onBack = {},
                sceneStrategies = listOf(SheetSceneStrategy(), SinglePaneSceneStrategy()),
                entryDecorators = tachiEntryDecorators(motion = motion, tabs = rememberKeptTabs()),
                entryProvider =
                    entryProvider {
                        entry<HistoryRoute> { Text(text = "page") }
                        entry<UpcomingRoute> { Text(text = "next") }
                        entry<MigrationRoute>(metadata = SheetMetadata) { Text(text = "sheet") }
                    },
            )
        }
    }
}
