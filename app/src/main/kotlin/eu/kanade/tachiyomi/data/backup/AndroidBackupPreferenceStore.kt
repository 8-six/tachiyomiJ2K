package eu.kanade.tachiyomi.data.backup

import android.content.SharedPreferences
import eu.kanade.tachiyomi.core.backup.BackupPreferenceStore
import eu.kanade.tachiyomi.core.backup.BackupPreferenceValue
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceValue

class AndroidBackupPreferenceStore(
    private val preferences: PreferenceStore,
) : BackupPreferenceStore {
    constructor(preferences: SharedPreferences) : this(AndroidPreferenceStore(preferences))

    override fun getAll(): Map<String, BackupPreferenceValue> =
        preferences.getAll().mapValues { (_, value) -> toBackupValue(value) }

    override fun removeAll(keys: Set<String>) {
        if (keys.isEmpty()) {
            return
        }

        preferences.removeAll(keys)
    }

    override fun writeAll(values: Map<String, BackupPreferenceValue>) {
        val converted =
            buildMap {
                for ((key, value) in values) {
                    toPreferenceValue(value)?.let { put(key, it) }
                }
            }

        if (converted.isNotEmpty()) {
            preferences.writeAll(converted)
        }
    }

    private fun toBackupValue(raw: Any?): BackupPreferenceValue =
        when (raw) {
            is Boolean -> {
                BackupPreferenceValue.BooleanValue(raw)
            }

            is Int -> {
                BackupPreferenceValue.IntValue(raw)
            }

            is Long -> {
                BackupPreferenceValue.LongValue(raw)
            }

            is Float -> {
                BackupPreferenceValue.FloatValue(raw)
            }

            is String -> {
                BackupPreferenceValue.StringValue(raw)
            }

            is Set<*> -> {
                raw
                    .filterIsInstance<String>()
                    .takeIf { it.size == raw.size }
                    ?.let { BackupPreferenceValue.StringSetValue(it.toSet()) }
                    ?: BackupPreferenceValue.Unsupported
            }

            else -> {
                BackupPreferenceValue.Unsupported
            }
        }

    private fun toPreferenceValue(value: BackupPreferenceValue): PreferenceValue? =
        when (value) {
            is BackupPreferenceValue.BooleanValue -> {
                PreferenceValue.BooleanValue(value.value)
            }

            is BackupPreferenceValue.IntValue -> {
                PreferenceValue.IntValue(value.value)
            }

            is BackupPreferenceValue.LongValue -> {
                PreferenceValue.LongValue(value.value)
            }

            is BackupPreferenceValue.FloatValue -> {
                PreferenceValue.FloatValue(value.value)
            }

            is BackupPreferenceValue.StringValue -> {
                PreferenceValue.StringValue(value.value)
            }

            is BackupPreferenceValue.StringSetValue -> {
                PreferenceValue.StringSetValue(value.value)
            }

            BackupPreferenceValue.Unsupported -> {
                null
            }
        }
}
