package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsAddedWork
import eu.kanade.tachiyomi.core.data.recents.RecentsChapter
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RecentsEntriesBuilderTest {
    private val blue = work(id = 1L, title = "Blue Period")
    private val frieren = work(id = 2L, title = "Frieren")
    private val mysteries = work(id = 3L, title = "Lord of Mysteries", kind = MediaKind.NOVEL)

    @Test
    fun `grouped recents put the section with the newest activity first`() {
        val sources =
            RecentsSources(
                history = listOf(history(work = blue, chapter = chapter(path = "/b2", isRead = true), lastRead = 300L)),
                updates = listOf(RecentsUpdate(work = frieren, chapter = chapter(path = "/f9", fetch = 500L))),
                additions = listOf(RecentsAddedWork(work = mysteries, dateAdded = 100L)),
                nextUnread = mapOf(blue.id to chapter(path = "/b3"), mysteries.id to chapter(path = "/m1")),
            )

        val sections = build(sources)

        assertEquals(
            listOf(RecentsGroup.NEW_CHAPTERS, RecentsGroup.CONTINUE_READING, RecentsGroup.NEW_ADDITIONS),
            sections.map { section -> section.group },
        )

        val reading = sections[1].entries.single() as RecentsEntry.Reading

        assertEquals("/b3", reading.item.chapter.path)
        assertTrue(reading.item.isNextChapter)
        assertEquals(
            "/b2",
            reading.item.extraChapters
                .single()
                .path,
        )
        assertEquals("/m1", (sections[2].entries.single() as RecentsEntry.Addition).item.chapter.path)
    }

    @Test
    fun `a finished work leaves continue reading unless read chapters are shown`() {
        val sources =
            RecentsSources(
                history = listOf(history(work = blue, chapter = chapter(path = "/b9", isRead = true), lastRead = 300L)),
                updates = emptyList(),
                additions = emptyList(),
                nextUnread = emptyMap(),
            )

        assertTrue(build(sources).isEmpty())

        val shown = build(sources, isReadShown = true).single().entries.single() as RecentsEntry.Reading

        assertEquals("/b9", shown.item.chapter.path)
    }

    @Test
    fun `grouped recents show four new chapters and fill nine rows with reading`() {
        val works = (1L..12L).map { id -> work(id = id, title = "Work $id") }
        val sources =
            RecentsSources(
                history =
                    works.take(7).map { work ->
                        history(work = work, chapter = chapter(path = "/r${work.id}"), lastRead = work.id)
                    },
                updates =
                    works.drop(7).map { work ->
                        RecentsUpdate(work = work, chapter = chapter(path = "/n${work.id}", fetch = 100L + work.id))
                    },
                additions = emptyList(),
                nextUnread = emptyMap(),
            )

        val sections = build(sources)

        assertEquals(4, sections.first().entries.size)
        assertEquals(5, sections.last().entries.size)
    }

    @Test
    fun `a new chapter row offers the first chapter in reading order of the same update`() {
        val sources =
            RecentsSources(
                history = emptyList(),
                updates =
                    listOf(
                        RecentsUpdate(work = blue, chapter = chapter(path = "/b5", order = 0L, fetch = HOUR * 30)),
                        RecentsUpdate(work = blue, chapter = chapter(path = "/b4", order = 1L, fetch = HOUR * 30)),
                        RecentsUpdate(work = blue, chapter = chapter(path = "/b3", order = 2L, fetch = HOUR)),
                        RecentsUpdate(work = blue, chapter = chapter(path = "/b2", order = 3L, isRead = true)),
                    ),
                additions = emptyList(),
                nextUnread = emptyMap(),
            )

        val entry = build(sources).single().entries.single() as RecentsEntry.NewChapter

        assertEquals("/b4", entry.item.chapter.path)
    }

    @Test
    fun `the flat list keeps one row per work and a search lists every match`() {
        val sources =
            RecentsSources(
                history = listOf(history(work = blue, chapter = chapter(path = "/b2"), lastRead = 300L)),
                updates = listOf(RecentsUpdate(work = blue, chapter = chapter(path = "/b5", fetch = 500L))),
                additions = listOf(RecentsAddedWork(work = frieren, dateAdded = 100L)),
                nextUnread = mapOf(blue.id to chapter(path = "/b2"), frieren.id to chapter(path = "/f1")),
            )

        val flat = build(sources, isGrouped = false).single()

        assertEquals(null, flat.group)
        assertEquals(listOf("new|1|/b5", "added|2|/f1"), flat.entries.map { entry -> entry.key })

        val found = build(sources, search = "blue").single()

        assertEquals(listOf("new|1|/b5", "reading|1|/b2"), found.entries.map { entry -> entry.key })
    }

    private fun build(
        sources: RecentsSources,
        isGrouped: Boolean = true,
        search: String = "",
        isReadShown: Boolean = false,
    ): List<RecentsSection> =
        RecentsEntriesBuilder.build(
            sources = sources,
            options =
                RecentsBuildOptions(
                    isGrouped = isGrouped,
                    search = search,
                    kindFilter = RecentsKindFilter.ALL,
                    isReadShown = isReadShown,
                ),
        )

    private fun history(
        work: RecentsWork,
        chapter: RecentsChapter,
        lastRead: Long,
    ): RecentsHistoryEntry =
        RecentsHistoryEntry(
            work = work,
            chapterPath = chapter.path,
            chapter = chapter,
            lastRead = lastRead,
            readDuration = 0L,
        )

    private fun chapter(
        path: String,
        order: Long = 0L,
        isRead: Boolean = false,
        fetch: Long = 0L,
    ): RecentsChapter =
        RecentsChapter(
            path = path,
            title = "Chapter $path",
            number = null,
            sourceOrder = order,
            isRead = isRead,
            isBookmarked = false,
            scanlator = null,
            dateFetch = fetch,
            dateUpload = fetch,
            pagesLeft = 0L,
        )

    private fun work(
        id: Long,
        title: String,
        kind: MediaKind = MediaKind.MANGA,
    ): RecentsWork =
        RecentsWork(
            id = id,
            key = WorkKey(sourceId = 1L, path = "/w$id"),
            title = title,
            kind = kind,
            coverUrl = null,
            isFavorite = true,
        )

    private companion object {
        const val HOUR = 3_600_000L
    }
}
