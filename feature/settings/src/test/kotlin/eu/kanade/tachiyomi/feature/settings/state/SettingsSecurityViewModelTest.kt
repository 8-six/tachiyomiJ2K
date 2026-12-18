package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingsSecurityViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-security-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `a fresh install has j2k's lock and secure screen defaults`() {
        val state = viewModel().state.value

        assertEquals(SettingsSecurityState(), state.security)
        assertFalse(state.security.isAppLockEnabled)
        assertEquals(0, state.security.lockAfterMinutes)
        assertEquals(PreferenceValues.SecureScreenMode.INCOGNITO, state.security.secureScreen)
        assertTrue(state.modifiedKeys.isEmpty())
    }

    @Test
    fun `the rows use j2k's keys`() {
        assertEquals("use_biometrics", SettingsSecurityItems.useBiometrics.key)
        assertEquals("lock_after", SettingsSecurityItems.lockAfter.key)
        assertEquals("secure_screen_v2", SettingsSecurityItems.secureScreen.key)
        assertEquals(preferences.useBiometrics().key(), SettingsSecurityItems.useBiometrics.key)
        assertEquals(preferences.lockAfter().key(), SettingsSecurityItems.lockAfter.key)
        assertEquals(preferences.secureScreen().key(), SettingsSecurityItems.secureScreen.key)
    }

    @Test
    fun `security events persist, mark the rows and restore puts the default back`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.AppLockChanged(isEnabled = true))
        viewModel.onEvent(SettingsEvent.LockAfterChanged(minutes = 5))
        viewModel.onEvent(SettingsEvent.SecureScreenChanged(PreferenceValues.SecureScreenMode.ALWAYS))

        assertTrue(preferences.useBiometrics().get())
        assertEquals(5, preferences.lockAfter().get())
        assertEquals(PreferenceValues.SecureScreenMode.ALWAYS, preferences.secureScreen().get())
        assertEquals(
            setOf(
                SettingsSecurityItems.useBiometrics.key,
                SettingsSecurityItems.lockAfter.key,
                SettingsSecurityItems.secureScreen.key,
            ),
            viewModel.state.value.modifiedKeys,
        )

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsSecurityItems.secureScreen.key))
        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsSecurityItems.lockAfter.key))

        assertEquals(PreferenceValues.SecureScreenMode.INCOGNITO, preferences.secureScreen().get())
        assertEquals(0, preferences.lockAfter().get())
        assertEquals(setOf(SettingsSecurityItems.useBiometrics.key), viewModel.state.value.modifiedKeys)
    }

    @Test
    fun `search finds the lock rows on the security page in j2k's order`() {
        val keys =
            SettingsItems.all
                .filter { item -> item.section == SettingsSection.SECURITY }
                .map { item -> item.key }

        assertEquals(listOf("use_biometrics", "lock_after", "hide_notification_content", "secure_screen_v2"), keys)
    }

    private fun viewModel() = SettingsViewModel(preferences, ShizukuInstallCheck { true })
}
