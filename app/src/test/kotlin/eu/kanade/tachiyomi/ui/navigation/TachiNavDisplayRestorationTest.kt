package eu.kanade.tachiyomi.ui.navigation

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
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
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.browse.screens.BROWSE_SCREEN_TAG
import eu.kanade.tachiyomi.feature.manga.screens.ENTRY_CHAPTERS_TAG
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel
import eu.kanade.tachiyomi.feature.settings.state.ShizukuInstallCheck
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainEvent
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.MainViewModel
import eu.kanade.tachiyomi.ui.main.NovelAvailability
import eu.kanade.tachiyomi.ui.main.components.BOTTOM_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import eu.kanade.tachiyomi.ui.main.reduce
import eu.kanade.tachiyomi.ui.main.startDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS_GROUPED)).performClick()
            composeRule.waitForIdle()

            composeRule.waitUntilAtLeastOneExists(hasText(NO_RECENTS), timeoutMillis = 5_000)
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS_GROUPED)).assertIsSelected()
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

    @Test
    fun `restored novel root with never falls back to library`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)
            val restorationTester = StateRestorationTester(composeRule)
            var initialNovelsTab = PreferenceValues.NOVELS_TAB_ALWAYS
            var hasInitialNovels: Boolean? = null

            restorationTester.setContent {
                var state by remember {
                    mutableStateOf(
                        MainUiState(
                            startingTab = 0,
                            novelsTab = initialNovelsTab,
                            isNovelAvailable = hasInitialNovels,
                        ),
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
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertIsSelected()

            initialNovelsTab = PreferenceValues.NOVELS_TAB_NEVER
            hasInitialNovels = false
            restorationTester.emulateSavedInstanceStateRestore()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription(BLUE_PERIOD, substring = true),
                timeoutMillis = 5_000,
            )

            composeRule.runOnIdle {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }

            composeRule.waitForIdle()

            assertTrue(composeRule.activity.isFinishing)
        }
    }

    @Test
    fun `restored novel root with auto unknown stays until available`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)
            val restorationTester = StateRestorationTester(composeRule)
            var initialNovelsTab = PreferenceValues.NOVELS_TAB_ALWAYS
            var hasInitialNovels: Boolean? = null
            lateinit var dispatch: (MainEvent) -> Unit

            restorationTester.setContent {
                var state by remember {
                    mutableStateOf(
                        MainUiState(
                            startingTab = 0,
                            novelsTab = initialNovelsTab,
                            isNovelAvailable = hasInitialNovels,
                        ),
                    )
                }

                dispatch = { event -> state = state.reduce(event) }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = { event -> dispatch(event) },
                    )
                }
            }

            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription("Blue Period", substring = true),
                timeoutMillis = 5_000,
            )
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertIsSelected()

            initialNovelsTab = PreferenceValues.NOVELS_TAB_AUTO
            hasInitialNovels = null
            restorationTester.emulateSavedInstanceStateRestore()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()
            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription(LORD_OF_MYSTERIES, substring = true),
                timeoutMillis = 5_000,
            )

            composeRule.runOnIdle { dispatch(MainEvent.NovelAvailabilityChanged(isAvailable = true)) }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()
            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription(LORD_OF_MYSTERIES, substring = true),
                timeoutMillis = 5_000,
            )
        }
    }

    @Test
    fun `restored auto novel root falls back when availability becomes false`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)
            val restorationTester = StateRestorationTester(composeRule)
            var initialNovelsTab = PreferenceValues.NOVELS_TAB_ALWAYS
            var hasInitialNovels: Boolean? = null
            lateinit var dispatch: (MainEvent) -> Unit

            restorationTester.setContent {
                var state by remember {
                    mutableStateOf(
                        MainUiState(
                            startingTab = 0,
                            novelsTab = initialNovelsTab,
                            isNovelAvailable = hasInitialNovels,
                        ),
                    )
                }

                dispatch = { event -> state = state.reduce(event) }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = { event -> dispatch(event) },
                    )
                }
            }

            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription("Blue Period", substring = true),
                timeoutMillis = 5_000,
            )
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertIsSelected()

            initialNovelsTab = PreferenceValues.NOVELS_TAB_AUTO
            hasInitialNovels = null
            restorationTester.emulateSavedInstanceStateRestore()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()
            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription(LORD_OF_MYSTERIES, substring = true),
                timeoutMillis = 5_000,
            )

            composeRule.runOnIdle { dispatch(MainEvent.NovelAvailabilityChanged(isAvailable = false)) }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription(BLUE_PERIOD, substring = true),
                timeoutMillis = 5_000,
            )

            composeRule.runOnIdle {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }

            composeRule.waitForIdle()

            assertTrue(composeRule.activity.isFinishing)
        }
    }

    @Test
    fun `hidden novel with child open keeps child and back returns to library`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)
            lateinit var dispatch: (MainEvent) -> Unit

            composeRule.setContent {
                var state by remember {
                    mutableStateOf(
                        MainUiState(
                            startingTab = 0,
                            novelsTab = PreferenceValues.NOVELS_TAB_AUTO,
                            isNovelAvailable = true,
                        ),
                    )
                }

                dispatch = { event -> state = state.reduce(event) }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = { event -> dispatch(event) },
                    )
                }
            }

            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription("Blue Period", substring = true),
                timeoutMillis = 5_000,
            )
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertIsSelected()

            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription(LORD_OF_MYSTERIES, substring = true),
                timeoutMillis = 5_000,
            )
            composeRule.onNodeWithContentDescription(LORD_OF_MYSTERIES, substring = true).performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(ENTRY_CHAPTERS_TAG), timeoutMillis = 5_000)
            composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).assertExists()

            composeRule.runOnIdle { dispatch(MainEvent.NovelAvailabilityChanged(isAvailable = false)) }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).assertExists()
            composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()

            composeRule.runOnIdle {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }

            composeRule.waitForIdle()

            composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).assertDoesNotExist()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription("Blue Period", substring = true),
                timeoutMillis = 5_000,
            )

            composeRule.runOnIdle {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }

            composeRule.waitForIdle()

            assertTrue(composeRule.activity.isFinishing)
        }
    }

    @Test
    fun `recreation with retained view model keeps fallback and latest selection`() {
        withDatabase { database ->
            val context = RuntimeEnvironment.getApplication()
            val shared = context.getSharedPreferences("nav-view-model-${System.nanoTime()}", Context.MODE_PRIVATE)
            val preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())

            preferences.novelsTab().set(PreferenceValues.NOVELS_TAB_ALWAYS)
            val availability = MutableStateFlow<Boolean?>(true)
            val viewModel =
                MainViewModel(
                    preferences = preferences,
                    navigationBadges = { emptyFlow() },
                    novelAvailability =
                        object : NovelAvailability {
                            override val available = availability
                        },
                )
            val graph = graphWithLibrary(database)
            val restorationTester = StateRestorationTester(composeRule)

            restorationTester.setContent {
                val state by viewModel.state.collectAsState()

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = viewModel::onEvent,
                    )
                }
            }

            composeRule.waitUntil(timeoutMillis = 5_000) { viewModel.state.value.isNovelAvailable == true }
            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription("Blue Period", substring = true),
                timeoutMillis = 5_000,
            )
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertIsSelected()

            composeRule.runOnIdle {
                preferences.novelsTab().set(PreferenceValues.NOVELS_TAB_NEVER)
                viewModel.onEvent(MainEvent.NovelsTabChanged(PreferenceValues.NOVELS_TAB_NEVER))
            }

            composeRule.waitForIdle()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()

            restorationTester.emulateSavedInstanceStateRestore()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
            assertEquals(false, viewModel.state.value.isNovelTabVisible)
            assertEquals(MainDestination.LIBRARY, viewModel.state.value.startDestination)
        }
    }
}
