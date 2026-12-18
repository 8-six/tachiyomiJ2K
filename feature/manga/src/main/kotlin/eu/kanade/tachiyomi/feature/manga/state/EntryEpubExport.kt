package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Writes a novel's downloaded chapters to one EPUB book; the app reads the downloads and the file the user picked. */
fun interface EntryEpubExport {
    /**
     * Writes the downloaded ones of [chapterPaths] of [key], in reading order, to the document at [target], a content
     * address from the system's file creator. Chapters that are not downloaded are skipped and counted.
     */
    suspend fun export(
        key: WorkKey,
        chapterPaths: List<String>,
        target: String,
    ): EntryEpubResult
}
