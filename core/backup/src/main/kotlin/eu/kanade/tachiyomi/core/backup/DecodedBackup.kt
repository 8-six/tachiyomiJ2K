package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.LibraryState

internal data class DecodedBackup(
    val state: LibraryState,
    val preferences: List<Preference> = emptyList(),
    val sourcePreferences: List<SourcePreferences> = emptyList(),
    val ignored: List<BackupIgnoredItem> = emptyList(),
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
