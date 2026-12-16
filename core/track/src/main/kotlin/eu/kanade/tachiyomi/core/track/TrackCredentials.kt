package eu.kanade.tachiyomi.core.track

/**
 * The user name, the password (or access token) and the serialized OAuth token of each tracker.
 *
 * Nothing here is ever logged or put in an exception message.
 */
class TrackCredentials(
    private val store: TrackStore,
) {
    fun username(syncId: Int): String = store.getString(TrackPreferenceKeys.username(syncId))

    fun password(syncId: Int): String = store.getString(TrackPreferenceKeys.password(syncId))

    fun token(syncId: Int): String = store.getString(TrackPreferenceKeys.token(syncId))

    fun saveCredentials(
        syncId: Int,
        username: String,
        password: String,
    ) {
        store.putString(key = TrackPreferenceKeys.username(syncId), value = username)
        store.putString(key = TrackPreferenceKeys.password(syncId), value = password)
    }

    fun saveToken(
        syncId: Int,
        token: String,
    ) {
        store.putString(key = TrackPreferenceKeys.token(syncId), value = token)
    }

    fun clear(syncId: Int) {
        store.remove(TrackPreferenceKeys.username(syncId))
        store.remove(TrackPreferenceKeys.password(syncId))
        store.remove(TrackPreferenceKeys.token(syncId))
    }

    fun setting(
        key: String,
        defaultValue: String,
    ): String = store.getString(key, defaultValue)

    fun saveSetting(
        key: String,
        value: String,
    ) {
        store.putString(key = key, value = value)
    }
}
