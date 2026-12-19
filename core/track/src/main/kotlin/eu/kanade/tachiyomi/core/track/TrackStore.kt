package eu.kanade.tachiyomi.core.track

/** Where tracker credentials and settings are kept. The app backs it with its private preferences. */
interface TrackStore {
    fun getString(
        key: String,
        defaultValue: String = "",
    ): String

    fun putString(
        key: String,
        value: String,
    )

    fun remove(key: String)
}
