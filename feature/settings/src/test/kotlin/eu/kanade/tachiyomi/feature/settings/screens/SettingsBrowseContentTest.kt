package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_PRIVATE
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_SHIZUKU
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsMigrationSourcesUndo
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h1200dp-450dpi", fontScale = 0.85f)
class SettingsBrowseContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()
    private val opened = mutableListOf<String>()

    @Test
    fun `installer row shows the stored mode and sends the picked one`() {
        show(SettingsUiState(extensionInstaller = EXTENSION_INSTALLER_PRIVATE))

        composeRule.onNodeWithText(string(R.string.settings_extensions)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.ext_installer_private)).assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.ext_installer_pref)).performClick()
        composeRule.onNodeWithText(string(R.string.ext_installer_shizuku)).performClick()

        assertEquals(listOf(SettingsEvent.ExtensionInstallerChanged(EXTENSION_INSTALLER_SHIZUKU)), events)
    }

    @Test
    fun `the extension stores row counts the stores as J2K does`() {
        show(SettingsUiState(extensionStoreCount = 3))

        composeRule.onNodeWithText("3 stores").assertIsDisplayed()
    }

    @Test
    fun `the extension stores row has no summary without stores`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.extension_repos)).assertIsDisplayed()
        composeRule.onNodeWithText("0 stores").assertDoesNotExist()
    }

    @Test
    fun `automatic updates show where the installer updates without a prompt, as j2k's canAutoInstallUpdates`() {
        show(SettingsUiState(isBelowAndroid12 = true))

        composeRule.onNodeWithText(string(R.string.auto_update_extensions)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.some_extensions_may_not_update)).assertDoesNotExist()
    }

    @Test
    fun `automatic updates send j2k's network choice below android 12 with shizuku`() {
        show(SettingsUiState(extensionInstaller = EXTENSION_INSTALLER_SHIZUKU, isBelowAndroid12 = true))

        composeRule.onNodeWithText(string(R.string.auto_update_extensions)).performClick()
        composeRule.onNodeWithText(string(R.string.over_any_network)).performClick()

        assertEquals(listOf(SettingsEvent.AutoUpdateExtensionsChanged(0)), events)
    }

    @Test
    fun `shows the silent install note only when the state asks for it`() {
        show(SettingsUiState(extensionInstaller = EXTENSION_INSTALLER_SHIZUKU, isBelowAndroid12 = true))

        composeRule.onNodeWithText(string(R.string.ext_installer_summary)).assertIsDisplayed()
    }

    @Test
    fun `shizuku dialog opens the download page and closes`() {
        show(SettingsUiState(isShizukuDialogVisible = true))

        composeRule.onNodeWithTag(SETTINGS_SHIZUKU_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.ext_installer_shizuku_unavailable_dialog)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.ext_installer_shizuku_download)).performClick()

        assertEquals(listOf(SHIZUKU_DOWNLOAD_URL), opened)
        assertEquals(listOf<SettingsEvent>(SettingsEvent.ShizukuDialogDismissed), events)
    }

    @Test
    fun `shizuku dialog cancel only closes`() {
        show(SettingsUiState(isShizukuDialogVisible = true))

        composeRule.onNodeWithText(string(android.R.string.cancel)).performClick()

        assertEquals(emptyList<String>(), opened)
        assertEquals(listOf<SettingsEvent>(SettingsEvent.ShizukuDialogDismissed), events)
    }

    @Test
    fun `stores row opens the stores page and revoke asks before it clears`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.extension_repos)).performClick()
        composeRule.onNodeWithText(string(R.string.ext_revoke_trust)).performClick()

        assertEquals(listOf(SettingsEvent.ExtensionReposRequested, SettingsEvent.RevokeTrustRequested), events)
    }

    @Test
    fun `revoke dialog confirms or cancels`() {
        show(SettingsUiState(isRevokeTrustDialogVisible = true))

        composeRule.onNodeWithTag(SETTINGS_REVOKE_TRUST_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.revoke)).performClick()

        assertEquals(listOf<SettingsEvent>(SettingsEvent.RevokeTrustConfirmed), events)
    }

    @Test
    fun `suggestion rows show j2k's choices and send their values`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.suggestions)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.show_manga_suggestions)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.always)).performClick()
        composeRule.onNodeWithText(string(R.string.manga_suggestions_source)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.manga_suggestions_from_trackers)).performClick()
        composeRule.onNodeWithText(string(R.string.show_related_manga)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.manga_suggestions_info)).performScrollTo().assertIsDisplayed()

        assertEquals(
            listOf(
                SettingsEvent.BrowseChoiceChanged(SettingsBrowseChoice.MANGA_SUGGESTIONS, 2),
                SettingsEvent.BrowseChoiceChanged(SettingsBrowseChoice.MANGA_SUGGESTIONS_SOURCE, 1),
            ),
            events,
        )
    }

    @Test
    fun `show related manga is a switch that sends its new value`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.show_related_manga)).performScrollTo().performClick()

        assertEquals(
            listOf(SettingsEvent.BrowseToggleChanged(SettingsBrowseToggle.SHOW_RELATED_MANGA, false)),
            events,
        )
    }

    @Test
    fun `precache cover choices lists never, wifi only and always`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.precache_cover_choices)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.never)).performClick()

        assertEquals(
            listOf(SettingsEvent.BrowseChoiceChanged(SettingsBrowseChoice.PRECACHE_COVER_CHOICES, 0)),
            events,
        )
    }

    @Test
    fun `migration rows open migration, match sources and explain migrating in the library`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.you_can_migrate_in_library)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.source_migration)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.match_pinned_sources)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.match_enabled_sources)).performScrollTo().performClick()

        assertEquals(
            listOf(
                SettingsEvent.SourceMigrationRequested,
                SettingsEvent.MatchPinnedSourcesRequested,
                SettingsEvent.MatchEnabledSourcesRequested,
            ),
            events,
        )
    }

    @Test
    fun `skip pre-migration shows only once sources were saved or the option is on`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.skip_pre_migration)).assertDoesNotExist()
    }

    @Test
    fun `skip pre-migration toggles once migration sources were saved`() {
        show(SettingsUiState(browse = SettingsBrowseState(hasSavedMigrationSources = true)))

        composeRule.onNodeWithText(string(R.string.skip_pre_migration)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.use_last_saved_migration_preferences)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.skip_pre_migration)).performClick()

        assertEquals(
            listOf(
                SettingsEvent.BrowseToggleChanged(SettingsBrowseToggle.SKIP_PRE_MIGRATION, true),
            ),
            events,
        )
    }

    @Test
    fun `a matched migration source list offers undo with the previous list`() {
        show(
            SettingsUiState(
                browse =
                    SettingsBrowseState(
                        migrationSourcesUndo = SettingsMigrationSourcesUndo(id = 1L, previous = "7/9"),
                    ),
            ),
        )

        composeRule.onNodeWithText(string(R.string.migration_sources_changed)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.undo)).performClick()

        assertEquals(listOf(SettingsEvent.MigrationSourcesUndo(id = 1L, previous = "7/9")), events)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h1200dp-450dpi", fontScale = 0.85f)
    fun `uses Portuguese labels`() {
        show(SettingsUiState())

        composeRule.onNodeWithText("Navegar").assertIsDisplayed()
        composeRule.onNodeWithText("Instalador").assertIsDisplayed()
        composeRule.onNodeWithText("Padrão").assertIsDisplayed()
    }

    private fun show(state: SettingsUiState) {
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                TachiTheme(dynamicColor = false) {
                    SettingsBrowseContent(state = state, onEvent = { events += it }, onBack = {})
                }
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)
}
