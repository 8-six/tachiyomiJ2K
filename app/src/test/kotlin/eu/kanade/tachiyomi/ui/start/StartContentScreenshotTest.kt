package eu.kanade.tachiyomi.ui.start

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Roborazzi screenshot tests. Baselines live in src/test/screenshots. Every unit test run compares
 * against them; record new ones with `./gradlew :app:recordRoborazziDebug`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class StartContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun startLight() {
        capture(darkTheme = false)
    }

    @Test
    @Config(qualifiers = "+night")
    fun startDark() {
        capture(darkTheme = true)
    }

    private fun capture(darkTheme: Boolean) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                StartContent(state = StartUiState(selected = StartSection.Browse), onEvent = {})
            }
        }

        composeRule.onRoot().captureRoboImage()
    }
}
