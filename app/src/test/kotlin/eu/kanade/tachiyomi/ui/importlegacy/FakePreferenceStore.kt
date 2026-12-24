package eu.kanade.tachiyomi.ui.importlegacy

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.PreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceValue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class FakePreferenceStore(
    initial: Map<String, Boolean> = emptyMap(),
) : PreferenceStore {
    private val booleans = initial.toMutableMap()
    private val stringSets = mutableMapOf<String, Set<String>>()

    var readFailure: Throwable? = null

    override fun getString(
        key: String,
        defaultValue: String,
    ): Preference<String> = error("FakePreferenceStore only supports boolean preferences: $key=$defaultValue")

    override fun getLong(
        key: String,
        defaultValue: Long,
    ): Preference<Long> = error("FakePreferenceStore only supports boolean preferences: $key=$defaultValue")

    override fun getInt(
        key: String,
        defaultValue: Int,
    ): Preference<Int> = error("FakePreferenceStore only supports boolean preferences: $key=$defaultValue")

    override fun getFloat(
        key: String,
        defaultValue: Float,
    ): Preference<Float> = error("FakePreferenceStore only supports boolean preferences: $key=$defaultValue")

    override fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Preference<Boolean> = BooleanPreference(key = key, isDefault = defaultValue)

    override fun getStringSet(
        key: String,
        defaultValue: Set<String>,
    ): Preference<Set<String>> = StringSetPreference(key = key, fallback = defaultValue)

    override fun getAll(): Map<String, *> = booleans.toMap()

    override fun clear() {
        booleans.clear()
    }

    override fun removeAll(keys: Set<String>) {
        keys.forEach(booleans::remove)
    }

    override fun writeAll(values: Map<String, PreferenceValue>) {
        error("FakePreferenceStore only supports boolean preferences: ${values.keys}")
    }

    private inner class StringSetPreference(
        private val key: String,
        private val fallback: Set<String>,
    ) : Preference<Set<String>> {
        override fun key(): String = key

        override fun get(): Set<String> = stringSets.getOrElse(key) { fallback }

        override fun set(value: Set<String>) {
            stringSets[key] = value
        }

        override fun isSet(): Boolean = key in stringSets

        override fun delete() {
            stringSets.remove(key)
        }

        override fun defaultValue(): Set<String> = fallback

        override fun changes(): Flow<Set<String>> = flowOf(get())
    }

    private inner class BooleanPreference(
        private val key: String,
        private val isDefault: Boolean,
    ) : Preference<Boolean> {
        override fun key(): String = key

        override fun get(): Boolean {
            readFailure?.let { error -> throw error }

            return booleans.getOrElse(key) { isDefault }
        }

        override fun set(value: Boolean) {
            booleans[key] = value
        }

        override fun isSet(): Boolean = key in booleans

        override fun delete() {
            booleans.remove(key)
        }

        override fun defaultValue(): Boolean = isDefault

        override fun changes(): Flow<Boolean> = flowOf(get())
    }
}
