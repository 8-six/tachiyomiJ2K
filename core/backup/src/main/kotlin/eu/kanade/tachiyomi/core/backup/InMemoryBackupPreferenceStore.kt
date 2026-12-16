package eu.kanade.tachiyomi.core.backup

class InMemoryBackupPreferenceStore(
    initialValues: Map<String, BackupPreferenceValue> = emptyMap(),
) : BackupPreferenceStore {
    private val values = LinkedHashMap(initialValues)

    @Synchronized
    override fun getAll(): Map<String, BackupPreferenceValue> = values.toMap()

    @Synchronized
    override fun removeAll(keys: Set<String>) {
        for (key in keys) {
            values.remove(key)
        }
    }

    @Synchronized
    override fun writeAll(values: Map<String, BackupPreferenceValue>) {
        this.values.putAll(values)
    }
}
