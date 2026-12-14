package eu.kanade.tachiyomi.data.extension

import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PreferencesExtensionUpdateSettingsTest {
    private val preferences: SharedPreferences =
        RuntimeEnvironment.getApplication().getSharedPreferences("update-settings-test", Context.MODE_PRIVATE)

    private fun settings() = PreferencesExtensionUpdateSettings(preferences)

    @Test
    fun `checks are enabled by default when the preference was never saved`() {
        assertTrue(settings().isUpdateCheckEnabled)
    }

    @Test
    fun `a saved false turns the check off and true turns it back on`() {
        preferences
            .edit()
            .putBoolean(PreferencesExtensionUpdateSettings.AUTOMATIC_EXTENSION_UPDATES_KEY, false)
            .commit()

        assertFalse(settings().isUpdateCheckEnabled)

        preferences.edit().putBoolean(PreferencesExtensionUpdateSettings.AUTOMATIC_EXTENSION_UPDATES_KEY, true).commit()

        assertTrue(settings().isUpdateCheckEnabled)
    }
}
