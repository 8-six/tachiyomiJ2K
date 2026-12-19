package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationFlagsTest {
    @Test
    fun `the J2K default turns every box on`() {
        assertEquals(MigrationFlags(), MigrationFlags.fromBits(Int.MAX_VALUE))
    }

    @Test
    fun `a J2K value moves history with chapters and keeps downloads`() {
        val chaptersOnly = MigrationFlags.fromBits(0b0001)

        assertTrue(chaptersOnly.hasChapters)
        assertTrue(chaptersOnly.hasHistory)
        assertFalse(chaptersOnly.hasCategories)
        assertFalse(chaptersOnly.hasTracking)
        assertFalse(chaptersOnly.hasCustomInfo)
        assertTrue(chaptersOnly.hasDownloads)
        assertFalse(MigrationFlags.fromBits(0b1110).hasHistory)
    }

    @Test
    fun `every Tachi box survives a round trip`() {
        val values =
            listOf(
                MigrationFlags(),
                MigrationFlags(hasChapters = false),
                MigrationFlags(hasHistory = false),
                MigrationFlags(hasCategories = false),
                MigrationFlags(hasTracking = false),
                MigrationFlags(hasCustomInfo = false),
                MigrationFlags(hasDownloads = false),
                MigrationFlags.NONE,
            )

        for (flags in values) {
            assertEquals(flags, MigrationFlags.fromBits(flags.toBits()))
        }
    }

    @Test
    fun `a Tachi value keeps the J2K bits J2K reads`() {
        val bits = MigrationFlags(hasCategories = false, hasCustomInfo = false).toBits()

        assertEquals(0b0101, bits and 0b1111)
    }

    @Test
    fun `restrict drops every box that is off`() {
        val plan = fullPlan()
        val restricted = plan.restrictedTo(MigrationFlags.NONE)

        assertTrue(restricted.chapters.isEmpty())
        assertTrue(restricted.history.isEmpty())
        assertTrue(restricted.categories.isEmpty())
        assertTrue(restricted.tracking.isEmpty())
        assertTrue(restricted.downloads.isEmpty())
        assertTrue(restricted.unmatched.downloads.isEmpty())
        assertNull(restricted.customInfo)
        assertFalse(restricted.hasCustomCover)
        assertTrue(restricted.conflicts.none { conflict -> conflict is MigrationConflict.ExistingChapterState })
        assertEquals(plan.unmatched.sourceChapters, restricted.unmatched.sourceChapters)
    }

    @Test
    fun `restrict keeps everything when every box is on`() {
        val plan = fullPlan()

        assertEquals(plan, plan.restrictedTo(MigrationFlags()))
    }

    @Test
    fun `history still maps when chapter state stays behind`() {
        val restricted = fullPlan().restrictedTo(MigrationFlags(hasChapters = false))

        assertTrue(restricted.chapters.isEmpty())
        assertEquals(listOf("/d1"), restricted.history.map { entry -> entry.chapterPath })
        assertEquals(listOf("/d1"), restricted.downloads.map { download -> download.targetChapterPath })
    }

    @Test
    fun `unmatched source chapters carry their titles`() {
        assertEquals(listOf("Chapter 9"), fullPlan().unmatched.sourceChapterTitles)
    }

    private fun fullPlan(): MigrationPlan {
        val source =
            MigrationSource(
                work = Work(key = WorkKey(1, "/source"), title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                chapters =
                    listOf(
                        chapter(path = "/s1", title = "Chapter 1", isRead = true),
                        chapter(path = "/s9", title = "Chapter 9"),
                    ),
                categories = listOf("Lendo"),
                history = listOf(MigrationReadHistory(chapterPath = "/s1", lastRead = 5, readDuration = 7)),
                tracking = listOf(MigrationTracking(syncId = 1, libraryId = 1, mediaId = 2, lastChapterRead = 1f)),
                downloadedChapterPaths = setOf("/s1", "/s9"),
                customInfo = MigrationCustomInfo(title = "Custom"),
                hasCustomCover = true,
            )
        val destination =
            MigrationDestination(
                candidate =
                    MigrationCandidate(
                        key = WorkKey(2, "/dest"),
                        title = "Obra",
                        author = null,
                        kind = MediaKind.MANGA,
                        chapterCount = 1,
                    ),
                chapters = listOf(chapter(path = "/d1", title = "Chapter 1", position = 3, isBookmarked = true)),
            )
        val result =
            MigrationPlanner.plan(source = source, destination = destination, mode = MigrationMode.MOVE, now = 1)

        return assertInstanceOf(MigrationPlanningResult.Planned::class.java, result).plan
    }

    private fun chapter(
        path: String,
        title: String,
        position: Long = 0,
        isRead: Boolean = false,
        isBookmarked: Boolean = false,
    ): Chapter =
        Chapter(
            path = path,
            title = title,
            sourceOrder = 0,
            position = ReadingPosition.Page(position),
            isRead = isRead,
            isBookmarked = isBookmarked,
        )
}
