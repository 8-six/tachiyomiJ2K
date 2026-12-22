package eu.kanade.tachiyomi.novel.highlight

import eu.kanade.tachiyomi.data.backup.models.BackupHighlight
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX -->

@OptIn(ExperimentalSerializationApi::class)
class NovelHighlightMarkdownTest {
    private fun entry(
        chapterId: Long,
        chapterName: String,
        text: String,
        note: String? = null,
        start: Int = 0,
    ) = NovelHighlightRepository.Entry(
        highlight =
            NovelHighlight(
                mangaId = 1,
                chapterId = chapterId,
                start = start,
                end = start + text.length,
                text = text,
                note = note,
                dateCreated = 0,
            ),
        chapterName = chapterName,
        chapterUrl = "/chapter/$chapterId",
    )

    private fun roundTrip(manga: BackupManga): BackupManga =
        ProtoBuf.decodeFromByteArray(BackupManga.serializer(), ProtoBuf.encodeToByteArray(BackupManga.serializer(), manga))

    @Test
    fun `export matches the exact layout for two chapters and three highlights`() {
        val entries =
            listOf(
                entry(1, "Chapter 1", "first line\nsecond line", note = "a note"),
                entry(1, "Chapter 1", "another", start = 30),
                entry(2, "Chapter 2", "third"),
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
                entry(1, "Section", "one"),
                entry(2, "Section", "two"),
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
        val entries = listOf(entry(1, "Chapter 1", "one\n\nthree"))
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
                listOf(entry(1, "Chapter 1", "text", note = "   ")),
            )
        val padded =
            NovelHighlightMarkdown.export(
                "T",
                listOf(entry(1, "Chapter 1", "text", note = "  a note  ")),
            )
        assertEquals("# T\n\n## Chapter 1\n\n> text\n", blank)
        assertEquals("# T\n\n## Chapter 1\n\n> text\n\na note\n", padded)
    }

    @Test
    fun `export without highlights is only the title`() {
        assertEquals("# Empty\n", NovelHighlightMarkdown.export("Empty", emptyList()))
    }

    @Test
    fun `highlights survive a protobuf round trip`() {
        val highlights =
            listOf(
                BackupHighlight(
                    chapterUrl = "/chapter/1",
                    start = 1,
                    end = 5,
                    text = "hello",
                    color = 2,
                    note = "a note",
                    dateCreated = 123L,
                ),
                BackupHighlight(chapterUrl = "/chapter/2", start = 0, end = 10, text = "world\nagain"),
            )
        val decoded = roundTrip(BackupManga(source = 1, url = "/novel", highlights = highlights))
        assertEquals(highlights, decoded.highlights)
    }

    @Test
    fun `a backup encoded without highlights decodes with an empty list`() {
        // Older backups have no 902 field: the default is an empty list.
        val decoded = roundTrip(BackupManga(source = 1, url = "/novel"))
        assertTrue(decoded.highlights.isEmpty())
    }
}
// 8SIX <--
