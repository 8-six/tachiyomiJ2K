package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderState
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The whole Reader page, with the flash on, a LUT file, HDR and two changed rows, in each look the settings have
 * to work in.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = WHOLE_PAGE, fontScale = 0.85f)
class SettingsReaderContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `reader light`() = capture(isDark = false)

    @Test
    fun `reader dark`() = capture(isDark = true)

    @Test
    fun `reader font scale 1_3`() = capture(isDark = false, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "pt-rBR-$WHOLE_PAGE", fontScale = 0.85f)
    fun `reader portuguese`() = capture(isDark = false)

    private fun capture(
        isDark: Boolean,
        fontScale: Float = 1f,
    ) {
        val reader =
            SettingsReaderState(
                toggles =
                    SettingsReaderToggle.entries.associateWith { it.isOnByDefault } +
                        (SettingsReaderToggle.FLASH to true),
                choices =
                    SettingsReaderChoice.entries.associateWith { it.default } +
                        (SettingsReaderChoice.READING_MODE to 4),
                lutName = "warm.cube",
                isHdrAvailable = true,
                isLutAvailable = true,
            )
        val state =
            SettingsUiState(
                lightTheme = Themes.DEFAULT,
                darkTheme = Themes.TOKYO_NIGHT,
                reader = reader,
                modifiedKeys = setOf(SettingsReaderToggle.FLASH.item.key, SettingsReaderChoice.READING_MODE.item.key),
            )

        composeRule.setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TachiTheme(darkTheme = isDark, dynamicColor = false) {
                    SettingsReaderContent(state = state, onEvent = {}, onBack = {})
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }
}

// The page is long; mdpi keeps a capture of all of it at a reasonable file size.
private const val WHOLE_PAGE = "w452dp-h4600dp-mdpi"
