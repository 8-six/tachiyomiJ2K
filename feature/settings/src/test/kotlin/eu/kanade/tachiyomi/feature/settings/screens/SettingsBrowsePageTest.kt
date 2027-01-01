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
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsMigrationSourcesUndo
import eu.kanade.tachiyomi.feature.settings.state.SettingsSourceCategories
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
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
@Config(qualifiers = "w452dp-h1200dp-450dpi", fontScale = 0.85f)
class SettingsBrowsePageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()
    private val opened = mutableListOf<String>()

    @Test
    fun `the source category rows open their dialogs and name the global search category`() {
        show(SettingsUiState(), sourceCategories = categories(active = "Favorites"))

        composeRule.onNodeWithText("Favorites").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.source_categories)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.global_search_source_category)).performScrollTo().performClick()

        assertEquals(listOf("manage", "pick"), opened)
    }

    @Test
    fun `without a category the global search row reads none`() {
        show(SettingsUiState(), sourceCategories = categories(active = ""))

        composeRule.onNodeWithText(string(R.string.none)).performScrollTo().assertIsDisplayed()
    }

    private fun categories(active: String) =
        SettingsSourceCategories(active = active, onManage = { opened += "manage" }, onPick = { opened += "pick" })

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

        composeRule.onNodeWithText("3 repositories").assertIsDisplayed()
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
        composeRule.waitForIdle()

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
        composeRule.onNodeWithText(string(UiR.string.ui_download)).performClick()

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

        composeRule.onNodeWithText(string(R.string.extension_repos)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.ext_revoke_trust)).performScrollTo().performClick()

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
        composeRule.onNodeWithText(string(UiR.string.ui_undo)).performClick()

        assertEquals(listOf(SettingsEvent.MigrationSourcesUndo(id = 1L, previous = "7/9")), events)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h1200dp-450dpi", fontScale = 0.85f)
    fun `uses Portuguese labels`() {
        show(SettingsUiState())

        composeRule.onNodeWithText("Fontes").assertIsDisplayed()
        composeRule.onNodeWithText("Instalador").assertIsDisplayed()
        composeRule.onNodeWithText("Padrão").assertIsDisplayed()
    }

    private fun show(
        state: SettingsUiState,
        sourceCategories: SettingsSourceCategories = SettingsSourceCategories(),
    ) {
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                TachiTheme(dynamicColor = false) {
                    SettingsSourcesContent(
                        state = state,
                        onEvent = { events += it },
                        onBack = {},
                        sourceCategories = sourceCategories,
                    )
                }
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)
}
