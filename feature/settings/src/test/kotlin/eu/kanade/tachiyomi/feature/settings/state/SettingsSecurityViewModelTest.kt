package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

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
    fun `a failed or cancelled unlock leaves the lock rows unchanged`() {
        preferences.lockAfter().set(5)
        val prompts = mutableListOf<Int>()
        val viewModel = viewModel(SettingsAuthenticator { titleRes -> false.also { prompts += titleRes } })

        viewModel.onEvent(SettingsEvent.AppLockChanged(isEnabled = true))
        viewModel.onEvent(SettingsEvent.LockAfterChanged(minutes = 30))
        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsSecurityItems.lockAfter.key))

        assertFalse(preferences.useBiometrics().get())
        assertEquals(5, preferences.lockAfter().get())
        assertFalse(viewModel.state.value.security.isAppLockEnabled)
        assertEquals(5, viewModel.state.value.security.lockAfterMinutes)
        assertEquals(listOf(R.string.lock_with_biometrics, R.string.lock_when_idle, R.string.lock_when_idle), prompts)
    }

    @Test
    fun `a passed unlock applies the change and the secure screen row needs none`() {
        val prompts = mutableListOf<Int>()
        val viewModel = viewModel(SettingsAuthenticator { titleRes -> true.also { prompts += titleRes } })

        viewModel.onEvent(SettingsEvent.AppLockChanged(isEnabled = true))
        viewModel.onEvent(SettingsEvent.SecureScreenChanged(PreferenceValues.SecureScreenMode.NEVER))
        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsSecurityItems.secureScreen.key))

        assertTrue(preferences.useBiometrics().get())
        assertTrue(viewModel.state.value.security.isAppLockEnabled)
        assertEquals(listOf(R.string.lock_with_biometrics), prompts)
    }

    @Test
    fun `the row waits for the prompt and a second change while it shows is dropped`() {
        val answers = mutableListOf<CompletableDeferred<Boolean>>()
        val viewModel =
            viewModel(SettingsAuthenticator { CompletableDeferred<Boolean>().also(answers::add).await() })

        viewModel.onEvent(SettingsEvent.AppLockChanged(isEnabled = true))
        viewModel.onEvent(SettingsEvent.LockAfterChanged(minutes = 10))

        assertEquals(1, answers.size)
        assertFalse(viewModel.state.value.security.isAppLockEnabled)

        answers.single().complete(true)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(preferences.useBiometrics().get())
        assertEquals(0, preferences.lockAfter().get())
    }

    @Test
    fun `the security page holds the lock rows, then the notification rows`() {
        val keys =
            SettingsItems.all
                .filter { item -> item.section == SettingsSection.SECURITY }
                .map { item -> item.key }

        assertEquals(
            listOf(
                "use_biometrics",
                "lock_after",
                "secure_screen_v2",
                "pref_manage_notifications",
                "hide_notification_content",
            ),
            keys,
        )
    }

    private fun viewModel(authenticator: SettingsAuthenticator = SettingsAuthenticator { true }) =
        SettingsViewModel(
            preferences = preferences,
            shizuku = ShizukuInstallCheck { true },
            authenticator = authenticator,
        )
}
