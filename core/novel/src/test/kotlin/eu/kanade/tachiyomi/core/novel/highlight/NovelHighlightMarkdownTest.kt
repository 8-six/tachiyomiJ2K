@file:Suppress("MultilineRawStringIndentation") // ktlint keeps the expected Markdown flush with its quotes.

package eu.kanade.tachiyomi.core.novel.highlight

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NovelHighlightMarkdownTest {
    private fun entry(
        chapterId: Long,
        chapterName: String,
        text: String,
        note: String? = null,
        start: Int = 0,
    ) = NovelHighlightMarkdown.Entry(
        highlight =
            NovelHighlight(
                chapterPath = "/chapter/$chapterId",
                start = start,
                end = start + text.length,
                text = text,
                note = note,
            ),
        chapterName = chapterName,
    )

    @Test
    fun `export matches the exact layout for two chapters and three highlights`() {
        val entries =
            listOf(
                entry(chapterId = 1, chapterName = "Chapter 1", text = "first line\nsecond line", note = "a note"),
                entry(chapterId = 1, chapterName = "Chapter 1", text = "another", start = 30),
                entry(chapterId = 2, chapterName = "Chapter 2", text = "third"),
            )
        val expected =
            """
            # My Novel

            ## Chapter 1

            > first line
            > second line

            a note

            > another

            ## Chapter 2

            > third
            """.trimIndent() + "\n"

        assertEquals(expected, NovelHighlightMarkdown.export("My Novel", entries))
    }

    @Test
    fun `chapters with the same name keep their own headings`() {
        val entries =
            listOf(
                entry(chapterId = 1, chapterName = "Section", text = "one"),
                entry(chapterId = 2, chapterName = "Section", text = "two"),
            )
        val expected =
            """
            # Same names

            ## Section

            > one

            ## Section

            > two
            """.trimIndent() + "\n"

        assertEquals(expected, NovelHighlightMarkdown.export("Same names", entries))
    }

    @Test
    fun `blank lines in a highlight become an empty quote line`() {
        val entries = listOf(entry(chapterId = 1, chapterName = "Chapter 1", text = "one\n\nthree"))
        val expected =
            """
            # Blank lines

            ## Chapter 1

            > one
            >
            > three
            """.trimIndent() + "\n"

        assertEquals(expected, NovelHighlightMarkdown.export("Blank lines", entries))
    }

    @Test
    fun `a blank note is omitted and a padded note is trimmed`() {
        val blank =
            NovelHighlightMarkdown.export(
                "T",
                listOf(entry(chapterId = 1, chapterName = "Chapter 1", text = "text", note = "   ")),
            )
        val padded =
            NovelHighlightMarkdown.export(
                "T",
                listOf(entry(chapterId = 1, chapterName = "Chapter 1", text = "text", note = "  a note  ")),
            )

        assertEquals(listOf("# T", "", "## Chapter 1", "", "> text", "").joinToString("\n"), blank)
        assertEquals(listOf("# T", "", "## Chapter 1", "", "> text", "", "a note", "").joinToString("\n"), padded)
    }

    @Test
    fun `export without highlights is only the title`() {
        assertEquals("# Empty\n", NovelHighlightMarkdown.export("Empty", emptyList()))
    }
}
