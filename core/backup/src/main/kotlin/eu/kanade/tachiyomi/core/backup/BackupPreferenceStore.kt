package eu.kanade.tachiyomi.core.backup

/**
 * Neutral view of a preference file. Implementations report stored values that are not supported by the
 * backup format as [BackupPreferenceValue.Unsupported] so type conflicts stay visible.
 */
interface BackupPreferenceStore {
    fun getAll(): Map<String, BackupPreferenceValue>

    fun removeAll(keys: Set<String>)

    fun writeAll(values: Map<String, BackupPreferenceValue>)
}
