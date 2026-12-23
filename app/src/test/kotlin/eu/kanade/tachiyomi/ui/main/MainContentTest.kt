package eu.kanade.tachiyomi.ui.main

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.ui.main.components.BOTTOM_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.SIDE_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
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
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MainContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `bottom bar shows the main destinations and hides novels when unavailable`() {
        show(MainUiState(isNovelAvailable = false), destination = MainDestination.LIBRARY)

        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS_GROUPED)).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertExists()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertDoesNotExist()
    }

    @Test
    fun `bottom bar hides novels while availability is unknown`() {
        show(MainUiState(), destination = MainDestination.LIBRARY)

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertDoesNotExist()
    }

    @Test
    fun `bottom bar shows novels when the tab is visible`() {
        show(MainUiState(isNovelAvailable = true), destination = MainDestination.LIBRARY)

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.NOVELS)).assertExists()
        composeRule.onNodeWithText(string(R.string.novels)).assertExists()
    }

    @Test
    fun `clicking a bottom item emits the destination selection`() {
        val selected = mutableListOf<MainDestination>()

        show(
            state = MainUiState(isNovelAvailable = true),
            destination = MainDestination.LIBRARY,
            onDestinationSelect = { selected += it },
        )
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick()

        assertEquals(listOf(MainDestination.BROWSE), selected)
    }

    @Test
    fun `the recents tab opens the view picked last`() {
        val selected = mutableListOf<MainDestination>()

        show(
            state = MainUiState(recentsView = MainDestination.HISTORY),
            destination = MainDestination.LIBRARY,
            onDestinationSelect = { selected += it },
        )
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS_GROUPED)).performClick()

        assertEquals(listOf(MainDestination.HISTORY), selected)
    }

    @Test
    fun `a long press on a tab is passed on`() {
        val pressed = mutableListOf<MainDestination>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(recentsView = MainDestination.UPDATES),
                    destination = MainDestination.LIBRARY,
                    onEvent = {},
                    onDestinationSelect = {},
                    onTabLongPress = { pressed += it },
                ) {}
            }
        }

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS_GROUPED)).performTouchInput { longClick() }
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performTouchInput { longClick() }

        assertEquals(listOf(MainDestination.RECENTS_GROUPED, MainDestination.BROWSE), pressed)
    }

    @Test
    fun `stateful selection updates the selected item and content`() {
        composeRule.setContent {
            var destination by remember { mutableStateOf(MainDestination.LIBRARY) }

            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(isNovelAvailable = true),
                    destination = destination,
                    onEvent = {},
                    onDestinationSelect = { destination = it },
                ) {
                    Text(text = destination.name)
                }
            }
        }

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsSelected()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsNotSelected()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick()

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).assertIsSelected()
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).assertIsNotSelected()
        composeRule.onNodeWithText("BROWSE").assertExists()
    }

    @Test
    fun `scrolling down hides the bottom bar and scrolling up shows it again`() {
        showStateful(
            initial =
                MainUiState(
                    isBottomNavAutoHideEnabled = true,
                ),
            content = { ScrollableList() },
        )

        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertExists()

        composeRule.onNodeWithTag(LIST_TAG).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()

        composeRule.onNodeWithTag(LIST_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertExists()
    }

    @Test
    fun `scrolling does not hide the bottom bar when the preference is off`() {
        showStateful(
            initial =
                MainUiState(
                    isBottomNavAutoHideEnabled = false,
                ),
            content = { ScrollableList() },
        )

        composeRule.onNodeWithTag(LIST_TAG).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertExists()
    }

    @Test
    fun `hidden bottom bar stays hidden when the state says so`() {
        show(
            MainUiState(
                isBottomNavVisible = false,
            ),
            destination = MainDestination.LIBRARY,
        )

        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `bottom bar uses the Portuguese strings`() {
        show(MainUiState(), destination = MainDestination.LIBRARY)

        composeRule.onNodeWithText(string(R.string.library)).assertExists()
        composeRule.onNodeWithText(string(R.string.recents)).assertExists()
        composeRule.onNodeWithText(string(R.string.browse)).assertExists()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `bottom bar labels are complete in Portuguese at font scale 2`() {
        show(
            MainUiState(isNovelAvailable = true),
            destination = MainDestination.LIBRARY,
            fontScale = 2f,
        )

        listOf(
            R.string.library,
            R.string.novels,
            R.string.recents,
            R.string.browse,
        ).forEach { label ->
            assertTextFits(string(label))
        }
    }

    @Test
    fun `the bottom bar leaving or returning resizes no page`() {
        var destination by mutableStateOf<MainDestination?>(MainDestination.LIBRARY)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(state = MainUiState(), destination = destination, onEvent = {}, onDestinationSelect = {}) {
                    Box(modifier = Modifier.fillMaxSize().navigationSpace().testTag(TAB_PAGE_TAG))

                    if (destination == null) {
                        Box(modifier = Modifier.fillMaxSize().navigationSpace().testTag(FULL_PAGE_TAG))
                    }
                }
            }
        }

        val tabHeight = heightOf(TAB_PAGE_TAG)

        destination = null
        composeRule.waitForIdle()

        assertEquals(tabHeight, heightOf(TAB_PAGE_TAG))
        assertTrue(heightOf(FULL_PAGE_TAG) > tabHeight)
    }

    @Test
    @Config(qualifiers = "w800dp-h600dp-mdpi")
    fun `the side rail leaving or returning resizes no page`() {
        var destination by mutableStateOf<MainDestination?>(MainDestination.LIBRARY)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(state = MainUiState(), destination = destination, onEvent = {}, onDestinationSelect = {}) {
                    Box(modifier = Modifier.fillMaxSize().navigationSpace().testTag(TAB_PAGE_TAG))

                    if (destination == null) {
                        Box(modifier = Modifier.fillMaxSize().navigationSpace().testTag(FULL_PAGE_TAG))
                    }
                }
            }
        }

        val tabWidth = widthOf(TAB_PAGE_TAG)

        destination = null
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertDoesNotExist()
        assertEquals(tabWidth, widthOf(TAB_PAGE_TAG))
        assertTrue(widthOf(FULL_PAGE_TAG) > tabWidth)
    }

    @Test
    fun `routes without a shell destination show no bottom bar`() {
        show(
            MainUiState(
                isNovelAvailable = true,
                isBottomNavVisible = true,
            ),
            destination = null,
        )

        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertDoesNotExist()
    }

    private fun heightOf(tag: String): Int =
        composeRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .size
            .height

    private fun widthOf(tag: String): Int =
        composeRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .size
            .width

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

    private fun show(
        state: MainUiState,
        destination: MainDestination? = MainDestination.LIBRARY,
        onEvent: (MainEvent) -> Unit = {},
        onDestinationSelect: (MainDestination) -> Unit = {},
        fontScale: Float? = null,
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
                TachiTheme(dynamicColor = false) {
                    MainContent(
                        state = state,
                        destination = destination,
                        onEvent = onEvent,
                        onDestinationSelect = onDestinationSelect,
                    ) {
                        Text(text = destination?.name ?: "none")
                    }
                }
            }
        }
    }

    private fun showStateful(
        initial: MainUiState,
        content: @Composable (MainUiState) -> Unit,
    ) {
        composeRule.setContent {
            var state by remember { mutableStateOf(initial) }

            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = state,
                    destination = MainDestination.LIBRARY,
                    onEvent = { event -> state = state.reduce(event) },
                    onDestinationSelect = {},
                ) {
                    content(state)
                }
            }
        }
    }

    @Composable
    private fun ScrollableList() {
        LazyColumn(modifier = Modifier.fillMaxSize().navigationSpace().testTag(LIST_TAG)) {
            items((0 until 100).toList()) { index ->
                Text(text = "Item $index", modifier = Modifier.testTag("item_$index"))
            }
        }
    }

    private companion object {
        const val LIST_TAG = "scrollable_list"
        const val TAB_PAGE_TAG = "tab_page"
        const val FULL_PAGE_TAG = "full_page"
    }
}
