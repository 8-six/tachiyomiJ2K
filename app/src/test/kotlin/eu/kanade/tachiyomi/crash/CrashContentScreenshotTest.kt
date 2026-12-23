package eu.kanade.tachiyomi.crash

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class CrashContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var shares = 0
    private var restarts = 0

    @Test
    fun `the buttons share the logs and restart the app`() {
        show(isDark = false)

        composeRule.onNodeWithText("Share crash logs").performClick()
        composeRule.onNodeWithText("Restart the application").performClick()

        assertEquals(1 to 1, shares to restarts)
    }

    @Test
    fun light() {
        capture(isDark = false)
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun dark() {
        capture(isDark = true)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun fontScale() {
        capture(isDark = false)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun ptBr() {
        capture(isDark = false)
    }

    private fun capture(isDark: Boolean) {
        show(isDark)
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(isDark: Boolean) {
        composeRule.setContent {
            TachiTheme(darkTheme = isDark, dynamicColor = false) {
                CrashContent(
                    stackTrace =
                        "java.lang.IllegalStateException: Example\n" +
                            "\tat eu.kanade.tachiyomi.Example.crash(Example.kt:1)",
                    onShare = { shares += 1 },
                    onRestart = { restarts += 1 },
                )
            }
        }
    }
}
