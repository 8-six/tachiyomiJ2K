package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The work whose suggestions are wanted, as trackers match it: by its key and its titles. */
data class SuggestedWork(
    val key: WorkKey,
    val titles: List<String>,
) {
    /** The local source has no search, and its works are not looked up on trackers. */
    val isLocal: Boolean
        get() = key.sourceId == LOCAL_SOURCE_ID

    val isMerged: Boolean
        get() = key.sourceId == MERGED_SOURCE_ID
}
