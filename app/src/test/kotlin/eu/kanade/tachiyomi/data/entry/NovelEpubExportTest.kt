package eu.kanade.tachiyomi.data.entry

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.NovelChapterFiles
import eu.kanade.tachiyomi.core.novel.epub.NovelEpubExporter
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubResult
import eu.kanade.tachiyomi.source.local.EpubBook
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream

/** The export use case over fake downloads: reading order, skipped chapters, and a book Local reads back. */
class NovelEpubExportTest {
    private val key = WorkKey(sourceId = 5L, path = "/novel")
    private val text = "Long enough text for a book. ".repeat(20)
    private val downloads =
        mapOf(
            "/c1" to stored(order = 2L, name = "Chapter 1"),
            "/c2" to stored(order = 1L, name = "Chapter 2"),
        )
    private val export =
        NovelEpubExport(
            entry = { found ->
                NovelEpubExporter.Entry(
                    title = "A Novel",
                    authors = listOf("Ann"),
                    description = "About it",
                    language = "en",
                    sourceId = found.sourceId,
                    url = found.path,
                    cover = null,
                )
            },
            chapter = { _, path -> downloads[path] },
        )

    @Test
    fun `downloaded chapters go into the book oldest first and the rest are counted as skipped`() =
        runTest {
            val output = ByteArrayOutputStream()

            val result = export.export(key = key, chapterPaths = listOf("/c2", "/missing", "/c1")) { output }

            assertEquals(EntryEpubResult.Exported(chapters = 2, skipped = 1), result)
            EpubBook.open(output.toByteArray()).use { opened ->
                val book = checkNotNull(opened) { "The export does not open as an EPUB" }

                assertEquals("A Novel", book.metadata.title)
                assertEquals(listOf("Chapter 1", "Chapter 2"), book.sections.mapNotNull { section -> section.title })
                assertTrue(book.isBook())
            }
        }

    @Test
    fun `nothing downloaded writes nothing and never opens the file`() =
        runTest {
            var isOpened = false

            val result =
                export.export(key = key, chapterPaths = listOf("/missing")) {
                    isOpened = true
                    ByteArrayOutputStream()
                }

            assertEquals(EntryEpubResult.NothingToExport, result)
            assertFalse(isOpened)
        }

    @Test
    @Suppress("MissingUseCall") // The export closes the stream it is handed.
    fun `a file that cannot be written fails with its reason`() =
        runTest {
            val broken =
                object : OutputStream() {
                    override fun write(b: Int): Unit = throw IOException("Disk full")
                }

            assertEquals(
                EntryEpubResult.Failed("Disk full"),
                export.export(key = key, chapterPaths = listOf("/c1")) { broken },
            )
            assertEquals(
                EntryEpubResult.Failed("The file cannot be written"),
                export.export(key = key, chapterPaths = listOf("/c1")) { null },
            )
        }

    private fun stored(
        order: Long,
        name: String,
    ) = EpubExportChapter(
        sourceOrder = order,
        chapter =
            NovelEpubExporter.DownloadedChapter(
                name = name,
                files = mapOf(NovelChapterFiles.CONTENT to "<p>$text</p>".toByteArray()),
            ),
    )
}
