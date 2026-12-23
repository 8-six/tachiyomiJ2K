package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.backup.BackupRestoreCheck
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupOption
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Backup and restore page with automatic backups on, the create dialog with sensitive settings ticked, and the
 * restore dialog listing missing sources and trackers.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = BACKUP_PAGE, fontScale = 0.85f)
class SettingsBackupContentScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `backup light`() = capture(isDark = false)

    @Test
    fun `backup dark`() = capture(isDark = true)

    @Test
    fun `backup font scale 1_3`() = capture(isDark = false, fontScale = 1.3f)

    @Test
    @Config(qualifiers = "pt-rBR-$BACKUP_PAGE", fontScale = 0.85f)
    fun `backup portuguese`() = capture(isDark = false)

    @Test
    fun `create dialog light`() = capture(isDark = false, isDialogOpen = true)

    @Test
    fun `create dialog dark`() = capture(isDark = true, isDialogOpen = true)

    @Test
    @Config(qualifiers = "pt-rBR-$BACKUP_PAGE", fontScale = 0.85f)
    fun `create dialog portuguese font scale 1_3`() = capture(isDark = false, fontScale = 1.3f, isDialogOpen = true)

    @Test
    fun `restore dialog with missing sources light`() = capture(isDark = false, isRestoreOpen = true)

    @Test
    fun `restore dialog with missing sources dark`() = capture(isDark = true, isRestoreOpen = true)

    @Test
    @Config(qualifiers = "pt-rBR-$BACKUP_PAGE", fontScale = 0.85f)
    fun `restore dialog portuguese font scale 1_3`() = capture(isDark = false, fontScale = 1.3f, isRestoreOpen = true)

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        isDark: Boolean,
        fontScale: Float = 1f,
        isDialogOpen: Boolean = false,
        isRestoreOpen: Boolean = false,
    ) {
        val state =
            SettingsUiState(
                backup =
                    SettingsBackupState(
                        choices = mapOf(SettingsBackupChoice.INTERVAL to 24, SettingsBackupChoice.SLOTS to 2),
                        location = "primary:TachiyomiJ2K/backup",
                    ),
                downloads =
                    SettingsDownloadState(location = "primary:TachiyomiJ2K/downloads", usedBytes = 734_003_200L),
                modifiedKeys = setOf(SettingsBackupItems.interval.key),
            )
        val backup =
            SettingsBackupUiState(
                createOptions =
                    (SettingsBackupOption.defaults + SettingsBackupOption.PRIVATE_SETTINGS).takeIf { isDialogOpen },
                restoreUri = "content://backup.tachibk".takeIf { isRestoreOpen },
                restoreCheck =
                    BackupRestoreCheck(
                        missingSources = listOf("MangaDex", "MangaSee"),
                        missingTrackers = listOf("AniList"),
                    ),
            )

        composeRule.setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TachiTheme(darkTheme = isDark, dynamicColor = false) {
                    SettingsBackupContent(
                        state = state,
                        backup = backup,
                        onEvent = {},
                        onAction = {},
                        onBack = {},
                        advanced = SettingsAdvancedUiState(chapterCacheBytes = 48_234_496L),
                    )
                }
            }
        }

        composeRule.waitForIdle()

        // A dialog is a window of its own, which only a capture of the whole screen shows.
        if (isDialogOpen || isRestoreOpen) {
            captureScreenRoboImage()
        } else {
            composeRule.onRoot().captureRoboImage()
        }
    }
}

private const val BACKUP_PAGE = "w452dp-h1100dp-mdpi"
