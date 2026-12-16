package eu.kanade.tachiyomi.core.backup

interface BackupSourcePreferenceProvider {
    /** Stores of currently installed configurable sources, keyed by their preference key (`source_<id>`). */
    fun stores(): Map<String, BackupPreferenceStore>

    /** Store for a source key found in a backup, or null when the key cannot be restored. */
    fun store(sourceKey: String): BackupPreferenceStore?
}
