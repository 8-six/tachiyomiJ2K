package eu.kanade.tachiyomi.core.preferences

import android.content.SharedPreferences

internal class FakeSharedPreferences : SharedPreferences {
    private val values = mutableMapOf<String, Any>()
    private val listeners = mutableSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    var applyCount: Int = 0
        private set

    var commitCount: Int = 0
        private set

    val listenerCount: Int
        get() = listeners.size

    override fun getAll(): Map<String, *> = values.toMap()

    override fun getString(
        key: String,
        defValue: String?,
    ): String? {
        val stored = values[key]

        return when (stored) {
            null -> defValue
            is String -> stored
            else -> throw ClassCastException("$key is ${stored::class.java.name}")
        }
    }

    override fun getStringSet(
        key: String,
        defValues: Set<String>?,
    ): Set<String>? {
        val stored = values[key]

        return when (stored) {
            null -> {
                defValues
            }

            is Set<*> -> {
                stored.mapTo(mutableSetOf()) { element ->
                    if (element is String) {
                        element
                    } else {
                        throw ClassCastException("$key is ${stored::class.java.name} with a non-string element")
                    }
                }
            }

            else -> {
                throw ClassCastException("$key is ${stored::class.java.name}")
            }
        }
    }

    override fun getInt(
        key: String,
        defValue: Int,
    ): Int {
        val stored = values[key]

        return when (stored) {
            null -> defValue
            is Int -> stored
            else -> throw ClassCastException("$key is ${stored::class.java.name}")
        }
    }

    override fun getLong(
        key: String,
        defValue: Long,
    ): Long {
        val stored = values[key]

        return when (stored) {
            null -> defValue
            is Long -> stored
            else -> throw ClassCastException("$key is ${stored::class.java.name}")
        }
    }

    override fun getFloat(
        key: String,
        defValue: Float,
    ): Float {
        val stored = values[key]

        return when (stored) {
            null -> defValue
            is Float -> stored
            else -> throw ClassCastException("$key is ${stored::class.java.name}")
        }
    }

    override fun getBoolean(
        key: String,
        defValue: Boolean,
    ): Boolean {
        val stored = values[key]

        return when (stored) {
            null -> defValue
            is Boolean -> stored
            else -> throw ClassCastException("$key is ${stored::class.java.name}")
        }
    }

    override fun contains(key: String): Boolean = values.containsKey(key)

    override fun edit(): SharedPreferences.Editor = FakeEditor()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) {
        if (listener != null) {
            listeners += listener
        }
    }

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) {
        if (listener != null) {
            listeners -= listener
        }
    }

    private fun notifyKey(key: String?) {
        for (listener in listeners.toList()) {
            listener.onSharedPreferenceChanged(this, key)
        }
    }

    private inner class FakeEditor : SharedPreferences.Editor {
        private val updates = mutableMapOf<String, Any>()
        private val removals = mutableSetOf<String>()
        private var isClear = false

        override fun putString(
            key: String,
            value: String?,
        ): SharedPreferences.Editor = putValue(key, value)

        override fun putStringSet(
            key: String,
            values: Set<String>?,
        ): SharedPreferences.Editor = putValue(key, values?.toSet())

        override fun putInt(
            key: String,
            value: Int,
        ): SharedPreferences.Editor = putValue(key, value)

        override fun putLong(
            key: String,
            value: Long,
        ): SharedPreferences.Editor = putValue(key, value)

        override fun putFloat(
            key: String,
            value: Float,
        ): SharedPreferences.Editor = putValue(key, value)

        override fun putBoolean(
            key: String,
            value: Boolean,
        ): SharedPreferences.Editor = putValue(key, value)

        override fun remove(key: String): SharedPreferences.Editor =
            apply {
                removals += key
                updates.remove(key)
            }

        override fun clear(): SharedPreferences.Editor =
            apply {
                isClear = true
                updates.clear()
                removals.clear()
            }

        override fun commit(): Boolean {
            commitCount += 1
            perform()

            return true
        }

        override fun apply() {
            applyCount += 1
            perform()
        }

        private fun putValue(
            key: String,
            value: Any?,
        ): SharedPreferences.Editor =
            apply {
                if (value == null) {
                    removals += key
                    updates.remove(key)
                } else {
                    updates[key] = value
                    removals -= key
                }
            }

        private fun perform() {
            if (isClear) {
                values.clear()
                notifyKey(null)

                return
            }

            for ((key, value) in updates) {
                values[key] = value
                notifyKey(key)
            }

            for (key in removals) {
                values.remove(key)
                notifyKey(key)
            }
        }
    }
}
