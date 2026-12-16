package eu.kanade.tachiyomi.core.preferences

import android.content.SharedPreferences
import android.util.Log

class TypeSafeSharedPreferences(
    private val delegate: SharedPreferences,
) : SharedPreferences by delegate {
    override fun getInt(
        key: String,
        defValue: Int,
    ): Int = safeGet(key, defValue) { delegate.getInt(key, defValue) }

    override fun getLong(
        key: String,
        defValue: Long,
    ): Long = safeGet(key, defValue) { delegate.getLong(key, defValue) }

    override fun getFloat(
        key: String,
        defValue: Float,
    ): Float = safeGet(key, defValue) { delegate.getFloat(key, defValue) }

    override fun getBoolean(
        key: String,
        defValue: Boolean,
    ): Boolean = safeGet(key, defValue) { delegate.getBoolean(key, defValue) }

    override fun getString(
        key: String,
        defValue: String?,
    ): String? = safeGet(key, defValue) { delegate.getString(key, defValue) }

    override fun getStringSet(
        key: String,
        defValues: Set<String>?,
    ): Set<String>? = safeGet(key, defValues) { delegate.getStringSet(key, defValues)?.toSet() }

    private fun <T> safeGet(
        key: String,
        default: T,
        read: () -> T,
    ): T =
        try {
            read()
        } catch (e: ClassCastException) {
            Log.w(TAG, "Preference \"$key\" had an unexpected type; resetting to default", e)
            delegate.edit().remove(key).apply()
            default
        }

    companion object {
        private const val TAG = "Preferences"
    }
}
