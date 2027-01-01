package eu.kanade.tachiyomi.data.local

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.NovelChapterFiles
import eu.kanade.tachiyomi.core.novel.epub.NovelEpubExporter
import eu.kanade.tachiyomi.data.browse.SourceCatalogAdapter
import eu.kanade.tachiyomi.data.library.update.SourceLibraryUpdateSource
import eu.kanade.tachiyomi.data.source.UnstoredSourceEntries
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** A Local work locked with "Read as" keeps its kind when the catalog or the library update rescans its folder. */
@OptIn(ExperimentalCoroutinesApi::class)
class LockAwareLocalSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val io = UnconfinedTestDispatcher()
    private val locks = mutableMapOf<WorkKey, MediaKind>()
    private val key = WorkKey(sourceId = LocalSource.ID, path = "Novel")

    @Test
    fun `a folder of EPUB books lists as a novel until the user locks it as a comic`() =
        runTest {
            writeBook(File(folder.root, "Novel/book.epub"))
            val catalog =
                SourceCatalogAdapter(source = source(), isConfigurable = false, ioDispatcher = io)

            assertEquals(MediaKind.NOVEL, catalog.page(CatalogSection.Popular, page = 1, filters = emptyList()).kinds())

            locks[key] = MediaKind.MANGA

            assertEquals(MediaKind.MANGA, catalog.page(CatalogSection.Popular, page = 1, filters = emptyList()).kinds())
        }

    @Test
    fun `the library update reads a locked comic as one chapter per file and a book as its sections`() =
        runTest {
            writeBook(File(folder.root, "Novel/book.epub"))
            val update =
                SourceLibraryUpdateSource(
                    entries = UnstoredSourceEntries,
                    registry = SourceRegistry(),
                    localRoots = LocalRoots { listOf(folder.root) },
                    locks = { found -> locks[found] },
                    ioDispatcher = io,
                )

            assertTrue(update.chapters(key).all { chapter -> '#' in chapter.path })

            locks[key] = MediaKind.MANGA

            assertEquals(listOf("Novel/book.epub"), update.chapters(key).map { chapter -> chapter.path })
        }

    private fun source(): LocalSource =
        lockAwareLocalSource(
            roots = LocalRoots { listOf(folder.root) },
            ioDispatcher = io,
            locks = { found -> locks[found] },
        )

    private fun CatalogPage.kinds(): MediaKind = items.single().kind

    private fun writeBook(file: File) {
        val text = "Long enough text for a book. ".repeat(20)

        file.parentFile?.mkdirs()
        file.outputStream().use { output ->
            NovelEpubExporter.export(
                entry =
                    NovelEpubExporter.Entry(
                        title = "Novel",
                        authors = emptyList(),
                        description = null,
                        language = "en",
                        sourceId = LocalSource.ID,
                        url = "Novel",
                        cover = null,
                    ),
                chapters =
                    listOf("One", "Two").map { name ->
                        NovelEpubExporter.DownloadedChapter(
                            name = name,
                            files = mapOf(NovelChapterFiles.CONTENT to "<p>$text</p>".toByteArray()),
                        )
                    },
                output = output,
            )
        }
    }
}
