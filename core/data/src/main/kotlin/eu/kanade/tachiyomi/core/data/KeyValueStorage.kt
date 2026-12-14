package eu.kanade.tachiyomi.core.data

interface KeyValueStorage {
    fun getString(key: String): String?

    fun putString(
        key: String,
        value: String,
    )

    fun remove(key: String)
}
