package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork

/**
 * One Updates row. J2K folds the other chapters of the same work fetched the same day into
 * [extraChapters]; [chapter] is the first unread of them in reading order.
 */
@Immutable
data class UpdatesItem(
    val key: String,
    val work: RecentsWork,
    val chapter: UpdatesChapter,
    val extraChapters: List<UpdatesChapter>,
)
