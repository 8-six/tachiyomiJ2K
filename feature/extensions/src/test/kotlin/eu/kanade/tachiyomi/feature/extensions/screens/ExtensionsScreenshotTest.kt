package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.DRAWER_STRIP_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_FILTER_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_MORE_TAG
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.InstallProgress
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import eu.kanade.tachiyomi.feature.extensions.state.KindFilter
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ExtensionsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun listLight() {
        show(EXTENSIONS_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun listDark() {
        show(EXTENSIONS_STATE, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun listPortuguese() {
        show(EXTENSIONS_STATE_PORTUGUESE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun listLargeFont() {
        show(EXTENSIONS_STATE.copy(isRefreshing = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun listInstalling() {
        show(
            EXTENSIONS_STATE.copy(
                kind = KindFilter.MANGA,
                steps = mapOf(KOMGA.id to InstallStep.DOWNLOADING, OUTDATED.id to InstallStep.ERROR),
                installing = InstallProgress(name = "Komga", isUpdate = true, position = 1, total = 2),
            ),
        )
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun listSearch() {
        show(EXTENSIONS_STATE.copy(query = "a"))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun drawerLight() {
        show(EXTENSIONS_STATE.copy(steps = mapOf(WEBTOONS.id to InstallStep.ERROR)))
        press(DRAWER_STRIP_TAG)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+pt-rBR-night", fontScale = 0.85f)
    fun drawerDark() {
        val groups = EXTENSIONS_STATE_PORTUGUESE.groups

        // Nothing has a new version.
        show(
            EXTENSIONS_STATE_PORTUGUESE.copy(groups = groups.copy(installed = groups.installed.takeLast(2))),
            darkTheme = true,
        )
        press(DRAWER_STRIP_TAG)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun listFilter() {
        show(EXTENSIONS_STATE)
        open(EXTENSIONS_FILTER_TAG)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun listMenu() {
        show(EXTENSIONS_STATE)
        open(EXTENSIONS_MORE_TAG)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @Test
    fun listEmpty() {
        show(ExtensionsUiState(isLoading = false, query = "zzz"))
        composeRule.onRoot().captureRoboImage()
    }

    private fun press(tag: String) {
        composeRule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
    }

    private fun show(
        state: ExtensionsUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface {
                    ExtensionsContent(
                        state = state,
                        repos = ONE_REPO_STATE,
                        onEvent = {},
                        onRepoEvent = {},
                    )
                }
            }
        }
    }

    // A touch would leave its ripple in the image, never the same twice.
    private fun open(tag: String) {
        // An icon button's tag is on the tooltip around it.
        val tagged = hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag))

        composeRule.onNode(hasClickAction() and tagged).performSemanticsAction(SemanticsActions.OnClick)
    }
}
