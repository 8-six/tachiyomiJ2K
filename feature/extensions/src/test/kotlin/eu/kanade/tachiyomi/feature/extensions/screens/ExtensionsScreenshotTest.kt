package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ExtensionsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun listLight() {
        show(EXTENSIONS_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun listDark() {
        show(EXTENSIONS_STATE, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun listPortuguese() {
        show(EXTENSIONS_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun listLargeFont() {
        show(EXTENSIONS_STATE.copy(isRefreshing = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun listEmpty() {
        show(ExtensionsUiState(isLoading = false, query = "zzz"))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun sheetPage() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface { ExtensionsPaneContent(state = EXTENSIONS_STATE, onEvent = {}) }
            }
        }

        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: ExtensionsUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                ExtensionsContent(state = state, onEvent = {}, onBack = {})
            }
        }
    }
}
