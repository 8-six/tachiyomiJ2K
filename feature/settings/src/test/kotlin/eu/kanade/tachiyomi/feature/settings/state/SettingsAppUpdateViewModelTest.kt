package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The General page's Auto-updates rows and the Browse page's trust and store rows added after J2K 1.8.1. */
@RunWith(RobolectricTestRunner::class)
class SettingsAppUpdateViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-updates-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `loads j2k's update defaults`() {
        val updates = viewModel().state.value.appUpdate

        assertEquals(APP_AUTO_UPDATE_WIFI, updates.autoUpdate)
        assertTrue(updates.isNightlyChecked)
        assertFalse(updates.isBetaChecked)
        assertFalse(updates.isBetaWarningVisible)
    }

    @Test
    fun `auto update and nightly rows store the preferences and mark the change`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.AppAutoUpdateChanged(0))
        viewModel.onEvent(SettingsEvent.NightlyChanged(isEnabled = false))

        assertEquals(0, preferences.appShouldAutoUpdate().get())
        assertFalse(preferences.checkForNightly().get())
        assertTrue(SettingsAppUpdateItems.autoUpdateApp.key in viewModel.state.value.modifiedKeys)
        assertTrue(SettingsAppUpdateItems.nightly.key in viewModel.state.value.modifiedKeys)

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsAppUpdateItems.nightly.key))

        assertTrue(preferences.checkForNightly().get())
    }

    @Test
    fun `betas are enrolled only after the warning is accepted`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.BetaWarningRequested)

        assertTrue(viewModel.state.value.appUpdate.isBetaWarningVisible)
        assertFalse(preferences.checkForBetas().get())

        viewModel.onEvent(SettingsEvent.BetaWarningDismissed)

        assertFalse(viewModel.state.value.appUpdate.isBetaWarningVisible)
        assertFalse(preferences.checkForBetas().get())

        viewModel.onEvent(SettingsEvent.BetaWarningRequested)
        viewModel.onEvent(SettingsEvent.BetaChanged(isEnabled = true))

        assertFalse(viewModel.state.value.appUpdate.isBetaWarningVisible)
        assertTrue(preferences.checkForBetas().get())
    }

    @Test
    fun `revoking trust asks first and clears the store only on confirm`() {
        var revoked = 0
        val viewModel = viewModel(trust = { revoked++ })

        viewModel.onEvent(SettingsEvent.RevokeTrustRequested)

        assertTrue(viewModel.state.value.isRevokeTrustDialogVisible)

        viewModel.onEvent(SettingsEvent.RevokeTrustDismissed)

        assertEquals(0, revoked)
        assertFalse(viewModel.state.value.isRevokeTrustDialogVisible)

        viewModel.onEvent(SettingsEvent.RevokeTrustRequested)
        viewModel.onEvent(SettingsEvent.RevokeTrustConfirmed)

        assertEquals(1, revoked)
        assertFalse(viewModel.state.value.isRevokeTrustDialogVisible)
    }

    @Test
    fun `the new action rows have no default to restore`() {
        val keys =
            listOf(
                SettingsBrowseItems.extensionRepos.key,
                SettingsBrowseItems.revokeTrust.key,
                SettingsItems.findDuplicates.key,
                SettingsItems.displayOptions.key,
            )

        assertTrue(SettingsItems.actionKeys.containsAll(keys))
        assertTrue(SettingsItems.all.map { item -> item.key }.containsAll(keys))
    }

    private fun viewModel(trust: ExtensionTrustRevoker = ExtensionTrustRevoker {}): SettingsViewModel =
        SettingsViewModel(preferences = preferences, shizuku = { true }, trust = trust)
}
