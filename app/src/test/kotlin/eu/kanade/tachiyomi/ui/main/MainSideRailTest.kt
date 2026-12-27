package eu.kanade.tachiyomi.ui.main

import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.ui.main.components.BOTTOM_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.EXTENSIONS_BADGE_TAG
import eu.kanade.tachiyomi.ui.main.components.RECENTS_BADGE_TAG
import eu.kanade.tachiyomi.ui.main.components.SIDE_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.SIDE_RAIL_RECENTS_HEADER_TAG
import eu.kanade.tachiyomi.ui.main.components.SIDE_RAIL_TOGGLE_TAG
import eu.kanade.tachiyomi.ui.main.components.sideNavItemTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h600dp-mdpi", fontScale = 0.85f)
class MainSideRailTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi", fontScale = 0.85f)
    fun `expanded side rail replaces the bottom bar and shows every destination`() {
        show(
            MainUiState(isNovelAvailable = true),
            destination = MainDestination.BROWSE,
        )

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertExists()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(SIDE_RAIL_RECENTS_HEADER_TAG).assertExists()
        listOf(
            MainDestination.LIBRARY,
            MainDestination.NOVELS,
            MainDestination.RECENTS_GROUPED,
            MainDestination.RECENTS_ALL,
            MainDestination.HISTORY,
            MainDestination.UPDATES,
            MainDestination.UPCOMING,
            MainDestination.BROWSE,
            MainDestination.SETTINGS,
        ).forEach { destination ->
            composeRule.onNodeWithTag(sideNavItemTag(destination)).assertExists()
        }

        composeRule.onNodeWithText(string(R.string.recents)).assertExists()
    }

    @Test
    fun `side rail hides the novels item when the tab is hidden`() {
        show(
            MainUiState(isNovelAvailable = false),
            destination = MainDestination.LIBRARY,
        )

        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.novels)).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi", fontScale = 0.85f)
    fun `clicking side items emits their destinations`() {
        val selected = mutableListOf<MainDestination>()

        show(
            MainUiState(isNovelAvailable = true),
            destination = MainDestination.LIBRARY,
            onDestinationSelect = { selected += it },
        )
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.HISTORY)).performClick()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.SETTINGS)).performClick()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.LIBRARY)).performClick()

        assertEquals(
            listOf(
                MainDestination.HISTORY,
                MainDestination.SETTINGS,
                MainDestination.LIBRARY,
            ),
            selected,
        )
    }

    @Test
    fun `selected item follows the shown destination in the side rail`() {
        composeRule.setContent {
            var destination by remember { mutableStateOf(MainDestination.LIBRARY) }

            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(isNovelAvailable = true),
                    destination = destination,
                    onEvent = {},
                    onDestinationSelect = { destination = it },
                ) {}
            }
        }

        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.BROWSE)).assertIsNotSelected()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.BROWSE)).performClick()

        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.BROWSE)).assertIsSelected()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()
    }

    @Test
    @Config(qualifiers = "w1280dp-h600dp-mdpi", fontScale = 0.85f)
    fun `side rail toggle collapses and expands the rail`() {
        composeRule.setContent {
            var state by remember { mutableStateOf(MainUiState(isNovelAvailable = true)) }

            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = state,
                    destination = MainDestination.LIBRARY,
                    onEvent = { event -> state = state.reduce(event) },
                    onDestinationSelect = {},
                ) {}
            }
        }

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertWidthIsEqualTo(280.dp)
        composeRule.onNodeWithContentDescription(string(R.string.collapse_side_navigation)).assertExists()

        composeRule.onNodeWithTag(SIDE_RAIL_TOGGLE_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertWidthIsEqualTo(96.dp)
        composeRule.onNodeWithContentDescription(string(R.string.expand_side_navigation)).assertExists()
        composeRule.onNodeWithText(string(R.string.history)).assertDoesNotExist()

        composeRule.onNodeWithTag(SIDE_RAIL_TOGGLE_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertWidthIsEqualTo(280.dp)
        composeRule.onNodeWithText(string(R.string.history)).assertExists()
    }

    @Test
    @Config(qualifiers = "w1280dp-h600dp-mdpi", fontScale = 0.85f)
    fun `side rail toggle follows the compact density and keeps a 48 dp touch target`() {
        show(MainUiState(isNovelAvailable = true), themeDensity = ThemeDensity.COMPACT)
        val control = TachiSpacing.forDensity(ThemeDensity.COMPACT).control

        composeRule
            .onNodeWithTag(SIDE_RAIL_TOGGLE_TAG)
            .assertWidthIsEqualTo(control)
            .assertHeightIsEqualTo(control)
            .assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", fontScale = 1f)
    fun `a phone in landscape shows every item of the narrow rail without scrolling`() {
        show(MainUiState(isNovelAvailable = true, isSideNavExpanded = true))

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertWidthIsEqualTo(96.dp)
        listOf(
            MainDestination.LIBRARY,
            MainDestination.NOVELS,
            MainDestination.RECENTS_GROUPED,
            MainDestination.BROWSE,
            MainDestination.SETTINGS,
        ).forEach { destination ->
            composeRule
                .onNodeWithTag(sideNavItemTag(destination))
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun `both navigation bars mark extension updates and a download queue`() {
        val mode = mutableStateOf(PreferenceValues.SideNavMode.ALWAYS)
        val badges = mutableStateOf(MainBadges(extensionUpdates = 3, hasDownloadQueue = true))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(sideNavMode = mode.value, badges = badges.value),
                    destination = MainDestination.LIBRARY,
                    onEvent = {},
                    onDestinationSelect = {},
                ) {}
            }
        }

        listOf(PreferenceValues.SideNavMode.ALWAYS, PreferenceValues.SideNavMode.NEVER).forEach { shown ->
            composeRule.runOnIdle { mode.value = shown }
            composeRule.onNodeWithTag(testTag = EXTENSIONS_BADGE_TAG, useUnmergedTree = true).assertExists()
            composeRule.onNodeWithTag(testTag = RECENTS_BADGE_TAG, useUnmergedTree = true).assertExists()
        }

        composeRule.runOnIdle { badges.value = MainBadges() }
        composeRule.onNodeWithTag(testTag = EXTENSIONS_BADGE_TAG, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag(testTag = RECENTS_BADGE_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `the narrow rail has one recents item, lit by every view`() {
        show(MainUiState(isNovelAvailable = true), destination = MainDestination.HISTORY)

        composeRule.onNodeWithTag(SIDE_RAIL_RECENTS_HEADER_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.HISTORY)).assertDoesNotExist()
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.RECENTS_GROUPED)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.recents)).assertExists()
    }

    @Test
    fun `the narrow recents item opens the view picked last and keeps the one on screen`() {
        val selected = mutableListOf<MainDestination>()
        val destination = mutableStateOf(MainDestination.LIBRARY)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(recentsView = MainDestination.HISTORY),
                    destination = destination.value,
                    onEvent = {},
                    onDestinationSelect = { selected += it },
                ) {}
            }
        }

        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.RECENTS_GROUPED)).performClick()
        composeRule.runOnIdle { destination.value = MainDestination.UPDATES }
        composeRule.onNodeWithTag(sideNavItemTag(MainDestination.RECENTS_GROUPED)).performClick()

        assertEquals(listOf(MainDestination.HISTORY, MainDestination.UPDATES), selected)
    }

    @Test
    fun `labels stay visible for the selected item when collapsed`() {
        show(
            MainUiState(
                isNovelAvailable = true,
                isSideNavExpanded = false,
            ),
            destination = MainDestination.BROWSE,
        )

        composeRule.onNodeWithText(string(R.string.browse)).assertExists()
    }

    @Test
    fun `collapsed side rail items meet the minimum touch target height`() {
        show(
            MainUiState(
                isNovelAvailable = true,
                isSideNavExpanded = false,
            ),
            destination = MainDestination.LIBRARY,
        )

        composeRule
            .onNodeWithTag(sideNavItemTag(MainDestination.LIBRARY))
            .assertHeightIsAtLeast(48.dp)
        composeRule
            .onNodeWithTag(sideNavItemTag(MainDestination.BROWSE))
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w1280dp-h600dp-mdpi", fontScale = 0.85f)
    fun `wide side rail shows full Portuguese labels at font scale 2`() {
        show(
            MainUiState(
                isNovelAvailable = true,
                isSideNavExpanded = true,
            ),
            destination = MainDestination.LIBRARY,
            fontScale = 2f,
        )

        listOf(
            R.string.recents,
            R.string.library,
            R.string.novels,
            R.string.grouped,
            R.string.all,
            R.string.history,
            R.string.updates,
            R.string.browse,
            R.string.settings,
        ).forEach { label ->
            assertTextFits(string(label))
        }
    }

    @Test
    fun `icon alignment moves the rail items`() {
        val alignment = mutableIntStateOf(0)

        composeRule.setContent {
            val state =
                MainUiState(
                    isNovelAvailable = true,
                    sideNavIconAlignment = alignment.intValue,
                )

            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = state,
                    destination = MainDestination.LIBRARY,
                    onEvent = {},
                    onDestinationSelect = {},
                ) {}
            }
        }

        val topAligned = itemTop()

        composeRule.runOnIdle { alignment.intValue = 2 }
        composeRule.waitForIdle()

        val bottomAligned = itemTop()

        assertTrue(bottomAligned > topAligned)
    }

    @Test
    fun `side rail is hidden when there is no shell destination`() {
        show(
            MainUiState(isNovelAvailable = true),
            destination = null,
        )

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertDoesNotExist()
    }

    private fun assertTextFits(label: String) {
        val layouts = mutableListOf<TextLayoutResult>()

        composeRule.onNodeWithText(label).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
            assertTrue("$label layout result requested", action(layouts))
        }

        assertFalse("$label is clipped", layouts.single().hasVisualOverflow)
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)

    private fun itemTop(): Float =
        composeRule
            .onNodeWithTag(sideNavItemTag(MainDestination.LIBRARY))
            .fetchSemanticsNode()
            .boundsInRoot
            .top

    @Suppress("LongParameterList") // The test's state, callbacks and display options.
    private fun show(
        state: MainUiState,
        destination: MainDestination? = MainDestination.LIBRARY,
        onEvent: (MainEvent) -> Unit = {},
        onDestinationSelect: (MainDestination) -> Unit = {},
        fontScale: Float? = null,
        themeDensity: ThemeDensity = ThemeDensity.COMFORTABLE,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            val providedDensity =
                if (fontScale != null) {
                    Density(density = density.density, fontScale = fontScale)
                } else {
                    density
                }

            CompositionLocalProvider(LocalDensity provides providedDensity) {
                TachiTheme(density = themeDensity, dynamicColor = false) {
                    MainContent(
                        state = state,
                        destination = destination,
                        onEvent = onEvent,
                        onDestinationSelect = onDestinationSelect,
                    ) {}
                }
            }
        }
    }
}
