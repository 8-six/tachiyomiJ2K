package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.preferences.GroupType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Turns the reading history into J2K's History rows (`RecentsPresenter.runRecents`, History view):
 * chapters of one work read in the same day or week fold into one row, newest first; "by series"
 * keeps only a work's latest chapter and "never" keeps every chapter. A row whose chapter is read
 * offers the work's next unread chapter instead, the first time the work shows up.
 */
internal object HistoryItemsBuilder {
    private const val DAYS_IN_WEEK = 7L

    /** Works whose newest history chapter is read, so their first row asks for the next chapter. */
    fun worksNeedingNextChapter(entries: List<RecentsHistoryEntry>): Set<Long> =
        entries
            .asSequence()
            .filter { entry -> entry.chapter != null }
            .distinctBy { entry -> entry.work.id }
            .filter { entry -> entry.chapter?.isRead == true }
            .mapTo(mutableSetOf()) { entry -> entry.work.id }

    fun build(
        entries: List<RecentsHistoryEntry>,
        grouping: GroupType,
        nextUnread: Map<Long, RecentsChapter>,
        now: Long,
        zone: ZoneId,
    ): List<HistoryItem> {
        val today = localDate(now, zone)
        // J2K joins history on chapters, so history of a chapter the source dropped is not shown.
        val readable = entries.mapNotNull { entry -> entry.chapter?.let { chapter -> entry to chapter } }
        val groups: Collection<List<Pair<RecentsHistoryEntry, RecentsChapter>>> =
            when (grouping) {
                GroupType.Never -> {
                    readable.map(::listOf)
                }

                GroupType.BySeries -> {
                    readable.distinctBy { (entry, _) -> entry.work.id }.map(::listOf)
                }

                GroupType.ByDay -> {
                    groupValues(readable) { entry -> entry.work.id to localDate(entry.lastRead, zone) }
                }

                // J2K's week starts the day after today, so the newest week always ends today.
                GroupType.ByWeek -> {
                    groupValues(readable) { entry ->
                        val days = ChronoUnit.DAYS.between(localDate(entry.lastRead, zone), today)

                        entry.work.id to Math.floorDiv(days, DAYS_IN_WEEK)
                    }
                }
            }

        val seenWorks = mutableSetOf<Long>()

        return groups.map { group ->
            val (firstEntry, _) = group.first()
            val workId = firstEntry.work.id
            val next = if (seenWorks.add(workId)) nextUnread[workId] else null

            item(group = group, next = next)
        }
    }

    private fun item(
        group: List<Pair<RecentsHistoryEntry, RecentsChapter>>,
        next: RecentsChapter?,
    ): HistoryItem {
        val (first, firstChapter) = group.first()
        val main = firstChapter.toHistoryChapter(entry = first)
        val extras = group.drop(1).map { (entry, chapter) -> chapter.toHistoryChapter(entry = entry) }
        val offered = next?.takeIf { main.isRead && it.path != main.path }

        return HistoryItem(
            key = "${first.work.id}|${first.chapterPath}",
            work = first.work,
            chapter = offered?.toHistoryChapter(entry = null) ?: main,
            lastRead = first.lastRead,
            isNextChapter = offered != null,
            extraChapters =
                if (offered == null) {
                    extras
                } else {
                    listOf(main) + extras.filterNot { chapter -> chapter.path == offered.path }
                },
        )
    }

    private fun <K> groupValues(
        readable: List<Pair<RecentsHistoryEntry, RecentsChapter>>,
        key: (RecentsHistoryEntry) -> K,
    ): Collection<List<Pair<RecentsHistoryEntry, RecentsChapter>>> {
        val groups = readable.groupBy { (entry, _) -> key(entry) }

        return groups.values
    }

    private fun localDate(
        millis: Long,
        zone: ZoneId,
    ): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    private fun RecentsChapter.toHistoryChapter(entry: RecentsHistoryEntry?): HistoryChapter =
        HistoryChapter(
            path = path,
            title = title,
            number = number,
            isRead = isRead,
            isBookmarked = isBookmarked,
            pagesLeft = pagesLeft,
            lastRead = entry?.lastRead ?: 0L,
            readDuration = entry?.readDuration ?: 0L,
        )
}
