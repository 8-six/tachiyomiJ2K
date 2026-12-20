package eu.kanade.tachiyomi.core.ui.screenshots

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.ui.cover.COVER_SUCCESS_TAG
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ComponentShowcaseTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showcaseLight() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT)
    }

    @Test
    fun showcaseDark() {
        capture(dark = true, nightMode = ThemeNightMode.DARK)
    }

    @Test
    fun showcaseAmoled() {
        capture(dark = true, nightMode = ThemeNightMode.DARK, amoled = true)
    }

    @Test
    fun showcaseContrast() {
        capture(
            dark = false,
            nightMode = ThemeNightMode.LIGHT,
            contrast = ThemeContrast.HIGH,
        )
    }

    @Test
    fun showcaseFontScale13() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT, fontScale = 1.3f)
    }

    @Test
    fun showcaseFontScale20() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT, fontScale = 2f)
    }

    @Test
    fun statesLight() {
        capture(dark = false, nightMode = ThemeNightMode.LIGHT, states = true)
    }

    // Each argument is one axis of the screenshot matrix.
    @Suppress("LongParameterList")
    private fun capture(
        dark: Boolean,
        nightMode: ThemeNightMode,
        amoled: Boolean = false,
        contrast: ThemeContrast = ThemeContrast.STANDARD,
        fontScale: Float? = null,
        states: Boolean = false,
    ) {
        if (states) {
            composeRule.mainClock.autoAdvance = false
        }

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
                    contrast = contrast,
                ) {
                    if (states) StatesShowcase() else ComponentShowcase()
                }
            }
        }

        if (!states) {
            composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) {
                composeRule.onAllNodesWithTag(COVER_SUCCESS_TAG).fetchSemanticsNodes().isNotEmpty()
            }
        }

        composeRule.onRoot().captureRoboImage()
    }

    private companion object {
        const val WAIT_MILLIS = 5_000L
    }
}
