package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey

data class LibraryEntry(
    val work: Work,
    val chapters: LibraryChapters,
    val details: LibraryDetails = LibraryDetails(),
    val id: Long? = null,
    val categoryPosition: Int? = null,
) {
    val key: WorkKey get() = work.key
    val title: String get() = work.title
    val kind: MediaKind get() = work.kind
    val totalChapters: Int get() = chapters.shown.total
    val readCount: Int get() = chapters.shown.read
    val unreadCount: Int get() = chapters.shown.unread
    val bookmarkCount: Int get() = chapters.shown.bookmarked
    val hasRead: Boolean get() = readCount > 0

    /** For a work whose chapters are at hand. */
    constructor(
        work: Work,
        chapters: List<Chapter>,
        details: LibraryDetails = LibraryDetails(),
        id: Long? = null,
        categoryPosition: Int? = null,
    ) : this(
        work = work,
        chapters =
            LibraryChapters.from(
                chapters = chapters,
                filteredScanlators = details.filteredScanlators,
                scanlatorPriority = details.scanlatorPriority,
            ),
        details = details,
        id = id,
        categoryPosition = categoryPosition,
    )
}
