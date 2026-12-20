package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptions
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsEvent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class RecentsOptionsSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun optionsGeneral() {
        show(tab = RecentsOptionsTab.GENERAL)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun optionsHistoryDark() {
        show(tab = RecentsOptionsTab.HISTORY, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun optionsUpdates() {
        show(tab = RecentsOptionsTab.UPDATES, options = RecentsOptions(isUpdatedTimeShown = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun optionsHistoryPortuguese() {
        show(tab = RecentsOptionsTab.HISTORY)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `switches and the grouping send their options`() {
        val events = mutableListOf<RecentsOptionsEvent>()

        show(tab = RecentsOptionsTab.GENERAL, onEvent = { events += it })
        composeRule.onNodeWithText("Show reset history button").assertIsOn().performClick()
        composeRule.onNodeWithText("Show title first").assertIsOff().performClick()
        composeRule.onNodeWithText("Uniform covers").assertIsOn().performClick()
        composeRule.onNodeWithText("Show outline around covers").assertIsOn().performClick()
        composeRule.onNodeWithText("History").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("By week").assertIsSelected()
        composeRule.onNodeWithText("By day").performClick()

        assertEquals(
            listOf(
                RecentsOptionsEvent.RemoveButtonShown(false),
                RecentsOptionsEvent.TitleFirst(true),
                RecentsOptionsEvent.UniformCovers(false),
                RecentsOptionsEvent.OutlineOnCovers(false),
                RecentsOptionsEvent.HistoryGrouping(GroupType.ByDay),
            ),
            events,
        )
    }

    @Test
    fun `clearing the history asks first`() {
        val events = mutableListOf<RecentsOptionsEvent>()

        show(tab = RecentsOptionsTab.HISTORY, onEvent = { events += it })
        composeRule.onNodeWithText("Clear history").performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Clear history").performClick()
        composeRule.onNodeWithText("Clear").performClick()

        assertEquals(listOf(RecentsOptionsEvent.HistoryCleared), events)
    }

    private fun show(
        tab: RecentsOptionsTab,
        options: RecentsOptions = RecentsOptions(),
        darkTheme: Boolean = false,
        onEvent: (RecentsOptionsEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface {
                    RecentsOptionsContent(options = options, initialTab = tab, onEvent = onEvent)
                }
            }
        }
    }
}
