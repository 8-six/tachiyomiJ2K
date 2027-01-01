package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsAddedWork
import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Builds the days of Recents, the newest first, with one item for each work of a day. An item holds the chapters that
 * were fetched that day and the last one read then. A work that was added shows its first unread chapter, when the day
 * has nothing else of it.
 */
internal object RecentsDaysBuilder {
    /** The works whose next unread chapter the list needs. */
    fun worksNeedingNextChapter(
        sources: RecentsSources,
        options: RecentsBuildOptions,
    ): Set<Long> {
        val added = sources.additions.mapTo(mutableSetOf()) { addition -> addition.work.id }
        val finished =
            sources.history
                .distinctBy { entry -> entry.work.id }
                .filter { entry -> entry.chapter?.isRead == true }

        return if (options.hasRead()) added else finished.mapTo(added) { entry -> entry.work.id }
    }

    fun build(
        sources: RecentsSources,
        options: RecentsBuildOptions,
        zone: ZoneId,
    ): List<RecentsDay> {
        val dates = Dates(zone)
        val from = sources.completeFrom(dates)
        val activities =
            reading(sources = sources, options = options, dates = dates) +
                sources.updates.filter { update -> options.hasRead() || !update.chapter.isRead }.map { update ->
                    update.toActivity(options = options, dates = dates)
                } +
                sources.additions.mapNotNull { addition ->
                    sources.nextUnread[addition.work.id]?.let { next ->
                        addition.toActivity(next = next, dates = dates)
                    }
                }

        return activities
            .filter { activity -> activity.date >= from && options.matches(activity.work) }
            .groupBy { activity -> activity.date }
            .entries
            .sortedByDescending { (date, _) -> date }
            .map { (date, ofDay) -> RecentsDay(date = date, items = items(date = date, activities = ofDay)) }
    }

    // A kind that was cut at the limit is missing older rows, some of them of the day it was cut at, and loading them
    // later would push rows in between. The day before the cut is the first whole one.
    private fun RecentsSources.completeFrom(dates: Dates): LocalDate {
        val oldest =
            listOf(
                history.map { entry -> entry.lastRead },
                updates.map { update -> update.chapter.dateFetch },
                additions.map { addition -> addition.dateAdded },
            ).filter { times -> times.size >= limit }.map { times -> dates.dayOf(times.last()) }

        return oldest.maxOrNull()?.plusDays(1) ?: LocalDate.MIN
    }

    // The last chapter read on each day. Without the read ones, the work stands once, at the chapter to go on with.
    private fun reading(
        sources: RecentsSources,
        options: RecentsBuildOptions,
        dates: Dates,
    ): List<Activity> {
        val entries = sources.history.filter { entry -> entry.chapter != null }

        return if (options.hasRead()) {
            entries.distinctBy { entry -> entry.work.id to dates.dayOf(entry.lastRead) }.mapNotNull { entry ->
                entry.chapter?.let { chapter -> entry.toActivity(chapter = chapter, dates = dates) }
            }
        } else {
            entries.distinctBy { entry -> entry.work.id }.mapNotNull { entry ->
                val chapter = entry.chapter?.takeIf { last -> !last.isRead } ?: sources.nextUnread[entry.work.id]

                chapter?.let { entry.toActivity(chapter = chapter, dates = dates) }
            }
        }
    }

    private fun items(
        date: LocalDate,
        activities: List<Activity>,
    ): List<RecentsItem> =
        activities
            .groupBy { activity -> activity.work.id }
            .values
            .sortedByDescending { ofWork -> ofWork.maxOf { activity -> activity.at } }
            .map { ofWork ->
                val work = ofWork.first().work
                val own = ofWork.filterNot { activity -> activity.isAddition }.ifEmpty { ofWork }
                val chapters = own.map { activity -> activity.chapter }.distinctBy { chapter -> chapter.path }

                RecentsItem(
                    key = "$date|${work.id}",
                    work = work,
                    // The source's order starts at its newest chapter.
                    chapters =
                        chapters
                            .sortedBy { chapter -> chapter.sourceOrder }
                            .map { chapter -> chapter.toItemChapter() },
                )
            }

    private fun RecentsBuildOptions.hasRead(): Boolean = isReadShown || search.isNotEmpty()

    private fun RecentsBuildOptions.matches(work: RecentsWork): Boolean =
        kindFilter.accepts(work.kind) && work.title.contains(search, ignoreCase = true)

    private fun RecentsHistoryEntry.toActivity(
        chapter: RecentsChapter,
        dates: Dates,
    ): Activity = Activity(date = dates.dayOf(lastRead), work = work, chapter = chapter, at = lastRead)

    private fun RecentsUpdate.toActivity(
        options: RecentsBuildOptions,
        dates: Dates,
    ): Activity =
        Activity(
            date = dates.dayOf(chapter.dateFetch),
            work = work,
            chapter = chapter,
            at = if (options.isSortedByFetch) chapter.dateFetch else chapter.dateUpload,
        )

    private fun RecentsAddedWork.toActivity(
        next: RecentsChapter,
        dates: Dates,
    ): Activity =
        Activity(date = dates.dayOf(dateAdded), work = work, chapter = next, at = dateAdded, isAddition = true)

    private fun RecentsChapter.toItemChapter(): RecentsItemChapter =
        RecentsItemChapter(path = path, title = title, number = number, scanlator = scanlator, isRead = isRead)

    private class Dates(
        private val zone: ZoneId,
    ) {
        fun dayOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    }

    private data class Activity(
        val date: LocalDate,
        val work: RecentsWork,
        val chapter: RecentsChapter,
        /** Orders the works of a day. */
        val at: Long,
        val isAddition: Boolean = false,
    )
}
