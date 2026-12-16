package eu.kanade.tachiyomi.core.preferences

import kotlin.enums.enumEntries

interface PreferenceStore {
    fun getString(
        key: String,
        defaultValue: String = "",
    ): Preference<String>

    fun getLong(
        key: String,
        defaultValue: Long = 0L,
    ): Preference<Long>

    fun getInt(
        key: String,
        defaultValue: Int = 0,
    ): Preference<Int>

    fun getFloat(
        key: String,
        defaultValue: Float = 0f,
    ): Preference<Float>

    fun getBoolean(
        key: String,
        defaultValue: Boolean = false,
    ): Preference<Boolean>

    fun getStringSet(
        key: String,
        defaultValue: Set<String> = emptySet(),
    ): Preference<Set<String>>

    fun getAll(): Map<String, *>

    fun clear()

    fun removeAll(keys: Set<String>)

    fun writeAll(values: Map<String, PreferenceValue>)
}

inline fun <reified T : Enum<T>> PreferenceStore.getEnum(
    key: String,
    defaultValue: T,
): Preference<T> {
    val entries = enumEntries<T>()

    return MappedPreference(
        source = getString(key, defaultValue.name),
        defaultValue = defaultValue,
        serializer = { it.name },
        deserializer = { stored -> entries.firstOrNull { it.name == stored } ?: defaultValue },
    )
}
