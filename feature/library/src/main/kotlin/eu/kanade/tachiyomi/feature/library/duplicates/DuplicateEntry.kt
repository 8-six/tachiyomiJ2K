package eu.kanade.tachiyomi.feature.library.duplicates

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryEntry

/** One library work in a duplicates group, with what its row shows. */
@Immutable
data class DuplicateEntry(
    val key: WorkKey,
    val title: String,
    val sourceName: String,
    val coverUrl: String?,
    val unreadCount: Int,
    val readCount: Int = 0,
    val totalCount: Int = 0,
)

internal fun LibraryEntry.toDuplicateEntry(): DuplicateEntry =
    DuplicateEntry(
        key = key,
        title = title,
        sourceName = details.source.name,
        coverUrl = details.cover.thumbnailUrl,
        unreadCount = unreadCount,
        readCount = readCount,
        totalCount = totalChapters,
    )
