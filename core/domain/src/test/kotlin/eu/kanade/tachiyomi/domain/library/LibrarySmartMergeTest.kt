package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibrarySmartMergeTest {
    private val duplicateChapters =
        listOf(
            chapter(path = "/n1-b", scanlator = "B", chapterNumber = 1.0, sourceOrder = 5L),
            chapter(path = "/n1-a", scanlator = "A", chapterNumber = 1.0, sourceOrder = 10L),
            chapter(path = "/n2-ab", scanlator = "A & B", chapterNumber = 2.0, sourceOrder = 2L),
            chapter(path = "/n3-c", scanlator = "C", chapterNumber = 3.0, sourceOrder = 1L),
            chapter(path = "/special", scanlator = "A"),
            chapter(path = "/negative", scanlator = "B", chapterNumber = -1.0),
        )

    @Test
    fun `scanlator parser splits the J2K separator and drops duplicates`() {
        assertEquals(listOf("A", "B"), LibrarySmartMerge.scanlators("A & B & A"))
        assertEquals(emptyList<String>(), LibrarySmartMerge.scanlators(null))
        assertEquals(emptyList<String>(), LibrarySmartMerge.scanlators("  "))
    }

    @Test
    fun `smart merge keeps one release per recognized number by priority then source order`() {
        val merged =
            LibrarySmartMerge.chapters(
                chapters = duplicateChapters,
                filteredScanlators = null,
                scanlatorPriority = "A & B",
                isSmartMergeEnabled = true,
            )

        assertEquals(
            listOf("/n1-a", "/n2-ab", "/n3-c", "/special", "/negative"),
            merged.map { chapter -> chapter.path },
        )
    }

    @Test
    fun `smart merge without priority ranks by coverage then lowercase name and source order breaks ties`() {
        val chapters =
            listOf(
                chapter(path = "/n1-b", scanlator = "B", chapterNumber = 1.0, sourceOrder = 0L),
                chapter(path = "/n1-a", scanlator = "A", chapterNumber = 1.0, sourceOrder = 5L),
                chapter(path = "/n2-b", scanlator = "B", chapterNumber = 2.0, sourceOrder = 1L),
            )
        val merged = LibrarySmartMerge.smartMerged(chapters = chapters, priority = emptyList())

        assertEquals(listOf("/n1-b", "/n2-b"), merged.map { chapter -> chapter.path })
    }

    @Test
    fun `same priority scanlator picks lower source order`() {
        val chapters =
            listOf(
                chapter(path = "/late", scanlator = "A", chapterNumber = 1.0, sourceOrder = 7L),
                chapter(path = "/early", scanlator = "A", chapterNumber = 1.0, sourceOrder = 3L),
            )

        assertEquals(
            listOf("/early"),
            LibrarySmartMerge.smartMerged(chapters = chapters, priority = listOf("A")).map { chapter -> chapter.path },
        )
    }

    @Test
    fun `filtered scanlators and blacklisted chapters are removed before merging`() {
        val chapters =
            listOf(
                chapter(path = "/a", scanlator = "A", chapterNumber = 1.0),
                chapter(path = "/b", scanlator = "B", chapterNumber = 2.0),
                chapter(path = "/ab", scanlator = "A & B", chapterNumber = 3.0),
                chapter(path = "/hidden", scanlator = "A", chapterNumber = 4.0, isBlacklisted = true),
            )
        val result =
            LibrarySmartMerge.chapters(
                chapters = chapters,
                filteredScanlators = "B & C",
                scanlatorPriority = "B & A",
                isSmartMergeEnabled = false,
            )

        assertEquals(listOf("/a"), result.map { chapter -> chapter.path })
    }

    @Test
    fun `smart merge enabled follows per work mode and global setting`() {
        assertTrue(LibrarySmartMerge.isEnabled(SmartMergeMode.ENABLED, isEnabledGlobally = false))
        assertFalse(LibrarySmartMerge.isEnabled(SmartMergeMode.DISABLED, isEnabledGlobally = true))
        assertTrue(LibrarySmartMerge.isEnabled(SmartMergeMode.FOLLOW_GLOBAL, isEnabledGlobally = true))
        assertFalse(LibrarySmartMerge.isEnabled(SmartMergeMode.FOLLOW_GLOBAL, isEnabledGlobally = false))
    }

    @Test
    fun `arrange applies smart merge before filtering, counts, badges and leaves input untouched`() {
        val chapters =
            listOf(
                chapter(path = "/n1-a", scanlator = "A", chapterNumber = 1.0, isRead = false),
                chapter(path = "/n1-b", scanlator = "B", chapterNumber = 1.0, isRead = true),
                chapter(path = "/hidden", scanlator = "A", chapterNumber = 2.0, isBlacklisted = true),
            )
        val details =
            LibraryDetails(
                scanlatorPriority = "B & A",
                activity = LibraryActivity(downloadedChapters = 1),
            )
        val entry = entry(key = workKey("/work"), title = "Work", details = details, chapters = chapters)
        val query =
            LibraryQuery(
                filter = LibraryFilter(unread = UnreadFilter.EXCLUDE),
                sorting = LibrarySorting(sort = LibrarySort.TITLE),
            )

        val arranged =
            query
                .arrange(listOf(entry))
                .single()
                .entries
                .single()
        val badge =
            LibraryBadges.badgeFor(
                entry = arranged,
                sorting = LibrarySorting(),
                settings = LibraryBadgeSettings(unreadMode = UnreadBadgeMode.COUNT),
            )

        assertEquals(1, arranged.totalChapters)
        assertEquals(1, arranged.readCount)
        assertEquals(0, arranged.unreadCount)
        assertEquals(LibraryUnreadBadge.Hidden, badge.unread)
        assertEquals(3, entry.chapters.size)
    }

    @Test
    fun `priority selection changes unread counts and category unread totals`() {
        val unreadSelected =
            entry(
                key = workKey("/unread"),
                title = "Unread",
                details =
                    LibraryDetails(
                        scanlatorPriority = "A",
                        smartMergeMode = SmartMergeMode.ENABLED,
                    ),
                chapters =
                    listOf(
                        chapter(path = "/n1-a", scanlator = "A", chapterNumber = 1.0, isRead = false),
                        chapter(path = "/n1-b", scanlator = "B", chapterNumber = 1.0, isRead = true),
                    ),
            )
        val readSelected =
            entry(
                key = workKey("/read"),
                title = "Read",
                details =
                    LibraryDetails(
                        scanlatorPriority = "B",
                        smartMergeMode = SmartMergeMode.ENABLED,
                    ),
                chapters =
                    listOf(
                        chapter(path = "/n1-a", scanlator = "A", chapterNumber = 1.0, isRead = false),
                        chapter(path = "/n1-b", scanlator = "B", chapterNumber = 1.0, isRead = true),
                    ),
            )
        val group =
            LibraryQuery(
                sorting = LibrarySorting(sort = LibrarySort.TITLE),
                grouping = LibraryGrouping.UNGROUPED,
            ).arrange(listOf(unreadSelected, readSelected)).single()

        assertEquals(1, group.unreadCount)
        assertEquals(listOf(0, 1), group.entries.map { entry -> entry.unreadCount })
        val badge =
            LibraryBadges.badgeFor(
                entry = group.entries.single { entry -> entry.key == workKey("/unread") },
                sorting = LibrarySorting(),
                settings = LibraryBadgeSettings(unreadMode = UnreadBadgeMode.COUNT),
            )

        assertEquals(LibraryUnreadBadge.Count(1), badge.unread)
    }

    @Test
    fun `smart merge can be forced on or off per work and globally`() {
        val chapters =
            listOf(
                chapter(path = "/a", scanlator = "A", chapterNumber = 1.0),
                chapter(path = "/b", scanlator = "B", chapterNumber = 1.0),
            )
        val base = LibraryDetails(scanlatorPriority = "A")
        val disabledMerge =
            LibrarySmartMerge.chapters(
                chapters = chapters,
                filteredScanlators = null,
                scanlatorPriority = "A",
                isSmartMergeEnabled = false,
            )
        val enabledMerge =
            LibrarySmartMerge.chapters(
                chapters = chapters,
                filteredScanlators = null,
                scanlatorPriority = "A",
                isSmartMergeEnabled = true,
            )

        assertEquals(2, disabledMerge.size)
        assertEquals(1, enabledMerge.size)
        assertEquals(
            1,
            entry(
                key = workKey("/enabled"),
                title = "Enabled",
                details = base.copy(smartMergeMode = SmartMergeMode.ENABLED),
                chapters = chapters,
            ).applySmartMerge(LibrarySmartMergeSettings(isEnabledGlobally = false))
                .chapters
                .size,
        )
        assertEquals(
            2,
            entry(
                key = workKey("/disabled"),
                title = "Disabled",
                details = base.copy(smartMergeMode = SmartMergeMode.DISABLED),
                chapters = chapters,
            ).applySmartMerge(LibrarySmartMergeSettings(isEnabledGlobally = true))
                .chapters
                .size,
        )
    }
}
