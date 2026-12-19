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
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class EntryMessageScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun refreshWebViewLight() {
        capture()
    }

    @Test
    @Config(qualifiers = "+night")
    fun refreshWebViewDark() {
        capture(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun refreshWebViewFontScale13() {
        capture()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun refreshWebViewPortuguese() {
        capture()
    }

    private fun capture(darkTheme: Boolean = false) {
        composeRule.setContent { RefreshMessage(message = EntryMessageEffectTest.CLOUDFLARE, darkTheme = darkTheme) }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }
}
