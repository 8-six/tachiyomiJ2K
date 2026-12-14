@file:Suppress(
    "BooleanPropertyNaming",
    "CascadingCallWrapping",
    "LongParameterList",
    "MissingUseCall",
    "NamedArguments",
    "ReplaceSafeCallChainWithRun",
    "StringShouldBeRawString",
    "TrimMultilineRawString",
    "UnnamedParameterUse",
    "UseDataClass",
    "MaxLineLength",
) // Fixtures favor short positional calls and literal archive text over detekt style rules; streams are test-local.

package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@Suppress("DEPRECATION") // chapter_number is deprecated in the ABI but still read by the host.
class ChapterNumbersTest {
    private fun numberOf(
        name: String,
        title: String = "Manga",
    ): Float {
        val chapter = SChapter.create().apply { this.name = name }
        val manga = SManga.create().apply { this.title = title }

        ChapterNumbers.parse(chapter, manga)

        return chapter.chapter_number
    }

    @Test
    fun `ch dot marks the number`() {
        assertEquals(4f, numberOf("Mokushiroku Alice Vol.1 Ch. 4: Misrepresentation"))
    }

    @Test
    fun `a single number is the chapter`() {
        assertEquals(567f, numberOf("Bleach 567: Down With Snowwhite"))
    }

    @Test
    fun `a decimal number is kept`() {
        assertEquals(12.5f, numberOf("Chapter 12.5"))
    }

    @Test
    fun `a letter suffix becomes a fraction`() {
        assertEquals(12.2f, numberOf("Chapter 12b"))
    }

    @Test
    fun `an extra gets the extra fraction`() {
        assertEquals(7.99f, numberOf("Chapter 7 extra"))
    }

    @Test
    fun `the title is removed before the first number is read`() {
        assertEquals(3f, numberOf("Series 2 3 4", title = "Series 2"))
    }

    @Test
    fun `a name without a number stays unknown`() {
        assertEquals(-1f, numberOf("Prologue"))
    }

    @Test
    fun `a known number is not replaced`() {
        val chapter =
            SChapter.create().apply {
                name = "Chapter 9"
                chapter_number = 3f
            }

        ChapterNumbers.parse(chapter, SManga.create())

        assertEquals(3f, chapter.chapter_number)
    }
}
