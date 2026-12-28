package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** The download queue while it has chapters to download: the chapter it is at, the [position]th of [total]. */
@Immutable
data class RecentsQueue(
    val workTitle: String,
    val chapterTitle: String,
    val position: Int,
    val total: Int,
    /** How much of that chapter is downloaded, from 0 to 1. */
    val progress: Float,
    val hold: RecentsQueueHold? = null,
)
