package eu.kanade.tachiyomi.core.preferences

import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class AndroidPreference<T>(
    private val preferences: SharedPreferences,
    private val key: String,
    private val defaultValue: T,
    private val read: (SharedPreferences, String, T) -> T,
    private val write: (SharedPreferences.Editor, String, T) -> Unit,
) : Preference<T> {
    override fun key(): String = key

    override fun get(): T = read(preferences, key, defaultValue)

    override fun set(value: T) {
        val editor = preferences.edit()

        write(editor, key, value)
        editor.apply()
    }

    override fun isSet(): Boolean = preferences.contains(key)

    override fun delete() {
        preferences.edit().remove(key).apply()
    }

    override fun defaultValue(): T = defaultValue

    override fun changes(): Flow<T> = preferences.valueChanges(key) { get() }
}

private fun <T> SharedPreferences.valueChanges(
    key: String,
    read: () -> T,
): Flow<T> =
    callbackFlow {
        val listener =
            SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
                if (changedKey == key || changedKey == null) {
                    trySend(Unit)
                }
            }

        registerOnSharedPreferenceChangeListener(listener)
        trySend(Unit)
        awaitClose { unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()
        .map { read() }
        .distinctUntilChanged()
