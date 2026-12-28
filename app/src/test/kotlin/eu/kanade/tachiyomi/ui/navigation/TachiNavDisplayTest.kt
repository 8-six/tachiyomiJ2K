package eu.kanade.tachiyomi.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_LOCAL_FOLDERS_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_MORE_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_PIN_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_SETTINGS_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.globalSearchOpenTag
import eu.kanade.tachiyomi.feature.browse.components.sourceEntryTag
import eu.kanade.tachiyomi.feature.browse.screens.BROWSE_FILTER_TAG
import eu.kanade.tachiyomi.feature.browse.screens.BROWSE_SCREEN_TAG
import eu.kanade.tachiyomi.feature.browse.screens.GLOBAL_SEARCH_SCREEN_TAG
import eu.kanade.tachiyomi.feature.browse.screens.LOCAL_FOLDERS_SCREEN_TAG
import eu.kanade.tachiyomi.feature.browse.screens.SOURCES_FILTER_SCREEN_TAG
import eu.kanade.tachiyomi.feature.browse.screens.SOURCE_SCREEN_TAG
import eu.kanade.tachiyomi.feature.browse.screens.SOURCE_SETTINGS_SCREEN_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_MORE_TAG
import eu.kanade.tachiyomi.feature.more.components.MORE_MENU_SETTINGS_TAG
import eu.kanade.tachiyomi.ui.browse.TEST_BROWSE_SOURCE
import eu.kanade.tachiyomi.ui.browse.TEST_CONFIGURABLE_SOURCE
import eu.kanade.tachiyomi.ui.browse.TEST_SOURCE_SETTING
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainEvent
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.components.BOTTOM_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.SIDE_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import eu.kanade.tachiyomi.ui.main.components.sideNavItemTag
import eu.kanade.tachiyomi.ui.main.reduce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import eu.kanade.tachiyomi.feature.browse.R as BrowseR
import eu.kanade.tachiyomi.feature.recents.R as RecentsR
import eu.kanade.tachiyomi.feature.settings.R as SettingsR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class TachiNavDisplayTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `selecting a destination replaces the root route and shows its screen`() {
        val graph = unusedGraph()

        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

            TachiTheme(dynamicColor = false) {
                TachiNavDisplay(
                    graph = graph,
                    state = state,
                    onEvent = { event -> state = state.reduce(event) },
                )
            }
        }

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).assertIsNotSelected()

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).assertIsSelected()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsNotSelected()
        composeRule.waitUntilAtLeastOneExists(hasText(NO_RECENTS), timeoutMillis = 5_000)
        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertDoesNotExist()
    }

    @Test
    fun `coming back from the history finds Recents as it was`() {
        var viewModels = 0
        val graph = graphWithRecents(onViewModelCreate = { viewModels++ })

        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

            TachiTheme(dynamicColor = false) {
                TachiNavDisplay(
                    graph = graph,
                    state = state,
                    onEvent = { event -> state = state.reduce(event) },
                )
            }
        }

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("blue")
        composeRule.onNodeWithContentDescription(string(RecentsR.string.recents_more_options)).performClick()
        composeRule.onNodeWithText(string(RecentsR.string.recents_history)).performClick()
        composeRule.onNodeWithText(string(RecentsR.string.recents_no_history)).assertExists()
        composeRule.onNodeWithContentDescription(string(RecentsR.string.recents_back)).performClick()

        composeRule.onNodeWithText("blue").assertExists()
        assertEquals(1, viewModels)
    }

    @Test
    fun `selected bottom tab always matches the shown destination`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)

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
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertIsNotSelected()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()
            composeRule.waitUntilAtLeastOneExists(hasText(NO_RECENTS), timeoutMillis = 5_000)

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).assertIsNotSelected()
            composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
        }
    }

    @Test
    fun `disabling the novel tab falls back to the library root`() {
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

            composeRule.runOnIdle { dispatch(MainEvent.NovelAvailabilityChanged(isAvailable = false)) }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
            composeRule.waitUntilAtLeastOneExists(
                hasContentDescription(BLUE_PERIOD, substring = true),
                timeoutMillis = 5_000,
            )
        }
    }

    @Test
    fun `system back at root returns to the start destination when back to start is enabled`() {
        val graph = unusedGraph()

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    MainUiState(
                        startingTab = 1,
                        isBackToStart = true,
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

        composeRule.waitUntilAtLeastOneExists(hasText(NO_RECENTS), timeoutMillis = 5_000)
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).assertIsSelected()
        composeRule.waitUntilAtLeastOneExists(hasText(NO_RECENTS), timeoutMillis = 5_000)
    }

    @Test
    fun `system back at root exits when already at the start destination`() {
        val graph = unusedGraph()

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    MainUiState(
                        startingTab = -3,
                        isBackToStart = true,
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

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()

        // Nothing takes back, so the system shows its back to home preview.
        composeRule.runOnIdle { assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks()) }

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.waitForIdle()

        assertTrue(composeRule.activity.isFinishing)
    }

    @Test
    fun `system back at root exits when back to start is disabled`() {
        val graph = unusedGraph()

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    MainUiState(
                        startingTab = 1,
                        isBackToStart = false,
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

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick()
        composeRule.waitForIdle()

        // Nothing takes back, so the system shows its back to home preview.
        composeRule.runOnIdle { assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks()) }

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.waitForIdle()

        assertTrue(composeRule.activity.isFinishing)
    }

    @Test
    fun `pushing settings from browse keeps the child route and system back returns to browse`() {
        val graph = graphWithSettings()

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    MainUiState(
                        startingTab = -3,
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

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
        composeRule.openSettingsFromBrowse()
        composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertExists()

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
    }

    @Test
    @Config(qualifiers = "w800dp-h600dp-mdpi", fontScale = 0.85f)
    fun `side rail selection replaces root and removes a pushed settings route`() {
        val graph = graphWithSettings()

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    MainUiState(
                        startingTab = -3,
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

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertExists()
        composeRule.openSettingsFromBrowse()
        composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertExists()

        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.RECENTS)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.RECENTS)).assertIsSelected()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.BROWSE)).assertIsNotSelected()
        composeRule.waitUntilAtLeastOneExists(hasText(NO_RECENTS), timeoutMillis = 5_000)
        composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertDoesNotExist()
    }

    @Test
    fun `opening settings on phone hides the bottom bar and back restores the origin tab`() {
        val graph = graphWithSettings()

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    MainUiState(
                        startingTab = -3,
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

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()

        composeRule.openSettingsFromBrowse()
        composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertExists()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
    }

    @Test
    fun `settings subsection stays hidden from the bottom bar on phone`() {
        val graph = graphWithSettings()

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    MainUiState(
                        startingTab = -3,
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

        composeRule.openSettingsFromBrowse()
        composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(SettingsR.string.starting_screen)).assertExists()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w800dp-h600dp-mdpi", fontScale = 0.85f)
    fun `settings stays selected in the side rail at rail width`() {
        val graph = graphWithSettings()

        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    MainUiState(
                        startingTab = -3,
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

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertExists()
        composeRule.openSettingsFromBrowse()
        composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(SettingsR.string.starting_screen)).assertExists()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.SETTINGS)).assertIsSelected()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.BROWSE)).assertIsNotSelected()
    }

    @Test
    fun `the library overflow opens settings as J2K's menu does`() {
        withDatabase { database ->
            val settingsViewModel = testSettingsViewModel()
            val graph = graphWithLibrary(database, settingsViewModel = { settingsViewModel })

            composeRule.setContent {
                var state by remember { mutableStateOf(MainUiState(startingTab = 0)) }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = { event -> state = state.reduce(event) },
                    )
                }
            }

            composeRule.onNodeWithTag(LIBRARY_MORE_TAG).performClick()
            composeRule.onNodeWithTag(MORE_MENU_SETTINGS_TAG).performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText(string(SettingsR.string.settings_appearance)).assertExists()
            composeRule.onNodeWithTag(MORE_MENU_SETTINGS_TAG).assertDoesNotExist()
        }
    }

    @Test
    fun `opening a source and the sources filter from browse pushes their routes`() {
        val graph = graphWithSources(listOf(TEST_BROWSE_SOURCE))

        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

            TachiTheme(dynamicColor = false) {
                TachiNavDisplay(
                    graph = graph,
                    state = state,
                    onEvent = { event -> state = state.reduce(event) },
                )
            }
        }

        composeRule.waitUntilAtLeastOneExists(hasText(TEST_BROWSE_SOURCE.name, substring = true), timeoutMillis = 5_000)
        composeRule.onNodeWithText(TEST_BROWSE_SOURCE.name, substring = true).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SOURCE_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()
        composeRule.waitUntilAtLeastOneExists(hasTestTag(sourceEntryTag("/work")), timeoutMillis = 5_000)

        composeRule.onNodeWithContentDescription(string(BrowseR.string.browse_back)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(BROWSE_FILTER_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SOURCES_FILTER_SCREEN_TAG).assertExists()

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
    }

    @Test
    fun `browse's search opens global search, and a source's title opens that source with the query`() {
        val graph = graphWithSources(listOf(TEST_BROWSE_SOURCE))

        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

            TachiTheme(dynamicColor = false) {
                TachiNavDisplay(
                    graph = graph,
                    state = state,
                    onEvent = { event -> state = state.reduce(event) },
                )
            }
        }

        composeRule.waitUntilAtLeastOneExists(hasText(TEST_BROWSE_SOURCE.name, substring = true), timeoutMillis = 5_000)
        composeRule.onNodeWithTag(BROWSE_SEARCH_TAG).performTextInput("work")
        composeRule.onNodeWithTag(BROWSE_SEARCH_TAG).performImeAction()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(GLOBAL_SEARCH_SCREEN_TAG).assertExists()
        composeRule.waitUntilAtLeastOneExists(hasTestTag(sourceEntryTag("/work")), timeoutMillis = 5_000)

        composeRule.onNodeWithTag(globalSearchOpenTag(TEST_BROWSE_SOURCE.id)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SOURCE_SCREEN_TAG).assertExists()
        composeRule.waitUntilAtLeastOneExists(hasTestTag(sourceEntryTag("/work")), timeoutMillis = 5_000)
        composeRule.onNode(hasTestTag(SOURCE_SEARCH_TAG) and hasText("work")).assertExists()

        composeRule.onNodeWithContentDescription(string(BrowseR.string.browse_back)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(GLOBAL_SEARCH_SCREEN_TAG).assertExists()
    }

    @Test
    fun `a cover of a pinned source opens its work`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database, sources = listOf(TEST_BROWSE_SOURCE))

            composeRule.setContent {
                var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(
                        graph = graph,
                        state = state,
                        onEvent = { event -> state = state.reduce(event) },
                    )
                }
            }

            composeRule.waitUntilAtLeastOneExists(hasText(TEST_BROWSE_SOURCE.name), timeoutMillis = 5_000)
            composeRule.onNodeWithText(TEST_BROWSE_SOURCE.name).performTouchInput { longClick() }
            composeRule.onNodeWithTag(SOURCE_MENU_PIN_TAG).performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(sourceEntryTag("/work")), timeoutMillis = 5_000)
            composeRule.onNodeWithTag(sourceEntryTag("/work")).performClick()
            composeRule.waitUntilDoesNotExist(hasTestTag(BOTTOM_NAV_TAG), timeoutMillis = 5_000)

            composeRule.onNodeWithTag(SOURCE_SCREEN_TAG).assertDoesNotExist()

            composeRule.runOnIdle {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }

            composeRule.waitUntilAtLeastOneExists(hasTestTag(sourceEntryTag("/work")), timeoutMillis = 5_000)
        }
    }

    @Test
    fun `settings from a browse row's long press menu push the source's settings`() {
        val graph = graphWithSources(listOf(TEST_CONFIGURABLE_SOURCE))

        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

            TachiTheme(dynamicColor = false) {
                TachiNavDisplay(
                    graph = graph,
                    state = state,
                    onEvent = { event -> state = state.reduce(event) },
                )
            }
        }

        composeRule.onNodeWithText(TEST_CONFIGURABLE_SOURCE.name).performTouchInput { longClick() }
        composeRule.onNodeWithTag(SOURCE_MENU_SETTINGS_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SOURCE_SETTINGS_SCREEN_TAG).assertExists()
        composeRule.onNodeWithText(TEST_SOURCE_SETTING.title).assertExists()

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
    }

    @Test
    fun `local folders from the browse overflow menu pushes its route`() {
        val graph = graphWithSources(listOf(TEST_BROWSE_SOURCE))

        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(startingTab = -3)) }

            TachiTheme(dynamicColor = false) {
                TachiNavDisplay(
                    graph = graph,
                    state = state,
                    onEvent = { event -> state = state.reduce(event) },
                )
            }
        }

        composeRule.onNodeWithTag(BROWSE_MORE_TAG).performClick()
        composeRule.onNodeWithTag(BROWSE_LOCAL_FOLDERS_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(LOCAL_FOLDERS_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BROWSE_SCREEN_TAG).assertExists()
    }
}
