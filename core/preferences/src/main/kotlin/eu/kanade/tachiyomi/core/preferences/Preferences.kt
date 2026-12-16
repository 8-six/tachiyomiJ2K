package eu.kanade.tachiyomi.core.preferences

import android.content.Context

class Preferences(
    val store: PreferenceStore,
    private val defaults: PreferenceDefaults,
) : GeneralPreferences by DefaultGeneralPreferences(store),
    ReaderPreferences by DefaultReaderPreferences(store, defaults),
    NovelPreferences by DefaultNovelPreferences(store),
    LibraryPreferences by DefaultLibraryPreferences(store),
    BrowsePreferences by DefaultBrowsePreferences(store),
    DownloadBackupPreferences by DefaultDownloadBackupPreferences(store, defaults),
    NetworkPreferences by DefaultNetworkPreferences(store, defaults),
    RecentsPreferences by DefaultRecentsPreferences(store) {
    constructor(context: Context) : this(
        store = AndroidPreferenceStore(context),
        defaults = PreferenceDefaults(),
    )

    constructor(
        context: Context,
        defaults: PreferenceDefaults,
    ) : this(
        store = AndroidPreferenceStore(context),
        defaults = defaults,
    )

    fun getInt(
        key: String,
        default: Int,
    ): Preference<Int> = store.getInt(key, default)

    fun getStringPref(
        key: String,
        default: String = "",
    ): Preference<String> = store.getString(key, default)

    fun getStringSet(
        key: String,
        default: Set<String>,
    ): Preference<Set<String>> = store.getStringSet(key, default)

    fun clear() {
        store.clear()
    }

    fun snapshot(includePrivate: Boolean = false): PreferenceSnapshot =
        PreferenceSnapshot.capture(store, includePrivate)

    fun restore(
        snapshot: PreferenceSnapshot,
        includePrivate: Boolean = true,
    ): PreferenceRestoreReport = snapshot.restoreTo(store, includePrivate)
}
