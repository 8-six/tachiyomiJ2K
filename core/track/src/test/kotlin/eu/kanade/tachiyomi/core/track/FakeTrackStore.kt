package eu.kanade.tachiyomi.core.track

/** A [TrackStore] in memory for tests. */
class FakeTrackStore : TrackStore {
    val values: MutableMap<String, String> = mutableMapOf()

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
