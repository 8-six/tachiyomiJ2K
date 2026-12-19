package eu.kanade.tachiyomi.domain.chapter

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChapterFlagsTest {
    private val defaults = ChapterListSettings()

    @Test
    fun `a work without local bits follows the global defaults`() {
        val global =
            ChapterListSettings(
                sort = ChapterSortOrder.NUMBER,
                isDescending = false,
                unread = ChapterTriState.INCLUDE,
                isTitleHidden = true,
            )

        // Stored J2K bits without the local flags are ignored.
        assertEquals(global, ChapterFlags.settings(flags = 0x200 or 0x1 or 0x4, defaults = global))
    }

    @Test
    fun `sorting writes J2K bits and goes back to global when it matches the defaults`() {
        val byDateAscending =
            ChapterFlags.withSort(
                flags = 0,
                sort = ChapterSortOrder.UPLOAD_DATE,
                isDescending = false,
                defaults = defaults,
            )

        assertEquals(0x1000 or 0x200 or 0x1, byDateAscending)
        assertTrue(ChapterFlags.isLocalSort(byDateAscending))
        assertEquals(
            defaults.copy(sort = ChapterSortOrder.UPLOAD_DATE, isDescending = false),
            ChapterFlags.settings(flags = byDateAscending, defaults = defaults),
        )

        val backToDefault =
            ChapterFlags.withSort(
                flags = byDateAscending,
                sort = ChapterSortOrder.SOURCE,
                isDescending = true,
                defaults = defaults,
            )

        assertFalse(ChapterFlags.isLocalSort(backToDefault))
        assertEquals(0, ChapterFlags.withGlobalSort(byDateAscending) and 0x1000)
    }

    @Test
    fun `filters write J2K bits and keep the shown display mode when they turn local`() {
        val global = defaults.copy(isTitleHidden = true)
        val flags =
            ChapterFlags.withFilters(
                flags = 0,
                unread = ChapterTriState.INCLUDE,
                downloaded = ChapterTriState.EXCLUDE,
                bookmarked = ChapterTriState.INCLUDE,
                defaults = global,
            )

        assertEquals(0x2000 or 0x2 or 0x10 or 0x20 or 0x100000, flags)
        assertEquals(
            global.copy(
                unread = ChapterTriState.INCLUDE,
                downloaded = ChapterTriState.EXCLUDE,
                bookmarked = ChapterTriState.INCLUDE,
            ),
            ChapterFlags.settings(flags = flags, defaults = global),
        )

        val cleared =
            ChapterFlags.withFilters(
                flags = flags,
                unread = ChapterTriState.ANY,
                downloaded = ChapterTriState.ANY,
                bookmarked = ChapterTriState.ANY,
                defaults = global,
            )

        assertFalse(ChapterFlags.isLocalFilter(cleared))
        assertFalse(ChapterFlags.isLocalFilter(ChapterFlags.withGlobalFilters(flags)))
    }

    @Test
    fun `hiding titles keeps the global filters`() {
        val global = defaults.copy(unread = ChapterTriState.EXCLUDE)
        val flags = ChapterFlags.withTitleHidden(flags = 0, isHidden = true, defaults = global)
        val shown = ChapterFlags.settings(flags = flags, defaults = global)

        assertTrue(ChapterFlags.isLocalFilter(flags))
        assertTrue(shown.isTitleHidden)
        assertEquals(ChapterTriState.EXCLUDE, shown.unread)
        assertFalse(
            ChapterFlags.isLocalFilter(ChapterFlags.withTitleHidden(flags, isHidden = false, defaults = global)),
        )
    }

    @Test
    fun `preference values map to tri states as J2K stores them`() {
        assertEquals(2, ChapterFilterFlags.unreadFlag(ChapterTriState.INCLUDE))
        assertEquals(4, ChapterFilterFlags.unreadFlag(ChapterTriState.EXCLUDE))
        assertEquals(0x8, ChapterFilterFlags.downloadedFlag(ChapterTriState.INCLUDE))
        assertEquals(0x40, ChapterFilterFlags.bookmarkedFlag(ChapterTriState.EXCLUDE))
        assertEquals(ChapterTriState.EXCLUDE, ChapterFilterFlags.unread(4))
        assertEquals(ChapterTriState.ANY, ChapterFilterFlags.unread(6))
        assertEquals(ChapterTriState.INCLUDE, ChapterFilterFlags.downloaded(0x8))
        assertEquals(ChapterTriState.EXCLUDE, ChapterFilterFlags.bookmarked(0x40))
        assertEquals(ChapterSortOrder.NUMBER, ChapterSortOrder.fromFlag(0x100))
        assertEquals(ChapterSortOrder.SOURCE, ChapterSortOrder.fromFlag(0x300))
    }
}
