package eu.kanade.tachiyomi.core.data

internal class FakeKeyValueStorage : KeyValueStorage {
    val values: MutableMap<String, String> = linkedMapOf()

    override fun getString(key: String): String? = values[key]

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
