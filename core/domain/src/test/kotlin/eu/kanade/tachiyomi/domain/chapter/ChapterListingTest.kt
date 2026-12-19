package eu.kanade.tachiyomi.domain.chapter

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ChapterListingTest {
    // Source order 0 is the newest chapter, as sources list them.
    private val third = chapter(path = "/3", sourceOrder = 0, number = 3.0, date = 300, isBookmarked = true)
    private val second = chapter(path = "/2", sourceOrder = 1, number = 2.0, date = 100, isRead = true)
    private val first = chapter(path = "/1", sourceOrder = 2, number = 1.0, date = 200)
    private val all = listOf(second, first, third)

    @Test
    fun `the three sorts follow J2K in both directions`() {
        assertEquals(listOf("/3", "/2", "/1"), paths(ChapterListSettings()))
        assertEquals(listOf("/1", "/2", "/3"), paths(ChapterListSettings(isDescending = false)))
        assertEquals(listOf("/3", "/2", "/1"), paths(ChapterListSettings(sort = ChapterSortOrder.NUMBER)))
        assertEquals(
            listOf("/1", "/2", "/3"),
            paths(ChapterListSettings(sort = ChapterSortOrder.NUMBER, isDescending = false)),
        )
        assertEquals(listOf("/3", "/1", "/2"), paths(ChapterListSettings(sort = ChapterSortOrder.UPLOAD_DATE)))
        assertEquals(
            listOf("/2", "/1", "/3"),
            paths(ChapterListSettings(sort = ChapterSortOrder.UPLOAD_DATE, isDescending = false)),
        )
    }

    @Test
    fun `read downloaded and bookmarked filters keep or drop chapters`() {
        assertEquals(listOf("/3", "/1"), paths(ChapterListSettings(unread = ChapterTriState.INCLUDE)))
        assertEquals(listOf("/2"), paths(ChapterListSettings(unread = ChapterTriState.EXCLUDE)))
        assertEquals(listOf("/3"), paths(ChapterListSettings(bookmarked = ChapterTriState.INCLUDE)))
        assertEquals(listOf("/2", "/1"), paths(ChapterListSettings(bookmarked = ChapterTriState.EXCLUDE)))
        assertEquals(listOf("/1"), paths(ChapterListSettings(downloaded = ChapterTriState.INCLUDE)))
        assertEquals(listOf("/3", "/2"), paths(ChapterListSettings(downloaded = ChapterTriState.EXCLUDE)))
    }

    @Test
    fun `hidden groups and hidden chapters drop out and smart merge keeps the preferred group`() {
        val alpha = chapter(path = "/a1", sourceOrder = 0, number = 1.0, scanlator = "Alpha")
        val beta = chapter(path = "/b1", sourceOrder = 1, number = 1.0, scanlator = "Beta")
        val betaTwo = chapter(path = "/b2", sourceOrder = 2, number = 2.0, scanlator = "Beta")
        val blacklisted = chapter(path = "/x", sourceOrder = 3, number = 9.0).copy(isBlacklisted = true)
        val chapters = listOf(alpha, beta, betaTwo, blacklisted)
        val settings = ChapterListSettings(sort = ChapterSortOrder.NUMBER, isDescending = false)

        fun visible(scanlators: ScanlatorSettings): List<String> {
            val shown =
                ChapterListing.visible(
                    chapters = chapters,
                    settings = settings,
                    scanlators = scanlators,
                    isSmartMergeGlobal = false,
                    isDownloaded = { false },
                )

            return shown.map { chapter -> chapter.path }
        }

        assertEquals(listOf("/a1", "/b1", "/b2"), visible(ScanlatorSettings()))
        assertEquals(listOf("/b1", "/b2"), visible(ScanlatorSettings(hidden = setOf("Alpha"))))
        assertEquals(
            listOf("/b1", "/b2"),
            visible(ScanlatorSettings(priority = listOf("Beta"), mergeMode = SmartMergeMode.ENABLED)),
        )
        assertEquals(
            listOf("/a1", "/b2"),
            visible(ScanlatorSettings(priority = listOf("Alpha"), mergeMode = SmartMergeMode.ENABLED)),
        )
    }

    @Test
    fun `next unread follows reading order of the sort and previous chapters run before the one picked`() {
        val listed =
            ChapterListing.visible(
                chapters = all,
                settings = ChapterListSettings(),
                scanlators = ScanlatorSettings(),
                isSmartMergeGlobal = false,
                isDownloaded = { false },
            )

        assertEquals("/1", ChapterListing.nextUnread(listed, ChapterSortOrder.SOURCE)?.path)
        assertEquals("/1", ChapterListing.nextUnread(listed, ChapterSortOrder.NUMBER)?.path)
        assertEquals(
            "/1",
            ChapterListing.nextUnread(listed.filter { it.path != "/3" }, ChapterSortOrder.UPLOAD_DATE)?.path,
        )
        assertNull(ChapterListing.nextUnread(listOf(second), ChapterSortOrder.SOURCE))

        assertEquals(
            listOf("/1", "/2"),
            ChapterListing.previous(listed, path = "/3", isDescending = true).map { it.path },
        )
        assertEquals(listOf("/3"), ChapterListing.previous(listed, path = "/2", isDescending = false).map { it.path })
        assertEquals(emptyList<Chapter>(), ChapterListing.previous(listed, path = "/gone", isDescending = true))
    }

    private fun paths(settings: ChapterListSettings): List<String> {
        val shown =
            ChapterListing.visible(
                chapters = all,
                settings = settings,
                scanlators = ScanlatorSettings(),
                isSmartMergeGlobal = true,
                isDownloaded = { chapter -> chapter.path == "/1" },
            )

        return shown.map { chapter -> chapter.path }
    }

    @Suppress("LongParameterList") // A fixture that names each field the sorts and filters read.
    private fun chapter(
        path: String,
        sourceOrder: Long,
        number: Double,
        date: Long = 0,
        isRead: Boolean = false,
        isBookmarked: Boolean = false,
        scanlator: String? = null,
    ): Chapter =
        Chapter(
            path = path,
            title = path,
            sourceOrder = sourceOrder,
            position = ReadingPosition.Page(0),
            isRead = isRead,
            isBookmarked = isBookmarked,
            scanlator = scanlator,
            chapterNumber = number,
            dateUpload = date,
        )
}
