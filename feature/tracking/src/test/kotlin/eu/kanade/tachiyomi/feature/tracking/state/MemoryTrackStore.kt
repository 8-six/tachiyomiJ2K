package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackStore

internal class MemoryTrackStore : TrackStore {
    val values = mutableMapOf<String, String>()

    override fun getString(
        key: String,
        defaultValue: String,
    ): String = values[key] ?: defaultValue

    override fun putString(
        key: String,
        value: String,
    ) {
        values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }
}
