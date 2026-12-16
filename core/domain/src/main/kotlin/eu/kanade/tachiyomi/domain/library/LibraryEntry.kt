package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey

data class LibraryEntry(
    val work: Work,
    val chapters: List<Chapter>,
    val details: LibraryDetails = LibraryDetails(),
    val id: Long? = null,
    val categoryPosition: Int? = null,
) {
    private val visibleChapters: List<Chapter> = chapters.filterNot { chapter -> chapter.isBlacklisted }

    val key: WorkKey get() = work.key
    val title: String get() = work.title
    val kind: MediaKind get() = work.kind
    val totalChapters: Int get() = visibleChapters.size
    val readCount: Int get() = visibleChapters.count { chapter -> chapter.isRead }
    val unreadCount: Int get() = visibleChapters.count { chapter -> !chapter.isRead }
    val bookmarkCount: Int get() = visibleChapters.count { chapter -> chapter.isBookmarked }
    val hasRead: Boolean get() = readCount > 0
}
