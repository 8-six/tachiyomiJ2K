package eu.kanade.tachiyomi.util.chapter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChapterTitlesTest {
    @Test
    fun `title is what follows the volume and number`() {
        assertEquals("Perfect Mismatch", ChapterTitles.titleOf("Chapter 3: Perfect Mismatch"))
        assertEquals("Perfect Mismatch", ChapterTitles.titleOf("Ch. 3 - Perfect Mismatch"))
        assertEquals("The Start", ChapterTitles.titleOf("Vol.1 Ch.10.5: The Start"))
        assertEquals("Reunion", ChapterTitles.titleOf("Episode 12 | Reunion"))
        assertEquals("Fim", ChapterTitles.titleOf("Capítulo 40 - Fim"))
        assertEquals("Prologue", ChapterTitles.titleOf("0 - Prologue"))
    }

    @Test
    fun `names that are only a number have no title`() {
        assertNull(ChapterTitles.titleOf("Chapter 3"))
        assertNull(ChapterTitles.titleOf("Ch. 3.5"))
        assertNull(ChapterTitles.titleOf("Vol. 2 Chapter 14"))
        assertNull(ChapterTitles.titleOf("15"))
        assertNull(ChapterTitles.titleOf("Episode 7 -"))
    }

    @Test
    fun `a title that starts with a number is kept whole`() {
        assertEquals("100 Days Later", ChapterTitles.titleOf("100 Days Later"))
        assertEquals("Oneshot", ChapterTitles.titleOf("Oneshot"))
    }

    @Test
    fun `formats follow the setting and the series`() {
        val join = { number: String, title: String -> "$number: $title" }
        val name = "Ch. 3 - Perfect Mismatch"
        assertEquals(name, ChapterTitles.format(ChapterTitles.FORMAT_SOURCE, name, "Chapter 3", true, join))
        assertEquals(
            "Chapter 3: Perfect Mismatch",
            ChapterTitles.format(ChapterTitles.FORMAT_NUMBER_AND_TITLE, name, "Chapter 3", false, join),
        )
        assertEquals("Chapter 3", ChapterTitles.format(ChapterTitles.FORMAT_NUMBER_AND_TITLE, "Chapter 3", "Chapter 3", true, join))
        assertEquals("Chapter 3: Perfect Mismatch", ChapterTitles.format(ChapterTitles.FORMAT_CONSISTENT, name, "Chapter 3", true, join))
        assertEquals("Chapter 3", ChapterTitles.format(ChapterTitles.FORMAT_CONSISTENT, name, "Chapter 3", false, join))
        // Unknown chapter number: nothing to rebuild the name from
        assertEquals("Extra", ChapterTitles.format(ChapterTitles.FORMAT_CONSISTENT, "Extra", null, false, join))
    }
}
