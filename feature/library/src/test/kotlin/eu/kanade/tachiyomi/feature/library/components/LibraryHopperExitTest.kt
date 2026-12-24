package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class LibraryHopperExitTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the hopper that left shows nothing behind the system's buttons`() {
        lateinit var behavior: FloatingToolbarScrollBehavior

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                behavior = libraryHopperScrollBehavior()
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = 64.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(modifier = Modifier.hopperExit(behavior, system = WindowInsets(bottom = 48.dp))) {
                        LibraryCategoryHopper(
                            sections =
                                LibraryHopperSections(titles = listOf("A"), headerIndexes = listOf(0), current = 0),
                            actions =
                                LibraryHopperActions(
                                    onPrevious = {},
                                    onNext = {},
                                    onPreviousLongPress = {},
                                    onNextLongPress = {},
                                    onJump = {},
                                    onCenterLongPress = {},
                                ),
                            scrollBehavior = behavior,
                        )
                    }
                }
            }
        }

        composeRule.runOnIdle { behavior.state.offset = behavior.state.offsetLimit }

        val top = composeRule.onNodeWithContentDescription("Categories").getUnclippedBoundsInRoot().top

        assertTrue("The buttons start at $top", top >= 800.dp)
    }
}
