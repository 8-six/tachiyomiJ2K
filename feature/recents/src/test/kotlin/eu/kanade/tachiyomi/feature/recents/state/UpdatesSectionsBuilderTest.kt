package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneOffset

class UpdatesSectionsBuilderTest {
    @Test
    fun `a work's chapters fetched the same day fold under that day's header`() {
        val updates =
            listOf(
                update(work = blue, path = "/b3", order = 0L, fetch = hoursAgo(1)),
                update(work = frieren, path = "/f9", order = 0L, fetch = hoursAgo(2)),
                update(work = blue, path = "/b2", order = 1L, fetch = hoursAgo(3)),
                update(work = blue, path = "/b1", order = 2L, fetch = hoursAgo(DAY_HOURS + 1)),
            )

        val sections = build(updates)

        assertEquals(listOf(day(0), day(1)), sections.map { section -> section.day })
        assertEquals(2, sections.first().seriesCount)
        assertEquals(listOf("/b2", "/f9"), sections.first().items.map { item -> item.chapter.path })
        assertEquals(
            listOf("/b3"),
            sections
                .first()
                .items
                .first()
                .extraChapters
                .map { chapter -> chapter.path },
        )
        assertEquals(listOf("/b1"), sections.last().items.map { item -> item.chapter.path })
    }

    @Test
    fun `the first unread chapter leads and read ones follow newest first`() {
        val updates =
            listOf(
                update(work = blue, path = "/b4", order = 0L, fetch = hoursAgo(1), isRead = true),
                update(work = blue, path = "/b3", order = 1L, fetch = hoursAgo(1)),
                update(work = blue, path = "/b2", order = 2L, fetch = hoursAgo(1), isRead = true),
                update(work = blue, path = "/b1", order = 3L, fetch = hoursAgo(1), isRead = true),
            )

        val item = build(updates).single().items.single()

        assertEquals("/b3", item.chapter.path)
        assertEquals(listOf("/b4", "/b2", "/b1"), item.extraChapters.map { chapter -> chapter.path })

        val allRead = build(updates.map { it.copy(chapter = it.chapter.copy(isRead = true)) })

        val lead = allRead.single().items.single()

        assertEquals("/b4", lead.chapter.path)
    }

    @Test
    fun `rows of a day follow the newest upload unless sorted by fetch`() {
        val updates =
            listOf(
                update(work = blue, path = "/b1", order = 0L, fetch = hoursAgo(1), upload = hoursAgo(30)),
                update(work = frieren, path = "/f1", order = 0L, fetch = hoursAgo(2), upload = hoursAgo(10)),
            )

        assertEquals(listOf("/f1", "/b1"), build(updates).single().items.map { item -> item.chapter.path })
        assertEquals(
            listOf("/b1", "/f1"),
            build(updates, isSortedByFetch = true).single().items.map { item -> item.chapter.path },
        )
    }

    private fun build(
        updates: List<RecentsUpdate>,
        isSortedByFetch: Boolean = false,
    ): List<UpdatesSection> =
        UpdatesSectionsBuilder.build(updates = updates, isSortedByFetch = isSortedByFetch, zone = ZoneOffset.UTC)

    @Suppress("LongParameterList") // Each test sets a different mix of these chapter fields.
    private fun update(
        work: RecentsWork,
        path: String,
        order: Long,
        fetch: Long,
        upload: Long = 0L,
        isRead: Boolean = false,
    ): RecentsUpdate =
        RecentsUpdate(
            work = work,
            chapter =
                RecentsChapter(
                    path = path,
                    title = "Chapter $path",
                    number = null,
                    sourceOrder = order,
                    isRead = isRead,
                    isBookmarked = false,
                    scanlator = null,
                    dateFetch = fetch,
                    dateUpload = upload,
                    pagesLeft = 0L,
                ),
        )

    private fun hoursAgo(hours: Long): Long = NOW - hours * HOUR

    private fun day(daysAgo: Long): Long = TODAY - daysAgo * DAY_HOURS * HOUR

    private companion object {
        const val HOUR = 3_600_000L
        const val DAY_HOURS = 24L
        val NOW: Long = Instant.parse("2026-12-17T12:00:00Z").toEpochMilli()
        val TODAY: Long = Instant.parse("2026-12-17T00:00:00Z").toEpochMilli()
        val blue = work(id = 1L, title = "Blue Period")
        val frieren = work(id = 2L, title = "Frieren")

        fun work(
            id: Long,
            title: String,
        ): RecentsWork =
            RecentsWork(
                id = id,
                key = WorkKey(sourceId = 1L, path = "/$id"),
                title = title,
                kind = MediaKind.MANGA,
                coverUrl = null,
                isFavorite = true,
            )
    }
}
