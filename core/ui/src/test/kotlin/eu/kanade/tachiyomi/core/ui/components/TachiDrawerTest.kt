package eu.kanade.tachiyomi.core.ui.components

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val LIST_TAG = "list"
private const val ROWS = 60
private const val PULL_MILLIS = 2_000L

@RunWith(RobolectricTestRunner::class)
class TachiDrawerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var drawer: TachiDrawerState
    private lateinit var back: OnBackPressedDispatcher
    private var isShown by mutableStateOf(true)
    private var presses = 0

    @Before
    fun setUp() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CompositionLocalProvider(LocalBottomBarPadding provides 80.dp) {
                    drawer = rememberTachiDrawerState()
                    back = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher

                    Box(modifier = Modifier.size(width = 300.dp, height = 400.dp)) {
                        Box(modifier = Modifier.fillMaxSize().clickable { presses++ })
                        TachiDrawer(
                            state = drawer,
                            strip = { TachiActivityStrip(text = "Install") },
                            isShown = isShown,
                        ) {
                            LazyColumn(modifier = Modifier.fillMaxSize().testTag(LIST_TAG)) {
                                items(count = ROWS) { row ->
                                    Text(text = "Row $row", modifier = Modifier.fillMaxWidth().height(40.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
    }

    @Test
    fun `closed, only the strip stands above the bar`() {
        assertEquals(320f, strip().bottom.value, 1f)
        composeRule.onNodeWithTag(LIST_TAG).assertDoesNotExist()
    }

    @Test
    fun `a tap opens it to the top, and another or back closes it`() {
        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(drawer.isOpen)
        assertEquals(0f, strip().top.value, 1f)

        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).performClick()
        composeRule.waitForIdle()
        assertFalse(drawer.isOpen)

        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { back.onBackPressed() }
        composeRule.waitForIdle()

        assertFalse(drawer.isOpen)
        composeRule.onNodeWithTag(LIST_TAG).assertDoesNotExist()
    }

    @Test
    fun `a pull opens it, and a slow short one falls back`() {
        pullStrip(by = -40f)
        assertFalse(drawer.isOpen)

        pullStrip(by = -120f)
        assertTrue(drawer.isOpen)
        composeRule.onNodeWithText("Row 0").assertIsDisplayed()
    }

    @Test
    fun `the list scrolls inside, and pulled down from its first row closes the drawer`() {
        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(LIST_TAG).performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Row 0").assertDoesNotExist()
        assertTrue(drawer.isOpen)

        repeat(2) {
            composeRule.onNodeWithTag(LIST_TAG).performTouchInput { swipeDown(startY = top + 10f, endY = bottom - 10f) }
            composeRule.waitForIdle()
        }

        assertFalse(drawer.isOpen)
    }

    @Test
    fun `the page keeps its touches around the strip, not under it`() {
        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Row 2").performClick()
        assertEquals(0, presses)
    }

    @Test
    fun `it leaves the screen while there is nothing to show`() {
        isShown = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).assertDoesNotExist()

        isShown = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).assertIsDisplayed()
    }

    private fun strip() = composeRule.onNodeWithTag(DRAWER_STRIP_TAG).getUnclippedBoundsInRoot()

    // In dp, slowly enough to be no fling.
    private fun pullStrip(by: Float) {
        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).performTouchInput {
            val steps = 20

            down(center)
            repeat(steps) { moveBy(Offset(x = 0f, y = by.dp.toPx() / steps), delayMillis = PULL_MILLIS / steps) }
            up()
        }

        composeRule.waitForIdle()
    }
}
