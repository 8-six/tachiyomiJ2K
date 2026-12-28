package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsAddedWork
import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate

/** What the list of Recents is built from: the newest [limit] of each kind and each work's next unread chapter. */
internal data class RecentsSources(
    val limit: Int = Int.MAX_VALUE,
    val history: List<RecentsHistoryEntry> = emptyList(),
    val updates: List<RecentsUpdate> = emptyList(),
    val additions: List<RecentsAddedWork> = emptyList(),
    val nextUnread: Map<Long, RecentsChapter> = emptyMap(),
) {
    /** Whether a kind may have more than what was read. */
    val hasMore: Boolean
        get() = history.size >= limit || updates.size >= limit || additions.size >= limit
}

/** The sources without what the list does not show, which neither adds rows nor asks for more of them. */
internal fun RecentsSources.only(shown: Set<RecentsShown>): RecentsSources =
    copy(
        history = if (RecentsShown.READ in shown) history else emptyList(),
        updates = if (RecentsShown.NEW_CHAPTERS in shown) updates else emptyList(),
        additions = if (RecentsShown.ADDED in shown) additions else emptyList(),
    )
