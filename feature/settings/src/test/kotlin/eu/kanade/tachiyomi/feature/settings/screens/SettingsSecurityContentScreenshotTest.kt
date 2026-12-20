package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.SettingsSecurityItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsSecurityState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h640dp-mdpi", fontScale = 0.85f)
class SettingsSecurityContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val locked =
        SettingsUiState(
            security = SettingsSecurityState(isAppLockEnabled = true, lockAfterMinutes = 5),
            modifiedKeys = setOf(SettingsSecurityItems.lockAfter.key),
        )

    @Test
    fun `english light`() {
        capture(state = locked, darkTheme = false)
    }

    @Test
    fun `english dark`() {
        capture(state = locked, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h640dp-mdpi", fontScale = 0.85f)
    fun `portuguese light`() {
        capture(state = locked, darkTheme = false)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h640dp-mdpi", fontScale = 0.85f)
    fun `portuguese font scale 1_3`() {
        capture(state = locked, darkTheme = false, fontScale = 1.3f)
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
                    SettingsSecurityContent(state = state, onEvent = {}, onBack = {})
                }
            }
        }

        composeRule.waitForIdle()

        composeRule.onRoot().captureRoboImage()
    }
}
