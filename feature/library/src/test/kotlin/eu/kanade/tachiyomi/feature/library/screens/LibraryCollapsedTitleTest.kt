package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TACHI_SMALL_TITLE_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_TOP_BAR_TAG
import eu.kanade.tachiyomi.feature.library.components.LibrarySearchBarState
import eu.kanade.tachiyomi.feature.library.components.LibraryTopBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** J2K's small centered title on the library's toolbar row while the big title folds. */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibraryCollapsedTitleTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var scrollBehavior: TopAppBarScrollBehavior

    @Test
    fun `the expanded header has no small title`() {
        show()

        composeRule.onNodeWithTag(TACHI_SMALL_TITLE_TAG).assertDoesNotExist()
    }

    @Test
    fun `a folded big title shows the small title pinned on the toolbar row`() {
        show()

        foldBigTitle()

        composeRule.onNodeWithTag(TACHI_SMALL_TITLE_TAG).assertIsDisplayed()
        val title = composeRule.onNodeWithTag(TACHI_SMALL_TITLE_TAG).getBoundsInRoot()
        val bar = composeRule.onNodeWithTag(LIBRARY_TOP_BAR_TAG).getBoundsInRoot()

        assertTrue(title.top >= bar.top)
        assertTrue(title.bottom <= bar.top + ROW_HEIGHT.dp)
    }

    @Test
    fun `a fully collapsed header drops the small title and keeps the card`() {
        show()

        composeRule.runOnIdle { scrollBehavior.state.heightOffset = scrollBehavior.state.heightOffsetLimit }

        composeRule.onNodeWithTag(TACHI_SMALL_TITLE_TAG).assertDoesNotExist()
        assertEquals(1f, scrollBehavior.state.collapsedFraction)
    }

    @Test
    fun libraryHeaderSmallTitle() {
        show()
        foldBigTitle()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryHeaderSmallTitleDark() {
        show(darkTheme = true)
        foldBigTitle()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun libraryHeaderSmallTitleFontScale13() {
        show()
        foldBigTitle()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun libraryHeaderSmallTitlePortuguese() {
        show(title = "Biblioteca")
        foldBigTitle()
        composeRule.onRoot().captureRoboImage()
    }

    // Folds the big title exactly, which leaves only the toolbar row above the card.
    private fun foldBigTitle() {
        val rowPx = with(composeRule.density) { ROW_HEIGHT.dp.toPx() }

        composeRule.runOnIdle {
            scrollBehavior.state.heightOffset = scrollBehavior.state.heightOffsetLimit + rowPx
        }

        composeRule.waitForIdle()
    }

    private fun show(
        darkTheme: Boolean = false,
        title: String = "Library",
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
                Surface(modifier = Modifier.fillMaxWidth()) {
                    LibraryTopBar(
                        title = title,
                        search =
                            LibrarySearchBarState(
                                field = rememberTextFieldState(),
                                subtitle = null,
                                onSubmit = {},
                            ),
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        }
    }

    private companion object {
        const val ROW_HEIGHT = 56f
    }
}
