package eu.kanade.tachiyomi.data.entry

import eu.kanade.tachiyomi.core.novel.epub.NovelEpubExporter

/** A downloaded chapter read for the book, with its source order: the highest is the oldest, which comes first. */
internal data class EpubExportChapter(
    val sourceOrder: Long,
    val chapter: NovelEpubExporter.DownloadedChapter,
)
