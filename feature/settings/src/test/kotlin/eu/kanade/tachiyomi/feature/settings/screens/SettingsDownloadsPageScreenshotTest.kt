package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The whole Downloads page with every conditional row shown, three changed rows and a sized folder. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DOWNLOADS_PAGE, fontScale = 0.85f)
class SettingsDownloadsPageScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `downloads light`() = capture(isDark = false)

    @Test
    fun `downloads dark`() = capture(isDark = true)

    @Test
    fun `downloads font scale 1_3`() = capture(isDark = false, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "pt-rBR-$DOWNLOADS_PAGE", fontScale = 0.85f)
    fun `downloads portuguese`() = capture(isDark = false)

    private fun capture(
        isDark: Boolean,
        fontScale: Float = 1f,
    ) {
        val downloads =
            SettingsDownloadState(
                toggles =
                    SettingsDownloadToggle.entries.associateWith { it.isOnByDefault } +
                        (SettingsDownloadToggle.DOWNLOAD_NEW to true),
                choices =
                    SettingsDownloadChoice.entries.associateWith { it.default } +
                        (SettingsDownloadChoice.REMOVE_AFTER_READ to 1) +
                        (SettingsDownloadChoice.CONCURRENT_PAGES to 10),
                location = "primary:TachiyomiJ2K/downloads",
                usedBytes = 734_003_200L,
                downloadNewCategories = setOf("1"),
            )
        val state =
            SettingsUiState(
                downloads = downloads,
                library = SettingsLibraryState(categories = listOf(SettingsLibraryCategory(id = 1, name = "Reading"))),
                modifiedKeys =
                    setOf(
                        SettingsDownloadToggle.DOWNLOAD_NEW.item.key,
                        SettingsDownloadChoice.REMOVE_AFTER_READ.item.key,
                        SettingsDownloadChoice.CONCURRENT_PAGES.item.key,
                    ),
            )

        composeRule.setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TachiTheme(darkTheme = isDark, dynamicColor = false) {
                    SettingsSourcesContent(
                        state = state,
                        onEvent = {},
                        onBack = {},
                        initialTab = SettingsSourcesTab.DOWNLOADS,
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }
}

private const val DOWNLOADS_PAGE = "w452dp-h1400dp-mdpi"
