package eu.kanade.tachiyomi.data.reader

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.source.local.EpubBook
import eu.kanade.tachiyomi.source.local.LocalFormat
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineDispatcher
import org.jsoup.nodes.Document
import java.io.IOException

/** Local chapters, read from the same roots the local source browses and the library update scans. */
internal class LocalReaderContent(
    roots: LocalRoots,
    ioDispatcher: CoroutineDispatcher,
    private val images: NovelLocalImages,
    private val books: EpubBookCache = EpubBookCache(),
) {
    private val localSource = LocalSource(roots = roots, ioDispatcher = ioDispatcher)

    fun pageNames(chapterPath: String): ChapterContentResult<List<String>> =
        localSource.openPages(readerChapter(chapterPath))?.use { opened ->
            if (opened.names.isEmpty()) {
                failed(ChapterContentFailure.EMPTY)
            } else {
                ChapterContentResult.Ready(opened.names.toList())
            }
        } ?: failed(ChapterContentFailure.FILE_NOT_FOUND)

    fun page(
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap> =
        localSource.openPages(readerChapter(chapterPath))?.use { opened ->
            if (name !in opened.names) {
                failed(ChapterContentFailure.FILE_NOT_FOUND)
            } else {
                val bitmap = opened.open(name)?.use { stream -> BitmapFactory.decodeStream(stream) }

                if (bitmap == null) {
                    failed(ChapterContentFailure.UNREADABLE)
                } else {
                    readyPage(bitmap)
                }
            }
        } ?: failed(ChapterContentFailure.FILE_NOT_FOUND)

    // The bytes are read as they are inflated, so a damaged archive shows only here.
    fun pageBytes(
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ByteArray> =
        localSource.openPages(readerChapter(chapterPath))?.use { opened ->
            if (name in opened.names) {
                orNullOnReadError { opened.open(name)?.use { stream -> stream.readBytes() } }
                    ?.let { bytes -> ChapterContentResult.Ready(bytes) }
                    ?: failed(ChapterContentFailure.UNREADABLE)
            } else {
                failed(ChapterContentFailure.FILE_NOT_FOUND)
            }
        } ?: failed(ChapterContentFailure.FILE_NOT_FOUND)

    @Suppress("SwallowedException") // The reader says that the page cannot be read.
    private inline fun <T> orNullOnReadError(block: () -> T?): T? =
        try {
            block()
        } catch (error: IOException) {
            null
        }

    // Only the asked section is read; its images are copied out of the EPUB so the reader loads them as files. The book
    // stays open in [books], so the next section does not open the archive and parse its package document again.
    fun novelChapter(chapterPath: String): ChapterContentResult<NovelChapterContent> {
        val ref = localSource.resolve(readerChapter(chapterPath))
        val epub = ref?.format as? LocalFormat.Epub
        val section = ref?.section

        return when {
            ref == null -> {
                failed(ChapterContentFailure.FILE_NOT_FOUND)
            }

            epub == null || section == null -> {
                failed(ChapterContentFailure.UNREADABLE)
            }

            else -> {
                val read =
                    epub.file
                        .asDiskFile()
                        ?.let { file -> books.withBook(file) { book -> readSection(book, chapterPath, section) } }

                val text = read?.let { page -> chapterText(page.document) }

                when {
                    read == null -> {
                        failed(ChapterContentFailure.UNREADABLE)
                    }

                    text == null -> {
                        failed(ChapterContentFailure.EMPTY)
                    }

                    else -> {
                        ChapterContentResult.Ready(
                            NovelChapterContent(text = text, html = read.html, localImages = read.localImages),
                        )
                    }
                }
            }
        }
    }

    private fun readSection(
        book: EpubBook,
        chapterPath: String,
        section: String,
    ): Section? {
        val document = book.readBytes(section)?.let(NovelLocalImages::epubPage) ?: return null
        val html = document.outerHtml()
        val localImages =
            images.resolve(
                html = html,
                chapterId = "$LOCAL_PREFIX$chapterPath",
                documentPath = section,
                read = { path -> book.readBytes(path = path, limit = NovelLocalImages.MAX_IMAGE_BYTES) },
            )

        return Section(document = document, html = html, localImages = localImages)
    }

    private data class Section(
        val document: Document,
        val html: String,
        val localImages: Map<String, String>,
    )

    private companion object {
        const val LOCAL_PREFIX = "local:"
    }
}
