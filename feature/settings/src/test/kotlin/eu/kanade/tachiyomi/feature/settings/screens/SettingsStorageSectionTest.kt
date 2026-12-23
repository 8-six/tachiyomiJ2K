package eu.kanade.tachiyomi.feature.settings.screens

import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SETTINGS_CLEAN_DOWNLOADS_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.settings.components.SETTINGS_CLEAN_DOWNLOADS_OPTION_TAG
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The storage rows of Settings > Backup and storage: the download folder, its usage and the cleanups. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SettingsStorageSectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val settingsEvents = mutableListOf<SettingsEvent>()

    @Test
    fun `the page asks for the storage size as it opens`() {
        show()

        composeRule.waitForIdle()

        assertTrue(SettingsEvent.DownloadUsageRequested in settingsEvents)
    }

    @Test
    fun `location shows the folder and asks for the storage page`() {
        show(downloads = SettingsDownloadState(location = "primary:Tachi/downloads"))

        composeRule.onNodeWithText("primary:Tachi/downloads").performScrollTo().performClick()

        assertEquals(SettingsEvent.DownloadLocationRequested, settingsEvents.last())
    }

    @Test
    fun `storage usage shows j2k's summary until the size is known, then the total, and opens the storage page`() {
        show(downloads = SettingsDownloadState())

        composeRule.onNodeWithText(string(R.string.storage_usage_summary)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.storage_usage)).performScrollTo().performClick()

        assertEquals(SettingsEvent.StorageUsageRequested, settingsEvents.last())
    }

    @Test
    fun `storage usage shows the size of the downloads`() {
        show(downloads = SettingsDownloadState(usedBytes = 2_048L))

        val size = Formatter.formatShortFileSize(RuntimeEnvironment.getApplication(), 2_048L)

        composeRule.onNodeWithText(string(R.string.storage_usage_total, size)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.storage_usage_summary)).assertDoesNotExist()
    }

    @Test
    fun `clean downloaded chapters keeps orphaned on and sends the picked choices`() {
        val events = show(SettingsAdvancedUiState())

        composeRule.onNodeWithText(string(R.string.clean_up_downloaded_chapters)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.clean_orphaned_downloads)).assertIsDisplayed()
        composeRule.onNodeWithTag(SETTINGS_CLEAN_DOWNLOADS_OPTION_TAG + "0").assertIsNotEnabled().assertIsOn()
        composeRule
            .onNodeWithTag(SETTINGS_CLEAN_DOWNLOADS_OPTION_TAG + "1")
            .assertIsOn()
            .performClick()
            .assertIsOff()
        composeRule
            .onNodeWithTag(SETTINGS_CLEAN_DOWNLOADS_CONFIRM_TAG)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(
            listOf(
                SettingsAdvancedEvent.CleanDownloadedChaptersRequested(
                    isDeletingRead = false,
                    isDeletingNonFavorite = true,
                ),
            ),
            events,
        )
    }

    @Test
    fun `refresh the download cache sends its event and shows what it found once`() {
        val events = show(SettingsAdvancedUiState(foundDownloads = 12))

        composeRule.onNodeWithText("12 downloaded chapters found").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.force_download_cache_refresh)).performScrollTo().performClick()

        assertEquals(
            listOf(SettingsAdvancedEvent.DownloadsFoundShown, SettingsAdvancedEvent.RefreshDownloadsRequested),
            events,
        )
    }

    @Test
    fun `a finished cleanup shows the removed folder count once`() {
        val events = show(SettingsAdvancedUiState(cleanedDownloadFolders = 3))

        val message = RuntimeEnvironment.getApplication().resources.getQuantityString(R.plurals.cleanup_done, 3, 3)

        composeRule.onNodeWithText(message).assertIsDisplayed()
        assertEquals(listOf(SettingsAdvancedEvent.DownloadCleanupResultShown), events)
    }

    @Test
    fun `a cleanup that removed nothing says so once`() {
        val events = show(SettingsAdvancedUiState(cleanedDownloadFolders = 0))

        composeRule.onNodeWithText(string(R.string.no_folders_to_cleanup)).assertIsDisplayed()
        assertEquals(listOf(SettingsAdvancedEvent.DownloadCleanupResultShown), events)
    }

    @Test
    fun `a cleared cache shows the deleted count once`() {
        val events = show(SettingsAdvancedUiState(clearedCacheFiles = 3))

        val message = RuntimeEnvironment.getApplication().resources.getQuantityString(R.plurals.cache_cleared, 3, 3)

        composeRule.onNodeWithText(message).assertIsDisplayed()
        assertEquals(listOf(SettingsAdvancedEvent.ChapterCacheResultShown), events)
    }

    @Test
    fun `the cache rows show the cache size and send their events`() {
        val events = show(SettingsAdvancedUiState(chapterCacheBytes = 0L))

        composeRule
            .onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.used_, "0 B"))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.clear_chapter_cache)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.clear_cover_cache)).performScrollTo().performClick()

        assertEquals(
            listOf(SettingsAdvancedEvent.ClearChapterCacheRequested, SettingsAdvancedEvent.ClearCoverCacheRequested),
            events,
        )
    }

    private fun show(
        advanced: SettingsAdvancedUiState = SettingsAdvancedUiState(),
        downloads: SettingsDownloadState = SettingsDownloadState(),
    ): List<SettingsAdvancedEvent> {
        val events = mutableListOf<SettingsAdvancedEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsBackupContent(
                    state = SettingsUiState(downloads = downloads),
                    backup = SettingsBackupUiState(),
                    onEvent = { event -> settingsEvents += event },
                    onAction = {},
                    onBack = {},
                    advanced = advanced,
                    onAdvancedEvent = { event -> events += event },
                )
            }
        }

        return events
    }

    private fun string(
        @StringRes id: Int,
        vararg args: Any,
    ): String = RuntimeEnvironment.getApplication().getString(id, *args)
}
