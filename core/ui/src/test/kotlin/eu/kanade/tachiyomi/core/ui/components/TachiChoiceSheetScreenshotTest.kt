package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-mdpi", fontScale = 0.85f)
class TachiChoiceSheetScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun choiceSheetLight() = capture(isDark = false)

    @Test
    fun choiceSheetDark() = capture(isDark = true)

    @Test
    @Config(qualifiers = "w452dp-h985dp-mdpi", fontScale = 1.3f)
    fun choiceSheetFontScale() = capture(isDark = false)

    private fun capture(isDark: Boolean) {
        composeRule.setContent {
            TachiTheme(darkTheme = isDark, dynamicColor = false) {
                TachiChoiceSheet(
                    title = "Automatic updates",
                    options =
                        listOf(
                            "Never",
                            "Every 6 hours",
                            "Every 12 hours",
                            "Daily",
                            "Every 2 days, only while the device is charging on Wi-Fi",
                        ),
                    selected = 2,
                    onSelect = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNode(isDialog()).captureRoboImage()
    }
}
