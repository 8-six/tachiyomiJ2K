package eu.kanade.tachiyomi.ui.navigation

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.browse.screens.BROWSE_SCREEN_TAG
import eu.kanade.tachiyomi.feature.manga.screens.ENTRY_CHAPTERS_TAG
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel
import eu.kanade.tachiyomi.feature.settings.state.ShizukuInstallCheck
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainEvent
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import eu.kanade.tachiyomi.ui.main.reduce
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import eu.kanade.tachiyomi.feature.settings.R as SettingsR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class TachiNavDisplayRestorationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `restored browse stack prevails over fresh state at library`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)
            val restorationTester = StateRestorationTester(composeRule)
            var initialStartingTab = -3
            val events = mutableListOf<MainEvent>()

            restorationTester.setContent {
                var state by remember {
                    mutableStateOf(
                        MainUiState(
                            startingTab = initialStartingTab,
                        ),
                    )
                }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = { event ->
                            events += event
                            state = state.reduce(event)
                        },
                    )
                }
            }

            composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()

            initialStartingTab = 0
            restorationTester.emulateSavedInstanceStateRestore()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()
            composeRule.onNodeWithContentDescription("Blue Period", substring = true).assertDoesNotExist()
            val eventCount = composeRule.runOnIdle { events.size }

            composeRule.waitForIdle()

            assertEquals(eventCount, composeRule.runOnIdle { events.size })
        }
    }

    @Test
    fun `restored browse settings stack keeps settings and back returns to browse`() {
        withDatabase { database ->
            val context = RuntimeEnvironment.getApplication()
            val shared = context.getSharedPreferences("nav-display-${System.nanoTime()}", Context.MODE_PRIVATE)
            val settingsViewModel =
                SettingsViewModel(
                    Preferences(AndroidPreferenceStore(shared), PreferenceDefaults()),
                    ShizukuInstallCheck { true },
                )
            val graph = graphWithLibrary(database, settingsViewModel = { settingsViewModel })
            val restorationTester = StateRestorationTester(composeRule)
            var initialStartingTab = -3
            val events = mutableListOf<MainEvent>()

            restorationTester.setContent {
                var state by remember {
                    mutableStateOf(
                        MainUiState(
                            startingTab = initialStartingTab,
                        ),
                    )
                }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = { event ->
                            events += event
                            state = state.reduce(event)
                        },
                    )
                }
            }

            composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
            composeRule.openSettingsFromBrowse()
            composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertExists()

            initialStartingTab = 0
            restorationTester.emulateSavedInstanceStateRestore()
            composeRule.waitForIdle()

            composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertExists()
            val eventCount = composeRule.runOnIdle { events.size }

            composeRule.waitForIdle()

            assertEquals(eventCount, composeRule.runOnIdle { events.size })

            composeRule.runOnIdle {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }

            composeRule.waitForIdle()

            composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
            composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertDoesNotExist()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).performClick()
            composeRule.waitForIdle()

            composeRule.waitUntilAtLeastOneExists(hasText(NO_RECENTS), timeoutMillis = 5_000)
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).assertIsSelected()
        }
    }

    @Test
    fun `restored entry route is kept and back returns to library`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)
            val restorationTester = StateRestorationTester(composeRule)

            restorationTester.setContent {
                var state by remember {
                    mutableStateOf(
                        MainUiState(startingTab = 0),
                    )
                }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = { event -> state = state.reduce(event) },
                    )
                }
            }

            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription("Blue Period", substring = true),
                timeoutMillis = 5_000,
            )
            composeRule.onNodeWithContentDescription("Blue Period", substring = true).performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(ENTRY_CHAPTERS_TAG), timeoutMillis = 5_000)
            composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).assertExists()

            restorationTester.emulateSavedInstanceStateRestore()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).assertExists()

            composeRule.runOnIdle {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }

            composeRule.waitForIdle()

            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription("Blue Period", substring = true),
                timeoutMillis = 5_000,
            )
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
        }
    }
}
