package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.TrackStore

/** Tracker credentials in the app's preferences, under J2K's private keys, which backups leave out. */
class PreferenceTrackStore(
    private val preferences: Preferences,
) : TrackStore {
    override fun getString(
        key: String,
        defaultValue: String,
    ): String = preferences.getStringPref(key, defaultValue).get()

    override fun putString(
        key: String,
        value: String,
    ) {
        preferences.getStringPref(key).set(value)
    }

    override fun remove(key: String) {
        preferences.getStringPref(key).delete()
    }
}
