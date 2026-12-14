package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.LibraryState

internal data class DecodedBackup(
    val state: LibraryState,
    val ignored: List<BackupIgnoredItem>,
)
