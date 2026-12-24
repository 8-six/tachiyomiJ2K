package eu.kanade.tachiyomi.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.ui.main.components.PlaceholderScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MainContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shell renders light theme`() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT)
    }

    @Test
    fun `shell renders dark theme`() {
        capture(dark = true, nightMode = ThemeNightMode.DARK)
    }

    @Test
    fun `shell renders amoled theme`() {
        capture(dark = true, nightMode = ThemeNightMode.DARK, amoled = true)
    }

    @Test
    fun `shell renders medium font scale`() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT, fontScale = 1.3f)
    }

    @Test
    fun `shell renders full labels at font scale 2`() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT, fontScale = 2f)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `shell renders full Portuguese labels at font scale 2`() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT, fontScale = 2f)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w1280dp-h600dp-mdpi", fontScale = 0.85f)
    fun `side rail renders full Portuguese labels at font scale 2`() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT, fontScale = 2f)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", fontScale = 1f)
    fun `phone in landscape keeps the narrow rail`() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", fontScale = 1f)
    fun `narrow rail marks updates and downloads`() {
        capture(
            dark = true,
            nightMode = ThemeNightMode.DARK,
            badges = MainBadges(extensionUpdates = 12, hasDownloadQueue = true),
        )
    }

    @Test
    fun `bottom bar marks updates and downloads`() {
        capture(
            dark = false,
            nightMode = ThemeNightMode.LIGHT,
            badges = MainBadges(extensionUpdates = 12, hasDownloadQueue = true),
        )
    }

    @Suppress("LongParameterList") // Each capture groups the theme parameters of a named UI scenario.
    private fun capture(
        dark: Boolean,
        nightMode: ThemeNightMode,
        amoled: Boolean = false,
        fontScale: Float? = null,
        badges: MainBadges = MainBadges(),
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
                TachiTheme(
                    darkTheme = dark,
                    dynamicColor = false,
                    theme = Themes.DEFAULT,
                    nightMode = nightMode,
                    amoled = amoled,
                ) {
                    MainContent(
                        state = MainUiState(isNovelAvailable = true, badges = badges),
                        destination = MainDestination.LIBRARY,
                        onEvent = {},
                        onDestinationSelect = {},
                    ) {
                        // As a tab page of the display, which keeps its content above the bar.
                        NavigationPage(isTabPage = true) {
                            Box(modifier = Modifier.bottomBarPadding()) {
                                PlaceholderScaffold(
                                    titleRes = R.string.library,
                                    messageRes = R.string.recents_placeholder,
                                )
                            }
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }
}
