package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.TestRepos
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ReposScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun reposLight() {
        show(REPOS_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun reposDark() {
        show(REPOS_STATE, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun reposPortuguese() {
        show(REPOS_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun reposLargeFont() {
        show(REPOS_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun reposEmpty() {
        show(ReposUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun reposAddDialog() {
        show(REPOS_ADD_STATE)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun reposMenu() {
        show(REPOS_STATE)
        composeRule
            .onNodeWithContentDescription("Options of ${TestRepos.keiyoushi.title}")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun reposEditDialogError() {
        show(REPOS_EDITOR_STATE)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    private fun show(
        state: ReposUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                ExtensionsContent(
                    state = ExtensionsUiState(isLoading = false),
                    repos = state,
                    onEvent = {},
                    onRepoEvent = {},
                )
            }
        }
    }
}
