package eu.kanade.tachiyomi.ui.main

import android.view.View
import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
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
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.ui.main.components.BOTTOM_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.SIDE_NAV_TAG
import eu.kanade.tachiyomi.ui.main.components.SystemBarIconsEffect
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
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).assertExists()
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
    fun `a long press on a tab is passed on`() {
        val pressed = mutableListOf<MainDestination>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(),
                    destination = MainDestination.LIBRARY,
                    onEvent = {},
                    onDestinationSelect = {},
                    onTabLongPress = { pressed += it },
                ) {}
            }
        }

        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.RECENTS)).performTouchInput { longClick() }
        composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performTouchInput { longClick() }

        assertEquals(listOf(MainDestination.RECENTS, MainDestination.BROWSE), pressed)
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
            content = { NavigationPage(isTabPage = true) { ScrollableList() } },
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
            content = { NavigationPage(isTabPage = true) { ScrollableList() } },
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
    fun `a page with its own bottom bar hides the tabs until it is done`() {
        var isTaken by mutableStateOf(true)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(),
                    destination = MainDestination.LIBRARY,
                    onEvent = {},
                    onDestinationSelect = {},
                    isBottomTaken = isTaken,
                ) {}
            }
        }

        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()
        composeRule.runOnIdle { isTaken = false }
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertExists()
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
            R.string.extensions,
        ).forEach { label ->
            assertTextFits(string(label))
        }
    }

    @Test
    fun `a tab page gets the bar's room by its route and no page is resized`() {
        var destination by mutableStateOf<MainDestination?>(null)
        var room = 0.dp

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(state = MainUiState(), destination = destination, onEvent = {}, onDestinationSelect = {}) {
                    // As under a predictive back: the tab page is composed while a full page is still the current one.
                    NavigationPage(isTabPage = true) {
                        room = LocalBottomBarPadding.current
                        Box(modifier = Modifier.fillMaxSize().testTag(TAB_PAGE_TAG))
                    }

                    NavigationPage(isTabPage = false) { Box(Modifier.fillMaxSize().testTag(FULL_PAGE_TAG)) }
                }
            }
        }

        destination = MainDestination.LIBRARY
        composeRule.waitForIdle()

        assertTrue(room > 0.dp)
        assertEquals(heightOf(FULL_PAGE_TAG), heightOf(TAB_PAGE_TAG))

        destination = null
        composeRule.waitForIdle()

        assertTrue(room > 0.dp)
        assertEquals(heightOf(FULL_PAGE_TAG), heightOf(TAB_PAGE_TAG))
    }

    @Test
    fun `hiding and showing the bar lays no page out again`() {
        var isVisible by mutableStateOf(true)
        var measures = 0
        // Made once, outside composition, so only a real layout pass counts.
        val counted =
            Modifier.fillMaxSize().layout { measurable, constraints ->
                measures++
                val placeable = measurable.measure(constraints)

                layout(width = placeable.width, height = placeable.height) { placeable.place(x = 0, y = 0) }
            }

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(isBottomNavVisible = isVisible),
                    destination = MainDestination.LIBRARY,
                    onEvent = {},
                    onDestinationSelect = {},
                ) {
                    NavigationPage(isTabPage = true) { Box(modifier = counted) }
                }
            }
        }

        composeRule.waitForIdle()
        val settled = measures

        isVisible = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(BOTTOM_NAV_TAG).assertDoesNotExist()
        isVisible = true
        composeRule.waitForIdle()

        assertEquals(settled, measures)
    }

    @Test
    fun `a tab page's room holds the bar and the gesture or button navigation under it`() {
        var room = 0.dp
        var pageInset = 0
        lateinit var view: View

        composeRule.setContent {
            view = LocalView.current

            TachiTheme(dynamicColor = false) {
                MainContent(
                    state = MainUiState(),
                    destination = MainDestination.LIBRARY,
                    onEvent = {},
                    onDestinationSelect = {},
                ) {
                    NavigationPage(isTabPage = true) {
                        room = LocalBottomBarPadding.current
                        // What the page's own screen would still add for the system navigation.
                        val insets = WindowInsets.navigationBars
                        val density = LocalDensity.current

                        Box(
                            Modifier.fillMaxSize().onConsumedWindowInsetsChanged { consumed ->
                                pageInset = insets.exclude(consumed).getBottom(density)
                            },
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        val bare = room

        for (inset in listOf(GESTURE_INSET, BUTTONS_INSET)) {
            composeRule.runOnUiThread {
                ViewCompat.dispatchApplyWindowInsets(
                    view.rootView,
                    WindowInsetsCompat
                        .Builder()
                        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, inset))
                        .build(),
                )
            }

            composeRule.waitForIdle()

            assertEquals(bare + with(composeRule.density) { inset.toDp() }, room)
            assertEquals(0, pageInset)
        }
    }

    @Test
    @Config(qualifiers = "w800dp-h600dp-mdpi")
    fun `a tab page starts beside the side rail and keeps its place as the rail leaves`() {
        var destination by mutableStateOf<MainDestination?>(MainDestination.LIBRARY)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MainContent(state = MainUiState(), destination = destination, onEvent = {}, onDestinationSelect = {}) {
                    NavigationPage(isTabPage = true) { Box(Modifier.fillMaxSize().testTag(TAB_PAGE_TAG)) }
                    NavigationPage(isTabPage = false) { Box(Modifier.fillMaxSize().testTag(FULL_PAGE_TAG)) }
                }
            }
        }

        val tabWidth = widthOf(TAB_PAGE_TAG)

        assertTrue(widthOf(FULL_PAGE_TAG) > tabWidth)

        destination = null
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SIDE_NAV_TAG).assertDoesNotExist()
        assertEquals(tabWidth, widthOf(TAB_PAGE_TAG))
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

    @Test
    fun `the system's strip leaves only while the bottom bar lies under it`() {
        var destination by mutableStateOf<MainDestination?>(MainDestination.LIBRARY)
        var state by mutableStateOf(MainUiState())
        var window: Window? = null

        composeRule.setContent {
            window = LocalActivity.current?.window
            TachiTheme(dynamicColor = false) {
                MainContent(state = state, destination = destination, onEvent = {}, onDestinationSelect = {}) {}
            }
        }

        val hasStrip = { composeRule.runOnIdle { checkNotNull(window).isNavigationBarContrastEnforced } }

        assertFalse(hasStrip())

        // It would cut the bar in two colors while that slides out.
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            state = state.copy(isBottomNavVisible = false)
            Snapshot.sendApplyNotifications()
        }

        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }
        assertFalse(hasStrip())

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertTrue(hasStrip())

        state = MainUiState(theme = MainThemeState(isFloatingNavBar = true))
        assertTrue(hasStrip())

        state = MainUiState()
        assertFalse(hasStrip())

        destination = null
        assertTrue(hasStrip())
    }

    @Test
    fun `the system bars' icons follow the app's theme`() {
        var isDark by mutableStateOf(true)
        var window: Window? = null

        composeRule.setContent {
            window = LocalActivity.current?.window
            SystemBarIconsEffect(isDark = isDark)
        }

        val hasDarkIcons = {
            composeRule.runOnIdle {
                val shown = checkNotNull(window)
                val controller = WindowCompat.getInsetsController(shown, shown.decorView)

                listOf(controller.isAppearanceLightStatusBars, controller.isAppearanceLightNavigationBars)
            }
        }

        assertEquals(listOf(false, false), hasDarkIcons())

        isDark = false
        assertEquals(listOf(true, true), hasDarkIcons())
    }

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
        LazyColumn(modifier = Modifier.fillMaxSize().bottomBarPadding().testTag(LIST_TAG)) {
            items((0 until 100).toList()) { index ->
                Text(text = "Item $index", modifier = Modifier.testTag("item_$index"))
            }
        }
    }

    private companion object {
        const val LIST_TAG = "scrollable_list"
        const val GESTURE_INSET = 67
        const val BUTTONS_INSET = 135
        const val TAB_PAGE_TAG = "tab_page"
        const val FULL_PAGE_TAG = "full_page"
    }
}
