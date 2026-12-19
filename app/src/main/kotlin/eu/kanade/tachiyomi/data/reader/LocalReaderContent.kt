package eu.kanade.tachiyomi.data.reader

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.source.local.EpubBook
import eu.kanade.tachiyomi.source.local.LocalFormat
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineDispatcher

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
                    ChapterContentResult.Ready(bitmap.asImageBitmap())
                }
            }
        } ?: failed(ChapterContentFailure.FILE_NOT_FOUND)

    fun pageBytes(
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ByteArray> =
        localSource.openPages(readerChapter(chapterPath))?.use { opened ->
            val bytes = if (name in opened.names) opened.open(name)?.use { stream -> stream.readBytes() } else null

            if (bytes == null) failed(ChapterContentFailure.FILE_NOT_FOUND) else ChapterContentResult.Ready(bytes)
        } ?: failed(ChapterContentFailure.FILE_NOT_FOUND)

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

                val bytes = read?.first
                val paragraphs = bytes?.let(::htmlParagraphs).orEmpty()

                when {
                    read == null || bytes == null -> {
                        failed(ChapterContentFailure.UNREADABLE)
                    }

                    paragraphs.isEmpty() -> {
                        failed(ChapterContentFailure.EMPTY)
                    }

                    else -> {
                        ChapterContentResult.Ready(
                            NovelChapterContent(
                                text = paragraphs.joinToString(separator = "\n\n"),
                                html = bytes.decodeToString(),
                                localImages = read.second,
                            ),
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
    ): Pair<ByteArray?, Map<String, String>> {
        val bytes = book.readBytes(section)
        val localImages =
            bytes?.let { html ->
                images.resolve(
                    html = html.decodeToString(),
                    chapterId = "$LOCAL_PREFIX$chapterPath",
                    documentPath = section,
                    read = { path -> book.readBytes(path = path, limit = NovelLocalImages.MAX_IMAGE_BYTES) },
                )
            }

        return bytes to localImages.orEmpty()
    }

    private companion object {
        const val LOCAL_PREFIX = "local:"
    }
}
