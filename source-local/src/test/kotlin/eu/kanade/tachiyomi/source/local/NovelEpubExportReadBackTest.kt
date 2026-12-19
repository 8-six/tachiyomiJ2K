package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.core.novel.NovelChapterFiles
import eu.kanade.tachiyomi.core.novel.epub.NovelEpubExporter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/** A novel exported from its downloads opens again in Local with the same chapters, titles and pictures. */
class NovelEpubExportReadBackTest {
    @Test
    fun `local reads back an exported book with its chapters, titles, details and images`() {
        val bytes = export()

        EpubBook.open(bytes).use { opened ->
            val epub = checkNotNull(opened) { "The export does not open as an EPUB" }

            assertEquals("A Novel", epub.metadata.title)
            assertEquals(listOf("Ann", "Bob"), epub.metadata.authors)
            assertEquals("About it", epub.metadata.description)
            assertNotNull(epub.metadata.coverPath)

            // The cover page is not in the table of contents, so it has no title.
            assertEquals(listOf("Chapter 1", "Chapter 2"), epub.sections.mapNotNull { section -> section.title })
            assertTrue(epub.isBook())

            val picture = epub.imagePaths().single { path -> "c1_" in path }

            assertEquals("OEBPS/images/c1_pic_1.png", picture)
            assertEquals(PNG_BYTES.toList(), epub.readBytes(picture)?.toList())
        }
    }

    @Test
    fun `the mimetype entry comes first and is stored`() {
        ZipInputStream(ByteArrayInputStream(export())).use { zip ->
            val first = checkNotNull(zip.nextEntry) { "The export is empty" }

            assertEquals("mimetype", first.name)
            assertEquals(ZipEntry.STORED, first.method)
            assertEquals("application/epub+zip", zip.readBytes().toString(Charsets.US_ASCII))
        }
    }

    private fun export(): ByteArray {
        val text = "Long enough text for a book. ".repeat(20)
        val chapters =
            listOf(
                NovelEpubExporter.DownloadedChapter(
                    name = "Chapter 1",
                    files =
                        mapOf(
                            NovelChapterFiles.CONTENT to
                                """<p>$text</p><img src="https://x/p.png" data-novel-local="pic 1.png">"""
                                    .toByteArray(),
                            "pic 1.png" to PNG_BYTES,
                        ),
                ),
                NovelEpubExporter.DownloadedChapter(
                    name = "Chapter 2",
                    files = mapOf(NovelChapterFiles.CONTENT to "<p>$text</p>".toByteArray()),
                ),
                NovelEpubExporter.DownloadedChapter(name = "Not downloaded", files = emptyMap()),
            )
        val entry =
            NovelEpubExporter.Entry(
                title = "A Novel",
                authors = listOf("Ann, Bob"),
                description = "About it",
                language = "en",
                sourceId = 1L,
                url = "/novel",
                cover = PNG_BYTES,
            )
        val output = ByteArrayOutputStream()

        assertEquals(
            2,
            NovelEpubExporter.export(entry = entry, chapters = chapters, output = output, now = Instant.EPOCH),
        )

        return output.toByteArray()
    }
}
