package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.LibraryOverview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.more.state.AboutInfo
import eu.kanade.tachiyomi.feature.more.state.MoreUiState
import eu.kanade.tachiyomi.feature.more.state.StatsDay
import eu.kanade.tachiyomi.feature.more.state.StatsLabel
import eu.kanade.tachiyomi.feature.more.state.StatsSlice
import eu.kanade.tachiyomi.feature.more.state.StatsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MoreScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val stats =
        StatsUiState(
            isLoading = false,
            overview =
                LibraryOverview(
                    works = 42,
                    localWorks = 3,
                    chapters = 3210,
                    readChapters = 1850,
                    trackedWorks = 17,
                    sources = 6,
                    readDuration = 93_600_000L,
                ),
            statuses =
                listOf(
                    StatsSlice(StatsLabel.Status(1), 25L),
                    StatsSlice(StatsLabel.Status(2), 12L),
                    StatsSlice(StatsLabel.Status(6), 5L),
                ),
            kinds =
                listOf(
                    StatsSlice(StatsLabel.Kind(MediaKind.MANGA), 36L),
                    StatsSlice(StatsLabel.Kind(MediaKind.NOVEL), 6L),
                ),
            sources =
                listOf(
                    StatsSlice(StatsLabel.Named("MangaDex"), 30L),
                    StatsSlice(StatsLabel.Named("Local"), 3L),
                ),
            trackers = listOf(StatsSlice(StatsLabel.Named("AniList"), 17L, meanScore = 78.5)),
            days =
                (0..6).map { offset ->
                    StatsDay(LocalDate.of(2026, 1, 1 + offset), chapters = offset * 2, readDuration = 0L)
                },
        )

    @Test
    fun moreLight() = capture { More() }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun moreDark() = capture(darkTheme = true) { More() }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun morePortuguese() = capture { More() }

    @Test
    fun moreLargeFont() = capture(fontScale = LARGE_FONT) { More() }

    @Test
    fun aboutLight() = capture { About() }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun aboutDark() = capture(darkTheme = true) { About() }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun aboutPortuguese() = capture { About() }

    @Test
    fun aboutLargeFont() = capture(fontScale = LARGE_FONT) { About() }

    @Test
    fun statsLight() = capture { Stats(stats) }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun statsDark() = capture(darkTheme = true) { Stats(stats) }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun statsPortuguese() = capture { Stats(stats) }

    @Test
    fun statsLargeFont() = capture(fontScale = LARGE_FONT) { Stats(stats) }

    @Test
    fun statsEmpty() = capture { Stats(StatsUiState(isLoading = false)) }

    @Test
    fun statsFailed() = capture { Stats(StatsUiState(isLoading = false, isLoadFailed = true)) }

    @Composable
    private fun More() {
        MoreContent(
            state = MoreUiState(isIncognito = true),
            versionName = "1.8.0",
            actions =
                MoreActions(
                    onIncognitoChange = {},
                    onDownloadsClick = {},
                    onCategoriesClick = {},
                    onStatisticsClick = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onHelpClick = {},
                ),
            onBack = {},
        )
    }

    @Composable
    private fun About() {
        AboutContent(
            info =
                AboutInfo(
                    versionName = "1.8.0",
                    buildType = "debug",
                    buildTime = "2026-12-18 10:00",
                    commitSha = "e510dc5f1",
                ),
            onLinkClick = {},
            onCheckForUpdates = {},
            onLicensesClick = {},
            onBack = {},
        )
    }

    @Composable
    private fun Stats(state: StatsUiState) {
        StatsContent(state = state, onRetry = {}, onOpenDetails = {}, onBack = {})
    }

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) { content() }
            }
        }

        composeRule.onRoot().captureRoboImage()
    }

    private companion object {
        const val LARGE_FONT = 1.3f
    }
}
