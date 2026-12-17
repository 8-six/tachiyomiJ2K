package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class LocalFoldersScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localFoldersLight() {
        show(LocalFoldersContentTest.LOADED)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun localFoldersDark() {
        show(LocalFoldersContentTest.LOADED, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun localFoldersEmptyFontScale13() {
        show(LocalFoldersUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: LocalFoldersUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                LocalFoldersContent(state = state, onEvent = {}, onAddClick = {}, onBack = {})
            }
        }
    }
}
