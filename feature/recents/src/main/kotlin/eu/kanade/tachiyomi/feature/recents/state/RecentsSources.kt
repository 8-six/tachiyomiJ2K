package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsAddedWork
import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate

/** What the Recents list is built from: the three streams and each work's next unread chapter. */
internal data class RecentsSources(
    val history: List<RecentsHistoryEntry>,
    val updates: List<RecentsUpdate>,
    val additions: List<RecentsAddedWork>,
    val nextUnread: Map<Long, RecentsChapter>,
)
