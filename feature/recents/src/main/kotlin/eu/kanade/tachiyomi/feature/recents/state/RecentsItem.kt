package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork

/** A work on one day of Recents, with the [chapters] that came out or were read that day, the newest first. */
@Immutable
data class RecentsItem(
    val key: String,
    val work: RecentsWork,
    val chapters: List<RecentsItemChapter>,
) {
    val isRead: Boolean
        get() = chapters.all { chapter -> chapter.isRead }
}
