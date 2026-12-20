package eu.kanade.tachiyomi.feature.settings.screens

import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SETTINGS_CLEAN_DOWNLOADS_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.settings.components.SETTINGS_CLEAN_DOWNLOADS_OPTION_TAG
import eu.kanade.tachiyomi.feature.settings.state.LibraryRefreshTarget
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedNotice
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SettingsAdvancedContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `advanced screen shows the import item and forwards item and back clicks`() {
        var imports = 0
        var backs = 0

        show(onImportLegacy = { imports += 1 }, onBack = { backs += 1 })

        composeRule.onNodeWithText(string(R.string.settings_advanced)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy_summary)).assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.settings_import_legacy)).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.back)).performClick()

        assertEquals(1, imports)
        assertEquals(1, backs)
    }

    @Test
    fun `clear webview data asks first and confirms through the dialog`() {
        val events = mutableListOf<SettingsAdvancedEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAdvancedContent(
                    onImportLegacy = {},
                    onBack = {},
                    state = SettingsAdvancedUiState(isClearWebViewConfirmVisible = true),
                    onEvent = { event -> events += event },
                )
            }
        }

        composeRule.onNodeWithText(string(R.string.clear_webview_data_summary)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.clear_webview_data_confirm)).assertIsDisplayed()
        composeRule.onNodeWithTag(SETTINGS_CLEAR_WEBVIEW_CONFIRM_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(
            listOf(SettingsAdvancedEvent.ClearWebViewRequested, SettingsAdvancedEvent.ClearWebViewConfirmed),
            events,
        )
    }

    @Test
    fun `the data rows show the cache size and send their events`() {
        val events = mutableListOf<SettingsAdvancedEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAdvancedContent(
                    onImportLegacy = {},
                    onBack = {},
                    state = SettingsAdvancedUiState(chapterCacheBytes = 0L),
                    onEvent = { event -> events += event },
                )
            }
        }

        composeRule
            .onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.used_, "0 B"))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.clear_chapter_cache)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.clear_database)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.refresh_library_covers)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.refresh_library_metadata)).performScrollTo().performClick()

        assertEquals(
            listOf(
                SettingsAdvancedEvent.ClearChapterCacheRequested,
                SettingsAdvancedEvent.ClearDatabaseOpened,
                SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.COVERS),
                SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.METADATA),
            ),
            events,
        )
    }

    @Test
    fun `clean downloaded chapters keeps orphaned on and sends the picked choices`() {
        val events = showWithEvents(SettingsAdvancedUiState())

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
    fun `a finished cleanup shows the removed folder count once`() {
        val events = showWithEvents(SettingsAdvancedUiState(cleanedDownloadFolders = 3))

        val message = RuntimeEnvironment.getApplication().resources.getQuantityString(R.plurals.cleanup_done, 3, 3)

        composeRule.onNodeWithText(message).assertIsDisplayed()
        assertEquals(listOf(SettingsAdvancedEvent.DownloadCleanupResultShown), events)
    }

    @Test
    fun `a cleanup that removed nothing says so once`() {
        val events = showWithEvents(SettingsAdvancedUiState(cleanedDownloadFolders = 0))

        composeRule.onNodeWithText(string(R.string.no_folders_to_cleanup)).assertIsDisplayed()
        assertEquals(listOf(SettingsAdvancedEvent.DownloadCleanupResultShown), events)
    }

    @Test
    fun `a cleared cache shows the deleted count once`() {
        val events = mutableListOf<SettingsAdvancedEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAdvancedContent(
                    onImportLegacy = {},
                    onBack = {},
                    state = SettingsAdvancedUiState(clearedCacheFiles = 3),
                    onEvent = { event -> events += event },
                )
            }
        }

        val message = RuntimeEnvironment.getApplication().resources.getQuantityString(R.plurals.cache_cleared, 3, 3)

        composeRule.onNodeWithText(message).assertIsDisplayed()
        assertEquals(listOf(SettingsAdvancedEvent.ChapterCacheResultShown), events)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `advanced screen uses Portuguese labels`() {
        show()

        composeRule.onNodeWithText(string(R.string.settings_advanced)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy_summary)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.clear_webview_data)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.label_background_activity)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.network)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the DoH row keeps J2K's provider numbers`() {
        val events = showWithEvents(SettingsAdvancedUiState())

        composeRule.onNodeWithText(string(R.string.doh)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.quad9)).performClick()

        assertEquals(listOf(SettingsAdvancedEvent.DohProviderChanged(4)), events)
    }

    @Test
    fun `a changed DoH provider shows its name and restores to off`() {
        val events = showWithEvents(SettingsAdvancedUiState(dohProvider = 2))

        composeRule.onNodeWithText(string(R.string.google)).performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription(string(R.string.restore_default_, string(R.string.disabled)))
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(listOf(SettingsAdvancedEvent.DohProviderRestored), events)
    }

    @Test
    fun `the user agent row edits the value and restores the default`() {
        val events = showWithEvents(SettingsAdvancedUiState(userAgent = "Tachi/1.0", isUserAgentModified = true))

        composeRule.onNodeWithText("Tachi/1.0").performScrollTo().performClick()
        composeRule.onNodeWithTag(SETTINGS_USER_AGENT_FIELD_TAG).performTextReplacement("Tachi/2.0")
        composeRule.onNodeWithTag(SETTINGS_USER_AGENT_SAVE_TAG).assertHeightIsAtLeast(48.dp).performClick()
        composeRule
            .onNodeWithContentDescription(string(R.string.restore_default))
            .performScrollTo()
            .performClick()

        assertEquals(
            listOf(SettingsAdvancedEvent.UserAgentChanged("Tachi/2.0"), SettingsAdvancedEvent.UserAgentRestored),
            events,
        )
    }

    @Test
    fun `the default user agent has no restore button`() {
        showWithEvents(SettingsAdvancedUiState())

        composeRule.onNodeWithText(string(R.string.user_agent_string)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.restore_default)).assertDoesNotExist()
    }

    @Test
    fun `battery optimization opens the system list`() {
        show()

        composeRule.onNodeWithText(string(R.string.disable_battery_optimization)).performScrollTo().performClick()

        val started = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity

        assertEquals(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, started?.action)
    }

    @Test
    fun `don't kill my app opens the website`() {
        val opened = mutableListOf<String>()
        val handler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                TachiTheme(dynamicColor = false) {
                    SettingsAdvancedContent(onImportLegacy = {}, onBack = {})
                }
            }
        }

        composeRule.onNodeWithText(string(R.string.dont_kill_my_app)).performScrollTo().performClick()

        assertEquals(listOf("https://dontkillmyapp.com/"), opened)
    }

    @Test
    fun `the debug rows dump the logs and open debug info`() {
        val events = showWithEvents(SettingsAdvancedUiState())

        composeRule.onNodeWithText(string(R.string.saves_error_logs)).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText(string(R.string.dump_crash_logs)).performClick()
        composeRule.onNodeWithText(string(R.string.pref_debug_info)).performClick()

        assertEquals(
            listOf(SettingsAdvancedEvent.DumpLogsRequested, SettingsAdvancedEvent.DebugInfoOpened),
            events,
        )
    }

    @Test
    fun `a dump in progress says so and a failed one shows the error once`() {
        val events =
            showWithEvents(SettingsAdvancedUiState(isDumpingLogs = true, notice = SettingsAdvancedNotice.LOGS_FAILED))

        composeRule.onNodeWithText(string(R.string.dumping_crash_logs)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.failed_to_get_logs)).assertIsDisplayed()
        assertEquals(listOf(SettingsAdvancedEvent.NoticeShown), events)
    }

    @Test
    fun `a dumped log opens the share sheet once`() {
        val events = showWithEvents(SettingsAdvancedUiState(sharedLog = "content://tachi.test/logs/log.txt"))

        composeRule.waitForIdle()

        val chooser = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals(listOf(SettingsAdvancedEvent.LogShared), events)
    }

    @Test
    fun `a search hit scrolls the network row into view`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAdvancedContent(
                    onImportLegacy = {},
                    onBack = {},
                    highlightKey = SettingsAdvancedItems.userAgent.key,
                )
            }
        }

        composeRule.onNodeWithText(string(R.string.user_agent_string)).assertIsDisplayed()
    }

    private fun showWithEvents(state: SettingsAdvancedUiState): List<SettingsAdvancedEvent> {
        val events = mutableListOf<SettingsAdvancedEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAdvancedContent(
                    onImportLegacy = {},
                    onBack = {},
                    state = state,
                    onEvent = { event -> events += event },
                )
            }
        }

        return events
    }

    private fun show(
        onImportLegacy: () -> Unit = {},
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAdvancedContent(
                    onImportLegacy = onImportLegacy,
                    onBack = onBack,
                )
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)

    private fun string(
        @StringRes id: Int,
        argument: String,
    ): String = RuntimeEnvironment.getApplication().getString(id, argument)
}
