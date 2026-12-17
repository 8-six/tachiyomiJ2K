package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.PreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceValue
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

internal class FakePreferenceStore : PreferenceStore {
    private val values = mutableMapOf<String, Any>()
    private val changes =
        MutableSharedFlow<Unit>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    var readFailure: Throwable? = null

    fun put(
        key: String,
        value: Any,
    ) {
        values[key] = value
        changes.tryEmit(Unit)
    }

    fun raw(): Map<String, Any> = values.toMap()

    override fun getString(
        key: String,
        defaultValue: String,
    ): Preference<String> = StoredPreference(key, defaultValue)

    override fun getLong(
        key: String,
        defaultValue: Long,
    ): Preference<Long> = StoredPreference(key, defaultValue)

    override fun getInt(
        key: String,
        defaultValue: Int,
    ): Preference<Int> = StoredPreference(key, defaultValue)

    override fun getFloat(
        key: String,
        defaultValue: Float,
    ): Preference<Float> = StoredPreference(key, defaultValue)

    override fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Preference<Boolean> = StoredPreference(key, defaultValue)

    override fun getStringSet(
        key: String,
        defaultValue: Set<String>,
    ): Preference<Set<String>> = StoredPreference(key, defaultValue)

    override fun getAll(): Map<String, *> = values.toMap()

    override fun clear() {
        values.clear()
        changes.tryEmit(Unit)
    }

    override fun removeAll(keys: Set<String>) {
        keys.forEach(values::remove)
        changes.tryEmit(Unit)
    }

    override fun writeAll(values: Map<String, PreferenceValue>) {
        for ((key, value) in values) {
            this.values[key] =
                when (value) {
                    is PreferenceValue.BooleanValue -> value.value
                    is PreferenceValue.IntValue -> value.value
                    is PreferenceValue.LongValue -> value.value
                    is PreferenceValue.FloatValue -> value.value
                    is PreferenceValue.StringValue -> value.value
                    is PreferenceValue.StringSetValue -> value.value
                }
        }

        changes.tryEmit(Unit)
    }

    private inner class StoredPreference<T>(
        private val key: String,
        private val defaultValue: T,
    ) : Preference<T> {
        @Suppress("UNCHECKED_CAST")
        override fun get(): T {
            readFailure?.let { failure -> throw failure }

            return values[key] as? T ?: defaultValue
        }

        override fun set(value: T) {
            values[key] = value ?: error("Preference value cannot be null")
            changes.tryEmit(Unit)
        }

        override fun isSet(): Boolean = key in values

        override fun delete() {
            values.remove(key)
            changes.tryEmit(Unit)
        }

        override fun defaultValue(): T = defaultValue

        override fun key(): String = key

        override fun changes(): Flow<T> =
            changes
                .onStart { emit(Unit) }
                .map { get() }
                .distinctUntilChanged()
    }
}
