package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsAddedWork
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Builds the J2K Recents list. Each work can stand for three kinds of activity: the chapter to
 * continue after the last one read, the first of the chapters an update just fetched, and its
 * first unread chapter when it was just added. They are ordered by when they happened, newest
 * first. The grouped view keeps J2K's 25 newest, one per work, and splits them into New chapters
 * (4), Continue reading (up to 9 rows with the new chapters) and New additions (4), the section
 * with the newest activity on top. The ungrouped view lists them all; a search shows every match,
 * read chapters included, one row per chapter.
 */
internal object RecentsEntriesBuilder {
    private const val GROUPED_LIMIT = 25
    private const val NEW_CHAPTERS_SHOWN = 4
    private const val GROUPED_ROWS = 9
    private const val ADDITIONS_SHOWN = 4
    private val sameUpdateWindow = TimeUnit.HOURS.toMillis(12)

    /** The works whose next unread chapter the list needs. */
    fun worksNeedingNextChapter(sources: RecentsSources): Set<Long> =
        sources.history.mapTo(mutableSetOf()) { entry -> entry.work.id } +
            sources.additions.map { addition -> addition.work.id }

    fun build(
        sources: RecentsSources,
        options: RecentsBuildOptions,
    ): List<RecentsSection> {
        val isSearching = options.search.isNotEmpty()
        val isReadShown = options.isReadShown || isSearching
        val isUngrouped = !options.isGrouped || isSearching
        val shown =
            resolve(sources = sources, options = options, isReadShown = isReadShown)
                .sortedByDescending { row -> row.activity }
                .let { rows -> if (isUngrouped) rows else rows.take(GROUPED_LIMIT) }
                .distinctBy { row -> if (isSearching) row.entry.key else row.workId.toString() }

        return when {
            shown.isEmpty() -> emptyList()
            isUngrouped -> listOf(RecentsSection(group = null, entries = shown.map { row -> row.entry }))
            else -> grouped(shown)
        }
    }

    private fun resolve(
        sources: RecentsSources,
        options: RecentsBuildOptions,
        isReadShown: Boolean,
    ): List<Row> {
        val reading =
            sources.history
                .asSequence()
                .filter { entry -> entry.chapter != null && options.matches(entry.work) }
                .distinctBy { entry -> entry.work.id }
                .mapNotNull { entry -> reading(entry = entry, sources = sources, isReadShown = isReadShown) }
                .toList()

        val newChapters =
            sources.updates
                .filter { update -> !update.chapter.isRead && options.matches(update.work) }
                .groupBy { update -> update.work.id }
                .values
                .map(::newChapter)

        val additions =
            sources.additions
                .filter { addition -> options.matches(addition.work) }
                .mapNotNull { addition -> addition(addition = addition, sources = sources) }

        return reading + newChapters + additions
    }

    // The chapter to continue: the last one read while unfinished, else the next unread one. A
    // finished work only stays with "Show read in All" or a search, as J2K.
    private fun reading(
        entry: RecentsHistoryEntry,
        sources: RecentsSources,
        isReadShown: Boolean,
    ): Row? {
        val last = requireNotNull(entry.chapter)
        val next = sources.nextUnread[entry.work.id]?.takeIf { last.isRead }
        val read = last.toHistoryChapter(entry = entry)
        val item =
            when {
                next != null -> historyItem(entry = entry, chapter = next.toHistoryChapter(entry = null), last = read)
                !last.isRead || isReadShown -> historyItem(entry = entry, chapter = read, last = null)
                else -> null
            }

        return item?.let {
            Row(
                entry = RecentsEntry.Reading(item),
                workId = entry.work.id,
                activity = entry.lastRead,
                fetched = 0L,
                uploaded = 0L,
            )
        }
    }

    private fun historyItem(
        entry: RecentsHistoryEntry,
        chapter: HistoryChapter,
        last: HistoryChapter?,
    ): HistoryItem =
        HistoryItem(
            key = "${entry.work.id}|${chapter.path}",
            work = entry.work,
            chapter = chapter,
            lastRead = entry.lastRead,
            isNextChapter = last != null,
            extraChapters = listOfNotNull(last),
        )

    // J2K takes the unread chapter uploaded last, then offers the first chapter in reading order
    // that the same update fetched (within 12 hours of it).
    private fun newChapter(group: List<RecentsUpdate>): Row {
        val newest = group.maxWith(compareBy({ update -> update.chapter.dateUpload }, { it.chapter.dateFetch }))
        val fetched = newest.chapter.dateFetch
        val first =
            group
                .filter { update -> abs(update.chapter.dateFetch - fetched) <= sameUpdateWindow }
                .maxBy { update -> update.chapter.sourceOrder }

        val chapter = first.chapter

        return Row(
            entry = RecentsEntry.NewChapter(updatesItem(work = first.work, chapter = chapter.toUpdatesChapter())),
            workId = first.work.id,
            activity = fetched,
            fetched = chapter.dateFetch,
            uploaded = chapter.dateUpload,
        )
    }

    private fun addition(
        addition: RecentsAddedWork,
        sources: RecentsSources,
    ): Row? =
        sources.nextUnread[addition.work.id]?.let { next ->
            Row(
                entry =
                    RecentsEntry.Addition(
                        item = updatesItem(work = addition.work, chapter = next.toUpdatesChapter()),
                        dateAdded = addition.dateAdded,
                    ),
                workId = addition.work.id,
                activity = addition.dateAdded,
                fetched = 0L,
                uploaded = 0L,
            )
        }

    private fun updatesItem(
        work: RecentsWork,
        chapter: UpdatesChapter,
    ): UpdatesItem =
        UpdatesItem(key = "${work.id}|${chapter.path}", work = work, chapter = chapter, extraChapters = emptyList())

    private fun grouped(rows: List<Row>): List<RecentsSection> {
        // J2K orders new chapters by upload when they were fetched within 12 hours of each other;
        // fetch windows of 12 hours keep that order consistent for sorting.
        val newChapterOrder =
            compareByDescending<Row> { row -> row.fetched / sameUpdateWindow }.thenByDescending { it.uploaded }

        val newChapters =
            rows
                .asSequence()
                .filter { row -> row.entry is RecentsEntry.NewChapter }
                .sortedWith(newChapterOrder)
                .take(NEW_CHAPTERS_SHOWN)
                .toList()
        val reading = rows.filter { row -> row.entry is RecentsEntry.Reading }.take(GROUPED_ROWS - newChapters.size)
        val additions = rows.filter { row -> row.entry is RecentsEntry.Addition }.take(ADDITIONS_SHOWN)
        val sections =
            listOf(
                RecentsGroup.NEW_CHAPTERS to newChapters,
                RecentsGroup.CONTINUE_READING to reading,
                RecentsGroup.NEW_ADDITIONS to additions,
            )

        return sections
            .asSequence()
            .filter { (_, groupRows) -> groupRows.isNotEmpty() }
            .sortedByDescending { (_, groupRows) -> groupRows.first().activity }
            .map { (group, groupRows) -> RecentsSection(group = group, entries = groupRows.map { row -> row.entry }) }
            .toList()
    }

    private fun RecentsBuildOptions.matches(work: RecentsWork): Boolean =
        kindFilter.accepts(work.kind) && work.title.contains(search, ignoreCase = true)

    private data class Row(
        val entry: RecentsEntry,
        val workId: Long,
        val activity: Long,
        val fetched: Long,
        val uploaded: Long,
    )
}
