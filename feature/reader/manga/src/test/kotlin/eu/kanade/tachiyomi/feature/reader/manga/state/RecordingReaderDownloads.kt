package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDownloads

/** Keeps the chapters the reader reported, in order. */
internal class RecordingReaderDownloads : ReaderDownloads {
    val read = mutableListOf<String>()
    val opened = mutableListOf<String>()

    var saved = emptySet<String>()

    override suspend fun downloadedChapters(
        key: WorkKey,
        chapterPaths: Set<String>,
    ): Set<String> = chapterPaths intersect saved

    override fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    ) {
        read += chapterPath
    }

    override fun chapterOpened(
        key: WorkKey,
        chapterPath: String,
    ) {
        opened += chapterPath
    }
}
