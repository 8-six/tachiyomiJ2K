package eu.kanade.tachiyomi.domain.chapter

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ChapterNumberRecognitionTest {
    @Test
    fun `reads the numbers J2K reads`() {
        val expected =
            mapOf(
                "Mokushiroku Alice Vol.1 Ch. 4: Misrepresentation" to 4.0,
                "Bleach 567: Down With Snowwhite" to 567.0,
                "Prison School 12 v.1 vol004 version1243 volume64" to 12.0,
                "Vol.12 Ch.100.3" to 100.3,
                "Chapter 12-5" to 12.5,
                "Chapter 12b" to 12.2,
                "Chapter 7 extra" to 7.99,
                "Chapter 7 omake" to 7.98,
                "Chapter 7 special" to 7.97,
                "Chapter 0" to 0.0,
            )

        assertEquals(expected, expected.mapValues { (name, _) -> number(name) })
    }

    @Test
    fun `leaves the work's own title out`() {
        assertEquals(3.0, number(name = "Series 2 3 4", title = "Series 2"))
    }

    @Test
    fun `a name without a number has none`() {
        assertEquals(null, number("Prologue"))
        assertEquals(null, number(""))
    }

    private fun number(
        name: String,
        title: String = "Manga",
    ): Double? = ChapterNumberRecognition.recognize(chapterName = name, workTitle = title)
}
