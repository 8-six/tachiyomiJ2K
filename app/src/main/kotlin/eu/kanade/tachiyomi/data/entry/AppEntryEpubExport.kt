package eu.kanade.tachiyomi.data.entry

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.DownloadChapterInfo
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.NovelDocument
import eu.kanade.tachiyomi.core.download.NovelTextFormat
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.core.download.OfflineRead
import eu.kanade.tachiyomi.core.novel.NovelChapterFiles
import eu.kanade.tachiyomi.core.novel.epub.NovelEpubExporter
import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubExport
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.jsoup.nodes.Entities
import java.io.FileNotFoundException

/**
 * "Export as EPUB" over the downloads: each chapter is read with the offline reader the novel reader uses
 * (`content.html` and its images), and the book goes to the document the user created.
 */
@Inject
@ContributesBinding(AppScope::class)
@Suppress("LongParameterList") // The library, the downloads, the sources and the file system each back one part.
class AppEntryEpubExport(
    private val application: Application,
    private val library: LibraryRepository,
    private val editing: LibraryEditingRepository,
    private val reader: OfflineChapterReader,
    private val sources: SourceRegistry,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : EntryEpubExport {
    private val export = NovelEpubExport(entry = ::entry, chapter = ::chapter)

    @Suppress("MissingUseCall") // NovelEpubExport writes the stream it opens and closes it with use.
    override suspend fun export(
        key: WorkKey,
        chapterPaths: List<String>,
        target: String,
    ): EntryEpubResult =
        withContext(ioDispatcher) {
            val uri = target.toUri()
            val result =
                export.export(key = key, chapterPaths = chapterPaths) {
                    application.contentResolver.openOutputStream(uri, "wt")
                }

            // The file creator already made an empty document; leave none behind when no book was written.
            if (result !is EntryEpubResult.Exported) deleteEmpty(uri)

            result
        }

    // A provider that cannot delete keeps the empty file; the message already says nothing was exported.
    private fun deleteEmpty(uri: Uri) {
        try {
            DocumentsContract.deleteDocument(application.contentResolver, uri)
        } catch (_: FileNotFoundException) {
        } catch (_: SecurityException) {
        } catch (_: IllegalArgumentException) {
        } catch (_: UnsupportedOperationException) {
        }
    }

    private suspend fun entry(key: WorkKey): NovelEpubExporter.Entry? {
        val work = library.getWork(key)?.work ?: return null
        val metadata = library.getWorkMetadata(key)
        val custom = editing.custom.info(key)

        return NovelEpubExporter.Entry(
            title = custom?.title ?: work.title,
            authors = listOfNotNull(custom?.author ?: metadata?.author, custom?.artist ?: metadata?.artist),
            description = custom?.description ?: metadata?.description,
            language = sources.get(key.sourceId)?.language.orEmpty(),
            sourceId = key.sourceId,
            url = key.path,
            cover = custom?.cover?.bytes,
        )
    }

    private suspend fun chapter(
        key: WorkKey,
        path: String,
    ): EpubExportChapter? {
        val info = library.chapterDownloadInfo(key = key, chapterPath = path)
        val target = info?.let { found -> target(key = key, path = path, info = found) }
        val read = target?.let(reader::readNovel) as? OfflineRead.Ready
        val html = read?.run { contentOf(value.document) }

        return if (info == null || read == null || html == null) {
            null
        } else {
            val images =
                read.value.resources.mapNotNull { resource ->
                    reader.readResourceBytes(resource)?.let { bytes -> resource.name to bytes }
                }

            EpubExportChapter(
                sourceOrder = info.sourceOrder,
                chapter =
                    NovelEpubExporter.DownloadedChapter(
                        name = info.chapterTitle,
                        files = images.toMap() + (NovelChapterFiles.CONTENT to html.toByteArray()),
                    ),
            )
        }
    }

    // The same folder the downloader wrote and the novel reader reads; null when the source's name is unknown.
    private fun target(
        key: WorkKey,
        path: String,
        info: DownloadChapterInfo,
    ): DownloadTarget? =
        downloadSourceName(registry = sources, sourceId = key.sourceId)?.let { sourceName ->
            DownloadTarget(
                work =
                    DownloadWork(
                        source = DownloadSource(id = key.sourceId, name = sourceName),
                        path = key.path,
                        title = info.workTitle,
                    ),
                chapter =
                    DownloadChapter(
                        path = path,
                        title = info.chapterTitle,
                        scanlator = info.scanlator,
                        sourceOrder = info.sourceOrder,
                    ),
            )
        }
}

// A downloaded EPUB chapter is a book of its own; only HTML and plain text pages go into the export.
private fun contentOf(document: NovelDocument): String? =
    when (document) {
        is NovelDocument.Epub -> {
            null
        }

        is NovelDocument.Text -> {
            when (document.format) {
                NovelTextFormat.HTML -> document.text
                NovelTextFormat.TEXT -> textParagraphs(document.text)
            }
        }
    }

private fun textParagraphs(text: String): String =
    text
        .replace(oldValue = "\r\n", newValue = "\n")
        .split("\n\n")
        .map(String::trim)
        .filter(String::isNotEmpty)
        .joinToString(separator = "\n") { paragraph -> "<p>${Entities.escape(paragraph)}</p>" }
