package eu.kanade.tachiyomi.core.preferences

import android.content.Context
import android.content.SharedPreferences

class AndroidPreferenceStore(
    prefs: SharedPreferences,
) : PreferenceStore {
    private val sharedPreferences = TypeSafeSharedPreferences(prefs)

    constructor(context: Context) : this(
        context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE),
    )

    override fun getString(
        key: String,
        defaultValue: String,
    ): Preference<String> =
        AndroidPreference(
            preferences = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            read = { prefs, k, d -> prefs.getString(k, d) ?: d },
            write = { editor, k, v -> editor.putString(k, v) },
        )

    override fun getLong(
        key: String,
        defaultValue: Long,
    ): Preference<Long> =
        AndroidPreference(
            preferences = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            read = { prefs, k, d -> prefs.getLong(k, d) },
            write = { editor, k, v -> editor.putLong(k, v) },
        )

    override fun getInt(
        key: String,
        defaultValue: Int,
    ): Preference<Int> =
        AndroidPreference(
            preferences = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            read = { prefs, k, d -> prefs.getInt(k, d) },
            write = { editor, k, v -> editor.putInt(k, v) },
        )

    override fun getFloat(
        key: String,
        defaultValue: Float,
    ): Preference<Float> =
        AndroidPreference(
            preferences = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            read = { prefs, k, d -> prefs.getFloat(k, d) },
            write = { editor, k, v -> editor.putFloat(k, v) },
        )

    override fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Preference<Boolean> =
        AndroidPreference(
            preferences = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            read = { prefs, k, d -> prefs.getBoolean(k, d) },
            write = { editor, k, v -> editor.putBoolean(k, v) },
        )

    override fun getStringSet(
        key: String,
        defaultValue: Set<String>,
    ): Preference<Set<String>> =
        AndroidPreference(
            preferences = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            read = { prefs, k, d -> prefs.getStringSet(k, d) ?: d },
            write = { editor, k, v -> editor.putStringSet(k, HashSet(v)) },
        )

    override fun getAll(): Map<String, *> = sharedPreferences.all ?: emptyMap<String, Any>()

    override fun clear() {
        sharedPreferences.edit().clear().apply()
    }

    override fun removeAll(keys: Set<String>) {
        if (keys.isEmpty()) {
            return
        }

        val editor = sharedPreferences.edit()

        for (key in keys) {
            editor.remove(key)
        }

        editor.apply()
    }

    override fun writeAll(values: Map<String, PreferenceValue>) {
        if (values.isEmpty()) {
            return
        }

        val editor = sharedPreferences.edit()

        for ((key, value) in values) {
            when (value) {
                is PreferenceValue.BooleanValue -> editor.putBoolean(key, value.value)
                is PreferenceValue.IntValue -> editor.putInt(key, value.value)
                is PreferenceValue.LongValue -> editor.putLong(key, value.value)
                is PreferenceValue.FloatValue -> editor.putFloat(key, value.value)
                is PreferenceValue.StringValue -> editor.putString(key, value.value)
                is PreferenceValue.StringSetValue -> editor.putStringSet(key, HashSet(value.value))
            }
        }

        editor.apply()
    }
}
