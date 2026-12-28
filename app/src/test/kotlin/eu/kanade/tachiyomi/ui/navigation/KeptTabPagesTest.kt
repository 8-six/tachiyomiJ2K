package eu.kanade.tachiyomi.ui.navigation

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.espresso.Espresso.pressBack
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SEARCH = "search"

@RunWith(RobolectricTestRunner::class)
class KeptTabPagesTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val backStack = mutableStateListOf<NavKey>(HistoryRoute)
    private lateinit var tabs: KeptTabs
    private var made = 0
    private var gone = 0
    private var tabBacks = 0
    private var tabState = Lifecycle.State.INITIALIZED

    @Test
    fun `a tab is not made again when the page over it closes`() {
        composeRule.setContent { Pages() }
        navigate { add(UpcomingRoute) }

        composeRule.onNodeWithText("over").assertIsDisplayed()
        assertEquals(Lifecycle.State.CREATED, tabState)

        navigate { removeAt(lastIndex) }

        composeRule.onNodeWithText("tab $HistoryRoute").assertIsDisplayed()
        composeRule.onNodeWithText("over").assertDoesNotExist()
        assertEquals(1, made)
        assertEquals(0, gone)
        assertEquals(Lifecycle.State.RESUMED, tabState)
    }

    @Test
    fun `a tab comes back through a place whose lifecycle has only begun`() {
        composeRule.setContent { Pages() }

        val tab = tabs.pages.single()
        val scope = checkNotNull(tab.scope)

        // A frame can fall between the place that starts over and its resume, as when back is quick on a phone.
        for (state in listOf(Lifecycle.State.INITIALIZED, Lifecycle.State.DESTROYED, Lifecycle.State.RESUMED)) {
            composeRule.runOnIdle { tab.show(entry = tab.entry, scope = scope, lifecycle = state) }
            composeRule.waitForIdle()
        }

        assertEquals(Lifecycle.State.RESUMED, tabState)
    }

    @Test
    fun `another tab takes the place of the first, which starts afresh`() {
        composeRule.setContent { Pages() }
        composeRule.onNodeWithText("count 0").performClick()
        composeRule.onNodeWithText("count 1").assertIsDisplayed()

        navigate { this[0] = BrowseRoute }

        composeRule.onNodeWithText("tab $HistoryRoute").assertDoesNotExist()
        composeRule.onNodeWithText("tab $BrowseRoute").assertIsDisplayed()
        assertEquals(1, gone)

        navigate { this[0] = HistoryRoute }

        composeRule.onNodeWithText("count 0").assertIsDisplayed()
    }

    @Test
    fun `back closes the page over a tab that also waits for back`() {
        composeRule.setContent { Pages() }
        navigate { add(UpcomingRoute) }
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HistoryRoute), backStack.toList())
        assertEquals(0, tabBacks)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(1, tabBacks)
    }

    @Test
    fun `back closes the sheet of a tab before the tab hears of it`() {
        composeRule.setContent { Pages() }
        composeRule.onNodeWithText("open sheet").performClick()
        composeRule.onNodeWithText("sheet").assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithText("sheet").assertDoesNotExist()
        assertEquals(0, tabBacks)
    }

    @Test
    fun `a covered tab gives up the focus, and the keyboard with it`() {
        composeRule.setContent { Pages() }
        composeRule.onNodeWithTag(SEARCH).performClick()
        composeRule.onNodeWithTag(SEARCH).assertIsFocused()

        navigate { add(UpcomingRoute) }
        navigate { removeAt(lastIndex) }

        composeRule.onNodeWithTag(SEARCH).assertIsNotFocused()
    }

    @Test
    fun `a covered tab comes back as it was after the process died`() {
        val restoration = StateRestorationTester(composeRule)

        restoration.setContent { Pages() }
        composeRule.onNodeWithText("count 0").performClick()
        navigate { add(UpcomingRoute) }
        restoration.emulateSavedInstanceStateRestore()
        navigate { removeAt(lastIndex) }

        composeRule.onNodeWithText("count 1").assertIsDisplayed()
    }

    private fun navigate(change: MutableList<NavKey>.() -> Unit) {
        composeRule.runOnUiThread { backStack.change() }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Pages() {
        val motion = remember { PageMotionState() }
        val tabs = rememberKeptTabs().also { kept -> tabs = kept }

        Box(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                onBack = { backStack.removeAt(backStack.lastIndex) },
                transitionSpec = { motion.onPush(isRoot = backStack.size == 1) },
                popTransitionSpec = { motion.onPop() },
                predictivePopTransitionSpec = { motion.onPredictivePop() },
                entryDecorators = tachiEntryDecorators(motion = motion, tabs = tabs),
                entryProvider =
                    entryProvider {
                        entry<HistoryRoute>(metadata = TabPageMetadata) { route -> Tab(route) }
                        entry<BrowseRoute>(metadata = TabPageMetadata) { route -> Tab(route) }
                        entry<UpcomingRoute> { Text(text = "over") }
                    },
            )
            KeptTabPages(tabs = tabs, motion = motion)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Sheet() {
        var isOpen by remember { mutableStateOf(false) }

        TextButton(onClick = { isOpen = true }) { Text(text = "open sheet") }

        if (isOpen) TachiModalBottomSheet(onDismissRequest = { isOpen = false }) { Text(text = "sheet") }
    }

    @Composable
    private fun Tab(route: NavKey) {
        var count by rememberSaveable { mutableIntStateOf(0) }
        val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()

        tabState = lifecycle

        DisposableEffect(Unit) {
            made++
            onDispose { gone++ }
        }

        BackHandler { tabBacks++ }

        Column {
            Text(text = "tab $route")
            TextField(value = "", onValueChange = {}, modifier = Modifier.testTag(SEARCH))
            TextButton(onClick = { count++ }) { Text(text = "count $count") }
            Sheet()
        }
    }
}
