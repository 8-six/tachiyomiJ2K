package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

private const val EPUB_EXTENSION = ".epub"

// Characters Android's document providers refuse or replace in a display name.
private val UNSAFE_NAME = Regex("""[\\/:*?"<>|\u0000-\u001F]""")

/** The export flow: which chapters go into the book, its file name and the message each result shows. */
internal class EntryEpubActions(
    private val key: WorkKey,
    private val export: EntryEpubExport,
) {
    /** The picked chapters while selecting, otherwise all of them; only downloaded ones go in. */
    fun request(state: EntryUiState): EntryEpubRequest? {
        val picked = state.selection.paths
        val paths =
            state.chapters
                .asSequence()
                .filter { row -> picked.isEmpty() || row.path in picked }
                .filter { row -> row.download?.status == ChapterDownloadStatus.DOWNLOADED }
                .map { row -> row.path }
                .toList()

        return paths.takeIf { it.isNotEmpty() }?.let { found ->
            EntryEpubRequest(fileName = fileName(state.title), chapterPaths = found)
        }
    }

    suspend fun run(
        request: EntryEpubRequest,
        target: String,
    ): EntryMessage =
        when (val result = export.export(key = key, chapterPaths = request.chapterPaths, target = target)) {
            is EntryEpubResult.Exported -> {
                EntryMessage
                    .EpubExported(chapters = result.chapters, skipped = result.skipped)
            }

            EntryEpubResult.NothingToExport -> {
                EntryMessage.EpubNothingToExport
            }

            is EntryEpubResult.Failed -> {
                EntryMessage.EpubExportFailed(result.reason)
            }
        }

    private fun fileName(title: String): String {
        val safe =
            title
                .replace(UNSAFE_NAME, "_")
                .trim()
                .trim('.')
                .ifEmpty { "book" }

        return safe + EPUB_EXTENSION
    }
}
