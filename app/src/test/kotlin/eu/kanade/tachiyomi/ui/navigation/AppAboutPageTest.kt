package eu.kanade.tachiyomi.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.NavBackStack
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.more.state.AboutInfo
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.reduce
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import eu.kanade.tachiyomi.feature.more.R as MoreR
import eu.kanade.tachiyomi.feature.settings.R as SettingsR
import eu.kanade.tachiyomi.feature.tracking.R as TrackingR

/** The About page as the app composes it: the rows of :feature:more around the update settings of :feature:settings. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class AppAboutPageTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `about light`() = capture()

    @Test
    fun `about dark`() = capture(isDark = true)

    @Test
    fun `about font scale 1_3`() = capture(fontScale = 1.3f)

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `about portuguese`() = capture()

    @Test
    @Config(qualifiers = "w452dp-h420dp-450dpi", fontScale = 0.85f)
    fun `about opens at its top without a search hit`() {
        show()

        composeRule.onNodeWithText(string(MoreR.string.about_whats_new)).assertIsDisplayed()
        composeRule.onNodeWithText(string(SettingsR.string.check_for_beta_releases)).assertIsNotDisplayed()
    }

    @Test
    @Config(qualifiers = "w452dp-h420dp-450dpi", fontScale = 0.85f)
    fun `a search hit scrolls to its update row`() {
        val title = string(SettingsR.string.check_for_beta_releases)
        val graph = graphWithSettings()

        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

            TachiTheme(dynamicColor = false) {
                TachiNavDisplay(graph = graph, state = state, onEvent = { event -> state = state.reduce(event) })
            }
        }

        composeRule.openSettingsFromBrowse()
        composeRule.onNodeWithText(string(SettingsR.string.search_settings)).performClick()
        composeRule.onNode(hasSetTextAction() and isFocused()).performTextInput(title)
        composeRule.onNode(hasText(title) and !hasSetTextAction()).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(MoreR.string.about_check_updates)).assertExists()
        composeRule.onNodeWithText(title).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `the settings search lists the tracker details rows`() {
        val title = string(TrackingR.string.auto_sync_tracker_details_on_refresh)
        val graph = graphWithSettings()

        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

            TachiTheme(dynamicColor = false) {
                TachiNavDisplay(graph = graph, state = state, onEvent = { event -> state = state.reduce(event) })
            }
        }

        composeRule.openSettingsFromBrowse()
        composeRule.onNodeWithText(string(SettingsR.string.search_settings)).performClick()
        composeRule.onNode(hasSetTextAction() and isFocused()).performTextInput(title)

        composeRule.onNode(hasText(title) and !hasSetTextAction()).assertIsDisplayed()
        composeRule.onNodeWithText("Tracking > Tracker details > When to sync").assertIsDisplayed()
    }

    private fun capture(
        isDark: Boolean = false,
        fontScale: Float = 0.85f,
    ) {
        RuntimeEnvironment.setFontScale(fontScale)
        show(isDark = isDark)

        composeRule.onRoot().captureRoboImage()
    }

    private fun show(isDark: Boolean = false) {
        val graph = graphWithSettings()

        composeRule.setContent {
            TachiTheme(darkTheme = isDark, dynamicColor = false) {
                AppAboutPage(
                    graph = graph,
                    backStack = remember { NavBackStack(AboutRoute) },
                    onBack = {},
                    modifier = Modifier.fillMaxSize(),
                    info =
                        AboutInfo(
                            versionName = "1.8.0",
                            buildType = "release",
                            buildTime = "2026-12-22 10:00",
                            commitSha = "e510dc5f1",
                        ),
                )
            }
        }
    }
}
