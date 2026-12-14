package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey

data class LibraryEntry(
    val work: Work,
    val chapters: List<Chapter>,
    val details: LibraryDetails = LibraryDetails(),
) {
    val key: WorkKey get() = work.key
    val title: String get() = work.title
    val kind: MediaKind get() = work.kind
    val totalChapters: Int get() = chapters.size
    val readCount: Int get() = chapters.count { it.isRead }
    val unreadCount: Int get() = chapters.count { !it.isRead }
    val bookmarkCount: Int get() = chapters.count { it.isBookmarked }
    val hasRead: Boolean get() = readCount > 0
}
