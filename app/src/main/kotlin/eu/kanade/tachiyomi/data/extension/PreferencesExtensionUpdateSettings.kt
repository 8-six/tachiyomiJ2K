package eu.kanade.tachiyomi.data.extension

import android.content.SharedPreferences
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings

/** Keeps the setting under the same key as J2K, so an existing J2K preference keeps its value. */
class PreferencesExtensionUpdateSettings(
    private val preferences: SharedPreferences,
) : ExtensionUpdateSettings {
    override val isUpdateCheckEnabled: Boolean
        get() = preferences.getBoolean(AUTOMATIC_EXTENSION_UPDATES_KEY, true)

    companion object {
        const val AUTOMATIC_EXTENSION_UPDATES_KEY = "automatic_ext_updates"
    }
}
