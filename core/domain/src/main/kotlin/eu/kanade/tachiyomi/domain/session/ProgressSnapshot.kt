package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.ReadingPosition

/**
 * A chapter's reading progress. [pagesLeft] is what J2K keeps in `pages_left` for a novel, the percent still to read
 * (1 to 100); null leaves the stored value as it is.
 */
data class ProgressSnapshot(
    val chapterPath: String,
    val position: ReadingPosition,
    val isRead: Boolean,
    val pagesLeft: Int? = null,
)
