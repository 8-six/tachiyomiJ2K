package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind

data class ProgressSaveRequest(
    val kind: MediaKind,
    val saved: ProgressSnapshot,
    val candidate: ProgressSnapshot,
    val elapsedSinceLastSaveMillis: Long,
    val isAtChapterEnd: Boolean,
    val isForced: Boolean = false,
)
