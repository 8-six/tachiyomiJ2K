package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork

/** A library work as the update selection sees it; a work with no category sits in the default category 0. */
internal data class LibraryUpdateCandidate(
    val work: LibraryUpdateWork,
    val categoryIds: Set<Long>,
    val status: Long,
    val unreadCount: Long,
    val readCount: Long,
    val updateStrategy: UpdateStrategy,
)
