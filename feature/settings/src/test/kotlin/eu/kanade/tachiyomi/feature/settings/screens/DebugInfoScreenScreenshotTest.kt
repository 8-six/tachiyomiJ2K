package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.DebugInfoUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LARGE_FONT = 1.3f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 0.85f)
class DebugInfoScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `english light`() {
        capture(darkTheme = false)
    }

    @Test
    fun `english dark`() {
        capture(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h800dp-450dpi", fontScale = 0.85f)
    fun `portuguese light`() {
        capture(darkTheme = false)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h800dp-450dpi", fontScale = 0.85f)
    fun `portuguese large font`() {
        capture(darkTheme = false, fontScale = LARGE_FONT)
    }

    private fun capture(
        darkTheme: Boolean,
        fontScale: Float? = null,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            val providedDensity =
                if (fontScale != null) Density(density = density.density, fontScale = fontScale) else density

            CompositionLocalProvider(LocalDensity provides providedDensity) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    DebugInfoScreen(
                        state = DebugInfoUiState(info = DEBUG_INFO),
                        onWorkerInfo = {},
                        onBackupSchema = {},
                        onBack = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }
}
