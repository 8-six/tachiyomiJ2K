package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelColor
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFont
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFontStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelState
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Novel tab of the Reader page, in the paged mode with two changed rows, in each look settings work in. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = NOVEL_PAGE, fontScale = 0.85f)
class SettingsNovelReaderContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `novel reader light`() = capture(isDark = false)

    @Test
    fun `novel reader dark`() = capture(isDark = true)

    @Test
    fun `novel reader font scale 1_3`() = capture(isDark = false, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "pt-rBR-$NOVEL_PAGE", fontScale = 0.85f)
    fun `novel reader portuguese`() = capture(isDark = false)

    private fun capture(
        isDark: Boolean,
        fontScale: Float = 1f,
    ) {
        val novel =
            SettingsNovelState(
                toggles =
                    SettingsNovelToggle.entries.associateWith { it.isOnByDefault } +
                        (SettingsNovelToggle.BIONIC_READING to true),
                choices =
                    SettingsNovelChoice.entries.associateWith { it.default } +
                        (SettingsNovelChoice.READING_MODE to 2) + (SettingsNovelChoice.THEME to THEME_CUSTOM),
                importedFonts = listOf(SettingsNovelFont(name = "Book_Face.ttf", label = "Book Face")),
                fontStatus = SettingsNovelFontStatus.TOO_LARGE,
                colors =
                    mapOf(
                        SettingsNovelColor.BACKGROUND to SettingsNovelColor.BACKGROUND.default,
                        SettingsNovelColor.TEXT to LOW_CONTRAST_TEXT,
                    ),
            )
        val state =
            SettingsUiState(
                lightTheme = Themes.DEFAULT,
                darkTheme = Themes.TOKYO_NIGHT,
                novel = novel,
                modifiedKeys =
                    setOf(SettingsNovelToggle.BIONIC_READING.item.key, SettingsNovelChoice.READING_MODE.item.key) +
                        SettingsNovelColor.TEXT.item.key,
            )

        composeRule.setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TachiTheme(darkTheme = isDark, dynamicColor = false) {
                    SettingsReaderContent(
                        state = state,
                        onEvent = {},
                        onBack = {},
                        initialTab = SettingsReaderTab.NOVEL,
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }
}

private const val THEME_CUSTOM = 5
private const val LOW_CONTRAST_TEXT = 0xFFB8D8B0.toInt()
private const val NOVEL_PAGE = "w452dp-h2400dp-mdpi"
