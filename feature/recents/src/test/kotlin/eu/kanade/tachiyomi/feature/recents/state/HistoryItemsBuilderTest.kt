package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.preferences.GroupType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

class HistoryItemsBuilderTest {
    @Test
    fun `by day folds a work's chapters read the same day into one row`() {
        val entries =
            listOf(
                entry(work = blue, path = "/b3", lastRead = hoursAgo(1)),
                entry(work = frieren, path = "/f1", lastRead = hoursAgo(2)),
                entry(work = blue, path = "/b2", lastRead = hoursAgo(3)),
                entry(work = blue, path = "/b1", lastRead = daysAgo(1)),
            )

        val items = build(entries = entries, grouping = GroupType.ByDay)

        assertEquals(listOf("/b3", "/f1", "/b1"), items.map { item -> item.readChapters.first().path })
        assertEquals(listOf("/b3", "/b2"), items.first().readChapters.map { chapter -> chapter.path })
        assertEquals(1, items.last().readChapters.size)
        assertEquals(LocalDate.parse("2026-12-16"), items.last().date)
    }

    @Test
    fun `by week folds the last seven days ending today`() {
        val entries =
            listOf(
                entry(work = blue, path = "/b3", lastRead = daysAgo(2)),
                entry(work = blue, path = "/b2", lastRead = daysAgo(6)),
                entry(work = blue, path = "/b1", lastRead = daysAgo(8)),
            )

        val items = build(entries = entries, grouping = GroupType.ByWeek)

        assertEquals(listOf("/b3", "/b1"), items.map { item -> item.readChapters.first().path })
        assertEquals(listOf("/b3", "/b2"), items.first().readChapters.map { chapter -> chapter.path })
    }

    @Test
    fun `by series keeps a work's latest chapter and never keeps every chapter`() {
        val entries =
            listOf(
                entry(work = blue, path = "/b2", lastRead = hoursAgo(1)),
                entry(work = frieren, path = "/f1", lastRead = hoursAgo(2)),
                entry(work = blue, path = "/b1", lastRead = hoursAgo(3)),
            )

        assertEquals(
            listOf("/b2", "/f1"),
            build(entries = entries, grouping = GroupType.BySeries).map { item -> item.readChapters.first().path },
        )
        assertEquals(
            listOf("/b2", "/f1", "/b1"),
            build(entries = entries, grouping = GroupType.Never).map { item -> item.readChapters.first().path },
        )
    }

    @Test
    fun `a read chapter goes on at the next unread one from the work's first row only`() {
        val entries =
            listOf(
                entry(work = blue, path = "/b2", lastRead = hoursAgo(1), isRead = true),
                entry(work = blue, path = "/b1", lastRead = daysAgo(1), isRead = true),
                entry(work = frieren, path = "/f1", lastRead = daysAgo(2), isRead = true),
            )
        val next = mapOf(blue.id to recentsChapter(path = "/b3"))

        assertEquals(setOf(blue.id, frieren.id), HistoryItemsBuilder.worksNeedingNextChapter(entries))

        val items = build(entries = entries, grouping = GroupType.ByDay, nextUnread = next)

        assertEquals(listOf("/b3", "/b1", "/f1"), items.map { item -> item.nextChapterPath })
        assertEquals(listOf("/b2", "/b1", "/f1"), items.map { item -> item.readChapters.single().path })
    }

    @Test
    fun `history of a chapter the source dropped is left out`() {
        val entries =
            listOf(
                entry(work = blue, path = "/gone", lastRead = hoursAgo(1)).copy(chapter = null),
                entry(work = blue, path = "/b1", lastRead = hoursAgo(2)),
            )

        val items = build(entries = entries, grouping = GroupType.Never)

        assertEquals(listOf("/b1"), items.map { item -> item.readChapters.first().path })
        assertEquals(emptySet<Long>(), HistoryItemsBuilder.worksNeedingNextChapter(entries))
    }

    private fun build(
        entries: List<RecentsHistoryEntry>,
        grouping: GroupType,
        nextUnread: Map<Long, RecentsChapter> = emptyMap(),
    ): List<HistoryItem> =
        HistoryItemsBuilder.build(
            entries = entries,
            grouping = grouping,
            nextUnread = nextUnread,
            now = NOW,
            zone = ZoneOffset.UTC,
        )

    private fun entry(
        work: RecentsWork,
        path: String,
        lastRead: Long,
        isRead: Boolean = false,
    ): RecentsHistoryEntry =
        RecentsHistoryEntry(
            work = work,
            chapterPath = path,
            chapter = recentsChapter(path = path, isRead = isRead),
            lastRead = lastRead,
            readDuration = 0L,
        )

    private fun hoursAgo(hours: Long): Long = NOW - TimeUnit.HOURS.toMillis(hours)

    private fun daysAgo(days: Long): Long = NOW - TimeUnit.DAYS.toMillis(days)

    private companion object {
        val NOW: Long = Instant.parse("2026-12-17T12:00:00Z").toEpochMilli()
        val blue = recentsWork(id = 1L, title = "Blue Period")
        val frieren = recentsWork(id = 2L, title = "Frieren")
    }
}
