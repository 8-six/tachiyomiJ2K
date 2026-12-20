package eu.kanade.tachiyomi.ui.importlegacy

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LegacyImportDialogContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `available english light`() {
        capture(state = LegacyImportUiState.Available(works = 12, categories = 3))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `available portuguese light`() {
        capture(state = LegacyImportUiState.Available(works = 12, categories = 3))
    }

    @Test
    fun `available english dark`() {
        capture(state = LegacyImportUiState.Available(works = 12, categories = 3), darkTheme = true)
    }

    @Test
    fun `available english amoled`() {
        capture(
            state = LegacyImportUiState.Available(works = 12, categories = 3),
            darkTheme = true,
            amoled = true,
        )
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `available portuguese font scale two`() {
        capture(
            state = LegacyImportUiState.Available(works = 12, categories = 3),
            fontScale = 2f,
        )
    }

    @Test
    fun `checking english light`() {
        capture(state = LegacyImportUiState.Checking)
    }

    @Test
    fun `importing english light`() {
        capture(state = LegacyImportUiState.Importing)
    }

    @Test
    fun `done english light`() {
        capture(
            state = LegacyImportUiState.Done(report = legacyImportReport(works = 3, chapters = 7, ignored = 2)),
        )
    }

    @Test
    fun `failed english light`() {
        capture(state = LegacyImportUiState.Failed(error = LegacyImportError.Locked))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `failed portuguese light`() {
        capture(state = LegacyImportUiState.Failed(error = LegacyImportError.UnsupportedVersion(version = 31)))
    }

    @Test
    fun `not found english light`() {
        capture(state = LegacyImportUiState.NotFound)
    }

    private fun capture(
        state: LegacyImportUiState,
        darkTheme: Boolean = false,
        amoled: Boolean = false,
        fontScale: Float = 1f,
    ) {
        // The dialog has its own window, which reads the system font scale and ignores LocalDensity.
        RuntimeEnvironment.setFontScale(fontScale)
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false, amoled = amoled) {
                LegacyImportDialogContent(state = state, onEvent = {})
            }
        }

        composeRule.onNode(isDialog()).captureRoboImage()
    }
}
