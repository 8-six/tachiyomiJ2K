package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val CACHE_BYTES = 12_582_912L

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SettingsAdvancedContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `english light`() {
        capture(darkTheme = false)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `portuguese light`() {
        capture(darkTheme = false)
    }

    @Test
    fun `english dark`() {
        capture(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `portuguese font scale two`() {
        capture(darkTheme = false, fontScale = 2f)
    }

    // Tall enough for every row, with the network rows changed so their values and restore buttons show.
    @Test
    @Config(qualifiers = "w452dp-h1240dp-450dpi", fontScale = 0.85f)
    fun `english dark network rows changed`() {
        capture(
            darkTheme = true,
            state =
                SettingsAdvancedUiState(
                    chapterCacheBytes = CACHE_BYTES,
                    dohProvider = 4,
                    userAgent = "Tachi/1.0",
                    isUserAgentModified = true,
                ),
        )
    }

    private fun capture(
        darkTheme: Boolean,
        fontScale: Float? = null,
        state: SettingsAdvancedUiState = SettingsAdvancedUiState(chapterCacheBytes = CACHE_BYTES),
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
                    SettingsAdvancedContent(onImportLegacy = {}, onBack = {}, state = state)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }
}
