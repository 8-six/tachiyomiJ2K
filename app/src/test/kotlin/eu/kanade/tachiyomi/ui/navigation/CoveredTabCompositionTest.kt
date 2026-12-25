@file:OptIn(InternalComposeTracingApi::class)

package eu.kanade.tachiyomi.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.components.bottomNavItemTag
import eu.kanade.tachiyomi.ui.main.reduce
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Listens with the tracer that profilers use: it hears of each function that runs, not of a skipped one. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class CoveredTabCompositionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val entry = hasContentDescription("Blue Period", substring = true)

    @After
    fun tearDown() {
        Composer.setTracer(Untraced)
    }

    @Test
    fun `a library that is covered, left or come back to is not composed again`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)

            composeRule.setContent {
                var state by remember { mutableStateOf(MainUiState(startingTab = 0)) }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(graph = graph, state = state, onEvent = { event -> state = state.reduce(event) })
                }
            }

            composeRule.waitUntilAtLeastOneExists(entry, timeoutMillis = 5_000)

            assertFalse("opened", isLibraryComposedBy { composeRule.onNode(entry).performClick() })
            assertFalse(
                "closed",
                isLibraryComposedBy {
                    composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
                },
            )
            assertFalse(
                "left",
                isLibraryComposedBy {
                    composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick()
                },
            )
            // The recorder does see the library: another tab starts afresh.
            assertTrue(
                "back",
                isLibraryComposedBy {
                    composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).performClick()
                },
            )
        }
    }

    @Test
    fun `the icons of the bottom bar change color without being composed for each frame`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)

            composeRule.setContent {
                var state by remember { mutableStateOf(MainUiState(startingTab = 0)) }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(graph = graph, state = state, onEvent = { event -> state = state.reduce(event) })
                }
            }

            composeRule.waitUntilAtLeastOneExists(entry, timeoutMillis = 5_000)

            val icons =
                composedBy { composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick() }
                    .count { info -> ".BottomBarAnimatedIcon " in info }

            // The icon left and the one tapped, each once.
            assertEquals(2, icons)
        }
    }

    @Test
    fun `the closed filter drawer waits until the library has arrived`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)

            composeRule.setContent {
                var state by remember { mutableStateOf(MainUiState(startingTab = 0)) }

                TachiTheme(dynamicColor = false) {
                    TachiNavDisplay(graph = graph, state = state, onEvent = { event -> state = state.reduce(event) })
                }
            }

            composeRule.waitUntilAtLeastOneExists(entry, timeoutMillis = 5_000)
            composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.BROWSE)).performClick()

            val arriving =
                composedBy { composeRule.onNodeWithTag(bottomNavItemTag(MainDestination.LIBRARY)).performClick() }

            assertTrue("library", arriving.any { info -> ".LibraryContent " in info })
            assertFalse("arriving", arriving.any(::isDrawerContent))

            // Then it is made ready, so the first open does not wait for it.
            assertTrue("at rest", composedBy { composeRule.mainClock.advanceTimeBy(1_000) }.any(::isDrawerContent))
        }
    }

    private fun isDrawerContent(info: String): Boolean = ".DrawerContent " in info

    private fun isLibraryComposedBy(action: () -> Unit): Boolean =
        composedBy(action).any { info -> ".LibraryContent " in info }

    private fun composedBy(action: () -> Unit): List<String> {
        composeRule.waitForIdle()

        val recorder = Recorder()

        Composer.setTracer(recorder)
        action()
        composeRule.waitForIdle()
        Composer.setTracer(Untraced)

        return recorder.composed
    }

    private class Recorder : CompositionTracer {
        val composed = mutableListOf<String>()

        override fun isTraceInProgress(): Boolean = true

        override fun traceEventStart(
            key: Int,
            dirty1: Int,
            dirty2: Int,
            info: String,
        ) {
            composed += info
        }

        override fun traceEventEnd() = Unit
    }

    private object Untraced : CompositionTracer {
        override fun isTraceInProgress(): Boolean = false

        override fun traceEventStart(
            key: Int,
            dirty1: Int,
            dirty2: Int,
            info: String,
        ) = Unit

        override fun traceEventEnd() = Unit
    }
}
