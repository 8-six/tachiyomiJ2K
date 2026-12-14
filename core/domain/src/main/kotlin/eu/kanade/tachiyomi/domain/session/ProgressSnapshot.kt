package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.ReadingPosition

data class ProgressSnapshot(
    val chapterPath: String,
    val position: ReadingPosition,
    val isRead: Boolean,
)
