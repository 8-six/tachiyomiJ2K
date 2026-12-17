package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Turns fetched chapters into J2K's Updates list (`RecentsPresenter.runRecents`, Updates view):
 * chapters of one work fetched the same day fold into one row led by the first unread chapter in
 * reading order, and rows sit under a header per fetch day, newest day first. Inside a day, rows
 * follow the newest upload, or the newest fetch with `sort_fetched_time`.
 */
internal object UpdatesSectionsBuilder {
    fun build(
        updates: List<RecentsUpdate>,
        isSortedByFetch: Boolean,
        zone: ZoneId,
    ): List<UpdatesSection> {
        val groups = updates.groupBy { update -> update.work.id to localDate(update.chapter.dateFetch, zone) }
        val items = groups.values.map(::item)
        val days = items.groupBy { item -> localDate(item.chapter.dateFetch, zone) }

        return days.entries
            .sortedByDescending { (day, _) -> day }
            .map { (day, dayItems) ->
                val sorted =
                    dayItems.sortedByDescending { item ->
                        if (isSortedByFetch) item.chapter.dateFetch else item.chapter.dateUpload
                    }

                UpdatesSection(
                    day = day.atStartOfDay(zone).toInstant().toEpochMilli(),
                    seriesCount = sorted.distinctBy { item -> item.work.id }.size,
                    items = sorted,
                )
            }
    }

    // `setupExtraChapters`: reading order is the source's order from its oldest chapter; read
    // chapters follow the unread ones, newest first.
    private fun item(group: List<RecentsUpdate>): UpdatesItem {
        val chapters = group.map { update -> update.chapter }.sortedByDescending { chapter -> chapter.sourceOrder }
        val first = chapters.firstOrNull { chapter -> !chapter.isRead } ?: chapters.last()
        val rest = chapters - first
        val extras = rest.filterNot { chapter -> chapter.isRead } + rest.filter { chapter -> chapter.isRead }.reversed()
        val work = group.first().work

        return UpdatesItem(
            key = "${work.id}|${first.path}",
            work = work,
            chapter = first.toUpdatesChapter(),
            extraChapters = extras.map { chapter -> chapter.toUpdatesChapter() },
        )
    }

    private fun localDate(
        millis: Long,
        zone: ZoneId,
    ): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    private fun RecentsChapter.toUpdatesChapter(): UpdatesChapter =
        UpdatesChapter(
            path = path,
            title = title,
            number = number,
            scanlator = scanlator,
            isRead = isRead,
            isBookmarked = isBookmarked,
            dateFetch = dateFetch,
            dateUpload = dateUpload,
        )
}
