package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryBadgesTest {
    private val entryWithUnread =
        entry(
            key = workKey("/entry"),
            title = "Entry",
            details =
                LibraryDetails(
                    source = LibrarySource(name = "Fonte", languageTag = "pt-BR", isLocal = false),
                    activity = LibraryActivity(downloadedChapters = 3),
                ),
            chapters = listOf(chapter("a"), chapter("b"), chapter("c", isRead = true)),
        )

    @Test
    fun `count mode shows unread count and hides zero`() {
        val settings = LibraryBadgeSettings(unreadMode = UnreadBadgeMode.COUNT)
        val badge = LibraryBadges.badgeFor(entryWithUnread, LibrarySorting(), settings)
        val allRead = entry(workKey("/read"), "Read", chapters = listOf(chapter("a", isRead = true)))

        assertEquals(LibraryUnreadBadge.Count(2), badge.unread)
        assertEquals(
            LibraryUnreadBadge.Hidden,
            LibraryBadges.badgeFor(allRead, LibrarySorting(), settings).unread,
        )
    }

    @Test
    fun `dot mode shows a dot only when unread exists`() {
        val settings = LibraryBadgeSettings(unreadMode = UnreadBadgeMode.DOT)
        val allRead = entry(workKey("/read"), "Read", chapters = listOf(chapter("a", isRead = true)))

        assertEquals(
            LibraryUnreadBadge.Dot,
            LibraryBadges.badgeFor(entryWithUnread, LibrarySorting(), settings).unread,
        )
        assertEquals(
            LibraryUnreadBadge.Hidden,
            LibraryBadges.badgeFor(allRead, LibrarySorting(), settings).unread,
        )
    }

    @Test
    fun `none mode hides unread`() {
        val settings = LibraryBadgeSettings(unreadMode = UnreadBadgeMode.NONE)

        assertEquals(
            LibraryUnreadBadge.Hidden,
            LibraryBadges.badgeFor(entryWithUnread, LibrarySorting(), settings).unread,
        )
    }

    @Test
    fun `total chapters sorting replaces unread badge with total chapters`() {
        val settings = LibraryBadgeSettings(unreadMode = UnreadBadgeMode.NONE)
        val badge =
            LibraryBadges.badgeFor(
                entryWithUnread,
                LibrarySorting(sort = LibrarySort.TOTAL_CHAPTERS),
                settings,
            )
        val allRead = entry(workKey("/read"), "Read", chapters = listOf(chapter("a", isRead = true)))

        assertEquals(LibraryUnreadBadge.Count(3), badge.unread)
        val allReadBadge =
            LibraryBadges.badgeFor(
                allRead,
                LibrarySorting(sort = LibrarySort.TOTAL_CHAPTERS),
                settings,
            )

        assertEquals(LibraryUnreadBadge.Count(1), allReadBadge.unread)
    }

    @Test
    fun `download badge is hidden when disabled and shows counts or local`() {
        val hidden = LibraryBadges.badgeFor(entryWithUnread, LibrarySorting(), LibraryBadgeSettings())
        val shown =
            LibraryBadges.badgeFor(
                entryWithUnread,
                LibrarySorting(),
                LibraryBadgeSettings(isDownloadBadgeShown = true),
            )
        val local =
            entry(
                key = workKey("/local"),
                title = "Local",
                details = LibraryDetails(source = LibrarySource(name = "Local", isLocal = true)),
            )
        val none = entry(workKey("/none"), "None")

        assertEquals(LibraryDownloadBadge.Hidden, hidden.download)
        assertEquals(LibraryDownloadBadge.Count(3), shown.download)
        val localBadge =
            LibraryBadges.badgeFor(
                local,
                LibrarySorting(),
                LibraryBadgeSettings(isDownloadBadgeShown = true),
            )
        val noneBadge =
            LibraryBadges.badgeFor(
                none,
                LibrarySorting(),
                LibraryBadgeSettings(isDownloadBadgeShown = true),
            )

        assertEquals(LibraryDownloadBadge.Local, localBadge.download)
        assertEquals(LibraryDownloadBadge.Hidden, noneBadge.download)
    }

    @Test
    fun `language badge is shown only when enabled and non-blank`() {
        val enabled =
            LibraryBadges.badgeFor(
                entryWithUnread,
                LibrarySorting(),
                LibraryBadgeSettings(isLanguageBadgeShown = true),
            )
        val disabled = LibraryBadges.badgeFor(entryWithUnread, LibrarySorting(), LibraryBadgeSettings())
        val blank =
            entry(
                key = workKey("/blank"),
                title = "Blank",
                details = LibraryDetails(source = LibrarySource(languageTag = " ")),
            )

        assertEquals("pt-BR", enabled.languageTag)
        assertEquals(null, disabled.languageTag)
        val blankBadge =
            LibraryBadges.badgeFor(
                blank,
                LibrarySorting(),
                LibraryBadgeSettings(isLanguageBadgeShown = true),
            )

        assertEquals(null, blankBadge.languageTag)
    }
}
