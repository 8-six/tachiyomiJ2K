package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import eu.kanade.tachiyomi.core.ui.R as UiR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class StatsDetailsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun statsDetailsLight() = capture(StatsDetailsSamples.byType)

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun statsDetailsDark() = capture(StatsDetailsSamples.byType, darkTheme = true)

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun statsDetailsPortuguese() = capture(StatsDetailsSamples.byType)

    @Test
    fun statsDetailsLargeFont() = capture(StatsDetailsSamples.byType, fontScale = LARGE_FONT)

    @Test
    fun statsDetailsWeek() = capture(StatsDetailsSamples.week)

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun statsDetailsWeekPortuguese() = capture(StatsDetailsSamples.week)

    @Test
    fun statsDetailsSearch() = capture(StatsDetailsSamples.byType, openSearch = true)

    @Test
    fun statsDetailsSearchLargeFont() = capture(StatsDetailsSamples.byType, openSearch = true, fontScale = LARGE_FONT)

    private fun capture(
        state: StatsDetailsUiState,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        openSearch: Boolean = false,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    StatsDetailsContent(
                        state = state,
                        onEvent = {},
                        onBack = {},
                        onOpenWork = {},
                        onOpenLibrary = { _, _ -> },
                    )
                }
            }
        }

        if (openSearch) {
            val search = RuntimeEnvironment.getApplication().getString(UiR.string.ui_search)

            composeRule.onNodeWithContentDescription(search).performClick()
            composeRule.onNode(hasSetTextAction()).performTextInput("webtoon")
            composeRule.waitForIdle()
        }

        composeRule.onRoot().captureRoboImage()
    }

    private companion object {
        const val LARGE_FONT = 1.3f
    }
}
