package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_SHIZUKU
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h1100dp-mdpi", fontScale = 0.85f)
class SettingsBrowseContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val shizukuBelow12 =
        SettingsUiState(extensionInstaller = EXTENSION_INSTALLER_SHIZUKU, isBelowAndroid12 = true)

    @Test
    fun `english light`() {
        capture(state = shizukuBelow12, darkTheme = false)
    }

    @Test
    fun `english dark`() {
        capture(state = shizukuBelow12, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h1100dp-mdpi", fontScale = 0.85f)
    fun `portuguese light`() {
        capture(state = shizukuBelow12, darkTheme = false)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h1100dp-mdpi", fontScale = 0.85f)
    fun `portuguese font scale 1_3`() {
        capture(state = shizukuBelow12, darkTheme = false, fontScale = 1.3f)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h1100dp-mdpi", fontScale = 0.85f)
    fun `shizuku missing dialog dark portuguese`() {
        capture(state = SettingsUiState(isShizukuDialogVisible = true), darkTheme = true)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        state: SettingsUiState,
        darkTheme: Boolean,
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
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    SettingsBrowseContent(state = state, onEvent = {}, onBack = {})
                }
            }
        }

        composeRule.waitForIdle()

        // A dialog is a window of its own, which only a capture of the whole screen shows.
        if (state.isShizukuDialogVisible) {
            captureScreenRoboImage()
        } else {
            composeRule.onRoot().captureRoboImage()
        }
    }
}
