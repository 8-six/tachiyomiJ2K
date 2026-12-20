package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ExtensionDetailsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun detailsLight() {
        show(DETAILS_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun detailsDark() {
        show(DETAILS_STATE.copy(isIncognito = true), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun detailsObsoletePortuguese() {
        show(OBSOLETE_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun detailsUntrustedLargeFont() {
        show(UNTRUSTED_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun detailsUninstallDialog() {
        show(DETAILS_STATE.copy(isConfirmingUninstall = true))
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    private fun show(
        state: ExtensionDetailsUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                ExtensionDetailsContent(state = state, onEvent = {}, onBack = {})
            }
        }
    }
}
