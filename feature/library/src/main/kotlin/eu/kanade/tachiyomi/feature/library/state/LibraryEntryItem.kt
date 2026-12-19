package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryBadge
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge

@Immutable
data class LibraryEntryItem(
    val id: Long?,
    val key: WorkKey,
    val title: String,
    val kind: MediaKind,
    val author: String? = null,
    val artist: String? = null,
    val coverUrl: String? = null,
    val hasCustomCover: Boolean = false,
    val customCoverRevision: Long = 0L,
    val category: LibraryCategory? = null,
    val categoryPosition: Int? = null,
    val position: Int = 0,
    val readCount: Int = 0,
    val totalCount: Int = 0,
    val unreadCount: Int = 0,
    val bookmarkCount: Int = 0,
    val sourceName: String = "",
    val languageTag: String? = null,
    val tags: List<String> = emptyList(),
    val badge: LibraryBadge =
        LibraryBadge(
            unread = LibraryUnreadBadge.Hidden,
            download = LibraryDownloadBadge.Hidden,
            languageTag = null,
        ),
)
