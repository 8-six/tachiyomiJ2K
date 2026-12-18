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

    // The section's relative images and links stay unresolved: the reader cannot load from inside the EPUB yet.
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
                val bytes =
                    epub.file
                        .asDiskFile()
                        ?.let { file -> EpubBook.open(file)?.use { book -> book.readBytes(section) } }

                val paragraphs = bytes?.let(::htmlParagraphs).orEmpty()

                when {
                    bytes == null -> {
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
                            ),
                        )
                    }
                }
            }
        }
    }
}
