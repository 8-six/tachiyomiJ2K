package eu.kanade.tachiyomi.feature.recents.screens

import eu.kanade.tachiyomi.core.domain.WorkKey

/** The chapter or series a long-press or the row's cross asks to reset. */
internal data class HistoryResetTarget(
    val work: WorkKey,
    val chapterPath: String,
    val chapterTitle: String,
)
