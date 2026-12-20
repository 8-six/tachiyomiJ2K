package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSource
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ClearDatabaseScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `english light`() {
        capture(darkTheme = false)
    }

    @Test
    fun `english dark`() {
        capture(darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `portuguese font scale`() {
        capture(darkTheme = false, fontScale = 1.3f)
    }

    @Test
    fun `english confirmation`() {
        capture(darkTheme = false, state = LISTED.copy(isConfirmVisible = true))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `portuguese empty`() {
        capture(darkTheme = true, state = ClearDatabaseUiState(isLoading = false))
    }

    private fun capture(
        darkTheme: Boolean,
        fontScale: Float? = null,
        state: ClearDatabaseUiState = LISTED,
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
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    ClearDatabaseScreen(state = state, onEvent = {}, onBack = {})
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }

    private companion object {
        val LISTED =
            ClearDatabaseUiState(
                isLoading = false,
                sources =
                    listOf(
                        ClearDatabaseSource(id = 1L, name = "Bato.to", works = 1L, isInstalled = true),
                        ClearDatabaseSource(id = 2L, name = "MangaDex", works = 128L, isInstalled = true),
                        ClearDatabaseSource(id = 3L, name = "8712454358512", works = 6L, isInstalled = false),
                    ),
                selected = setOf(2L, 3L),
            )
    }
}
