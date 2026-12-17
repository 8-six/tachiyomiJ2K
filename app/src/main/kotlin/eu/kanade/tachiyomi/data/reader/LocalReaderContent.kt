package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.source.local.EpubBook
import eu.kanade.tachiyomi.source.local.LocalFormat
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File

internal class LocalReaderContent(
    application: Application,
    ioDispatcher: CoroutineDispatcher,
) {
    private val localSource =
        LocalSource(
            roots = LocalRoots { localDirectories(application = application) },
            ioDispatcher = ioDispatcher,
        )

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

    fun novelText(chapterPath: String): ChapterContentResult<String> = resolveText(chapterPath)

    private fun resolveText(chapterPath: String): ChapterContentResult<String> {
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
                val bytes = EpubBook.open(epub.file)?.use { book -> book.readBytes(section) }
                val paragraphs = bytes?.let(::htmlParagraphs).orEmpty()

                when {
                    bytes == null -> failed(ChapterContentFailure.UNREADABLE)
                    paragraphs.isEmpty() -> failed(ChapterContentFailure.EMPTY)
                    else -> ChapterContentResult.Ready(paragraphs.joinToString(separator = "\n\n"))
                }
            }
        }
    }

    internal companion object {
        private const val LOCAL_DIR = "local"

        fun localDirectories(application: Application): List<File> =
            listOfNotNull(
                application.getExternalFilesDir(null)?.resolve(LOCAL_DIR),
                application.filesDir.resolve(LOCAL_DIR),
            ).distinct()
    }
}
