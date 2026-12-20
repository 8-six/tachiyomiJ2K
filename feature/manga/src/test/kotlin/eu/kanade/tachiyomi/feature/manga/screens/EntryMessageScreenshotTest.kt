package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EntryMessageScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun refreshWebViewLight() {
        capture()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun refreshWebViewDark() {
        capture(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun refreshWebViewFontScale13() {
        capture()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun refreshWebViewPortuguese() {
        capture()
    }

    private fun capture(darkTheme: Boolean = false) {
        composeRule.setContent { RefreshMessage(message = EntryMessageEffectTest.CLOUDFLARE, darkTheme = darkTheme) }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }
}
