package eu.kanade.tachiyomi.data.entry

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.epub.NovelEpubExporter
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubResult
import java.io.IOException
import java.io.OutputStream

/**
 * Collects a novel's downloaded chapters in reading order and writes them as one EPUB with [NovelEpubExporter]. The
 * output opens only once a chapter was read, so a choice with nothing downloaded writes nothing.
 */
internal class NovelEpubExport(
    private val entry: suspend (WorkKey) -> NovelEpubExporter.Entry?,
    private val chapter: suspend (WorkKey, String) -> EpubExportChapter?,
) {
    suspend fun export(
        key: WorkKey,
        chapterPaths: List<String>,
        open: () -> OutputStream?,
    ): EntryEpubResult {
        val details = entry(key)
        val paths = chapterPaths.distinct()
        val found = paths.mapNotNull { path -> chapter(key, path) }
        val read = found.sortedByDescending { chapter -> chapter.sourceOrder }.map { chapter -> chapter.chapter }

        return if (details == null || read.isEmpty()) {
            EntryEpubResult.NothingToExport
        } else {
            write(details = details, chapters = read, total = paths.size, open = open)
        }
    }

    private fun write(
        details: NovelEpubExporter.Entry,
        chapters: List<NovelEpubExporter.DownloadedChapter>,
        total: Int,
        open: () -> OutputStream?,
    ): EntryEpubResult =
        try {
            val output = open() ?: throw IOException("The file cannot be written")
            val written = output.use { stream -> NovelEpubExporter.export(details, chapters, stream) }

            if (written == 0) {
                EntryEpubResult.NothingToExport
            } else {
                EntryEpubResult.Exported(chapters = written, skipped = total - written)
            }
        } catch (error: IOException) {
            EntryEpubResult.Failed(error.message)
        } catch (error: SecurityException) {
            EntryEpubResult.Failed(error.message)
        }
}
