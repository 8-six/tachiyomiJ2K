package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.WorkKey

/** One chapter's read state before a bulk mark, kept so the mark can be undone. */
data class ChapterReadMark(
    val work: WorkKey,
    val path: String,
    val position: Long,
    val isRead: Boolean,
)
