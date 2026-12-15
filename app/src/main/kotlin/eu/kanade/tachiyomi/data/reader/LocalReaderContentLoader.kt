package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.source.local.EpubBook
import eu.kanade.tachiyomi.source.local.LocalFormat
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.io.ByteArrayInputStream
import java.io.File

/** Reads chapter files from the app local folders. Network sources are not connected to the readers yet. */
@Inject
@ContributesBinding(AppScope::class)
class LocalReaderContentLoader(
    application: Application,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ReaderContentLoader {
    private val localSource =
        LocalSource(
            roots = LocalRoots { localDirectories(application = application) },
            ioDispatcher = ioDispatcher,
        )

    override suspend fun mangaPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>> =
        withContext(ioDispatcher) {
            if (key.sourceId != LocalSource.ID) {
                failed(ChapterContentFailure.UNSUPPORTED_SOURCE)
            } else {
                localSource.openPages(chapter(chapterPath))?.use { opened ->
                    if (opened.names.isEmpty()) {
                        failed(ChapterContentFailure.EMPTY)
                    } else {
                        ChapterContentResult.Ready(opened.names.toList())
                    }
                } ?: failed(ChapterContentFailure.FILE_NOT_FOUND)
            }
        }

    override suspend fun mangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap> =
        withContext(ioDispatcher) {
            if (key.sourceId != LocalSource.ID) {
                failed(ChapterContentFailure.UNSUPPORTED_SOURCE)
            } else {
                localSource.openPages(chapter(chapterPath))?.use { opened ->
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
            }
        }

    override suspend fun novelText(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<String> =
        withContext(ioDispatcher) {
            if (key.sourceId != LocalSource.ID) {
                failed(ChapterContentFailure.UNSUPPORTED_SOURCE)
            } else {
                resolveText(chapterPath = chapterPath)
            }
        }

    private fun resolveText(chapterPath: String): ChapterContentResult<String> {
        val ref = localSource.resolve(chapter(chapterPath))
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

    private fun htmlParagraphs(bytes: ByteArray): List<String> {
        val document = Jsoup.parse(ByteArrayInputStream(bytes), null, "")
        val blocks =
            document
                .body()
                .select(BLOCK_SELECTOR)
                .map { element -> element.text().trim() }
                .filter { it.isNotEmpty() }

        return blocks.ifEmpty { listOf(document.body().text().trim()).filter { it.isNotEmpty() } }
    }

    private fun chapter(chapterPath: String): SChapter = SChapter.create().apply { url = chapterPath }

    private companion object {
        const val LOCAL_DIR = "local"
        const val BLOCK_SELECTOR = "h1, h2, h3, h4, h5, h6, p, li, blockquote, pre"

        fun failed(reason: ChapterContentFailure): ChapterContentResult.Failed =
            ChapterContentResult.Failed(reason = reason)

        fun localDirectories(application: Application): List<File> =
            listOfNotNull(
                application.getExternalFilesDir(null)?.resolve(LOCAL_DIR),
                application.filesDir.resolve(LOCAL_DIR),
            ).distinct()
    }
}
