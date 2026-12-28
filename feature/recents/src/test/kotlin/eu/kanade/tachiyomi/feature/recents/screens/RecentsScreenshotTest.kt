package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_KIND_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_SHOW_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_TAG
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_MORE_TAG
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.feature.recents.state.TOMORROW_KEY
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class RecentsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened =
        RECENTS_STATE.copy(
            openKeys = setOf(TOMORROW_KEY, FRIEREN_ITEM.key),
            isJoined = true,
            isSwipeTipPending = true,
        )

    @Test
    fun recentsLight() {
        show(RECENTS_STATE.copy(queue = QUEUE))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun recentsDark() {
        show(RECENTS_STATE.copy(queue = QUEUE), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsOpenLight() {
        show(opened)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun recentsOpenDark() {
        show(opened, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi")
    fun recentsPortuguese() {
        show(RECENTS_STATE.copy(queue = QUEUE))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun recentsFontScale13() {
        show(opened.copy(queue = QUEUE))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsOneTomorrow() {
        show(RECENTS_STATE.copy(tomorrow = RECENTS_STATE.tomorrow.take(1)))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsEmpty() {
        show(RecentsUiState(today = TODAY, isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsNoResults() {
        show(RecentsUiState(today = TODAY, isLoading = false, query = "zzz"))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsError() {
        show(RecentsUiState(today = TODAY, isLoading = false, hasError = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi")
    @OptIn(ExperimentalRoborazziApi::class)
    fun recentsMenu() {
        show(RECENTS_STATE)
        composeRule.press(RECENTS_MORE_TAG)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi")
    @OptIn(ExperimentalRoborazziApi::class)
    fun recentsFilter() {
        show(RECENTS_STATE)
        composeRule.press(RECENTS_FILTER_TAG)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi")
    @OptIn(ExperimentalRoborazziApi::class)
    fun recentsFilterShow() {
        show(RECENTS_STATE)
        composeRule.press(RECENTS_FILTER_TAG)
        composeRule.waitForIdle()
        composeRule.press(RECENTS_FILTER_SHOW_TAG)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi")
    @OptIn(ExperimentalRoborazziApi::class)
    fun recentsFilterKind() {
        show(RECENTS_STATE)
        composeRule.press(RECENTS_FILTER_TAG)
        composeRule.waitForIdle()
        composeRule.press(RECENTS_FILTER_KIND_TAG)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    private fun show(
        state: RecentsUiState,
        darkTheme: Boolean = false,
    ) = composeRule.setRecentsContent(darkTheme) {
        RecentsContent(state = state, onEvent = {}, links = RecentsLinks())
    }
}
