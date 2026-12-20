package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTonalElevationEnabled
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class TachiThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `night mode dark wins over a light system`() {
        var appearance: TachiAppearance? = null

        showTheme(darkTheme = false, nightMode = ThemeNightMode.DARK) {
            appearance = LocalTachiAppearance.current
        }

        assertTrue(checkNotNull(appearance).isDark)
    }

    @Test
    fun `night mode light wins over a dark system`() {
        var appearance: TachiAppearance? = null

        showTheme(darkTheme = true, nightMode = ThemeNightMode.LIGHT) {
            appearance = LocalTachiAppearance.current
        }

        assertFalse(checkNotNull(appearance).isDark)
    }

    @Test
    fun `Yotsuba stays light while following the system`() {
        var appearance: TachiAppearance? = null

        showTheme(
            darkTheme = true,
            theme = Themes.YOTSUBA,
            nightMode = ThemeNightMode.FOLLOW_SYSTEM,
        ) {
            appearance = LocalTachiAppearance.current
        }

        assertFalse(checkNotNull(appearance).isDark)
    }

    @Test
    fun `AMOLED applies only in dark mode`() {
        var lightAppearance: TachiAppearance? = null

        showTheme(darkTheme = false, amoled = true) {
            lightAppearance = LocalTachiAppearance.current
        }

        assertFalse(checkNotNull(lightAppearance).isAmoled)
    }

    @Test
    fun `AMOLED is exposed in dark appearance`() {
        var appearance: TachiAppearance? = null

        showTheme(darkTheme = true, amoled = true) {
            appearance = LocalTachiAppearance.current
        }

        assertTrue(checkNotNull(appearance).isAmoled)
    }

    @Test
    fun `AMOLED surfaces ignore tonal elevation`() {
        var isTonalElevationEnabled = true

        composeRule.setContent {
            TachiTheme(
                darkTheme = true,
                dynamicColor = false,
                theme = Themes.DEFAULT,
                nightMode = ThemeNightMode.DARK,
                amoled = true,
            ) {
                isTonalElevationEnabled = LocalTonalElevationEnabled.current
                Surface(
                    modifier = Modifier.size(48.dp).testTag(AMOLED_SURFACE_TAG),
                    tonalElevation = 3.dp,
                ) {}
            }
        }

        composeRule.waitForIdle()
        val image = composeRule.onNodeWithTag(AMOLED_SURFACE_TAG).captureToImage()
        val center = image.toPixelMap()[image.width / 2, image.height / 2]

        assertFalse(isTonalElevationEnabled)
        assertEquals(Color.Black, center)
    }

    @Test
    fun `density drives spacing tokens and corners drive shapes`() {
        var spacing: TachiSpacing? = null
        var shape = 0f

        composeRule.setContent {
            TachiTheme(
                darkTheme = false,
                dynamicColor = false,
                corners = ThemeCorners.SQUARE,
                density = ThemeDensity.COMPACT,
            ) {
                spacing = LocalTachiSpacing.current
                shape = LocalTachiAppearance.current.corners.scale
                Text("content")
            }
        }

        composeRule.onNodeWithText("content").assertExists()
        assertEquals(TachiSpacing.forDensity(ThemeDensity.COMPACT), spacing)
        assertEquals(ThemeCorners.SQUARE.scale, shape)
        assertTrue(spacing != TachiSpacing.forDensity(ThemeDensity.SPACIOUS))
    }

    private fun showTheme(
        darkTheme: Boolean,
        theme: Themes = Themes.DEFAULT,
        nightMode: ThemeNightMode = ThemeNightMode.FOLLOW_SYSTEM,
        amoled: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            TachiTheme(
                darkTheme = darkTheme,
                dynamicColor = false,
                theme = theme,
                nightMode = nightMode,
                amoled = amoled,
            ) {
                content()
                Text("content")
            }
        }

        composeRule.waitForIdle()
    }

    private companion object {
        const val AMOLED_SURFACE_TAG = "amoled_surface"
    }
}
