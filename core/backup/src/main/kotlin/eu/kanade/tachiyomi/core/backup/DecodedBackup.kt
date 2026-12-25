package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.LibraryState

internal data class DecodedBackup(
    val state: LibraryState,
    val preferences: List<Preference> = emptyList(),
    val sourcePreferences: List<SourcePreferences> = emptyList(),
    val ignored: List<BackupIgnoredItem> = emptyList(),
    /** The categories by the number they had where the backup was made; empty in a backup that does not tell. */
    val categoryKeys: Map<Long, CategoryKey> = emptyMap(),
) {
    data class Preference(
        val key: String,
        val value: BackupPreferenceValue,
    )

    data class SourcePreferences(
        val sourceKey: String,
        val preferences: List<Preference>,
    )
}
