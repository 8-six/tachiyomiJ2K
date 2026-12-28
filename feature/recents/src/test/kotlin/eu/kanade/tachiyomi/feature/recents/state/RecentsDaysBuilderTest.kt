package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsAddedWork
import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

class RecentsDaysBuilderTest {
    @Test
    fun `a work stands once a day with all that came out and the last chapter read, the newest chapter first`() {
        val sources =
            RecentsSources(
                history = listOf(entry(work = blue, path = "/b1", hours = 1)),
                updates =
                    listOf(
                        update(work = frieren, path = "/f1", hours = 2),
                        update(work = blue, path = "/b2", hours = 3, sourceOrder = 1L),
                        update(work = blue, path = "/b3", hours = 3, sourceOrder = 0L),
                        update(work = blue, path = "/b0", hours = 30, sourceOrder = 9L),
                    ),
            )

        assertEquals(
            listOf(
                TODAY to listOf("Blue Period" to listOf("/b3", "/b2", "/b1"), "Frieren" to listOf("/f1")),
                TODAY.minusDays(1) to listOf("Blue Period" to listOf("/b0")),
            ),
            build(sources),
        )
    }

    @Test
    fun `without the read ones a finished chapter gives way to the next one`() {
        val sources =
            RecentsSources(
                history =
                    listOf(
                        entry(work = blue, path = "/b1", hours = 1, isRead = true),
                        entry(work = frieren, path = "/f1", hours = 2, isRead = true),
                    ),
                updates = listOf(update(work = aria, path = "/a1", hours = 3, isRead = true)),
                nextUnread = mapOf(blue.id to recentsChapter(path = "/b2")),
            )

        assertEquals(setOf(blue.id, frieren.id), needingNext(sources, RecentsBuildOptions()))
        assertEquals(listOf(TODAY to listOf("Blue Period" to listOf("/b2"))), build(sources))

        val withRead = RecentsBuildOptions(isReadShown = true)

        assertEquals(emptySet<Long>(), needingNext(sources, withRead))
        assertEquals(
            listOf(
                TODAY to
                    listOf("Blue Period" to listOf("/b1"), "Frieren" to listOf("/f1"), "Aria" to listOf("/a1")),
            ),
            build(sources, withRead),
        )
    }

    @Test
    fun `an added work shows where to start only on a day with nothing else of it`() {
        val sources =
            RecentsSources(
                updates = listOf(update(work = blue, path = "/b9", hours = 1)),
                additions =
                    listOf(
                        RecentsAddedWork(work = blue, dateAdded = hoursAgo(1)),
                        RecentsAddedWork(work = frieren, dateAdded = hoursAgo(2)),
                        RecentsAddedWork(work = aria, dateAdded = hoursAgo(3)),
                    ),
                nextUnread =
                    mapOf(
                        blue.id to recentsChapter(path = "/b1", sourceOrder = 8L),
                        frieren.id to recentsChapter(path = "/f1"),
                    ),
            )

        assertEquals(
            listOf(TODAY to listOf("Blue Period" to listOf("/b9"), "Frieren" to listOf("/f1"))),
            build(sources),
        )
    }

    @Test
    fun `the search and the type narrow the works`() {
        val sources =
            RecentsSources(
                updates =
                    listOf(
                        update(work = blue, path = "/b1", hours = 1),
                        update(work = lord, path = "/l1", hours = 2),
                    ),
            )

        assertEquals(
            listOf(TODAY to listOf("Blue Period" to listOf("/b1"))),
            build(sources, RecentsBuildOptions(search = "BLUE")),
        )
        assertEquals(
            listOf(TODAY to listOf("Lord of Mysteries" to listOf("/l1"))),
            build(sources, RecentsBuildOptions(kindFilter = RecentsKindFilter.NOVEL)),
        )
    }

    @Test
    fun `the works of a day follow the upload date, or the fetch date when the setting asks`() {
        val sources =
            RecentsSources(
                updates =
                    listOf(
                        update(work = blue, path = "/b1", hours = 1, uploadHours = 9),
                        update(work = frieren, path = "/f1", hours = 2, uploadHours = 3),
                    ),
            )
        val byFetch = build(sources, RecentsBuildOptions(isSortedByFetch = true))

        assertEquals(listOf("Frieren", "Blue Period"), build(sources).single().second.map { (title, _) -> title })
        assertEquals(listOf("Blue Period", "Frieren"), byFetch.single().second.map { (title, _) -> title })
    }

    @Test
    fun `days that a kind cut at the limit does not reach wait for more`() {
        val sources =
            RecentsSources(
                limit = 2,
                history = listOf(entry(work = aria, path = "/a1", hours = 60)),
                updates =
                    listOf(
                        update(work = blue, path = "/b2", hours = 1),
                        update(work = blue, path = "/b1", hours = 30),
                    ),
            )

        assertEquals(listOf(TODAY, TODAY.minusDays(1)), build(sources).map { (date, _) -> date })
    }

    private fun needingNext(
        sources: RecentsSources,
        options: RecentsBuildOptions,
    ): Set<Long> = RecentsDaysBuilder.worksNeedingNextChapter(sources = sources, options = options)

    // Each day with its works, by title, and the paths of their chapters.
    private fun build(
        sources: RecentsSources,
        options: RecentsBuildOptions = RecentsBuildOptions(),
    ): List<Pair<LocalDate, List<Pair<String, List<String>>>>> =
        RecentsDaysBuilder.build(sources = sources, options = options, zone = ZoneOffset.UTC).map { day ->
            day.date to day.items.map { item -> item.work.title to item.chapters.map { chapter -> chapter.path } }
        }

    private fun entry(
        work: RecentsWork,
        path: String,
        hours: Long,
        isRead: Boolean = false,
    ): RecentsHistoryEntry =
        RecentsHistoryEntry(
            work = work,
            chapterPath = path,
            chapter = recentsChapter(path = path, isRead = isRead, sourceOrder = 5L),
            lastRead = hoursAgo(hours),
            readDuration = 0L,
        )

    @Suppress("LongParameterList") // The work and the chapter's own fields.
    private fun update(
        work: RecentsWork,
        path: String,
        hours: Long,
        uploadHours: Long = hours,
        sourceOrder: Long = 0L,
        isRead: Boolean = false,
    ): RecentsUpdate {
        val chapter: RecentsChapter =
            recentsChapter(
                path = path,
                isRead = isRead,
                sourceOrder = sourceOrder,
                dateFetch = hoursAgo(hours),
                dateUpload = hoursAgo(uploadHours),
            )

        return RecentsUpdate(work = work, chapter = chapter)
    }

    private fun hoursAgo(hours: Long): Long = NOW - TimeUnit.HOURS.toMillis(hours)

    private companion object {
        val TODAY: LocalDate = LocalDate.parse("2026-12-17")
        val NOW: Long = Instant.parse("2026-12-17T12:00:00Z").toEpochMilli()
        val blue = recentsWork(id = 1L, title = "Blue Period")
        val frieren = recentsWork(id = 2L, title = "Frieren")
        val aria = recentsWork(id = 3L, title = "Aria")
        val lord = recentsWork(id = 4L, title = "Lord of Mysteries", kind = MediaKind.NOVEL)
    }
}
