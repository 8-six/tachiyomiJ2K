package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class LibraryParityTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `the same filter and search rules apply to manga and novel`(kind: MediaKind) {
        val matching = parityEntry(path = "/match", title = "Capítulo 2", kind = kind, unread = true)
        val opposite =
            parityEntry(path = "/other", title = "Capítulo 10", kind = opposite(kind), unread = true)
        val entries = listOf(matching, opposite)
        val filter = LibraryFilter(mediaKind = kind, unread = UnreadFilter.INCLUDE)
        val search = LibrarySearch.parse("capitulo author:autora")

        val result = LibraryQuery(filter = filter, search = search).arrange(entries)

        assertEquals(listOf(matching), result.single().entries)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `the same sort, grouping and badge rules apply to manga and novel`(kind: MediaKind) {
        val ten = parityEntry(path = "/ten", title = "Capítulo 10", kind = kind, unread = true)
        val two = parityEntry(path = "/two", title = "Capítulo 2", kind = kind, unread = true)
        val entries = listOf(ten, two)
        val query =
            LibraryQuery(
                filter = LibraryFilter(mediaKind = kind),
                sorting = LibrarySorting(sort = LibrarySort.TITLE),
                grouping = LibraryGrouping.TAG,
            )

        val groups = query.arrange(entries)
        val badge =
            LibraryBadges.badgeFor(
                two,
                LibrarySorting(sort = LibrarySort.TITLE),
                LibraryBadgeSettings(
                    unreadMode = UnreadBadgeMode.COUNT,
                    isDownloadBadgeShown = true,
                    isLanguageBadgeShown = true,
                ),
            )

        assertEquals(1, groups.size)
        assertEquals(LibraryGroupKey.Tag("Ação"), groups.single().key)
        assertEquals(listOf("Capítulo 2", "Capítulo 10"), groups.single().entries.map { it.title })
        assertEquals(LibraryUnreadBadge.Count(1), badge.unread)
        assertEquals(LibraryDownloadBadge.Count(1), badge.download)
        assertEquals("pt", badge.languageTag)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `filters for unread, bookmarked, completed and tracked are format independent`(kind: MediaKind) {
        val completed =
            parityEntry(
                path = "/completed",
                title = "Completed",
                kind = kind,
                unread = true,
                options = ParityOptions(isBookmarked = true, status = PublicationStatus.COMPLETED, isTracked = true),
            )
        val ongoing =
            parityEntry(
                path = "/ongoing",
                title = "Ongoing",
                kind = kind,
                unread = false,
            )
        val filter =
            LibraryFilter(
                mediaKind = kind,
                unread = UnreadFilter.INCLUDE,
                bookmarked = FilterState.INCLUDE,
                completed = FilterState.INCLUDE,
                tracked = FilterState.INCLUDE,
            )

        val result = filter.filtered(listOf(completed, ongoing))

        assertEquals(listOf(completed), result)
        assertTrue(result.all { it.kind == kind })
    }

    private fun parityEntry(
        path: String,
        title: String,
        kind: MediaKind,
        unread: Boolean,
        options: ParityOptions = ParityOptions(),
    ): LibraryEntry =
        entry(
            key = workKey(path = path, sourceId = 7L),
            title = title,
            kind = kind,
            details =
                LibraryDetails(
                    credits = LibraryCredits(author = options.author),
                    content = LibraryContent(tags = listOf("Ação")),
                    source = LibrarySource(name = "Fonte", languageTag = "pt"),
                    publication = LibraryPublication(status = options.status),
                    activity =
                        LibraryActivity(
                            downloadedChapters = 1,
                            tracking =
                                LibraryTracking(
                                    trackedBy = if (options.isTracked) setOf(1L) else emptySet(),
                                ),
                        ),
                ),
            chapters =
                listOf(
                    chapter(
                        path = "ch1",
                        kind = kind,
                        isRead = !unread,
                        isBookmarked = options.isBookmarked,
                    ),
                ),
        )

    private data class ParityOptions(
        val author: String = "Autora",
        val isBookmarked: Boolean = false,
        val status: PublicationStatus = PublicationStatus.ONGOING,
        val isTracked: Boolean = false,
    )

    private fun opposite(kind: MediaKind): MediaKind =
        when (kind) {
            MediaKind.MANGA -> MediaKind.NOVEL
            MediaKind.NOVEL -> MediaKind.MANGA
        }
}
