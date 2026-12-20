package eu.kanade.tachiyomi.ui.security

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LockScreenContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `english light`() {
        capture()
    }

    @Test
    fun `english dark`() {
        capture(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `portuguese light`() {
        capture()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `portuguese font scale 1_3`() {
        capture(fontScale = 1.3f)
    }

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        RuntimeEnvironment.setFontScale(fontScale)
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                LockScreenContent(onUnlock = {})
            }
        }

        composeRule.onRoot().captureRoboImage()
    }
}
