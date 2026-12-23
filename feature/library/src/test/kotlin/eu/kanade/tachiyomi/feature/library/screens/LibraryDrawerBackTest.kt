package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_FILTER_DRAWER_TAG
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerBackState
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterDrawer
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheetActions
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheetState
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The back gesture over the filter drawer follows the finger to the stage back leaves it on. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class LibraryDrawerBackTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var stage: MutableState<LibraryDrawerStage>

    @Test
    fun `the drawer follows the gesture and goes away when it commits`() {
        show(LibraryDrawerStage.PEEK)
        val rest = drawerTop()

        drag(to = 0.5f)

        assertTrue("the drawer stayed at $rest", drawerTop() > rest)
        assertEquals(LibraryDrawerStage.PEEK, stage.value)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(LibraryDrawerStage.HIDDEN, stage.value)
        composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).assertDoesNotExist()
    }

    @Test
    fun `a cancelled gesture leaves the drawer where it was`() {
        show(LibraryDrawerStage.PEEK)
        val rest = drawerTop()

        drag(to = 0.5f)
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.dispatchOnBackCancelled() }
        composeRule.waitForIdle()

        assertEquals(rest, drawerTop())
        assertEquals(LibraryDrawerStage.PEEK, stage.value)
    }

    @Test
    fun `from the expanded drawer the gesture steps down to the chips`() {
        show(LibraryDrawerStage.PEEK)
        val peek = drawerTop()

        composeRule.runOnUiThread { stage.value = LibraryDrawerStage.EXPANDED }
        composeRule.waitForIdle()
        val expanded = drawerTop()

        drag(to = 1f)

        assertEquals(peek, drawerTop(), TOLERANCE)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertTrue(expanded < peek)
        assertEquals(LibraryDrawerStage.PEEK, stage.value)
        assertEquals(peek, drawerTop(), TOLERANCE)
    }

    private fun drag(to: Float) {
        composeRule.runOnUiThread {
            val dispatcher = composeRule.activity.onBackPressedDispatcher

            dispatcher.dispatchOnBackStarted(event(0f))
            dispatcher.dispatchOnBackProgressed(event(to))
        }

        composeRule.waitForIdle()
    }

    private fun event(progress: Float) =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)

    private fun drawerTop(): Float {
        val drawer = composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).fetchSemanticsNode()

        return drawer.boundsInRoot.top
    }

    private fun show(initial: LibraryDrawerStage) {
        composeRule.setContent {
            val back = remember { LibraryDrawerBackState() }

            stage = rememberLibraryDrawerStage(reselectEvents = emptyFlow(), back = back)

            TachiTheme(dynamicColor = false) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    LibraryFilterDrawer(
                        stage = stage.value,
                        state = LibraryFilterSheetState(filter = LibraryFilter(), areAllExpanded = true),
                        onFilterChange = {},
                        actions = LibraryFilterSheetActions(),
                        onStageChange = { next -> stage.value = next },
                        back = back,
                    )
                }
            }
        }

        composeRule.runOnUiThread { stage.value = initial }
        composeRule.waitForIdle()
    }

    private companion object {
        const val TOLERANCE = 1f
    }
}
