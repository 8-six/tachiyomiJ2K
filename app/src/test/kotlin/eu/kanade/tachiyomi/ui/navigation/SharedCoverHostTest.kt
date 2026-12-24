package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SharedCoverHostTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val passes = mutableListOf<Boolean>()

    @Test
    fun `a page is measured once, not a second time to look ahead`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SharedCoverHost { Pages() }
            }
        }

        composeRule.waitForIdle()
        assertEquals(listOf(false), passes)
    }

    @Composable
    private fun Pages() {
        val backStack = rememberNavBackStack(routeForTest)

        NavDisplay(
            backStack = backStack,
            modifier = Modifier.fillMaxSize(),
            entryProvider = entryProvider<NavKey> { entry<LibraryRoute> { Page() } },
        )
    }

    @Composable
    private fun Page() {
        Layout(content = {}, modifier = Modifier.fillMaxSize()) { _, constraints ->
            passes += isLookingAhead

            layout(width = constraints.maxWidth, height = constraints.maxHeight) {}
        }
    }

    private companion object {
        val routeForTest = LibraryRoute(kind = MediaKind.MANGA)
    }
}
